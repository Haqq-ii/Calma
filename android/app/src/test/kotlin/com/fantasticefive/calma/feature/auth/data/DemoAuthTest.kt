package com.fantasticefive.calma.feature.auth.data

import com.fantasticefive.calma.navigation.Route
import com.fantasticefive.calma.navigation.permits
import com.fantasticefive.calma.navigation.requiresContext
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DemoAuthTest {
    private class Memory : DemoStore {
        var data = DemoSnapshot()
        override fun read() = data
        override fun write(snapshot: DemoSnapshot) { data = snapshot }
    }

    private val store = Memory()
    private val email = "test@example.test"
    private val password = UUID.randomUUID().toString()

    @Test fun validateSyntheticOnly() {
        assertEquals(AuthIssue.InvalidEmail, DemoInput.validate(null, "invalid", password))
        assertEquals(AuthIssue.InvalidName, DemoInput.validate(" ", email, password))
        assertEquals(AuthIssue.ShortPassword, DemoInput.validate(null, email, "tiny"))
        assertNull(DemoInput.validate("Demo", email, password))
    }

    @Test fun registrationNeedsBothConsentsAndCannotEscalate() = runBlocking {
        val auth = DemoAuthRepository(store)
        auth.restore()
        auth.registerStudent("Administrator", email, password)
        assertEquals(Session.PendingConsent, auth.session.value)
        for ((a, b) in listOf(false to true, true to false, false to false)) {
            assertTrue(runCatching { auth.acceptPrivacy(a, b) }.exceptionOrNull() is AuthFailure)
            assertEquals(DemoSnapshot(), store.data)
        }
        auth.acceptPrivacy(true, true)
        val session = auth.session.value as Session.Active
        assertEquals(Role.Student, session.role)
        assertFalse(store.data.toString().contains(password))
        val recreated = DemoAuthRepository(store)
        recreated.restore()
        assertEquals(session, recreated.session.value)
        recreated.logout()
        val fresh = DemoAuthRepository(store)
        fresh.restore()
        assertEquals(Session.Guest, fresh.session.value)
        assertTrue(runCatching { fresh.login(email, password + "x") }.exceptionOrNull() is AuthFailure)
        fresh.login(email, password)
        assertNotEquals(session.instance, (fresh.session.value as Session.Active).instance)
    }

    @Test fun cancelledConsentDiscardsPendingRegistration() = runBlocking {
        val auth = DemoAuthRepository(store)
        auth.restore()
        auth.registerStudent("Contoh", email, password)
        auth.logout()
        assertTrue(runCatching { auth.acceptPrivacy(true, true) }.exceptionOrNull() is AuthFailure)
        assertEquals(DemoSnapshot(), store.data)
    }

    @Test fun rejectUnknownAccountAndMissingConsentOnRestore() = runBlocking {
        for (id in listOf(email, "mahasiswa@example.test")) {
            store.data = DemoSnapshot(current = id, instance = "demo")
            val auth = DemoAuthRepository(store)
            auth.restore()
            assertEquals(Session.Guest, auth.session.value)
        }
    }

    @Test fun roleIsolationAndInvalidContext() {
        val roots = listOf(Route.Home, Route.PsychDashboard, Route.AdminDashboard)
        Role.entries.forEachIndexed { i, role ->
            val session = Session.Active("demo", role, "id")
            roots.forEachIndexed { j, target -> assertEquals(i == j, session.permits(target)) }
            assertTrue(session.permits(Route.Safety))
            assertFalse(session.permits(Route.Login))
        }
        for (session in listOf(Session.Guest, Session.PendingConsent, Session.Restoring)) {
            assertTrue(session.permits(Route.Safety))
            assertTrue(roots.none { session.permits(it) })
        }
        assertFalse(Session.Guest.permits(Route.Consent))
        assertTrue(Session.PendingConsent.permits(Route.Consent))
        assertTrue(Route.AdminReports.requiresContext())
        assertTrue(Route.ScreeningForm("invalid").requiresContext())
        assertTrue(Route.AdminUserDetail(UUID.randomUUID().toString()).requiresContext())
    }
}
