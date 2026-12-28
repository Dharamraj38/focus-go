package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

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
private val DimText = Color(0xFF47435E)
private val InkTextDark = Color(0xFFEFEAFB)
private val DimTextDark = Color(0xFFDAD4E9)

fun buildLightColorScheme(palette: AppThemePalette): ColorScheme {
    val soft = softColors(palette, dark = false)
    // The accents are used for text too, in the light as well as in the shade.
    val backgrounds = soft.textBackgrounds()
    val primary = palette.primaryColor.legibleOn(backgrounds, dark = false)
    val secondary = palette.secondaryColor.legibleOn(backgrounds, dark = false)
    val tertiary = palette.tertiaryColor.legibleOn(backgrounds, dark = false)
    return lightColorScheme(
        primary = primary,
        onPrimary = readableOn(primary),
        primaryContainer = lerp(soft.solid, palette.primaryColor, 0.16f),
        onPrimaryContainer = InkText,
        secondary = secondary,
        onSecondary = readableOn(secondary),
        secondaryContainer = lerp(soft.solid, soft.shade, 0.55f),
        onSecondaryContainer = InkText,
        tertiary = tertiary,
        onTertiary = readableOn(tertiary),
        tertiaryContainer = lerp(soft.solid, soft.longBreakLight, 0.35f),
        onTertiaryContainer = InkText,
        background = soft.base,
        onBackground = InkText,
        surface = soft.base,
        onSurface = InkText,
        surfaceVariant = soft.solid,
        onSurfaceVariant = DimText,
        surfaceContainerLowest = soft.solid,
        surfaceContainerLow = soft.solid,
        surfaceContainer = soft.solid,
        surfaceContainerHigh = soft.solid,
        surfaceContainerHighest = soft.solid,
        inverseSurface = soft.ink,
        inverseOnSurface = soft.onInk,
        outline = Color(0xFF8D88A6),
        outlineVariant = Color(0xFFD9D4E6)
    )
}

fun buildDarkColorScheme(palette: AppThemePalette): ColorScheme {
    val soft = softColors(palette, dark = true)
    // The accents are used for text too, in the light as well as in the shade.
    val backgrounds = soft.textBackgrounds()
    val primary = palette.primaryLight.legibleOn(backgrounds, dark = true)
    val secondary = palette.secondaryLight.legibleOn(backgrounds, dark = true)
    val tertiary = palette.tertiaryLight.legibleOn(backgrounds, dark = true)
    return darkColorScheme(
        primary = primary,
        onPrimary = readableOn(primary),
        primaryContainer = lerp(soft.solid, palette.primaryLight, 0.28f),
        onPrimaryContainer = InkTextDark,
        secondary = secondary,
        onSecondary = readableOn(secondary),
        secondaryContainer = lerp(soft.solid, soft.shade, 0.55f),
        onSecondaryContainer = InkTextDark,
        tertiary = tertiary,
        onTertiary = readableOn(tertiary),
        tertiaryContainer = lerp(soft.solid, soft.longBreakLight, 0.35f),
        onTertiaryContainer = InkTextDark,
        background = soft.base,
        onBackground = InkTextDark,
        surface = soft.base,
        onSurface = InkTextDark,
        surfaceVariant = soft.solid,
        onSurfaceVariant = DimTextDark,
        surfaceContainerLowest = soft.solid,
        surfaceContainerLow = soft.solid,
        surfaceContainer = soft.solid,
        surfaceContainerHigh = soft.solid,
        surfaceContainerHighest = soft.solid,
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
