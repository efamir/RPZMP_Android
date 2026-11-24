package ua.kpi.geothermal.pz15

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class StationBlock(
    val id: String,
    val name: String,
    val category: String,
    val status: String,
    val powerMw: Double,
    val tempC: Double
)

data class FilterListState(
    val query: String = "",
    val category: String = "Усі",
    val onlyActive: Boolean = false,
    val sortByPower: Boolean = true,
    val selectedId: String? = null,
    val visibleItems: List<StationBlock> = emptyList()
)

class FilterListViewModel : ViewModel() {
    private val catalog = listOf(
        StationBlock("B1", "Свердловина Альфа", "Свердловина", "Активний", 28.5, 212.0),
        StationBlock("B2", "Свердловина Бета", "Свердловина", "Активний", 41.0, 248.0),
        StationBlock("B3", "Турбогенератор Т-1", "Турбіна", "Активний", 54.2, 232.0),
        StationBlock("B4", "Турбогенератор Т-2", "Турбіна", "Резерв", 15.0, 175.0),
        StationBlock("B5", "Теплообмінник Омега", "Контур", "Активний", 22.8, 196.0)
    )

    private val _state = MutableStateFlow(FilterListState())
    val state: StateFlow<FilterListState> = _state.asStateFlow()

    init { apply(FilterListState()) }

    fun onQuery(q: String) = apply(_state.value.copy(query = q))
    fun onCategory(c: String) = apply(_state.value.copy(category = c))
    fun toggleActive() = apply(_state.value.copy(onlyActive = !_state.value.onlyActive))
    fun toggleSort() = apply(_state.value.copy(sortByPower = !_state.value.sortByPower))
    fun select(id: String) = apply(_state.value.copy(selectedId = if (_state.value.selectedId == id) null else id))

    private fun apply(next: FilterListState) {
        val filtered = catalog.filter { item ->
            (next.query.isBlank() || item.name.contains(next.query, ignoreCase = true)) &&
                (next.category == "Усі" || item.category == next.category) &&
                (!next.onlyActive || item.status == "Активний")
        }
        val sorted = if (next.sortByPower) filtered.sortedByDescending { it.powerMw } else filtered.sortedBy { it.name }
        _state.value = next.copy(visibleItems = sorted)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { FilterListScreen() } } }
    }
}

@Composable
fun FilterListScreen(vm: FilterListViewModel = viewModel()) {
    val st by vm.state.collectAsState()
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Пошук і фільтрація ГеоТЕС (ПЗ 15)", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = st.query,
            onValueChange = { vm.onQuery(it) },
            label = { Text("Пошук за назвою") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Усі", "Свердловина", "Турбіна").forEach { cat ->
                if (st.category == cat) {
                    Button(onClick = { vm.onCategory(cat) }, modifier = Modifier.weight(1f)) { Text(cat, maxLines = 1) }
                } else {
                    OutlinedButton(onClick = { vm.onCategory(cat) }, modifier = Modifier.weight(1f)) { Text(cat, maxLines = 1) }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.toggleActive() }, modifier = Modifier.weight(1f)) {
                Text(if (st.onlyActive) "Статус: Активні" else "Статус: Усі")
            }
            OutlinedButton(onClick = { vm.toggleSort() }, modifier = Modifier.weight(1f)) {
                Text(if (st.sortByPower) "Сорт: P ↓" else "Сорт: A–Я")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(st.visibleItems, key = { it.id }) { item ->
                val isSel = st.selectedId == item.id
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { vm.select(item.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSel) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${item.name} • ${item.powerMw} МВт")
                        Text("${item.category} • ${item.status} • T = ${item.tempC} °C", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
