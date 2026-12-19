package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DefaultIslamicContent
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.QuranCatalogItem
import com.example.model.SurahEntry
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalYaqeenColors

/**
 * Quran Section (§13):
 * - NO Breadcrumbs anywhere in Quran (main or internal pages)
 * - ZERO empty space reserved for breadcrumbs
 * - Calm, decluttered Mushaf & Surah reading experience
 */
@Composable
fun QuranScreen(
    quranCatalog: List<QuranCatalogItem>,
    isOwner: Boolean,
    onSaveQuranItem: (QuranCatalogItem) -> Unit,
    onDeleteQuranItem: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedSurah by remember { mutableStateOf<SurahEntry?>(null) }
    var showAddCatalogDialog by remember { mutableStateOf(false) }
    var editingCatalogItem by remember { mutableStateOf<QuranCatalogItem?>(null) }

    if (selectedSurah != null) {
        BackHandler { selectedSurah = null }
        SurahReaderView(
            surah = selectedSurah!!,
            onBack = { selectedSurah = null }
        )
        return
    }

    val filteredSurahs = remember(searchQuery) {
        if (searchQuery.isBlank()) DefaultIslamicContent.surahList
        else DefaultIslamicContent.surahList.filter {
            it.nameAr.contains(searchQuery, ignoreCase = true) ||
                it.nameEn.contains(searchQuery, ignoreCase = true) ||
                it.number.toString() == searchQuery.trim()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchSurahHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.mushafEditionsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isOwner) {
                        TextButton(onClick = { showAddCatalogDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addAction)
                        }
                    }
                }
            }

            items(quranCatalog.filter { it.visible || isOwner }, key = { it.id }) { catalog ->
                YaqeenSectionCard(
                    onClick = {
                        val surah = DefaultIslamicContent.surahList.firstOrNull {
                            it.number == catalog.surahNumber.toInt()
                        } ?: DefaultIslamicContent.surahList.first()
                        selectedSurah = surah
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLanguage.AR || lang == AppLanguage.UR) catalog.titleAr else catalog.titleEn.ifBlank { catalog.titleAr },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (lang == AppLanguage.AR || lang == AppLanguage.UR) catalog.descriptionAr else catalog.descriptionEn.ifBlank { catalog.descriptionAr },
                                style = MaterialTheme.typography.bodySmall,
                                color = yaqeenColors.secondaryText
                            )
                        }
                        if (isOwner) {
                            IconButton(onClick = { editingCatalogItem = catalog }) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = strings.editAction,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteQuranItem(catalog.id) }) {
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

            item {
                Text(
                    text = strings.surahsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(filteredSurahs, key = { it.number }) { surah ->
                YaqeenSectionCard(
                    onClick = { selectedSurah = surah },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surah_card_${surah.number}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, yaqeenColors.gold.copy(alpha = 0.5f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${surah.number}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLanguage.AR || lang == AppLanguage.UR) "سورة ${surah.nameAr}" else surah.nameEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${if (surah.isMeccan) strings.meccanLabel else strings.medinanLabel} • ${surah.ayahCount} ${strings.ayahsCountLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = yaqeenColors.secondaryText
                            )
                        }
                        Text(
                            text = surah.nameAr,
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    val catalogTarget = editingCatalogItem ?: if (showAddCatalogDialog) {
        QuranCatalogItem(
            surahNumber = 1L,
            ayahCount = 7L,
            revelationType = "mushaf",
            sortOrder = (quranCatalog.size + 1).toLong()
        )
    } else null
    if (catalogTarget != null) {
        var titleAr by remember(catalogTarget) { mutableStateOf(catalogTarget.titleAr) }
        var titleEn by remember(catalogTarget) { mutableStateOf(catalogTarget.titleEn) }
        var descAr by remember(catalogTarget) { mutableStateOf(catalogTarget.descriptionAr) }
        AlertDialog(
            onDismissRequest = { showAddCatalogDialog = false; editingCatalogItem = null },
            title = { Text(strings.mushafEditionsTitle) },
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
                        value = descAr,
                        onValueChange = { descAr = it },
                        label = { Text(strings.bodyArLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = titleAr.isNotBlank(),
                    onClick = {
                        onSaveQuranItem(
                            catalogTarget.copy(
                                titleAr = titleAr,
                                titleEn = titleEn,
                                descriptionAr = descAr
                            )
                        )
                        showAddCatalogDialog = false
                        editingCatalogItem = null
                    }
                ) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { showAddCatalogDialog = false; editingCatalogItem = null }) { Text(strings.cancelAction) }
            }
        )
    }
}

@Composable
private fun SurahReaderView(
    surah: SurahEntry,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val yaqeenColors = LocalYaqeenColors.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("quran_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backToSurahs,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = if (lang == AppLanguage.AR || lang == AppLanguage.UR) "سورة ${surah.nameAr}" else surah.nameEn,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${if (surah.isMeccan) strings.meccanLabel else strings.medinanLabel} • ${surah.ayahCount} ${strings.ayahsCountLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = yaqeenColors.secondaryText
                        )
                    }
                }
            }

            if (surah.number != 1 && surah.number != 9) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.bismillah,
                            fontFamily = AmiriFontFamily,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            items(surah.ayahs, key = { it.number }) { ayah ->
                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${ayah.arabic} ﴿${ayah.number}﴾",
                            fontFamily = AmiriFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 38.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (lang != AppLanguage.AR && ayah.translationEn.isNotBlank()) {
                            HorizontalDivider(
                                color = yaqeenColors.border,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                            Text(
                                text = ayah.translationEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = yaqeenColors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}
