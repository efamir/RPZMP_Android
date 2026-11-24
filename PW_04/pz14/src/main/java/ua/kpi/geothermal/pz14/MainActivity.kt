package ua.kpi.geothermal.pz14

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

data class GeoObject(
    val id: String,
    val name: String,
    val region: String,
    val powerMw: Double,
    val lat: Double,
    val lon: Double,
    val mapX: Float,
    val mapY: Float
)

private val STATIONS = listOf(
    GeoObject("G1", "ГеоТЕС Берегове", "Закарпаття", 32.0, 48.20, 22.64, 0.22f, 0.35f),
    GeoObject("G2", "ГеоТЕС Мукачево", "Закарпаття", 45.5, 48.44, 22.71, 0.48f, 0.25f),
    GeoObject("G3", "ГеоТЕС Ужгород", "Закарпаття", 28.0, 48.62, 22.30, 0.72f, 0.65f),
    GeoObject("G4", "ГеоТЕС Хуст", "Закарпаття", 39.2, 48.17, 23.29, 0.80f, 0.30f)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { StationMapListScreen() } } }
    }
}

/** Двостороння синхронізація LazyColumn та інтерактивної мапи маркерів (ПЗ 14). */
@Composable
fun StationMapListScreen() {
    var selected by remember { mutableStateOf(STATIONS.first()) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Об'єкти ГеоТЕС: LazyColumn + Мапа (ПЗ 14)", style = MaterialTheme.typography.headlineSmall)

        // Інтерактивна мапа координат об'єктів з фокусуванням на вибраному маркері
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Фокус: ${selected.name} (${selected.lat}, ${selected.lon}) — ${selected.powerMw} МВт")
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { tap ->
                                val hit = STATIONS.minByOrNull { s ->
                                    hypot(tap.x - s.mapX * size.width, tap.y - s.mapY * size.height)
                                }
                                if (hit != null) selected = hit
                            }
                        }
                ) {
                    drawRect(Color(0xFFE8F1F2))
                    for (i in 1..3) {
                        val y = size.height * i / 4f
                        val x = size.width * i / 4f
                        drawLine(Color(0xFFCFD8DC), Offset(0f, y), Offset(size.width, y), 1.5f)
                        drawLine(Color(0xFFCFD8DC), Offset(x, 0f), Offset(x, size.height), 1.5f)
                    }
                    STATIONS.forEach { st ->
                        val c = Offset(st.mapX * size.width, st.mapY * size.height)
                        val isSel = st.id == selected.id
                        if (isSel) {
                            drawCircle(Color(0xFFD84315), radius = 26f, center = c, style = Stroke(width = 4f))
                        }
                        drawCircle(if (isSel) Color(0xFFD84315) else Color(0xFF00695C), radius = 14f, center = c)
                    }
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(STATIONS, key = { it.id }) { st ->
                val isSel = st.id == selected.id
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selected = st },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSel) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(st.name, style = MaterialTheme.typography.titleMedium)
                            Text("${st.region} • (${st.lat}, ${st.lon})", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${st.powerMw} МВт")
                    }
                }
            }
        }
    }
}
