package com.example.ui.screens

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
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
    val gold = LocalYaqeenColors.current.gold
    val parts = listOf(
        left / 86400 to "أيام", left / 3600 % 24 to "ساعات",
        left / 60 % 60 to "دقائق", left % 60 to "ثوانٍ"
    )
    YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().yaqeenOrnament(gold.copy(alpha = 0.12f)).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("☾ باقي على رمضان، بلغنا الله وإياكم", color = MaterialTheme.colorScheme.onSurface)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                parts.forEach { (value, label) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$value", color = gold, style = MaterialTheme.typography.headlineSmall)
                        Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
