package ua.kpi.geothermal.pz03.composables

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ua.kpi.geothermal.pz03.R
import ua.kpi.geothermal.pz03.logic.StationUiState
import ua.kpi.geothermal.pz03.logic.StationUnit
import java.util.Locale

@Composable
fun StationHeader(selectedUnit: StationUnit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Керування ГеоТЕС (Варіант 7)", style = MaterialTheme.typography.headlineSmall)
        Text("Вузол: ${selectedUnit.title} (${selectedUnit.nominalTempC.toInt()} °C)")
    }
}

@Composable
fun GeothermalDiagramCard(state: StationUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Image(
                painter = painterResource(id = R.drawable.ic_geothermal_station),
                contentDescription = "Схема геотермальної електростанції",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp)
            )
            Text("Стан: ${state.statusText}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun WellSelectorRow(selectedUnit: StationUnit, onSelect: (StationUnit) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StationUnit.entries.forEach { unit ->
            if (unit == selectedUnit) {
                Button(onClick = { onSelect(unit) }, modifier = Modifier.weight(1f)) {
                    Text(unit.shortTitle, maxLines = 1)
                }
            } else {
                OutlinedButton(onClick = { onSelect(unit) }, modifier = Modifier.weight(1f)) {
                    Text(unit.shortTitle, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun TurbineControlPanel(
    state: StationUiState,
    onAdjustValve: (Int) -> Unit,
    onToggleCooling: () -> Unit,
    onReset: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                String.format(
                    Locale.US,
                    "Потужність: %.1f МВт  |  Пара: %.1f кг/с  |  %d об/хв",
                    state.electricOutputMw, state.steamFlowKgS, state.turbineRpm
                )
            )
            Text("Засувка пари: ${state.valveOpenPercent}%", style = MaterialTheme.typography.titleMedium)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onAdjustValve(-10) }, modifier = Modifier.weight(1f)) {
                    Text("Клапан -10%")
                }
                Button(onClick = { onAdjustValve(10) }, modifier = Modifier.weight(1f)) {
                    Text("Клапан +10%")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Охолодження градирні")
                Switch(checked = state.coolingEnabled, onCheckedChange = { onToggleCooling() })
            }

            OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
                Text("Скинути")
            }
        }
    }
}
