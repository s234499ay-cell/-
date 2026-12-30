package com.example.ui.screens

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
fun TafsirSheet(startKey: Int, names: List<String>, counts: List<Int>, close: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_mushaf", 0) }
    var edition by remember { mutableStateOf(prefs.getString("tafsir", editions[1].first)!!) }
    var ayah by rememberSaveable(startKey) { mutableIntStateOf(startKey % 1000) }
    val surah = startKey / 1000
    val folder = remember { File(context.filesDir, "tafsir") }
    val running = TafsirDownloader.progress[edition]
    val ready = remember(edition, running) { isComplete(folder, edition) }
    var text by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(edition, ayah, ready) {
        text = null
        if (ready) text = withContext(Dispatchers.IO) {
            try {
                loadTafsir(folder, edition, surah, ayah)
            } catch (e: Exception) {
                surahFile(folder, edition, surah).delete()
                "الملف المحفوظ تالف، أعد تنزيله."
            }
        }
    }

    ModalBottomSheet(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.85f).padding(horizontal = 16.dp)) {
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
                TextButton({ ayah-- }, enabled = ayah > 1) { Text("السابقة") }
                Text(
                    "${names[surah - 1]}: $ayah", Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton({ ayah++ }, enabled = ayah < counts[surah - 1]) { Text("التالية") }
            }
            key(edition, ayah) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    val value = text
                    val center = Modifier.align(Alignment.CenterHorizontally).padding(12.dp)
                    if (ready) {
                        if (value == null) CircularProgressIndicator(center)
                        else SelectionContainer { Text(value, fontSize = 18.sp, lineHeight = 34.sp) }
                    } else if (running != null) {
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
}
