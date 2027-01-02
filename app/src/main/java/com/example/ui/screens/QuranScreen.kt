package com.example.ui.screens

import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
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
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
fun QuranScreen(onExit: () -> Unit, qiyam: Boolean = false, startKey: Int = 0, tafsirOnly: Boolean = false) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_mushaf", Context.MODE_PRIVATE) }
    val lastKey = if (qiyam) "last_qiyam" else "last"
    var page by rememberSaveable { mutableIntStateOf(prefs.getInt(lastKey, 1).coerceIn(1, 604)) }
    var startDone by rememberSaveable { mutableStateOf(startKey == 0) }
    var showIndex by rememberSaveable { mutableStateOf(false) }
    var bookmarks by remember {
        mutableStateOf(prefs.getStringSet("ayah_marks", emptySet())!!.map { it.toInt() }.toSet())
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
                Box(Modifier.fillMaxSize(), Alignment.Center) { Text(com.example.localization.tr("تعذر تحميل المصحف")) }
            data == null ->
                Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            // فتح المصحف على آية مختارة
            !startDone -> SideEffect {
                page = data.pageOf(startKey / 1000, startKey % 1000)
                startDone = true
            }
            else -> {
                var bars by remember { mutableStateOf(false) }
                var sheet by remember { mutableStateOf(if (tafsirOnly) "tafsir" else "") }
                var jump by remember { mutableIntStateOf(0) }
                var selected by remember { mutableIntStateOf(0) }
                var tafsirKey by remember {
                    val first = data.meta.ayahs.first { it.page == page }
                    mutableIntStateOf(first.surahNumber * 1000 + first.ayahNumber)
                }
                val open: (Int) -> Unit = { page = it; jump++; showIndex = false; bars = false; sheet = "" }

                Box(Modifier.fillMaxSize()) {
                    key(jump) {
                        Reader(
                            data, page, bookmarks,
                            onPage = {
                                page = it
                                prefs.edit().putInt(lastKey, it).apply()
                            },
                            onTap = { bars = !bars },
                            selected = selected,
                            onAyah = { selected = it },
                            continuous = qiyam
                        )
                    }
                    AnimatedVisibility(
                        bars,
                        Modifier.align(Alignment.TopCenter),
                        enter = slideInVertically { -it } + fadeIn(),
                        exit = slideOutVertically { -it } + fadeOut()
                    ) {
                        MushafTopBar(
                            Modifier, onExit,
                            { showIndex = true }, { sheet = "search" }, { sheet = "date" },
                            {
                                val first = data.meta.ayahs.first { it.page == page }
                                tafsirKey = first.surahNumber * 1000 +
                                    data.meta.ayahs.indexOf(first) - data.meta.surahs[first.surahNumber - 1].startAyah + 1
                                sheet = "tafsir"
                            }
                        )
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
                            source = "${data.meta.surahs[s - 1].name}: $a",
                            text = data.surahs[s - 1].ayahs.getOrNull(a - 1)?.text.orEmpty(),
                            bookmarked = selected in bookmarks,
                            onBookmark = {
                                bookmarks = if (selected in bookmarks) bookmarks - selected else bookmarks + selected
                                prefs.edit().putStringSet("ayah_marks", bookmarks.map(Int::toString).toSet()).apply()
                            },
                            onTafsir = { tafsirKey = selected; selected = 0; sheet = "tafsir" },
                            close = { selected = 0 }
                        )
                    }
                    when (sheet) {
                        "search" -> SearchSheet(data.surahs.flatMap { s ->
                            s.ayahs.map { Triple(s.number, it.number, it.text) }
                        }, data.meta.surahs.map { it.name }, { s, ay -> open(data.pageOf(s, ay)) }, open) { sheet = "" }
                        "date" -> DateSheet { sheet = "" }
                        "tafsir" -> TafsirPage(
                            tafsirKey,
                            data.meta.surahs.map { it.name },
                            keysOf = { p ->
                                data.meta.ayahs.filter { it.page == p }.map { it.surahNumber * 1000 + it.ayahNumber }
                            },
                            pageOf = { data.pageOf(it / 1000, it % 1000) },
                            juzOf = { p -> data.meta.ayahs.first { it.page == p }.juz },
                            textOf = { data.surahs[it / 1000 - 1].ayahs[it % 1000 - 1].text }
                        ) { if (tafsirOnly) onExit() else sheet = "" }
                    }
                }
            }
        }
    }
}

private val PanelNight = Color(0xFF171E2B)
private val PanelCard = Color(0xFF263044)
private val PanelGold = Color(0xFFD9C29A)

