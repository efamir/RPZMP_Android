package ua.kpi.geothermal.pz07.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.kpi.geothermal.pz07.model.WellUiState
import ua.kpi.geothermal.pz07.viewmodel.GeothermalViewModel

/** Екран MVVM-застосунку з підпискою на StateFlow (ПЗ 7). */
@Composable
fun MvvmDashboardScreen(vm: GeothermalViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    var wellName by remember { mutableStateOf("Свердловина А") }
    var flow by remember { mutableStateOf("120.0") }
    var temp by remember { mutableStateOf("210.0") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("MVVM Моніторинг ГеоТЕС (ПЗ 7)", style = MaterialTheme.typography.headlineSmall)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    wellName = "Свердловина А"; flow = "120.0"; temp = "210.0"
                    vm.calculateAsync(wellName, flow, temp)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Блок А") }
            OutlinedButton(
                onClick = {
                    wellName = "Свердловина Б"; flow = "175.0"; temp = "255.0"
                    vm.calculateAsync(wellName, flow, temp)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Блок Б") }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = flow,
                onValueChange = { flow = it },
                label = { Text("Витрата (кг/с)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = temp,
                onValueChange = { temp = it },
                label = { Text("Температура (°C)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Button(
            onClick = { vm.calculateAsync(wellName, flow, temp) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Оновити через ViewModel") }

        when (val s = state) {
            is WellUiState.Idle -> Text("Очікування даних...")
            is WellUiState.Loading -> CircularProgressIndicator()
            is WellUiState.Error -> Text("Помилка: ${s.message}", color = MaterialTheme.colorScheme.error)
            is WellUiState.Success -> Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Вузол: ${s.summary.wellName}", style = MaterialTheme.typography.titleMedium)
                    Text("Електрична потужність: ${s.summary.electricPowerMw} МВт")
                    Text("ККД перетворення: ${s.summary.efficiencyPercent} %")
                    Text("Параметри: ${s.summary.flowKgPerSec} кг/с, ${s.summary.inletTempC} °C")
                }
            }
        }
    }
}
