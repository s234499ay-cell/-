package com.example.ui.screens

import android.content.Context
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.LocalYaqeenColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class MushafData(
    val surahs: List<QuranJsonSurah>,
    val meta: QuranMetadata,
    val pages: List<QuranWordPage>
) {
    fun pageOf(surah: Int, ayah: Int): Int =
        meta.ayahs[meta.surahs[surah - 1].startAyah + ayah - 1].page
}

private fun digits(n: Int) = n.toString().map { "٠١٢٣٤٥٦٧٨٩"[it - '0'] }.joinToString("")

@Composable
fun QuranScreen(onExit: () -> Unit, qiyam: Boolean = false, startKey: Int = 0) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_mushaf", Context.MODE_PRIVATE) }
    val lastKey = if (qiyam) "last_qiyam" else "last"
    var page by rememberSaveable { mutableIntStateOf(prefs.getInt(lastKey, 1).coerceIn(1, 604)) }
    var startDone by rememberSaveable { mutableStateOf(startKey == 0) }
    var showIndex by rememberSaveable { mutableStateOf(false) }
    var bookmarks by remember {
        mutableStateOf(prefs.getStringSet("bookmarks", emptySet())!!.map { it.toInt() }.toSet())
    }
    val result by produceState<Result<MushafData>?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                MushafData(
                    QuranJsonRepository.load(context),
                    QuranMetadataRepository.load(context),
                    QuranWordPageRepository.load(context)
                )
            }
        }
    }

    BackHandler { if (showIndex) showIndex = false else onExit() }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        val data = result?.getOrNull()
        when {
            result?.isFailure == true ->
                Box(Modifier.fillMaxSize(), Alignment.Center) { Text("تعذر تحميل المصحف") }
            data == null ->
                Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            // فتح المصحف على آية مختارة
            !startDone -> SideEffect {
                page = data.pageOf(startKey / 1000, startKey % 1000)
                startDone = true
            }
            else -> {
                var bars by remember { mutableStateOf(false) }
                var sheet by remember { mutableStateOf("") }
                var jump by remember { mutableIntStateOf(0) }
                var selected by remember { mutableIntStateOf(0) }
                val open: (Int) -> Unit = { page = it; jump++; showIndex = false; bars = false; sheet = "" }

                Box(Modifier.fillMaxSize()) {
                    key(jump) {
                        Reader(
                            data, page, bookmarks,
                            onPage = {
                                page = it
                                prefs.edit().putInt(lastKey, it).apply()
                            },
                            onBookmark = {
                                bookmarks = if (it in bookmarks) bookmarks - it else bookmarks + it
                                prefs.edit().putStringSet("bookmarks", bookmarks.map(Int::toString).toSet()).apply()
                            },
                            onTap = { bars = !bars },
                            selected = selected,
                            onAyah = { selected = it },
                            continuous = qiyam
                        )
                    }
                    if (bars) {
                        MushafTopBar(
                            Modifier.align(Alignment.TopCenter), onExit,
                            { showIndex = true }, { sheet = "search" }, { sheet = "date" }
                        )
                        // left = يسار الشاشة
                        Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), shadowElevation = 6.dp) {
                            Box(Modifier.padding(8.dp)) {
                                TextButton({ sheet = "tafsir" }, Modifier.align(Alignment.CenterEnd)) { Text("التفسير") }
                            }
                        }
                    }
                    // القائمة تنزلق من اليمين وتأخذ ثلاثة أرباع الشاشة
                    if (showIndex) Box(
                        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                            .clickable { showIndex = false }
                    )
                    AnimatedVisibility(
                        showIndex,
                        Modifier.align(Alignment.CenterStart),
                        enter = slideInHorizontally { it },
                        exit = slideOutHorizontally { it }
                    ) {
                        Surface(Modifier.fillMaxHeight().fillMaxWidth(0.75f)) {
                            Index(data, page, bookmarks, open)
                        }
                    }
                    if (selected > 0) {
                        val s = selected / 1000
                        val a = selected % 1000
                        AyahSheet(
                            key = selected,
                            title = "${data.meta.surahs[s - 1].name}: ${digits(a)}",
                            text = data.surahs[s - 1].ayahs.getOrNull(a - 1)?.text.orEmpty(),
                            bookmarked = page in bookmarks,
                            onBookmark = {
                                bookmarks = if (page in bookmarks) bookmarks - page else bookmarks + page
                                prefs.edit().putStringSet("bookmarks", bookmarks.map(Int::toString).toSet()).apply()
                            },
                            onTafsir = { selected = 0; sheet = "tafsir" },
                            close = { selected = 0 }
                        )
                    }
                    when (sheet) {
                        "search" -> SearchSheet(data.surahs.flatMap { s ->
                            s.ayahs.map { Triple(s.number, it.number, it.text) }
                        }, data.meta.surahs.map { it.name }, { s, ay -> open(data.pageOf(s, ay)) }, open) { sheet = "" }
                        "date" -> DateSheet { sheet = "" }
                        "tafsir" -> TafsirSheet { sheet = "" }
                    }
                }
            }
        }
    }
}

