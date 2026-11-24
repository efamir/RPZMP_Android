package ua.kpi.geothermal.pz13

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FlowCombineTest {
    @Test
    fun combinesTemperatureAndPressureFlows() = runBlocking {
        val tempFlow = flowOf(210.0)
        val pressFlow = flowOf(25.0)
        val power = tempFlow.combine(pressFlow) { t, p -> (t - 70.0) * p * 0.011 }.first()
        assertEquals(38.5, power, 0.01)
    }
}
