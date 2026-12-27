package com.fantasticefive.calma

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fantasticefive.calma.core.designsystem.CalmaTheme
import com.fantasticefive.calma.feature.auth.data.*
import com.fantasticefive.calma.feature.auth.ui.AuthViewModel
import com.fantasticefive.calma.navigation.CalmaNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CalmaTheme {
                val model = viewModel { AuthViewModel(createAuthRepository(applicationContext)) }
                CalmaNavHost(model)
            }
        }
    }
}


internal fun createAuthRepository(context: android.content.Context): AuthRepository {
    val project = when (BuildConfig.CALMA_MODE) {
        "demo" -> return DemoAuthRepository(AndroidDemoStore(context))
        "dev" -> Project.Dev
        "test" -> Project.Test
        else -> error("Invalid environment")
    }
    return OnlineAuthRepository(project, createApi(project, BuildConfig.CALMA_PUBLIC), DeviceSessionStore(context, project))
}
