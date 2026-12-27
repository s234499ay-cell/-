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
    val darkTheme = when (themeMode) {
        ThemeMode.AUTO -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) YaqeenDarkColorScheme else YaqeenLightColorScheme
    val extendedColors = remember(darkTheme) {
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
