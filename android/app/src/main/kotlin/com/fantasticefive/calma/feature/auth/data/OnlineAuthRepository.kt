package com.fantasticefive.calma.feature.auth.data

import android.content.Context
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ProtocolException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import retrofit2.Response

@Serializable internal class SavedSession(val id: String, val refresh: String, val instance: String? = null)
internal interface SessionStore {
    fun read(): SavedSession?
    fun save(value: SavedSession)
    fun clear()
}

internal class DeviceSessionStore(context: Context, project: Project) : SessionStore {
    private val file = EncryptedFile(context, "session-${project.ref}", "calma-${project.ref}-v1")
    override fun read() = file.read()?.let { wire.decodeFromString<SavedSession>(it) }
    override fun save(value: SavedSession) = file.write(wire.encodeToString(SavedSession.serializer(), value))
    override fun clear() = file.clear()
}

private fun fail(issue: AuthIssue): Nothing = throw AuthFailure(issue)
private fun String.isId() = runCatching { UUID.fromString(this).toString() == this }.getOrDefault(false)

private suspend fun <T> request(
    unauthorized: AuthIssue = AuthIssue.Expired,
    badRequest: AuthIssue = AuthIssue.Unexpected,
    call: suspend () -> Response<T>,
): T {
    try {
        val response = call()
        if (response.isSuccessful) return response.body() ?: fail(AuthIssue.Unexpected)
        val error = response.errorBody()?.use { body ->
            runCatching { wire.decodeFromString<JsonObject>(body.string())["error_code"] as? JsonPrimitive }
                .getOrNull()?.content
        }
        fail(when {
            error == "email_not_confirmed" -> AuthIssue.Unconfirmed
            error == "weak_password" -> AuthIssue.ShortPassword
            error == "user_already_exists" -> AuthIssue.Duplicate
            error == "user_banned" -> AuthIssue.Denied
            response.code() == 429 -> AuthIssue.RateLimit
            response.code() == 403 -> AuthIssue.Denied
            response.code() == 400 -> badRequest
            response.code() == 401 -> unauthorized
            response.code() == 404 -> AuthIssue.NotFound
            response.code() == 409 -> AuthIssue.Conflict
            response.code() >= 500 -> AuthIssue.Unavailable
            else -> AuthIssue.Unexpected
        })
    } catch (e: CancellationException) {
        throw e
    } catch (e: AuthFailure) {
        throw e
    } catch (_: ProtocolException) {
        fail(AuthIssue.Configuration)
    } catch (_: InterruptedIOException) {
        fail(AuthIssue.Timeout)
    } catch (_: IOException) {
        fail(AuthIssue.Offline)
    } catch (_: Exception) {
        fail(AuthIssue.Unexpected)
    }
}

