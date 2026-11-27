package ua.kpi.geothermal.rgr

import org.junit.Assert.assertEquals
import org.junit.Test
import ua.kpi.geothermal.rgr.data.repository.GeothermalRgrRepository

class RgrRepositoryTest {
    @Test
    fun calculatesGeothermalThermalPowerCorrectly() {
        val thermal = GeothermalRgrRepository.calculateThermalPowerMw(150.0, 220.0, 70.0)
        // 150 * 4.186 * 150 / 1000 = 94.185 -> 94.19
        assertEquals(94.19, thermal, 0.01)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidTemperatureDelta() {
        GeothermalRgrRepository.calculateThermalPowerMw(100.0, 60.0, 80.0)
    }
}
