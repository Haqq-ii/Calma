package com.fantasticefive.calma.feature.auth.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
internal data class Credential(val salt: String, val verifier: String)

@Serializable
internal data class DemoSnapshot(
    val students: Map<String, Credential> = emptyMap(),
    val accepted: Set<String> = emptySet(),
    val current: String? = null,
    val instance: String? = null,
)

internal interface DemoStore {
    fun read(): DemoSnapshot
    fun write(snapshot: DemoSnapshot)
}

private val fixtures = mapOf(
    "mahasiswa@example.test" to Role.Student,
    "psikolog@example.test" to Role.Psychologist,
    "admin@example.test" to Role.Admin,
)

private val sample = Credential("Q2FsbWFTYW1wbGVPbmx5Mw==", "EHWnTroIgWete2CxCt+0E6HLTEBjLfc7HcgWgQlxXsg=")

private fun derive(password: String, salt: String): ByteArray {
    val spec = PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), 600_000, 256)
    return try {
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    } finally {
        spec.clearPassword()
    }
}

internal class DemoAuthRepository(private val store: DemoStore) : AuthRepository {
    private val mutable = MutableStateFlow<Session>(Session.Restoring)
    override val session = mutable.asStateFlow()
    private val mutex = Mutex()
    private var saved = DemoSnapshot()
    private var pending: Pair<String, Credential?>? = null

    private suspend fun update(block: () -> Unit) = withContext(Dispatchers.IO) {
        mutex.withLock { block() }
    }

    private fun DemoSnapshot.resolved(): Session {
        val email = current ?: return Session.Guest
        val role = fixtures[email] ?: if (email in students) Role.Student else return Session.Guest
        if (role == Role.Student && email !in accepted) return Session.Guest
        return Session.Active(email, role, instance?.takeIf { it.isNotBlank() } ?: return Session.Guest)
    }

    override suspend fun restore() = update {
        if (mutable.value == Session.Restoring) {
            saved = store.read()
            mutable.value = saved.resolved()
        }
    }

    private fun publish(next: DemoSnapshot) {
        store.write(next)
        saved = next
        pending = null
        mutable.value = next.resolved()
    }

    private fun begin(email: String, newStudent: Credential? = null) {
        if (newStudent != null || (fixtures[email] == Role.Student && email !in saved.accepted)) {
            pending = email to newStudent
            mutable.value = Session.PendingConsent
        } else {
            publish(saved.copy(current = email, instance = UUID.randomUUID().toString()))
        }
    }

    override suspend fun login(email: String, password: String) = update {
        check(mutable.value == Session.Guest)
        DemoInput.validate(null, email, password)?.let { throw AuthFailure(it) }
        val id = email.trim().lowercase()
        val credential = if (id in fixtures) sample else saved.students[id]
        val matches = MessageDigest.isEqual(
            derive(password, credential?.salt ?: sample.salt),
            Base64.getDecoder().decode(credential?.verifier ?: sample.verifier),
        )
        if (!matches || credential == null) throw AuthFailure(AuthIssue.InvalidCredentials)
        begin(id)
    }

    override suspend fun registerStudent(name: String, email: String, password: String) = update {
        check(mutable.value == Session.Guest)
        DemoInput.validate(name, email, password)?.let { throw AuthFailure(it) }
        val id = email.trim().lowercase()
        if (id in fixtures || id in saved.students) throw AuthFailure(AuthIssue.Duplicate)
        val salt = Base64.getEncoder().encodeToString(ByteArray(16).also { SecureRandom().nextBytes(it) })
        begin(id, Credential(salt, Base64.getEncoder().encodeToString(derive(password, salt))))
    }

    override suspend fun acceptPrivacy(understood: Boolean, agreed: Boolean) = update {
        val (id, credential) = pending ?: throw AuthFailure(AuthIssue.Consent)
        if (!understood || !agreed) throw AuthFailure(AuthIssue.Consent)
        val students = if (credential == null) saved.students else saved.students + (id to credential)
        publish(saved.copy(
            students = students, accepted = saved.accepted + id,
            current = id, instance = UUID.randomUUID().toString(),
        ))
    }

    override suspend fun logout() = update {
        publish(saved.copy(current = null, instance = null))
    }
}
