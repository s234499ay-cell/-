package com.example.ui.screens

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.yaqeenOrnament
import kotlinx.coroutines.delay

// العد التنازلي لأول رمضان حسب تقويم أم القرى
@Composable
fun RamadanCountdown() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val hijri = Calendar.getInstance(ULocale("ar@calendar=islamic-umalqura"))
    hijri.timeInMillis = now
    if (hijri.get(Calendar.MONTH) == 8) return
    if (hijri.get(Calendar.MONTH) > 8) hijri.add(Calendar.YEAR, 1)
    hijri.set(Calendar.MONTH, 8)
    hijri.set(Calendar.DAY_OF_MONTH, 1)
    hijri.set(Calendar.HOUR_OF_DAY, 0)
    hijri.set(Calendar.MINUTE, 0)
    hijri.set(Calendar.SECOND, 0)
    val left = ((hijri.timeInMillis - now) / 1000).coerceAtLeast(0)
    val gold = Color(0xFFD9C29A)
    val parts = listOf(
        left / 86400 to "يوم", left / 3600 % 24 to "ساعة",
        left / 60 % 60 to "دقيقة", left % 60 to "ثانية"
    )
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF151C2E), Color(0xFF46516B))))
            .yaqeenOrnament(gold.copy(alpha = 0.08f))
            .border(1.dp, gold.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // هلال ونجوم
        Canvas(Modifier.size(width = 120.dp, height = 46.dp)) {
            val r = size.height * 0.42f
            val moon = Path().apply { addOval(Rect(center, r)) }
            val cut = Path().apply { addOval(Rect(center + Offset(r * 0.5f, -r * 0.25f), r * 0.85f)) }
            drawPath(Path.combine(PathOperation.Difference, moon, cut), gold)
            listOf(0.12f to 0.35f, 0.26f to 0.75f, 0.76f to 0.7f, 0.9f to 0.3f).forEach { (x, y) ->
                drawCircle(gold, 2.dp.toPx(), Offset(size.width * x, size.height * y))
            }
        }
        Text(com.example.localization.tr("باقي على رمضان"), color = Color.White, style = MaterialTheme.typography.titleLarge)
        Text(com.example.localization.tr("بلغنا الله وإياكم"), color = gold, style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            parts.forEach { (value, label) ->
                Column(
                    Modifier.weight(1f).background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                        .border(1.dp, gold.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("$value".padStart(2, '0'), color = gold, style = MaterialTheme.typography.headlineMedium)
                    Text(label, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
