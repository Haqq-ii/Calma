package com.fantasticefive.calma.feature.auth.data

import kotlinx.coroutines.flow.StateFlow

enum class Role { Student, Psychologist, Admin }

sealed interface Session {
    data object Restoring : Session
    data object Guest : Session
    data object PendingConsent : Session
    data class Active(val account: String, val role: Role, val instance: String) : Session
}

interface SessionManager {
    val session: StateFlow<Session>
    suspend fun restore()
    suspend fun logout()
}

interface AuthRepository : SessionManager {
    suspend fun login(email: String, password: String)
    suspend fun registerStudent(name: String, email: String, password: String)
    suspend fun acceptPrivacy(understood: Boolean, agreed: Boolean)
}

enum class AuthIssue { InvalidEmail, InvalidName, ShortPassword, InvalidCredentials, Duplicate, Consent, Storage,
    Configuration, Offline, Timeout, Unconfirmed, Expired, Denied, RateLimit, Conflict, NotFound,
    Unavailable, PolicyLocked, LogoutLocal, Unexpected,
}

class AuthFailure(val issue: AuthIssue) : Exception()

object DemoInput {
    fun emailError(email: String): AuthIssue? =
        if (email.trim().matches(Regex("[a-zA-Z0-9][a-zA-Z0-9._+-]{0,62}@example\\.test", RegexOption.IGNORE_CASE))) null
        else AuthIssue.InvalidEmail

    fun validate(name: String?, email: String, password: String): AuthIssue? = when {
        name != null && name.trim().length !in 2..60 -> AuthIssue.InvalidName
        emailError(email) != null -> AuthIssue.InvalidEmail
        password.length !in 8..128 || password.isBlank() -> AuthIssue.ShortPassword
        else -> null
    }
}
