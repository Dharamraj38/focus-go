package com.example.ui.scenery

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.soft
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * The landscape of the sounds you hear. The land itself is drawn once; only the weather and the
 * water move, and only while the sound plays.
 *
 * @param vivid full strength, for when there is nothing to read in front of it. Otherwise rain,
 *   flames and the like are half as strong, so that small text stays clear.
 */
@Composable
fun Naturescape(scenery: Scenery, playing: Boolean, vivid: Boolean, modifier: Modifier = Modifier) {
    val soft = MaterialTheme.soft
    val time = sceneTime(playing)
    // Calms down when the sound is paused instead of freezing drops in the air.
    val life = animateFloatAsState(if (playing) 1f else 0f, tween(1500), label = "scene_life")

    Box(modifier.fillMaxSize().clipToBounds().testTag("naturescape_${scenery.place.name.lowercase()}")) {
        Crossfade(scenery.place, animationSpec = tween(1500), label = "scene_place") { place ->
            val colors = remember(soft, place) { soft.placeColors(place) }
            Box(Modifier.fillMaxSize()) {
                Spacer(Modifier.fillMaxSize().graphicsLayer().drawWithCache {
                    val land = landOf(place, size)
                    onDrawBehind { drawLand(land, colors, soft.isDark) }
                })
                if (place == Place.SHORE || place == Place.CREEK) {
                    Canvas(Modifier.fillMaxSize().graphicsLayer()) {
                        if (place == Place.SHORE) drawSurf(colors, time.value, soft.isDark) else drawGlints(time.value, soft.isDark)
                    }
                }
            }
        }
        val ember = remember(soft, scenery.place) { soft.placeColors(scenery.place).ember }
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            drawEffects(scenery, time, life.value, if (vivid) 1f else 0.5f, soft.isDark, ember)
        }
    }
}

/**
 * Seconds that pass only while something moves, at about 30 frames per second to save battery.
 * Stands still when animations are switched off in the system settings.
 */
@Composable
private fun sceneTime(moving: Boolean): State<Float> {
    val time = remember { mutableFloatStateOf(START_SECONDS) }
    val context = LocalContext.current
    val animationsOn = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    LaunchedEffect(moving, animationsOn) {
        if (!moving || !animationsOn) return@LaunchedEffect
        var last = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                if (last == 0L) last = now
                val passed = now - last
                if (passed >= FRAME_NANOS) {
                    // After a pause (app in the background) the scene goes on where it was.
                    time.floatValue += (passed / 1e9f).coerceAtMost(0.1f)
                    last = now
                }
            }
        }
    }
    return time
}

private const val START_SECONDS = 8f
private const val FRAME_NANOS = 30_000_000L

/** Shapes of a landscape for one screen size. */
private class Land(val far: Path, val mid: Path, val near: Path, val water: Path?, val rays: List<Path> = emptyList())