internal class OnlineAuthRepository(
    private val project: Project,
    private val api: CalmaApi,
    private val store: SessionStore,
    private val now: () -> Long = System::currentTimeMillis,
) : AuthRepository, FoundationRepository {
    private val state = MutableStateFlow<Session>(Session.Restoring)
    override val session = state.asStateFlow()
    private val lock = Mutex()
    private var pending: Signup? = null
    private var access: String? = null
    private var expiresAt = 0L

    // Serialize refresh rotation, authenticated calls and logout across all modules.
    private suspend fun <T> serialized(block: suspend () -> T): T =
        withContext(Dispatchers.IO) { lock.withLock { block() } }

    private fun forget() {
        access = null
        pending = null
        state.value = Session.Guest
        store.clear()
    }

    private fun validate(email: String, password: String) {
        if (!email.trim().matches(Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))) fail(AuthIssue.InvalidEmail)
        if (password.isBlank()) fail(AuthIssue.InvalidCredentials)
    }

    override suspend fun registerStudent(name: String, email: String, password: String) = serialized {
        check(state.value == Session.Guest)
        validate(email, password)
        val label = name.trim()
        if (label.codePointCount(0, label.length) !in 1..80) fail(AuthIssue.InvalidName)
        if (password.length !in 8..128) fail(AuthIssue.ShortPassword)
        pending = Signup(email.trim(), password, StudentData(label))
        state.value = Session.PendingConsent
    }

    override suspend fun acceptPrivacy(understood: Boolean, agreed: Boolean) = serialized {
        if (!understood || !agreed) fail(AuthIssue.Consent)
        val signup = pending ?: fail(AuthIssue.Consent)
        try {
            val result = request(AuthIssue.Unexpected) { api.signup(signup) }
            // Registration never grants access. Even auto-confirm must pass a fresh login.
            if (result.access_token != null) {
                signOut("Bearer ${result.access_token}")
            } else if (result.id == null) fail(AuthIssue.Unexpected)
        } finally {
            pending = null
            state.value = Session.Guest
        }
    }

    override suspend fun login(email: String, password: String) = serialized {
        check(state.value == Session.Guest)
        validate(email, password)
        val tokens = request(AuthIssue.InvalidCredentials, AuthIssue.InvalidCredentials) { api.login(Password(email.trim(), password)) }
        try {
            establish(tokens, tokens.user.id)
        } catch (e: Exception) {
            forget()
            throw e
        }
    }

    override suspend fun restore() = serialized {
        if (state.value != Session.Restoring) return@serialized
        if (!rotate()) state.value = Session.Guest
    }

    private suspend fun rotate(): Boolean {
        val saved = store.read() ?: return false
        try {
            val tokens = request(badRequest = AuthIssue.Expired) { api.refresh(Refresh(saved.refresh)) }
            establish(tokens, saved.id, saved.instance)
            return true
        } catch (e: AuthFailure) {
            if (e.issue in setOf(AuthIssue.Expired, AuthIssue.Denied, AuthIssue.Unconfirmed)) forget()
            throw e
        }
    }

    private fun verify(profile: Profile, id: String): Role {
        if (!id.isId() || profile.id != id) fail(AuthIssue.Denied)
        return when (profile.role) {
            "student" -> Role.Student
            "psychologist" -> Role.Psychologist
            "admin" -> Role.Admin
            else -> fail(AuthIssue.Denied)
        }
    }

    private suspend fun establish(tokens: Tokens, expected: String, restoredInstance: String? = null) {
        if (tokens.user.id != expected || tokens.access_token.isBlank() ||
            tokens.refresh_token.isBlank() || tokens.expires_in <= 0) fail(AuthIssue.Denied)
        // Preserve the rotated token if the subsequent profile request times out.
        val instance = restoredInstance?.takeIf { it.isId() } ?: UUID.randomUUID().toString()
        store.save(SavedSession(expected, tokens.refresh_token, instance))
        val bearer = "Bearer ${tokens.access_token}"
        val profile = request { api.me(bearer) }
        val role = verify(profile, expected)
        val current = state.value as? Session.Active
        if (current != null && (current.account != expected || current.role != role)) fail(AuthIssue.Denied)
        access = bearer
        expiresAt = now() + (tokens.expires_in.coerceAtMost(86400L) - 60L) * 1000
        state.value = current ?: Session.Active(expected, role, instance)
    }

    private suspend fun <T> authorized(call: suspend (String) -> Response<T>): T = serialized {
        if (state.value !is Session.Active) fail(AuthIssue.Expired)
        if (now() >= expiresAt && !rotate()) {
            forget()
            fail(AuthIssue.Expired)
        }
        try {
            request { call(checkNotNull(access)) }
        } catch (e: AuthFailure) {
            // Retry only an explicit authentication rejection, never a timeout or uncertain write.
            if (e.issue != AuthIssue.Expired) throw e
            if (!rotate()) {
                forget()
                throw e
            }
            try {
                request { call(checkNotNull(access)) }
            } catch (last: AuthFailure) {
                if (last.issue == AuthIssue.Expired) forget()
                throw last
            }
        }
    }

    override suspend fun me(): Profile = authorized { bearer ->
        try {
            api.me(bearer).also { response ->
                if (response.code() == 403) fail(AuthIssue.Denied)
                response.body()?.let {
                    val current = state.value as Session.Active
                    if (verify(it, current.account) != current.role) fail(AuthIssue.Denied)
                }
            }
        } catch (e: AuthFailure) {
            forget()
            throw e
        }
    }

    override suspend fun cases() = authorized { api.cases(it) }

    override suspend fun grant(request: ConsentRequest): ConsentReceipt {
        if (project.policy != request.policy_version) fail(AuthIssue.PolicyLocked)
        val ids = listOf(request.case_id, request.grantee_id, request.membership_id)
        val care = request.scope in setOf(Scope.Care, Scope.CareCheckins, Scope.CareResults)
        if (ids.any { if (care) it?.isId() != true else it != null } ||
            (request.result_id != null && (request.scope != Scope.CareResults || !request.result_id.isId()))) {
            fail(AuthIssue.Consent)
        }
        return authorized { api.grant(it, request) }
    }

    override suspend fun revoke(id: String): ConsentReceipt {
        if (!id.isId()) fail(AuthIssue.Consent)
        return authorized { api.revoke(it, id) }
    }

    private suspend fun signOut(bearer: String) = request {
        // Supabase returns 204. Retrofit leaves the body null even with Response<Unit>.
        val response = api.logout(bearer)
        if (response.isSuccessful) Response.success(Unit) else response
    }

    override suspend fun logout() = serialized {
        val bearer = access
        forget()
        if (bearer != null) {
            try {
                signOut(bearer)
            } catch (_: AuthFailure) {
                fail(AuthIssue.LogoutLocal)
            }
        }
    }
}
