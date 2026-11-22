package ua.kpi.geothermal.pz08.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.geothermal.pz08.data.GeothermalDatabase
import ua.kpi.geothermal.pz08.data.GeothermalRepository
import ua.kpi.geothermal.pz08.data.MeasurementEntity
import ua.kpi.geothermal.pz08.data.SortBy
import ua.kpi.geothermal.pz08.data.WellEntity

data class RoomScreenState(
    val wells: List<WellEntity> = emptyList(),
    val measurements: List<MeasurementEntity> = emptyList(),
    val filterWellId: Long = 0L,
    val sortBy: SortBy = SortBy.POWER_DESC
)

/** ViewModel для реактивного керування базою даних Room (ПЗ 8). */
@OptIn(ExperimentalCoroutinesApi::class)
class RoomViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = GeothermalRepository(GeothermalDatabase.getInstance(application).dao())
    private val filterWellId = MutableStateFlow(0L)
    private val sortBy = MutableStateFlow(SortBy.POWER_DESC)

    init {
        viewModelScope.launch { repo.ensureSeedData() }
    }

    private val filteredMeasurements = combine(filterWellId, sortBy) { f, s -> f to s }
        .flatMapLatest { (f, s) -> repo.observeMeasurements(f, s) }

    val state: StateFlow<RoomScreenState> = combine(
        repo.observeWells(),
        filteredMeasurements,
        filterWellId,
        sortBy
    ) { wells, items, f, s ->
        RoomScreenState(wells, items, f, s)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RoomScreenState())

    fun setFilter(wellId: Long) { filterWellId.value = wellId }
    fun toggleSort() {
        sortBy.value = if (sortBy.value == SortBy.POWER_DESC) SortBy.TEMP_DESC else SortBy.POWER_DESC
    }

    fun addRecord(wellId: Long, tempInput: String, powerInput: String) {
        val t = tempInput.toDoubleOrNull() ?: return
        val p = powerInput.toDoubleOrNull() ?: return
        viewModelScope.launch { repo.addMeasurement(wellId, t, p, 26.5) }
    }

    fun deleteRecord(item: MeasurementEntity) {
        viewModelScope.launch { repo.deleteMeasurement(item) }
    }
}
