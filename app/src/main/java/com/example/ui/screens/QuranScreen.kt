package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuranAyahMetadata
import com.example.data.QuranJsonRepository
import com.example.data.QuranJsonSurah
import com.example.data.QuranMetadata
import com.example.data.QuranMetadataRepository
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.AppLanguage
import com.example.model.QuranCatalogItem
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalYaqeenColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class QuranBrowseTab {
    SURAHS,
    JUZ,
    QUARTERS
}

private data class QuranLoadedData(
    val surahs: List<QuranJsonSurah>,
    val metadata: QuranMetadata
)

@Composable
fun QuranScreen(
    quranCatalog: List<QuranCatalogItem>,
    isOwner: Boolean,
    onSaveQuranItem: (QuranCatalogItem) -> Unit,
    onDeleteQuranItem: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val colors = LocalYaqeenColors.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(QuranBrowseTab.SURAHS) }
    var selectedSurah by remember { mutableStateOf<QuranJsonSurah?>(null) }
    var selectedJuz by remember { mutableStateOf<Int?>(null) }
    var selectedQuarter by remember { mutableStateOf<Int?>(null) }

    val loadedData by produceState<Result<QuranLoadedData>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                QuranLoadedData(
                    surahs = QuranJsonRepository.load(context),
                    metadata = QuranMetadataRepository.load(context)
                )
            }
        }
    }

    if (selectedSurah != null) {
        BackHandler {
            selectedSurah = null
        }

        val currentSurah = selectedSurah!!

        val metadataByAyah = remember(loadedData, currentSurah.number) {
            loadedData?.getOrNull()?.metadata?.ayahs
                ?.filter { it.surahNumber == currentSurah.number }
                ?.associateBy { it.ayahNumber }
                .orEmpty()
        }

        SurahReaderView(
            surah = currentSurah,
            metadataByAyah = metadataByAyah,
            onBack = { selectedSurah = null }
        )
        return
    }

    if (selectedJuz != null || selectedQuarter != null) {
        BackHandler {
            selectedJuz = null
            selectedQuarter = null
        }

        val data = loadedData?.getOrNull()

        if (data != null) {
            val marker = if (selectedJuz != null) {
                data.metadata.juz.firstOrNull { it.number == selectedJuz }
            } else {
                data.metadata.quarters.firstOrNull {
                    it.number == selectedQuarter
                }
            }

            val surah = data.surahs.firstOrNull {
                it.number == marker?.surahNumber
            }

            if (surah != null) {
                LaunchedEffect(marker) {
                    selectedSurah = surah
                    selectedJuz = null
                    selectedQuarter = null
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when {
            loadedData == null -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("جاري تحميل المصحف...")
                }
            }

            loadedData?.isFailure == true -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "تعذر تحميل بيانات المصحف",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = loadedData?.exceptionOrNull()?.localizedMessage
                            ?: "تحقق من ملفات القرآن داخل مجلد assets.",
                        textAlign = TextAlign.Center,
                        color = colors.secondaryText
                    )
                }
            }

            else -> {
                val data = loadedData!!.getOrThrow()

                val filteredSurahs = remember(searchQuery, data.surahs) {
                    data.surahs.filter { surah ->
                        searchQuery.isBlank() ||
                            surah.nameUthmani.contains(
                                searchQuery.trim(),
                                ignoreCase = true
                            ) ||
                            surah.number.toString() == searchQuery.trim()
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                        ) {
                            Text(
                                text = "القرآن الكريم",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "مصحف المدينة المنورة • رواية حفص عن عاصم",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuranTabButton(
                                title = "السور",
                                selected = selectedTab == QuranBrowseTab.SURAHS,
                                modifier = Modifier.weight(1f)
                            ) {
                                selectedTab = QuranBrowseTab.SURAHS
                            }

                            QuranTabButton(
                                title = "الأجزاء",
                                selected = selectedTab == QuranBrowseTab.JUZ,
                                modifier = Modifier.weight(1f)
                            ) {
                                selectedTab = QuranBrowseTab.JUZ
                            }

                            QuranTabButton(
                                title = "الأرباع",
                                selected = selectedTab == QuranBrowseTab.QUARTERS,
                                modifier = Modifier.weight(1f)
                            ) {
                                selectedTab = QuranBrowseTab.QUARTERS
                            }
                        }
                    }

                    if (selectedTab == QuranBrowseTab.SURAHS) {
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(strings.searchSurahHint)
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = null
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quran_search_input")
                            )
                        }

                        item {
                            Text(
                                text = "سور القرآن الكريم",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        items(
                            items = filteredSurahs,
                            key = { it.number }
                        ) { surah ->
                            val surahMeta = data.metadata.surahs
                                .firstOrNull { it.number == surah.number }

                            val firstAyahMeta = data.metadata.ayahs
                                .firstOrNull {
                                    it.surahNumber == surah.number &&
                                        it.ayahNumber == 1
                                }

                            val isMeccan = surahMeta
                                ?.revelationType
                                ?.equals("Meccan", ignoreCase = true) == true

                            SurahListItem(
                                surah = surah,
                                page = firstAyahMeta?.page ?: 0,
                                isMeccan = isMeccan,
                                onClick = { selectedSurah = surah }
                            )
                        }
                    }

                    if (selectedTab == QuranBrowseTab.JUZ) {
                        item {
                            Text(
                                text = "أجزاء القرآن الكريم",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        items(data.metadata.juz, key = { it.number }) { juz ->
                            val surah = data.surahs.firstOrNull {
                                it.number == juz.surahNumber
                            }

                            YaqeenSectionCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    selectedJuz = juz.number
                                    selectedQuarter = null
                                    selectedSurah = surah
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${juz.number}",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "الجزء ${juz.number}",
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "يبدأ من ${surah?.nameUthmani ?: ""} • الآية ${juz.ayahNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedTab == QuranBrowseTab.QUARTERS) {
                        item {
                            Text(
                                text = "أرباع القرآن الكريم",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        items(
                            data.metadata.quarters,
                            key = { it.number }
                        ) { quarter ->
                            val surah = data.surahs.firstOrNull {
                                it.number == quarter.surahNumber
                            }

                            YaqeenSectionCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    selectedQuarter = quarter.number
                                    selectedJuz = null
                                    selectedSurah = surah
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${quarter.number}",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "الربع ${quarter.number}",
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "يبدأ من ${surah?.nameUthmani ?: ""} • الآية ${quarter.ayahNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "بيانات الفهرسة: Tanzil.net، بترخيص CC BY.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranTabButton(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (selected) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        ),
        onClick = onClick
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(
                horizontal = 8.dp,
                vertical = 12.dp
            ),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

@Composable
private fun SurahListItem(
    surah: QuranJsonSurah,
    page: Int,
    isMeccan: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val colors = LocalYaqeenColors.current

    YaqeenSectionCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surah_card_${surah.number}")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 14.dp,
                vertical = 12.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(
                    1.dp,
                    colors.gold.copy(alpha = 0.5f)
                ),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${surah.number}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "سورة ${surah.nameUthmani}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = buildString {
                        append(
                            if (isMeccan) strings.meccanLabel
                            else strings.medinanLabel
                        )
                        append(" • ")
                        append(surah.ayahCount)
                        append(" ")
                        append(strings.ayahsCountLabel)
                        if (page > 0) {
                            append(" • صفحة ")
                            append(page)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            Text(
                text = surah.nameUthmani,
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SurahReaderView(
    surah: QuranJsonSurah,
    metadataByAyah: Map<Int, QuranAyahMetadata>,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val colors = LocalYaqeenColors.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("quran_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backToSurahs,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سورة ${surah.nameUthmani}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${surah.ayahCount} آية",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
            }

            if (surah.number != 1 && surah.number != 9) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(
                            alpha = 0.45f
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = surah.basmala,
                            fontFamily = AmiriFontFamily,
                            fontSize = 23.sp,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(
                items = surah.ayahs,
                key = { it.number }
            ) { ayah ->
                val ayahMeta = metadataByAyah[ayah.number]

                YaqeenSectionCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "${ayah.text} ﴿${ayah.number}﴾",
                            fontFamily = AmiriFontFamily,
                            fontSize = 25.sp,
                            lineHeight = 46.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (ayahMeta != null) {
                            HorizontalDivider(
                                color = colors.border,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )

                            Text(
                                text = "الصفحة ${ayahMeta.page} • الجزء ${ayahMeta.juz}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}
