package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.AppConfig
import com.example.model.AppSection
import com.example.model.AppTranslationOverride
import com.example.model.MediaItem
import com.example.ui.components.YaqeenDropdown
import com.example.ui.components.YaqeenManagedImage
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.components.YaqeenSwitchRow
import com.example.ui.theme.LocalYaqeenColors

@Composable
fun OwnerStudioScreen(
    isOwner: Boolean,
    homeConfig: AppConfig,
    translations: List<AppTranslationOverride>,
    mediaItems: List<MediaItem>,
    onNavigateHome: () -> Unit,
    onNavigateSection: (AppSection) -> Unit,
    onSaveHomeConfig: (AppConfig) -> Unit,
    onSaveTranslation: (AppTranslationOverride) -> Unit,
    onDeleteTranslation: (String) -> Unit,
    onSaveMediaItem: (MediaItem) -> Unit,
    onDeleteMediaItem: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current

    var editingTranslation by remember { mutableStateOf<AppTranslationOverride?>(null) }
    var creatingTranslation by remember { mutableStateOf(false) }

    var editingMedia by remember { mutableStateOf<MediaItem?>(null) }
    var creatingMedia by remember { mutableStateOf(false) }

    var showEditBannerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!isOwner) {
            Text(
                text = strings.ownerOnlyNotice,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(24.dp)
            )
            return
        }

        val currentOrder = remember(homeConfig.sectionOrder) {
            val base = listOf("quran", "adhkar", "prayer_rulings", "qibla")
            (homeConfig.sectionOrder.filter { it in base } + base).distinct()
        }

        fun sectionTitle(key: String): String = when (key) {
            "quran" -> strings.navQuran
            "adhkar" -> strings.navAdhkar
            "prayer_rulings" -> strings.navPrayerRulings
            else -> strings.navQibla
        }

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Verified Server-Side Owner Role Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = yaqeenColors.goldContainer,
                border = BorderStroke(1.dp, yaqeenColors.gold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = yaqeenColors.gold,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.ownerBadge,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.ownerServerVerifiedNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = yaqeenColors.secondaryText
                        )
                    }
                }
            }

            // Section Visibility & Ordering
            Text(
                text = strings.manageHomeContent,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    currentOrder.forEachIndexed { idx, key ->
                        val isVisible = key !in homeConfig.hiddenSections
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val mutable = currentOrder.toMutableList()
                                    val temp = mutable[idx - 1]
                                    mutable[idx - 1] = mutable[idx]
                                    mutable[idx] = temp
                                    onSaveHomeConfig(homeConfig.copy(sectionOrder = mutable))
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowUpward,
                                    contentDescription = strings.moveUp,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                enabled = idx < currentOrder.lastIndex,
                                onClick = {
                                    val mutable = currentOrder.toMutableList()
                                    val temp = mutable[idx + 1]
                                    mutable[idx + 1] = mutable[idx]
                                    mutable[idx] = temp
                                    onSaveHomeConfig(homeConfig.copy(sectionOrder = mutable))
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.ArrowDownward,
                                    contentDescription = strings.moveDown,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                YaqeenSwitchRow(
                                    title = sectionTitle(key),
                                    checked = isVisible,
                                    onCheckedChange = { checked ->
                                        val updatedHidden = if (checked) {
                                            homeConfig.hiddenSections - key
                                        } else {
                                            (homeConfig.hiddenSections + key).distinct()
                                        }
                                        onSaveHomeConfig(
                                            homeConfig.copy(hiddenSections = updatedHidden)
                                        )
                                    }
                                )
                            }
                        }
                        if (idx < currentOrder.lastIndex) {
                            HorizontalDivider(color = yaqeenColors.border)
                        }
                    }
                }
            }

            // Home Banner & General Announcement Card
            YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.heroBannerLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { showEditBannerDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("owner_edit_banner_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.editAction)
                        }
                    }
                    YaqeenManagedImage(
                        imageRef = homeConfig.heroImageUrl,
                        contentDescription = strings.heroBannerLabel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    if (homeConfig.announcementText.isNotBlank()) {
                        Text(
                            text = homeConfig.announcementText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Quick jump buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onNavigateSection(AppSection.ADHKAR) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.navAdhkar)
                }
                Button(
                    onClick = { onNavigateSection(AppSection.PRAYER_RULINGS) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.navPrayerRulings)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onNavigateSection(AppSection.QURAN) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.navQuran)
                }
                OutlinedButton(
                    onClick = { onNavigateSection(AppSection.ABOUT) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.navAbout)
                }
            }

            // Images & Media Management
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.manageImages,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = { creatingMedia = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("owner_add_media_btn")
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(strings.addAction)
                }
            }

            mediaItems.forEach { media ->
                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        YaqeenManagedImage(
                            imageRef = media.imageUrl,
                            contentDescription = media.localizedTitle(lang),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = media.localizedTitle(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${media.sectionKey} • ${media.imageUrl}",
                                style = MaterialTheme.typography.bodySmall,
                                color = yaqeenColors.secondaryText,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { editingMedia = media }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = strings.editAction,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteMediaItem(media.id) }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = strings.deleteAction,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Translations Management
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.manageTranslations,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = { creatingTranslation = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("owner_add_translation_btn")
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(strings.addAction)
                }
            }

            translations.forEach { t ->
                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                t.translationKey,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text("AR: ${t.ar}", style = MaterialTheme.typography.bodySmall)
                            if (t.en.isNotBlank()) {
                                Text(
                                    "EN: ${t.en}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = yaqeenColors.secondaryText
                                )
                            }
                        }
                        IconButton(onClick = { editingTranslation = t }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = strings.editAction,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteTranslation(t.id) }) {
                            Icon(
                                Icons.Rounded.Delete,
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

    if (showEditBannerDialog) {
        var heroImageUrl by remember(homeConfig) {
            mutableStateOf(homeConfig.heroImageUrl)
        }
        var announcement by remember(homeConfig) {
            mutableStateOf(homeConfig.announcementText)
        }
        AlertDialog(
            onDismissRequest = { showEditBannerDialog = false },
            title = { Text(strings.heroBannerLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = heroImageUrl,
                        onValueChange = { heroImageUrl = it },
                        label = { Text(strings.imageUrlLabel) },
                        placeholder = {
                            Text("https://... or asset://img_home_banner")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = { heroImageUrl = "asset://img_home_banner" }
                        ) {
                            Text("Banner")
                        }
                        TextButton(
                            onClick = { heroImageUrl = "asset://img_yaqeen_icon" }
                        ) {
                            Text("Emblem")
                        }
                        TextButton(onClick = { heroImageUrl = "" }) {
                            Text(strings.deleteAction)
                        }
                    }
                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { announcement = it },
                        label = { Text(strings.announcementLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveHomeConfig(
                        homeConfig.copy(
                            heroImageUrl = heroImageUrl.trim(),
                            announcementText = announcement.trim()
                        )
                    )
                    showEditBannerDialog = false
                }) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditBannerDialog = false }) {
                    Text(strings.cancelAction)
                }
            }
        )
    }

    val mediaTarget = editingMedia ?: if (creatingMedia) {
        MediaItem(imageUrl = "asset://img_home_banner")
    } else {
        null
    }

    if (mediaTarget != null) {
        var titleAr by remember(mediaTarget) { mutableStateOf(mediaTarget.titleAr) }
        var titleEn by remember(mediaTarget) { mutableStateOf(mediaTarget.titleEn) }
        var imageUrl by remember(mediaTarget) { mutableStateOf(mediaTarget.imageUrl) }
        var sectionKey by remember(mediaTarget) {
            mutableStateOf(mediaTarget.sectionKey.ifBlank { "home" })
        }
        var visible by remember(mediaTarget) { mutableStateOf(mediaTarget.visible) }
        val sections = listOf("home", "featured", "quran", "about", "general")

        AlertDialog(
            onDismissRequest = {
                editingMedia = null
                creatingMedia = false
            },
            title = { Text(strings.manageImages) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text(strings.imageUrlLabel) },
                        placeholder = {
                            Text("https://... or asset://img_home_banner")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        strings.imageSectionLabel,
                        style = MaterialTheme.typography.labelMedium
                    )
                    YaqeenDropdown(
                        selectedItem = sectionKey,
                        items = sections,
                        itemLabel = { it },
                        onItemSelected = { sectionKey = it }
                    )
                    YaqeenSwitchRow(
                        title = strings.visibleLabel,
                        checked = visible,
                        onCheckedChange = { visible = it }
                    )
                }
            },
            confirmButton = {
                val urlOk = imageUrl.trim().startsWith("https://") ||
                    imageUrl.trim().startsWith("asset://")

                Button(
                    enabled = titleAr.isNotBlank() && urlOk,
                    onClick = {
                        onSaveMediaItem(
                            mediaTarget.copy(
                                titleAr = titleAr,
                                titleEn = titleEn,
                                imageUrl = imageUrl.trim(),
                                sectionKey = sectionKey,
                                visible = visible,
                                sortOrder = if (mediaTarget.id.isBlank()) {
                                    (mediaItems.size + 1).toLong()
                                } else {
                                    mediaTarget.sortOrder
                                }
                            )
                        )
                        editingMedia = null
                        creatingMedia = false
                    }
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingMedia = null
                        creatingMedia = false
                    }
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }

    val translationTarget = editingTranslation ?: if (creatingTranslation) {
        AppTranslationOverride(translationKey = "app_tagline")
    } else {
        null
    }

    if (translationTarget != null) {
        var key by remember(translationTarget) {
            mutableStateOf(translationTarget.translationKey)
        }
        var ar by remember(translationTarget) { mutableStateOf(translationTarget.ar) }
        var en by remember(translationTarget) { mutableStateOf(translationTarget.en) }
        var fr by remember(translationTarget) { mutableStateOf(translationTarget.fr) }
        var tr by remember(translationTarget) { mutableStateOf(translationTarget.tr) }
        var idText by remember(translationTarget) {
            mutableStateOf(translationTarget.idLang)
        }
        var ur by remember(translationTarget) { mutableStateOf(translationTarget.ur) }

        AlertDialog(
            onDismissRequest = {
                editingTranslation = null
                creatingTranslation = false
            },
            title = { Text(strings.manageTranslations) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = key,
                        onValueChange = { key = it },
                        label = { Text("Key (e.g. app_tagline)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ar,
                        onValueChange = { ar = it },
                        label = { Text("العربية") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = en,
                        onValueChange = { en = it },
                        label = { Text("English") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fr,
                        onValueChange = { fr = it },
                        label = { Text("Français") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tr,
                        onValueChange = { tr = it },
                        label = { Text("Türkçe") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = idText,
                        onValueChange = { idText = it },
                        label = { Text("Indonesia") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ur,
                        onValueChange = { ur = it },
                        label = { Text("اردو") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = key.isNotBlank() && ar.isNotBlank(),
                    onClick = {
                        onSaveTranslation(
                            translationTarget.copy(
                                translationKey = key,
                                ar = ar,
                                en = en,
                                fr = fr,
                                tr = tr,
                                idLang = idText,
                                ur = ur
                            )
                        )
                        editingTranslation = null
                        creatingTranslation = false
                    }
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingTranslation = null
                        creatingTranslation = false
                    }
                ) {
                    Text(strings.cancelAction)
                }
            }
        )
    }
}
