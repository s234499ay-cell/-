package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class MushafPdfFile(
    val name: String,
    val file: File,
    val pageNumber: Int
)

private data class PdfPageState(
    val bitmap: Bitmap? = null,
    val error: String? = null
)

private const val MUSHAF_FOLDER = "yaqeen_mushaf_pages"
private const val MUSHAF_PREFIX = "Hafs39__DM.ai__"

@Composable
fun MushafImportFeature() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var files by remember { mutableStateOf<List<MushafPdfFile>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(604) }
    var error by remember { mutableStateOf<String?>(null) }
    var showReader by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        files = loadLocalMushaf(context)
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                loading = true
                error = null
                progress = 0

                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )

                    val imported = withContext(Dispatchers.IO) {
                        importMushafFiles(context, uri) { current, count ->
                            progress = current
                            total = count
                        }
                    }

                    files = imported

                    if (imported.isEmpty()) {
                        error = "لم نعثر على ملفات PDF الخاصة بالمصحف."
                    } else if (imported.size != 604) {
                        error = "تم استيراد ${imported.size} ملفًا من أصل 604."
                    }
                } catch (e: Exception) {
                    error = "تعذر استيراد المصحف: ${e.message ?: "خطأ غير معروف"}"
                } finally {
                    loading = false
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "مصحف المدينة المنورة",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = "مصحف رواية حفص بالصفحات الأصلية.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (loading) {
            LinearProgressIndicator(
                progress = {
                    if (total > 0) progress.toFloat() / total else 0f
                },
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "جارٍ نسخ صفحات المصحف: $progress من $total",
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (files.isNotEmpty() && !loading) {
            Text(
                text = "عدد الصفحات المستوردة: ${files.size} من 604",
                style = MaterialTheme.typography.bodyMedium
            )

            Button(
                onClick = {
                    selectedIndex = 0
                    showReader = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("فتح المصحف")
            }

            OutlinedButton(
                onClick = { folderPicker.launch(null) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("استيراد مجلد آخر")
            }
        } else if (!loading) {
            Button(
                onClick = { folderPicker.launch(null) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("استيراد صفحات المصحف")
            }
        }

        error?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (showReader && files.isNotEmpty()) {
        Dialog(onDismissRequest = { showReader = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "صفحة ${files[selectedIndex].pageNumber} من 604",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(Modifier.height(12.dp))

                    MushafPdfPage(
                        file = files[selectedIndex],
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(460.dp)
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            enabled = selectedIndex > 0,
                            onClick = { selectedIndex-- }
                        ) {
                            Text("السابقة")
                        }

                        TextButton(
                            enabled = selectedIndex < files.lastIndex,
                            onClick = { selectedIndex++ }
                        ) {
                            Text("التالية")
                        }
                    }

                    TextButton(onClick = { showReader = false }) {
                        Text("إغلاق المصحف")
                    }
                }
            }
        }
    }
}

private fun loadLocalMushaf(
    context: Context
): List<MushafPdfFile> {
    val folder = File(context.filesDir, MUSHAF_FOLDER)

    return folder.listFiles()
        ?.filter {
            it.isFile &&
                it.name.startsWith(MUSHAF_PREFIX) &&
                it.name.endsWith(".pdf", ignoreCase = true)
        }
        ?.mapNotNull { file ->
            val number = file.name
                .removeSuffix(".pdf")
                .substringAfterLast("__")
                .toIntOrNull()

            if (number == null) null
            else MushafPdfFile(file.name, file, number)
        }
        ?.sortedBy { it.pageNumber }
        ?: emptyList()
}

private suspend fun importMushafFiles(
    context: Context,
    treeUri: Uri,
    onProgress: (Int, Int) -> Unit
): List<MushafPdfFile> {
    val resolver = context.contentResolver
    val treeId = DocumentsContract.getTreeDocumentId(treeUri)

    val childrenUri =
        DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            treeId
        )

    val sourceFiles = mutableListOf<Pair<String, Uri>>()

    resolver.query(
        childrenUri,
        arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        ),
        null,
        null,
        null
    )?.use { cursor ->

        val idColumn = cursor.getColumnIndexOrThrow(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID
        )

        val nameColumn = cursor.getColumnIndexOrThrow(
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )

        val mimeColumn = cursor.getColumnIndexOrThrow(
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        while (cursor.moveToNext()) {
            val name = cursor.getString(nameColumn) ?: continue
            val mime = cursor.getString(mimeColumn)

            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue

            if (
                !name.startsWith(MUSHAF_PREFIX) ||
                !name.endsWith(".pdf", ignoreCase = true)
            ) continue

            val number = name
                .removeSuffix(".pdf")
                .substringAfterLast("__")
                .toIntOrNull() ?: continue

            if (number !in 1..604) continue

            val documentId = cursor.getString(idColumn)

            val documentUri =
                DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    documentId
                )

            sourceFiles.add(name to documentUri)
        }
    }

    val sortedFiles = sourceFiles
        .distinctBy { it.first }
        .sortedBy { entry ->
            entry.first
                .removeSuffix(".pdf")
                .substringAfterLast("__")
                .toInt()
        }

    val destination = File(context.filesDir, MUSHAF_FOLDER)

    if (!destination.exists() && !destination.mkdirs()) {
        throw IllegalStateException("تعذر إنشاء مجلد المصحف.")
    }

    val imported = mutableListOf<MushafPdfFile>()

    sortedFiles.forEachIndexed { index, entry ->
        val (name, uri) = entry
        val target = File(destination, name)

        val input = resolver.openInputStream(uri)
            ?: throw IllegalStateException("تعذر فتح الملف $name")

        input.use { source ->
            target.outputStream().use { output ->
                source.copyTo(output)
            }
        }

        val number = name
            .removeSuffix(".pdf")
            .substringAfterLast("__")
            .toInt()

        imported.add(MushafPdfFile(name, target, number))
        onProgress(index + 1, sortedFiles.size)
    }

    return imported.sortedBy { it.pageNumber }
}

@Composable
private fun MushafPdfPage(
    file: MushafPdfFile,
    modifier: Modifier = Modifier
) {
    val pageState by produceState(
        initialValue = PdfPageState(),
        key1 = file.file.absolutePath
    ) {
        value = withContext(Dispatchers.IO) {
            try {
                val descriptor = ParcelFileDescriptor.open(
                    file.file,
                    ParcelFileDescriptor.MODE_READ_ONLY
                )

                descriptor.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        check(renderer.pageCount > 0) {
                            "ملف PDF لا يحتوي على صفحات."
                        }

                        renderer.openPage(0).use { page ->
                            val bitmap = Bitmap.createBitmap(
                                page.width * 2,
                                page.height * 2,
                                Bitmap.Config.ARGB_8888
                            )

                            page.render(
                                bitmap,
                                null,
                                null,
                                PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                            )

                            PdfPageState(bitmap = bitmap)
                        }
                    }
                }
            } catch (e: Exception) {
                PdfPageState(
                    error = e.message ?: "تعذر عرض الصفحة."
                )
            }
        }
    }

    when {
        pageState.bitmap != null -> {
            AndroidView(
                modifier = modifier,
                factory = { viewContext ->
                    ImageView(viewContext).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        adjustViewBounds = true
                    }
                },
                update = {
                    it.setImageBitmap(pageState.bitmap)
                }
            )
        }

        pageState.error != null -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pageState.error.orEmpty(),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        else -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
    }
}
