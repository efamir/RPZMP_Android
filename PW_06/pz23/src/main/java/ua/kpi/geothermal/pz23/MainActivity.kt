package ua.kpi.geothermal.pz23

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File

data class GeoDocumentItem(val file: File, val kind: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { DocumentsScreen() } } }
    }
}

/** Менеджер фотографій та PDF-документів геотермальної електростанції (ПЗ 23). */
@Composable
fun DocumentsScreen() {
    val ctx = LocalContext.current
    val docsDir = remember { File(ctx.filesDir, "geo_docs").apply { mkdirs() } }

    fun ensureSampleFiles() {
        val imgFile = File(docsDir, "well_a_thermal.png")
        if (!imgFile.exists()) {
            val bmp = Bitmap.createBitmap(320, 160, Bitmap.Config.ARGB_8888)
            val c = AndroidCanvas(bmp)
            c.drawColor(AndroidColor.parseColor("#E0F2F1"))
            val p = Paint().apply { color = AndroidColor.parseColor("#00695C"); textSize = 24f }
            c.drawText("GeoTES Well-A 214C", 28f, 88f, p)
            imgFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        }
        val pdfFile = File(docsDir, "passport_geo07.pdf")
        if (!pdfFile.exists()) {
            val doc = PdfDocument()
            val page = doc.startPage(PdfDocument.PageInfo.Builder(300, 180, 1).create())
            val p = Paint().apply { textSize = 18f; color = AndroidColor.BLACK }
            page.canvas.drawText("Паспорт ГеоТЕС GEO-07", 20f, 50f, p)
            page.canvas.drawText("Тиск: 24.8 бар | 48 МВт", 20f, 95f, p)
            doc.finishPage(page)
            pdfFile.outputStream().use { doc.writeTo(it) }
            doc.close()
        }
    }

    fun scanDocs(): List<GeoDocumentItem> {
        ensureSampleFiles()
        return (docsDir.listFiles()?.toList() ?: emptyList())
            .sortedBy { it.name }
            .map { f -> GeoDocumentItem(f, if (f.extension.equals("pdf", true)) "PDF" else "Фото") }
    }

    var itemsList by remember { mutableStateOf(scanDocs()) }
    var selected by remember { mutableStateOf(itemsList.firstOrNull()) }
    var filterKind by remember { mutableStateOf("Усі") }
    var renameText by remember { mutableStateOf(selected?.file?.nameWithoutExtension ?: "") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val out = File(docsDir, "imported_${System.currentTimeMillis()}.png")
            ctx.contentResolver.openInputStream(uri)?.use { inp -> out.outputStream().use { inp.copyTo(it) } }
            itemsList = scanDocs()
        }
    }

    val previewBitmap: Bitmap? = remember(selected) {
        val sel = selected ?: return@remember null
        if (sel.kind == "Фото") {
            BitmapFactory.decodeFile(sel.file.absolutePath)
        } else {
            runCatching {
                ParcelFileDescriptor.open(sel.file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { r ->
                        r.openPage(0).use { pg ->
                            Bitmap.createBitmap(pg.width, pg.height, Bitmap.Config.ARGB_8888).also { b ->
                                b.eraseColor(AndroidColor.WHITE)
                                pg.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            }
                        }
                    }
                }
            }.getOrNull()
        }
    }

    val visible = itemsList.filter { filterKind == "Усі" || it.kind == filterKind }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Фото та документи ГеоТЕС (ПЗ 23)", style = MaterialTheme.typography.headlineSmall)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Усі", "Фото", "PDF").forEach { k ->
                OutlinedButton(onClick = { filterKind = k }, modifier = Modifier.weight(1f)) { Text(k) }
            }
            Button(onClick = { picker.launch(arrayOf("image/*", "application/pdf")) }, modifier = Modifier.weight(1.2f)) {
                Text("Додати")
            }
        }

        previewBitmap?.let { bmp ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Прев'ю: ${selected?.file?.name}")
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "Прев'ю", modifier = Modifier.fillMaxWidth().height(130.dp))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { Text("Нова назва") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = {
                val cur = selected?.file ?: return@Button
                if (renameText.isNotBlank()) {
                    val dest = File(docsDir, "${renameText.trim()}.${cur.extension}")
                    if (cur.renameTo(dest)) {
                        itemsList = scanDocs()
                        selected = itemsList.find { it.file.name == dest.name }
                    }
                }
            }) { Text("Перейменувати") }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(visible, key = { it.file.absolutePath }) { doc ->
                Card(modifier = Modifier.fillMaxWidth().clickable { selected = doc; renameText = doc.file.nameWithoutExtension }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("[${doc.kind}] ${doc.file.name}")
                        Text("${doc.file.length()} B")
                    }
                }
            }
        }
    }
}
