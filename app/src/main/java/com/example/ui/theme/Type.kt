package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.R

/** Outfit, bundled with the app (licence in assets/licenses/Outfit-OFL.txt). */
val Outfit = FontFamily(
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold)
)

/** Digits of equal width, so a running countdown does not shift sideways. */
const val TABULAR_DIGITS = "tnum"

/**
 * The type scale: 12, 14, 16, 20, 24, 32, 40, 56, 72, and above it the countdown, which is
 * sized to the width of the screen (see TimerHero). Line heights sit on the 4 point half grid.
 * Large sizes are set tighter, because Outfit looks loose when it is big.
 */
private fun step(size: Int, line: Int, weight: FontWeight, tracking: Float = 0f) = TextStyle(
    fontFamily = Outfit,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em
)

val Typography = Typography(
    displayLarge = step(72, 72, FontWeight.Medium, -0.03f),
    displayMedium = step(56, 56, FontWeight.Medium, -0.03f),
    displaySmall = step(40, 48, FontWeight.SemiBold, -0.02f),
    headlineLarge = step(40, 48, FontWeight.SemiBold, -0.02f),
    headlineMedium = step(32, 40, FontWeight.SemiBold, -0.01f),
    headlineSmall = step(24, 32, FontWeight.SemiBold, -0.01f),
    titleLarge = step(20, 24, FontWeight.SemiBold),
    titleMedium = step(16, 24, FontWeight.SemiBold),
    titleSmall = step(16, 24, FontWeight.Medium),
    bodyLarge = step(16, 24, FontWeight.Normal),
    bodyMedium = step(16, 24, FontWeight.Normal),
    bodySmall = step(14, 20, FontWeight.Normal),
    labelLarge = step(16, 24, FontWeight.Medium),
    labelMedium = step(14, 20, FontWeight.Medium),
    labelSmall = step(12, 16, FontWeight.Medium)
)
