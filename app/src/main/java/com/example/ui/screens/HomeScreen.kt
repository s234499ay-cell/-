package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.AppConfig
import com.example.model.AppSection
import com.example.model.CityOption
import com.example.model.FeaturedItem
import com.example.ui.components.YaqeenManagedImage
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.components.YaqeenSwitchRow
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalYaqeenColors
import com.example.util.IslamicCalendarAndPrayerCalculator

@Composable
fun HomeScreen(
    homeConfig: AppConfig,
    featuredItems: List<FeaturedItem>,
    selectedCity: CityOption,
    isOwner: Boolean,
    onNavigateSection: (AppSection) -> Unit,
    onSaveHomeConfig: (AppConfig) -> Unit,
    onSaveFeaturedItem: (FeaturedItem) -> Unit,
    onDeleteFeaturedItem: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current

    val hijriDate = remember(lang) {
        IslamicCalendarAndPrayerCalculator.getHijriDateFormatted(lang)
    }
    val gregDate = remember(lang) {
        IslamicCalendarAndPrayerCalculator.getGregorianDateFormatted(lang)
    }
    val dayName = remember(lang) {
        IslamicCalendarAndPrayerCalculator.getDayName(lang)
    }
    val schedule = remember(selectedCity, lang, strings) {
        IslamicCalendarAndPrayerCalculator.calculateTodayPrayerSchedule(
            latitude = selectedCity.latitude,
            longitude = selectedCity.longitude,
            timezoneHours = selectedCity.timezoneHours,
            strings = strings
        )
    }

    var showEditDailyDhikr by remember { mutableStateOf(false) }
    var editingFeatured by remember { mutableStateOf<FeaturedItem?>(null) }
    var showCreateFeatured by remember { mutableStateOf(false) }

    val orderedSections = remember(
        homeConfig.sectionOrder,
        homeConfig.hiddenSections
    ) {
        val base = listOf("quran", "adhkar", "prayer_rulings", "qibla")
        val order = (
            homeConfig.sectionOrder.filter { it in base } + base
        ).distinct()

        order.filter { it !in homeConfig.hiddenSections }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // التاريخ الهجري والميلادي والصلاة القادمة
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = yaqeenColors.cardSurface,
                border = BorderStroke(1.dp, yaqeenColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    YaqeenManagedImage(
                        imageRef = homeConfig.heroImageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.22f,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(18.dp))
                    )

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(
                                            alpha = 0.90f
                                        ),
                                        MaterialTheme.colorScheme.primary.copy(
                                            alpha = 0.72f
                                        )
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = dayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yaqeenColors.gold,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = hijriDate,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = gregDate,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    yaqeenColors.gold.copy(alpha = 0.55f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 8.dp
                                    ),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = yaqeenColors.gold,
                                            modifier = Modifier.size(14.dp)
                                        )

                                        Spacer(Modifier.width(4.dp))

                                        Text(
                                            text = strings.nextPrayerLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }

                                    Text(
                                        text = "${schedule.nextPrayer.label} • ${schedule.nextPrayer.formatted()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )

                                    val hrs = schedule.remainingMinutes / 60
                                    val mins = schedule.remainingMinutes % 60

                                    Text(
                                        text = if (hrs > 0) {
                                            "${hrs}h ${mins}m"
                                        } else {
                                            "${mins}m"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = yaqeenColors.gold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (homeConfig.announcementText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = yaqeenColors.goldContainer,
                    border = BorderStroke(
                        1.dp,
                        yaqeenColors.gold.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = homeConfig.announcementText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(
                            horizontal = 14.dp,
                            vertical = 10.dp
                        )
                    )
                }
            }

            // الأقسام الرئيسية
            Text(
                text = strings.mainSectionsTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            orderedSections.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { key ->
                        HomeQuickSectionCard(
                            sectionKey = key,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val target = when (key) {
                                    "quran" -> AppSection.QURAN
                                    "adhkar" -> AppSection.ADHKAR
                                    "prayer_rulings" -> AppSection.PRAYER_RULINGS
                                    else -> AppSection.QIBLA
                                }
                                onNavigateSection(target)
                            }
                        )
                    }

                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // الذكر اليومي
            YaqeenSectionCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = R.drawable.ic_tasbih
                                ),
                                contentDescription = null,
                                tint = yaqeenColors.gold,
                                modifier = Modifier.size(20.dp)
                            )

                            Spacer(Modifier.width(8.dp))

                            Text(
                                text = strings.dailyDhikrTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (isOwner) {
                            IconButton(
                                onClick = {
                                    showEditDailyDhikr = true
                                },
                                modifier = Modifier.testTag(
                                    "owner_edit_daily_dhikr"
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = strings.editAction,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = homeConfig.dailyDhikrText.ifBlank {
                            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ"
                        },
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (homeConfig.dailyDhikrSource.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = homeConfig.dailyDhikrSource,
                            style = MaterialTheme.typography.bodySmall,
                            color = yaqeenColors.secondaryText
                        )
                    }
                }
            }

            // المحتوى المميز
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.featuredTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (isOwner) {
                    TextButton(
                        onClick = {
                            showCreateFeatured = true
                        },
                        modifier = Modifier.testTag(
                            "owner_add_featured"
                        )
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(Modifier.width(4.dp))

                        Text(strings.addAction)
                    }
                }
            }

            featuredItems
                .filter { it.visible || isOwner }
                .forEach { item ->
                    YaqeenSectionCard(
                        onClick = {
                            val target = when (item.targetSection) {
                                "quran" -> AppSection.QURAN
                                "prayer_rulings" -> AppSection.PRAYER_RULINGS
                                "qibla" -> AppSection.QIBLA
                                else -> AppSection.ADHKAR
                            }

                            onNavigateSection(target)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.imageUrl.isNotBlank()) {
                                YaqeenManagedImage(
                                    imageRef = item.imageUrl,
                                    contentDescription = item.localizedTitle(lang),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = yaqeenColors.goldContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = yaqeenColors.gold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = item.localizedTitle(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                val summary = item.localizedSummary(lang)

                                if (summary.isNotBlank()) {
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = yaqeenColors.secondaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isOwner) {
                                IconButton(
                                    onClick = {
                                        editingFeatured = item
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = strings.editAction,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        onDeleteFeaturedItem(item.id)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = strings.deleteAction,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
        }
    }

    // نافذة تعديل الذكر اليومي
    if (showEditDailyDhikr) {
        var text by remember {
            mutableStateOf(homeConfig.dailyDhikrText)
        }

        var source by remember {
            mutableStateOf(homeConfig.dailyDhikrSource)
        }

        AlertDialog(
            onDismissRequest = {
                showEditDailyDhikr = false
            },
            title = {
                Text(strings.dailyDhikrTitle)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            text = it
                        },
                        label = {
                            Text(strings.dhikrTextLabel)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = source,
                        onValueChange = {
                            source = it
                        },
                        label = {
                            Text(strings.bodyArLabel)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveHomeConfig(
                            homeConfig.copy(
                                dailyDhikrText = text,
                                dailyDhikrSource = source
                            )
                        )
                        showEditDailyDhikr = false
                    }
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showEditDailyDhikr = false
                    }
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }

    // نافذة إضافة أو تعديل المحتوى المميز
    val featuredDialogTarget = editingFeatured
        ?: if (showCreateFeatured) FeaturedItem() else null

    if (featuredDialogTarget != null) {
        var titleAr by remember(featuredDialogTarget) {
            mutableStateOf(featuredDialogTarget.titleAr)
        }

        var titleEn by remember(featuredDialogTarget) {
            mutableStateOf(featuredDialogTarget.titleEn)
        }

        var summaryAr by remember(featuredDialogTarget) {
            mutableStateOf(featuredDialogTarget.summaryAr)
        }

        var imageUrl by remember(featuredDialogTarget) {
            mutableStateOf(featuredDialogTarget.imageUrl)
        }

        var visible by remember(featuredDialogTarget) {
            mutableStateOf(featuredDialogTarget.visible)
        }

        AlertDialog(
            onDismissRequest = {
                editingFeatured = null
                showCreateFeatured = false
            },
            title = {
                Text(strings.featuredTitle)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titleAr,
                        onValueChange = {
                            titleAr = it
                        },
                        label = {
                            Text(strings.titleArLabel)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = {
                            titleEn = it
                        },
                        label = {
                            Text(strings.titleEnLabel)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = summaryAr,
                        onValueChange = {
                            summaryAr = it
                        },
                        label = {
                            Text(strings.bodyArLabel)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = {
                            imageUrl = it
                        },
                        label = {
                            Text(strings.imageUrlLabel)
                        },
                        placeholder = {
                            Text("https://... or asset://img_home_banner")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    YaqeenSwitchRow(
                        title = strings.visibleLabel,
                        checked = visible,
                        onCheckedChange = {
                            visible = it
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = titleAr.isNotBlank(),
                    onClick = {
                        onSaveFeaturedItem(
                            featuredDialogTarget.copy(
                                titleAr = titleAr,
                                titleEn = titleEn,
                                summaryAr = summaryAr,
                                imageUrl = imageUrl.trim(),
                                visible = visible
                            )
                        )

                        editingFeatured = null
                        showCreateFeatured = false
                    }
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingFeatured = null
                        showCreateFeatured = false
                    }
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }
}

@Composable
private fun HomeQuickSectionCard(
    sectionKey: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val yaqeenColors = LocalYaqeenColors.current

    val title: String
    val subtitle: String

    when (sectionKey) {
        "quran" -> {
            title = strings.navQuran
            subtitle = strings.quranSubtitle
        }

        "adhkar" -> {
            title = strings.navAdhkar
            subtitle = strings.adhkarSubtitle
        }

        "prayer_rulings" -> {
            title = strings.navPrayerRulings
            subtitle = strings.prayerSubtitle
        }

        else -> {
            title = strings.navQibla
            subtitle = strings.qiblaSubtitle
        }
    }

    YaqeenSectionCard(
        onClick = onClick,
        modifier = modifier
            .height(104.dp)
            .testTag("home_card_$sectionKey")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    when (sectionKey) {
                        "quran" -> Icon(
                            Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )

                        "adhkar" -> Icon(
                            painter = painterResource(
                                id = R.drawable.ic_tasbih
                            ),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )

                        "prayer_rulings" -> Icon(
                            Icons.Rounded.Mosque,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )

                        else -> Icon(
                            Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = yaqeenColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
