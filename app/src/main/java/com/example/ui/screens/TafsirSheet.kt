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
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val BASE = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@v1.2.3/tafsir"

private val editions = listOf(
    "ar-tafsir-al-mukhtasar" to "المختصر",
    "ar-tafsir-muyassar" to "الميسر",
    "ar-tafsir-as-saadi" to "السعدي",
    "ar-tafsir-ibn-kathir" to "ابن كثير",
    "ar-tafsir-al-tabari" to "الطبري"
)

// يقرأ المحفوظ أولًا، وإلا ينزّله ويحفظه
private fun loadTafsir(folder: File, edition: String, surah: Int, ayah: Int): String {
    val file = File(folder, "$edition/$surah-$ayah.json")
    val body = if (file.exists()) file.readText() else {
        val connection = URL("$BASE/$edition/$surah/$ayah.json").openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        try {
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
    val text = JSONObject(body).getString("text")
    if (!file.exists()) {
        file.parentFile?.mkdirs()
        file.writeText(body)
    }
    return Html.fromHtml(text.replace("\n", "<br>"), Html.FROM_HTML_MODE_LEGACY).toString().trim()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirSheet(startKey: Int, names: List<String>, counts: List<Int>, close: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_mushaf", 0) }
    var edition by remember { mutableStateOf(prefs.getString("tafsir", editions[1].first)!!) }
    var ayah by rememberSaveable(startKey) { mutableIntStateOf(startKey % 1000) }
    val surah = startKey / 1000
    var attempt by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(edition, ayah, attempt) {
        text = null
        text = withContext(Dispatchers.IO) {
            try {
                loadTafsir(File(context.filesDir, "tafsir"), edition, surah, ayah)
            } catch (e: FileNotFoundException) {
                "لا يوجد تفسير مستقل لهذه الآية في هذا الكتاب، قد يكون مشروحًا مع آية مجاورة."
            } catch (e: Exception) {
                "تعذر التحميل. تأكد من الاتصال بالإنترنت ثم اضغط «إعادة المحاولة»."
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
                    if (value == null) {
                        CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(24.dp))
                    } else {
                        SelectionContainer { Text(value, fontSize = 18.sp, lineHeight = 34.sp) }
                        if (value.startsWith("تعذر")) TextButton({ attempt++ }) { Text("إعادة المحاولة") }
                    }
                }
            }
        }
    }
}
