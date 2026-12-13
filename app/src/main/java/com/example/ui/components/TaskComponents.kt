package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Compact "tomato" progress: filled dots for finished pomodoros, outlined ones for the
 * rest of the estimate, plus a +N label when the user went over the estimate.
 */
@Composable
fun PomodoroProgressDots(
    completed: Int,
    estimated: Int,
    color: Color,
    modifier: Modifier = Modifier,
    maxDots: Int = 8
) {
    val shown = estimated.coerceAtLeast(1).coerceAtMost(maxDots)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until shown) {
            val done = i < completed
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .then(
                        if (done) {
                            Modifier.background(color, CircleShape)
                        } else {
                            Modifier.border(1.5.dp, color.copy(alpha = 0.5f), CircleShape)
                        }
                    )
            )
        }
        val extra = completed - shown
        val label = when {
            extra > 0 -> "+$extra"
            estimated > maxDots -> "${completed}/$estimated"
            else -> null
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}