@Composable
private fun Index(data: MushafData, current: Int, bookmarks: Set<Int>, open: (Int) -> Unit) {
    var section by rememberSaveable { mutableIntStateOf(0) }
    var byQuarter by rememberSaveable { mutableStateOf(false) }
    val currentSurah = data.meta.ayahs.first { it.page == current }.surahNumber

    Column(Modifier.fillMaxSize()) {
        if (section == 0) {
            Row(
                Modifier.align(Alignment.CenterHorizontally).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(!byQuarter, { byQuarter = false }, { Text("السور", Modifier.padding(horizontal = 20.dp)) })
                FilterChip(byQuarter, { byQuarter = true }, { Text("الأرباع", Modifier.padding(horizontal = 20.dp)) })
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                section == 1 && bookmarks.isEmpty() ->
                    Text("اضغط مطولًا على أي صفحة لإضافة فاصل", Modifier.align(Alignment.Center).padding(24.dp))
                section == 1 -> LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(bookmarks.sorted()) { _, p ->
                        val first = data.meta.ayahs.first { it.page == p }
                        Entry(digits(p), data.meta.surahs[first.surahNumber - 1].name, "الصفحة ${digits(p)}") { open(p) }
                    }
                }
                byQuarter -> LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(data.meta.quarters) { i, q ->
                        val p = data.pageOf(q.surahNumber, q.ayahNumber)
                        if (i % 8 == 0) JuzTitle(i / 8 + 1)
                        val mark = if (i % 4 == 0) digits(i / 4 + 1) else listOf("¼", "½", "¾")[i % 4 - 1]
                        Entry(
                            mark,
                            data.surahs[q.surahNumber - 1].ayahs[q.ayahNumber - 1].text,
                            "${data.meta.surahs[q.surahNumber - 1].name}: ${digits(q.ayahNumber)} - الصفحة ${digits(p)}"
                        ) { open(p) }
                    }
                }
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    state = rememberLazyListState((currentSurah - 3).coerceAtLeast(0))
                ) {
                    itemsIndexed(data.meta.surahs) { i, s ->
                        val start = data.meta.ayahs[s.startAyah]
                        if (i == 0 || data.meta.ayahs[data.meta.surahs[i - 1].startAyah].juz != start.juz) JuzTitle(start.juz)
                        val kind = if (s.revelationType == "Meccan") "مكية" else "مدنية"
                        Entry(
                            digits(s.number), s.name,
                            "الصفحة ${digits(start.page)} - آياتها ${digits(s.ayahCount)} - $kind",
                            selected = s.number == currentSurah
                        ) { open(start.page) }
                    }
                }
            }
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface, windowInsets = WindowInsets(0, 0, 0, 0)) {
            NavigationBarItem(section == 0, { section = 0 },
                { Icon(Icons.Rounded.List, null) }, label = { Text("السور") })
            NavigationBarItem(section == 1, { section = 1 },
                { Icon(Icons.Rounded.Bookmark, null) }, label = { Text("الفواصل") })
        }
    }
}

@Composable
private fun JuzTitle(juz: Int) {
    Text(
        "الجزء ${digits(juz)}",
        color = LocalYaqeenColors.current.gold,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
    )
}

