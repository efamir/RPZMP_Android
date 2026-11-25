package ua.kpi.geothermal.pz19

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.CombinedChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.CombinedData
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import java.util.Locale

data class EnergyPoint(val label: String, val actualMw: Float, val forecastMw: Float)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { ChartsScreen() } } }
    }
}

/** Комбінований графік генерації ГеоТЕС (MPAndroidChart CombinedChart) (ПЗ 19). */
@Composable
fun ChartsScreen() {
    var period by remember { mutableStateOf("Години") }
    var showBars by remember { mutableStateOf(true) }
    var showLine by remember { mutableStateOf(true) }
    var selectedText by remember { mutableStateOf("Натисніть на стовпчик або точку для деталей") }
    var customValue by remember { mutableStateOf("42.5") }

    val hourlyData = remember {
        mutableStateListOf(
            EnergyPoint("00:00", 28.4f, 29.0f),
            EnergyPoint("04:00", 26.8f, 27.5f),
            EnergyPoint("08:00", 34.2f, 33.0f),
            EnergyPoint("12:00", 39.5f, 38.0f),
            EnergyPoint("16:00", 41.0f, 39.5f),
            EnergyPoint("20:00", 35.6f, 36.0f)
        )
    }
    val dailyData = remember {
        mutableStateListOf(
            EnergyPoint("Пн", 32.1f, 31.5f),
            EnergyPoint("Вт", 35.4f, 34.0f),
            EnergyPoint("Ср", 33.8f, 34.5f),
            EnergyPoint("Чт", 38.2f, 37.0f),
            EnergyPoint("Пт", 40.1f, 38.5f),
            EnergyPoint("Сб", 36.0f, 35.5f)
        )
    }

    val activeList = if (period == "Години") hourlyData else dailyData
    val avgMw = activeList.map { it.actualMw }.average().toFloat()
    val maxMw = activeList.maxOf { it.actualMw }
    var chartRef by remember { mutableStateOf<CombinedChart?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Графіки генерації ГеоТЕС (ПЗ 19)", style = MaterialTheme.typography.headlineSmall)
        Text(String.format(Locale.US, "Середня: %.1f МВт • Пікова: %.1f МВт", avgMw, maxMw))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Години", "Дні").forEach { p ->
                if (period == p) {
                    Button(onClick = { period = p }, modifier = Modifier.weight(1f)) { Text(p) }
                } else {
                    OutlinedButton(onClick = { period = p }, modifier = Modifier.weight(1f)) { Text(p) }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Стовпчики ")
                Switch(checked = showBars, onCheckedChange = { showBars = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Прогноз ")
                Switch(checked = showLine, onCheckedChange = { showLine = it })
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Text(selectedText, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
        }

        AndroidView(
            modifier = Modifier.fillMaxWidth().height(240.dp),
            factory = { ctx ->
                CombinedChart(ctx).apply {
                    description.isEnabled = false
                    axisRight.isEnabled = false
                    xAxis.position = XAxis.XAxisPosition.BOTTOM
                    xAxis.granularity = 1f
                    setScaleEnabled(true)
                    setPinchZoom(true)
                    setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                        override fun onValueSelected(e: Entry?, h: Highlight?) {
                            val idx = e?.x?.toInt() ?: return
                            val pt = activeList.getOrNull(idx) ?: return
                            selectedText = "${pt.label}: факт ${pt.actualMw} МВт, прогноз ${pt.forecastMw} МВт"
                        }
                        override fun onNothingSelected() {}
                    })
                    chartRef = this
                }
            },
            update = { chart ->
                val data = CombinedData()
                if (showBars) {
                    val barEntries = activeList.mapIndexed { i, p -> BarEntry(i.toFloat(), p.actualMw) }
                    val barSet = BarDataSet(barEntries, "Факт (МВт)").apply {
                        color = AndroidColor.parseColor("#1976D2")
                        valueTextSize = 10f
                    }
                    data.setData(BarData(barSet).apply { barWidth = 0.5f })
                }
                if (showLine) {
                    val lineEntries = activeList.mapIndexed { i, p -> Entry(i.toFloat(), p.forecastMw) }
                    val lineSet = LineDataSet(lineEntries, "Прогноз (МВт)").apply {
                        color = AndroidColor.parseColor("#D32F2F")
                        lineWidth = 2.5f
                        circleRadius = 4f
                        setCircleColor(AndroidColor.parseColor("#D32F2F"))
                    }
                    data.setData(LineData(lineSet))
                }
                chart.axisLeft.removeAllLimitLines()
                chart.axisLeft.addLimitLine(LimitLine(avgMw, "Середнє").apply {
                    enableDashedLine(10f, 8f, 0f)
                    lineColor = AndroidColor.DKGRAY
                })
                chart.axisLeft.axisMinimum = 0f
                chart.xAxis.valueFormatter = IndexAxisValueFormatter(activeList.map { it.label })
                chart.xAxis.labelCount = activeList.size
                chart.data = data
                chart.invalidate()
            }
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = customValue,
                onValueChange = { customValue = it },
                label = { Text("Нове значення (МВт)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val v = customValue.toFloatOrNull()
                    if (v != null && v in 1f..100f) {
                        activeList.add(EnergyPoint("+${activeList.size}", v, v * 0.97f))
                        selectedText = "Додано показник: $v МВт"
                    }
                },
                modifier = Modifier.align(Alignment.CenterVertically)
            ) { Text("Додати") }
        }

        OutlinedButton(onClick = { chartRef?.fitScreen() }, modifier = Modifier.fillMaxWidth()) {
            Text("Скинути масштаб")
        }
    }
}
