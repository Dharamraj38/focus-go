package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * The 8 point grid. Every margin, gap and control height is one of these steps.
 * [half] is only for things that belong together, such as a title and its subtitle.
 */
object Space {
    val half = 4.dp
    val x1 = 8.dp
    val x2 = 16.dp
    val x3 = 24.dp
    val x4 = 32.dp
    val x5 = 40.dp
    val x6 = 48.dp
    val x7 = 56.dp
    val x8 = 64.dp
}

/** Panels. */
val BlockShape = RoundedCornerShape(24.dp)

/** Wells, fields and tiles that sit inside a panel: the panel radius minus one grid step. */
val InnerShape = RoundedCornerShape(16.dp)

/** Buttons, tabs and chips. */
val PillShape = CircleShape
