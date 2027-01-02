package com.example.ui.screens

import android.content.Intent
import androidx.compose.runtime.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import com.example.HadithActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.model.AppSection
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors

@Composable
fun MoreScreen(title: String, onOpen: (AppSection) -> Unit) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    fun section(id: String) {
        context.startActivity(Intent(context, com.example.KnowledgeActivity::class.java).putExtra("id", id))
    }
    val tiles = listOf<Triple<String, ImageVector, () -> Unit>>(
        Triple("الحديث الشريف", Icons.Rounded.AutoStories) {
            context.startActivity(Intent(context, HadithActivity::class.java))
        },
        Triple(strings.navPrayerRulings, Icons.Rounded.Mosque) { onOpen(AppSection.PRAYER_RULINGS) },
        Triple("معرفة الله عز وجل", Icons.Rounded.AutoAwesome) { section("allah") },
        Triple("معرفة رسول الله ﷺ", Icons.Rounded.Favorite) { section("nabi") },
        Triple("معاني الأسماء الحسنى", Icons.Rounded.MenuBook) { section("names") },
        Triple("الأربعون القدسية", Icons.Rounded.FormatQuote) { section("qudsi") },
        Triple("الأذان والإقامة", Icons.Rounded.Campaign) { section("adhan") },
        Triple("تحفة الأطفال", Icons.Rounded.MenuBook) { section("tuhfa") },
        Triple("متن الجزرية", Icons.Rounded.MenuBook) { section("jazari") },
        Triple("أحكام التجويد", Icons.Rounded.RecordVoiceOver) { section("tajweed") }
    )
    val gold = LocalYaqeenColors.current.gold

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        YaqeenHeader(com.example.localization.tr(title))
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (label, icon, open) ->
                    YaqeenSectionCard(onClick = open, modifier = Modifier.weight(1f).aspectRatio(1f)) {
                        Column(
                            Modifier.fillMaxSize().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                Modifier.size(68.dp).background(gold.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) { Icon(icon, null, Modifier.size(34.dp), tint = gold) }
                            Spacer(Modifier.height(12.dp))
                            Text(com.example.localization.tr(label), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
