package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.PreferencesRepository
import com.example.model.ThemeMode
import com.example.ui.screens.HadithScreen
import com.example.ui.theme.YaqeenTheme

class HadithActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences = remember { PreferencesRepository(applicationContext) }
            val themeMode by preferences.themeModeFlow.collectAsState(ThemeMode.AUTO)
            YaqeenTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface { Box(Modifier.systemBarsPadding()) { HadithScreen(::finish) } }
                }
            }
        }
    }
}
