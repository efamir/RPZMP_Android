package ua.kpi.geothermal.pz02.logic

import kotlin.math.round

data class GeothermalParameters(
    val flowRateKgPerSec: Double,
    val inletTempC: Double,
    val outletTempC: Double,
    val turbineEfficiencyPercent: Double
)

data class GeothermalResult(
    val thermalPowerMw: Double,
    val electricPowerMw: Double,
    val carnotEfficiencyPercent: Double,
    val dailyEnergyMwh: Double,
    val hourlyForecastMw: List<Pair<String, Float>>
)

/** Винесена логіка термодинамічних розрахунків геотермальної електростанції (ПЗ 2). */
object GeothermalCalculator {
    private const val SPECIFIC_HEAT_KJ_KG_K = 4.186
    private val FORECAST_FACTORS = listOf(
        "00:00" to 0.88f, "04:00" to 0.84f, "08:00" to 0.96f,
        "12:00" to 1.00f, "16:00" to 1.03f, "20:00" to 0.95f
    )

    fun calculate(params: GeothermalParameters): Result<GeothermalResult> {
        if (params.flowRateKgPerSec <= 0.0) {
            return Result.failure(IllegalArgumentException("Витрата має бути > 0 кг/с"))
        }
        if (params.inletTempC <= params.outletTempC) {
            return Result.failure(IllegalArgumentException("T входу має бути більшою за T виходу"))
        }
        if (params.turbineEfficiencyPercent !in 1.0..95.0) {
            return Result.failure(IllegalArgumentException("ККД має бути в межах 1–95%"))
        }

        val thermalMw = params.flowRateKgPerSec * SPECIFIC_HEAT_KJ_KG_K *
            (params.inletTempC - params.outletTempC) / 1000.0
        val electricMw = thermalMw * (params.turbineEfficiencyPercent / 100.0)
        val carnot = (1.0 - (params.outletTempC + 273.15) / (params.inletTempC + 273.15)) * 100.0
        val daily = electricMw * 24.0
        val forecast = FORECAST_FACTORS.map { (h, k) -> h to round2(electricMw * k).toFloat() }

        return Result.success(
            GeothermalResult(round2(thermalMw), round2(electricMw), round2(carnot), round2(daily), forecast)
        )
    }

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0
}
