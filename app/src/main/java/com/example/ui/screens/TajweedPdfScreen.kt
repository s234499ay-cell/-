package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// بحث «إحكام الأحكام في تجويد القرآن» كما نشره مؤلفه، برخصة CC BY-NC (للاستخدام غير التجاري)
@Composable
fun TajweedPdfScreen(onExit: () -> Unit) {
    val context = LocalContext.current
    val renderer = remember {
        runCatching {
            val file = File(context.cacheDir, "tajweed.pdf")
            context.assets.open("tajweed.pdf").use { input -> file.outputStream().use { input.copyTo(it) } }
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
        }.getOrNull()
    }
    DisposableEffect(renderer) { onDispose { renderer?.let { synchronized(it) { it.close() } } } }
    var zoom by remember { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.systemBarsPadding()) {
            TextButton(onExit) { Text("رجوع") }
            Text("أحكام التجويد (اضغط على الصفحة للتكبير)", Modifier.padding(horizontal = 16.dp))
            if (renderer == null) Text("تعذر فتح الملف", Modifier.padding(16.dp))
            else BoxWithConstraints {
                val width = maxWidth * (if (zoom) 2f else 1f)
                Box(Modifier.horizontalScroll(rememberScrollState())) {
                    LazyColumn(Modifier.width(width).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(renderer.pageCount) { index ->
                            val bitmap by produceState<Bitmap?>(null, index) {
                                value = withContext(Dispatchers.IO) {
                                    runCatching {
                                        synchronized(renderer) {
                                            renderer.openPage(index).use { page ->
                                                val b = Bitmap.createBitmap(1400, 1400 * page.height / page.width, Bitmap.Config.ARGB_8888)
                                                b.eraseColor(Color.WHITE)
                                                page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                                b
                                            }
                                        }
                                    }.getOrNull()
                                }
                            }
                            bitmap?.let {
                                Image(it.asImageBitmap(), "صفحة ${index + 1}",
                                    Modifier.fillMaxWidth().clickable { zoom = !zoom }, contentScale = ContentScale.FillWidth)
                            } ?: Box(Modifier.fillMaxWidth().height(480.dp))
                        }
                    }
                }
            }
        }
    }
}
