package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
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

private fun TextStyle.soft(size: TextUnit = fontSize) = copy(fontFamily = Outfit, fontSize = size, letterSpacing = 0.sp)

val Typography = Typography().run {
    copy(
        displayLarge = displayLarge.soft(),
        displayMedium = displayMedium.soft(),
        displaySmall = displaySmall.soft(),
        headlineLarge = headlineLarge.soft(),
        headlineMedium = headlineMedium.soft(),
        headlineSmall = headlineSmall.soft(),
        titleLarge = titleLarge.soft(),
        titleMedium = titleMedium.soft(17.sp),
        titleSmall = titleSmall.soft(15.sp),
        bodyLarge = bodyLarge.soft(),
        bodyMedium = bodyMedium.soft(15.sp),
        bodySmall = bodySmall.soft(13.sp),
        labelLarge = labelLarge.soft(15.sp),
        labelMedium = labelMedium.soft(13.sp),
        labelSmall = labelSmall.soft(12.sp)
    )
}
