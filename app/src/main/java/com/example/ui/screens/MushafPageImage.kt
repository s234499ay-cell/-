package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.util.Locale
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import com.example.R
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.roundToInt

// صفحة مصحف المدينة كصورة، ملوّنة بلون النص
@Composable
fun MushafPageImage(
    page: Int,
    keyOf: (Int) -> Int,
    selected: Int,
    marked: Set<Int>,
    ink: Color,
    accent: Color,
    paper: Color,
    onTap: () -> Unit,
    onAyah: (Int) -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, page) {
        value = withContext(Dispatchers.IO) {
            context.assets.open(String.format(Locale.US, "mushaf/%03d.webp", page)).use {
                BitmapFactory.decodeStream(it)?.asImageBitmap()
            }
        }
    }
    val layout = remember { MushafLayout.load(context) }
    val info = layout.getJSONObject(page.toString())
    fun pairs(name: String) = info.getJSONArray(name).let { a ->
        (0 until a.length()).map { a.getJSONArray(it).getDouble(0).toFloat() to a.getJSONArray(it).getDouble(1).toFloat() }
    }
    val marks = remember(page) { pairs("m") }
    val heads = remember(page) { pairs("h") }
    val cuts = remember(page) {
        info.getJSONArray("c").let { a -> (0 until a.length()).map { a.getDouble(it).toFloat() } }
    }
    // ترتيب أول آية في الصفحة من عدد علامات الصفحات السابقة
    val keys = remember(page) {
        val before = (1 until page).sumOf { layout.getJSONObject(it.toString()).getJSONArray("m").length() }
        marks.indices.map { keyOf(before + it) }
    }
    val lines = cuts.size - 1
    fun line(y: Float) = (cuts.indexOfFirst { it > y } - 1).let { if (it < 0) lines - 1 else it }

    // توزيع المساحة الزائدة بين الأسطر حتى تمتلئ الشاشة دون تمطيط الخط
    class Place(val left: Float, val width: Float, val height: Float, val top: Float, val gap: Float) {
        fun y(fraction: Float) = top + fraction * height + line(fraction) * gap
    }
    fun place(width: Float, height: Float, image: androidx.compose.ui.graphics.ImageBitmap): Place {
        val scale = minOf(width / image.width, height / image.height)
        val w = image.width * scale
        val h = image.height * scale
        // الفاتحة وأول البقرة تبقى متماسكة في وسط الشاشة
        val gap = if (page <= 2) 0f
        else ((height - h) / (lines - 1).coerceAtLeast(1)).coerceIn(0f, h / lines * 0.7f)
        return Place((width - w) / 2, w, h, (height - h - gap * (lines - 1)) / 2, gap)
    }

    val strips by produceState<List<ImageBitmap>?>(null, bitmap) {
        val image = bitmap ?: return@produceState
        value = withContext(Dispatchers.Default) {
            splitLines(context, page, image, cuts, heads)
        }
    }

    val banner = ImageBitmap.imageResource(R.drawable.mushaf_banner)
    val rosette = ImageBitmap.imageResource(R.drawable.mushaf_rosette)

    Canvas(
        modifier.pointerInput(page, bitmap) {
            detectTapGestures(
                onTap = { onTap() },
                onLongPress = { point ->
                    val image = bitmap ?: return@detectTapGestures
                    val at = place(this.size.width.toFloat(), this.size.height.toFloat(), image)
                    val x = (point.x - at.left) / at.width
                    val row = (0 until lines).lastOrNull { point.y >= at.y(cuts[it]) } ?: 0
                    val found = marks.indexOfFirst {
                        line(it.second) > row || (line(it.second) == row && it.first <= x + 0.02f)
                    }
                    if (keys.isNotEmpty()) onAyah(keys[if (found < 0) keys.lastIndex else found])
                }
            )
        }
    ) {
        val image = bitmap ?: return@Canvas
        val at = place(size.width, size.height, image)
        val index = keys.indexOf(selected)
        // صف الإطار من وسطه، حتى لا ينزاح عن اسم السورة بمقدار المسافة بين سطرين
        val headRows = heads.map { line((it.first + it.second) / 2) }
        if (index >= 0) {
            val end = marks[index]
            var start = if (index > 0) marks[index - 1] else 1f to 0f
            var first = line(start.second)
            var from = if (index > 0) start.first - MARK_HALF else 1f
            // أول آية في السورة: لا يظلل اسم السورة ولا البسملة
            if (selected % 1000 == 1) {
                val surah = selected / 1000
                val head = headRows.filter { it <= line(end.second) }.maxOrNull()
                val basmala = if (surah != 1 && surah != 9) 1 else 0
                first = if (head != null) head + 1 + basmala
                else if (index == 0) basmala else first + 1 + basmala
                from = 1f
            }
            for (row in first..line(end.second)) {
                if (row in headRows) continue
                val right = if (row == first) from else 1f
                val left = if (row == line(end.second)) (end.first - MARK_HALF).coerceAtLeast(0f) else 0f
                if (right - left > 0.03f) drawRect(
                    accent.copy(alpha = 0.25f),
                    Offset(at.left + left * at.width, at.y(cuts[row]) - at.gap / 2),
                    Size((right - left) * at.width, (cuts[row + 1] - cuts[row]) * at.height + at.gap)
                )
            }
        }
        heads.forEachIndexed { n, (a, b) ->
            drawImage(
                banner,
                dstOffset = IntOffset(at.left.roundToInt(), (at.top + a * at.height + headRows[n] * at.gap).roundToInt()),
                dstSize = IntSize(at.width.roundToInt(), ((b - a) * at.height).roundToInt())
            )
        }
        val scale = at.height / image.height
        val pad = linePad(image.height, lines)
        strips?.forEachIndexed { k, strip ->
            val top = at.top + cuts[k] * at.height + k * at.gap - pad * scale
            drawImage(
                strip,
                dstOffset = IntOffset(at.left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(at.width.roundToInt(), (strip.height * scale).roundToInt()),
                colorFilter = ColorFilter.tint(ink)
            )
        }
        // زخرفة علامات الآيات (الرقم يظهر من وسطها)
        val mark = (at.width * 0.068f).roundToInt()
        marks.forEachIndexed { n, (x, y) ->
            // شريط الفاصل فوق وردة الآية
            if (keys[n] in marked) {
                val cx = at.left + x * at.width
                val top = at.y(y) - mark * 1.15f
                val half = mark * 0.22f
                drawPath(
                    androidx.compose.ui.graphics.Path().apply {
                        moveTo(cx - half, top)
                        lineTo(cx + half, top)
                        lineTo(cx + half, top + mark * 0.75f)
                        lineTo(cx, top + mark * 0.55f)
                        lineTo(cx - half, top + mark * 0.75f)
                        close()
                    },
                    Color(0xFFD0574F)
                )
            }
            drawImage(
                rosette,
                dstOffset = IntOffset(
                    (at.left + x * at.width - mark / 2f).roundToInt(),
                    (at.y(y) - mark / 2f).roundToInt()
                ),
                dstSize = IntSize(mark, mark)
            )
        }
    }
}

