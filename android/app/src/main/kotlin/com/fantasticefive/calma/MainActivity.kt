package com.fantasticefive.calma

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fantasticefive.calma.core.designsystem.CalmaTheme
import com.fantasticefive.calma.feature.auth.data.AndroidDemoStore
import com.fantasticefive.calma.feature.auth.data.DemoAuthRepository
import com.fantasticefive.calma.feature.auth.ui.AuthViewModel
import com.fantasticefive.calma.navigation.CalmaNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CalmaTheme {
                val model = viewModel { AuthViewModel(DemoAuthRepository(AndroidDemoStore(applicationContext))) }
                CalmaNavHost(model)
            }
        }
    }
}
