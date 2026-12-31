package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.data.PreferencesRepository
import com.example.model.ThemeMode
import com.example.ui.screens.QuranScreen
import com.example.ui.theme.YaqeenTheme

// المصحف في صفحة مستقلة تظهر كتطبيق منفصل
class MushafActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences = remember { PreferencesRepository(applicationContext) }
            val themeMode by preferences.themeModeFlow.collectAsState(ThemeMode.AUTO)
            YaqeenTheme(themeMode = themeMode) {
                Surface {
                    Box(Modifier.systemBarsPadding()) { QuranScreen(
                            onExit = ::finish,
                            qiyam = intent.getBooleanExtra("qiyam", false),
                            startKey = intent.getIntExtra("ayah", 0),
                            tafsirOnly = intent.getBooleanExtra("tafsir", false)
                        ) }
                }
            }
        }
    }
}
