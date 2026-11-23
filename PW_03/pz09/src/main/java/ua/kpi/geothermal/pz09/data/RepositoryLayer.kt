package ua.kpi.geothermal.pz09.data

import kotlinx.coroutines.delay

/** Показник телеметрії геотермальної установки. */
data class GeothermalUnitRecord(
    val id: String,
    val name: String,
    val type: String,
    val powerMw: Double,
    val tempC: Double
)

interface GeothermalDataSource {
    suspend fun fetchUnits(): List<GeothermalUnitRecord>
}

/** Локальне джерело даних (кеш у пам'яті). */
class LocalGeothermalDataSource : GeothermalDataSource {
    private var cache: List<GeothermalUnitRecord> = listOf(
        GeothermalUnitRecord("G-1", "Свердловина №1 (кеш)", "Видобувна", 26.4, 205.0),
        GeothermalUnitRecord("G-2", "Турбіна №1 (кеш)", "Генерація", 41.2, 222.0)
    )

    override suspend fun fetchUnits(): List<GeothermalUnitRecord> = cache

    fun saveAll(items: List<GeothermalUnitRecord>) {
        cache = items
    }
}

/** Віддалене джерело телеметрії (імітація SCADA-сервера). */
class RemoteGeothermalDataSource : GeothermalDataSource {
    var simulateFailure: Boolean = false

    override suspend fun fetchUnits(): List<GeothermalUnitRecord> {
        delay(250)
        if (simulateFailure) throw IllegalStateException("Сервер телеметрії тимчасово недоступний")
        return listOf(
            GeothermalUnitRecord("G-1", "Свердловина №1", "Видобувна", 28.5, 210.0),
            GeothermalUnitRecord("G-2", "Турбіна №1", "Генерація", 46.8, 228.0),
            GeothermalUnitRecord("G-3", "Свердловина №2", "Видобувна", 35.1, 242.0),
            GeothermalUnitRecord("G-4", "Сепаратор пари", "Підготовка", 18.0, 198.0)
        )
    }
}

/**
 * Репозиторій агрегує локальне та віддалене джерела даних, кешує результат
 * та обчислює зведену статистику для ViewModel (ПЗ 9).
 */
class GeothermalRepository(
    private val local: LocalGeothermalDataSource = LocalGeothermalDataSource(),
    private val remote: RemoteGeothermalDataSource = RemoteGeothermalDataSource()
) {
    suspend fun loadUnits(forceRefresh: Boolean, simulateError: Boolean = false): Pair<List<GeothermalUnitRecord>, String> {
        remote.simulateFailure = simulateError
        if (!forceRefresh) {
            return local.fetchUnits() to "Дані з локального кешу"
        }
        return try {
            val fresh = remote.fetchUnits()
            local.saveAll(fresh)
            fresh to "Оновлено з віддаленого джерела"
        } catch (e: Exception) {
            local.fetchUnits() to "Помилка мережі (${e.message}), показано кеш"
        }
    }

    fun averagePower(items: List<GeothermalUnitRecord>): Double =
        if (items.isEmpty()) 0.0 else kotlin.math.round(items.map { it.powerMw }.average() * 10.0) / 10.0
}
