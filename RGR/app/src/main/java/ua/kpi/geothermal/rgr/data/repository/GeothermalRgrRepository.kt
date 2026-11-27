package ua.kpi.geothermal.rgr.data.repository

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import ua.kpi.geothermal.rgr.data.local.ReadingEntity
import ua.kpi.geothermal.rgr.data.local.RgrGeothermalDao
import ua.kpi.geothermal.rgr.data.local.WellEntity
import ua.kpi.geothermal.rgr.data.remote.RgrRetrofitClient
import ua.kpi.geothermal.rgr.data.remote.RgrTelemetryApi
import kotlin.math.round

/** Репозиторій РГР: поєднує Room Database, Retrofit API та потік live-телеметрії Flow. */
class GeothermalRgrRepository(
    private val dao: RgrGeothermalDao,
    private val api: RgrTelemetryApi = RgrRetrofitClient.api
) {
    fun observeWells(): Flow<List<WellEntity>> = dao.observeWells()
    fun observeReadings(): Flow<List<ReadingEntity>> = dao.observeReadings()

    suspend fun ensureSeeded() {
        if (dao.countWells() > 0) return
        val w1 = dao.insertWell(WellEntity(name = "Свердловина А", lat = 48.20, lon = 22.64, status = "Активна"))
        val w2 = dao.insertWell(WellEntity(name = "Свердловина Б", lat = 48.44, lon = 22.71, status = "Активна"))
        val w3 = dao.insertWell(WellEntity(name = "Свердловина В", lat = 48.62, lon = 22.30, status = "Резерв"))
        dao.insertReading(ReadingEntity(wellId = w1, temperatureC = 210.0, pressureBar = 24.5, powerMw = 29.8))
        dao.insertReading(ReadingEntity(wellId = w2, temperatureC = 246.0, pressureBar = 31.2, powerMw = 41.4))
        dao.insertReading(ReadingEntity(wellId = w3, temperatureC = 182.0, pressureBar = 19.0, powerMw = 16.5))
    }

    suspend fun syncFromApi(): Int {
        val resp = api.fetchTelemetry()
        val firstWellId = 1L
        resp.readings.forEach { r ->
            dao.insertReading(ReadingEntity(wellId = firstWellId, temperatureC = r.temperatureC, pressureBar = r.pressureBar, powerMw = r.powerMw))
        }
        return resp.readings.size
    }

    suspend fun addReading(wellId: Long, tempC: Double, pressureBar: Double, powerMw: Double) {
        dao.insertReading(ReadingEntity(wellId = wellId, temperatureC = tempC, pressureBar = pressureBar, powerMw = powerMw))
    }

    suspend fun deleteReading(item: ReadingEntity) = dao.deleteReading(item)

    /** Реактивний потік реального часу для модуля моніторингу. */
    fun liveTelemetryFlow(): Flow<Triple<Double, Double, Double>> = flow {
        var temp = 212.0
        var press = 24.5
        while (true) {
            val power = round(((temp - 70.0) * press * 0.011) * 10.0) / 10.0
            emit(Triple(round(temp * 10.0) / 10.0, round(press * 10.0) / 10.0, power))
            temp = if (temp >= 248.0) 205.0 else temp + 4.0
            press = if (press >= 31.5) 23.5 else press + 0.8
            delay(1000)
        }
    }

    companion object {
        fun calculateThermalPowerMw(flowKgS: Double, inletC: Double, outletC: Double): Double {
            require(flowKgS > 0 && inletC > outletC) { "Некоректні вхідні параметри" }
            return round((flowKgS * 4.186 * (inletC - outletC) / 1000.0) * 100.0) / 100.0
        }
    }
}
