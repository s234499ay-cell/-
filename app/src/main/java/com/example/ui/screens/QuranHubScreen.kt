package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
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
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors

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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "القرآن الكريم", Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        item { HubCard(Icons.Rounded.MenuBook, "قراءة المصحف", "الصفحة $last") { open(false) } }
        item { HubCard(Icons.Rounded.NightsStay, "مصحف القيام", "تمريرة واحدة متصلة • الصفحة $lastQiyam") { open(true) } }
        item {
            HubCard(Icons.Rounded.Star, "آياتي المختارة", "${starred.size} آية مميزة بنجمة") { showStarred = !showStarred }
        }
        if (showStarred) {
            if (starred.isEmpty()) item { Text("اضغط مطولًا على آية ثم اضغط النجمة") }
            items(starred) { key ->
                TextButton({ open(false, key) }) { Text("سورة رقم ${key / 1000} • آية ${key % 1000}") }
            }
        }
    }
}

@Composable
private fun HubCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    YaqeenSectionCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(34.dp), tint = LocalYaqeenColors.current.gold)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LocalYaqeenColors.current.secondaryText)
            }
        }
    }
}
