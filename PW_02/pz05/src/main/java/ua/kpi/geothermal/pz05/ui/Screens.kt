package ua.kpi.geothermal.pz05.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.geothermal.pz05.model.StationSettings
import ua.kpi.geothermal.pz05.model.estimateThermalPowerMw

/** Повторюваний заголовок екрану. */
@Composable
fun ScreenTitle(title: String, subtitle: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Головне меню з відображенням поточного стану та кнопками переходів. */
@Composable
fun MenuScreen(
    settings: StationSettings,
    onOpenWell: (String, Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenTitle("Головне меню ГеоТЕС", "Варіант 7 • Навігація (Compose)")

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Черговий: ${settings.operatorName}")
                Text("Поріг сповіщення: ${settings.alertTempC} °C")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onOpenWell("Well-A", 205) }, modifier = Modifier.weight(1f)) {
                Text("Свердловина А")
            }
            Button(onClick = { onOpenWell("Well-B", 248) }, modifier = Modifier.weight(1f)) {
                Text("Свердловина Б")
            }
        }

        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Налаштування оператора")
        }
    }
}

/** Екран деталей обраної свердловини з аргументами навігації. */
@Composable
fun WellDetailScreen(
    wellName: String,
    tempC: Int,
    alertThresholdC: Int,
    onBack: () -> Unit
) {
    val isOverThreshold = tempC >= alertThresholdC
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTitle("Параметри вузла: $wellName", "Дані передано через NavController")

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Температура флюїду: $tempC °C")
                Text("Оцінка теплової потужності: ${estimateThermalPowerMw(tempC)} МВт")
                Text("Статус: ${if (isOverThreshold) "Перевищення порогу ($alertThresholdC °C)" else "Норма"}")
            }
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Повернутися в меню")
        }
    }
}

/** Екран редагування налаштувань із поверненням оновленого стану в головне меню. */
@Composable
fun SettingsScreen(
    current: StationSettings,
    onSave: (StationSettings) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf(current.operatorName) }
    var threshold by remember { mutableStateOf(current.alertTempC.toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenTitle("Налаштування станції", "Оновлення стану при поверненні")

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Ім'я оператора") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = threshold,
            onValueChange = { threshold = it },
            label = { Text("Поріг температури (°C)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text("Скасувати")
            }
            Button(
                onClick = {
                    val t = threshold.toIntOrNull() ?: current.alertTempC
                    onSave(StationSettings(name.ifBlank { current.operatorName }, t))
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Зберегти")
            }
        }
    }
}
