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
        if (index >= 0) {
            val end = marks[index]
            val start = if (index > 0) marks[index - 1] else 1f to 0f
            for (row in line(start.second)..line(end.second)) {
                val right = if (row == line(start.second)) start.first else 1f
                val left = if (row == line(end.second)) end.first else 0f
                if (right > left) drawRect(
                    accent.copy(alpha = 0.22f),
                    Offset(at.left + left * at.width, at.y(cuts[row]) - at.gap / 2),
                    Size((right - left) * at.width, (cuts[row + 1] - cuts[row]) * at.height + at.gap)
                )
            }
        }
        for (k in 0 until lines) {
            val from = (cuts[k] * image.height).roundToInt()
            val to = (cuts[k + 1] * image.height).roundToInt()
            drawImage(
                image,
                srcOffset = IntOffset(0, from),
                srcSize = IntSize(image.width, to - from),
                dstOffset = IntOffset(at.left.roundToInt(), at.y(cuts[k]).roundToInt()),
                dstSize = IntSize(at.width.roundToInt(), ((cuts[k + 1] - cuts[k]) * at.height).roundToInt()),
                colorFilter = ColorFilter.tint(ink)
            )
        }
        // زخرفة علامات الآيات (الرقم يظهر من وسطها)
        val mark = (at.width * 0.068f).roundToInt()
        marks.forEach { (x, y) ->
            drawImage(
                rosette,
                dstOffset = IntOffset(
                    (at.left + x * at.width - mark / 2f).roundToInt(),
                    (at.y(y) - mark / 2f).roundToInt()
                ),
                dstSize = IntSize(mark, mark)
            )
        }
        // إطار اسم السورة، ثم الاسم نفسه فوقه
        heads.forEach { (a, b) ->
            val top = at.y(a)
            val height = (b - a) * at.height
            drawRect(paper, Offset(at.left, top), Size(at.width, height))
            drawImage(
                banner,
                dstOffset = IntOffset(at.left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(at.width.roundToInt(), height.roundToInt())
            )
            val inner = a + (b - a) * 0.1f
            drawImage(
                image,
                srcOffset = IntOffset((image.width * 0.35f).roundToInt(), (image.height * inner).roundToInt()),
                srcSize = IntSize((image.width * 0.3f).roundToInt(), (image.height * (b - a) * 0.8f).roundToInt()),
                dstOffset = IntOffset((at.left + at.width * 0.35f).roundToInt(), at.y(inner).roundToInt()),
                dstSize = IntSize((at.width * 0.3f).roundToInt(), (height * 0.8f).roundToInt()),
                colorFilter = ColorFilter.tint(ink)
            )
        }
    }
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
    Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(
            Modifier.weight(1f).fillMaxHeight().padding(horizontal = 12.dp).pointerInput(Unit) {
                fun at(x: Float) = (1 + (1f - x / size.width).coerceIn(0f, 1f) * 603).roundToInt()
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
            val y = size.height / 2
            val x = size.width * (1f - (shown - 1) / 603f)
            drawLine(accent.copy(alpha = 0.3f), Offset(0f, y), Offset(size.width, y), 3.dp.toPx())
            drawLine(accent, Offset(x, y), Offset(size.width, y), 3.dp.toPx())
            val r = 9.dp.toPx()
            val diamond = Path().apply {
                moveTo(x, y - r)
                lineTo(x + r, y)
                lineTo(x, y + r)
                lineTo(x - r, y)
                close()
            }
            drawPath(diamond, accent)
            drawCircle(Color.White, r * 0.25f, Offset(x, y))
        }
        Text(
            "$shown · " + if (shown % 2 == 1) "يمنى" else "يسرى",
            color = accent, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(72.dp)
        )
    }
}
