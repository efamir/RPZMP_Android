package ua.kpi.geothermal.pz02

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.geothermal.pz02.logic.GeothermalCalculator
import ua.kpi.geothermal.pz02.logic.GeothermalParameters

class GeothermalCalculatorTest {
    @Test
    fun calculatesWellParametersAccurately() {
        val res = GeothermalCalculator.calculate(
            GeothermalParameters(120.0, 190.0, 70.0, 22.0)
        ).getOrThrow()
        assertEquals(60.28, res.thermalPowerMw, 0.01)
        assertEquals(13.26, res.electricPowerMw, 0.01)
        assertEquals(6, res.hourlyForecastMw.size)
    }

    @Test
    fun rejectsInvalidInputs() {
        assertTrue(GeothermalCalculator.calculate(GeothermalParameters(0.0, 190.0, 70.0, 20.0)).isFailure)
        assertTrue(GeothermalCalculator.calculate(GeothermalParameters(100.0, 80.0, 90.0, 20.0)).isFailure)
    }
}
