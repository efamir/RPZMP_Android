package ua.kpi.geothermal.pz25

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GeothermalSuiteTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setup() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun unitTestClassifiesAndCalculatesCarnotEfficiency() {
        assertEquals("Штатний режим", GeothermalAnalyzer.classifyStatus(210.0))
        assertEquals("Критичне навантаження", GeothermalAnalyzer.classifyStatus(252.0))
        assertTrue(GeothermalAnalyzer.calculateEfficiency(220.0, 70.0) > 30.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unitTestRejectsInvalidTemperatures() {
        GeothermalAnalyzer.calculateEfficiency(60.0, 80.0)
    }

    @Test
    fun integrationTestViewModelWithMockSource() = runTest {
        val fakeSource = object : WellStatsSource {
            override suspend fun loadLatest(peak: Boolean) = WellStatus("Тестова свердловина", 250.0, 61.0, true)
        }
        val vm = MonitorViewModel(fakeSource)
        vm.load(peak = true)
        advanceUntilIdle()
        assertEquals("Тестова свердловина", vm.state.value.name)
        assertEquals(61.0, vm.state.value.powerMw, 0.01)
    }
}