// فهرس المصحف
@Composable
private fun Index(data: MushafData, current: Int, bookmarks: Set<Int>, open: (Int) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current
    val notes = remember(tab) { readNotes(context.getSharedPreferences("yaqeen_mushaf", Context.MODE_PRIVATE)) }
    val onPage = data.meta.ayahs.filter { it.page == current }.map { it.surahNumber }.toSet()

    Column(Modifier.fillMaxSize().background(PanelNight)) {
        Column(
            Modifier.fillMaxWidth()
                .background(Color(0xFF46516B), RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(com.example.localization.tr("فهرس المصحف"), color = PanelGold, style = MaterialTheme.typography.headlineSmall)
            Row(Modifier.padding(top = 14.dp).background(PanelNight, CircleShape).padding(4.dp)) {
                listOf("السور", "الأرباع", "الفواصل", "ملاحظاتي").forEachIndexed { i, label ->
                    Text(
                        label,
                        Modifier.weight(1f).clip(CircleShape)
                            .background(if (tab == i) PanelGold else Color.Transparent)
                            .clickable { tab = i }.padding(vertical = 8.dp),
                        color = if (tab == i) PanelNight else Color.White, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium, maxLines = 1
                    )
                }
            }
        }
        val spacing = Arrangement.spacedBy(8.dp)
        val padding = PaddingValues(12.dp)
        when {
            tab == 2 && bookmarks.isEmpty() -> Text(
                com.example.localization.tr("اضغط مطولًا على آية ثم اختر «ضع فاصلًا»"),
                Modifier.fillMaxWidth().padding(32.dp), color = Color.White, textAlign = TextAlign.Center
            )
            tab == 2 -> LazyColumn(contentPadding = padding, verticalArrangement = spacing) {
                itemsIndexed(bookmarks.sorted()) { _, key ->
                    val s = key / 1000
                    val a = key % 1000
                    val p = data.pageOf(s, a)
                    Entry(
                        digits(a), data.surahs[s - 1].ayahs[a - 1].text,
                        "${data.meta.surahs[s - 1].name} - الصفحة ${digits(p)}"
                    ) { open(p) }
                }
            }
            tab == 3 && notes.isEmpty() -> Text(
                com.example.localization.tr("اضغط مطولًا على آية ثم اختر «الملاحظات»"),
                Modifier.fillMaxWidth().padding(32.dp), color = Color.White, textAlign = TextAlign.Center
            )
            tab == 3 -> LazyColumn(contentPadding = padding, verticalArrangement = spacing) {
                itemsIndexed(notes) { _, (key, note) ->
                    val s = key / 1000
                    val a = key % 1000
                    val p = data.pageOf(s, a)
                    NoteCard(
                        "${data.meta.surahs[s - 1].name}: ${digits(a)} - الصفحة ${digits(p)}",
                        data.surahs[s - 1].ayahs[a - 1].text, note, night = true
                    ) { open(p) }
                }
            }
            tab == 1 -> LazyColumn(contentPadding = padding, verticalArrangement = spacing) {
                itemsIndexed(data.meta.quarters) { i, q ->
                    val p = data.pageOf(q.surahNumber, q.ayahNumber)
                    if (i % 8 == 0) JuzTitle(i / 8 + 1)
                    val mark = if (i % 4 == 0) digits(i / 4 + 1) else listOf("¼", "½", "¾")[i % 4 - 1]
                    Entry(
                        mark, data.surahs[q.surahNumber - 1].ayahs[q.ayahNumber - 1].text,
                        "${data.meta.surahs[q.surahNumber - 1].name}: ${digits(q.ayahNumber)} - الصفحة ${digits(p)}"
                    ) { open(p) }
                }
            }
            else -> LazyColumn(
                state = rememberLazyListState((onPage.first() - 3).coerceAtLeast(0)),
                contentPadding = padding, verticalArrangement = spacing
            ) {
                itemsIndexed(data.meta.surahs) { i, s ->
                    val start = data.meta.ayahs[s.startAyah]
                    if (i == 0 || data.meta.ayahs[data.meta.surahs[i - 1].startAyah].juz != start.juz) JuzTitle(start.juz)
                    val kind = if (s.revelationType == "Meccan") "مكية" else "مدنية"
                    Entry(
                        digits(s.number), s.name, "$kind - آياتها ${digits(s.ayahCount)}",
                        selected = s.number in onPage, end = digits(start.page)
                    ) { open(start.page) }
                }
            }
        }
    }
}

@Composable
private fun JuzTitle(juz: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = PanelGold.copy(alpha = 0.4f))
        Text("الجزء ${digits(juz)}", Modifier.padding(horizontal = 12.dp), color = PanelGold, fontWeight = FontWeight.Bold)
        HorizontalDivider(Modifier.weight(1f), color = PanelGold.copy(alpha = 0.4f))
    }
}

