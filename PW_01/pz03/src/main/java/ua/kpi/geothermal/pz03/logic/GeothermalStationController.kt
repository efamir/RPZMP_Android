package ua.kpi.geothermal.pz03.logic

import kotlin.math.round

/** Виробничі вузли геотермальної електростанції. */
enum class StationUnit(
    val title: String,
    val shortTitle: String,
    val baseFlowKgS: Double,
    val nominalTempC: Double
) {
    WELL_A("Свердловина А", "Свердл. А", 85.0, 205.0),
    WELL_B("Свердловина Б", "Свердл. Б", 115.0, 238.0),
    TURBINE_1("Турбіна №1", "Турбіна №1", 145.0, 224.0)
}

/** Стан керованої геотермальної установки. */
data class StationUiState(
    val selectedUnit: StationUnit = StationUnit.WELL_A,
    val valveOpenPercent: Int = 60,
    val coolingEnabled: Boolean = true,
    val steamFlowKgS: Double = 51.0,
    val turbineRpm: Int = 2640,
    val electricOutputMw: Double = 28.4,
    val statusText: String = "Штатний режим"
)

/**
 * Контролер бізнес-логіки керування геотермальною станцією (ПЗ 3).
 * Обчислює витрату пари, частоту обертання ротора, електричну потужність та стан безпеки.
 */
object GeothermalStationController {
    fun initial(): StationUiState = recalculate(
        unit = StationUnit.WELL_A,
        valvePercent = 60,
        coolingEnabled = true
    )

    fun selectUnit(state: StationUiState, unit: StationUnit): StationUiState =
        recalculate(unit, state.valveOpenPercent, state.coolingEnabled)

    fun adjustValve(state: StationUiState, deltaPercent: Int): StationUiState {
        val nextValve = (state.valveOpenPercent + deltaPercent).coerceIn(10, 100)
        return recalculate(state.selectedUnit, nextValve, state.coolingEnabled)
    }

    fun toggleCooling(state: StationUiState): StationUiState =
        recalculate(state.selectedUnit, state.valveOpenPercent, !state.coolingEnabled)

    fun reset(): StationUiState = initial()

    private fun recalculate(
        unit: StationUnit,
        valvePercent: Int,
        coolingEnabled: Boolean
    ): StationUiState {
        val valveFactor = valvePercent / 100.0
        val steamFlow = unit.baseFlowKgS * valveFactor
        val coolingBoost = if (coolingEnabled) 1.0 else 0.86
        val thermalFactor = (unit.nominalTempC - 65.0) / 150.0
        val powerMw = steamFlow * thermalFactor * 0.48 * coolingBoost
        val rpm = (1200 + (valvePercent * 24) - if (coolingEnabled) 0 else 180).coerceIn(900, 3600)

        val status = when {
            !coolingEnabled && valvePercent >= 80 -> "Увага: перегрів конденсатора"
            valvePercent >= 85 -> "Підвищене навантаження"
            valvePercent <= 25 -> "Мінімальний режим"
            else -> "Штатний режим"
        }

        return StationUiState(
            selectedUnit = unit,
            valveOpenPercent = valvePercent,
            coolingEnabled = coolingEnabled,
            steamFlowKgS = round1(steamFlow),
            turbineRpm = rpm,
            electricOutputMw = round1(powerMw),
            statusText = status
        )
    }

    private fun round1(v: Double): Double = round(v * 10.0) / 10.0
}
