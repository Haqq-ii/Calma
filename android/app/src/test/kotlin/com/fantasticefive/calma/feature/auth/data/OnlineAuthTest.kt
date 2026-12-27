package com.fantasticefive.calma.feature.auth.data

import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class OnlineAuthTest {
    private val id = "10000000-0000-4000-8000-000000000001"
    private val email = "synthetic@example.test"
    private val profile = """{"id":"$id","role":"student","display_name":"QA"}"""
    private val tokens = """{"access_token":"a","refresh_token":"r","expires_in":3600,"user":{"id":"$id","user_metadata":{"role":"admin"}}}"""
    private val responses = ConcurrentLinkedQueue<Pair<Int, String>>()
    private val paths = mutableListOf<String>()
    private val bodies = mutableListOf<String>()
    private val headers = mutableListOf<String?>()
    private var saved: SavedSession? = null
    private var clock = 0L
    private val store = object : SessionStore {
        override fun read() = saved
        override fun save(value: SavedSession) { saved = value }
        override fun clear() { saved = null }
    }

    // Use the real Retrofit contract and converter. Never open sockets or use a project key.
    private val json = "application/json".toMediaType()
    private val api = Retrofit.Builder().baseUrl("https://calma.invalid/")
        .addConverterFactory(wire.asConverterFactory(json))
        .client(OkHttpClient.Builder().addInterceptor { chain ->
            val req = chain.request()
            paths.add(req.url.encodedPath + (req.url.query?.let { "?$it" } ?: ""))
            bodies.add(Buffer().apply { req.body?.writeTo(this) }.readUtf8())
            headers.add(req.header("Authorization"))
            val (code, payload) = responses.remove()
            if (code == -1) throw UnknownHostException()
            if (code == -2) throw SocketTimeoutException()
            Response.Builder().request(req).protocol(Protocol.HTTP_1_1).message("synthetic")
                .code(code).body(payload.toResponseBody(json)).build()
        }.build()).build().create(CalmaApi::class.java)

    private fun repository(project: Project = Project.Test) = OnlineAuthRepository(project, api, store) { clock }
    private val repo = repository()
    private fun answer(body: String = "{}", code: Int = 200) { responses.add(code to body) }
    private suspend fun issue(expected: AuthIssue, block: suspend () -> Unit) {
        try { block(); fail("Expected $expected") }
        catch (error: AuthFailure) { assertEquals(expected, error.issue) }
    }
    private suspend fun signIn() {
        repo.restore()
        answer(tokens)
        answer(profile)
        repo.login(email, "synthetic")
    }

    @Test fun signupOnlyAfterAgreementAndNoRoleInput() = runBlocking {
        repo.restore()
        repo.registerStudent(" QA ", email, "synthetic")
        issue(AuthIssue.Consent) { repo.acceptPrivacy(true, false) }
        assertTrue(paths.isEmpty())
        answer("""{"id":"$id"}""")
        repo.acceptPrivacy(true, true)
        assertEquals(listOf("/auth/v1/signup"), paths)
        assertEquals("""{"email":"$email","password":"synthetic","data":{"display_name":"QA","calma_student":true}}""", bodies.single())
        assertEquals(Session.Guest, repo.session.value)
        assertNull(saved)
    }

    @Test fun wrongCredentialsUnconfirmedBlockedAndOffline() = runBlocking {
        repo.restore()
        for ((code, failure) in listOf(400 to AuthIssue.InvalidCredentials, -1 to AuthIssue.Offline,
            -2 to AuthIssue.Timeout, 429 to AuthIssue.RateLimit, 503 to AuthIssue.Unavailable)) {
            answer(code = code)
            issue(failure) { repo.login(email, "synthetic") }
        }
        answer("""{"error_code":"email_not_confirmed"}""", 400)
        issue(AuthIssue.Unconfirmed) { repo.login(email, "synthetic") }
        answer(tokens)
        answer(code = 403)
        issue(AuthIssue.Denied) { repo.login(email, "synthetic") }
        assertNull(saved)
        assertEquals(Session.Guest, repo.session.value)
    }

    @Test fun failClosedWhenProfileChanges() = runBlocking {
        repo.restore()
        for (body in listOf(profile.replace("student", "unknown"), profile.replace(id, id.dropLast(1) + "2"))) {
            answer(tokens)
            answer(body)
            issue(AuthIssue.Denied) { repo.login(email, "synthetic") }
            assertEquals(Session.Guest, repo.session.value)
            assertNull(saved)
        }
    }

    @Test fun profileOverridesMetadataAndRefreshSurvivesRestart() = runBlocking {
        signIn()
        assertEquals(Role.Student, (repo.session.value as Session.Active).role)
        assertEquals(listOf(null, "Bearer a"), headers)
        val next = repository()
        answer(code = -1)
        issue(AuthIssue.Offline) { next.restore() }
        assertEquals(Session.Restoring, next.session.value)
        answer(tokens.replace("\"r\"", "\"new\""))
        answer(profile)
        next.restore()
        assertEquals("new", saved?.refresh)
        answer("", 204)
        next.logout()
        assertNull(saved)
        assertEquals("/auth/v1/logout?scope=local", paths.last())
        issue(AuthIssue.Expired) { next.me() }
    }

    @Test fun concurrentRequestsRotateOnce() = runBlocking {
        signIn()
        clock = 3600000L
        answer(tokens)
        answer(profile)
        repeat(3) { answer("""{"items":[]}""") }
        val cases = List(3) { async { repo.cases() } }.awaitAll()
        assertTrue(cases.all { it.items.isEmpty() })
        assertEquals(1, paths.count { it.endsWith("grant_type=refresh_token") })
    }

    @Test fun rejectedRefreshDropsSession() = runBlocking {
        signIn()
        answer(code = 401)
        answer(code = 400)
        issue(AuthIssue.Expired) { repo.cases() }
        assertNull(saved)
        assertEquals(Session.Guest, repo.session.value)
    }

    @Test fun policyAndMembershipGate() = runBlocking {
        val grant = ConsentRequest(Scope.LumiDiary, "test-4a-v1")
        issue(AuthIssue.PolicyLocked) { repository(Project.Dev).grant(grant) }
        issue(AuthIssue.Consent) { repo.grant(grant.copy(scope = Scope.Care)) }
        issue(AuthIssue.Consent) { repo.grant(grant.copy(result_id = id)) }
        assertTrue(paths.isEmpty())
        signIn()
        answer("""{"id":"$id","status":"granted"}""")
        assertEquals("granted", repo.grant(grant).status)
        assertEquals("""{"scope":"lumi.diary","policy_version":"test-4a-v1"}""", bodies.last())
        answer("""{"id":"$id","status":"revoked"}""")
        assertEquals("revoked", repo.revoke(id).status)
        assertEquals("/functions/v1/calma/v1/consents/$id/revoke", paths.last())
        assertEquals("", bodies.last())
        answer(code = 403)
        issue(AuthIssue.Denied) { repo.cases() }
        assertTrue(repo.session.value is Session.Active)
    }

    @Test fun uncertainWriteAndOfflineLogout() = runBlocking {
        signIn()
        answer(code = -2)
        issue(AuthIssue.Timeout) { repo.grant(ConsentRequest(Scope.LumiChat, "test-4a-v1")) }
        assertEquals(1, paths.count { it.endsWith("consents") })
        answer(code = -1)
        issue(AuthIssue.LogoutLocal) { repo.logout() }
        assertNull(saved)
        assertEquals(Session.Guest, repo.session.value)
    }

    @Test fun noKeyNoNetworkAndProjectsAreDistinct() = runBlocking {
        assertNotEquals(Project.Dev.url, Project.Test.url)
        val noKey = OnlineAuthRepository(Project.Dev, createApi(Project.Dev, ""), store)
        noKey.restore()
        issue(AuthIssue.Configuration) { noKey.login(email, "synthetic") }
    }
}
