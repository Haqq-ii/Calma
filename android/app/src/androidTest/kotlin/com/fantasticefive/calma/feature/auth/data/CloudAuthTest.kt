package com.fantasticefive.calma.feature.auth.data

import com.fantasticefive.calma.DevOperatorSuite
import androidx.test.platform.app.InstrumentationRegistry
import com.fantasticefive.calma.BuildConfig
import com.fantasticefive.calma.createAuthRepository
import com.fantasticefive.calma.navigation.Route
import com.fantasticefive.calma.navigation.permits
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** Operator opt-in only. Do not pass account data as instrumentation arguments. */
@DevOperatorSuite
class CloudAuthTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val input get() = context.noBackupFilesDir.resolve("phase4b-qa.json")

    @Before fun operatorOnly() {
        assumeTrue(BuildConfig.CALMA_MODE == "dev" &&
            InstrumentationRegistry.getArguments().getString("calmaSmoke") == "yes")
        check(context.packageName == "com.fantasticefive.calma.dev")
        check(BuildConfig.CALMA_PUBLIC.startsWith("sb_publishable_"))
    }

    private fun credentials(): JSONObject {
        val raw = input.readText()
        check(input.delete())
        return JSONObject(raw)
    }

    private suspend fun expect(issue: AuthIssue, block: suspend () -> Unit) {
        try {
            block()
            error("Unexpected success")
        } catch (error: AuthFailure) {
            check(error.issue == issue) { "Expected $issue, received ${error.issue}" }
        }
    }

    @Test fun unconfirmed() = runBlocking {
        val account = credentials()
        val repo = createAuthRepository(context)
        repo.restore()
        check(repo.session.value == Session.Guest)
        expect(AuthIssue.Unconfirmed) {
            repo.login(account.getString("email"), account.getString("password"))
        }
        check(repo.session.value == Session.Guest)
    }

    @Test fun discardBlockedQaSession() {
        val scope = credentials()
        val store = DeviceSessionStore(context, Project.Dev)
        val saved = store.read() ?: return
        check(Role.entries.any { scope.getJSONObject(it.name).getString("id") == saved.id })
        store.clear()
        check(store.read() == null)
    }

    @Test fun rolesAndLogout() = runBlocking {
        val accounts = credentials()
        val repo = createAuthRepository(context)
        val edge = repo as FoundationRepository
        repo.restore()
        for (role in listOf(Role.Admin, Role.Psychologist, Role.Student)) {
            val user = accounts.getJSONObject(role.name)
            val email = user.getString("email")
            if (role == Role.Student) {
                expect(AuthIssue.InvalidCredentials) { repo.login(email, "intentionally-wrong") }
            }
            repo.login(email, user.getString("password"))
            val session = repo.session.value as Session.Active
            check(session.role == role && session.account == user.getString("id"))
            check(session.permits(Route.Home) == (role == Role.Student))
            check(session.permits(Route.PsychDashboard) == (role == Role.Psychologist))
            check(session.permits(Route.AdminDashboard) == (role == Role.Admin))
            check(edge.me().id == session.account)
            // A staff profile alone does not carry professional verification.
            if (role != Role.Student) expect(AuthIssue.Denied) { edge.cases() }
            else check(edge.cases().items.isEmpty())
            expect(AuthIssue.PolicyLocked) { edge.grant(ConsentRequest(Scope.LumiChat, "test-4a-v1")) }
            if (role != Role.Student) {
                repo.logout()
                check(repo.session.value == Session.Guest)
                expect(AuthIssue.Expired) { edge.me() }
            }
        }
    }

    @Test fun coldRestoreAndLogout() = runBlocking {
        val repo = createAuthRepository(context)
        repo.restore()
        check((repo.session.value as Session.Active).role == Role.Student)
        val edge = repo as FoundationRepository
        check(edge.me().role == "student")
        repo.logout()
        val fresh = createAuthRepository(context)
        fresh.restore()
        check(fresh.session.value == Session.Guest)
    }
}
