package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
    val items = listOf(
        Triple(AppSection.PRAYER_RULINGS, strings.navPrayerRulings, Icons.Rounded.Mosque),
        Triple(AppSection.PROFILE, strings.navProfile, Icons.Rounded.Person),
        Triple(AppSection.SETTINGS, strings.navSettings, Icons.Rounded.Settings),
        Triple(AppSection.ABOUT, strings.navAbout, Icons.Rounded.Info)
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        val context = androidx.compose.ui.platform.LocalContext.current
        YaqeenSectionCard(
            onClick = { context.startActivity(android.content.Intent(context, com.example.HadithActivity::class.java)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = LocalYaqeenColors.current.gold)
                Spacer(Modifier.width(14.dp))
                Text("الحديث الشريف", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        YaqeenSectionCard(
            onClick = { context.startActivity(android.content.Intent(context, com.example.DuaActivity::class.java)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, tint = LocalYaqeenColors.current.gold)
                Spacer(Modifier.width(14.dp))
                Text("الرقية وأدعية المناسبات", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        items.forEach { (section, label, icon) ->
            YaqeenSectionCard(onClick = { onOpen(section) }, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = LocalYaqeenColors.current.gold)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
