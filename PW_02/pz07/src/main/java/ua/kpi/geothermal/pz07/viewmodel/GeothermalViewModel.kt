package ua.kpi.geothermal.pz07.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ua.kpi.geothermal.pz07.model.GeothermalModelCalculator
import ua.kpi.geothermal.pz07.model.WellUiState

/**
 * ViewModel архітектури MVVM (ПЗ 7): зберігає реактивний потік StateFlow
 * та виконує асинхронний перерахунок через Kotlin coroutines.
 */
class GeothermalViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<WellUiState>(
        WellUiState.Success(GeothermalModelCalculator.compute("Свердловина А", 120.0, 210.0).getOrThrow())
    )
    val uiState: StateFlow<WellUiState> = _uiState.asStateFlow()

    fun calculateAsync(wellName: String, flowInput: String, tempInput: String, simulateDelayMs: Long = 350L) {
        val flow = flowInput.toDoubleOrNull()
        val temp = tempInput.toDoubleOrNull()
        if (flow == null || temp == null) {
            _uiState.value = WellUiState.Error("Введіть числові значення витрати та температури.")
            return
        }
        viewModelScope.launch {
            _uiState.value = WellUiState.Loading
            if (simulateDelayMs > 0) delay(simulateDelayMs)
            GeothermalModelCalculator.compute(wellName, flow, temp)
                .onSuccess { _uiState.value = WellUiState.Success(it) }
                .onFailure { _uiState.value = WellUiState.Error(it.message ?: "Помилка розрахунку") }
        }
    }
}
