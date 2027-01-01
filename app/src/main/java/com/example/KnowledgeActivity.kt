package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.PreferencesRepository
import com.example.model.ThemeMode
import com.example.ui.screens.KnowledgeScreen
import com.example.ui.screens.TajweedPdfScreen
import com.example.ui.theme.YaqeenTheme

class KnowledgeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences = remember { PreferencesRepository(applicationContext) }
            val themeMode by preferences.themeModeFlow.collectAsState(ThemeMode.AUTO)
            YaqeenTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { Box { val id = intent.getStringExtra("id") ?: "allah"
                    if (id == "tajweed") TajweedPdfScreen(::finish) else KnowledgeScreen(id, ::finish) } }
                }
            }
        }
    }
}
