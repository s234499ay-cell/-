package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import com.example.ui.theme.yaqeenOrnament
import org.json.JSONArray
import org.json.JSONObject

private fun JSONArray?.all(): List<Any> = if (this == null) emptyList() else (0 until length()).map { get(it) }
private fun JSONObject.memoLines(): List<String> =
    getJSONArray("lines").all().map { it.toString() }

// أسطر لا تُعد حكمًا: الحروف الزائدة وحرف اسم الباب
private fun isExtra(line: String) =
    line.contains("زائدة") || line.endsWith("/ أركان الصلاة") || line.endsWith("/ واجبات الصلاة")

private fun JSONObject.count(): Int =
    optJSONObject("memo")?.getJSONArray("groups")?.all()
        ?.sumOf { g -> (g as JSONObject).memoLines().count { !isExtra(it) } }
        ?: (optJSONArray("groups").all().sumOf { (it as JSONObject).getJSONArray("items").length() } +
            (optJSONArray("items")?.length() ?: 0))

private val Navy = Color(0xFF263044)
private val Velvet = Color(0xFF46516B)
private val Champagne = Color(0xFFB49A78)

@Composable
fun PrayerSiteScreen(onNavigateHome: () -> Unit) {
    val context = LocalContext.current
    val data = remember {
        JSONObject(context.assets.open("prayer_site.json").bufferedReader().use { it.readText() })
    }
    val tree = remember { data.getJSONArray("tree").all().map { it as JSONObject } }
    var open by rememberSaveable { mutableStateOf("") }
    val node = tree.firstOrNull { it.getString("id") == open }
    val back = { if (open.isEmpty()) onNavigateHome() else open = "" }
    BackHandler(onBack = back)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            TextButton(onClick = back) { Text("رجوع") }
            Box(
                Modifier.fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Navy, Velvet)), RoundedCornerShape(20.dp))
                    .yaqeenOrnament(Champagne.copy(alpha = 0.18f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    node?.getString("title") ?: "أحكام الصلاة",
                    color = Color.White, style = MaterialTheme.typography.headlineSmall
                )
            }
            Spacer(Modifier.height(12.dp))
            key(open) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (node == null) {
                        items(tree) { child ->
                            YaqeenSectionCard(
                                onClick = { open = child.getString("id") },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        child.getString("title"), Modifier.weight(1f),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Badge(child.count())
                                }
                            }
                        }
                        item { Note(data.getJSONObject("note")) }
                    } else {
                        val memo = node.optJSONObject("memo")
                        if (memo != null) {
                            // القائمة بترتيب الترميز، والشرح من العناصر الأصلية كما هو
                            val details = node.optJSONArray("items").all().filterIsInstance<JSONObject>()
                            var number = 0
                            item { MemoHeader(memo) }
                            memo.getJSONArray("groups").all().map { it as JSONObject }.forEach { group ->
                                val word = group.getString("word")
                                if (word.isNotEmpty()) item { Heading(word) }
                                group.memoLines().forEach { line ->
                                    if (isExtra(line)) {
                                        item {
                                            Text(line, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    } else {
                                        val n = ++number
                                        val detail = details.firstOrNull { line.contains(it.getString("title")) }
                                        item { Rule(n, line, detail?.getString("text")) }
                                    }
                                }
                            }
                            item {
                                Text(
                                    memo.getString("credit"), color = LocalYaqeenColors.current.gold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        } else {
                            val groups = node.optJSONArray("groups")?.all()?.map { it as JSONObject }
                                ?: listOf(node)
                            groups.forEach { group ->
                                if (group !== node && group.has("title")) item { Heading(group.getString("title")) }
                                itemsIndexed(group.getJSONArray("items").all()) { index, entry ->
                                    val detail = entry as? JSONObject
                                    Rule(index + 1, detail?.getString("title") ?: entry.toString(), detail?.getString("text"))
                                }
                            }
                        }
                        node.optJSONObject("note")?.let { item { Note(it) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun Badge(number: Int) {
    Box(Modifier.size(34.dp).background(Champagne, CircleShape), Alignment.Center) {
        Text("$number", color = Navy, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Heading(title: String) {
    Text(title, color = LocalYaqeenColors.current.gold, style = MaterialTheme.typography.titleMedium)
}

// حكم واحد؛ إن كان له شرح يفتح باللمس
@Composable
private fun Rule(number: Int, title: String, text: String?) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    YaqeenSectionCard(
        onClick = if (text != null) ({ expanded = !expanded }) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(number)
                Spacer(Modifier.width(12.dp))
                Text(title, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                if (text != null) Text(if (expanded) "−" else "+", color = LocalYaqeenColors.current.gold)
            }
            AnimatedVisibility(expanded && text != null) {
                Text(text.orEmpty(), Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun Note(note: JSONObject) {
    YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(note.optString("title"), color = LocalYaqeenColors.current.gold, textAlign = TextAlign.Start)
            val lines = listOf(note.optString("text")) +
                note.optJSONArray("items").all().map { "• $it" } + note.optString("after")
            lines.filter { it.isNotEmpty() }.forEach {
                Text(it, Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// جملة الحفظ
@Composable
private fun MemoHeader(memo: JSONObject) {
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(Navy, Velvet)), RoundedCornerShape(14.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(memo.getString("title"), color = Color.White, textAlign = TextAlign.Center)
        Text(
            "( " + memo.getString("phrase") + " )", Modifier.padding(top = 10.dp), color = Color.White,
            textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge
        )
        if (memo.getString("meaning").isNotEmpty()) {
            Text(
                memo.getString("meaning"), Modifier.padding(top = 8.dp), color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }
}
