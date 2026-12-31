package com.example.ui.screens

import android.content.SharedPreferences
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ملاحظات المصحف، الأحدث أولًا
fun readNotes(prefs: SharedPreferences): List<Pair<Int, String>> =
    prefs.all.mapNotNull { (name, value) ->
        val key = if (name.startsWith("note_")) name.removePrefix("note_").toIntOrNull() else null
        val note = (value as? String).orEmpty()
        if (key == null || note.isBlank()) null else key to note
    }.sortedByDescending { prefs.getLong("notetime_${it.first}", 0L) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteCard(title: String, ayah: String, note: String, night: Boolean = false, onClick: () -> Unit) {
    val context = LocalContext.current
    val font = remember { FontFamily(Typeface.createFromAsset(context.assets, "fonts/KFGQPC Hafs V30.ttf")) }
    val paper = if (night) Color(0xFF263044) else Color(0xFFFFF9F0)
    val box = if (night) Color(0xFF171E2B) else Color(0xFFF5EBDD)
    val ink = if (night) Color.White else Color(0xFF3B2F22)
    val gold = if (night) Color(0xFFD9C29A) else Color(0xFF9C7A4F)
    Card(
        onClick, Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = paper, contentColor = ink),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = gold, style = MaterialTheme.typography.labelLarge)
            Text(
                ayah, Modifier.fillMaxWidth().padding(vertical = 8.dp), fontFamily = font,
                fontSize = 20.sp, lineHeight = 36.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = box, contentColor = ink) {
                Row(Modifier.padding(12.dp)) {
                    Icon(Icons.Rounded.EditNote, null, tint = gold)
                    Spacer(Modifier.width(8.dp))
                    Text(note, Modifier.weight(1f))
                }
            }
        }
    }
}
