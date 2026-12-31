package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import com.example.data.QuranJsonRepository
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import java.io.File
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

// كتاب «حصن المسلم» لسعيد القحطاني، بنصه وحواشيه
private const val HISN = "https://raw.githubusercontent.com/rn0x/hisn_almuslim_json/main/hisn_almuslim.json"

private class Chapter(val title: String, val texts: List<String>, val notes: List<String>)

private fun list(a: JSONArray?) = if (a == null) emptyList() else List(a.length()) { a.getString(it) }

private fun loadHisn(context: Context): List<Chapter> {
    val file = File(context.filesDir, "hisn.json")
    // النسخة المرفقة مع التطبيق أولًا، فتعمل بدون إنترنت
    val bundled = runCatching { context.assets.open("hisn.json").bufferedReader().use { it.readText() } }.getOrNull()
    val body = bundled ?: if (file.exists()) file.readText() else URL(HISN).openConnection().run {
        connectTimeout = 15_000
        readTimeout = 30_000
        getInputStream().bufferedReader().use { it.readText() }
    }
    val root = JSONObject(body.removePrefix("\uFEFF"))
    val chapters = root.keys().asSequence().mapNotNull { title ->
        root.optJSONObject(title)?.let { Chapter(title, list(it.optJSONArray("text")), list(it.optJSONArray("footnote"))) }
    }.filter { it.texts.isNotEmpty() }.toList()
    check(chapters.isNotEmpty())
    file.writeText(body)
    return chapters
}

// آيات الرقية من ملف المصحف نفسه
private fun quranRuqya(context: Context): List<Chapter> {
    val surahs = QuranJsonRepository.load(context)
    fun verses(title: String, surah: Int, range: IntRange) =
        Chapter(title, listOf(range.joinToString(" ۝ ") { surahs[surah - 1].ayahs[it - 1].text }), emptyList())
    return listOf(
        verses("سورة الفاتحة", 1, 1..7),
        verses("آية الكرسي", 2, 255..255),
        verses("خواتيم سورة البقرة", 2, 285..286),
        verses("سورة الإخلاص", 112, 1..4),
        verses("سورة الفلق", 113, 1..5),
        verses("سورة الناس", 114, 1..6)
    )
}

private val ruqyaWords = listOf("مريض", "المرض", "وجع", "يعوذ", "العين", "وسوس", "الفزع", "الشيطان")

@Composable
fun DuaScreen(onExit: () -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var opened by remember { mutableStateOf<Chapter?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val quran by produceState(emptyList<Chapter>()) {
        value = withContext(Dispatchers.IO) { runCatching { quranRuqya(context) }.getOrDefault(emptyList()) }
    }
    var hisn by remember { mutableStateOf<Result<List<Chapter>>?>(null) }
    LaunchedEffect(attempt) {
        hisn = null
        hisn = withContext(Dispatchers.IO) { runCatching { loadHisn(context) } }
    }
    val gold = LocalYaqeenColors.current.gold
    BackHandler { if (opened != null) opened = null else onExit() }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ if (opened != null) opened = null else onExit() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع")
            }
            Text(opened?.title ?: "الرقية وأدعية المناسبات", style = MaterialTheme.typography.titleLarge)
        }
        val chapter = opened
        if (chapter != null) LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(chapter.texts) { text ->
                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(text, fontSize = 19.sp, lineHeight = 34.sp)
                        IconButton({
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText(chapter.title, text))
                        }) { Icon(Icons.Rounded.ContentCopy, "نسخ", tint = gold) }
                    }
                }
            }
            if (chapter.notes.isNotEmpty()) item {
                Text("المصادر (حواشي الكتاب):", color = gold)
                chapter.notes.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        } else {
            TabRow(selectedTabIndex = tab) {
                listOf("الرقية الشرعية", "أدعية المناسبات").forEachIndexed { i, label ->
                    Tab(tab == i, { tab = i }, text = { Text(label) })
                }
            }
            val all = hisn?.getOrNull().orEmpty()
            val ruqya = all.filter { c -> ruqyaWords.any { it in c.title } }
            val shown = if (tab == 0) quran + ruqya else all - ruqya.toSet()
            LazyColumn(
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hisn == null) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                if (hisn?.isFailure == true) item {
                    TextButton({ attempt++ }) { Text("تعذر تحميل حصن المسلم. تأكد من الإنترنت واضغط للإعادة") }
                }
                items(shown) { c ->
                    YaqeenSectionCard(onClick = { opened = c }, modifier = Modifier.fillMaxWidth()) {
                        Text(c.title, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
