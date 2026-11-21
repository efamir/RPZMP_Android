package ua.kpi.geothermal.pz01

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.geothermal.pz01.model.GeothermalTelemetrySimulator
import ua.kpi.geothermal.pz01.model.OperationMode
import kotlin.random.Random

class GeothermalMetricsTest {
    @Test
    fun nextNominalMetricsStayWithinNominalRange() {
        val start = GeothermalTelemetrySimulator.initial()
        val updated = GeothermalTelemetrySimulator.next(start, OperationMode.NOMINAL, Random(42))
        assertEquals(1, updated.updateCount)
        assertTrue(updated.electricPowerMw in 42.0f..56.0f)
        assertTrue(updated.fluidTempC in 195.0f..228.0f)
        assertTrue(updated.wellPressureBar in 21.0f..27.5f)
    }

    @Test
    fun nextPeakMetricsStayWithinPeakRange() {
        val start = GeothermalTelemetrySimulator.initial()
        val updated = GeothermalTelemetrySimulator.next(start, OperationMode.PEAK, Random(7))
        assertEquals(OperationMode.PEAK, updated.mode)
        assertTrue(updated.electricPowerMw in 58.0f..74.0f)
        assertTrue(updated.fluidTempC in 230.0f..262.0f)
    }
}