private fun landOf(place: Place, size: Size): Land {
    val w = size.width
    val h = size.height
    return when (place) {
        Place.HILLS -> Land(
            far = ridge(size, 0.40f, 0.035f, 1),
            mid = ridge(size, 0.54f, 0.045f, 2),
            near = ridge(size, 0.74f, 0.04f, 3),
            water = null
        )
        Place.VALLEY -> Land(
            far = ridge(size, 0.33f, 0.05f, 11),
            mid = ridge(size, 0.45f, 0.04f, 12).withPines(size, 0.45f, 0.04f, 12, 26, 0.045f),
            near = ridge(size, 0.70f, 0.03f, 13).withPines(size, 0.70f, 0.03f, 13, 15, 0.11f),
            water = null
        )
        Place.MOUNTAINS -> Land(
            far = peaks(size, 0.37f, 0.15f, 21),
            mid = peaks(size, 0.52f, 0.13f, 22),
            near = ridge(size, 0.76f, 0.03f, 23).withPines(size, 0.76f, 0.03f, 23, 20, 0.07f),
            water = null
        )
        Place.CLEARING -> Land(
            far = ridge(size, 0.42f, 0.02f, 31).withPines(size, 0.42f, 0.02f, 31, 24, 0.09f),
            mid = ridge(size, 0.60f, 0.02f, 32).withPines(size, 0.60f, 0.02f, 32, 13, 0.19f) { it < 0.36f || it > 0.68f },
            near = ridge(size, 0.86f, 0.015f, 33),
            water = null
        )
        Place.WOODLAND -> Land(
            far = ridge(size, 0.42f, 0.03f, 41).withCrowns(size, 0.42f, 0.03f, 41, 14, 0.06f),
            mid = ridge(size, 0.60f, 0.03f, 42).withCrowns(size, 0.60f, 0.03f, 42, 7, 0.10f),
            near = ridge(size, 0.84f, 0.02f, 43).withPines(size, 0.84f, 0.02f, 43, 9, 0.12f),
            water = null,
            rays = (0 until 4).map { i ->
                Path().apply {
                    val x = w * (0.18f + i * 0.21f)
                    moveTo(x, 0f); lineTo(x + w * 0.07f, 0f)
                    lineTo(x + w * 0.02f, h * 0.62f); lineTo(x - w * 0.20f, h * 0.62f)
                    close()
                }
            }
        )
        Place.CREEK -> Land(
            far = ridge(size, 0.36f, 0.05f, 51),
            mid = ridge(size, 0.45f, 0.025f, 52).withCrowns(size, 0.45f, 0.025f, 52, 9, 0.03f),
            near = ridge(size, 0.52f, 0.008f, 53),
            water = creek(size)
        )
        Place.SHORE -> Land(
            far = ridge(size, 0.385f, 0.03f, 61),
            mid = Path().apply { addRect(Rect(0f, h * SEA_TOP, w, h)) },
            near = Path(), // The beach moves with the waves
            water = null
        )
        Place.MEADOW -> Land(
            far = ridge(size, 0.44f, 0.05f, 71),
            mid = ridge(size, 0.60f, 0.03f, 72).withPines(size, 0.60f, 0.03f, 72, 9, 0.05f),
            near = ridge(size, 0.84f, 0.02f, 73).withGrass(size, 0.84f, 0.02f, 73),
            water = null
        )
        Place.DUNES -> Land(
            far = dune(size, 0.40f, 0.05f, 0.62f),
            mid = dune(size, 0.54f, 0.07f, 0.28f),
            near = dune(size, 0.76f, 0.07f, 0.74f),
            water = null
        )
    }
}

private fun DrawScope.drawLand(land: Land, colors: PlaceColors, dark: Boolean) {
    // Each layer dissolves into haze at its foot, so the next one stands out against it.
    fun layer(path: Path, color: Color, depth: Float) {
        val crest = path.getBounds().top
        val foot = lerp(color, colors.haze, 0.8f)
        drawPath(path, Brush.verticalGradient(0f to color, 0.3f to color, 1f to foot, startY = crest, endY = crest + size.height * depth))
    }
    land.rays.forEach {
        drawPath(it, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.05f else 0.20f), Color.Transparent), endY = size.height * 0.6f))
    }
    layer(land.far, colors.far, 0.32f)
    layer(land.mid, colors.mid, 0.45f)
    if (!land.near.isEmpty) layer(land.near, colors.near, 0.8f)
    land.water?.let {
        drawPath(it, Brush.verticalGradient(listOf(lerp(colors.water, colors.haze, 0.5f), colors.water), startY = size.height * 0.5f, endY = size.height))
    }
}

// Shapes. [y] and heights are shares of the screen height; the seed makes a ridge repeatable.

private fun ridgeAt(x: Float, y: Float, height: Float, seed: Int): Float {
    val a = seed * 1.7f
    return y - height * (0.6f * sin(x * 4.1f + a) + 0.3f * sin(x * 9.3f + a * 2.3f) + 0.1f * sin(x * 21f + a * 3.1f))
}

private fun ridge(size: Size, y: Float, height: Float, seed: Int) = Path().apply {
    moveTo(0f, size.height)
    for (i in 0..60) {
        val x = i / 60f
        lineTo(x * size.width, ridgeAt(x, y, height, seed) * size.height)
    }
    lineTo(size.width, size.height)
    close()
}

