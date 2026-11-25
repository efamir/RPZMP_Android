package ua.kpi.geothermal.pz17

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.round
import kotlin.math.sqrt

data class SensorItem(val type: String, val value: Float, val unit: String, val alert: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { SensorMonitorScreen() } } }
    }
}

/** Моніторинг сенсорів у реальному часі з вибором датчиків, порогом і графіком Canvas (ПЗ 17). */
@Composable
fun SensorMonitorScreen() {
    val ctx = LocalContext.current
    var tempC by remember { mutableFloatStateOf(42.0f) }
    var lightLux by remember { mutableFloatStateOf(240.0f) }
    var vibrationMs2 by remember { mutableFloatStateOf(9.8f) }

    var showTemp by remember { mutableStateOf(true) }
    var showLight by remember { mutableStateOf(true) }
    var showAccel by remember { mutableStateOf(true) }
    var tempThreshold by remember { mutableFloatStateOf(65.0f) }
    var onlyAlerts by remember { mutableStateOf(false) }
    var sortDesc by remember { mutableStateOf(true) }
    val history = remember { mutableStateListOf(42.0f, 43.0f, 41.5f, 44.0f) }

    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val listener = object : SensorEventListener {
            override fun onSensorChanged(ev: SensorEvent) {
                when (ev.sensor.type) {
                    Sensor.TYPE_AMBIENT_TEMPERATURE -> {
                        val v = round(ev.values[0] * 10f) / 10f
                        tempC = v
                        history.add(v)
                        if (history.size > 16) history.removeAt(0)
                    }
                    Sensor.TYPE_LIGHT -> lightLux = round(ev.values[0] * 10f) / 10f
                    Sensor.TYPE_ACCELEROMETER -> {
                        val mag = sqrt(ev.values[0] * ev.values[0] + ev.values[1] * ev.values[1] + ev.values[2] * ev.values[2])
                        vibrationMs2 = round(mag * 10f) / 10f
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        listOf(Sensor.TYPE_AMBIENT_TEMPERATURE, Sensor.TYPE_LIGHT, Sensor.TYPE_ACCELEROMETER).forEach { t ->
            sm.getDefaultSensor(t)?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }
        onDispose { sm.unregisterListener(listener) }
    }

    val allItems = buildList {
        if (showTemp) add(SensorItem("Температура флюїду", tempC, "°C", tempC > tempThreshold))
        if (showLight) add(SensorItem("Освітленість цеху", lightLux, "лк", lightLux > 900f))
        if (showAccel) add(SensorItem("Вібрація турбіни", vibrationMs2, "м/с²", vibrationMs2 > 14f))
    }
    val filtered = allItems.filter { !onlyAlerts || it.alert }
    val sorted = if (sortDesc) filtered.sortedByDescending { it.value } else filtered.sortedBy { it.type }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Моніторинг сенсорів ГеоТЕС (ПЗ 17)", style = MaterialTheme.typography.headlineSmall)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SensorToggle("T°C", showTemp) { showTemp = it }
            SensorToggle("Світло", showLight) { showLight = it }
            SensorToggle("Вібрація", showAccel) { showAccel = it }
        }

        Text("Поріг тривоги температури: ${tempThreshold.toInt()} °C")
        Slider(value = tempThreshold, onValueChange = { tempThreshold = it }, valueRange = 30f..100f)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onlyAlerts = !onlyAlerts }, modifier = Modifier.weight(1f)) {
                Text(if (onlyAlerts) "Тільки тривоги" else "Усі сенсори")
            }
            OutlinedButton(onClick = { sortDesc = !sortDesc }, modifier = Modifier.weight(1f)) {
                Text(if (sortDesc) "Сорт: Значення ↓" else "Сорт: Назва")
            }
        }

        // Простий Canvas-графік температури в реальному часі
        Card(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.fillMaxWidth().height(95.dp).padding(10.dp)) {
                if (history.size >= 2) {
                    val maxV = (history.maxOrNull() ?: 100f).coerceAtLeast(100f)
                    val path = Path()
                    history.forEachIndexed { i, v ->
                        val x = size.width * i / (history.size - 1).coerceAtLeast(1)
                        val y = size.height * (1f - (v / maxV).coerceIn(0f, 1f))
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, Color(0xFF00695C), style = Stroke(4f))
                }
                val threshY = size.height * (1f - (tempThreshold / 100f).coerceIn(0f, 1f))
                drawLine(Color.Red, Offset(0f, threshY), Offset(size.width, threshY), 2f)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(sorted, key = { it.type }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.alert) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.type + if (item.alert) " (ТРИВОГА)" else "")
                        Text(String.format(Locale.US, "%.1f %s", item.value, item.unit))
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
