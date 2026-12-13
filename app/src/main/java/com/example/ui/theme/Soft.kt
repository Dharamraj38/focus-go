package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.SessionType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The "Soft shapes" look: flat, rounded color blocks without borders or shadows.
 * Every block works with the normal onSurface / onSurfaceVariant text colors.
 */
@Immutable
data class SoftColors(
    /** Main block of the palette: focus dial, weekly chart, active task. */
    val hero: Color,
    val mint: Color,
    val butter: Color,
    val sky: Color,
    val lilac: Color,
    /** Plain cards. */
    val neutral: Color,
    /** Tracks, chips and badges that sit inside a block. */
    val inner: Color,
    /** The one dark (or, in dark mode, light) button per screen, and selected tabs. */
    val ink: Color,
    val onInk: Color,
    /** Bright color for arcs and chart bars, never for text. */
    val accent: Color,
    val mintStrong: Color,
    val skyStrong: Color
) {
    fun block(phase: SessionType): Color = when (phase) {
        SessionType.FOCUS -> hero
        SessionType.SHORT_BREAK -> mint
        SessionType.LONG_BREAK -> sky
    }

    fun strong(phase: SessionType): Color = when (phase) {
        SessionType.FOCUS -> accent
        SessionType.SHORT_BREAK -> mintStrong
        SessionType.LONG_BREAK -> skyStrong
    }
}

fun softColors(palette: AppThemePalette, dark: Boolean): SoftColors {
    val isDefault = palette == AppThemePalette.CRIMSON_FOCUS
    val isMono = palette == AppThemePalette.ZEN_SLATE
    return if (dark) {
        fun tint(color: Color) = lerp(color, palette.darkBg, 0.68f)
        SoftColors(
            hero = if (isDefault) Color(0xFF5E3322) else tint(palette.primaryLight),
            mint = if (isDefault) Color(0xFF1F4A37) else tint(palette.secondaryLight),
            butter = if (isMono) Color(0xFF33383D) else Color(0xFF51431A),
            sky = if (isDefault) Color(0xFF24435C) else tint(palette.tertiaryLight),
            lilac = if (isMono) Color(0xFF2B3035) else Color(0xFF40355E),
            neutral = if (isDefault) Color(0xFF26232F) else lerp(palette.darkSurface, Color.White, 0.06f),
            inner = Color.White.copy(alpha = 0.12f),
            ink = Color(0xFFEFEAFB),
            onInk = Color(0xFF1B1828),
            accent = palette.primaryLight,
            mintStrong = if (isDefault) Color(0xFF7FDDB0) else palette.secondaryLight,
            skyStrong = if (isDefault) Color(0xFF8CC8F5) else palette.tertiaryLight
        )
    } else {
        fun tint(color: Color) = lerp(color, Color.White, 0.66f)
        SoftColors(
            hero = if (isDefault) Color(0xFFFFD3B8) else tint(palette.primaryLight),
            mint = if (isDefault) Color(0xFFC9F2DC) else tint(palette.secondaryLight),
            butter = if (isMono) Color(0xFFE3E7EA) else Color(0xFFFFE89A),
            sky = if (isDefault) Color(0xFFC5E3FF) else tint(palette.tertiaryLight),
            lilac = if (isMono) Color(0xFFD5DBDF) else Color(0xFFDCCBFF),
            neutral = if (isDefault) Color(0xFFF1EEF8) else lerp(palette.primaryColor, Color.White, 0.93f),
            inner = Color.White,
            ink = Color(0xFF23203A),
            onInk = Color.White,
            accent = if (isDefault) Color(0xFFE4572E) else palette.primaryColor,
            mintStrong = if (isDefault) Color(0xFF1B6B45) else palette.secondaryColor,
            skyStrong = if (isDefault) Color(0xFF2468A8) else palette.tertiaryColor
        )
    }
}

val LocalSoftColors = staticCompositionLocalOf { softColors(AppThemePalette.CRIMSON_FOCUS, dark = false) }

val MaterialTheme.soft: SoftColors
    @Composable @ReadOnlyComposable get() = LocalSoftColors.current

/** Corners of every block. */
val BlockShape = RoundedCornerShape(28.dp)

/** A circle with a gently waved edge, like a flower or a cookie. */
class ScallopShape(private val petals: Int = 12, private val depth: Float = 0.06f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val outer = min(size.width, size.height) / 2f
        val middle = outer / (1f + depth)
        val path = Path()
        for (degree in 0 until 360) {
            val angle = degree * PI / 180.0
            val radius = middle * (1f + depth * cos(angle * petals).toFloat())
            val x = size.width / 2f + radius * sin(angle).toFloat()
            val y = size.height / 2f - radius * cos(angle).toFloat()
            if (degree == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}
