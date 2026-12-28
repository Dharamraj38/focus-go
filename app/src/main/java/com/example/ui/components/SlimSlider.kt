package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.Space
import com.example.ui.theme.soft

/** A thin line with a round handle, instead of the thick bar that Material draws. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlimSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    val span = valueRange.endInclusive - valueRange.start
    val share = if (span > 0f) ((value - valueRange.start) / span).coerceIn(0f, 1f) else 0f
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        thumb = { Box(Modifier.size(Space.x2).background(color, CircleShape)) },
        track = {
            Box(
                modifier = Modifier.fillMaxWidth().height(Space.half).background(MaterialTheme.soft.inner, CircleShape),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(Modifier.fillMaxWidth(share).height(Space.half).background(color, CircleShape))
            }
        },
        modifier = modifier.height(Space.x4)
    )
}
