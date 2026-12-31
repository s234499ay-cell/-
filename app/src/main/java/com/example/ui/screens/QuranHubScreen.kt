package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.MushafActivity
import com.example.ui.theme.yaqeenOrnament

// قائمة المصاحف
@Composable
fun QuranHubScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_mushaf", Context.MODE_PRIVATE) }
    var returns by remember { mutableIntStateOf(0) }
    var showStarred by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { returns++ }
    fun open(qiyam: Boolean, key: Int = 0) = launcher.launch(
        Intent(context, MushafActivity::class.java).putExtra("qiyam", qiyam).putExtra("ayah", key)
    )
    // تعاد القراءة بعد الرجوع من المصحف
    val last = remember(returns) { prefs.getInt("last", 1) }
    val lastQiyam = remember(returns) { prefs.getInt("last_qiyam", 1) }
    val starred = remember(returns, showStarred) {
        prefs.all.filter { it.key.startsWith("star_") && it.value == true }
            .keys.mapNotNull { it.removePrefix("star_").toIntOrNull() }.sorted()
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Mihrab(last) { open(false) } }
        item {
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Door(Icons.Rounded.NightsStay, "مصحف القيام", "صفحة $lastQiyam", Modifier.weight(1f)) { open(true) }
                Door(Icons.Rounded.Star, "آياتي المختارة", "${starred.size} آية", Modifier.weight(1f)) {
                    showStarred = !showStarred
                }
            }
        }
        if (showStarred) {
            if (starred.isEmpty()) item { Text("اضغط مطولًا على آية ثم اضغط النجمة") }
            items(starred) { key ->
                TextButton({ open(false, key) }) { Text("سورة رقم ${key / 1000} • آية ${key % 1000}") }
            }
        }
    }
}

private val Night = Color(0xFF1C2436)
private val Velvet = Color(0xFF46516B)
private val Gold = Color(0xFFD9C29A)

// قوس محراب
private val Arch = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val shoulder = w * 0.42f
    moveTo(0f, h)
    lineTo(0f, shoulder)
    cubicTo(0f, shoulder * 0.4f, w * 0.34f, shoulder * 0.34f, w / 2, 0f)
    cubicTo(w * 0.66f, shoulder * 0.34f, w, shoulder * 0.4f, w, shoulder)
    lineTo(w, h)
    close()
}

// البطاقة الرئيسية: متابعة القراءة مع تقدم الختمة
@Composable
private fun Mihrab(page: Int, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(Arch)
            .background(Brush.verticalGradient(listOf(Velvet, Night)))
            .yaqeenOrnament(Gold.copy(alpha = 0.12f))
            .border(2.dp, Gold, Arch)
            .clickable(onClick = onClick)
            .padding(start = 28.dp, end = 28.dp, top = 96.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("القرآن الكريم", color = Gold, style = MaterialTheme.typography.headlineMedium)
        Text(
            "$page", Modifier.padding(top = 12.dp), color = Color.White,
            style = MaterialTheme.typography.displayLarge
        )
        Text("من 604 صفحة", color = Color.White.copy(alpha = 0.7f))
        LinearProgressIndicator(
            progress = { page / 604f },
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp).height(6.dp).clip(CircleShape),
            color = Gold, trackColor = Color.White.copy(alpha = 0.15f)
        )
        Text(
            "متابعة القراءة",
            Modifier.background(Gold, CircleShape).padding(horizontal = 36.dp, vertical = 10.dp),
            color = Night, style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
private fun Door(icon: ImageVector, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(topStart = 70.dp, topEnd = 70.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
    Column(
        modifier.fillMaxHeight().clip(shape)
            .background(Brush.verticalGradient(listOf(Velvet, Night)))
            .border(1.dp, Gold.copy(alpha = 0.6f), shape)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(58.dp).background(Gold, CircleShape), Alignment.Center) {
            Icon(icon, null, Modifier.size(30.dp), tint = Night)
        }
        Text(
            title, Modifier.padding(top = 14.dp), color = Color.White,
            textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium
        )
        Text(subtitle, color = Gold, style = MaterialTheme.typography.bodySmall)
    }
}
