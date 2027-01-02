package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.ImageView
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
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

private const val MUSHAF_URL =
    "https://github.com/s234499ay-cell/-/releases/download/mushaf-v1.0/Yaqeen_Mushaf.zip"

private const val MUSHAF_SHA256 =
    "299c937dc87842c0c0e823a8721a7c922da31fc0d6d2fa2cebeea5d1bf01e963"

private const val MUSHAF_FOLDER = "yaqeen_mushaf_pages"

private data class MushafPage(
    val file: File,
    val number: Int
)

private data class PageRenderState(
    val bitmap: Bitmap? = null,
    val error: String? = null
)

@Composable
fun MushafImportFeature() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pages by remember {
        mutableStateOf<List<MushafPage>>(emptyList())
    }

    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    var showReader by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        pages = withContext(Dispatchers.IO) {
            loadMushaf(context)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = com.example.localization.tr("مصحف المدينة المنورة"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = com.example.localization.tr("رواية حفص عن عاصم بالصفحات الأصلية."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        when {
            downloading -> {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "$status ($progress%)",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            pages.size == 604 -> {
                Text(
                    text = com.example.localization.tr("المصحف جاهز — 604 صفحات"),
                    style = MaterialTheme.typography.bodyMedium
                )

                Button(
                    onClick = {
                        selectedIndex = 0
                        showReader = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(com.example.localization.tr("فتح المصحف"))
                }
            }

            else -> {
                Text(
                    text = com.example.localization.tr("حمّل المصحف مرة واحدة لتصفحه دون إنترنت."),
                    style = MaterialTheme.typography.bodySmall
                )

                Button(
                    onClick = {
                        scope.launch {
                            downloading = true
                            progress = 0
                            error = null
                            status = "جارٍ تجهيز التنزيل"

                            try {
                                withContext(Dispatchers.IO) {
                                    downloadAndInstallMushaf(context) {
                                        value, message ->
                                        progress = value
                                        status = message
                                    }
                                }

                                pages = withContext(Dispatchers.IO) {
                                    loadMushaf(context)
                                }

                                status = "اكتمل تجهيز المصحف"
                            } catch (e: Exception) {
                                error = e.message
                                    ?: "تعذر تنزيل المصحف."
                            } finally {
                                downloading = false
                            }
                        }
                    },
                    enabled = !downloading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(com.example.localization.tr("تنزيل المصحف (445 MB)"))
                }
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

    if (showReader && pages.size == 604) {
        Dialog(
            onDismissRequest = { showReader = false }
        ) {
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
                        text = "صفحة ${pages[selectedIndex].number} من 604",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(Modifier.height(12.dp))

                    MushafPdfPage(
                        page = pages[selectedIndex],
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
                            Text(com.example.localization.tr("السابقة"))
                        }

                        TextButton(
                            enabled = selectedIndex < pages.lastIndex,
                            onClick = { selectedIndex++ }
                        ) {
                            Text(com.example.localization.tr("التالية"))
                        }
                    }

                    TextButton(
                        onClick = { showReader = false }
                    ) {
                        Text(com.example.localization.tr("إغلاق المصحف"))
                    }
                }
            }
        }
    }
}

private fun loadMushaf(context: Context): List<MushafPage> {
    val folder = File(context.filesDir, MUSHAF_FOLDER)

    return folder.listFiles()
        ?.mapNotNull { file ->
            if (!file.isFile) {
                return@mapNotNull null
            }

            val number = extractPageNumber(file.name)

            if (number == null || number !in 1..604) {
                null
            } else {
                MushafPage(file, number)
            }
        }
        ?.distinctBy { it.number }
        ?.sortedBy { it.number }
        ?: emptyList()
}

/*
 * يتعرف على أسماء مثل:
 * Hafs39__DM.ai__001.pdf
 * Hafs39__DM.ai__001
 * 001.pdf
 * 001.pdf.pdf
 * page_001.pdf
 */
private fun extractPageNumber(fileName: String): Int? {
    var name = fileName
        .substringAfterLast('/')
        .trim()

    name = name.replace(
        Regex("""(?i)(\.pdf|\.ai)+$"""),
        ""
    )

    val match = Regex("""(\d{1,3})$""")
        .find(name)
        ?: return null

    return match.groupValues[1].toIntOrNull()
}

private suspend fun downloadAndInstallMushaf(
    context: Context,
    onProgress: (Int, String) -> Unit
) {
    val zipFile = File(context.cacheDir, "Yaqeen_Mushaf.zip")
    val temporaryFolder = File(context.filesDir, "yaqeen_mushaf_temp")
    val destination = File(context.filesDir, MUSHAF_FOLDER)
    val backup = File(context.filesDir, "yaqeen_mushaf_backup")

    val digest = MessageDigest.getInstance("SHA-256")

    temporaryFolder.deleteRecursively()
    zipFile.delete()

    try {
        onProgress(0, "جارٍ الاتصال بـ GitHub")

        val connection = (URL(MUSHAF_URL).openConnection()
            as HttpURLConnection).apply {
            connectTimeout = 30000
            readTimeout = 120000
            instanceFollowRedirects = true
            requestMethod = "GET"
        }

        try {
            connection.connect()

            check(connection.responseCode == HttpURLConnection.HTTP_OK) {
                "تعذر تنزيل المصحف من GitHub. رمز الخطأ: ${connection.responseCode}"
            }

            val totalBytes = connection.contentLengthLong
            var downloaded = 0L

            connection.inputStream.use { input ->
                zipFile.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)

                    while (true) {
                        val count = input.read(buffer)
                        if (count == -1) break

                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)

                        downloaded += count

                        if (totalBytes > 0) {
                            val percentage =
                                (downloaded * 75 / totalBytes).toInt()

                            onProgress(
                                percentage.coerceIn(0, 75),
                                "جارٍ تنزيل المصحف"
                            )
                        }
                    }
                }
            }
        } finally {
            connection.disconnect()
        }

        check(zipFile.length() > 0L) {
            "ملف المصحف الذي تم تنزيله فارغ."
        }

        onProgress(76, "التحقق من سلامة الملف")

        val actualHash = digest.digest()
            .joinToString("") { byte ->
                "%02x".format(byte)
            }

        check(actualHash.equals(MUSHAF_SHA256, true)) {
            "فشل التحقق من سلامة المصحف. أعد المحاولة."
        }

        check(temporaryFolder.mkdirs()) {
            "تعذر تجهيز مجلد المصحف."
        }

        onProgress(78, "جارٍ استخراج صفحات المصحف")

        val foundPages = mutableSetOf<Int>()
        val examples = mutableListOf<String>()

        ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry

            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name.substringAfterLast('/').trim()

                    if (examples.size < 10) {
                        examples.add(name)
                    }

                    val number = extractPageNumber(name)

                    if (number != null && number in 1..604) {
                        check(foundPages.add(number)) {
                            "يوجد ملف مكرر للصفحة $number."
                        }

                        val outputFile = File(
                            temporaryFolder,
                            "page_${number.toString().padStart(3, '0')}.pdf"
                        )

                        outputFile.outputStream().buffered().use { output ->
                            zip.copyTo(output)
                        }
                    }
                }

                zip.closeEntry()
                entry = zip.nextEntry

                val percentage =
                    78 + (foundPages.size * 20 / 604)

                onProgress(
                    percentage.coerceIn(78, 98),
                    "استخراج الصفحات: ${foundPages.size} من 604"
                )
            }
        }

        if (foundPages.size != 604) {
            val missing = (1..604)
                .filterNot { it in foundPages }
                .take(10)
                .joinToString(", ")

            val sampleNames = examples.joinToString("\n")

            throw IllegalStateException(
                "تعرف التطبيق على ${foundPages.size} صفحة فقط من 604.\n" +
                "أول الصفحات المفقودة: $missing\n" +
                "أمثلة أسماء الملفات داخل ZIP:\n$sampleNames"
            )
        }

        onProgress(99, "حفظ المصحف داخل يقين")

        backup.deleteRecursively()

        if (destination.exists()) {
            check(destination.renameTo(backup)) {
                "تعذر تحديث مجلد المصحف."
            }
        }

        if (!temporaryFolder.renameTo(destination)) {
            if (backup.exists()) {
                backup.renameTo(destination)
            }

            throw IllegalStateException(
                "تعذر تثبيت صفحات المصحف."
            )
        }

        backup.deleteRecursively()
        zipFile.delete()

        onProgress(100, "اكتمل تنزيل المصحف")
    } catch (e: Exception) {
        temporaryFolder.deleteRecursively()
        zipFile.delete()

        if (!destination.exists() && backup.exists()) {
            backup.renameTo(destination)
        }

        throw e
    }
}

