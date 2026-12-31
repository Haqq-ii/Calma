package com.fantasticefive.calma.feature.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fantasticefive.calma.feature.auth.data.AuthFailure
import com.fantasticefive.calma.feature.auth.data.AuthIssue
import com.fantasticefive.calma.feature.auth.data.AuthRepository
import com.fantasticefive.calma.feature.auth.data.FoundationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import com.fantasticefive.calma.core.preferences.*
import com.fantasticefive.calma.feature.auth.data.Session

data class AuthUiState(val busy: Boolean = false, val issue: AuthIssue? = null, val checkEmail: Boolean = false)

class AuthViewModel(
    private val repository: AuthRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {
    val foundation = repository as? FoundationRepository
    val session = repository.session
    private val mutable = MutableStateFlow(AuthUiState())
    val ui = mutable.asStateFlow()

    val settings = preferences.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    private val storageFailure = MutableStateFlow<StorageProblem?>(null)
    val preferenceIssue = storageFailure.asStateFlow()

    init {
        viewModelScope.launch {
            session.collect { current ->
                if (current != Session.Restoring) {
                    preferences.invalidate(session)?.let { storageFailure.value = it }
                }
            }
        }
        restore()
    }

    fun motionChanged(value: Boolean) {
        viewModelScope.launch { storageFailure.value = preferences.setReducedMotion(value) }
    }

    fun onboardingCompleted() {
        viewModelScope.launch { storageFailure.value = preferences.setOnboardingCompleted(true) }
    }

    fun restore() = submit { restore() }
    fun login(email: String, password: String) = submit { login(email, password) }
    fun register(name: String, email: String, password: String) =
        submit { registerStudent(name, email, password) }
    fun consent(understood: Boolean, agreed: Boolean) = submit(checkEmail = foundation != null) { acceptPrivacy(understood, agreed) }
    fun logout() = submit {
        try {
            logout()
        } finally {
            // Local logout may succeed even when the server cannot be reached.
            preferences.invalidate(session)?.let { storageFailure.value = it }
        }
    }

    fun clearError() {
        if (!mutable.value.busy) mutable.value = AuthUiState()
    }

    private fun submit(checkEmail: Boolean = false, block: suspend AuthRepository.() -> Unit) {
        if (mutable.value.busy) return
        mutable.value = AuthUiState(busy = true)
        viewModelScope.launch {
            val issue = try {
                repository.block()
                null
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: AuthFailure) {
                failure.issue
            } catch (_: Exception) {
                AuthIssue.Storage
            }
            mutable.value = AuthUiState(issue = issue, checkEmail = checkEmail && issue == null)
        }
    }
}
