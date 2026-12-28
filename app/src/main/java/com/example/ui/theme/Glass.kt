package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AmbientMix
import com.example.data.model.SessionType
import com.example.ui.scenery.Naturescape
import com.example.ui.scenery.Scenery
import com.example.ui.scenery.lightOver

/**
 * The light of the room. The states are only read while drawing, so a moving light never
 * recomposes the screen. [x] is a share of the screen width.
 */
@Stable
class AmbientLight(val color: State<Color>, val x: State<Float>, val strength: State<Float>)

val LocalAmbientLight = compositionLocalOf {
    AmbientLight(mutableStateOf(Color.Transparent), mutableFloatStateOf(0.5f), mutableFloatStateOf(0f))
}

/**
 * Full screen background: the landscape of the sounds you hear, under a wash of light from above
 * that follows the sun of the timer. Everything on top of it is glass.
 *
 * @param elapsed share of the session that is over, which is where the sun stands.
 * @param sounds the soundscape that picks the landscape and what moves in it.
 * @param vivid shows the moving parts at full strength; see [Naturescape].
 */
@Composable
fun AmbientBackdrop(
    phase: SessionType,
    elapsed: Float,
    bright: Boolean,
    modifier: Modifier = Modifier,
    sounds: AmbientMix = AmbientMix(),
    soundPlaying: Boolean = false,
    vivid: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val soft = MaterialTheme.soft
    val scenery = remember(sounds) { Scenery.of(sounds) }
    val color = animateColorAsState(soft.lightOver(scenery.place, phase), tween(800), label = "light_color")
    val x = animateFloatAsState(elapsed.coerceIn(0f, 1f), tween(600), label = "light_x")
    val strength = animateFloatAsState(if (bright) 1f else 0.8f, tween(800), label = "light_strength")
    val light = remember(color, x, strength) { AmbientLight(color, x, strength) }

    CompositionLocalProvider(
        LocalAmbientLight provides light,
        LocalContentColor provides MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = modifier.drawBehind {
                drawRect(soft.base)
                val glow = light.color.value
                val power = light.strength.value
                // Shade first, so that the light lies over it.
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(soft.shade.copy(alpha = soft.shadow), Color.Transparent),
                        center = Offset(size.width * (1f - light.x.value), size.height * 0.88f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawRect(
                    Brush.verticalGradient(
                        0f to glow.copy(alpha = soft.wash * power),
                        0.28f to glow.copy(alpha = soft.wash * 0.5f * power),
                        0.62f to Color.Transparent
                    )
                )
            }
        ) {
            Naturescape(scenery, soundPlaying, vivid, Modifier.matchParentSize())
            content()
        }
    }
}

/**
 * Turns an element into a pane of glass. The rim is brightest on the side that faces the light.
 *
 * @param tint laid over the glass to mark a panel as active.
 */
@Composable
fun Modifier.glass(shape: Shape = BlockShape, tint: Color = Color.Transparent, raised: Boolean = false): Modifier {
    val soft = MaterialTheme.soft
    val fill = if (raised) Brush.verticalGradient(listOf(soft.raised, soft.raised)) else Brush.verticalGradient(listOf(soft.glassTop, soft.glassBottom))
    return this
        .clip(shape)
        .background(fill)
        .background(tint)
        .litRim(shape)
}

/** Only the rim, for surfaces that bring their own fill. */
@Composable
fun Modifier.litRim(shape: Shape): Modifier {
    val soft = MaterialTheme.soft
    val light = LocalAmbientLight.current
    return this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        // Half of the stroke is clipped away by the shape.
        val stroke = Stroke(2.dp.toPx())
        onDrawWithContent {
            drawContent()
            drawOutline(
                outline = outline,
                brush = Brush.radialGradient(
                    colors = listOf(soft.rimLit, soft.rimDim),
                    center = Offset(size.width * light.x.value, 0f),
                    radius = (size.width * 0.7f).coerceAtLeast(1f)
                ),
                style = stroke
            )
        }
    }
}

/** Lets scrolling content dissolve under the status bar and at the bottom of the screen. */
fun Modifier.fadeEdges(top: Dp, bottom: Dp): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val topPx = top.toPx()
        val bottomPx = bottom.toPx()
        if (topPx > 0f) {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = topPx),
                size = Size(size.width, topPx),
                blendMode = BlendMode.DstIn
            )
        }
        if (bottomPx > 0f) {
            val start = size.height - bottomPx
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = start, endY = size.height),
                topLeft = Offset(0f, start),
                size = Size(size.width, bottomPx),
                blendMode = BlendMode.DstIn
            )
        }
    }

/** The standard container. Replaces Card, which cannot be see-through with a rim. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = BlockShape,
    tint: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .glass(shape, tint)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            content = content
        )
    }
}

/** Tint of the item you are working with: the active task, the chosen category. */
val MaterialTheme.activeTint: Color
    @Composable get() = soft.accent.copy(alpha = if (soft.isDark) 0.28f else 0.20f)
