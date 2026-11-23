package ua.kpi.geothermal.pz10.api

import com.google.gson.annotations.SerializedName
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class TelemetryDetailsDto(
    @SerializedName("temperature_c") val temperatureC: Double,
    @SerializedName("pressure_bar") val pressureBar: Double
)

data class WellApiDto(
    val id: String,
    val name: String,
    val status: String,
    @SerializedName("power_mw") val powerMw: Double,
    val metrics: TelemetryDetailsDto
)

data class StationApiResponse(
    val station: String,
    val items: List<WellApiDto>
)

interface GeothermalApi {
    @GET("api/v1/geothermal/wells")
    suspend fun getWells(): StationApiResponse
}

/** Локальний OkHttp-перехоплювач для детермінованого тестування Retrofit + Gson. */
class MockJsonInterceptor : Interceptor {
    @Volatile var forceErrorOnce: Boolean = false

    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        if (forceErrorOnce) {
            forceErrorOnce = false
            return Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(503)
                .message("Service Unavailable")
                .body("""{"error":"Тимчасова помилка сервера"}""".toResponseBody("application/json".toMediaType()))
                .build()
        }
        val json = """
            {
              "station": "ГеоТЕС Варіант 7",
              "items": [
                {"id":"W1","name":"Свердловина А","status":"Активна","power_mw":29.4,"metrics":{"temperature_c":214.0,"pressure_bar":24.5}},
                {"id":"W2","name":"Свердловина Б","status":"Активна","power_mw":38.7,"metrics":{"temperature_c":247.0,"pressure_bar":31.2}},
                {"id":"W3","name":"Свердловина В","status":"Резерв","power_mw":14.2,"metrics":{"temperature_c":178.0,"pressure_bar":18.6}}
              ]
            }
        """.trimIndent()
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(json.toResponseBody("application/json".toMediaType()))
            .build()
    }
}

object RetrofitFactory {
    val mockInterceptor = MockJsonInterceptor()

    val api: GeothermalApi by lazy {
        val client = OkHttpClient.Builder().addInterceptor(mockInterceptor).build()
        Retrofit.Builder()
            .baseUrl("https://scada.geothermal.local/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeothermalApi::class.java)
    }
}