// نصف عرض وردة الآية نسبة لعرض الصفحة
private const val MARK_HALF = 0.034f

private fun linePad(height: Int, lines: Int) = (height / lines * 0.7f).toInt()

private fun splitLines(
    context: android.content.Context,
    page: Int,
    image: ImageBitmap,
    cuts: List<Float>,
    heads: List<Pair<Float, Float>>
): List<ImageBitmap> {
    val source = image.asAndroidBitmap()
    val w = source.width
    val h = source.height
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)
    // نحذف خلفية شريط اسم السورة الباهتة ويبقى الاسم
    heads.forEach { (a, b) ->
        for (i in (a * h).toInt() * w until minOf(h, (b * h).toInt() + 1) * w) {
            if (pixels[i] ushr 24 <= 75) pixels[i] = 0
        }
    }
    val rows = cuts.map { (it * h).roundToInt() }
    val count = rows.size - 1
    val pad = linePad(h, count)
    val lines = List(count) { IntArray(w * (rows[it + 1] - rows[it] + 2 * pad)) }
    val rest = pixels.copyOf()
    // مقاطع تنتمي لسطر غير الذي تقع فيه: [السطر، ص، س، الطول]
    val runs = MushafLines.load(context).getJSONArray(page.toString())
    for (i in 0 until runs.length() step 4) {
        val line = runs.getInt(i)
        val y = runs.getInt(i + 1)
        val x = runs.getInt(i + 2)
        val length = runs.getInt(i + 3)
        val row = y - rows[line] + pad
        if (row >= 0 && (row + 1) * w <= lines[line].size) {
            pixels.copyInto(lines[line], row * w + x, y * w + x, y * w + x + length)
        }
        rest.fill(0, y * w + x, y * w + x + length)
    }
    return lines.mapIndexed { k, target ->
        val offset = pad * w - rows[k] * w
        for (i in rows[k] * w until rows[k + 1] * w) {
            if (rest[i] != 0) target[i + offset] = rest[i]
        }
        android.graphics.Bitmap.createBitmap(
            target, w, target.size / w, android.graphics.Bitmap.Config.ARGB_8888
        ).asImageBitmap()
    }
}

