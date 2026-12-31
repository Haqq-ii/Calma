package com.fantasticefive.calma.core.preferences

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.fantasticefive.calma.feature.auth.data.Session
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*

enum class StorageProblem { Corrupt, Io, SessionChanged }
data class AppSettings(
    val reducedMotion: Boolean = false,
    val onboardingComplete: Boolean = false,
    val problem: StorageProblem? = null,
)
data class TourStatus(val completed: Boolean = false, val problem: StorageProblem? = null)

// There is no local grant or setter. Sensitive options require a future server contract.
object PrivacyDefaults {
    const val personalizeBreak = false
    const val shareScreening = false
    const val dailyMonitoring = false
    const val lumiContext = false
}

interface PreferencesRepository {
    val settings: Flow<AppSettings>
    fun tour(session: StateFlow<Session>): Flow<TourStatus>
    suspend fun setReducedMotion(enabled: Boolean): StorageProblem?
    suspend fun setOnboardingCompleted(completed: Boolean): StorageProblem?
    suspend fun completeTour(expected: Session.Active, session: StateFlow<Session>): StorageProblem?
    suspend fun invalidate(session: StateFlow<Session>): StorageProblem?
}

internal fun openPreferences(root: File, mode: String, scope: CoroutineScope): PreferencesRepository {
    require(mode in setOf("demo", "test", "dev"))
    fun open(kind: String) = PreferenceDataStoreFactory.create(scope = scope) {
        File(root, "$mode-$kind.preferences_pb")
    }
    return LocalPreferences(mode, open("app"), open("tour"))
}

private fun Throwable.storageProblem() = when (this) {
    is CorruptionException, is ClassCastException -> StorageProblem.Corrupt
    is IOException -> StorageProblem.Io
    else -> throw this
}

internal class LocalPreferences(
    private val mode: String,
    private val general: DataStore<Preferences>,
    private val personal: DataStore<Preferences>,
) : PreferencesRepository {
    private val motion = booleanPreferencesKey("reduced_motion")
    private val onboarding = intPreferencesKey("onboarding_version")
    private val owner = stringPreferencesKey("tour_owner")
    private val tourVersion = intPreferencesKey("tour_version")

    override val settings = general.data.map {
        AppSettings(it[motion] ?: false, it[onboarding] == ONBOARDING)
    }.catch { emit(AppSettings(problem = it.storageProblem())) }.distinctUntilChanged()

    // A random sign-in instance survives a verified restore, but changes on a fresh login.
    // No account identifier, credential or raw session value is written to DataStore.
    private fun binding(active: Session.Active): String {
        val bytes = listOf(mode, active.instance, active.role.name, active.account)
            .joinToString("\u0000").toByteArray()
        return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
            (it.toInt() and 255).toString(16).padStart(2, '0')
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun tour(session: StateFlow<Session>): Flow<TourStatus> = session.flatMapLatest { current ->
        if (current !is Session.Active) return@flatMapLatest flowOf(TourStatus())
        val key = binding(current)
        personal.data.map {
            TourStatus(current == session.value && it[owner] == key && it[tourVersion] == TOUR)
        }.catch { emit(TourStatus(problem = it.storageProblem())) }
    }.buffer(0).distinctUntilChanged()

    private suspend fun write(operation: suspend () -> Unit): StorageProblem? = try {
        operation()
        null
    } catch (error: Exception) {
        error.storageProblem()
    }

    override suspend fun setReducedMotion(enabled: Boolean) = write {
        general.edit { it[motion] = enabled }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) = write {
        general.edit { if (completed) it[onboarding] = ONBOARDING else it.remove(onboarding) }
    }

    override suspend fun completeTour(expected: Session.Active, session: StateFlow<Session>): StorageProblem? {
        if (session.value != expected) return StorageProblem.SessionChanged
        val failure = write {
            personal.edit {
                if (session.value == expected) {
                    it.clear()
                    it[owner] = binding(expected)
                    it[tourVersion] = TOUR
                }
            }
        }
        return if (session.value == expected) failure else StorageProblem.SessionChanged
    }

    override suspend fun invalidate(session: StateFlow<Session>) = write {
        personal.edit {
            when (val current = session.value) {
                Session.Restoring -> Unit
                is Session.Active -> if (it[owner] != binding(current)) it.clear()
                else -> it.clear()
            }
        }
    }

    private companion object {
        const val ONBOARDING = 1
        const val TOUR = 1
    }
}
