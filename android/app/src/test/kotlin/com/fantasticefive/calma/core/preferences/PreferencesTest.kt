package com.fantasticefive.calma.core.preferences

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Session
import java.io.IOException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PreferencesTest {
    private class Memory(var error: IOException? = null) : DataStore<Preferences> {
        val values = MutableStateFlow(emptyPreferences())
        override val data = flow {
            error?.let { throw it }
            emitAll(values)
        }
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            error?.let { throw it }
            return transform(values.value).also { values.value = it }
        }
    }

    private val general = Memory()
    private val personal = Memory()
    private val prefs = LocalPreferences("demo", general, personal)
    private val first = Session.Active("one@example.test", Role.Student, "synthetic-instance")
    private val session = MutableStateFlow<Session>(first)

    @Test fun safeDefaults() = runBlocking {
        assertEquals(AppSettings(), prefs.settings.first())
        assertFalse(prefs.tour(session).first().completed)
        assertFalse(PrivacyDefaults.personalizeBreak || PrivacyDefaults.shareScreening ||
            PrivacyDefaults.dailyMonitoring || PrivacyDefaults.lumiContext)
    }

    @Test fun logoutClearsOnlyPersonalSettings() = runBlocking {
        assertNull(prefs.setReducedMotion(true))
        assertNull(prefs.setOnboardingCompleted(true))
        assertNull(prefs.completeTour(first, session))
        assertTrue(prefs.tour(session).first().completed)
        assertFalse(personal.values.value.toString().contains(first.account))
        assertFalse(personal.values.value.toString().contains(first.instance))
        session.value = Session.Guest
        assertFalse(prefs.tour(session).first().completed)
        assertNull(prefs.invalidate(session))
        assertTrue(personal.values.value.asMap().isEmpty())
        assertEquals(AppSettings(true, true), prefs.settings.first())
    }

    @Test fun staleWriterAndWrongOwnersCannotReuseTour() = runBlocking {
        assertNull(prefs.completeTour(first, session))
        for (other in listOf(first.copy(account = "two@example.test"), first.copy(role = Role.Admin),
            first.copy(role = Role.Psychologist), first.copy(instance = "second"),
            Session.PendingConsent, Session.Restoring, Session.Guest)) {
            session.value = other
            assertFalse(prefs.tour(session).first().completed)
            assertEquals(StorageProblem.SessionChanged, prefs.completeTour(first, session))
        }
        session.value = first
        for (mode in listOf("test", "dev")) {
            assertFalse(LocalPreferences(mode, general, personal).tour(session).first().completed)
        }
        session.value = first.copy(role = Role.Admin)
        assertNull(prefs.invalidate(session))
        assertTrue(personal.values.value.asMap().isEmpty())
    }

    @Test fun versionMismatchAndWrongTypeFailClosed() = runBlocking {
        general.edit { it[intPreferencesKey("onboarding_version")] = 99 }
        assertFalse(prefs.settings.first().onboardingComplete)
        prefs.completeTour(first, session)
        personal.edit { it[intPreferencesKey("tour_version")] = 99 }
        assertFalse(prefs.tour(session).first().completed)
        general.edit { it[stringPreferencesKey("reduced_motion")] = "bad" }
        assertEquals(StorageProblem.Corrupt, prefs.settings.first().problem)
    }

    @Test fun ioAndCorruptionNeverReportSaved() = runBlocking {
        for ((failure, status) in listOf(IOException() to StorageProblem.Io,
            CorruptionException("fixture") to StorageProblem.Corrupt)) {
            val broken = Memory(failure)
            val repo = LocalPreferences("demo", broken, broken)
            assertEquals(AppSettings(problem = status), repo.settings.first())
            assertEquals(TourStatus(problem = status), repo.tour(session).first())
            assertEquals(status, repo.setReducedMotion(true))
            assertEquals(status, repo.completeTour(first, session))
            assertEquals(status, repo.invalidate(session))
            assertTrue(broken.values.value.asMap().isEmpty())
        }
    }
}
