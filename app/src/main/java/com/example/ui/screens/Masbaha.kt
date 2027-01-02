package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Masbaha() {
    val prefs = LocalContext.current.getSharedPreferences("yaqeen_masbaha", Context.MODE_PRIVATE)
    val haptic = LocalHapticFeedback.current
    val gold = LocalYaqeenColors.current.gold
    val phrases = listOf("سبحان الله", "الحمد لله", "الله أكبر", "لا إله إلا الله", "أستغفر الله",
        "سبحان الله وبحمده", "لا حول ولا قوة إلا بالله", "اللهم صلِّ وسلم على نبينا محمد")
    var phrase by remember { mutableStateOf(phrases[0]) }
    var target by remember { mutableIntStateOf(33) }
    var count by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(prefs.getInt("total", 0)) }
    val inRound = if (count == 0) 0 else (count - 1) % target + 1

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            phrases.forEach { FilterChip(it == phrase, { phrase = it; count = 0 }, { Text(it) }) }
        }
        Text(phrase, fontSize = 26.sp, color = gold, textAlign = TextAlign.Center)
        Box(Modifier.size(300.dp).clip(CircleShape).clickable {
            count++
            total++
            prefs.edit().putInt("total", total).apply()
            haptic.performHapticFeedback(
                if (count % target == 0) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
        }, contentAlignment = Alignment.Center) {
            // حلقة من 33 حبة تضيء مع التسبيح
            Canvas(Modifier.fillMaxSize()) {
                val lit = inRound * 33 / target
                val r = size.minDimension / 2 - 14.dp.toPx()
                drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.35f), Color.Transparent)))
                for (i in 0 until 33) {
                    val a = Math.toRadians(i * 360.0 / 33 - 90)
                    val p = Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
                    val on = i < lit
                    drawCircle(if (on) gold else gold.copy(alpha = 0.22f), (if (on) 11.dp else 8.dp).toPx(), p)
                    if (on) drawCircle(Color.White.copy(alpha = 0.5f), 3.dp.toPx(), p - Offset(3.dp.toPx(), 3.dp.toPx()))
                }
            }
            Box(Modifier.size(210.dp).background(Brush.verticalGradient(
                listOf(gold.copy(alpha = 0.35f), gold.copy(alpha = 0.08f))), CircleShape),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$inRound", fontSize = 72.sp, color = MaterialTheme.colorScheme.onBackground)
                    Text(com.example.localization.tr("اضغط للتسبيح"), color = gold)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(33, 100, 1000).forEach { FilterChip(it == target, { target = it; count = 0 }, { Text("$it") }) }
        }
        Text("الدورات: ${count / target}  •  مجموع تسبيحك: $total")
        TextButton({ count = 0 }) { Text(com.example.localization.tr("تصفير العدّاد")) }
    }
}

@Composable
fun HisnCategories(selected: String?, onSelect: (String) -> Unit) {
    val context = LocalContext.current
    val root = remember {
        runCatching {
            JSONObject(context.assets.open("hisn.json").bufferedReader().use { it.readText() }.removePrefix("\uFEFF"))
        }.getOrNull()
    }
    var query by remember { mutableStateOf("") }
    val gold = LocalYaqeenColors.current.gold
    if (root == null) {
        Text(com.example.localization.tr("تعذر فتح الأذكار."))
    } else if (selected == null) {
        val names = root.keys().asSequence().filter { query.isBlank() || it.contains(query.trim()) }.toList()
        Column {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(bottom = 8.dp),
                label = { Text(com.example.localization.tr("ابحث عن ذكر")) }, singleLine = true)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(names) { name ->
                    YaqeenSectionCard(onClick = { onSelect(name) }, modifier = Modifier.fillMaxWidth()) {
                        Text(name, Modifier.fillMaxWidth().padding(18.dp))
                    }
                }
            }
        }
    } else {
        val texts = root.optJSONObject(selected)?.optJSONArray("text")
        val list = List(texts?.length() ?: 0) { texts!!.getString(it) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { Text(selected, color = gold, style = MaterialTheme.typography.titleLarge) }
            items(list) { t ->
                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Text(t, Modifier.fillMaxWidth().padding(18.dp), fontSize = 19.sp, lineHeight = 36.sp)
                }
            }
        }
    }
}
