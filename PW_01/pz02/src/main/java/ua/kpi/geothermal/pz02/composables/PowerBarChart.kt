package ua.kpi.geothermal.pz02.composables

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter

/**
 * Обгортка над сторонньою бібліотекою MPAndroidChart (`BarChart`)
 * для візуалізації прогнозованої електричної потужності геотермальної станції (МВт).
 */
@Composable
fun PowerBarChart(
    forecast: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(230.dp),
        factory = { context ->
            BarChart(context).apply {
                description.isEnabled = false
                legend.isEnabled = true
                setDrawGridBackground(false)
                setFitBars(true)
                axisRight.isEnabled = false
                axisLeft.axisMinimum = 0f
                axisLeft.textSize = 11f
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                xAxis.setDrawGridLines(false)
                xAxis.granularity = 1f
                xAxis.textSize = 11f
                setExtraOffsets(8f, 8f, 8f, 10f)
            }
        },
        update = { chart ->
            val entries = forecast.mapIndexed { idx, (_, mw) ->
                BarEntry(idx.toFloat(), mw)
            }
            val labels = forecast.map { it.first }
            val dataSet = BarDataSet(entries, "Електрична потужність (МВт)").apply {
                color = AndroidColor.parseColor("#00695C")
                valueTextColor = AndroidColor.parseColor("#1A1C1B")
                valueTextSize = 11f
            }
            chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            chart.xAxis.labelCount = labels.size
            chart.data = BarData(dataSet).apply { barWidth = 0.58f }
            chart.invalidate()
        }
    )
}
