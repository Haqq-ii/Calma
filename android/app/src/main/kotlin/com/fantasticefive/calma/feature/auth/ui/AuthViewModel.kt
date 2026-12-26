package com.fantasticefive.calma.feature.auth.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fantasticefive.calma.feature.auth.data.AuthFailure
import com.fantasticefive.calma.feature.auth.data.AuthIssue
import com.fantasticefive.calma.feature.auth.data.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(val busy: Boolean = false, val issue: AuthIssue? = null)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    val session = repository.session
    private val mutable = MutableStateFlow(AuthUiState())
    val ui = mutable.asStateFlow()

    init { restore() }

    fun restore() = submit { restore() }
    fun login(email: String, password: String) = submit { login(email, password) }
    fun register(name: String, email: String, password: String) =
        submit { registerStudent(name, email, password) }
    fun consent(understood: Boolean, agreed: Boolean) = submit { acceptPrivacy(understood, agreed) }
    fun logout() = submit { logout() }

    fun clearError() {
        if (!mutable.value.busy) mutable.value = AuthUiState()
    }

    private fun submit(block: suspend AuthRepository.() -> Unit) {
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
            mutable.value = AuthUiState(issue = issue)
        }
    }
}
