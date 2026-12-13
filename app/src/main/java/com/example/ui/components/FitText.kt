package com.example.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

private const val MIN_SCALE = 0.6f
private const val SHRINK_STEP = 0.94f

/**
 * A short label that always stays on one line. If it does not fit (narrow phone, wide system
 * font, enlarged text) it gets smaller instead of breaking in the middle of a word.
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null
) {
    val fontScale = LocalDensity.current.fontScale
    var scale by remember(text, style, fontWeight, fontScale) { mutableFloatStateOf(1f) }
    var ready by remember(text, style, fontWeight, fontScale) { mutableStateOf(false) }
    Text(
        text = text,
        style = style.copy(fontSize = style.fontSize * scale),
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        overflow = if (scale <= MIN_SCALE) TextOverflow.Ellipsis else TextOverflow.Clip,
        onTextLayout = { result ->
            if (result.didOverflowWidth && scale > MIN_SCALE) scale *= SHRINK_STEP else ready = true
        },
        modifier = modifier.drawWithContent { if (ready) drawContent() }
    )
}
