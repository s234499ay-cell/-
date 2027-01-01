package com.example.ui.screens

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

private val YaqeenNavy = Color(0xFF263044)
private val YaqeenVelvet = Color(0xFF46516B)
private val YaqeenGold = Color(0xFFB49A78)
private val YaqeenStone = Color(0xFF8D806F)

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
    // تحديث كل ثانية حتى يتحرك العد التنازلي
    var tick by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000L - System.currentTimeMillis() % 1000L)
            tick++
        }
    }
    val schedule = remember(selectedCity, lang, strings, tick) {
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

    val orderedSections = remember(homeConfig.sectionOrder, homeConfig.hiddenSections) {
        val base = listOf("quran", "adhkar", "prayer_rulings", "qibla")
        val order = (homeConfig.sectionOrder.filter { it in base } + base).distinct()
        order.filter { it !in homeConfig.hiddenSections }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // رأس الصفحة
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            YaqeenManagedImage(
                                imageRef = "asset://yaqeen_logo",
                                fallbackDrawableRes = com.example.ui.components.yaqeenLogoRes(),
                                contentDescription = "يقين",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    
                            )
                        }
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.yaqeen_word),
                            contentDescription = "يقين",
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
                            modifier = Modifier.height(40.dp)
                        )
                        Text(
                            text = "طمأنينةٌ ترافق يومك",
                            style = MaterialTheme.typography.labelSmall,
                            color = yaqeenColors.secondaryText
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onNavigateSection(AppSection.NOTIFICATIONS) }) {
                        Icon(Icons.Rounded.Notifications, "الإشعارات", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = { onNavigateSection(AppSection.SETTINGS) },
                        modifier = Modifier.testTag("home_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "الإعدادات",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (isOwner) {
                        IconButton(
                            onClick = { onNavigateSection(AppSection.OWNER_STUDIO) },
                            modifier = Modifier.testTag("home_owner_studio")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "استوديو المالك",
                                tint = yaqeenColors.gold
                            )
                        }
                    }
                }
            }

            // الصلاة القادمة
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = YaqeenNavy
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .background(
                                Brush.horizontalGradient(listOf(YaqeenNavy, YaqeenVelvet))
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(19.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = strings.nextPrayerLabel,
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = schedule.nextPrayer.label,
                                    color = Color.White,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mosque,
                                        contentDescription = null,
                                        tint = YaqeenGold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = schedule.nextPrayer.formatted(),
                            color = YaqeenGold,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        val seconds = (schedule.remainingMillis / 1000).coerceAtLeast(0)
                        Text(
                            text = "متبقي " + String.format(
                                java.util.Locale.US, "%02d:%02d:%02d",
                                seconds / 3600, seconds / 60 % 60, seconds % 60
                            ),
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        // نسبة ما مضى بين الصلاة السابقة والقادمة
                        val nextMinute = schedule.nextPrayer.hour * 60 + schedule.nextPrayer.minute
                        val previousMinute = schedule.slots
                            .map { it.hour * 60 + it.minute }
                            .filter { it < nextMinute }
                            .maxOrNull()
                            ?: (schedule.slots.last().hour * 60 + schedule.slots.last().minute)
                        val span = ((nextMinute - previousMinute + 1440) % 1440).coerceAtLeast(1) * 60f
                        val passed = (1f - seconds / span).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.20f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(passed)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(YaqeenGold)
                            )
                        }
                    }
                }
            }

            // مواقيت اليوم
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = yaqeenColors.cardSurface,
                border = BorderStroke(1.dp, yaqeenColors.border)
            ) {
                Row(modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
                    schedule.slots.forEach { slot ->
                        val isNext = slot.id == schedule.nextPrayer.id
                        val tint = if (isNext) yaqeenColors.gold else MaterialTheme.colorScheme.onSurface
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = slot.label,
                                color = tint,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = slot.formatted().substringBefore(' '),
                                color = tint,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            RamadanCountdown()

            // بطاقة التاريخ
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = yaqeenColors.cardSurface,
                border = BorderStroke(1.dp, yaqeenColors.border)
            ) {
                Box {
                    YaqeenManagedImage(
                        imageRef = homeConfig.heroImageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.10f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = dayName,
                                color = yaqeenColors.secondaryText,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = hijriDate,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = gregDate,
                                color = yaqeenColors.secondaryText,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 17.dp, vertical = 13.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WbSunny,
                                    contentDescription = null,
                                    tint = yaqeenColors.gold,
                                    modifier = Modifier.size(23.dp)
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = "التاريخ الهجري",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            // إعلان التطبيق
            if (homeConfig.announcementText.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = yaqeenColors.goldContainer,
                    border = BorderStroke(1.dp, yaqeenColors.gold.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = yaqeenColors.gold
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = homeConfig.announcementText,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            HomeSectionHeading(
                title = strings.mainSectionsTitle,
                subtitle = "كل ما تحتاجه في مكان واحد"
            )

            // الخدمات الرئيسية
            orderedSections.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    rowItems.forEach { sectionKey ->
                        HomeQuickSectionCard(
                            sectionKey = sectionKey,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val target = when (sectionKey) {
                                    "quran" -> AppSection.QURAN
                                    "adhkar" -> AppSection.ADHKAR
                                    "prayer_rulings" -> AppSection.PRAYER_RULINGS
                                    else -> AppSection.QIBLA
                                }
                                onNavigateSection(target)
                            }
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // الذكر اليومي
            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = yaqeenColors.goldContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_tasbih),
                                        contentDescription = null,
                                        tint = yaqeenColors.gold,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.dailyDhikrTitle,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "اجعل لسانك رطبًا بذكر الله",
                                    color = yaqeenColors.secondaryText,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (isOwner) {
                            IconButton(
                                onClick = { showEditDailyDhikr = true },
                                modifier = Modifier.testTag("owner_edit_daily_dhikr")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = strings.editAction,
                                    tint = yaqeenColors.gold
                                )
                            }
                        }
                    }
                    val dhikrContext = androidx.compose.ui.platform.LocalContext.current
                    var dhikr by remember { mutableStateOf(com.example.data.DailyDhikr.today(dhikrContext)) }
                    LaunchedEffect(Unit) {
                        while (true) {
                            dhikr = com.example.data.DailyDhikr.today(dhikrContext)
                            kotlinx.coroutines.delay(60_000)
                        }
                    }
                    Text(
                        text = dhikr.first,
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = dhikr.second,
                        style = MaterialTheme.typography.bodySmall,
                        color = yaqeenColors.secondaryText
                    )
                    Button(
                        onClick = { onNavigateSection(AppSection.ADHKAR) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("انتقل إلى الأذكار")
                    }
                }
            }

            // المحتوى المميز
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeSectionHeading(
                    title = strings.featuredTitle,
                    subtitle = "مساحات مختارة لك"
                )
                if (isOwner) {
                    TextButton(
                        onClick = { showCreateFeatured = true },
                        modifier = Modifier.testTag("owner_add_featured")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addAction)
                    }
                }
            }

            val visibleFeatured = featuredItems.filter { it.visible || isOwner }
            if (visibleFeatured.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = yaqeenColors.cardSurface,
                    border = BorderStroke(1.dp, yaqeenColors.border)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = yaqeenColors.gold,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "مساحات مميزة ستظهر هنا",
                            color = yaqeenColors.secondaryText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            visibleFeatured.forEach { item ->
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
                    Column {
                        if (item.imageUrl.isNotBlank()) {
                            YaqeenManagedImage(
                                imageRef = item.imageUrl,
                                contentDescription = item.localizedTitle(lang),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 17.dp,
                                            topEnd = 17.dp
                                        )
                                    )
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.imageUrl.isBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(13.dp),
                                    color = yaqeenColors.goldContainer,
                                    modifier = Modifier.size(43.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = yaqeenColors.gold
                                        )
                                    }
                                }
                                Spacer(Modifier.width(11.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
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
                                    Spacer(Modifier.height(4.dp))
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
                                IconButton(onClick = { editingFeatured = item }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = strings.editAction,
                                        tint = yaqeenColors.gold
                                    )
                                }
                                IconButton(onClick = { onDeleteFeaturedItem(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = strings.deleteAction,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // تذييل الصفحة
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.yaqeen_word),
                    contentDescription = "يقين",
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.height(44.dp)
                )
                Text(
                    text = "طمأنينةٌ ترافق يومك",
                    color = yaqeenColors.secondaryText,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }

    // نافذة تعديل الذكر اليومي
    if (showEditDailyDhikr) {
        var text by remember { mutableStateOf(homeConfig.dailyDhikrText) }
        var source by remember { mutableStateOf(homeConfig.dailyDhikrSource) }
        AlertDialog(
            onDismissRequest = { showEditDailyDhikr = false },
            title = { Text(strings.dailyDhikrTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text(strings.dhikrTextLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = source,
                        onValueChange = { source = it },
                        label = { Text(strings.bodyArLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveHomeConfig(
                        homeConfig.copy(dailyDhikrText = text, dailyDhikrSource = source)
                    )
                    showEditDailyDhikr = false
                }) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDailyDhikr = false }) {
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
            title = { Text(strings.featuredTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleAr,
                        onValueChange = { titleAr = it },
                        label = { Text(strings.titleArLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it },
                        label = { Text(strings.titleEnLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = summaryAr,
                        onValueChange = { summaryAr = it },
                        label = { Text(strings.bodyArLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text(strings.imageUrlLabel) },
                        placeholder = { Text("https://... or asset://img_home_banner") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    YaqeenSwitchRow(
                        title = strings.visibleLabel,
                        checked = visible,
                        onCheckedChange = { visible = it }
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
                TextButton(onClick = {
                    editingFeatured = null
                    showCreateFeatured = false
                }) {
                    Text(strings.cancelAction)
                }
            }
        )
    }
}

@Composable
private fun HomeSectionHeading(
    title: String,
    subtitle: String
) {
    val yaqeenColors = LocalYaqeenColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = yaqeenColors.secondaryText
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
    val iconColor: Color

    when (sectionKey) {
        "quran" -> {
            title = strings.navQuran
            subtitle = strings.quranSubtitle
            iconColor = YaqeenGold
        }
        "adhkar" -> {
            title = strings.navAdhkar
            subtitle = strings.adhkarSubtitle
            iconColor = YaqeenGold
        }
        "prayer_rulings" -> {
            title = strings.navPrayerRulings
            subtitle = strings.prayerSubtitle
            iconColor = YaqeenGold
        }
        else -> {
            title = strings.navQibla
            subtitle = strings.qiblaSubtitle
            iconColor = YaqeenGold
        }
    }

    YaqeenSectionCard(
        onClick = onClick,
        modifier = modifier
            .height(126.dp)
            .testTag("home_card_$sectionKey")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(YaqeenNavy, YaqeenVelvet)))
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = iconColor.copy(alpha = 0.13f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when (sectionKey) {
                        "quran" -> Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(22.dp)
                        )
                        "adhkar" -> Icon(
                            painter = painterResource(id = R.drawable.ic_tasbih),
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(22.dp)
                        )
                        "prayer_rulings" -> Icon(
                            imageVector = Icons.Rounded.Mosque,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(22.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
