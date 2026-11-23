package ua.kpi.geothermal.pz12

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ua.kpi.geothermal.pz12.network.NetworkErrorHandler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme { Surface(modifier = Modifier.fillMaxSize()) { NetworkErrorScreen() } }
        }
    }
}

@Composable
fun NetworkErrorScreen() {
    val ctx = LocalContext.current
    val handler = remember { NetworkErrorHandler(ctx) }
    val snackbarHostState = remember { SnackbarHostState() }
    var status by remember { mutableStateOf("Оберіть сценарій мережевого запиту") }
    var logs by remember { mutableStateOf(handler.readLogs()) }
    val scope = rememberCoroutineScope()

    fun trigger(scenario: String) {
        scope.launch {
            status = "Виконання ($scenario)..."
            val res = handler.executeSimulatedRequest(scenario)
            logs = handler.readLogs()
            res.onSuccess {
                status = it
                snackbarHostState.showSnackbar("Успіх: запит виконано")
            }.onFailure {
                status = it.message ?: "Помилка"
                snackbarHostState.showSnackbar(status)
            }
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Обробка помилок мережі (ПЗ 12)", style = MaterialTheme.typography.headlineSmall)
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(status, modifier = Modifier.padding(12.dp))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { trigger("OK") }, modifier = Modifier.weight(1f)) { Text("200 OK") }
                OutlinedButton(onClick = { trigger("404") }, modifier = Modifier.weight(1f)) { Text("404") }
                OutlinedButton(onClick = { trigger("500") }, modifier = Modifier.weight(1f)) { Text("500") }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { trigger("TIMEOUT") }, modifier = Modifier.weight(1f)) { Text("Retry (Timeout)") }
                OutlinedButton(onClick = { trigger("NO_NET") }, modifier = Modifier.weight(1f)) { Text("Без мережі") }
            }

            Text("Журнал помилок (error_log.txt):", style = MaterialTheme.typography.titleMedium)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(logs) { line ->
                    Text(line, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
