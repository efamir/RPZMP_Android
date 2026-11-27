package ua.kpi.geothermal.rgr.data.remote

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class RemoteWellReading(
    val wellName: String,
    val temperatureC: Double,
    val pressureBar: Double,
    val powerMw: Double
)

data class RemoteTelemetryResponse(val station: String, val readings: List<RemoteWellReading>)

interface RgrTelemetryApi {
    @GET("api/v1/rgr/telemetry")
    suspend fun fetchTelemetry(): RemoteTelemetryResponse
}

class MockRgrInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val json = """
            {
              "station": "ГеоТЕС Варіант 7",
              "readings": [
                {"wellName":"Свердловина А","temperatureC":216.0,"pressureBar":25.4,"powerMw":31.2},
                {"wellName":"Свердловина Б","temperatureC":248.5,"pressureBar":31.8,"powerMw":42.6},
                {"wellName":"Турбіна №1","temperatureC":230.0,"pressureBar":28.1,"powerMw":48.4}
              ]
            }
        """.trimIndent()
        return Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(json.toResponseBody("application/json".toMediaType()))
            .build()
    }
}

object RgrRetrofitClient {
    val api: RgrTelemetryApi by lazy {
        val client = OkHttpClient.Builder().addInterceptor(MockRgrInterceptor()).build()
        Retrofit.Builder()
            .baseUrl("https://rgr.geothermal.local/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RgrTelemetryApi::class.java)
    }
}