@Composable
private fun Entry(mark: String, title: String, subtitle: String, selected: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).background(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                CircleShape
            ),
            Alignment.Center
        ) {
            Text(
                mark, fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LocalYaqeenColors.current.secondaryText)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Reader(
    data: MushafData,
    start: Int,
    bookmarks: Set<Int>,
    onPage: (Int) -> Unit,
    onBookmark: (Int) -> Unit,
    onTap: () -> Unit,
    selected: Int,
    onAyah: (Int) -> Unit,
    continuous: Boolean
) {
    val context = LocalContext.current
    val font = remember {
        FontFamily(Typeface.createFromAsset(context.assets, "fonts/KFGQPC Hafs V30.ttf"))
    }
    val dark = LocalYaqeenColors.current.isDark
    val paper = if (dark) Color(0xFF171E2B) else Color(0xFFF4F0E9)
    val ink = if (dark) Color(0xFFF4F0E9) else Color(0xFF1E2433)
    val accent = if (dark) Color(0xFFB49A78) else Color(0xFF7A6342)
    val pageView: @Composable (Int, Modifier) -> Unit = { index, pageModifier ->
        val number = index + 1
        val onThisPage = data.meta.ayahs.filter { it.page == number }
        val first = onThisPage.first()
        val quarter = data.meta.quarters.indexOfFirst { data.pageOf(it.surahNumber, it.ayahNumber) == number }

        Column(
            pageModifier
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTap,
                    onLongClick = { onBookmark(number) }
                )
                .padding(horizontal = 8.dp, vertical = if (continuous) 0.dp else 6.dp)
        ) {
            if (!continuous) Row(
                Modifier.fillMaxWidth().height(36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الجزء ${digits(first.juz)}", color = accent, fontWeight = FontWeight.Bold)
                if (number in bookmarks) Icon(Icons.Rounded.Bookmark, "فاصل", tint = accent)
                Text(
                    onThisPage.map { it.surahNumber }.distinct()
                        .joinToString(" • ") { data.meta.surahs[it - 1].name },
                    color = accent, fontWeight = FontWeight.Bold, maxLines = 1
                )
            }
            // مفتاح كل كلمة = رقم السورة × 1000 + رقم الآية
            val keys = remember(number) {
                val start = data.meta.surahs[first.surahNumber - 1].startAyah
                wordKeys(data.pages[index].lines, first.surahNumber, data.meta.ayahs.indexOf(first) - start + 1)
            }
            // الأقسام الموضوعية حسب الركوعات
            val starts = remember { data.meta.rukus.map { it.surahNumber * 1000 + it.ayahNumber }.sorted() }
            val shade: (Int) -> Color = { k ->
                val i = starts.binarySearch(k).let { if (it < 0) -it - 2 else it }
                when {
                    k == selected -> accent.copy(alpha = 0.38f)
                    i % 2 != 0 -> accent.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
            }
            PageLines(
                data.pages[index].lines, keys, shade, onTap, onAyah,
                font, ink, accent,
                if (continuous) Modifier.fillMaxWidth().height(46.dp * data.pages[index].lines.size)
                else Modifier.weight(1f).fillMaxWidth(),
                minLines = if (continuous) 1 else 15
            )
            val hizb = if (quarter < 0) "" else
                "  |  " + listOf("", "¼ ", "½ ", "¾ ")[quarter % 4] + "الحزب ${digits(quarter / 4 + 1)}"
            if (!continuous) Text(
                digits(number) + hizb + "  |  صفحة " + if (number % 2 == 1) "يمنى" else "يسرى",
                color = accent,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .border(1.dp, accent, RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 3.dp)
            )
        }
    }

    if (continuous) {
        // مصحف القيام: تمريرة واحدة متصلة
        val list = rememberLazyListState(start - 1)
        LaunchedEffect(list.firstVisibleItemIndex) { onPage(list.firstVisibleItemIndex + 1) }
        var playing by remember { mutableStateOf(false) }
        var speed by remember { mutableFloatStateOf(1.5f) }
        val view = LocalView.current
        val step = with(LocalDensity.current) { 1.dp.toPx() }
        DisposableEffect(playing) {
            view.keepScreenOn = playing
            onDispose { view.keepScreenOn = false }
        }
        // التمرير التلقائي: السرعة بوحدة dp لكل 40 ملي ثانية
        LaunchedEffect(playing, speed) {
            while (playing) {
                list.scrollBy(speed * step)
                delay(40)
            }
        }
        Column(Modifier.fillMaxSize().background(paper)) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list) {
                items(data.pages.size) { pageView(it, Modifier.fillMaxWidth()) }
            }
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ playing = !playing }) { Text(if (playing) "إيقاف" else "تمرير تلقائي", color = accent) }
                Slider(speed, { speed = it }, Modifier.weight(1f), valueRange = 0.5f..5f)
            }
        }
    } else {
        val pager = rememberPagerState(initialPage = start - 1) { data.pages.size }
        LaunchedEffect(pager.currentPage) { onPage(pager.currentPage + 1) }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize().background(paper)) {
            pageView(it, Modifier.fillMaxSize())
        }
    }
}