private object MushafLines {
    private var cached: JSONObject? = null

    @Synchronized
    fun load(context: android.content.Context): JSONObject = cached ?: JSONObject(
        context.assets.open("mushaf/lines.json").bufferedReader().use { it.readText() }
    ).also { cached = it }
}

private object MushafLayout {
    private var cached: JSONObject? = null

    fun load(context: android.content.Context): JSONObject = cached ?: JSONObject(
        context.assets.open("mushaf/layout.json").bufferedReader().use { it.readText() }
    ).also { cached = it }
}

// شريط التنقل بين الصفحات: الصفحة الأولى من اليمين
@Composable
fun PageSlider(page: Int, accent: Color, onPage: (Int) -> Unit) {
    var dragging by remember { mutableStateOf<Int?>(null) }
    val shown = dragging ?: page
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(
            Modifier.weight(1f).fillMaxHeight().padding(horizontal = 12.dp).pointerInput(Unit) {
                val knob = 60.dp.toPx()
                fun at(x: Float) =
                    (1 + (1f - (x - knob / 2) / (size.width - knob)).coerceIn(0f, 1f) * 603).roundToInt()
                awaitEachGesture {
                    var target = at(awaitFirstDown().position.x)
                    dragging = target
                    while (true) {
                        val change = awaitPointerEvent().changes.first()
                        if (!change.pressed) break
                        target = at(change.position.x)
                        dragging = target
                        change.consume()
                    }
                    dragging = null
                    onPage(target)
                }
            }
        ) {
            val track = 30.dp.toPx()
            val knob = 60.dp.toPx()
            val top = (size.height - track) / 2
            val round = CornerRadius(track / 2)
            drawRoundRect(accent.copy(alpha = 0.16f), Offset(0f, top), Size(size.width, track), round)
            drawRoundRect(accent.copy(alpha = 0.6f), Offset(0f, top), Size(size.width, track), round, style = Stroke(1.dp.toPx()))
            val x = (size.width - knob) * (1f - (shown - 1) / 603f)
            drawRoundRect(accent, Offset(x, top), Size(knob, track), round)
            drawContext.canvas.nativeCanvas.drawText(
                shown.toString(), x + knob / 2, size.height / 2 + 5.dp.toPx(),
                android.graphics.Paint().apply {
                    color = if (accent.luminance() > 0.3f) 0xFF171E2B.toInt() else 0xFFFFFFFF.toInt()
                    textSize = 14.dp.toPx()
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }
            )
        }
        Text(
            if (shown % 2 == 1) "يمنى" else "يسرى",
            color = accent, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(56.dp)
        )
    }
}
