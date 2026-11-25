package ua.kpi.geothermal.pz20

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { CustomGaugeScreen() } } }
    }
}

/**
 * Користувацький Canvas-компонент для одночасного відображення акселерометра,
 * гіроскопа та магнітометра (компас і вектор вібрації турбіни) (ПЗ 20).
 */
@Composable
fun CustomGaugeScreen() {
    val ctx = LocalContext.current
    var ax by remember { mutableFloatStateOf(0f) }
    var ay by remember { mutableFloatStateOf(0f) }
    var gyroZ by remember { mutableFloatStateOf(0f) }
    var azimuthDeg by remember { mutableFloatStateOf(35f) }
    var offsetAzimuth by remember { mutableFloatStateOf(0f) }
    var vectorScale by remember { mutableFloatStateOf(1.2f) }
    var altPalette by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val alpha = 0.25f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(ev: SensorEvent) {
                when (ev.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        ax = ax + alpha * (ev.values[0] - ax)
                        ay = ay + alpha * (ev.values[1] - ay)
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        gyroZ = gyroZ + alpha * (ev.values[2] - gyroZ)
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        val deg = Math.toDegrees(atan2(ev.values[1].toDouble(), ev.values[0].toDouble())).toFloat()
                        azimuthDeg = (deg + 360f) % 360f
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        listOf(Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE, Sensor.TYPE_MAGNETIC_FIELD).forEach { t ->
            sm.getDefaultSensor(t)?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }
        onDispose { sm.unregisterListener(listener) }
    }

    val relAzimuth = (azimuthDeg - offsetAzimuth + 360f) % 360f
    val animAzimuth by animateFloatAsState(targetValue = relAzimuth, label = "az")
    val animAx by animateFloatAsState(targetValue = ax, label = "ax")
    val animAy by animateFloatAsState(targetValue = ay, label = "ay")
    val vibrationAmp = sqrt(ax * ax + ay * ay)

    val primaryColor = if (altPalette) Color(0xFF1565C0) else Color(0xFF00695C)
    val accentColor = if (altPalette) Color(0xFFE65100) else Color(0xFFD84315)

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Кастомний індикатор датчиків (ПЗ 20)", style = MaterialTheme.typography.headlineSmall)

        Card(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.fillMaxWidth().height(250.dp).padding(12.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2.2f
                drawCircle(Color.LightGray, radius = r, center = c, style = Stroke(3f))
                drawCircle(Color.LightGray, radius = r * 0.5f, center = c, style = Stroke(2f))
                drawLine(Color.LightGray, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 2f)
                drawLine(Color.LightGray, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 2f)

                // Стрілка компаса (магнітометр)
                val rad = Math.toRadians(animAzimuth.toDouble() - 90.0)
                val compassEnd = Offset((c.x + r * 0.85f * cos(rad)).toFloat(), (c.y + r * 0.85f * sin(rad)).toFloat())
                drawLine(primaryColor, c, compassEnd, strokeWidth = 8f)

                // Вектор вібрації/прискорення (акселерометр)
                val vx = (c.x + animAx * 14f * vectorScale).coerceIn(c.x - r, c.x + r)
                val vy = (c.y + animAy * 14f * vectorScale).coerceIn(c.y - r, c.y + r)
                drawLine(accentColor, c, Offset(vx, vy), strokeWidth = 6f)
                drawCircle(accentColor, radius = 10f, center = Offset(vx, vy))
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(String.format(Locale.US, "Азимут: %.1f° • Гіроскоп Z: %.2f рад/с", relAzimuth, gyroZ))
                Text(String.format(Locale.US, "Вектор вібрації: %.2f м/с² (X=%.1f, Y=%.1f)", vibrationAmp, ax, ay))
            }
        }

        Text(String.format(Locale.US, "Масштаб вектора: %.1fx", vectorScale))
        Slider(value = vectorScale, onValueChange = { vectorScale = it }, valueRange = 0.5f..2.5f)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { offsetAzimuth = azimuthDeg }, modifier = Modifier.weight(1f)) {
                Text("Калібрувати нуль")
            }
            OutlinedButton(onClick = { altPalette = !altPalette }, modifier = Modifier.weight(1f)) {
                Text("Змінити палітру")
            }
        }
    }
}