@Composable
private fun MushafPdfPage(
    page: MushafPage,
    modifier: Modifier = Modifier
) {
    val state by produceState(
        initialValue = PageRenderState(),
        key1 = page.file.absolutePath
    ) {
        value = withContext(Dispatchers.IO) {
            try {
                val descriptor = ParcelFileDescriptor.open(
                    page.file,
                    ParcelFileDescriptor.MODE_READ_ONLY
                )

                descriptor.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        check(renderer.pageCount > 0) {
                            "ملف الصفحة فارغ."
                        }

                        renderer.openPage(0).use { pdfPage ->
                            val scale = minOf(
                                2f,
                                1600f / pdfPage.width.toFloat()
                            )

                            val bitmap = Bitmap.createBitmap(
                                (pdfPage.width * scale)
                                    .toInt()
                                    .coerceAtLeast(1),
                                (pdfPage.height * scale)
                                    .toInt()
                                    .coerceAtLeast(1),
                                Bitmap.Config.ARGB_8888
                            )

                            pdfPage.render(
                                bitmap,
                                null,
                                null,
                                PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                            )

                            PageRenderState(bitmap = bitmap)
                        }
                    }
                }
            } catch (e: Exception) {
                PageRenderState(
                    error = e.message ?: "تعذر عرض الصفحة."
                )
            }
        }
    }

    when {
        state.bitmap != null -> {
            AndroidView(
                modifier = modifier,
                factory = { viewContext ->
                    ImageView(viewContext).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        adjustViewBounds = true
                    }
                },
                update = {
                    it.setImageBitmap(state.bitmap)
                }
            )
        }

        state.error != null -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.error.orEmpty(),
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
