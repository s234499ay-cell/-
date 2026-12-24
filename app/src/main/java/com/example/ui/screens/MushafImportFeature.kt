package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class MushafPdfFile(
    val name: String,
    val uri: Uri,
    val pageNumber: Int
)

@Composable
fun MushafImportFeature() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("yaqeen_mushaf", 0)
    }

    var folderUri by remember {
        mutableStateOf(
            preferences.getString("folder_uri", null)?.let(Uri::parse)
        )
    }
    var files by remember { mutableStateOf<List<MushafPdfFile>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showReader by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(0) }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                folderUri = uri
                preferences.edit()
                    .putString("folder_uri", uri.toString())
                    .apply()
                error = null
            } catch (e: Exception) {
                error = "تعذر حفظ إذن الوصول إلى المجلد."
            }
        }
    }

    LaunchedEffect(folderUri) {
        val uri = folderUri ?: return@LaunchedEffect
        loading = true
        error = null

        val result = withContext(Dispatchers.IO) {
            runCatching { findMushafFiles(context, uri) }
        }

        result.onSuccess {
            files = it
            if (it.isEmpty()) {
                error = "لم نعثر على ملفات صفحات المصحف في هذا المجلد."
            }
        }.onFailure {
            files = emptyList()
            error = "تعذر قراءة المجلد. اختره مرة أخرى."
        }

        loading = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "مصحف المدينة المنورة",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "استيراد صفحات المصحف الأصلية من الهاتف.",
            style = MaterialTheme.typography.bodySmall
        )

        Button(
            onClick = { folderPicker.launch(folderUri) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (folderUri == null) "اختيار مجلد المصحف" else "تغيير مجلد المصحف")
        }

        if (loading) {
            CircularProgressIndicator()
        }

        if (files.isNotEmpty()) {
            Text("تم العثور على ${files.size} ملفًا من صفحات المصحف.")

            Button(
                onClick = {
                    selectedIndex = 0
                    showReader = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("فتح المصحف")
            }
        }

        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    if (showReader && files.isNotEmpty()) {
        Dialog(onDismissRequest = { showReader = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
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
                        text = "صفحة ${selectedIndex + 1} من ${files.size}",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(Modifier.height(10.dp))

                    MushafPdfPage(
                        file = files[selectedIndex],
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(460.dp)
                    )

                    Spacer(Modifier.height(10.dp))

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
                        Text("إغلاق")
                    }
                }
            }
        }
    }
}

private suspend fun findMushafFiles(
    context: android.content.Context,
    treeUri: Uri
): List<MushafPdfFile> {
    val resolver = context.contentResolver
    val treeId = DocumentsContract.getTreeDocumentId(treeUri)
    val childrenUri =
        DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeId)

    val result = mutableListOf<MushafPdfFile>()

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

            if (
                !name.startsWith("Hafs39__DM.ai__") ||
                mime == DocumentsContract.Document.MIME_TYPE_DIR
            ) continue

            val number = name
                .substringAfterLast("__")
                .filter { it.isDigit() }
                .toIntOrNull() ?: continue

            val documentId = cursor.getString(idColumn)
            val documentUri =
                DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    documentId
                )

            result.add(
                MushafPdfFile(name, documentUri, number)
            )
        }
    }

    return result.sortedBy { it.pageNumber }
}

@Composable
private fun MushafPdfPage(
    file: MushafPdfFile,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = file.uri
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val descriptor = context.contentResolver
                    .openFileDescriptor(file.uri, "r")
                    ?: error("تعذر فتح الملف")

                descriptor.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        check(renderer.pageCount > 0) {
                            "ملف PDF لا يحتوي على صفحات"
                        }

                        renderer.openPage(0).use { page ->
                            val image = Bitmap.createBitmap(
                                page.width * 2,
                                page.height * 2,
                                Bitmap.Config.ARGB_8888
                            )
                            page.render(
                                image,
                                null,
                                null,
                                PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                            )
                            image
                        }
                    }
                }
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        AndroidView(
            modifier = modifier,
            factory = { viewContext ->
                ImageView(viewContext).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    adjustViewBounds = true
                }
            },
            update = { it.setImageBitmap(bitmap) }
        )
    } else {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    }
}
