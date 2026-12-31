package com.example.ui.screens

import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import com.example.R
import android.text.Html
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val BASE = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@v1.2.3/tafsir"

private val editions = listOf(
    "ar-tafsir-al-mukhtasar" to "المختصر",
    "ar-tafsir-muyassar" to "الميسر",
    "ar-tafsir-as-saadi" to "السعدي",
    "ar-tafsir-ibn-kathir" to "ابن كثير",
    "ar-tafsir-al-tabari" to "الطبري"
)

private fun surahFile(folder: File, edition: String, surah: Int) = File(folder, "$edition/$surah.json")

private fun isComplete(folder: File, edition: String) =
    (1..114).all { surahFile(folder, edition, it).exists() }

private fun ayahsOf(body: String): JSONArray =
    if (body.trimStart().startsWith("[")) JSONArray(body) else JSONObject(body).getJSONArray("ayahs")

// ينزّل سور التفسير كلها؛ يستمر حتى لو أُغلقت النافذة، ويكمل من حيث توقف
private object TafsirDownloader {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val progress = mutableStateMapOf<String, Int>()
    val failed = mutableStateMapOf<String, Boolean>()

    fun start(folder: File, edition: String) {
        if (edition in progress) return
        failed.remove(edition)
        progress[edition] = 0
        scope.launch {
            try {
                for (surah in 1..114) {
                    val file = surahFile(folder, edition, surah)
                    if (!file.exists()) {
                        val connection = URL("$BASE/$edition/$surah.json").openConnection() as HttpURLConnection
                        connection.connectTimeout = 15_000
                        connection.readTimeout = 60_000
                        val part = File(file.path + ".part")
                        try {
                            part.parentFile?.mkdirs()
                            connection.inputStream.use { input -> part.outputStream().use { input.copyTo(it) } }
                        } finally {
                            connection.disconnect()
                        }
                        // لا نعتمد الملف إلا إذا قُرئ كاملًا
                        ayahsOf(part.readText())
                        check(part.renameTo(file))
                    }
                    progress[edition] = surah
                }
            } catch (e: Exception) {
                failed[edition] = true
            } finally {
                progress.remove(edition)
            }
        }
    }
}

private fun loadTafsir(folder: File, edition: String, surah: Int, ayah: Int): String {
    val ayahs = ayahsOf(surahFile(folder, edition, surah).readText())
    for (i in 0 until ayahs.length()) {
        val item = ayahs.getJSONObject(i)
        if (item.getInt("ayah") == ayah) {
            val html = item.getString("text").replace("\n", "<br>")
            return Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString().trim()
        }
    }
    return "لا يوجد تفسير مستقل لهذه الآية في هذا الكتاب، قد يكون مشروحًا مع آية مجاورة."
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirSheet(
    startKey: Int, names: List<String>, keysOf: (Int) -> List<Int>, pageOf: (Int) -> Int,
    juzOf: (Int) -> Int, textOf: (Int) -> String, close: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_mushaf", 0) }
    var edition by remember { mutableStateOf(prefs.getString("tafsir", editions[1].first)!!) }
    var page by rememberSaveable(startKey) { mutableIntStateOf(pageOf(startKey)) }
    val keys = remember(page) { keysOf(page) }
    val folder = remember { File(context.filesDir, "tafsir") }
    val running = TafsirDownloader.progress[edition]
    val ready = remember(edition, running) { isComplete(folder, edition) }
    var texts by remember { mutableStateOf<Map<Int, String>?>(null) }
    val font = remember { FontFamily(Typeface.createFromAsset(context.assets, "fonts/KFGQPC Hafs V30.ttf")) }
    val paper = Color(0xFFFFF9F0)
    val box = Color(0xFFF5EBDD)
    val ink = Color(0xFF3B2F22)
    val gold = Color(0xFF9C7A4F)

    LaunchedEffect(edition, page, ready) {
        texts = null
        if (ready) texts = withContext(Dispatchers.IO) {
            keys.associateWith { key ->
                try {
                    loadTafsir(folder, edition, key / 1000, key % 1000)
                } catch (e: Exception) {
                    surahFile(folder, edition, key / 1000).delete()
                    "الملف المحفوظ تالف، أعد تنزيله."
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.95f).padding(horizontal = 16.dp)) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                editions.forEach { (id, label) ->
                    FilterChip(id == edition, {
                        edition = id
                        prefs.edit().putString("tafsir", id).apply()
                    }, { Text(label) })
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ page-- }, enabled = page > 1) { Text("السابقة") }
                Text(
                    "صفحة $page", Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton({ page++ }, enabled = page < 604) { Text("التالية") }
            }
            if (ready) key(edition, page) {
                val values = texts
                if (values == null) {
                    CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(12.dp))
                } else LazyColumn(
                    Modifier.weight(1f).fillMaxWidth().background(paper, RoundedCornerShape(16.dp)),
                    state = rememberLazyListState(keys.indexOf(startKey).coerceAtLeast(0)),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    items(keys) { key ->
                        val surah = key / 1000
                        val ayah = key % 1000
                        Column(Modifier.fillMaxWidth()) {
                            if (key == keys.first()) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                Text("الجزء ${juzOf(page)}", Modifier.weight(1f), color = gold)
                                Text(names[surah - 1], color = gold)
                            }
                            if (ayah == 1) {
                                Box(Modifier.fillMaxWidth().height(46.dp), Alignment.Center) {
                                    Image(
                                        painterResource(R.drawable.mushaf_banner), null, Modifier.fillMaxSize(),
                                        contentScale = ContentScale.FillBounds
                                    )
                                    Text("سورة " + names[surah - 1], color = ink, fontFamily = font, fontSize = 18.sp)
                                }
                                if (surah != 1 && surah != 9) Text(
                                    textOf(1001), Modifier.fillMaxWidth().padding(top = 8.dp), color = ink,
                                    fontFamily = font, fontSize = 22.sp, textAlign = TextAlign.Center
                                )
                            }
                            // خط المصحف يرسم الرقم داخل وردة
                            val number = ayah.toString().map { "٠١٢٣٤٥٦٧٨٩"[it - '0'] }.joinToString("")
                            Text(
                                textOf(key) + " " + number, Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                color = ink, fontFamily = font, fontSize = 22.sp, lineHeight = 44.sp
                            )
                            SelectionContainer {
                                Text(
                                    values[key].orEmpty(),
                                    Modifier.fillMaxWidth().background(box, RoundedCornerShape(10.dp)).padding(14.dp),
                                    color = ink, fontSize = 16.sp, lineHeight = 28.sp
                                )
                            }
                            if (key == keys.last()) Text(
                                "$page", Modifier.fillMaxWidth().padding(top = 12.dp),
                                color = gold, textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else Column(Modifier.weight(1f).fillMaxWidth()) {
                val center = Modifier.align(Alignment.CenterHorizontally).padding(12.dp)
                if (running != null) {
                        LinearProgressIndicator(progress = { running / 114f }, modifier = Modifier.fillMaxWidth())
                        Text("جارٍ التنزيل: $running من 114 سورة", center)
                    } else {
                        if (TafsirDownloader.failed[edition] == true) {
                            Text("توقف التنزيل. تأكد من الإنترنت ثم أكمل.", center)
                        } else {
                            Text("حمّل هذا التفسير مرة واحدة، وبعدها يعمل بدون إنترنت.", center)
                        }
                        Button({ TafsirDownloader.start(folder, edition) }, center) {
                            Text("تنزيل تفسير " + editions.first { it.first == edition }.second + " كاملًا")
                        }
                    }
            }
        }
    }
}
