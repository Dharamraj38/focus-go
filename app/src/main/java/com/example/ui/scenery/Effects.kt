package com.example.ui.scenery

import androidx.compose.runtime.State
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Everything in the air. Particles have no state: their place follows from the time and a fixed
 * seed, so nothing is allocated or kept between frames.
 *
 * @param life 1 while the sound plays, 0 when it is paused
 * @param presence how strong everything is that can pass behind text
 */
internal fun DrawScope.drawEffects(scenery: Scenery, time: State<Float>, life: Float, presence: Float, dark: Boolean, ember: Color) {
    if (scenery.place == Place.MEADOW) drawStars(time.value, dark)
    // A paused fire still glows.
    if (scenery.fire > 0f) drawFire(scenery.fire, time.value, life, presence, dark, ember)
    if (life == 0f) return
    val t = time.value
    val shown = life * presence
    if (scenery.mist > 0f) drawMist(scenery.mist * life, t, dark)
    if (scenery.birds > 0f) drawBirds(scenery.birds, t, shown, dark)
    if (scenery.storm > 0f) drawLightning(scenery.storm * shown, t, dark)
    if (scenery.rain > 0f) drawRain(scenery.rain, scenery.storm, t, shown, dark)
    if (scenery.fireflies > 0f) drawFireflies(scenery.fireflies, t, shown, dark)
}

private const val TURN = 2f * PI.toFloat()

private fun DrawScope.drawRain(level: Float, storm: Float, time: Float, life: Float, dark: Boolean) {
    val random = Random(7)
    val color = if (dark) Color(0xFFC9DDF2) else Color(0xFF45708F)
    val slant = 0.10f + 0.12f * storm
    repeat((40 + 90 * level).roundToInt()) {
        val near = random.nextFloat() // Close drops are longer, faster and clearer
        val speed = 0.75f + 0.75f * near
        val fall = (random.nextFloat() + time * speed) % 1f
        val y = (fall * 1.15f - 0.1f) * size.height
        val x = (random.nextFloat() * 1.3f) * size.width - slant * y
        val long = size.height * (0.016f + 0.030f * near)
        drawLine(
            color = color.copy(alpha = (0.14f + 0.26f * near) * life),
            start = Offset(x, y),
            end = Offset(x - slant * long, y + long),
            strokeWidth = (0.8f + 0.9f * near).dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    // Rings where drops hit the ground
    repeat((6 + 12 * level).roundToInt()) {
        val phase = random.nextFloat() + time * 0.9f
        val age = phase % 1f
        val spot = Random((phase.toInt() * 31) + it)
        val width = size.width * (0.01f + 0.05f * age)
        drawOval(
            color = color.copy(alpha = 0.35f * (1f - age) * life),
            topLeft = Offset(spot.nextFloat() * size.width - width / 2, size.height * (0.80f + 0.19f * spot.nextFloat())),
            size = Size(width, width * 0.3f),
            style = Stroke(1.dp.toPx())
        )
    }
}

/** One soft flash about every eleven seconds, far below what can trigger photosensitivity. */
private fun DrawScope.drawLightning(level: Float, time: Float, dark: Boolean) {
    val shifted = time + 0.25f
    val since = shifted % 11f
    if (since > 1.6f) return
    val flash = (since / 0.12f).coerceAtMost(1f) * exp(-3.2f * (since - 0.12f).coerceAtLeast(0f)) * level
    drawRect(
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = (if (dark) 0.20f else 0.55f) * flash), Color.Transparent),
            endY = size.height * 0.6f
        )
    )
    val random = Random((shifted / 11f).toInt())
    val bolt = Path().apply {
        var x = size.width * (0.2f + 0.6f * random.nextFloat())
        moveTo(x, 0f)
        for (i in 1..9) {
            x += size.width * (random.nextFloat() - 0.5f) * 0.13f
            lineTo(x, size.height * 0.042f * i)
        }
    }
    val color = if (dark) Color(0xFFE6E2FF) else Color.White
    drawPath(bolt, color.copy(alpha = 0.30f * flash), style = Stroke(8.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(bolt, color.copy(alpha = flash.coerceAtMost(1f)), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round))
}

