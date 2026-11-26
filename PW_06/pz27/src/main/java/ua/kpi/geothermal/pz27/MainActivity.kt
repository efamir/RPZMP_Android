package ua.kpi.geothermal.pz27

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Release-збірка ГеоТЕС (ПЗ 27)", style = MaterialTheme.typography.headlineSmall)
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Варіант 7: Геотермальна електростанція")
                                Text("Середовище (Flavor): ${BuildConfig.ENV_LABEL}")
                                Text("Версія: ${BuildConfig.VERSION_NAME} (code=${BuildConfig.VERSION_CODE})")
                                Text("Application ID: ${BuildConfig.APPLICATION_ID}")
                                Text("R8 / ProGuard обфускація: ${!BuildConfig.DEBUG}")
                            }
                        }
                    }
                }
            }
        }
    }
}
