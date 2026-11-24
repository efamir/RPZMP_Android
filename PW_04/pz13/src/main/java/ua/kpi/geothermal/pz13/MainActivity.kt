package ua.kpi.geothermal.pz13

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.launch
import kotlin.math.round

data class CombinedTelemetry(
    val tempC: Double = 210.0,
    val pressureBar: Double = 24.5,
    val estimatedMw: Double = 32.1,
    val status: String = "Активний потік",
    val history: List<String> = emptyList()
)

/** ViewModel з холодним і гарячим Flow, combine, filter, map та retry (ПЗ 13). */
class FlowViewModel : ViewModel() {
    private val _state = MutableStateFlow(CombinedTelemetry())
    val state: StateFlow<CombinedTelemetry> = _state.asStateFlow()

    // Гарячий потік для ручної або постійної генерації подій тиску
    private val hotPressureEvents = MutableSharedFlow<Double>(replay = 1)
    @Volatile private var failNextEmit = false

    init {
        startHotProducer()
        collectCombinedFlows()
    }

    private fun startHotProducer() {
        viewModelScope.launch {
            var p = 24.0
            while (true) {
                hotPressureEvents.emit(round(p * 10.0) / 10.0)
                p = if (p >= 31.0) 23.0 else p + 1.2
                delay(900)
            }
        }
    }

    private fun coldTemperatureFlow(): Flow<Double> = flow {
        var t = 202.0
        while (true) {
            if (failNextEmit) {
                failNextEmit = false
                throw IllegalStateException("Збій датчика температури")
            }
            emit(round(t * 10.0) / 10.0)
            t = if (t >= 250.0) 198.0 else t + 4.5
            delay(900)
        }
    }

    fun triggerErrorRecovery() {
        failNextEmit = true
    }

    private fun collectCombinedFlows() {
        viewModelScope.launch {
            coldTemperatureFlow()
                .filter { it >= 180.0 }
                .map { it }
                .retry(2) {
                    _state.value = _state.value.copy(status = "Автоматичне відновлення (retry)...")
                    delay(400)
                    true
                }
                .combine(hotPressureEvents) { temp, press ->
                    val power = round(((temp - 70.0) * press * 0.011) * 10.0) / 10.0
                    Triple(temp, press, power)
                }
                .catch { e ->
                    _state.value = _state.value.copy(status = "Помилка: ${e.message}")
                }
                .collect { (temp, press, power) ->
                    val line = "T=$temp °C | P=$press бар -> $power МВт"
                    val updatedHist = (listOf(line) + _state.value.history).take(6)
                    _state.value = CombinedTelemetry(temp, press, power, "Потік активний (combine)", updatedHist)
                }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme { Surface(modifier = Modifier.fillMaxSize()) { FlowScreen() } }
        }
    }
}

@Composable
fun FlowScreen(vm: FlowViewModel = viewModel()) {
    val st by vm.state.collectAsState()
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Flow та Coroutines ГеоТЕС (ПЗ 13)", style = MaterialTheme.typography.headlineSmall)
        Text("Статус: ${st.status}")

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Температура (холодний Flow): ${st.tempC} °C")
                Text("Тиск (гарячий SharedFlow): ${st.pressureBar} бар")
                Text("Оцінка потужності (combine): ${st.estimatedMw} МВт", style = MaterialTheme.typography.titleMedium)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.triggerErrorRecovery() }, modifier = Modifier.weight(1f)) {
                Text("Симулювати збій + retry")
            }
        }

        Text("Журнал комбінованих подій:", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(st.history) { row -> Text(row, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
