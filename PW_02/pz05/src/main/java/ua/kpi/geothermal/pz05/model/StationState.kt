package ua.kpi.geothermal.pz05.model

/** Стан налаштувань оператора геотермальної станції, що синхронізується між екранами. */
data class StationSettings(
    val operatorName: String = "Оператор №1",
    val alertTempC: Int = 240
)

/** Розрахунок орієнтовної теплової потужності за температурою свердловини. */
fun estimateThermalPowerMw(tempC: Int): Int = ((tempC - 70) * 0.45).toInt().coerceAtLeast(10)
