package com.example.ui.screens

import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import org.json.JSONObject

@Composable
fun KnowledgeScreen(id: String, onClose: () -> Unit) {
    if (id == "tuhfa" || id == "jazari") {
        MutunScreen(id, onClose)
        return
    }
    if (id == "adhan") {
        AdhanScreen(onClose)
        return
    }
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
            content
        }.getOrNull()
    }
    val quranFont = remember { FontFamily(Typeface.createFromAsset(context.assets, "fonts/KFGQPC Hafs V30.ttf")) }
    var part by rememberSaveable { mutableStateOf(-1) }
    val parts = listOf("مقدمات التلاوة", "النون الساكنة والتنوين", "الميم الساكنة والمشددتان",
        "الإدغام ولام التعريف", "المد ولواحقه")
    BackHandler(enabled = part >= 0) { part = -1 }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.systemBarsPadding().padding(horizontal = 16.dp)) {
                    TextButton({ if (part >= 0) part = -1 else onClose() }) { Text("رجوع") }
                    if (data == null) Text("تعذر فتح المحتوى") else {
                        val all = data.second
                        val tajweed = id == "tajweed"
                        Text(data.first, style = MaterialTheme.typography.headlineSmall)
                        // كل قسم يبدأ بعنصر فيه "h"
                        val starts = all.indices.filter { all[it].has("h") }
                        val shown = if (part >= 0) all.subList(starts[part], starts.getOrElse(part + 1) { all.size }) else all
                        key(part) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                                if (tajweed && part < 0) items(parts.indices.toList()) { i ->
                                    YaqeenSectionCard(onClick = { part = i }, modifier = Modifier.fillMaxWidth()) {
                                        Text("${i + 1}. ${parts[i]}", Modifier.fillMaxWidth().padding(20.dp),
                                            style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                                if (tajweed && part < 0) items(listOf("tuhfa" to "متن تحفة الأطفال", "jazari" to "متن الجزرية")) { (matn, label) ->
                                    YaqeenSectionCard(onClick = {
                                        context.startActivity(android.content.Intent(context, com.example.KnowledgeActivity::class.java).putExtra("id", matn))
                                    }, modifier = Modifier.fillMaxWidth()) {
                                        Text("📜  $label", Modifier.fillMaxWidth().padding(20.dp), color = LocalYaqeenColors.current.gold,
                                            style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                                if (!(tajweed && part < 0)) items(shown) { x -> KnowledgeItem(x, quranFont) }
                            }
                        }
                    }
                }
            }
        }
}

@Composable
private fun KnowledgeItem(x: JSONObject, quranFont: FontFamily) {
    val gold = LocalYaqeenColors.current.gold
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (x.has("h")) Box(
            Modifier.fillMaxWidth().padding(top = 8.dp)
                .background(Brush.horizontalGradient(listOf(gold.copy(alpha = 0.35f), gold.copy(alpha = 0.08f))), RoundedCornerShape(18.dp))
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) { Text("۞  " + x.getString("h") + "  ۞", style = MaterialTheme.typography.titleLarge, color = gold) }
        YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(width = 4.dp, height = 22.dp).background(gold, RoundedCornerShape(2.dp)))
                    Spacer(Modifier.width(10.dp))
                    Text(x.getString("t"), style = MaterialTheme.typography.titleMedium, color = gold)
                }
                if (x.getString("b").isNotEmpty()) Text(x.getString("b"), fontSize = 18.sp, lineHeight = 32.sp)
                if (x.has("q")) Text(x.getString("q"), fontFamily = quranFont, fontSize = 21.sp, lineHeight = 44.sp)
                x.optJSONArray("table")?.let { rows ->
                    Column(Modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))) {
                        for (r in 0 until rows.length()) {
                            val cells = rows.getJSONArray(r)
                            val shade = if (r == 0) 0.28f else if (r % 2 == 0) 0.10f else 0f
                            Row(Modifier.fillMaxWidth().background(gold.copy(alpha = shade)).padding(vertical = 8.dp)) {
                                for (c in 0 until cells.length()) Text(
                                    cells.getString(c), Modifier.weight(1f).padding(horizontal = 4.dp),
                                    textAlign = TextAlign.Center, fontSize = if (r == 0) 14.sp else 16.sp,
                                    color = if (r == 0) gold else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