private fun peaks(size: Size, y: Float, height: Float, seed: Int) = Path().apply {
    val random = Random(seed)
    var points = listOf(0f, 0.55f, 0.2f, 1f, 0.35f, 0.75f, 0.1f).map { it + random.nextFloat() * 0.2f }
    var rough = 0.16f
    repeat(4) {
        points = points.zipWithNext { a, b -> listOf(a, (a + b) / 2 + (random.nextFloat() - 0.5f) * rough) }.flatten() + points.last()
        rough *= 0.55f
    }
    moveTo(0f, size.height)
    points.forEachIndexed { i, p -> lineTo(size.width * i / (points.size - 1), size.height * (y - height * (p - 0.35f))) }
    lineTo(size.width, size.height)
    close()
}

/** One long slope with a sharp crest at [crest]. */
private fun dune(size: Size, y: Float, height: Float, crest: Float) = Path().apply {
    val (w, h) = size
    moveTo(0f, h)
    lineTo(0f, h * (y + height * 0.6f))
    cubicTo(w * crest * 0.4f, h * (y + height * 0.7f), w * crest * 0.7f, h * (y - height * 0.7f), w * crest, h * (y - height))
    cubicTo(w * (crest + (1 - crest) * 0.25f), h * (y - height * 0.1f), w * (crest + (1 - crest) * 0.6f), h * (y + height * 0.5f), w, h * (y + height * 0.2f))
    lineTo(w, h)
    close()
}

private fun Path.withPines(
    size: Size, y: Float, height: Float, seed: Int, count: Int, tall: Float, where: (Float) -> Boolean = { true }
): Path = apply {
    val random = Random(seed)
    for (i in 0 until count) {
        val x = (i + random.nextFloat() * 0.9f) / count
        val treeHeight = size.height * tall * (0.55f + random.nextFloat() * 0.45f)
        if (!where(x)) continue
        val foot = (ridgeAt(x, y, height, seed) + 0.012f) * size.height
        val center = x * size.width
        // Four tiers of branches, narrower towards the top
        for (tier in 0 until 4) {
            val top = foot - treeHeight * (0.40f + tier * 0.20f)
            val half = treeHeight * (0.21f - tier * 0.042f)
            moveTo(center, top)
            lineTo(center + half, top + treeHeight * 0.36f)
            lineTo(center - half, top + treeHeight * 0.36f)
            close()
        }
        addRect(Rect(center - treeHeight * 0.02f, foot - treeHeight * 0.1f, center + treeHeight * 0.02f, foot), Path.Direction.Clockwise)
    }
}

/** Round treetops of a leafy wood. */
private fun Path.withCrowns(size: Size, y: Float, height: Float, seed: Int, count: Int, tall: Float): Path = apply {
    val random = Random(seed)
    for (i in 0 until count) {
        val x = (i + random.nextFloat()) / count
        val radius = size.height * tall * (0.45f + random.nextFloat() * 0.35f)
        val foot = ridgeAt(x, y, height, seed) * size.height + radius * 0.35f
        for ((dx, dy, share) in CROWN) {
            addOval(Rect(Offset(x * size.width + dx * radius, foot - dy * radius), radius * share), Path.Direction.Clockwise)
        }
    }
}

private val CROWN = listOf(Triple(0f, 1f, 0.8f), Triple(-0.6f, 0.5f, 0.65f), Triple(0.6f, 0.55f, 0.62f))

private fun Path.withGrass(size: Size, y: Float, height: Float, seed: Int): Path = apply {
    val random = Random(seed)
    repeat(110) {
        val x = random.nextFloat()
        val foot = (ridgeAt(x, y, height, seed) + 0.01f) * size.height
        val blade = size.height * (0.02f + random.nextFloat() * 0.045f)
        val lean = (random.nextFloat() - 0.5f) * blade * 0.7f
        val left = x * size.width
        moveTo(left, foot)
        quadraticTo(left, foot - blade * 0.6f, left + lean, foot - blade)
        quadraticTo(left + blade * 0.09f, foot - blade * 0.5f, left + blade * 0.09f, foot)
        close()
    }
}

