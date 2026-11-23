package ua.kpi.geothermal.pz09

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.runBlocking
import ua.kpi.geothermal.pz09.data.GeothermalRepository

class RepositoryTest {
    @Test
    fun fallsBackToCacheOnRemoteFailure() = runBlocking {
        val repo = GeothermalRepository()
        val (items, note) = repo.loadUnits(forceRefresh = true, simulateError = true)
        assertTrue(items.isNotEmpty())
        assertTrue(note.contains("кеш"))
    }

    @Test
    fun refreshesAndAggregatesAveragePower() = runBlocking {
        val repo = GeothermalRepository()
        val (items, _) = repo.loadUnits(forceRefresh = true, simulateError = false)
        assertEquals(4, items.size)
        assertTrue(repo.averagePower(items) > 30.0)
    }
}
