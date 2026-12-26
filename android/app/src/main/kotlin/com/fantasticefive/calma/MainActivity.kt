package com.fantasticefive.calma

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fantasticefive.calma.feature.baseline.data.BuildInfoRepository
import com.fantasticefive.calma.feature.baseline.ui.BaselineScreen
import com.fantasticefive.calma.feature.baseline.ui.BaselineViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                val model = viewModel { BaselineViewModel(BuildInfoRepository) }
                val state by model.uiState.collectAsStateWithLifecycle()
                BaselineScreen(state = state, onToggleInfo = model::toggleInfo)
            }
        }
    }
}
