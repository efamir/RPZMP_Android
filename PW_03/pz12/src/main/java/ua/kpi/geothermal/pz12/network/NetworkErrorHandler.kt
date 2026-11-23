package ua.kpi.geothermal.pz12.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.delay
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HttpStatusException(val code: Int, override val message: String) : Exception(message)

/** Централізований обробник мережевих помилок із retry та логуванням у файл (ПЗ 12). */
class NetworkErrorHandler(private val context: Context) {
    private val logFile = File(context.filesDir, "error_log.txt")

    fun hasNetworkConnection(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun executeSimulatedRequest(scenario: String): Result<String> {
        if (scenario == "NO_NET" || !hasNetworkConnection()) {
            val msg = "Відсутнє підключення до Інтернету."
            appendLog("NO_NETWORK", msg)
            return Result.failure(IOException(msg))
        }

        var attempt = 0
        while (attempt < 3) {
            attempt++
            delay(200)
            try {
                return when (scenario) {
                    "OK" -> Result.success("HTTP 200 OK: Телеметрія ГеоТЕС оновлена (218.5 °C, 31.4 МВт)")
                    "404" -> throw HttpStatusException(404, "HTTP 404: Вказаний енергоблок не знайдено")
                    "500" -> throw HttpStatusException(500, "HTTP 500: Внутрішня помилка SCADA-сервера")
                    "TIMEOUT" -> {
                        if (attempt < 3) throw SocketTimeoutException("Таймаут очікування (спроба $attempt/3)")
                        Result.success("HTTP 200 OK: Відновлено після $attempt спроб (retry)")
                    }
                    else -> Result.success("OK")
                }
            } catch (e: SocketTimeoutException) {
                appendLog("RETRY_$attempt", e.message ?: "Timeout")
                if (attempt >= 3) return Result.failure(e)
            } catch (e: HttpStatusException) {
                appendLog("HTTP_${e.code}", e.message)
                return Result.failure(e)
            }
        }
        return Result.failure(IllegalStateException("Невідома помилка"))
    }

    fun readLogs(): List<String> = if (logFile.exists()) logFile.readLines().takeLast(8).reversed() else emptyList()

    fun clearLogs() { if (logFile.exists()) logFile.delete() }

    private fun appendLog(tag: String, msg: String) {
        val ts = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        logFile.appendText("[$ts] $tag: $msg\n")
    }
}