private fun DrawScope.drawFire(level: Float, time: Float, life: Float, presence: Float, dark: Boolean, ember: Color) {
    val (w, h) = size
    val foot = Offset(w * 0.5f, h * 0.905f)
    val flicker = 0.88f + 0.08f * sin(time * 7.3f) + 0.04f * sin(time * 13.1f)
    val power = (0.45f + 0.55f * level) * (0.45f + 0.55f * life)
    val reach = w * (0.75f + 0.05f * flicker)
    drawCircle(
        Brush.radialGradient(
            0f to ember.copy(alpha = 0.85f * power * flicker), 0.4f to ember.copy(alpha = 0.35f * power), 1f to ember.copy(alpha = 0f),
            center = foot, radius = reach
        ),
        radius = reach, center = foot
    )
    // Logs
    val log = (if (dark) Color(0xFF2A1A18) else Color(0xFF8A5A4A)).copy(alpha = presence)
    val half = w * 0.075f
    for (side in listOf(-1f, 1f)) {
        drawLine(log, Offset(foot.x - half * side, foot.y + h * 0.008f), Offset(foot.x + half * side, foot.y - h * 0.002f), h * 0.009f, StrokeCap.Round)
    }
    // Flames, from the outer orange to the hot heart
    // At night the flame is as bright as the text, so behind panels it has to step back further.
    val body = 0.9f * if (dark) presence * presence else presence
    val tall = h * 0.085f * power
    for ((share, color) in listOf(1f to Color(0xFFFF7A2F), 0.66f to Color(0xFFFFB347), 0.36f to Color(0xFFFFE9A8))) {
        val top = tall * share * (0.9f + 0.12f * sin(time * 6.1f + share * 9f))
        val wide = w * 0.055f * share
        val sway = w * 0.012f * sin(time * 3.7f + share * 5f)
        drawPath(
            Path().apply {
                moveTo(foot.x - wide, foot.y - h * 0.004f)
                cubicTo(foot.x - wide * 1.2f, foot.y - top * 0.45f, foot.x - wide * 0.1f + sway, foot.y - top * 0.55f, foot.x + sway, foot.y - top)
                cubicTo(foot.x + wide * 0.3f + sway, foot.y - top * 0.6f, foot.x + wide * 1.3f, foot.y - top * 0.4f, foot.x + wide, foot.y - h * 0.004f)
                close()
            },
            color.copy(alpha = body)
        )
    }
    if (life == 0f) return
    val random = Random(9)
    val spark = if (dark) Color(0xFFFFB066) else Color(0xFFE8622A)
    repeat((14 + 34 * level).roundToInt()) {
        val age = (random.nextFloat() + time * (0.07f + 0.09f * random.nextFloat())) % 1f
        val drift = (random.nextFloat() - 0.5f) * w * 0.85f * age
        val wobble = w * 0.02f * sin(time * 1.6f + it * 1.9f)
        drawCircle(
            color = spark.copy(alpha = 0.9f * (1f - age) * life * presence),
            radius = (1.1f + 1.7f * random.nextFloat()).dp.toPx() * (1f - 0.5f * age),
            center = Offset(foot.x + drift + wobble, foot.y - tall * 0.5f - h * 0.68f * age)
        )
    }
}

private fun DrawScope.drawBirds(level: Float, time: Float, life: Float, dark: Boolean) {
    val random = Random(3)
    val color = (if (dark) Color(0xFFE9F0DC) else Color(0xFF3B5A45)).copy(alpha = 0.55f * life)
    repeat((3 + 5 * level).roundToInt()) {
        val span = size.width * (0.016f + 0.018f * random.nextFloat())
        val x = ((random.nextFloat() + time * (0.012f + 0.014f * random.nextFloat())) % 1.2f - 0.1f) * size.width
        val y = size.height * (0.10f + 0.24f * random.nextFloat()) + span * 0.8f * sin(time * 0.6f + it)
        // Beats its wings for a while, then glides
        val beating = sin(time * 0.5f + it * 2.1f) > -0.2f
        val wing = if (beating) sin(time * 8f + it * 1.7f) else 0.35f
        drawPath(
            Path().apply {
                moveTo(x - span, y - span * 0.55f * wing)
                quadraticTo(x - span * 0.45f, y - span * (0.35f + 0.25f * wing), x, y)
                quadraticTo(x + span * 0.45f, y - span * (0.35f + 0.25f * wing), x + span, y - span * 0.55f * wing)
            },
            color,
            style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawStars(time: Float, dark: Boolean) {
    val random = Random(17)
    repeat(80) {
        val x = random.nextFloat() * size.width
        val y = random.nextFloat() * size.height * 0.42f
        val big = random.nextFloat()
        val twinkle = 0.65f + 0.35f * sin(time * (0.6f + 1.2f * random.nextFloat()) + it)
        drawCircle(
            Color.White.copy(alpha = (if (dark) 0.75f else 0.95f) * twinkle * (0.35f + 0.65f * big)),
            radius = (0.6f + 0.9f * big).dp.toPx(), center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawFireflies(level: Float, time: Float, life: Float, dark: Boolean) {
    val random = Random(23)
    val glow = if (dark) Color(0xFFFFE27A) else Color(0xFFFFD84D)
    repeat((8 + 18 * level).roundToInt()) {
        val a = random.nextFloat() * TURN
        val pace = 0.10f + 0.16f * random.nextFloat()
        val x = size.width * (random.nextFloat() + 0.09f * sin(time * pace + a))
        val y = size.height * (0.46f + 0.48f * random.nextFloat() + 0.03f * cos(time * pace * 1.6f + a))
        val pulse = (0.5f + 0.5f * sin(time * (0.8f + random.nextFloat()) + a)).let { it * it } * life
        val radius = (5f + 5f * random.nextFloat()).dp.toPx()
        drawCircle(
            Brush.radialGradient(listOf(glow.copy(alpha = 0.7f * pulse), glow.copy(alpha = 0f)), Offset(x, y), radius),
            radius, Offset(x, y)
        )
        drawCircle(Color(0xFFFFF6C9).copy(alpha = pulse), 1.4.dp.toPx(), Offset(x, y))
    }
}

private fun DrawScope.drawMist(level: Float, time: Float, dark: Boolean) {
    val random = Random(29)
    repeat(6) {
        val wide = size.width * (0.7f + 0.5f * random.nextFloat())
        val high = size.height * (0.05f + 0.04f * random.nextFloat())
        val x = ((random.nextFloat() + time * (0.010f + 0.012f * random.nextFloat())) % 1f) * (size.width + wide * 2) - wide
        val y = size.height * (0.32f + 0.10f * it)
        val alpha = (if (dark) 0.10f else 0.60f) * level
        // A flat cloud: a round gradient, squeezed
        drawContext.canvas.save()
        drawContext.transform.translate(x, y)
        drawContext.transform.scale(1f, high / wide, Offset.Zero)
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = alpha), Color.Transparent), Offset.Zero, wide),
            wide, Offset.Zero
        )
        drawContext.canvas.restore()
    }
}
