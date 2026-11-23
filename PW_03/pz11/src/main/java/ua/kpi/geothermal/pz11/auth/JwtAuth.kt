package ua.kpi.geothermal.pz11.auth

import android.util.Base64
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class SecureStationInfo(val message: String, val role: String)

interface SecureApi {
    @GET("api/secure/station")
    suspend fun getProtectedData(): SecureStationInfo
}

/** Локальний генератор та перевірка тестового JWT-токена з роллю (admin / operator). */
object JwtTokenManager {
    fun issueMockJwt(username: String, role: String, expired: Boolean = false): String {
        val exp = if (expired) 1000L else (System.currentTimeMillis() / 1000L) + 3600L
        val header = encodeB64("""{"alg":"HS256","typ":"JWT"}""")
        val payload = encodeB64("""{"sub":"$username","role":"$role","exp":$exp}""")
        return "$header.$payload.mock_sig_geo07"
    }

    fun parseRoleAndValid(token: String?): Pair<String, Boolean> {
        if (token.isNullOrBlank() || token.count { it == '.' } != 2) return "guest" to false
        return try {
            val payloadJson = decodeB64(token.split(".")[1])
            val role = Regex("\"role\":\"([^\"]+)\"").find(payloadJson)?.groupValues?.get(1) ?: "operator"
            val exp = Regex("\"exp\":(\\d+)").find(payloadJson)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val nowSec = System.currentTimeMillis() / 1000L
            role to (exp > nowSec)
        } catch (_: Exception) {
            "guest" to false
        }
    }

    private fun encodeB64(s: String): String =
        java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(s.toByteArray())

    private fun decodeB64(s: String): String =
        String(java.util.Base64.getUrlDecoder().decode(s))
}

/** OkHttp Interceptor, що додає Authorization: Bearer <token> та перевіряє захищений ресурс. */
class AuthMockInterceptor(private val tokenProvider: () -> String?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val reqBuilder = chain.request().newBuilder()
        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }
        val req = reqBuilder.build()
        val authHeader = req.header("Authorization")
        val rawToken = authHeader?.removePrefix("Bearer ")?.trim()
        val (role, valid) = JwtTokenManager.parseRoleAndValid(rawToken)
        if (!valid) {
            return Response.Builder()
                .request(req).protocol(Protocol.HTTP_1_1).code(401).message("Unauthorized")
                .body("""{"error":"Недійсний або протермінований токен"}""".toResponseBody("application/json".toMediaType()))
                .build()
        }
        return Response.Builder()
            .request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK")
            .body("""{"message":"Доступ до SCADA ГеоТЕС дозволено","role":"$role"}""".toResponseBody("application/json".toMediaType()))
            .build()
    }
}

fun createSecureApi(tokenProvider: () -> String?): SecureApi {
    val client = OkHttpClient.Builder().addInterceptor(AuthMockInterceptor(tokenProvider)).build()
    return Retrofit.Builder()
        .baseUrl("https://auth.geothermal.local/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SecureApi::class.java)
}
