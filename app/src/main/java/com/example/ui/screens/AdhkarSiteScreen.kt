package com.example.ui.screens

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private fun JSONArray?.objects(): List<JSONObject> =
    if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

// count قد يكون رقمًا أو قيمة لكل تبويب
private fun JSONObject.total(variant: String): Int =
    optJSONObject("count")?.optInt(variant, 1) ?: optInt("count", 1)

private fun JSONObject.visibleIn(variant: String): Boolean {
    val only = optJSONArray("only") ?: return true
    return (0 until only.length()).any { only.getString(it) == variant }
}

@Composable
fun AdhkarSiteScreen(onNavigateHome: () -> Unit) {
    val context = LocalContext.current
    val tree = remember {
        JSONArray(context.assets.open("adhkar_site.json").bufferedReader().use { it.readText() }).objects()
    }
    var path by rememberSaveable { mutableStateOf("") }
    var node: JSONObject? = null
    var children = tree
    path.split('/').filter { it.isNotEmpty() }.forEach { id ->
        node = children.firstOrNull { it.getString("id") == id }
        children = node?.optJSONArray("children").objects()
    }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val back = {
        if (category != null) category = null
        else if (path.isEmpty()) onNavigateHome()
        else path = path.substringBeforeLast('/', "")
    }
    BackHandler(onBack = back)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            TextButton(onClick = back) { Text("رجوع") }
            Text(
                if (path == "masbaha") "المسبحة" else node?.getString("title") ?: "الأذكار",
                Modifier.fillMaxWidth().padding(bottom = 12.dp), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground
            )
            val current = node
            when {
                path == "masbaha" -> Masbaha()
                current?.getString("title") == "فئات الأذكار" -> HisnCategories(category) { category = it }
                current == null || current.has("children") -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (current == null) item {
                        YaqeenSectionCard(onClick = { path = "masbaha" }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📿", fontSize = 44.sp)
                                Text("المسبحة", style = MaterialTheme.typography.headlineSmall, color = LocalYaqeenColors.current.gold)
                                Text("سبّح واذكر ربك", color = LocalYaqeenColors.current.secondaryText)
                            }
                        }
                    }
                    itemsIndexed(children) { _, child ->
                        val id = child.getString("id")
                        YaqeenSectionCard(
                            onClick = { path = if (path.isEmpty()) id else "$path/$id" },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(child.getString("title"), Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                current.optJSONArray("items").objects().isEmpty() ->
                    Text("سيتم إضافة المحتوى قريبًا.", Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center)
                else -> key(path) { DhikrList(current) }
            }
        }
    }
}

@Composable
private fun DhikrList(node: JSONObject) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_adhkar", Context.MODE_PRIVATE) }
    val variants = node.optJSONArray("variants").objects()
    var variant by rememberSaveable { mutableStateOf(variants.firstOrNull()?.getString("key") ?: "") }
    var version by remember { mutableIntStateOf(0) }
    val plain = node.optBoolean("plain")
    val quranFont = remember { FontFamily(Typeface.createFromAsset(context.assets, "fonts/KFGQPC Hafs V30.ttf")) }
    val items = node.optJSONArray("items").objects().withIndex().filter { it.value.visibleIn(variant) }
    // يتجدد العد كل يوم
    fun slot(index: Int) = "${LocalDate.now()}/${node.getString("id")}/$variant/$index"
    val done = remember(version, variant) { items.map { prefs.getInt(slot(it.index), 0) } }
    val gold = LocalYaqeenColors.current.gold

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            if (variants.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                variants.forEach {
                    val k = it.getString("key")
                    FilterChip(k == variant, { variant = k }, { Text(it.getString("label")) })
                }
            }
            if (node.has("note")) Text(node.getString("note"), color = LocalYaqeenColors.current.secondaryText)
            if (!plain) {
                val completed = items.indices.count { done[it] >= items[it].value.total(variant) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("أتممت $completed من ${items.size}", Modifier.weight(1f))
                    TextButton({
                        val edit = prefs.edit()
                        items.forEach { edit.remove(slot(it.index)) }
                        edit.apply()
                        version++
                    }) { Text("إعادة العدّ") }
                }
                LinearProgressIndicator(
                    progress = { completed.toFloat() / items.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth(), color = gold
                )
            }
        }
        itemsIndexed(items) { i, entry ->
            val item = entry.value
            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        item.getString("text"), fontSize = if (item.optBoolean("quran")) 23.sp else 19.sp,
                        lineHeight = if (item.optBoolean("quran")) 46.sp else 36.sp,
                        fontFamily = if (item.optBoolean("quran")) quranFont else null,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    listOf("source", "note").filter { item.optString(it).isNotEmpty() }.forEach {
                        Text(item.getString(it), style = MaterialTheme.typography.bodySmall, color = gold)
                    }
                    if (!plain) {
                        val total = item.total(variant)
                        val count = done[i]
                        Button(
                            onClick = { prefs.edit().putInt(slot(entry.index), count + 1).apply(); version++ },
                            enabled = count < total,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                        ) {
                            Text(
                                if (count >= total) "تم" else if (total == 1) "مرة واحدة" else "${total - count} / $total"
                            )
                        }
                    }
                }
            }
        }
    }
}
