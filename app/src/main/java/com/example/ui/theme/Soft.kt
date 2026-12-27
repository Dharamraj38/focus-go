package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.data.model.SessionType
import kotlin.math.max
import kotlin.math.min

/**
 * The colors of the "lit glass" look. There is one light in the room, and its color says which
 * phase you are in. Panels are clear glass without a color of their own, so the only strong
 * colors on a screen are the light, live data, and one solid [ink] button.
 */
@Immutable
data class SoftColors(
    val isDark: Boolean,
    /** Background far away from the light. */
    val base: Color,
    /** Cool counterpart of the light, in the far corner. Gives the glass something to refract. */
    val shade: Color,
    val focusLight: Color,
    val shortBreakLight: Color,
    val longBreakLight: Color,
    /** Glass fill, from the top of a panel to its bottom. */
    val glassTop: Color,
    val glassBottom: Color,
    /** Glass lying on glass: selected tabs. */
    val raised: Color,
    /** The rim of a panel, next to the light and away from it. */
    val rimLit: Color,
    val rimDim: Color,
    /** Tracks, chips and fields pressed into a panel. */
    val inner: Color,
    /** Opaque surface for dialogs and menus. */
    val solid: Color,
    /** The one solid button per screen. */
    val ink: Color,
    val onInk: Color,
    /** Bright color for the sun, arcs and chart bars, never for text. */
    val accent: Color,
    val mintStrong: Color,
    val skyStrong: Color
) {
    /** How much of the light lies on the background at the top of the screen. */
    val wash: Float get() = if (isDark) 0.30f else 0.75f

    /** How much of the shade lies on the background in its corner. */
    val shadow: Float get() = if (isDark) 0.75f else 0.70f

    /** The backgrounds that text can end up on: lit by each phase or shaded, with and without glass. */
    fun textBackgrounds(): List<Color> {
        val bare = SessionType.entries.map { lerp(base, light(it), wash) } + lerp(base, shade, shadow)
        return bare + bare.map { glassTop.compositeOver(it) }
    }

    fun light(phase: SessionType): Color = when (phase) {
        SessionType.FOCUS -> focusLight
        SessionType.SHORT_BREAK -> shortBreakLight
        SessionType.LONG_BREAK -> longBreakLight
    }

    fun strong(phase: SessionType): Color = when (phase) {
        SessionType.FOCUS -> accent
        SessionType.SHORT_BREAK -> mintStrong
        SessionType.LONG_BREAK -> skyStrong
    }
}

fun contrast(a: Color, b: Color): Float {
    val x = a.luminance() + 0.05f
    val y = b.luminance() + 0.05f
    return max(x, y) / min(x, y)
}

/** Moves a color towards white or black, only as far as needed to read text in it (WCAG AA, 4.5:1). */
fun Color.legibleOn(backgrounds: List<Color>, dark: Boolean): Color {
    val end = if (dark) Color.White else Color.Black
    return (0..20).map { lerp(this, end, it / 20f) }
        .first { shade -> shade == end || backgrounds.all { contrast(shade, it) >= 4.6f } }
}

/** The light has to stay behind the text: pale enough by day, deep enough by night. */
internal fun dayLight(color: Color): Color =
    (0..20).map { lerp(color, Color.White, it / 20f) }.first { it.luminance() >= 0.56f }

internal fun nightLight(color: Color): Color =
    (0..20).map { lerp(color, Color.Black, it / 20f) }.first { it.luminance() <= 0.36f }

fun softColors(palette: AppThemePalette, dark: Boolean): SoftColors {
    val isDefault = palette == AppThemePalette.CRIMSON_FOCUS
    return if (dark) {
        SoftColors(
            isDark = true,
            base = palette.darkBg,
            shade = if (isDefault) Color(0xFF3B2F6E) else lerp(palette.tertiaryLight, palette.darkBg, 0.62f),
            focusLight = if (isDefault) Color(0xFFFF7A45) else nightLight(palette.primaryLight),
            shortBreakLight = nightLight(palette.secondaryLight),
            longBreakLight = nightLight(palette.tertiaryLight),
            glassTop = Color.White.copy(alpha = 0.13f),
            glassBottom = Color.White.copy(alpha = 0.07f),
            raised = Color.White.copy(alpha = 0.18f),
            rimLit = Color.White.copy(alpha = 0.50f),
            rimDim = Color.White.copy(alpha = 0.07f),
            inner = Color.White.copy(alpha = 0.10f),
            solid = lerp(palette.darkSurface, Color.White, 0.05f),
            ink = Color(0xFFF4F0FC),
            onInk = Color(0xFF1B1828),
            accent = palette.primaryLight,
            mintStrong = palette.secondaryLight,
            skyStrong = palette.tertiaryLight
        )
    } else {
        SoftColors(
            isDark = false,
            base = if (isDefault) Color(0xFFF1ECF8) else lerp(palette.primaryColor, Color.White, 0.92f),
            shade = if (isDefault) Color(0xFFCDBFF7) else lerp(dayLight(palette.tertiaryLight), Color.White, 0.25f),
            focusLight = if (isDefault) Color(0xFFFFAE82) else dayLight(palette.primaryLight),
            shortBreakLight = dayLight(palette.secondaryLight),
            longBreakLight = dayLight(palette.tertiaryLight),
            glassTop = Color.White.copy(alpha = 0.70f),
            glassBottom = Color.White.copy(alpha = 0.50f),
            raised = Color.White.copy(alpha = 0.92f),
            rimLit = Color.White,
            rimDim = Color.White.copy(alpha = 0.55f),
            inner = Color(0xFF23203A).copy(alpha = 0.07f),
            solid = Color(0xFFFCFAFF),
            ink = Color(0xFF23203A),
            onInk = Color.White,
            accent = if (isDefault) Color(0xFFE4572E) else palette.primaryColor,
            mintStrong = palette.secondaryColor,
            skyStrong = palette.tertiaryColor
        )
    }
}

val LocalSoftColors = staticCompositionLocalOf { softColors(AppThemePalette.CRIMSON_FOCUS, dark = false) }

val MaterialTheme.soft: SoftColors
    @Composable @ReadOnlyComposable get() = LocalSoftColors.current
