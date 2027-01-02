package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.*

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    selectedCity: CityOption,
    onNavigateHome: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onOpen: (AppSection) -> Unit
) {
    val context = LocalContext.current
    val skin = SkinStore.key(context)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onNavigateHome) { Icon(Icons.Rounded.Home, "الرئيسية") }
            Text(com.example.localization.tr("الإعدادات"), style = MaterialTheme.typography.headlineSmall)
        }

        Group("المظهر") {
            val modes = listOf(ThemeMode.AUTO to "تلقائي", ThemeMode.LIGHT to "فاتح", ThemeMode.DARK to "داكن")
            val swatches = modes.map { (mode, label) ->
                Swatch(label, if (mode == ThemeMode.DARK) Color(0xFF171E2B) else Color(0xFFF4F0E9),
                    skin.isEmpty() && themeMode == mode) { SkinStore.set(context, ""); onThemeModeSelected(mode) }
            } + YaqeenSkins.map { s ->
                Swatch(s.label, s.background, skin == s.key) { SkinStore.set(context, s.key) }
            }
            swatches.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { item ->
                        Column(
                            Modifier.weight(1f).clickable(onClick = item.select).padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.size(52.dp).background(item.color, CircleShape).border(
                                    if (item.selected) 3.dp else 1.dp, LocalYaqeenColors.current.gold, CircleShape
                                )
                            )
                            Text(item.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Group("اللغة") {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach {
                    AssistChip({ onLanguageSelected(it) }, { Text(it.nativeName) })
                }
            }
        }

        Group("أوقات الصلاة") {
            Text("الموقع الحالي: ${selectedCity.latitude.toString().take(7)}, ${selectedCity.longitude.toString().take(7)}")
            Text(com.example.localization.tr("لتغيير الموقع افتح تبويب القبلة واضغط «موقعي»"), style = MaterialTheme.typography.bodySmall)
        }

        Link(Icons.Rounded.Person, "الحساب الشخصي") { onOpen(AppSection.PROFILE) }
        Link(Icons.Rounded.Info, "عن التطبيق") { onOpen(AppSection.ABOUT) }
    }
}

@Composable
fun NotificationsScreen(
    notificationPrefs: NotificationPreferences,
    onBack: () -> Unit,
    onUpdateNotificationPrefs: ((NotificationPreferences) -> NotificationPreferences) -> Unit
) {
    fun update(change: (NotificationPreferences) -> NotificationPreferences) = onUpdateNotificationPrefs(change)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع") }
            Text(com.example.localization.tr("الإشعارات"), style = MaterialTheme.typography.headlineSmall)
        }

        Group("التنبيهات") {
            val p = notificationPrefs
            Toggle(Icons.Rounded.PushPin, "الإشعار الدائم", p.persistentEnabled) { v -> update { it.copy(persistentEnabled = v) } }
            Toggle(Icons.Rounded.Notifications, "الأذان", p.adhanEnabled) { v -> update { it.copy(adhanEnabled = v) } }
            Toggle(Icons.Rounded.RecordVoiceOver, "تنبيه قبل الصلاة (${p.prePrayerMinutes} د)", p.prePrayerVoiceEnabled) { v -> update { it.copy(prePrayerVoiceEnabled = v) } }
            Minutes(listOf(5, 10, 15, 30), p.prePrayerMinutes) { v -> update { it.copy(prePrayerMinutes = v) } }
            Toggle(Icons.Rounded.WbTwilight, "عبارة خاصة للفجر", p.fajrSpecialPhraseEnabled) { v -> update { it.copy(fajrSpecialPhraseEnabled = v) } }
            Toggle(Icons.Rounded.Timer, "الإقامة (بعد ${p.iqamahDelayMinutes} د)", p.iqamahEnabled) { v -> update { it.copy(iqamahEnabled = v) } }
            Minutes(listOf(10, 15, 20, 25), p.iqamahDelayMinutes) { v -> update { it.copy(iqamahDelayMinutes = v) } }
            Toggle(Icons.Rounded.Favorite, "الصلاة على النبي ﷺ (كل ${p.salawatIntervalMinutes} د)", p.salawatEnabled) { v -> update { it.copy(salawatEnabled = v) } }
            Minutes(listOf(15, 30, 60, 120), p.salawatIntervalMinutes) { v -> update { it.copy(salawatIntervalMinutes = v) } }
            Toggle(Icons.Rounded.WbSunny, "أذكار الصباح والمساء", p.adhkarMorningEveningEnabled) { v -> update { it.copy(adhkarMorningEveningEnabled = v) } }
            Toggle(Icons.Rounded.MenuBook, "أذكار بعد الصلاة", p.adhkarPostPrayerEnabled) { v -> update { it.copy(adhkarPostPrayerEnabled = v) } }
        }
    }
}

@Composable
private fun Link(icon: ImageVector, label: String, onClick: () -> Unit) {
    YaqeenSectionCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = LocalYaqeenColors.current.gold)
            Spacer(Modifier.width(12.dp))
            Text(label)
        }
    }
}

private class Swatch(val label: String, val color: Color, val selected: Boolean, val select: () -> Unit)

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title, color = LocalYaqeenColors.current.gold, style = MaterialTheme.typography.titleSmall)
    YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), content = content)
    }
}

@Composable
private fun Toggle(icon: ImageVector, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = LocalYaqeenColors.current.gold)
        Spacer(Modifier.width(12.dp))
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun Minutes(options: List<Int>, current: Int, onPick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { FilterChip(it == current, { onPick(it) }, { Text("$it د") }) }
    }
}
