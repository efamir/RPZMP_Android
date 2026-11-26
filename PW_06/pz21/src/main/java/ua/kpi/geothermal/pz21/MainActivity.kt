package ua.kpi.geothermal.pz21

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class AnimWellState(val loadMw: Float = 38f, val tempC: Float = 212f, val peak: Boolean = false)

class AnimViewModel : ViewModel() {
    private val _state = MutableStateFlow(AnimWellState())
    val state: StateFlow<AnimWellState> = _state.asStateFlow()

    fun setMode(peak: Boolean) {
        _state.value = if (peak) AnimWellState(68f, 254f, true) else AnimWellState(38f, 212f, false)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { AnimatedMonitorScreen() } } }
    }
}

@Composable
fun AnimatedMonitorScreen(vm: AnimViewModel = viewModel()) {
    val st by vm.state.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    val animLoad by animateFloatAsState(targetValue = st.loadMw, animationSpec = tween(500), label = "load")
    val barColor by animateColorAsState(
        targetValue = if (st.peak) Color(0xFFD84315) else Color(0xFF00695C),
        animationSpec = tween(500),
        label = "color"
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Анімація показників ГеоТЕС (ПЗ 21)", style = MaterialTheme.typography.headlineSmall)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.setMode(false) }, modifier = Modifier.weight(1f)) { Text("Номінал") }
            OutlinedButton(onClick = { vm.setMode(true) }, modifier = Modifier.weight(1f)) { Text("Пік") }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .clickable { expanded = !expanded }
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(String.format(Locale.US, "Поточне навантаження: %.1f МВт", animLoad))
                Box(modifier = Modifier.fillMaxWidth().height(20.dp).background(Color.LightGray)) {
                    Box(modifier = Modifier.fillMaxWidth((animLoad / 80f).coerceIn(0.05f, 1f)).height(20.dp).background(barColor))
                }
                if (expanded) {
                    Text("Температура флюїду: ${st.tempC} °C • Режим: ${if (st.peak) "Піковий" else "Номінальний"}")
                    Text("Натисніть картку, щоб згорнути деталі", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Натисніть картку для деталей", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
