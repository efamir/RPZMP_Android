package ua.kpi.geothermal.pz08.data

import kotlinx.coroutines.flow.Flow

enum class SortBy { POWER_DESC, TEMP_DESC }

/** Репозиторій для роботи з Room Database, початковим заповненням та агрегацією. */
class GeothermalRepository(private val dao: GeothermalDao) {
    fun observeWells(): Flow<List<WellEntity>> = dao.observeWells()

    fun observeMeasurements(wellIdFilter: Long, sortBy: SortBy): Flow<List<MeasurementEntity>> =
        when (sortBy) {
            SortBy.POWER_DESC -> dao.observeFilteredByPowerDesc(wellIdFilter)
            SortBy.TEMP_DESC -> dao.observeFilteredByTempDesc(wellIdFilter)
        }

    suspend fun ensureSeedData() {
        if (dao.countWells() > 0) return
        val w1 = dao.insertWell(WellEntity(name = "Свердловина А", zone = "Блок 1"))
        val w2 = dao.insertWell(WellEntity(name = "Свердловина Б", zone = "Блок 2"))
        dao.insertMeasurement(MeasurementEntity(ownerWellId = w1, temperatureC = 208.0, powerMw = 24.5, pressureBar = 23.2))
        dao.insertMeasurement(MeasurementEntity(ownerWellId = w1, temperatureC = 214.0, powerMw = 27.1, pressureBar = 24.8))
        dao.insertMeasurement(MeasurementEntity(ownerWellId = w2, temperatureC = 246.0, powerMw = 38.4, pressureBar = 31.0))
    }

    suspend fun addMeasurement(wellId: Long, tempC: Double, powerMw: Double, pressureBar: Double) {
        dao.insertMeasurement(
            MeasurementEntity(
                ownerWellId = wellId,
                temperatureC = tempC,
                powerMw = powerMw,
                pressureBar = pressureBar
            )
        )
    }

    suspend fun deleteMeasurement(item: MeasurementEntity) = dao.deleteMeasurement(item)
}
