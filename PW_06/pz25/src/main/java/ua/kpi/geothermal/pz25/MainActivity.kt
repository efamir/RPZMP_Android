package ua.kpi.geothermal.pz25

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WellStatus(val name: String, val tempC: Double, val powerMw: Double, val isOverheat: Boolean)

interface WellStatsSource {
    suspend fun loadLatest(peak: Boolean): WellStatus
}

class DefaultWellStatsSource : WellStatsSource {
    override suspend fun loadLatest(peak: Boolean): WellStatus =
        if (peak) WellStatus("Свердловина Б", 252.0, 56.4, true)
        else WellStatus("Свердловина А", 206.0, 29.8, false)
}

object GeothermalAnalyzer {
    fun classifyStatus(tempC: Double): String = when {
        tempC >= 245.0 -> "Критичне навантаження"
        tempC >= 180.0 -> "Штатний режим"
        else -> "Знижена температура"
    }

    fun calculateEfficiency(inletC: Double, outletC: Double): Double {
        require(inletC > outletC) { "T входу має перевищувати T виходу" }
        return kotlin.math.round(((1.0 - (outletC + 273.15) / (inletC + 273.15)) * 100.0) * 10.0) / 10.0
    }
}

class MonitorViewModel(private val source: WellStatsSource = DefaultWellStatsSource()) : ViewModel() {
    private val _state = MutableStateFlow(WellStatus("Свердловина А", 206.0, 29.8, false))
    val state: StateFlow<WellStatus> = _state.asStateFlow()

    fun load(peak: Boolean) {
        viewModelScope.launch {
            _state.value = source.loadLatest(peak)
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { TestableScreen() } } }
    }
}

@Composable
fun TestableScreen(vm: MonitorViewModel = viewModel()) {
    val st by vm.state.collectAsState()
    val statusText = GeothermalAnalyzer.classifyStatus(st.tempC)

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Тестований монітор ГеоТЕС (ПЗ 25)", style = MaterialTheme.typography.headlineSmall)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${st.name} • ${st.powerMw} МВт")
                Text("Температура: ${st.tempC} °C")
                Text("Оцінка: $statusText")
            }
        }

        Button(onClick = { vm.load(peak = true) }, modifier = Modifier.fillMaxWidth()) {
            Text("Піковий режим")
        }
        OutlinedButton(onClick = { vm.load(peak = false) }, modifier = Modifier.fillMaxWidth()) {
            Text("Номінальний режим")
        }
    }
}
