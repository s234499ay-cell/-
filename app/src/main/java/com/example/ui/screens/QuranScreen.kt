package com.example.ui.screens

import android.graphics.Typeface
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuranJsonRepository
import com.example.data.QuranJsonSurah
import com.example.data.QuranMetadata
import com.example.data.QuranMetadataRepository
import com.example.data.QuranWordPage
import com.example.data.QuranWordPageRepository
import com.example.localization.LocalAppStrings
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
    val metadata: QuranMetadata,
    val pages: List<QuranWordPage>
)

private val MushafIvory = Color(0xFFF4F0E9)
private val MushafNavy = Color(0xFF263044)
private val MushafGold = Color(0xFFB49A78)

@Composable
fun QuranScreen(
    quranCatalog: List<QuranCatalogItem>,
    isOwner: Boolean,
    onSaveQuranItem: (QuranCatalogItem) -> Unit,
    onDeleteQuranItem: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val colors = LocalYaqeenColors.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember {
        mutableStateOf(QuranBrowseTab.SURAHS)
    }
    var selectedPage by remember { mutableStateOf<Int?>(null) }

    val loadedData by produceState<Result<QuranLoadedData>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                QuranLoadedData(
                    surahs = QuranJsonRepository.load(context),
                    metadata = QuranMetadataRepository.load(context),
                    pages = QuranWordPageRepository.load(context)
                )
            }
        }
    }

    if (selectedPage != null) {
        BackHandler {
            selectedPage = null
        }

        val data = loadedData?.getOrNull()

        if (data != null) {
            MushafPageReader(
                pages = data.pages,
                pageNumber = selectedPage!!,
                onPageChange = { selectedPage = it },
                onBack = { selectedPage = null }
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        return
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
                        text = "تعذر تحميل المصحف",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = loadedData?.exceptionOrNull()?.localizedMessage
                            ?: "تحقق من ملفات المصحف داخل assets.",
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
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MushafNavy
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "مصحف يقين",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge
                                )

                                Spacer(Modifier.height(5.dp))

                                Text(
                                    text = "604 صفحة • رواية حفص عن عاصم",
                                    color = MushafIvory,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Spacer(Modifier.height(12.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MushafGold
                                ) {
                                    Text(
                                        text = "فتح الصفحة الأولى",
                                        color = MushafNavy,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(
                                            horizontal = 20.dp,
                                            vertical = 10.dp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_mushaf_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = MushafIvory,
                            border = BorderStroke(1.dp, MushafGold),
                            onClick = { selectedPage = 1 }
                        ) {
                            Text(
                                text = "ابدأ القراءة من الصفحة الأولى",
                                color = MushafNavy,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(15.dp)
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
                                        imageVector = Icons.Rounded.Search,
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

                            val firstAyahMeta = data.metadata.ayahs
                                .firstOrNull {
                                    it.surahNumber == surah.number &&
                                        it.ayahNumber == 1
                                }

                            val surahMeta = data.metadata.surahs
                                .firstOrNull { it.number == surah.number }

                            val isMeccan = surahMeta
                                ?.revelationType
                                ?.equals("Meccan", ignoreCase = true) == true

                            SurahListItem(
                                surah = surah,
                                page = firstAyahMeta?.page ?: 1,
                                isMeccan = isMeccan,
                                onClick = {
                                    selectedPage = (
                                        firstAyahMeta?.page ?: 1
                                    ).coerceIn(1, data.pages.size)
                                }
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

                        items(
                            items = data.metadata.juz,
                            key = { it.number }
                        ) { juz ->

                            val surah = data.surahs.firstOrNull {
                                it.number == juz.surahNumber
                            }

                            val page = data.metadata.ayahs.firstOrNull {
                                it.surahNumber == juz.surahNumber &&
                                    it.ayahNumber == juz.ayahNumber
                            }?.page ?: 1

                            YaqeenSectionCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    selectedPage = page.coerceIn(
                                        1,
                                        data.pages.size
                                    )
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
                            items = data.metadata.quarters,
                            key = { it.number }
                        ) { quarter ->

                            val surah = data.surahs.firstOrNull {
                                it.number == quarter.surahNumber
                            }

                            val page = data.metadata.ayahs.firstOrNull {
                                it.surahNumber == quarter.surahNumber &&
                                    it.ayahNumber == quarter.ayahNumber
                            }?.page ?: 1

                            YaqeenSectionCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    selectedPage = page.coerceIn(
                                        1,
                                        data.pages.size
                                    )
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
private fun MushafPageReader(
    pages: List<QuranWordPage>,
    pageNumber: Int,
    onPageChange: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val quranFont = remember(context) {
        runCatching {
            FontFamily(
                Typeface.createFromAsset(
                    context.assets,
                    "fonts/KFGQPC Hafs V30.ttf"
                )
            )
        }.getOrElse {
            AmiriFontFamily
        }
    }

    val page = pages.getOrNull(pageNumber - 1)

    BackHandler {
        onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("quran_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "العودة إلى فهرس القرآن",
                    tint = MushafNavy
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "مصحف يقين",
                    fontWeight = FontWeight.Bold,
                    color = MushafNavy,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "رواية حفص عن عاصم",
                    color = MushafNavy.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Text(
                text = "$pageNumber / ${pages.size}",
                color = MushafNavy,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        Surface(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .weight(1f)
                .testTag("mushaf_page_surface"),
            color = MushafIvory,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(2.dp, MushafNavy)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.Transparent,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, MushafGold)
                ) {
                    Text(
                        text = "القرآن الكريم",
                        color = MushafNavy,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(vertical = 7.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (page == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "تعذر العثور على الصفحة",
                            color = MushafNavy
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Text(
                            text = page.text,
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    horizontal = 6.dp,
                                    vertical = 12.dp
                                ),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = quranFont,
                                fontSize = 22.sp,
                                lineHeight = 46.sp,
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            color = Color(0xFF242424),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                HorizontalDivider(
                    color = MushafGold,
                    thickness = 1.dp
                )

                Text(
                    text = "صفحة $pageNumber",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    textAlign = TextAlign.Center,
                    color = MushafNavy,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (pageNumber < pages.size) {
                    MushafNavy
                } else {
                    MushafNavy.copy(alpha = 0.3f)
                },
                onClick = {
                    if (pageNumber < pages.size) {
                        onPageChange(pageNumber + 1)
                    }
                }
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 11.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color.White
                    )

                    Spacer(Modifier.width(6.dp))

                    Text(
                        text = "الصفحة التالية",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (pageNumber > 1) {
                    MushafNavy
                } else {
                    MushafNavy.copy(alpha = 0.3f)
                },
                onClick = {
                    if (pageNumber > 1) {
                        onPageChange(pageNumber - 1)
                    }
                }
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = 11.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = Color.White
                    )

                    Spacer(Modifier.width(6.dp))

                    Text(
                        text = "الصفحة السابقة",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
