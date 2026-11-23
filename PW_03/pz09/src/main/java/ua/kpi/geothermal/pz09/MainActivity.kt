package ua.kpi.geothermal.pz09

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ua.kpi.geothermal.pz09.data.GeothermalRepository
import ua.kpi.geothermal.pz09.data.GeothermalUnitRecord

data class RepoUiState(
    val units: List<GeothermalUnitRecord> = emptyList(),
    val sourceNote: String = "",
    val averagePowerMw: Double = 0.0,
    val typeFilter: String = "Усі",
    val sortByPower: Boolean = true
)

class RepoViewModel : ViewModel() {
    private val repo = GeothermalRepository()
    private var allItems: List<GeothermalUnitRecord> = emptyList()
    private val _state = MutableStateFlow(RepoUiState())
    val state: StateFlow<RepoUiState> = _state.asStateFlow()

    init { refresh(force = true) }

    fun refresh(force: Boolean, simulateError: Boolean = false) {
        viewModelScope.launch {
            val (items, note) = repo.loadUnits(force, simulateError)
            allItems = items
            emitFiltered(note = note)
        }
    }

    fun setFilter(type: String) = emitFiltered(filter = type)
    fun toggleSort() = emitFiltered(sortByPower = !_state.value.sortByPower)

    private fun emitFiltered(
        filter: String = _state.value.typeFilter,
        sortByPower: Boolean = _state.value.sortByPower,
        note: String = _state.value.sourceNote
    ) {
        val filtered = allItems.filter { filter == "Усі" || it.type == filter }
        val sorted = if (sortByPower) filtered.sortedByDescending { it.powerMw } else filtered.sortedBy { it.name }
        _state.value = RepoUiState(sorted, note, repo.averagePower(sorted), filter, sortByPower)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) { RepoScreen() }
            }
        }
    }
}

@Composable
fun RepoScreen(vm: RepoViewModel = viewModel()) {
    val st by vm.state.collectAsState()
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Repository та Data Source (ПЗ 9)", style = MaterialTheme.typography.headlineSmall)
        Text("${st.sourceNote} • Середня P = ${st.averagePowerMw} МВт", style = MaterialTheme.typography.bodyMedium)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.refresh(force = true) }, modifier = Modifier.weight(1f)) {
                Text("Оновити з сервера")
            }
            OutlinedButton(onClick = { vm.refresh(force = true, simulateError = true) }, modifier = Modifier.weight(1f)) {
                Text("Збій мережі")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Усі", "Видобувна", "Генерація").forEach { f ->
                if (st.typeFilter == f) {
                    Button(onClick = { vm.setFilter(f) }, modifier = Modifier.weight(1f)) { Text(f, maxLines = 1) }
                } else {
                    OutlinedButton(onClick = { vm.setFilter(f) }, modifier = Modifier.weight(1f)) { Text(f, maxLines = 1) }
                }
            }
        }

        OutlinedButton(onClick = { vm.toggleSort() }, modifier = Modifier.fillMaxWidth()) {
            Text(if (st.sortByPower) "Сортування: Потужність ↓" else "Сортування: Назва A–Я")
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(st.units, key = { it.id }) { u ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${u.name} (${u.type})")
                        Text("Потужність: ${u.powerMw} МВт • T = ${u.tempC} °C", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
