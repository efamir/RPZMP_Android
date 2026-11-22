package ua.kpi.geothermal.pz07.model

/** Вхідні та розраховані показники геотермального енергоблоку для MVVM. */
data class GeothermalSummary(
    val wellName: String,
    val flowKgPerSec: Double,
    val inletTempC: Double,
    val electricPowerMw: Double,
    val efficiencyPercent: Double
)

/** Стани асинхронного завантаження UI у ViewModel. */
sealed interface WellUiState {
    data object Idle : WellUiState
    data object Loading : WellUiState
    data class Success(val summary: GeothermalSummary) : WellUiState
    data class Error(val message: String) : WellUiState
}

object GeothermalModelCalculator {
    fun compute(wellName: String, flow: Double, tempC: Double): Result<GeothermalSummary> {
        if (flow <= 0.0 || tempC <= 75.0) {
            return Result.failure(IllegalArgumentException("Некоректні параметри свердловини (витрата > 0, T > 75 °C)"))
        }
        val thermalMw = flow * 4.186 * (tempC - 70.0) / 1000.0
        val eff = (1.0 - 343.15 / (tempC + 273.15)) * 100.0 * 0.72
        val electricMw = thermalMw * (eff / 100.0)
        return Result.success(
            GeothermalSummary(
                wellName = wellName,
                flowKgPerSec = flow,
                inletTempC = tempC,
                electricPowerMw = kotlin.math.round(electricMw * 100.0) / 100.0,
                efficiencyPercent = kotlin.math.round(eff * 10.0) / 10.0
            )
        )
    }
}
