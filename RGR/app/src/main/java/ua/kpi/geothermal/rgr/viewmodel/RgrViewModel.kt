package ua.kpi.geothermal.rgr.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.kpi.geothermal.rgr.data.local.ReadingEntity
import ua.kpi.geothermal.rgr.data.local.RgrDatabase
import ua.kpi.geothermal.rgr.data.local.WellEntity
import ua.kpi.geothermal.rgr.data.repository.GeothermalRgrRepository

data class RgrUiState(
    val wells: List<WellEntity> = emptyList(),
    val readings: List<ReadingEntity> = emptyList(),
    val liveTempC: Double = 212.0,
    val livePressureBar: Double = 24.5,
    val livePowerMw: Double = 38.3,
    val statusNote: String = "Система готова"
)

class RgrViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = GeothermalRgrRepository(RgrDatabase.getInstance(application).dao())
    private val liveTriple = MutableStateFlow(Triple(212.0, 24.5, 38.3))
    private val statusNote = MutableStateFlow("Локальна база та API активні")

    init {
        viewModelScope.launch { repo.ensureSeeded() }
        viewModelScope.launch {
            repo.liveTelemetryFlow().collect { liveTriple.value = it }
        }
    }

    val state: StateFlow<RgrUiState> = combine(
        repo.observeWells(),
        repo.observeReadings(),
        liveTriple,
        statusNote
    ) { wells, readings, live, note ->
        RgrUiState(wells, readings, live.first, live.second, live.third, note)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RgrUiState())

    fun syncApi() {
        viewModelScope.launch {
            runCatching { repo.syncFromApi() }
                .onSuccess { count -> statusNote.value = "Синхронізовано з REST API ($count зап.)" }
                .onFailure { statusNote.value = "Помилка API: ${it.message}" }
        }
    }

    fun addReading(tempInput: String, powerInput: String) {
        val t = tempInput.toDoubleOrNull() ?: return
        val p = powerInput.toDoubleOrNull() ?: return
        val wId = state.value.wells.firstOrNull()?.wellId ?: 1L
        viewModelScope.launch {
            repo.addReading(wId, t, 26.0, p)
            statusNote.value = "Додано замір до Room ($p МВт)"
        }
    }

    fun deleteReading(item: ReadingEntity) {
        viewModelScope.launch { repo.deleteReading(item) }
    }
}
