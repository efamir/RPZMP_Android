package ua.kpi.geothermal.pz22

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

data class GeoCsvJsonRecord(val unit: String, val period: String, val powerMw: Double)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { CsvJsonScreen() } } }
    }
}

@Composable
fun CsvJsonScreen() {
    val ctx = LocalContext.current
    val gson = remember { Gson() }
    val csvFile = remember { File(ctx.filesDir, "geo_data.csv") }
    val jsonFile = remember { File(ctx.filesDir, "geo_data.json") }

    fun seedAndLoad(): List<GeoCsvJsonRecord> {
        if (!csvFile.exists()) {
            csvFile.writeText("Свердловина А,Ранок,26.5\nСвердловина Б,День,41.2\nТурбіна №1,Вечір,48.0\n")
        }
        val initial = csvFile.readLines().mapNotNull { line ->
            val p = line.split(",")
            if (p.size == 3) GeoCsvJsonRecord(p[0], p[1], p[2].toDoubleOrNull() ?: 0.0) else null
        }
        if (!jsonFile.exists()) jsonFile.writeText(gson.toJson(initial))
        return initial
    }

    var records by remember { mutableStateOf(seedAndLoad()) }
    var unitInput by remember { mutableStateOf("Свердловина В") }
    var powerInput by remember { mutableStateOf("35.8") }
    var periodFilter by remember { mutableStateOf("Усі") }
    var status by remember { mutableStateOf("Дані зчитано з CSV/JSON") }

    val filtered = records.filter { periodFilter == "Усі" || it.period == periodFilter }
        .sortedByDescending { it.powerMw }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Робота з CSV і JSON (ПЗ 22)", style = MaterialTheme.typography.headlineSmall)
        Text(status, style = MaterialTheme.typography.bodySmall)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = unitInput, onValueChange = { unitInput = it }, label = { Text("Об'єкт") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = powerInput, onValueChange = { powerInput = it }, label = { Text("МВт") }, singleLine = true, modifier = Modifier.weight(0.6f))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val p = powerInput.toDoubleOrNull() ?: return@Button
                    val next = records + GeoCsvJsonRecord(unitInput, "День", p)
                    csvFile.writeText(next.joinToString("\n") { "${it.unit},${it.period},${it.powerMw}" })
                    jsonFile.writeText(gson.toJson(next))
                    records = next
                    status = "Збережено у CSV та JSON (${next.size} зап.)"
                },
                modifier = Modifier.weight(1f)
            ) { Text("Зберегти CSV+JSON") }

            OutlinedButton(
                onClick = {
                    val type = object : TypeToken<List<GeoCsvJsonRecord>>() {}.type
                    records = gson.fromJson(jsonFile.readText(), type)
                    status = "Десеріалізовано з JSON (${records.size} зап.)"
                },
                modifier = Modifier.weight(1f)
            ) { Text("Читати JSON") }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Усі", "День", "Вечір").forEach { p ->
                OutlinedButton(onClick = { periodFilter = p }, modifier = Modifier.weight(1f)) { Text(p) }
            }
        }

        // Графік аналітики завантажених записів
        Card(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.fillMaxWidth().height(90.dp).padding(10.dp)) {
                val maxP = (filtered.maxOfOrNull { it.powerMw } ?: 50.0).toFloat().coerceAtLeast(10f)
                val w = size.width / filtered.size.coerceAtLeast(1)
                filtered.forEachIndexed { idx, rec ->
                    val h = (rec.powerMw.toFloat() / maxP) * size.height
                    drawRect(Color(0xFF00695C), topLeft = Offset(idx * w + 8f, size.height - h), size = Size((w - 16f).coerceAtLeast(12f), h))
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(filtered) { r ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${r.unit} (${r.period})")
                        Text("${r.powerMw} МВт")
                    }
                }
            }
        }
    }
}
