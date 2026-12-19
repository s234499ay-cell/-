package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.BreadcrumbNode
import com.example.model.CityOption
import com.example.model.NotificationPreferences
import com.example.model.ThemeMode
import com.example.notifications.NotificationScheduler
import com.example.notifications.PrayerAlarmReceiver
import com.example.ui.components.YaqeenBreadcrumbs
import com.example.ui.components.YaqeenDropdown
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.components.YaqeenSwitchRow
import com.example.ui.theme.LocalYaqeenColors
import com.example.util.IslamicCalendarAndPrayerCalculator

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    notificationPrefs: NotificationPreferences,
    selectedCity: CityOption,
    onNavigateHome: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onUpdateNotificationPrefs: ((NotificationPreferences) -> NotificationPreferences) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current
    val context = LocalContext.current

    var hasNotifPermission by remember {
        mutableStateOf(NotificationScheduler.hasNotificationPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val schedule = remember(selectedCity, strings) {
        IslamicCalendarAndPrayerCalculator.calculateTodayPrayerSchedule(
            selectedCity.latitude,
            selectedCity.longitude,
            selectedCity.timezoneHours,
            strings
        )
    }

    fun requestNotifPermissionIfNeeded() {
        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        YaqeenBreadcrumbs(
            nodes = listOf(BreadcrumbNode("settings", strings.navSettings)),
            onHomeClick = onNavigateHome,
            modifier = Modifier.widthIn(max = 680.dp)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Group 1: Appearance & Language (§4, §5, §18)
            Text(
                text = strings.appearanceGroup,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.languageLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    YaqeenDropdown(
                        selectedItem = currentLang,
                        items = AppLanguage.entries,
                        itemLabel = { it.nativeName },
                        onItemSelected = onLanguageSelected,
                        testTag = "settings_language_dropdown"
                    )

                    HorizontalDivider(color = yaqeenColors.border)

                    Text(
                        text = strings.themeModeLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            val label = when (mode) {
                                ThemeMode.AUTO -> strings.themeAuto
                                ThemeMode.LIGHT -> strings.themeLight
                                ThemeMode.DARK -> strings.themeDark
                            }
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { onThemeModeSelected(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                                modifier = Modifier.testTag("theme_mode_${mode.key}")
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Group 2: Notifications (§17, §18)
            Text(
                text = strings.notificationsGroup,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Notification permission status banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (hasNotifPermission) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else yaqeenColors.goldContainer,
                border = BorderStroke(1.dp, yaqeenColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.notifPermissionStatus}: ${if (hasNotifPermission) strings.notifGranted else strings.notifNotGranted}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (!hasNotifPermission) {
                        Button(
                            onClick = { requestNotifPermissionIfNeeded() },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(strings.grantPermission)
                        }
                    }
                }
            }

            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    // 1. Persistent Ongoing Notification
                    YaqeenSwitchRow(
                        title = strings.notifPersistentTitle,
                        subtitle = strings.notifPersistentDesc,
                        checked = notificationPrefs.persistentEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) requestNotifPermissionIfNeeded()
                            onUpdateNotificationPrefs { it.copy(persistentEnabled = enabled) }
                        },
                        testTag = "switch_notif_persistent"
                    )
                    HorizontalDivider(color = yaqeenColors.border)

                    // 2. Pre-Prayer Voice Alert
                    YaqeenSwitchRow(
                        title = strings.notifPrePrayerTitle,
                        subtitle = strings.notifPrePrayerDesc,
                        checked = notificationPrefs.prePrayerVoiceEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) requestNotifPermissionIfNeeded()
                            onUpdateNotificationPrefs { it.copy(prePrayerVoiceEnabled = enabled) }
                        },
                        testTag = "switch_notif_pre_prayer"
                    )
                    AnimatedVisibility(visible = notificationPrefs.prePrayerVoiceEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                YaqeenDropdown(
                                    selectedItem = notificationPrefs.prePrayerMinutes,
                                    items = listOf(5, 10, 15, 20),
                                    itemLabel = { "$it ${strings.minutesBeforeLabel}" },
                                    onItemSelected = { mins ->
                                        onUpdateNotificationPrefs { it.copy(prePrayerMinutes = mins) }
                                    }
                                )
                            }
                            TextButton(onClick = {
                                requestNotifPermissionIfNeeded()
                                NotificationScheduler.triggerImmediateTest(
                                    context,
                                    PrayerAlarmReceiver.TYPE_PRE_PRAYER_VOICE,
                                    schedule.nextPrayer.label,
                                    notificationPrefs.fajrSpecialPhraseEnabled,
                                    currentLang.code
                                )
                            }) { Text(strings.testNotification) }
                        }
                    }
                    HorizontalDivider(color = yaqeenColors.border)

                    // 3. Adhan (+ Fajr special phrase)
                    YaqeenSwitchRow(
                        title = strings.notifAdhanTitle,
                        subtitle = strings.notifAdhanDesc,
                        checked = notificationPrefs.adhanEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) requestNotifPermissionIfNeeded()
                            onUpdateNotificationPrefs { it.copy(adhanEnabled = enabled) }
                        },
                        testTag = "switch_notif_adhan"
                    )
                    AnimatedVisibility(visible = notificationPrefs.adhanEnabled) {
                        Column(modifier = Modifier.padding(bottom = 6.dp)) {
                            YaqeenSwitchRow(
                                title = strings.notifFajrPhraseTitle,
                                checked = notificationPrefs.fajrSpecialPhraseEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateNotificationPrefs { it.copy(fajrSpecialPhraseEnabled = enabled) }
                                },
                                testTag = "switch_notif_fajr_phrase"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = {
                                    requestNotifPermissionIfNeeded()
                                    NotificationScheduler.triggerImmediateTest(
                                        context,
                                        PrayerAlarmReceiver.TYPE_ADHAN,
                                        strings.prayersFajr,
                                        notificationPrefs.fajrSpecialPhraseEnabled,
                                        currentLang.code
                                    )
                                }) { Text(strings.testNotification) }
                            }
                        }
                    }
                    HorizontalDivider(color = yaqeenColors.border)

                    // 4. Salawat Reminder
                    YaqeenSwitchRow(
                        title = strings.notifSalawatTitle,
                        subtitle = strings.notifSalawatDesc,
                        checked = notificationPrefs.salawatEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) requestNotifPermissionIfNeeded()
                            onUpdateNotificationPrefs { it.copy(salawatEnabled = enabled) }
                        },
                        testTag = "switch_notif_salawat"
                    )
                    AnimatedVisibility(visible = notificationPrefs.salawatEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                YaqeenDropdown(
                                    selectedItem = notificationPrefs.salawatIntervalMinutes,
                                    items = listOf(15, 30, 60, 120),
                                    itemLabel = { "$it ${strings.everyMinutesLabel}" },
                                    onItemSelected = { mins ->
                                        onUpdateNotificationPrefs { it.copy(salawatIntervalMinutes = mins) }
                                    }
                                )
                            }
                            TextButton(onClick = {
                                requestNotifPermissionIfNeeded()
                                NotificationScheduler.triggerImmediateTest(
                                    context,
                                    PrayerAlarmReceiver.TYPE_SALAWAT,
                                    "",
                                    notificationPrefs.fajrSpecialPhraseEnabled,
                                    currentLang.code
                                )
                            }) { Text(strings.testNotification) }
                        }
                    }
                    HorizontalDivider(color = yaqeenColors.border)

                    // 5. Iqamah Reminder
                    YaqeenSwitchRow(
                        title = strings.notifIqamahTitle,
                        subtitle = strings.notifIqamahDesc,
                        checked = notificationPrefs.iqamahEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) requestNotifPermissionIfNeeded()
                            onUpdateNotificationPrefs { it.copy(iqamahEnabled = enabled) }
                        },
                        testTag = "switch_notif_iqamah"
                    )
                    AnimatedVisibility(visible = notificationPrefs.iqamahEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                YaqeenDropdown(
                                    selectedItem = notificationPrefs.iqamahDelayMinutes,
                                    items = listOf(5, 10, 15, 20, 25),
                                    itemLabel = { "$it ${strings.minutesAfterLabel}" },
                                    onItemSelected = { mins ->
                                        onUpdateNotificationPrefs { it.copy(iqamahDelayMinutes = mins) }
                                    }
                                )
                            }
                            TextButton(onClick = {
                                requestNotifPermissionIfNeeded()
                                NotificationScheduler.triggerImmediateTest(
                                    context,
                                    PrayerAlarmReceiver.TYPE_IQAMAH,
                                    schedule.nextPrayer.label,
                                    notificationPrefs.fajrSpecialPhraseEnabled,
                                    currentLang.code
                                )
                            }) { Text(strings.testNotification) }
                        }
                    }
                    HorizontalDivider(color = yaqeenColors.border)

                    // 6. Adhkar Reminders (Morning/Evening + Post-Prayer strictly +20 min after Adhan)
                    YaqeenSwitchRow(
                        title = strings.notifAdhkarMorningEveningTitle,
                        checked = notificationPrefs.adhkarMorningEveningEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) requestNotifPermissionIfNeeded()
                            onUpdateNotificationPrefs { it.copy(adhkarMorningEveningEnabled = enabled) }
                        },
                        testTag = "switch_notif_adhkar_me"
                    )
                    HorizontalDivider(color = yaqeenColors.border)
                    YaqeenSwitchRow(
                        title = strings.notifAdhkarPostPrayerTitle,
                        subtitle = strings.notifAdhkarPostPrayerDesc,
                        checked = notificationPrefs.adhkarPostPrayerEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) requestNotifPermissionIfNeeded()
                            onUpdateNotificationPrefs { it.copy(adhkarPostPrayerEnabled = enabled) }
                        },
                        testTag = "switch_notif_adhkar_post"
                    )
                    AnimatedVisibility(visible = notificationPrefs.adhkarPostPrayerEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                requestNotifPermissionIfNeeded()
                                NotificationScheduler.triggerImmediateTest(
                                    context,
                                    PrayerAlarmReceiver.TYPE_ADHKAR_POST_PRAYER,
                                    schedule.nextPrayer.label,
                                    notificationPrefs.fajrSpecialPhraseEnabled,
                                    currentLang.code
                                )
                            }) { Text(strings.testNotification) }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
