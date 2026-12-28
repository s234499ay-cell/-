package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

@Immutable
data class YaqeenExtendedColors(
    val gold: Color,
    val goldContainer: Color,
    val border: Color,
    val secondaryText: Color,
    val cardSurface: Color,
    val isDark: Boolean
)

val LocalYaqeenColors = staticCompositionLocalOf {
    YaqeenExtendedColors(
        gold = LightGold,
        goldContainer = LightGoldContainer,
        border = LightBorder,
        secondaryText = LightSecondaryText,
        cardSurface = LightCardSurface,
        isDark = false
    )
}

val LocalReduceMotion = staticCompositionLocalOf { false }

private val YaqeenLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightPrimaryText,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightPrimaryText,
    tertiary = LightGold,
    onTertiary = Color.White,
    tertiaryContainer = LightGoldContainer,
    onTertiaryContainer = LightPrimaryText,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightCardSurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSecondaryContainer,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = ErrorLight,
    onError = Color.White
)

private val YaqeenDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkBackground,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkPrimaryText,
    secondary = DarkSecondary,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkPrimaryText,
    tertiary = DarkGold,
    onTertiary = DarkBackground,
    tertiaryContainer = DarkGoldContainer,
    onTertiaryContainer = DarkPrimaryText,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkCardSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSecondaryContainer,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = ErrorDark,
    onError = DarkBackground
)

private val YaqeenShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun YaqeenTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    isArabicOrUrdu: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val skinContext = LocalContext.current
    val skin = YaqeenSkins.firstOrNull { it.key == SkinStore.key(skinContext) }
    val darkTheme = skin?.dark ?: when (themeMode) {
        ThemeMode.AUTO -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val baseScheme = if (darkTheme) YaqeenDarkColorScheme else YaqeenLightColorScheme
    val baseColors = remember(darkTheme) {
        if (darkTheme) {
            YaqeenExtendedColors(
                gold = DarkGold,
                goldContainer = DarkGoldContainer,
                border = DarkBorder,
                secondaryText = DarkSecondaryText,
                cardSurface = DarkCardSurface,
                isDark = true
            )
        } else {
            YaqeenExtendedColors(
                gold = LightGold,
                goldContainer = LightGoldContainer,
                border = LightBorder,
                secondaryText = LightSecondaryText,
                cardSurface = LightCardSurface,
                isDark = false
            )
        }
    }

    val colorScheme = if (skin == null) baseScheme else baseScheme.copy(
        primary = skin.accent, secondary = skin.accent, onPrimary = skin.background,
        background = skin.background, onBackground = skin.text,
        surface = skin.card, onSurface = skin.text,
        surfaceVariant = skin.card, onSurfaceVariant = skin.text
    )
    val extendedColors = if (skin == null) baseColors else baseColors.copy(
        gold = skin.accent, cardSurface = skin.card, secondaryText = skin.text.copy(alpha = 0.75f),
        border = skin.accent.copy(alpha = 0.35f)
    )

    val context = LocalContext.current
    val reduceMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalYaqeenColors provides extendedColors,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = yaqeenTypography(isArabicOrUrdu),
            shapes = YaqeenShapes,
            content = content
        )
    }
}
