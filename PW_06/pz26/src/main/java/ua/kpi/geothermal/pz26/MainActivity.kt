package ua.kpi.geothermal.pz26

import android.app.ActivityManager
import android.content.Context
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Bundle
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.RandomAccessFile
import java.util.Locale

data class ResourceSnapshot(
    val ramUsedFraction: Float = 0.4f,
    val ramText: String = "—",
    val cpuLoadFraction: Float = 0.25f,
    val batteryPercent: Int = 100,
    val storageFreeGb: Double = 0.0,
    val netKb: Long = 0L
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ResourceMonitorApp() }
    }
}

@Composable
fun ResourceMonitorApp() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("ui_theme_prefs", Context.MODE_PRIVATE) }
    var darkTheme by remember { mutableStateOf(prefs.getBoolean("dark", false)) }

    MaterialTheme(colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize()) {
            ResourceMonitorScreen(
                darkTheme = darkTheme,
                onToggleTheme = { next ->
                    darkTheme = next
                    prefs.edit().putBoolean("dark", next).apply()
                }
            )
        }
    }
}

@Composable
fun ResourceMonitorScreen(darkTheme: Boolean, onToggleTheme: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    var snap by remember { mutableStateOf(ResourceSnapshot()) }

    LaunchedEffect(Unit) {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        while (true) {
            snap = withContext(Dispatchers.IO) {
                val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
                val usedMb = (mi.totalMem - mi.availMem) / (1024 * 1024)
                val totalMb = (mi.totalMem / (1024 * 1024)).coerceAtLeast(1)
                val ramFrac = usedMb.toFloat() / totalMb.toFloat()

                val cpuFrac = readCpuLoadFallback()
                val bat = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
                val stat = StatFs(ctx.filesDir.absolutePath)
                val freeGb = kotlin.math.round((stat.availableBytes / (1024.0 * 1024.0 * 1024.0)) * 10.0) / 10.0
                val netKb = (TrafficStats.getTotalRxBytes().coerceAtLeast(0L) + TrafficStats.getTotalTxBytes().coerceAtLeast(0L)) / 1024L
                ResourceSnapshot(ramFrac, "$usedMb / $totalMb МБ", cpuFrac, bat, freeGb, netKb)
            }
            delay(1000)
        }
    }

    val animRam by animateFloatAsState(snap.ramUsedFraction, label = "ram")
    val animCpu by animateFloatAsState(snap.cpuLoadFraction, label = "cpu")
    val animBat by animateFloatAsState(snap.batteryPercent / 100f, label = "bat")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Моніторинг ресурсів (ПЗ 26)", style = MaterialTheme.typography.headlineSmall)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Темна тема (зберігається)")
            Switch(checked = darkTheme, onCheckedChange = onToggleTheme)
        }

        ResourceCard("Оперативна пам'ять (RAM)", snap.ramText, animRam)
        ResourceCard("Завантаження CPU", String.format(Locale.US, "%.0f %%", animCpu * 100f), animCpu)
        ResourceCard("Батарея", "${snap.batteryPercent} %", animBat)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Вільне місце у сховищі: ${snap.storageFreeGb} ГБ")
                Text("Мережевий трафік (Rx+Tx): ${snap.netKb} КБ")
            }
        }
    }
}

@Composable
private fun ResourceCard(title: String, valueText: String, fraction: Float) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title)
                Text(valueText)
            }
            LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun readCpuLoadFallback(): Float {
    return runCatching {
        RandomAccessFile("/proc/loadavg", "r").use { raf ->
            val load1 = raf.readLine().split(" ").firstOrNull()?.toFloatOrNull() ?: 0.5f
            (load1 / Runtime.getRuntime().availableProcessors().coerceAtLeast(1)).coerceIn(0.08f, 0.95f)
        }
    }.getOrDefault(0.22f)
}
