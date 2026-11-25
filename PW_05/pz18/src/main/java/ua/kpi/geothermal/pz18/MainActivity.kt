package ua.kpi.geothermal.pz18

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

data class GeoAlertEvent(val id: Int, val title: String, val details: String, val status: String)

object AlertCenter {
    const val CHANNEL_HIGH = "geo_high"
    const val CHANNEL_NORMAL = "geo_normal"
    private val _events = MutableStateFlow(
        listOf(GeoAlertEvent(1, "Старт моніторингу", "Свердловина А в штатному режимі", "Активне"))
    )
    val events: StateFlow<List<GeoAlertEvent>> = _events.asStateFlow()
    private var nextId = 10

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL_HIGH, "Аварійні події ГеоТЕС", NotificationManager.IMPORTANCE_HIGH))
            nm.createNotificationChannel(NotificationChannel(CHANNEL_NORMAL, "Планові сповіщення", NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    fun sendNotification(context: Context, title: String, details: String, highPriority: Boolean = true) {
        ensureChannels(context)
        val id = nextId++
        _events.value = listOf(GeoAlertEvent(id, title, details, "Активне")) + _events.value

        val openIntent = Intent(context, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(context, id, openIntent, PendingIntent.FLAG_IMMUTABLE)

        val ackIntent = Intent(context, AlertActionReceiver::class.java).apply {
            action = "ACK"; putExtra("id", id)
        }
        val snoozeIntent = Intent(context, AlertActionReceiver::class.java).apply {
            action = "SNOOZE"; putExtra("id", id)
        }
        val ackPending = PendingIntent.getBroadcast(context, id * 10 + 1, ackIntent, PendingIntent.FLAG_IMMUTABLE)
        val snoozePending = PendingIntent.getBroadcast(context, id * 10 + 2, snoozeIntent, PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(context, if (highPriority) CHANNEL_HIGH else CHANNEL_NORMAL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(details)
            .setPriority(if (highPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPending)
            .addAction(0, "Підтвердити", ackPending)
            .addAction(0, "Відкласти", snoozePending)
            .addAction(0, "Деталі", openPending)
            .setAutoCancel(true)

        if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        }
    }

    fun updateStatus(id: Int, newStatus: String) {
        _events.value = _events.value.map { if (it.id == id) it.copy(status = newStatus) else it }
    }
}

class AlertActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("id", -1)
        when (intent.action) {
            "ACK" -> AlertCenter.updateStatus(id, "Підтверджено")
            "SNOOZE" -> AlertCenter.updateStatus(id, "Відкладено")
        }
        NotificationManagerCompat.from(context).cancel(id)
    }
}

class ScheduledGeoWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        AlertCenter.sendNotification(applicationContext, "Планова перевірка ГеоТЕС", "WorkManager виконав плановий контроль", highPriority = false)
        return Result.success()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AlertCenter.ensureChannels(this)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { NotificationsScreen() } } }
    }
}

@Composable
fun NotificationsScreen() {
    val ctx = LocalContext.current
    val events by AlertCenter.events.collectAsState()
    var liveTemp by remember { mutableFloatStateOf(45.0f) }

    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val listener = object : SensorEventListener {
            override fun onSensorChanged(ev: SensorEvent) {
                if (ev.sensor.type == Sensor.TYPE_AMBIENT_TEMPERATURE) {
                    liveTemp = ev.values[0]
                    if (liveTemp > 65f) {
                        AlertCenter.sendNotification(ctx, "Перегрів флюїду!", "T = $liveTemp °C (> 65 °C)")
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE)?.let {
            sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm.unregisterListener(listener) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Локальні сповіщення ГеоТЕС (ПЗ 18)", style = MaterialTheme.typography.headlineSmall)
        Text("Поточний сенсор температури: $liveTemp °C")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    AlertCenter.sendNotification(ctx, "Тривога: тиск", "Свердловина Б: тиск 33.4 бар", true)
                    AlertCenter.sendNotification(ctx, "Теплообмінник", "Температура флюїду 248 °C", false)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Надіслати пакет") }

            OutlinedButton(
                onClick = {
                    val req = OneTimeWorkRequestBuilder<ScheduledGeoWorker>().setInitialDelay(2, TimeUnit.SECONDS).build()
                    WorkManager.getInstance(ctx).enqueue(req)
                },
                modifier = Modifier.weight(1f)
            ) { Text("WorkManager (2с)") }
        }

        Text("Журнал сповіщень (${events.size}):", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(events, key = { it.id }) { ev ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${ev.title} [${ev.status}]")
                        Text(ev.details, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
