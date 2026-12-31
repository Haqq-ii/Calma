package com.fantasticefive.calma

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fantasticefive.calma.core.preferences.PreferenceProvider
import com.fantasticefive.calma.core.designsystem.CalmaTheme
import com.fantasticefive.calma.feature.auth.data.*
import com.fantasticefive.calma.feature.auth.ui.AuthViewModel
import com.fantasticefive.calma.navigation.CalmaNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model = viewModel {
                AuthViewModel(createAuthRepository(applicationContext), PreferenceProvider.get(applicationContext))
            }
            val settings = model.settings.collectAsStateWithLifecycle().value
            CalmaTheme(reducedMotion = settings.reducedMotion) {
                CalmaNavHost(model)
            }
        }
    }
}


internal fun createAuthRepository(context: android.content.Context): AuthRepository {
    val project = when (BuildConfig.CALMA_MODE) {
        "demo" -> {
            val store = context.applicationContext as? DemoStore ?: AndroidDemoStore(context)
            return DemoAuthRepository(store)
        }
        "dev" -> Project.Dev
        "test" -> Project.Test
        else -> error("Invalid environment")
    }
    return OnlineAuthRepository(project, createApi(project, BuildConfig.CALMA_PUBLIC), DeviceSessionStore(context, project))
}
