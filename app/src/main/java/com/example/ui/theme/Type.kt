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
 * The type scale: 12, 14, 16, 18, 20, 24, 28, 40, 56, and above it the countdown, which is
 * sized to a share of the screen width (see TimerHero). Line heights sit on the 4 point half grid.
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
    displayLarge = step(56, 56, FontWeight.Medium, -0.03f),
    displayMedium = step(40, 40, FontWeight.Medium, -0.02f),
    displaySmall = step(28, 32, FontWeight.SemiBold, -0.01f),
    headlineLarge = step(28, 32, FontWeight.SemiBold, -0.01f),
    headlineMedium = step(24, 28, FontWeight.SemiBold, -0.01f),
    headlineSmall = step(20, 24, FontWeight.SemiBold),
    titleLarge = step(18, 24, FontWeight.SemiBold),
    titleMedium = step(16, 20, FontWeight.SemiBold),
    titleSmall = step(14, 20, FontWeight.Medium),
    bodyLarge = step(16, 24, FontWeight.Normal),
    bodyMedium = step(14, 20, FontWeight.Normal),
    bodySmall = step(12, 16, FontWeight.Normal),
    labelLarge = step(14, 20, FontWeight.Medium),
    labelMedium = step(14, 20, FontWeight.Medium),
    labelSmall = step(12, 16, FontWeight.Medium)
)
