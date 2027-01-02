package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Date
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// زخرفة رقم الآية والرقم داخلها
@Composable
fun AyahMark(number: String, accent: Color, ink: Color, size: Dp) {
    Box(Modifier.size(size * 0.85f, size), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.width / 2f
            val line = Stroke(r * 0.09f)
            drawCircle(accent.copy(alpha = 0.15f), r * 0.82f)
            drawCircle(accent, r * 0.92f, style = line)
            drawCircle(accent, r * 0.74f, style = line)
            drawCircle(accent, r * 0.14f, Offset(center.x, center.y - r))
            drawCircle(accent, r * 0.14f, Offset(center.x, center.y + r))
        }
        val text = with(LocalDensity.current) { (size * if (number.length > 2) 0.27f else 0.36f).toSp() }
        Text(number, color = ink, fontSize = text, lineHeight = text, maxLines = 1)
    }
}

// إطار مزخرف لاسم السورة
@Composable
fun SurahFrame(modifier: Modifier, accent: Color, content: @Composable () -> Unit) {
    Box(modifier.padding(vertical = 2.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val thin = Stroke(1.dp.toPx())
            val inset = 3.dp.toPx()
            drawRoundRect(accent.copy(alpha = 0.14f), cornerRadius = CornerRadius(inset * 2))
            drawRoundRect(accent, style = thin, cornerRadius = CornerRadius(inset * 2))
            drawRoundRect(
                accent, Offset(size.width * 0.27f, inset), Size(size.width * 0.46f, size.height - 2 * inset),
                CornerRadius(size.height / 2), style = thin
            )
            val r = size.height * 0.2f
            listOf(0.05f, 0.135f, 0.22f, 0.78f, 0.865f, 0.95f).forEachIndexed { i, x ->
                val c = Offset(size.width * x, size.height / 2)
                val big = if (i == 1 || i == 4) 1.25f else 0.75f
                repeat(8) { k ->
                    val a = k * PI / 4
                    drawCircle(accent, r * 0.42f * big,
                        Offset(c.x + (cos(a) * r * big).toFloat(), c.y + (sin(a) * r * big).toFloat()), style = thin)
                }
                drawCircle(accent, r * 0.35f * big, c)
            }
        }
        content()
    }
}

@Composable
fun MushafTopBar(modifier: Modifier, onExit: () -> Unit, onIndex: () -> Unit, onSearch: () -> Unit, onDate: () -> Unit, onTafsir: () -> Unit) {
    Surface(modifier.fillMaxWidth(), shadowElevation = 6.dp) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onIndex) { Icon(Icons.Rounded.List, "الفهرس") }
            Spacer(Modifier.weight(1f))
            IconButton(onSearch) { Icon(Icons.Rounded.Search, "بحث") }
            IconButton(onDate) { Icon(Icons.Rounded.DateRange, "التقويم") }
            IconButton(onTafsir) { Icon(Icons.Rounded.MenuBook, "التفسير") }
            IconButton(onExit) { Icon(Icons.Rounded.ExitToApp, "رجوع للتطبيق") }
        }
    }
}

private fun plain(s: String) = s
    .replace(Regex("[\\p{Mn}\\p{Cf}\\p{Lm}ـ]"), "")
    .replace(Regex("[أإآٱا]"), "")
    .replace('ى', 'ي').replace('ة', 'ه')

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchSheet(
    ayahs: List<Triple<Int, Int, String>>,
    names: List<String>,
    openAyah: (Int, Int) -> Unit,
    openPage: (Int) -> Unit,
    close: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val index = remember { ayahs.map { plain(it.third) } }
    val page = query.trim().map { Character.digit(it, 10) }
        .takeIf { it.isNotEmpty() && it.size <= 3 && -1 !in it }
        ?.fold(0) { n, d -> n * 10 + d }
    val found = remember(query) {
        val q = plain(query.trim())
        if (page != null || q.length < 2) emptyList()
        else ayahs.indices.filter { q in index[it] }.take(50).map { ayahs[it] }
    }
    ModalBottomSheet(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.8f).padding(16.dp)) {
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(com.example.localization.tr("رقم صفحة أو كلمات من آية")) }
            )
            if (page != null && page in 1..604) {
                TextButton({ openPage(page) }) { Text("الذهاب إلى الصفحة $page") }
            }
            LazyColumn {
                items(found) { (surah, ayah, text) ->
                    Column(Modifier.fillMaxWidth().clickable { openAyah(surah, ayah) }.padding(vertical = 10.dp)) {
                        Text(text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${names[surah - 1]} - آية $ayah", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateSheet(close: () -> Unit) {
    val now = remember { Date() }
    val hijri = SimpleDateFormat("d MMMM y", ULocale("ar@calendar=islamic-umalqura")).format(now)
    val gregorian = SimpleDateFormat("EEEE d MMMM y", ULocale("ar@calendar=gregorian")).format(now)
    ModalBottomSheet(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$hijri هـ", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text("$gregorian م", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahSheet(
    key: Int, title: String, source: String, text: String, bookmarked: Boolean,
    onBookmark: () -> Unit, onTafsir: () -> Unit, close: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_mushaf", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(prefs.getString("note_$key", "").orEmpty()) }
    var writing by remember { mutableStateOf(false) }
    val ayahText = "﴿$text﴾ [$source]"
    // الآية ثم تفسيرها ثم المصدر
    fun withTafsir(send: (String) -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            val tafsir = tafsirForCopy(context, key)
            if (tafsir == null) Toast.makeText(context, "تعذر جلب التفسير، اتصل بالإنترنت أو حمّله أولًا", Toast.LENGTH_LONG).show()
            send(if (tafsir == null) ayahText else "$ayahText\n$tafsir")
            busy = false
            close()
        }
    }

    ModalBottomSheet(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                IconButton({
                    withTafsir { shared ->
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shared)
                        context.startActivity(Intent.createChooser(send, "مشاركة الآية"))
                    }
                }) { Icon(Icons.Rounded.Share, "مشاركة") }
            }
            SheetRow(Icons.Rounded.Bookmark, if (bookmarked) "إزالة الفاصل" else "ضع فاصلًا هنا", onBookmark)
            SheetRow(Icons.Rounded.ContentCopy, if (busy) "جارٍ تجهيز التفسير…" else "نسخ الآية") {
                withTafsir { shared ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(title, shared))
                }
            }
            SheetRow(Icons.Rounded.PlayArrow, "التلاوة (قريبًا)") {}
            SheetRow(Icons.Rounded.MenuBook, "التفسير ومعاني الكلمات", onTafsir)
            SheetRow(Icons.Rounded.Edit, "الملاحظات") { writing = !writing }
            if (writing) {
                OutlinedTextField(
                    note, { note = it; prefs.edit().putString("note_$key", it).putLong("notetime_$key", System.currentTimeMillis()).apply() },
                    Modifier.fillMaxWidth(), label = { Text(com.example.localization.tr("ملاحظتك على الآية")) }
                )
            }
        }
    }
}

@Composable
private fun SheetRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Text(label)
    }
}
