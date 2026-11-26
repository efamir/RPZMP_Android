package ua.kpi.geothermal.pz24

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { PdfGeneratorScreen() } } }
    }
}

/** Асинхронний генератор багатосторінкового PDF-звіту ГеоТЕС з графіком і таблицею (ПЗ 24). */
@Composable
fun PdfGeneratorScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var comment by remember { mutableStateOf("Штатний режим роботи свердловин А та Б") }
    var status by remember { mutableStateOf("Натисніть «Згенерувати PDF»") }
    var pageIdx by remember { mutableIntStateOf(0) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
    val outFile = remember { File(ctx.filesDir, "geothermal_report_pz24.pdf") }

    suspend fun renderPage(idx: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (!outFile.exists()) return@withContext null
        ParcelFileDescriptor.open(outFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                val safeIdx = idx.coerceIn(0, r.pageCount - 1)
                r.openPage(safeIdx).use { pg ->
                    Bitmap.createBitmap(pg.width * 2, pg.height * 2, Bitmap.Config.ARGB_8888).also { b ->
                        b.eraseColor(AndroidColor.WHITE)
                        pg.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }
    }

    fun generateAsync() {
        scope.launch {
            status = "Генерація PDF..."
            withContext(Dispatchers.IO) {
                val doc = PdfDocument()
                val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true; color = AndroidColor.BLACK }
                val textPaint = Paint().apply { textSize = 12f; color = AndroidColor.DKGRAY }
                val linePaint = Paint().apply { color = AndroidColor.BLACK; strokeWidth = 1.5f }
                val barPaint = Paint().apply { color = AndroidColor.parseColor("#00695C") }

                // Сторінка 1: таблиця показників
                val p1 = doc.startPage(PdfDocument.PageInfo.Builder(420, 595, 1).create())
                p1.canvas.drawText("Звіт ГеоТЕС (Варіант 7)", 24f, 40f, titlePaint)
                p1.canvas.drawText("Примітка: $comment", 24f, 68f, textPaint)
                p1.canvas.drawLine(24f, 84f, 396f, 84f, linePaint)
                val rows = listOf(
                    "Свердловина А  |  208 °C  |  26.4 МВт",
                    "Свердловина Б  |  246 °C  |  38.7 МВт",
                    "Турбіна №1     |  228 °C  |  46.8 МВт"
                )
                rows.forEachIndexed { i, row -> p1.canvas.drawText(row, 28f, 112f + i * 26f, textPaint) }
                p1.canvas.drawText("Сторінка 1 / 2", 180f, 570f, textPaint)
                doc.finishPage(p1)

                // Сторінка 2: стовпчиковий графік потужності
                val p2 = doc.startPage(PdfDocument.PageInfo.Builder(420, 595, 2).create())
                p2.canvas.drawText("Діаграма потужності вузлів (МВт)", 24f, 40f, titlePaint)
                val vals = listOf(26.4f, 38.7f, 46.8f)
                vals.forEachIndexed { i, v ->
                    val left = 60f + i * 100f
                    val top = 260f - v * 3.5f
                    p2.canvas.drawRect(left, top, left + 55f, 260f, barPaint)
                    p2.canvas.drawText("${v} МВт", left, top - 8f, textPaint)
                }
                p2.canvas.drawLine(40f, 260f, 380f, 260f, linePaint)
                p2.canvas.drawText("Сторінка 2 / 2", 180f, 570f, textPaint)
                doc.finishPage(p2)

                outFile.outputStream().use { doc.writeTo(it) }
                doc.close()
            }
            pageIdx = 0
            previewBmp = renderPage(0)
            status = "PDF збережено (${outFile.length() / 1024} KB, 2 стор.)"
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Генерація PDF-звітів ГеоТЕС (ПЗ 24)", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Коментар до звіту") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { generateAsync() }, modifier = Modifier.weight(1f)) { Text("Згенерувати PDF") }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        pageIdx = if (pageIdx == 0) 1 else 0
                        previewBmp = renderPage(pageIdx)
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Стор. ${pageIdx + 1}/2") }
        }

        Text(status, style = MaterialTheme.typography.bodySmall)
        previewBmp?.let { bmp ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Image(bitmap = bmp.asImageBitmap(), contentDescription = "PDF Preview", modifier = Modifier.fillMaxWidth().height(340.dp).padding(8.dp))
            }
        }
    }
}
