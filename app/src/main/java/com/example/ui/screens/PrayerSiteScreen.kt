package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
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
                            val details = node.optJSONArray("items").all().filterIsInstance<JSONObject>()
                            val groups = memo.getJSONArray("groups").all().map { it as JSONObject }
                            item { Phrase(memo, groups) }
                            var color = 0
                            groups.forEach { group ->
                                val word = group.getString("word")
                                val lines = group.memoLines()
                                if (lines.isEmpty()) {
                                    item { Muted(word) }
                                } else {
                                    val accent = Accents[color++ % Accents.size]
                                    val tiles = lines.filterNot { isExtra(it) }.map { tileOf(it, details) }
                                    item { Chip(word.ifEmpty { tiles.joinToString(" ") { it.letter } }, accent) }
                                    val columns = if (tiles.any { it.title.length > 24 }) 1 else 3
                                    items(tiles.chunked(columns)) { TileRow(it, columns, accent) }
                                    lines.filter { isExtra(it) }.forEach { item { Muted(it) } }
                                }
                            }
                            item { Muted(memo.getString("credit") + if (open == "conditions") "\nتنفيذ الفكرة: أنس قاري" else "") }
                        } else {
                            val groups = node.optJSONArray("groups")?.all()?.map { it as JSONObject }
                                ?: listOf(node)
                            groups.forEachIndexed { g, group ->
                                val accent = Accents[g % Accents.size]
                                if (group !== node && group.has("title")) item { Chip(group.getString("title"), accent) }
                                itemsIndexed(group.getJSONArray("items").all()) { index, entry ->
                                    TileRow(listOf(Tile("${index + 1}", entry.toString())), 1, accent)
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

private val Accents = listOf(Champagne, Color(0xFFA9B6D3), Color(0xFFDCCBA8))

private class Tile(
    val letter: String, val title: String, val hint: String = "",
    val detail: String? = null, val icon: ImageVector? = null
)

// شرح مختصر وأيقونة لكل شرط
private val Conditions = mapOf(
    "الإسلام" to ("فلا تصح الصلاة من غير المسلم" to Icons.Outlined.NightsStay),
    "العقل" to ("فلا تصح من المجنون" to Icons.Outlined.Lightbulb),
    "التمييز" to ("أن يفهم الكلام ويرد الجواب، وغالبًا من سبع سنين" to Icons.Outlined.Forum),
    "إزالة النجاسة" to ("من البدن والثوب والمكان الذي تصلي فيه" to Icons.Outlined.CleaningServices),
    "رفع الحدث" to ("أن تكون متطهرًا بالوضوء أو الغسل أو التيمم" to Icons.Outlined.WaterDrop),
    "دخول الوقت" to ("فلا تصح الصلاة قبل دخول وقتها" to Icons.Outlined.Schedule),
    "استقبال القبلة" to ("أن تتوجه بوجهك وبدنك إلى الكعبة" to Icons.Outlined.Explore),
    "ستر العورة" to ("بلباس ساتر لا يشف ولا يصف البشرة" to Icons.Outlined.Checkroom),
    "النية" to ("أن تقصد بقلبك الصلاة التي تصليها" to Icons.Outlined.FavoriteBorder)
)

private fun tileOf(line: String, details: List<JSONObject>): Tile {
    val separator = if (line.contains(" / ")) " / " else ": "
    val letter = if (line.contains(separator)) line.substringBefore(separator) else "•"
    val rest = line.substringAfter(separator)
    val detail = details.firstOrNull { line.contains(it.getString("title")) }
    if (detail != null) {
        val name = detail.getString("title")
        return Tile(letter, name, Conditions[name]?.first.orEmpty(), detail.getString("text"), Conditions[name]?.second)
    }
    return if (rest.contains(" (") && rest.endsWith(")")) {
        Tile(letter, rest.substringBefore(" ("), rest.substringAfter(" (").dropLast(1))
    } else Tile(letter, rest)
}

@Composable
private fun Muted(text: String) {
    Text(
        text, Modifier.fillMaxWidth(), color = LocalYaqeenColors.current.gold,
        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall
    )
}

// عنوان المجموعة يتوسط خطين
@Composable
private fun Chip(word: String, accent: Color) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = accent.copy(alpha = 0.5f))
        Text(
            word,
            Modifier.padding(horizontal = 10.dp).background(Navy, CircleShape)
                .border(1.dp, accent, CircleShape).padding(horizontal = 18.dp, vertical = 6.dp),
            color = accent, style = MaterialTheme.typography.titleMedium
        )
        HorizontalDivider(Modifier.weight(1f), color = accent.copy(alpha = 0.5f))
    }
}

