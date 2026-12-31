package com.example.ui.screens

import android.graphics.Typeface
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import org.json.JSONObject

@Composable
fun KnowledgeDialog(id: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val data = remember(id) {
        runCatching {
            val root = JSONObject(context.assets.open(if (id == "qudsi") "qudsi40.json" else "knowledge.json")
                .bufferedReader().use { it.readText() })
            val content = if (id == "qudsi") {
                val a = root.getJSONArray("hadiths")
                "الأربعون القدسية" to List(a.length()) {
                    JSONObject().put("t", "الحديث ${it + 1}").put("b", a.getJSONObject(it).getString("arabic"))
                }
            } else {
                val section = root.getJSONObject(id)
                val a = section.getJSONArray("items")
                section.getString("title") to List(a.length()) { a.getJSONObject(it) }
            }
            val note = if (id == "qudsi") "المصدر: hadith-json (نقلًا عن sunnah.com)"
            else root.getJSONObject(id).optString("note")
            content to note
        }.getOrNull()
    }
    val quranFont = remember { FontFamily(Typeface.createFromAsset(context.assets, "fonts/KFGQPC Hafs V30.ttf")) }
    val gold = LocalYaqeenColors.current.gold

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.systemBarsPadding().padding(horizontal = 16.dp)) {
                    TextButton(onClose) { Text("رجوع") }
                    if (data == null) Text("تعذر فتح المحتوى") else {
                        Text(data.first.first, style = MaterialTheme.typography.headlineSmall)
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                            if (data.second.isNotEmpty()) item { Text(data.second, style = MaterialTheme.typography.bodySmall, color = gold) }
                            items(data.first.second) { x ->
                                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                        Text(x.getString("t"), style = MaterialTheme.typography.titleMedium, color = gold)
                                        Text(x.getString("b"), fontSize = 18.sp, lineHeight = 32.sp)
                                        if (x.has("q")) Text(x.getString("q"), fontFamily = quranFont, fontSize = 21.sp, lineHeight = 44.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