@Composable
private fun Entry(
    mark: String, title: String, subtitle: String, selected: Boolean = false, end: String = "",
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (selected) Color(0xFF46516B) else PanelCard)
            .border(if (selected) 2.dp else 0.dp, if (selected) PanelGold else PanelCard, shape)
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // نجمة ثمانية من مربعين متقاطعين
        Box(Modifier.size(46.dp), Alignment.Center) {
            listOf(0f, 45f).forEach {
                Box(Modifier.size(32.dp).rotate(it).background(PanelGold, RoundedCornerShape(5.dp)))
            }
            Text(mark, color = PanelNight, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium
            )
            Text(subtitle, color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
        }
        if (end.isNotEmpty()) Text(end, color = PanelGold, style = MaterialTheme.typography.titleSmall)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Reader(
    data: MushafData,
    start: Int,
    bookmarks: Set<Int>,
    onPage: (Int) -> Unit,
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
                    onLongClick = {}
                )
                .padding(horizontal = 8.dp, vertical = if (continuous) 0.dp else 6.dp)
        ) {
            if (!continuous) Row(
                Modifier.fillMaxWidth().height(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الجزء ${digits(first.juz)}", color = accent, fontWeight = FontWeight.Bold)
                Text(
                    onThisPage.map { it.surahNumber }.distinct()
                        .joinToString(" • ") { data.meta.surahs[it - 1].name },
                    color = accent, fontWeight = FontWeight.Bold, maxLines = 1
                )
            }
            MushafPageImage(
                number,
                { g ->
                    val surah = data.meta.surahs.last { it.startAyah <= g }
                    surah.number * 1000 + g - surah.startAyah + 1
                },
                selected, bookmarks, ink, accent, paper, onTap, onAyah,
                if (continuous) Modifier.fillMaxWidth().aspectRatio(0.625f)
                else Modifier.weight(1f).fillMaxWidth()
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
        val jumper = rememberCoroutineScope()
        Column(Modifier.fillMaxSize().background(paper)) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list) {
                items(data.pages.size) { pageView(it, Modifier.fillMaxWidth()) }
            }
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ playing = !playing }) { Text(if (playing) "إيقاف" else "تمرير تلقائي", color = accent) }
                Slider(speed, { speed = it }, Modifier.weight(1f), valueRange = 0.5f..5f)
            }
            PageSlider(list.firstVisibleItemIndex + 1, accent) { jumper.launch { list.scrollToItem(it - 1) } }
        }
    } else {
        val pager = rememberPagerState(initialPage = start - 1) { data.pages.size }
        LaunchedEffect(pager.currentPage) { onPage(pager.currentPage + 1) }
        val jumper = rememberCoroutineScope()
        Column(Modifier.fillMaxSize().background(paper)) {
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) {
                pageView(it, Modifier.fillMaxSize())
            }
            PageSlider(pager.currentPage + 1, accent) { jumper.launch { pager.scrollToPage(it - 1) } }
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
                val basmala = isBasmala(line)
                val rowModifier = Modifier.fillMaxWidth().height(with(density) { slot.toDp() })
                if (title) {
                    SurahFrame(rowModifier, accent) {
                        Text(line, style = style.copy(fontSize = size * 0.85f), maxLines = 1)
                    }
                } else {
                    // آخر سطر قصير من السورة يبقى في الوسط كما هو
                    val next = lines.getOrNull(i + 1)?.trim()
                    val ending = next == null || next.startsWith("سُورَةُ ")
                    val short = widths[i] / widths.max() < 0.75f
                    val fill = !basmala && lines.size >= 10 && !(ending && short)
                    val room = width * 0.95f
                    val linePx = if (fill) minOf(base * room / widths[i], slot / 1.3f) else px
                    val stretch = if (fill) (room / (widths[i] * linePx / base)).coerceIn(1f, 1.35f) else 1f
                    val wordStyle = style.copy(
                        fontSize = with(density) { linePx.toSp() },
                        textGeometricTransform = TextGeometricTransform(scaleX = stretch)
                    )
                    val gap = with(density) { (linePx * 0.22f).toDp() }
                    Row(
                        rowModifier,
                        horizontalArrangement = if (fill) Arrangement.SpaceBetween else Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        line.split(' ').filter { it.isNotEmpty() }.forEachIndexed { w, word ->
                            val key = keys[i].getOrElse(w) { 0 }
                            val color = shade(key)
                            if (w > 0) {
                                Box(
                                    Modifier.width(gap).fillMaxHeight().background(color)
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
                                    AyahMark(word.substring(mark + 1).trim(), accent, ink, with(density) { (linePx * 1.1f).toDp() })
                                }
                            }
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
        val basmala = isBasmala(line)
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

// ترتيب الحركات في الملف يختلف، فنقارن بعد حذفها
private fun isBasmala(line: String): Boolean =
    !line.contains('\u06dd') && line.split(' ').size <= 4 &&
        line.replace(Regex("\\p{Mn}"), "").startsWith("بسم")
