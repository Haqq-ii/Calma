package com.fantasticefive.calma.feature.baseline.ui

import androidx.lifecycle.ViewModel
import com.fantasticefive.calma.feature.baseline.data.AppInfoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BaselineUiState(
    val versionName: String,
    val showInfo: Boolean = false,
)

class BaselineViewModel(repository: AppInfoRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(BaselineUiState(repository.versionName))
    val uiState: StateFlow<BaselineUiState> = _uiState.asStateFlow()

    fun toggleInfo() {
        _uiState.update { it.copy(showInfo = !it.showInfo) }
    }
}
