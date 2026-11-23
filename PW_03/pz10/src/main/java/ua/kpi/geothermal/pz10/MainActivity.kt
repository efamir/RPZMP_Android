package ua.kpi.geothermal.pz10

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ua.kpi.geothermal.pz10.api.RetrofitFactory
import ua.kpi.geothermal.pz10.api.WellApiDto

data class RestUiState(
    val items: List<WellApiDto> = emptyList(),
    val statusNote: String = "Готово",
    val totalPowerMw: Double = 0.0,
    val onlyActive: Boolean = false
)

class RestViewModel : ViewModel() {
    private var cached: List<WellApiDto> = emptyList()
    private val _state = MutableStateFlow(RestUiState())
    val state: StateFlow<RestUiState> = _state.asStateFlow()

    init { fetchWithRetry(failFirst = false) }

    fun fetchWithRetry(failFirst: Boolean) {
        viewModelScope.launch {
            RetrofitFactory.mockInterceptor.forceErrorOnce = failFirst
            var attempts = 0
            while (attempts < 2) {
                attempts++
                try {
                    val resp = RetrofitFactory.api.getWells()
                    cached = resp.items
                    val note = if (attempts > 1) "Отримано після retry (спроба #$attempts)" else "Завантажено через Retrofit+Gson"
                    publish(note = note)
                    return@launch
                } catch (e: Exception) {
                    if (attempts < 2) {
                        _state.value = _state.value.copy(statusNote = "Збій 503, повторна спроба...")
                        delay(300)
                    } else {
                        publish(note = "Помилка API, показано офлайн-кеш")
                    }
                }
            }
        }
    }

    fun toggleFilter() = publish(onlyActive = !_state.value.onlyActive)

    private fun publish(onlyActive: Boolean = _state.value.onlyActive, note: String = _state.value.statusNote) {
        val list = if (onlyActive) cached.filter { it.status == "Активна" } else cached
        val total = kotlin.math.round(list.sumOf { it.powerMw } * 10.0) / 10.0
        _state.value = RestUiState(list, note, total, onlyActive)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme { Surface(modifier = Modifier.fillMaxSize()) { RestScreen() } }
        }
    }
}

@Composable
fun RestScreen(vm: RestViewModel = viewModel()) {
    val st by vm.state.collectAsState()
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("REST API: Retrofit + Gson (ПЗ 10)", style = MaterialTheme.typography.headlineSmall)
        Text("${st.statusNote} • Сумарно: ${st.totalPowerMw} МВт")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.fetchWithRetry(failFirst = false) }, modifier = Modifier.weight(1f)) {
                Text("GET /wells")
            }
            OutlinedButton(onClick = { vm.fetchWithRetry(failFirst = true) }, modifier = Modifier.weight(1f)) {
                Text("Тест Retry")
            }
        }

        OutlinedButton(onClick = { vm.toggleFilter() }, modifier = Modifier.fillMaxWidth()) {
            Text(if (st.onlyActive) "Фільтр: Тільки активні" else "Фільтр: Усі свердловини")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(st.items, key = { it.id }) { w ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${w.name} [${w.status}] — ${w.powerMw} МВт")
                        Text("T = ${w.metrics.temperatureC} °C, тиск = ${w.metrics.pressureBar} бар", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
