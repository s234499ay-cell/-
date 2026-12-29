package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.roundToInt

// صفحة مصحف المدينة كصورة، ملوّنة بلون النص
@Composable
fun MushafPageImage(
    page: Int,
    keys: List<Int>,
    selected: Int,
    ink: Color,
    accent: Color,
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
    // مواضع علامات نهاية الآيات [س، ص] بنسبة من الصفحة
    val marks = remember(page) {
        val all = JSONObject(context.assets.open("mushaf/marks.json").bufferedReader().use { it.readText() })
        val list = all.getJSONArray(page.toString())
        (0 until list.length()).map {
            val m = list.getJSONArray(it)
            m.getDouble(0).toFloat() to m.getDouble(1).toFloat()
        }
    }
    // نربط اللمس بالآية فقط إذا طابق عدد العلامات عدد الآيات
    val exact = marks.size == keys.size && keys.isNotEmpty()
    var choose by remember { mutableStateOf(false) }

    fun line(y: Float) = (y * 15).toInt().coerceIn(0, 14)

    fun area(width: Float, height: Float, image: androidx.compose.ui.graphics.ImageBitmap): Pair<Offset, Size> {
        val sx = width / image.width
        val sy = height / image.height
        if (sy / sx in 0.9f..1.1f) return Offset.Zero to Size(width, height)
        val s = minOf(sx, sy)
        val size = Size(image.width * s, image.height * s)
        return Offset((width - size.width) / 2, (height - size.height) / 2) to size
    }

    Canvas(
        modifier.pointerInput(page, bitmap) {
            detectTapGestures(
                onTap = { onTap() },
                onLongPress = { point ->
                    val image = bitmap ?: return@detectTapGestures
                    val (origin, size) = area(this.size.width.toFloat(), this.size.height.toFloat(), image)
                    val x = (point.x - origin.x) / size.width
                    val row = line((point.y - origin.y) / size.height)
                    if (!exact) {
                        choose = true
                    } else {
                        val found = marks.indexOfFirst {
                            line(it.second) > row || (line(it.second) == row && it.first <= x + 0.02f)
                        }
                        onAyah(keys[if (found < 0) keys.lastIndex else found])
                    }
                }
            )
        }
    ) {
        val image = bitmap ?: return@Canvas
        val (origin, box) = area(size.width, size.height, image)
        val index = keys.indexOf(selected)
        if (exact && index >= 0) {
            val end = marks[index]
            val start = if (index > 0) marks[index - 1] else 1f to 0f
            val height = box.height / 15
            for (row in line(start.second)..line(end.second)) {
                val right = if (row == line(start.second)) start.first else 1f
                val left = if (row == line(end.second)) end.first else 0f
                if (right > left) drawRect(
                    accent.copy(alpha = 0.22f),
                    Offset(origin.x + left * box.width, origin.y + row * height),
                    Size((right - left) * box.width, height)
                )
            }
        }
        drawImage(
            image,
            dstOffset = IntOffset(origin.x.roundToInt(), origin.y.roundToInt()),
            dstSize = IntSize(box.width.roundToInt(), box.height.roundToInt()),
            colorFilter = ColorFilter.tint(ink)
        )
    }

    if (choose) AlertDialog(
        onDismissRequest = { choose = false },
        confirmButton = { TextButton({ choose = false }) { Text("إغلاق") } },
        title = { Text("اختر الآية") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                keys.forEach { key ->
                    TextButton({ choose = false; onAyah(key) }) { Text("آية ${key % 1000}") }
                }
            }
        }
    )
}