// كل سطر يمتد من الحافة إلى الحافة كما في المصحف المطبوع
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageLines(
    lines: List<String>,
    keys: List<List<Int>>,
    shade: (Int) -> Color,
    onTap: () -> Unit,
    onAyah: (Int) -> Unit,
    font: FontFamily, ink: Color, accent: Color, modifier: Modifier, minLines: Int) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth.toFloat()
        val slot = constraints.maxHeight.toFloat() / maxOf(lines.size, minLines)
        val widths = remember(lines, font) {
            lines.map { measurer.measure(it.trim(), TextStyle(fontFamily = font, fontSize = 40.sp), softWrap = false).size.width.toFloat() }
        }
        val base = with(density) { 40.sp.toPx() }
        val px = minOf(base * width * 0.98f / widths.max(), slot / 1.45f)
        val size = with(density) { px.toSp() }
        val style = TextStyle(fontFamily = font, fontSize = size, color = ink)

        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            lines.forEachIndexed { i, raw ->
                val line = raw.trim()
                val title = line.startsWith("سُورَةُ ")
                val basmala = !line.contains('\u06dd') && line.endsWith("ٱلرَّحِيمِ") && line.split(' ').size <= 4
                val rowModifier = Modifier.fillMaxWidth().height(with(density) { slot.toDp() })
                if (title) {
                    SurahFrame(rowModifier, accent) {
                        Text(line, style = style.copy(fontSize = size * 0.85f), maxLines = 1)
                    }
                } else {
                    val fill = !basmala && lines.size >= 10 && widths[i] / widths.max() > 0.5f
                    // توسيع الحروف قليلًا بدل ترك فراغات كبيرة
                    val stretch = if (fill) (width * 0.97f / (widths[i] * px / base)).coerceIn(1f, 1.25f) else 1f
                    val wordStyle = style.copy(textGeometricTransform = TextGeometricTransform(scaleX = stretch))
                    Row(
                        rowModifier,
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!fill) {
                            Box(Modifier.weight(1f).fillMaxHeight().background(shade(keys[i].firstOrNull() ?: 0)))
                        }
                        line.split(' ').filter { it.isNotEmpty() }.forEachIndexed { w, word ->
                            val key = keys[i].getOrElse(w) { 0 }
                            val color = shade(key)
                            if (w > 0) {
                                Box(
                                    (if (fill) Modifier.weight(1f) else Modifier.width(6.dp))
                                        .fillMaxHeight().background(color)
                                )
                            }
                            val mark = word.indexOf('\u06dd')
                            Row(
                                Modifier.fillMaxHeight().background(color).combinedClickable(
                                    onClick = onTap,
                                    onLongClick = { onAyah(key) }
                                ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val text = if (mark < 0) word else word.substring(0, mark).trim()
                                if (text.isNotEmpty()) {
                                    Text(text, style = wordStyle, maxLines = 1, softWrap = false)
                                }
                                if (mark >= 0) {
                                    AyahMark(word.substring(mark + 1).trim(), accent, ink, with(density) { (px * 1.15f).toDp() })
                                }
                            }
                        }
                        if (!fill) {
                            Box(Modifier.weight(1f).fillMaxHeight().background(shade(keys[i].lastOrNull() ?: 0)))
                        }
                    }
                }
            }
        }
    }
}

private fun wordKeys(lines: List<String>, firstSurah: Int, firstAyah: Int): List<List<Int>> {
    var surah = firstSurah
    var ayah = firstAyah
    var seen = false
    return lines.map { raw ->
        val line = raw.trim()
        val basmala = !line.contains('\u06dd') && line.endsWith("ٱلرَّحِيمِ") && line.split(' ').size <= 4
        if (line.startsWith("سُورَةُ ")) {
            if (seen) { surah++; ayah = 1 }
            emptyList()
        } else if (basmala) {
            emptyList()
        } else {
            line.split(' ').filter { it.isNotEmpty() }.map { word ->
                val key = surah * 1000 + ayah
                if (word.contains('\u06dd')) { ayah++; seen = true }
                key
            }
        }
    }
}
