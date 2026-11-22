package ua.kpi.geothermal.pz08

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.geothermal.pz08.data.SortBy
import ua.kpi.geothermal.pz08.viewmodel.RoomViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RoomScreen()
                }
            }
        }
    }
}

@Composable
fun RoomScreen(vm: RoomViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    var tempInput by remember { mutableStateOf("235.0") }
    var powerInput by remember { mutableStateOf("34.2") }
    val firstWellId = state.wells.firstOrNull()?.wellId ?: 1L
    val wellNames = state.wells.associate { it.wellId to it.name }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("База даних Room ГеоТЕС (ПЗ 8)", style = MaterialTheme.typography.headlineSmall)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = tempInput,
                onValueChange = { tempInput = it },
                label = { Text("T (°C)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = powerInput,
                onValueChange = { powerInput = it },
                label = { Text("P (МВт)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.addRecord(if (state.filterWellId > 0) state.filterWellId else firstWellId, tempInput, powerInput) },
                modifier = Modifier.weight(1f)
            ) { Text("Додати замір") }
            OutlinedButton(
                onClick = { vm.toggleSort() },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (state.sortBy == SortBy.POWER_DESC) "Сорт: Потужність" else "Сорт: T °C")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterBtn("Усі", state.filterWellId == 0L, Modifier.weight(1f)) { vm.setFilter(0L) }
            state.wells.forEach { w ->
                FilterBtn(w.name.replace("Свердловина ", "Св."), state.filterWellId == w.wellId, Modifier.weight(1f)) {
                    vm.setFilter(w.wellId)
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.measurements, key = { it.id }) { m ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${wellNames[m.ownerWellId] ?: "Свердловина"} • ${m.powerMw} МВт")
                            Text("T = ${m.temperatureC} °C, тиск = ${m.pressureBar} бар", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { vm.deleteRecord(m) }) { Text("Видалити") }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterBtn(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    if (active) {
        Button(onClick = onClick, modifier = modifier) { Text(label, maxLines = 1) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) { Text(label, maxLines = 1) }
    }
}
