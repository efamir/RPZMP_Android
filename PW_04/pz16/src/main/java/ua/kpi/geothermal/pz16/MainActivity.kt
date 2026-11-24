package ua.kpi.geothermal.pz16

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.hypot

data class GeoMarkerStation(
    val id: String,
    val name: String,
    val status: String,
    val powerMw: Double,
    val lat: Double,
    val lon: Double
)

private val GEO_STATIONS = listOf(
    GeoMarkerStation("S1", "ГеоТЕС Берегове", "Активна", 32.4, 48.20, 22.64),
    GeoMarkerStation("S2", "ГеоТЕС Мукачево", "Активна", 45.8, 48.44, 22.71),
    GeoMarkerStation("S3", "ГеоТЕС Ужгород", "Резерв", 19.5, 48.62, 22.30),
    GeoMarkerStation("S4", "ГеоТЕС Хуст", "Активна", 37.1, 48.17, 23.29)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { GpsMapScreen() } } }
    }
}

/** Екран GPS-моніторингу та мапи об'єктів ГеоТЕС з двосторонньою синхронізацією (ПЗ 16). */
@SuppressLint("MissingPermission")
@Composable
fun GpsMapScreen() {
    val ctx = LocalContext.current
    var hasPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var userLat by remember { mutableStateOf(48.35) }
    var userLon by remember { mutableStateOf(22.70) }
    var gpsSource by remember { mutableStateOf("Очікування GPS...") }
    var selected by remember { mutableStateOf(GEO_STATIONS.first()) }
    var onlyActive by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
    }

    DisposableEffect(hasPerm) {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = LocationListener { loc ->
            userLat = loc.latitude
            userLon = loc.longitude
            gpsSource = "GPS: ${String.format(Locale.US, "%.4f, %.4f", userLat, userLon)}"
        }
        if (hasPerm) {
            val last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            if (last != null) {
                userLat = last.latitude
                userLon = last.longitude
                gpsSource = "GPS: ${String.format(Locale.US, "%.4f, %.4f", userLat, userLon)}"
            }
            runCatching { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, listener) }
        }
        onDispose { runCatching { lm.removeUpdates(listener) } }
    }

    val visible = GEO_STATIONS.filter { !onlyActive || it.status == "Активна" }

    // Проєкція координат Закарпаття (lat 48.0..48.8, lon 22.1..23.5) на Canvas
    fun toCanvas(lat: Double, lon: Double, w: Float, h: Float): Offset {
        val x = (((lon - 22.1) / 1.4).coerceIn(0.05, 0.95) * w).toFloat()
        val y = ((1.0 - (lat - 48.0) / 0.8).coerceIn(0.08, 0.92) * h).toFloat()
        return Offset(x, y)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("GPS та мапа об'єктів ГеоТЕС (ПЗ 16)", style = MaterialTheme.typography.headlineSmall)
        Text(gpsSource, style = MaterialTheme.typography.bodyMedium)

        if (!hasPerm) {
            Button(onClick = { launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }) {
                Text("Надати дозвіл GPS")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("InfoWindow: ${selected.name} • ${selected.status} • ${selected.powerMw} МВт")
                Canvas(
                    modifier = Modifier.fillMaxWidth().height(165.dp).pointerInput(visible) {
                        detectTapGestures { tap ->
                            val hit = visible.minByOrNull { st ->
                                val pt = toCanvas(st.lat, st.lon, size.width.toFloat(), size.height.toFloat())
                                hypot(tap.x - pt.x, tap.y - pt.y)
                            }
                            if (hit != null) selected = hit
                        }
                    }
                ) {
                    drawRect(Color(0xFFEAF4F4))
                    visible.forEach { st ->
                        val c = toCanvas(st.lat, st.lon, size.width, size.height)
                        val isSel = st.id == selected.id
                        if (isSel) drawCircle(Color(0xFFD84315), 24f, c, style = Stroke(4f))
                        drawCircle(if (isSel) Color(0xFFD84315) else Color(0xFF00695C), 13f, c)
                    }
                    // Позиція користувача (синій маркер)
                    val uPt = toCanvas(userLat, userLon, size.width, size.height)
                    drawCircle(Color(0xFF1565C0), 12f, uPt)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onlyActive = !onlyActive }, modifier = Modifier.weight(1f)) {
                Text(if (onlyActive) "Фільтр: Активні" else "Фільтр: Усі")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(visible, key = { it.id }) { st ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selected = st },
                    colors = CardDefaults.cardColors(
                        containerColor = if (st.id == selected.id) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${st.name} (${st.status})")
                        Text("${st.powerMw} МВт")
                    }
                }
            }
        }
    }
}
