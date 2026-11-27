package ua.kpi.geothermal.rgr

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import ua.kpi.geothermal.rgr.viewmodel.RgrUiState
import ua.kpi.geothermal.rgr.viewmodel.RgrViewModel
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { RgrApp() } }
    }
}

private enum class RgrRoute(val route: String, val label: String) {
    MONITOR("monitor", "Потік"),
    DATABASE("database", "База"),
    CHART("chart", "Графік"),
    MAP("map", "Мапа"),
    EXPORT("export", "Звіт")
}

@Composable
fun RgrApp(vm: RgrViewModel = viewModel()) {
    val nav = rememberNavController()
    val state by vm.state.collectAsState()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                RgrRoute.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { nav.navigate(tab.route) { launchSingleTop = true } },
                        icon = { Text(tab.label.take(1)) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { pad ->
        NavHost(navController = nav, startDestination = RgrRoute.MONITOR.route, modifier = Modifier.padding(pad)) {
            composable(RgrRoute.MONITOR.route) { MonitorTab(state, onSync = { vm.syncApi() }) }
            composable(RgrRoute.DATABASE.route) {
                DatabaseTab(
                    state = state,
                    onAdd = { t, p -> vm.addReading(t, p) },
                    onDelete = { vm.deleteReading(it) }
                )
            }
            composable(RgrRoute.CHART.route) { ChartTab(state) }
            composable(RgrRoute.MAP.route) { MapTab(state) }
            composable(RgrRoute.EXPORT.route) { ExportTab(state) }
        }
    }
}

@Composable
private fun MonitorTab(st: RgrUiState, onSync: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Моніторинг ГеоТЕС (РГР)", style = MaterialTheme.typography.headlineSmall)
        Text(st.statusNote, style = MaterialTheme.typography.bodySmall)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Жива потужність (Flow): ${st.livePowerMw} МВт", style = MaterialTheme.typography.titleLarge)
                Text("Температура флюїду: ${st.liveTempC} °C")
                Text("Тиск у свердловині: ${st.livePressureBar} бар")
            }
        }
        Button(onClick = onSync, modifier = Modifier.fillMaxWidth()) { Text("Синхронізувати з Retrofit API") }
    }
}

@Composable
private fun DatabaseTab(
    state: RgrUiState,
    onAdd: (String, String) -> Unit,
    onDelete: (ua.kpi.geothermal.rgr.data.local.ReadingEntity) -> Unit
) {
    var temp by remember { mutableStateOf("232.0") }
    var power by remember { mutableStateOf("36.5") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Журнал Room Database", style = MaterialTheme.typography.headlineSmall)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = temp, onValueChange = { temp = it }, label = { Text("T °C") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = power, onValueChange = { power = it }, label = { Text("МВт") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Button(onClick = { onAdd(temp, power) }, modifier = Modifier.fillMaxWidth()) { Text("Зберегти замір") }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.readings, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${item.powerMw} МВт • T = ${item.temperatureC} °C")
                            Text("Тиск: ${item.pressureBar} бар", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { onDelete(item) }) { Text("Видалити") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartTab(state: RgrUiState) {
    val recent = state.readings.take(6).reversed()
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Аналітика генерації (MPAndroidChart)", style = MaterialTheme.typography.headlineSmall)
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(260.dp),
            factory = { ctx ->
                BarChart(ctx).apply {
                    description.isEnabled = false
                    axisRight.isEnabled = false
                    axisLeft.axisMinimum = 0f
                    xAxis.position = XAxis.XAxisPosition.BOTTOM
                    xAxis.granularity = 1f
                }
            },
            update = { chart ->
                val entries = recent.mapIndexed { idx, r -> BarEntry(idx.toFloat(), r.powerMw.toFloat()) }
                val labels = recent.mapIndexed { idx, _ -> "#${idx + 1}" }
                val set = BarDataSet(entries, "Потужність (МВт)").apply {
                    color = AndroidColor.parseColor("#00695C")
                    valueTextSize = 11f
                }
                chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
                chart.data = BarData(set)
                chart.invalidate()
            }
        )
    }
}

@Composable
private fun MapTab(state: RgrUiState) {
    var selectedId by remember { mutableStateOf(1L) }
    val selected = state.wells.find { it.wellId == selectedId } ?: state.wells.firstOrNull()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Карта об'єктів ГеоТЕС", style = MaterialTheme.typography.headlineSmall)
        selected?.let { Text("Вибрано: ${it.name} (${it.lat}, ${it.lon}) — ${it.status}") }
        Card(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.fillMaxWidth().height(175.dp)) {
                drawRect(Color(0xFFE8F1F2))
                state.wells.forEach { w ->
                    val x = (((w.lon - 22.1) / 1.4).coerceIn(0.1, 0.9) * size.width).toFloat()
                    val y = ((1.0 - (w.lat - 48.0) / 0.8).coerceIn(0.1, 0.9) * size.height).toFloat()
                    val isSel = w.wellId == selected?.wellId
                    if (isSel) drawCircle(Color(0xFFD84315), 24f, Offset(x, y), style = Stroke(4f))
                    drawCircle(if (isSel) Color(0xFFD84315) else Color(0xFF00695C), 13f, Offset(x, y))
                }
            }
        }
        state.wells.forEach { w ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedId = w.wellId },
                colors = CardDefaults.cardColors(
                    containerColor = if (w.wellId == selected?.wellId) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(w.name)
                    Text(w.status)
                }
            }
        }
    }
}

@Composable
private fun ExportTab(state: RgrUiState) {
    val ctx = LocalContext.current
    var pdfInfo by remember { mutableStateOf("Натисніть кнопку для формування звіту") }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Експорт звіту та параметри", style = MaterialTheme.typography.headlineSmall)
        Text("Свердловин у базі: ${state.wells.size} • Замірів: ${state.readings.size}")
        Button(
            onClick = {
                val f = File(ctx.filesDir, "rgr_summary.pdf")
                val doc = PdfDocument()
                val pg = doc.startPage(PdfDocument.PageInfo.Builder(400, 300, 1).create())
                val p = Paint().apply { textSize = 16f; color = AndroidColor.BLACK }
                pg.canvas.drawText("РГР ГеоТЕС (Варіант 7)", 24f, 40f, p)
                pg.canvas.drawText("Активна потужність: ${state.livePowerMw} МВт", 24f, 80f, p)
                pg.canvas.drawText("Записів у Room DB: ${state.readings.size}", 24f, 110f, p)
                doc.finishPage(pg)
                f.outputStream().use { doc.writeTo(it) }
                doc.close()
                pdfInfo = "Звіт збережено: ${f.name} (${f.length()} байт)"
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Сформувати PDF-звіт") }
        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(pdfInfo) }
    }
}
