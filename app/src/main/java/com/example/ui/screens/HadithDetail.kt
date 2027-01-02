package com.example.ui.screens

import android.content.Context
import android.text.Html
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

// أول كلمات المتن، نبحث بها في الدرر السنية
private fun searchWords(text: String): String {
    val clean = text.replace(Regex("[\\p{Mn}\\p{Cf}ـ]"), "")
    val quoted = clean.split('"').getOrNull(1)?.takeIf { it.trim().split(' ').size >= 3 }
    val words = (quoted ?: clean).split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
    return (if (quoted != null) words.take(8) else words.takeLast(8)).joinToString(" ")
}

private fun fetchRulings(text: String): List<String> {
    val url = "https://dorar.net/dorar_api.json?skey=" + URLEncoder.encode(searchWords(text), "UTF-8")
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 30_000
    try {
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val html = JSONObject(body).getJSONObject("ahadith").getString("result")
        return html.split(Regex("-{6,}"))
            .map { Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString().trim() }
            .filter { "المحدث" in it }.take(5)
    } finally {
        connection.disconnect()
    }
}

@Composable
fun HadithDetail(bookId: String, bookName: String, chapter: String, number: Int, text: String, close: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_hadith", Context.MODE_PRIVATE) }
    val key = "${bookId}_$number"
    val gold = LocalYaqeenColors.current.gold
    var tab by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf(prefs.getString("note_$key", "").orEmpty()) }
    val sahih = bookId == "bukhari" || bookId == "muslim"
    val rulings by produceState<Result<List<String>>?>(null) {
        if (!sahih) value = withContext(Dispatchers.IO) { runCatching { fetchRulings(text) } }
    }
    BackHandler(onBack = close)
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(close) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع") }
                Text(bookName, style = MaterialTheme.typography.titleLarge)
            }
            Text("حديث: $number", color = gold)
            if (chapter.isNotEmpty()) Text(chapter, style = MaterialTheme.typography.bodySmall)
            Text(text, Modifier.padding(vertical = 16.dp), fontSize = 20.sp, lineHeight = 38.sp)
            TabRow(selectedTabIndex = tab) {
                listOf("حكم", "شرح", "ملاحظات").forEachIndexed { i, label ->
                    Tab(tab == i, { tab = i }, text = { Text(label) })
                }
            }
            Spacer(Modifier.height(12.dp))
            @Composable
            fun card(body: String) = YaqeenSectionCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Text(body, Modifier.padding(16.dp), lineHeight = 26.sp)
            }
            when (tab) {
                0 -> {
                    val result = rulings
                    when {
                        sahih -> card("صحيح\nأخرجه في $bookName")
                        result == null -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                        result.isFailure -> card("تعذر جلب الحكم، تأكد من الإنترنت ثم أعد فتح الحديث.")
                        result.getOrThrow().isEmpty() -> card("لم نجد حكمًا لهذا النص في الدرر السنية.")
                        else -> {
                            Text(
                                com.example.localization.tr("نتائج البحث في الدرر السنية، وقد تكون لرواية مشابهة: قارن النص والمصدر."),
                                Modifier.padding(bottom = 8.dp), color = gold, style = MaterialTheme.typography.bodySmall
                            )
                            result.getOrThrow().forEach { card(it) }
                        }
                    }
                }
                1 -> card("لم يُضف شرح لهذا الحديث بعد.")
                else -> OutlinedTextField(
                    note, { note = it; prefs.edit().putString("note_$key", it).apply() },
                    Modifier.fillMaxWidth(), label = { Text(com.example.localization.tr("ملاحظتك على الحديث")) }, minLines = 4
                )
            }
        }
    }
}
