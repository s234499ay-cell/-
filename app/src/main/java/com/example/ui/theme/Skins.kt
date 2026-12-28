package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// مظهر إضافي: خلفية، بطاقة، نص، لون مميز
data class YaqeenSkin(
    val key: String, val label: String, val dark: Boolean,
    val background: Color, val card: Color, val text: Color, val accent: Color
)

val YaqeenSkins = listOf(
    YaqeenSkin("sand", "رملي", false, Color(0xFFF3E7D0), Color(0xFFFBF4E6), Color(0xFF3D2C17), Color(0xFF8A5A24)),
    YaqeenSkin("gold", "ليلي ذهبي", true, Color(0xFF211C17), Color(0xFF2D2620), Color(0xFFF4E8D2), Color(0xFFE0C184)),
    YaqeenSkin("sky", "سماوي", false, Color(0xFFEAF1F8), Color(0xFFFFFFFF), Color(0xFF1D2B44), Color(0xFF2F5C8A)),
    YaqeenSkin("navy", "كحلي ملكي", true, Color(0xFF1B2335), Color(0xFF263044), Color(0xFFF4F0E9), Color(0xFFB49A78))
)

object SkinStore {
    val current = mutableStateOf<String?>(null)

    fun key(context: Context): String = current.value
        ?: context.getSharedPreferences("yaqeen_skin", Context.MODE_PRIVATE).getString("skin", "").orEmpty()

    fun set(context: Context, key: String) {
        context.getSharedPreferences("yaqeen_skin", Context.MODE_PRIVATE).edit().putString("skin", key).apply()
        current.value = key
    }
}

// زخرفة هندسية: نجوم ثمانية متكررة
fun Modifier.yaqeenOrnament(color: Color): Modifier = drawBehind {
    val cell = 96.dp.toPx()
    val outer = cell * 0.46f
    val inner = outer * 0.62f
    val star = Path().apply {
        for (i in 0 until 16) {
            val r = if (i % 2 == 0) outer else inner
            val a = i * PI / 8
            val x = (cos(a) * r).toFloat()
            val y = (sin(a) * r).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    val line = Stroke(1.dp.toPx())
    var y = 0f
    while (y < size.height + cell) {
        var x = 0f
        while (x < size.width + cell) {
            val moved = Path().apply { addPath(star, Offset(x, y)) }
            drawPath(moved, color, style = line)
            drawCircle(color, inner * 0.45f, Offset(x, y), style = line)
            x += cell
        }
        y += cell
    }
}