@Composable
private fun Medallion(letter: String, accent: Color) {
    Box(Modifier.size(44.dp).background(accent, CircleShape), Alignment.Center) {
        Text(letter, color = Navy, fontSize = if (letter.length > 2) 11.sp else 18.sp, maxLines = 1)
    }
}

// صف بطاقات، والشرح الكامل يفتح تحته
@Composable
private fun TileRow(tiles: List<Tile>, columns: Int, accent: Color) {
    var selected by rememberSaveable { mutableStateOf(-1) }
    Column {
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.forEachIndexed { index, tile ->
                val shape = RoundedCornerShape(18.dp)
                val base = Modifier.weight(1f).fillMaxHeight().clip(shape)
                    .background(Brush.verticalGradient(listOf(Velvet, Navy)))
                    .border(1.dp, accent.copy(alpha = if (selected == index) 1f else 0.35f), shape)
                val modifier = if (tile.detail != null)
                    base.clickable { selected = if (selected == index) -1 else index } else base
                if (columns == 1) {
                    Row(modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Medallion(tile.letter, accent)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(tile.title, color = Color.White)
                            if (tile.hint.isNotEmpty()) {
                                Text(tile.hint, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                } else {
                    Column(modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Medallion(tile.letter, accent)
                        tile.icon?.let { Icon(it, null, Modifier.padding(top = 8.dp).size(22.dp), tint = accent) }
                        Text(
                            tile.title, Modifier.padding(top = 6.dp), color = Color.White,
                            textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            tile.hint, Modifier.padding(top = 4.dp), color = Color.White.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall
                        )
                        if (tile.detail != null) Text(if (selected == index) "−" else "+", color = accent)
                    }
                }
            }
            repeat(columns - tiles.size) { Spacer(Modifier.weight(1f)) }
        }
        val open = tiles.getOrNull(selected)
        AnimatedVisibility(open?.detail != null) {
            YaqeenSectionCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(open?.title.orEmpty(), color = LocalYaqeenColors.current.gold)
                    Text(
                        open?.detail.orEmpty(), Modifier.padding(top = 8.dp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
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

// جملة الحفظ، وكل مقطع بلون مجموعته
@Composable
private fun Phrase(memo: JSONObject, groups: List<JSONObject>) {
    val colored = groups.filter { it.memoLines().isNotEmpty() }
    val phrase = buildAnnotatedString {
        memo.getString("phrase").split(" ").forEach { part ->
            val index = colored.indexOfFirst { group ->
                group.getString("word") == part ||
                    group.memoLines().any { tileOf(it, emptyList()).letter == part }
            }
            val color = if (index < 0) Color.White else Accents[index % Accents.size]
            withStyle(SpanStyle(color = color)) { append("$part ") }
        }
    }
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Navy, Velvet)), shape)
            .border(1.dp, Champagne, shape).yaqeenOrnament(Champagne.copy(alpha = 0.10f)).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(phrase, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall)
        if (memo.getString("meaning").isNotEmpty()) {
            Text(
                memo.getString("meaning"), Modifier.padding(top = 8.dp), color = Color.White,
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