private fun creekY(s: Float) = 0.515f + 0.52f * s.pow(1.3f)
private fun creekX(s: Float) = 0.56f + 0.17f * sin(s * 6.2f + 0.4f) * (0.3f + s)
private fun creekHalf(s: Float) = 0.012f + 0.21f * s.pow(1.5f)

private fun creek(size: Size) = Path().apply {
    val steps = (0..40).map { it / 40f }
    steps.forEachIndexed { i, s ->
        val x = (creekX(s) - creekHalf(s)) * size.width
        if (i == 0) moveTo(x, creekY(s) * size.height) else lineTo(x, creekY(s) * size.height)
    }
    steps.reversed().forEach { s -> lineTo((creekX(s) + creekHalf(s)) * size.width, creekY(s) * size.height) }
    close()
}

/** Light on the water, carried downstream. */
private fun DrawScope.drawGlints(time: Float, dark: Boolean) {
    val random = Random(5)
    repeat(34) {
        val s = (random.nextFloat() + time * (0.035f + random.nextFloat() * 0.03f)) % 1f
        val side = (random.nextFloat() - 0.5f) * 1.5f
        val long = size.width * (0.012f + 0.09f * s) * (0.5f + random.nextFloat() * 0.5f)
        val x = (creekX(s) + creekHalf(s) * side) * size.width
        val y = creekY(s) * size.height
        drawLine(
            color = Color.White.copy(alpha = (if (dark) 0.35f else 0.75f) * sin(s * PI.toFloat())),
            start = Offset(x - long / 2, y),
            end = Offset(x + long / 2, y),
            strokeWidth = size.width * (0.002f + 0.006f * s),
            cap = StrokeCap.Round
        )
    }
}

private const val SEA_TOP = 0.40f
private const val BEACH_TOP = 0.80f

/** Waves roll in from the horizon, run up the beach and draw back. */
private fun DrawScope.drawSurf(colors: PlaceColors, time: Float, dark: Boolean) {
    val (w, h) = size
    fun line(y: Float, swell: Float, shift: Float) = Path().apply {
        for (i in 0..32) {
            val x = i / 32f
            val at = y + swell * (sin(x * 7f + shift) + 0.5f * sin(x * 15f - shift * 1.4f))
            if (i == 0) moveTo(0f, at) else lineTo(x * w, at)
        }
    }
    // Foam breaks up along the wave instead of drawing a line from edge to edge.
    fun brokenFoam(i: Int, p: Float): Brush {
        val foam = Color.White.copy(alpha = (if (dark) 0.35f else 0.85f) * sin(p * PI.toFloat()))
        val gap = 0.5f + 0.32f * sin(i * 2.4f + time * 0.12f)
        return Brush.horizontalGradient(
            0f to foam.copy(alpha = foam.alpha * 0.3f), gap * 0.55f to foam, gap to Color.White.copy(alpha = 0f),
            gap + (1f - gap) * 0.55f to foam, 1f to foam.copy(alpha = foam.alpha * 0.2f)
        )
    }
    for (i in 0 until 8) {
        val p = (i / 8f + time * 0.025f) % 1f
        val y = h * (SEA_TOP + (BEACH_TOP - SEA_TOP) * p.pow(1.6f))
        drawPath(
            line(y, h * 0.004f * (0.2f + p), time * 0.5f + i * 2f),
            brush = brokenFoam(i, p),
            style = Stroke(h * (0.0012f + 0.004f * p))
        )
    }
    val reach = h * (BEACH_TOP + 0.012f * sin(time * 0.7f))
    fun beach(y: Float) = line(y, h * 0.007f, 1.3f + time * 0.06f).apply { lineTo(w, h); lineTo(0f, h); close() }
    drawPath(beach(reach - h * 0.012f), Color.White.copy(alpha = if (dark) 0.25f else 0.7f))
    drawPath(beach(reach), Brush.verticalGradient(listOf(colors.near, lerp(colors.near, colors.haze, 0.4f)), startY = reach, endY = h))
}
