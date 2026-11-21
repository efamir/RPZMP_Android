package ua.kpi.geothermal.pz01.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/** Режим експлуатації геотермального енергоблоку. */
enum class OperationMode(val title: String, val loadRangeMw: ClosedFloatingPointRange<Float>) {
    NOMINAL("Номінальний режим", 42.0f..56.0f),
    PEAK("Пікове навантаження", 58.0f..74.0f)
}

/** Стан телеметрії геотермальної електростанції (Варіант 7). */
data class GeothermalMetrics(
    val electricPowerMw: Float = 48.5f,
    val fluidTempC: Float = 212.4f,
    val wellPressureBar: Float = 24.8f,
    val mode: OperationMode = OperationMode.NOMINAL,
    val updateCount: Int = 0,
    val lastUpdatedTime: String = "00:00:00"
)

/** Генератор реалістичної телеметрії для обраного режиму роботи станції. */
object GeothermalTelemetrySimulator {
    const val MAX_CAPACITY_MW = 80.0f

    fun initial(): GeothermalMetrics = GeothermalMetrics(
        electricPowerMw = 48.5f,
        fluidTempC = 212.4f,
        wellPressureBar = 24.8f,
        mode = OperationMode.NOMINAL,
        updateCount = 0,
        lastUpdatedTime = "Стартовий замір"
    )

    fun next(current: GeothermalMetrics, mode: OperationMode = current.mode, random: Random = Random.Default): GeothermalMetrics {
        val power = randomFloat(mode.loadRangeMw.start, mode.loadRangeMw.endInclusive, random)
        val tempRange = if (mode == OperationMode.NOMINAL) 195.0f..228.0f else 230.0f..262.0f
        val pressureRange = if (mode == OperationMode.NOMINAL) 21.0f..27.5f else 28.0f..35.0f

        val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return GeothermalMetrics(
            electricPowerMw = power,
            fluidTempC = randomFloat(tempRange.start, tempRange.endInclusive, random),
            wellPressureBar = randomFloat(pressureRange.start, pressureRange.endInclusive, random),
            mode = mode,
            updateCount = current.updateCount + 1,
            lastUpdatedTime = formatter.format(Date())
        )
    }

    private fun randomFloat(min: Float, max: Float, random: Random): Float {
        val raw = min + random.nextFloat() * (max - min)
        return kotlin.math.round(raw * 10f) / 10f
    }
}
