package ua.kpi.geothermal.pz07

import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.geothermal.pz07.model.GeothermalModelCalculator

class GeothermalModelTest {
    @Test
    fun computesValidSummary() {
        val res = GeothermalModelCalculator.compute("Well-1", 130.0, 220.0)
        assertTrue(res.isSuccess)
        assertTrue(res.getOrThrow().electricPowerMw > 10.0)
    }

    @Test
    fun failsOnLowTemperature() {
        val res = GeothermalModelCalculator.compute("Well-1", 130.0, 60.0)
        assertTrue(res.isFailure)
    }
}
