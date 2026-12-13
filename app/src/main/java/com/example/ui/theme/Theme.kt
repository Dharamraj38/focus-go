package com.example.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.ColorScheme
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity

private val DarkInk = Color(0xFF1A1A1A)

/**
 * Picks white or near-black text for a colored background, whichever has more
 * contrast. Several palette colors (e.g. light greens, ambers, cyans) failed WCAG
 * contrast with the previous fixed white text.
 */
fun readableOn(background: Color): Color {
    val l = background.luminance()
    val contrastWithWhite = 1.05f / (l + 0.05f)
    val contrastWithInk = (l + 0.05f) / (DarkInk.luminance() + 0.05f)
    return if (contrastWithWhite >= contrastWithInk) Color.White else DarkInk
}

private val InkText = Color(0xFF23203A)
private val DimText = Color(0xFF5C5873)
private val InkTextDark = Color(0xFFEFEAFB)
private val DimTextDark = Color(0xFFCBC4DC)

fun buildLightColorScheme(palette: AppThemePalette): ColorScheme {
    val soft = softColors(palette, dark = false)
    return lightColorScheme(
        primary = palette.primaryColor,
        onPrimary = readableOn(palette.primaryColor),
        primaryContainer = soft.hero,
        onPrimaryContainer = InkText,
        secondary = palette.secondaryColor,
        onSecondary = readableOn(palette.secondaryColor),
        secondaryContainer = soft.lilac,
        onSecondaryContainer = InkText,
        tertiary = palette.tertiaryColor,
        onTertiary = readableOn(palette.tertiaryColor),
        tertiaryContainer = soft.sky,
        onTertiaryContainer = InkText,
        background = Color.White,
        onBackground = InkText,
        surface = Color.White,
        onSurface = InkText,
        surfaceVariant = soft.neutral,
        onSurfaceVariant = DimText,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = soft.neutral,
        surfaceContainer = soft.neutral,
        surfaceContainerHigh = soft.neutral,
        surfaceContainerHighest = soft.neutral,
        inverseSurface = soft.ink,
        inverseOnSurface = soft.onInk,
        outline = Color(0xFF8D88A6),
        outlineVariant = Color(0xFFD9D4E6)
    )
}

fun buildDarkColorScheme(palette: AppThemePalette): ColorScheme {
    val soft = softColors(palette, dark = true)
    return darkColorScheme(
        primary = palette.primaryLight,
        onPrimary = readableOn(palette.primaryLight),
        primaryContainer = soft.hero,
        onPrimaryContainer = InkTextDark,
        secondary = palette.secondaryLight,
        onSecondary = readableOn(palette.secondaryLight),
        secondaryContainer = soft.lilac,
        onSecondaryContainer = InkTextDark,
        tertiary = palette.tertiaryLight,
        onTertiary = readableOn(palette.tertiaryLight),
        tertiaryContainer = soft.sky,
        onTertiaryContainer = InkTextDark,
        background = palette.darkBg,
        onBackground = InkTextDark,
        surface = palette.darkBg,
        onSurface = InkTextDark,
        surfaceVariant = soft.neutral,
        onSurfaceVariant = DimTextDark,
        surfaceContainerLowest = palette.darkBg,
        surfaceContainerLow = soft.neutral,
        surfaceContainer = soft.neutral,
        surfaceContainerHigh = soft.neutral,
        surfaceContainerHighest = soft.neutral,
        inverseSurface = soft.ink,
        inverseOnSurface = soft.onInk,
        outline = Color(0xFF8A84A0),
        outlineVariant = Color(0xFF4A4560)
    )
}

@Composable
fun MyApplicationTheme(
    palette: AppThemePalette = AppThemePalette.CRIMSON_FOCUS,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) {
        buildDarkColorScheme(palette)
    } else {
        buildLightColorScheme(palette)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalSoftColors provides softColors(palette, isDark)) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
