package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.MushafActivity
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.ui.theme.LocalYaqeenColors

// قائمة المصاحف
@Composable
fun QuranHubScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yaqeen_mushaf", Context.MODE_PRIVATE) }
    var returns by remember { mutableIntStateOf(0) }
    var showNotes by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { returns++ }
    fun open(qiyam: Boolean, key: Int = 0) = launcher.launch(
        Intent(context, MushafActivity::class.java).putExtra("qiyam", qiyam).putExtra("ayah", key)
    )
    // تعاد القراءة بعد الرجوع من المصحف
    val last = remember(returns) { prefs.getInt("last", 1) }
    val lastQiyam = remember(returns) { prefs.getInt("last_qiyam", 1) }
    val notes = remember(returns, showNotes) { readNotes(prefs) }
    val quran by produceState<Pair<List<QuranJsonSurah>, QuranMetadata>?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching { QuranJsonRepository.load(context) to QuranMetadataRepository.load(context) }.getOrNull()
        }
    }

    val gold = LocalYaqeenColors.current.gold
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                com.example.localization.tr("القرآن الكريم"), style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF46516B))
                    .clickable { open(false) }.padding(24.dp)
            ) {
                Text(com.example.localization.tr("متابعة القراءة"), color = Color.White.copy(alpha = 0.75f))
                Text(
                    "صفحة $last", Modifier.padding(top = 4.dp), color = Color.White,
                    style = MaterialTheme.typography.headlineLarge
                )
                Box(Modifier.padding(top = 16.dp).size(width = 48.dp, height = 3.dp).background(Color(0xFFD9C29A)))
            }
        }
        item { Line(Icons.Rounded.NightsStay, "مصحف القيام", "صفحة $lastQiyam", gold) { open(true) } }
        item {
            Line(Icons.Rounded.MenuBook, "التفسير", "صفحة $last", gold) {
                launcher.launch(Intent(context, MushafActivity::class.java).putExtra("tafsir", true))
            }
        }
        item { Line(Icons.Rounded.EditNote, "ملاحظاتي", "${notes.size}", gold) { showNotes = !showNotes } }
        if (showNotes) {
            if (notes.isEmpty()) item { Text(com.example.localization.tr("اضغط مطولًا على آية ثم اختر «الملاحظات»")) }
            quran?.let { (surahs, meta) ->
                items(notes, key = { it.first }) { (key, note) ->
                    val s = key / 1000
                    val a = key % 1000
                    NoteCard(
                        "${meta.surahs[s - 1].name} • آية $a", surahs[s - 1].ayahs[a - 1].text, note
                    ) { open(false, key) }
                }
            }
        }
    }
}

@Composable
private fun Line(icon: ImageVector, title: String, value: String, gold: Color, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(vertical = 14.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(26.dp), tint = gold)
            Text(
                title, Modifier.weight(1f).padding(horizontal = 16.dp),
                style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground
            )
            Text(value, color = gold)
        }
        HorizontalDivider(color = gold.copy(alpha = 0.25f))
    }
}
