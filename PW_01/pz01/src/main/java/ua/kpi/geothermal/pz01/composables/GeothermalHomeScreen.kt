package ua.kpi.geothermal.pz01.composables

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.geothermal.pz01.model.GeothermalTelemetrySimulator
import ua.kpi.geothermal.pz01.model.OperationMode
import java.util.Locale

/** Простий екран моніторингу геотермальної електростанції з анімацією стану (ПЗ 1). */
@Composable
fun GeothermalHomeScreen() {
    var metrics by remember { mutableStateOf(GeothermalTelemetrySimulator.initial()) }

    val animatedPower by animateFloatAsState(
        targetValue = metrics.electricPowerMw,
        animationSpec = tween(durationMillis = 450),
        label = "power"
    )
    val animatedTemp by animateFloatAsState(
        targetValue = metrics.fluidTempC,
        animationSpec = tween(durationMillis = 450),
        label = "temp"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Геотермальна електростанція",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Варіант 7 • Режим: ${metrics.mode.title}",
            style = MaterialTheme.typography.bodyMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OperationMode.entries.forEach { mode ->
                val selected = mode == metrics.mode
                if (selected) {
                    Button(
                        onClick = { metrics = GeothermalTelemetrySimulator.next(metrics, mode) },
                        modifier = Modifier.weight(1f)
                    ) { Text(mode.title) }
                } else {
                    OutlinedButton(
                        onClick = { metrics = GeothermalTelemetrySimulator.next(metrics, mode) },
                        modifier = Modifier.weight(1f)
                    ) { Text(mode.title) }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "Потужність: %.1f МВт", animatedPower),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = String.format(Locale.US, "Температура флюїду: %.1f °C", animatedTemp),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = String.format(Locale.US, "Тиск у свердловині: %.1f бар", metrics.wellPressureBar),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = { metrics = GeothermalTelemetrySimulator.next(metrics) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Оновити показники")
        }

        Text(
            text = "Оновлень: ${metrics.updateCount} • ${metrics.lastUpdatedTime}",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
