package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.JsonReader
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SOURCE = "https://raw.githubusercontent.com/AhmedBaset/hadith-json/v1.2.0/db/by_book/the_9_books"

private val books = listOf(
    "bukhari" to "صحيح البخاري", "muslim" to "صحيح مسلم", "nasai" to "سنن النسائي",
    "abudawud" to "سنن أبي داود", "tirmidhi" to "جامع الترمذي", "ibnmajah" to "سنن ابن ماجه",
    "malik" to "موطأ مالك", "ahmed" to "مسند أحمد", "darimi" to "سنن الدارمي"
)

private class Hadith(val chapter: Int, val number: Int, val text: String)
private class Book(val chapters: Map<Int, String>, val hadiths: List<Hadith>)

private fun bookFile(context: Context, id: String) = File(context.filesDir, "hadith/$id.json")

private fun download(file: File, id: String) {
    file.parentFile?.mkdirs()
    val part = File(file.path + ".part")
    val connection = URL("$SOURCE/$id.json").openConnection() as HttpURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 60_000
    try {
        connection.inputStream.use { input -> part.outputStream().use { input.copyTo(it) } }
        parse(part) // لا نعتمد الملف إلا إذا قُرئ كاملًا
        check(part.renameTo(file))
    } finally {
        part.delete()
        connection.disconnect()
    }
}

// قراءة متدفقة حتى لا تمتلئ الذاكرة مع الكتب الكبيرة
private fun parse(file: File): Book {
    val chapters = LinkedHashMap<Int, String>()
    val hadiths = ArrayList<Hadith>()
    JsonReader(file.bufferedReader()).use { r ->
        fun each(block: (String) -> Unit) {
            r.beginObject()
            while (r.hasNext()) block(r.nextName())
            r.endObject()
        }
        fun number(): Int {
            val value = runCatching { r.nextDouble().toInt() }.getOrNull()
            if (value == null) r.skipValue()
            return value ?: 0
        }
        each { name ->
            when (name) {
                "chapters" -> {
                    r.beginArray()
                    while (r.hasNext()) {
                        var id = 0
                        var title = ""
                        each {
                            when (it) {
                                "id" -> id = number()
                                "arabic" -> title = r.nextString()
                                else -> r.skipValue()
                            }
                        }
                        chapters[id] = title
                    }
                    r.endArray()
                }
                "hadiths" -> {
                    r.beginArray()
                    while (r.hasNext()) {
                        var chapter = 0
                        var id = 0
                        var inBook = 0
                        var text = ""
                        each {
                            when (it) {
                                "chapterId" -> chapter = number()
                                "id" -> id = number()
                                "idInBook" -> inBook = number()
                                "arabic" -> text = r.nextString()
                                else -> r.skipValue()
                            }
                        }
                        if (text.isNotBlank()) hadiths += Hadith(chapter, if (inBook > 0) inBook else id, text.trim())
                    }
                    r.endArray()
                }
                else -> r.skipValue()
            }
        }
    }
    check(hadiths.isNotEmpty())
    return Book(chapters, hadiths)
}

private fun plain(s: String) = s.replace(Regex("[\\p{Mn}ـ]"), "").replace(Regex("[أإآ]"), "ا")

@Composable
fun HadithScreen(onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<Pair<String, String>?>(null) }
    var book by remember { mutableStateOf<Book?>(null) }
    var chapter by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var opened by remember { mutableStateOf<Hadith?>(null) }
    val gold = LocalYaqeenColors.current.gold

    fun back() {
        when {
            chapter != null -> chapter = null
            selected != null -> { selected = null; book = null; query = "" }
            else -> onExit()
        }
    }
    BackHandler { back() }

    fun open(item: Pair<String, String>) {
        if (busy) return
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = bookFile(context, item.first)
                    if (!file.exists()) download(file, item.first)
                    runCatching { parse(file) }.onFailure { file.delete() }.getOrThrow()
                }
            }
            busy = false
            result.onSuccess { book = it; selected = item }
                .onFailure { Toast.makeText(context, "تعذر تحميل ${item.second}: ${it.javaClass.simpleName}", Toast.LENGTH_LONG).show() }
        }
    }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع") }
            Text(selected?.second ?: "الحديث الشريف", style = MaterialTheme.typography.titleLarge)
        }
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(com.example.localization.tr("جارٍ التحميل… أول مرة تحتاج إنترنت"), Modifier.padding(8.dp))
        }
        val current = book
        if (current == null) LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(books) { item ->
                YaqeenSectionCard(onClick = { open(item) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(18.dp)) {
                        Text("${books.indexOf(item) + 1}", color = gold, modifier = Modifier.width(32.dp))
                        Text(item.second, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        if (bookFile(context, item.first).exists()) Text(com.example.localization.tr("محمّل"), color = gold)
                    }
                }
            }
        } else {
            OutlinedTextField(
                query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(com.example.localization.tr("ابحث في الكتاب بكلمة أو برقم الحديث")) }
            )
            val index = remember(current) { current.hadiths.map { plain(it.text) } }
            val q = plain(query.trim())
            val shown = remember(current, chapter, q) {
                val number = q.toIntOrNull()
                when {
                    number != null -> current.hadiths.filter { it.number == number }
                    q.length >= 2 -> current.hadiths.indices.filter { q in index[it] }.take(100).map { current.hadiths[it] }
                    chapter != null -> current.hadiths.filter { it.chapter == chapter }
                    else -> null
                }
            }
            if (shown == null) LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(current.chapters.entries.toList()) { (id, title) ->
                    YaqeenSectionCard(onClick = { chapter = id }, modifier = Modifier.fillMaxWidth()) {
                        Text(title, Modifier.padding(16.dp))
                    }
                }
            } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    if (shown.isEmpty()) Text(com.example.localization.tr("لا توجد نتائج"))
                    else if (selected?.first !in listOf("bukhari", "muslim")) Text(
                        com.example.localization.tr("هذا الكتاب فيه الصحيح وغيره، فتحقق من درجة الحديث قبل نشره."),
                        color = gold, style = MaterialTheme.typography.bodySmall
                    )
                }
                items(shown) { hadith ->
                    val reference = "${selected?.second}، رقم ${hadith.number}"
                    YaqeenSectionCard(onClick = { opened = hadith }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(hadith.text, fontSize = 18.sp, lineHeight = 32.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(reference, Modifier.weight(1f), color = gold)
                                IconButton({
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText(reference, "${hadith.text}\n- $reference"))
                                }) { Icon(Icons.Rounded.ContentCopy, "نسخ") }
                            }
                        }
                    }
                }
            }
        }
    }
    opened?.let { h ->
        HadithDetail(
            selected!!.first, selected!!.second, book?.chapters?.get(h.chapter).orEmpty(), h.number, h.text
        ) { opened = null }
    }
    }
}
