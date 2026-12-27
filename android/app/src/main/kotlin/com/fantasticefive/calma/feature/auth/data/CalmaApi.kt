package com.fantasticefive.calma.feature.auth.data

import java.util.concurrent.TimeUnit
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

internal enum class Project(val ref: String, val policy: String?) {
    Dev("oxyatnulauoqmrflinjk", null),
    Test("cgsjvybwtfngxdjgzaij", "test-4a-v1");

    val url get() = "https://$ref.supabase.co/"
}

@Serializable internal class Password(val email: String, val password: String)
@Serializable internal class StudentData(val display_name: String, val calma_student: Boolean = true)
@Serializable internal class Signup(val email: String, val password: String, val data: StudentData)
@Serializable internal class Refresh(val refresh_token: String)
@Serializable internal class Identity(val id: String)
@Serializable internal class Tokens(
    val access_token: String,
    val refresh_token: String,
    val expires_in: Long,
    val user: Identity,
)
@Serializable internal class Registration(val id: String? = null, val access_token: String? = null)
@Serializable data class Profile(val id: String, val role: String, val display_name: String)
@Serializable data class Recipient(val grantee_id: String, val membership_id: String)
@Serializable data class CaseItem(
    val id: String,
    val status: String,
    val consent_recipients: List<Recipient>? = null,
)
@Serializable data class Cases(val items: List<CaseItem>, val next_cursor: String? = null)
@Serializable enum class Scope {
    @SerialName("care") Care,
    @SerialName("care.checkins") CareCheckins,
    @SerialName("care.results") CareResults,
    @SerialName("lumi.chat") LumiChat,
    @SerialName("lumi.checkins") LumiCheckins,
    @SerialName("lumi.diary") LumiDiary,
}
@Serializable data class ConsentRequest(
    val scope: Scope,
    val policy_version: String,
    val case_id: String? = null,
    val grantee_id: String? = null,
    val membership_id: String? = null,
    val result_id: String? = null,
)
@Serializable data class ConsentReceipt(val id: String, val status: String)

interface FoundationRepository {
    suspend fun me(): Profile
    suspend fun cases(): Cases
    suspend fun grant(request: ConsentRequest): ConsentReceipt
    suspend fun revoke(id: String): ConsentReceipt
}

private const val EDGE = "functions/v1/calma/v1/"
internal interface CalmaApi {
    @POST("auth/v1/signup")
    suspend fun signup(@Body body: Signup): Response<Registration>

    @POST("auth/v1/token?grant_type=password")
    suspend fun login(@Body body: Password): Response<Tokens>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refresh(@Body body: Refresh): Response<Tokens>

    @POST("auth/v1/logout?scope=local")
    suspend fun logout(@Header("Authorization") bearer: String): Response<Unit>

    @GET(EDGE + "me")
    suspend fun me(@Header("Authorization") bearer: String): Response<Profile>

    @GET(EDGE + "cases")
    suspend fun cases(@Header("Authorization") bearer: String): Response<Cases>

    @POST(EDGE + "consents")
    suspend fun grant(@Header("Authorization") bearer: String, @Body request: ConsentRequest): Response<ConsentReceipt>

    @POST(EDGE + "consents/{id}/revoke")
    suspend fun revoke(@Header("Authorization") bearer: String, @Path("id") id: String): Response<ConsentReceipt>
}

internal val wire = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }

internal fun createApi(project: Project, publishable: String): CalmaApi {
    val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor { chain ->
            val request = chain.request()
            if (!request.url.toString().startsWith(project.url) || !publishable.startsWith("sb_publishable_")) {
                throw java.net.ProtocolException("Invalid project configuration")
            }
            chain.proceed(request.newBuilder().header("apikey", publishable).build())
        }.build()
    return Retrofit.Builder().baseUrl(project.url).client(client)
        .addConverterFactory(wire.asConverterFactory("application/json".toMediaType()))
        .build().create(CalmaApi::class.java)
}
