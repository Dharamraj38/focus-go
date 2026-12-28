package com.example.ui.scenery

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.data.model.AmbientMix
import com.example.data.model.AmbientSoundType
import com.example.data.model.SessionType
import com.example.ui.theme.SoftColors
import com.example.ui.theme.dayLight
import com.example.ui.theme.nightLight

/** The landscape behind the app: where the sounds come from. */
enum class Place { HILLS, VALLEY, MOUNTAINS, CLEARING, WOODLAND, CREEK, SHORE, MEADOW, DUNES }

/**
 * A place, and what moves in it. Every sound of the mix brings its own effect, from 0 (absent)
 * to 1 (as strong as its volume slider goes).
 */
@Immutable
data class Scenery(
    val place: Place = Place.HILLS,
    val rain: Float = 0f,
    val storm: Float = 0f,
    val fire: Float = 0f,
    val birds: Float = 0f,
    val fireflies: Float = 0f,
    val mist: Float = 0f
) {
    companion object {
        /** Rain, fire and noise can be anywhere, so the loudest of these sounds picks the place. */
        private val PLACES = mapOf(
            AmbientSoundType.FOREST to Place.WOODLAND,
            AmbientSoundType.STREAM to Place.CREEK,
            AmbientSoundType.BEACH to Place.SHORE,
            AmbientSoundType.NIGHT to Place.MEADOW
        )

        fun of(mix: AmbientMix): Scenery {
            fun level(sound: AmbientSoundType) = mix.levels[sound] ?: 0f
            val loudest = PLACES.keys.filter { it in mix }.maxByOrNull(::level)
            return Scenery(
                place = when {
                    loudest != null -> PLACES.getValue(loudest)
                    AmbientSoundType.FIRE in mix -> Place.CLEARING
                    AmbientSoundType.THUNDER in mix -> Place.MOUNTAINS
                    AmbientSoundType.RAIN in mix -> Place.VALLEY
                    AmbientSoundType.WHITE_NOISE in mix -> Place.DUNES
                    else -> Place.HILLS
                },
                rain = maxOf(level(AmbientSoundType.RAIN), level(AmbientSoundType.THUNDER)),
                storm = level(AmbientSoundType.THUNDER),
                fire = level(AmbientSoundType.FIRE),
                birds = level(AmbientSoundType.FOREST),
                fireflies = level(AmbientSoundType.NIGHT),
                mist = level(AmbientSoundType.WHITE_NOISE)
            )
        }
    }
}

/** Colors of one landscape, from the horizon to your feet. */
@Immutable
data class PlaceColors(val far: Color, val mid: Color, val near: Color, val water: Color, val ember: Color, val haze: Color) {
    val all: List<Color> get() = listOf(far, mid, near, water, ember, haze)
}

/** Natural hues of a place: far, mid, near, water. How light they get is decided by [placeColors]. */
private fun hues(place: Place, soft: SoftColors): List<Color> = when (place) {
    Place.HILLS -> listOf(soft.shade, soft.shade, soft.shade, soft.shade)
    Place.VALLEY -> listOf(Color(0xFF7FA3B8), Color(0xFF5E8D9C), Color(0xFF47796F), Color(0xFF5E8D9C))
    Place.MOUNTAINS -> listOf(Color(0xFF8C8FC0), Color(0xFF6F74AC), Color(0xFF555C94), Color(0xFF6F74AC))
    Place.CLEARING -> listOf(Color(0xFFD98E6A), Color(0xFFB5705A), Color(0xFF8E5A5E), Color(0xFFB5705A))
    Place.WOODLAND -> listOf(Color(0xFFA9C77A), Color(0xFF75AC69), Color(0xFF4C8F5C), Color(0xFF75AC69))
    Place.CREEK -> listOf(Color(0xFF8DBFA8), Color(0xFF79B577), Color(0xFF5BA262), Color(0xFF4FAED6))
    Place.SHORE -> listOf(Color(0xFF86B4D2), Color(0xFF4AA3CC), Color(0xFFDDB876), Color(0xFF3B9CC4))
    Place.MEADOW -> listOf(Color(0xFF8E86D6), Color(0xFF6E69C4), Color(0xFF4F55A6), Color(0xFF6E69C4))
    Place.DUNES -> listOf(Color(0xFFD8B486), Color(0xFFC69A66), Color(0xFFB08152), Color(0xFFC69A66))
}

/** The light in the sky over a place. Null keeps the light of the phase. */
private fun sky(place: Place): Color? = when (place) {
    Place.HILLS -> null
    Place.VALLEY -> Color(0xFF8FB2CC)
    Place.MOUNTAINS -> Color(0xFF9A94CE)
    Place.CLEARING -> Color(0xFFFF9A5C)
    Place.WOODLAND -> Color(0xFFDDD873)
    Place.CREEK -> Color(0xFF8FD6E6)
    Place.SHORE -> Color(0xFF7FCBEF)
    Place.MEADOW -> Color(0xFF8D84E8)
    Place.DUNES -> Color(0xFFE9BE82)
}

/** The sky of a place, still tinted by the light of the phase you are in. */
fun SoftColors.lightOver(place: Place, phase: SessionType): Color {
    val sky = sky(place) ?: return light(phase)
    val mixed = lerp(light(phase), sky, 0.86f)
    return if (isDark) nightLight(mixed) else dayLight(mixed)
}

/** Same hue, given lightness. */
private fun Color.withLuminance(target: Float): Color {
    val end = if (luminance() < target) Color.White else Color.Black
    return (0..100).map { lerp(this, end, it / 100f) }
        .first { if (end == Color.White) it.luminance() >= target else it.luminance() <= target }
}

/**
 * Text lies on the landscape, so the land may never get darker (by day) or brighter (by night)
 * than the background that the text colors are made for. Within that limit, distance decides:
 * what is far away fades into the sky.
 */
fun SoftColors.placeColors(place: Place): PlaceColors {
    val (far, mid, near, water) = hues(place, this)
    val limits = SessionType.entries.map { lerp(base, light(it), wash) } + lerp(base, shade, shadow)
    val ember = Color(0xFFFF8A3D)
    return if (isDark) {
        val limit = limits.maxOf { it.luminance() }
        PlaceColors(
            far = far.withLuminance(limit * 0.90f),
            mid = mid.withLuminance(limit * 0.50f),
            near = near.withLuminance(limit * 0.20f),
            water = water.withLuminance(limit),
            ember = ember.withLuminance(limit),
            haze = lerp(base, near.withLuminance(limit * 0.20f), 0.5f)
        )
    } else {
        val limit = limits.minOf { it.luminance() } + 0.02f
        val room = 0.86f - limit
        PlaceColors(
            far = far.withLuminance(limit + room * 0.42f),
            mid = mid.withLuminance(limit + room * 0.20f),
            near = near.withLuminance(limit),
            water = water.withLuminance(limit + room * 0.40f),
            ember = ember.withLuminance(limit),
            haze = far.withLuminance(0.86f)
        )
    }
}
