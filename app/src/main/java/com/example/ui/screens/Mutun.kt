package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.YaqeenSectionCard
import com.example.ui.theme.LocalYaqeenColors
import org.json.JSONObject

@Composable
fun MutunScreen(id: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val matn = remember(id) {
        runCatching {
            JSONObject(context.assets.open("mutun.json").bufferedReader().use { it.readText() }).getJSONObject(id)
        }.getOrNull()
    }
    val gold = LocalYaqeenColors.current.gold
    var chapter by rememberSaveable { mutableStateOf(-1) }
    var memorize by rememberSaveable { mutableStateOf(false) }
    val back = { if (chapter < 0) onClose() else chapter = -1 }
    BackHandler(onBack = back)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.systemBarsPadding().padding(horizontal = 16.dp)) {
                TextButton(onClick = back) { Text(com.example.localization.tr("رجوع")) }
                if (matn == null) Text(com.example.localization.tr("تعذر فتح المتن."))
                else {
                    val chapters = matn.getJSONArray("chapters")
                    val verses = matn.getJSONArray("verses")
                    fun start(i: Int) = if (i < chapters.length()) chapters.getJSONArray(i).getInt(0) else verses.length() + 1
                    YaqeenHeader(if (chapter < 0) matn.getString("title") else chapters.getJSONArray(chapter).getString(1))
                    if (chapter >= 0) FilterChip(memorize, { memorize = !memorize }, { Text(com.example.localization.tr("وضع الحفظ")) })
                    key(chapter) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
                            if (chapter < 0) {
                                item { Chip(matn.getString("author"), gold) }
                                items((0 until chapters.length()).toList()) { i ->
                                    YaqeenSectionCard(onClick = { chapter = i }, modifier = Modifier.fillMaxWidth()) {
                                        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                            NumberBadge(i + 1)
                                            Column(Modifier.padding(start = 14.dp)) {
                                                Text(chapters.getJSONArray(i).getString(1), style = MaterialTheme.typography.titleMedium)
                                                Text("الأبيات ${start(i)} – ${start(i + 1) - 1}", color = LocalYaqeenColors.current.secondaryText)
                                            }
                                        }
                                    }
                                }
                            } else items((start(chapter) until start(chapter + 1)).toList()) { n ->
                                val verse = verses.getJSONArray(n - 1)
                                var shown by rememberSaveable(memorize) { mutableStateOf(!memorize) }
                                YaqeenSectionCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        Modifier.fillMaxWidth().clickable { if (memorize) shown = !shown }.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        NumberBadge(n)
                                        Text(verse.getString(0), fontSize = 20.sp, lineHeight = 36.sp, textAlign = TextAlign.Center)
                                        HorizontalDivider(Modifier.width(90.dp), color = LocalYaqeenColors.current.gold.copy(alpha = 0.5f))
                                        Text(if (shown) verse.getString(1) else "اضغط للإظهار", fontSize = 20.sp, lineHeight = 36.sp,
                                            textAlign = TextAlign.Center, color = LocalYaqeenColors.current.gold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
