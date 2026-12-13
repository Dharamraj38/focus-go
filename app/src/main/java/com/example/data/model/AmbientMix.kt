package com.example.data.model

import kotlin.math.roundToInt

/**
 * A soundscape: which sounds play together and how loud each one is (0..1).
 *
 * Stored as text such as `RAIN:80,FIRE:45` in [PomodoroConfig.ambientSound]. Versions before
 * the mixer stored a single name (`RAIN` or `NONE`), which still parses.
 */
data class AmbientMix(val levels: Map<AmbientSoundType, Float> = emptyMap()) {

    val isEmpty: Boolean get() = levels.isEmpty()

    /** Active sounds in display order. */
    val sounds: List<AmbientSoundType> get() = AmbientSoundType.entries.filter { it in levels }

    operator fun contains(type: AmbientSoundType): Boolean = type in levels

    fun toggle(type: AmbientSoundType): AmbientMix =
        if (type in levels) AmbientMix(levels - type) else withLevel(type, DEFAULT_LEVEL)

    fun withLevel(type: AmbientSoundType, level: Float): AmbientMix =
        AmbientMix(levels + (type to level.coerceIn(MIN_LEVEL, 1f)))

    fun label(): String = when (levels.size) {
        0 -> "Soundscapes"
        1, 2 -> sounds.joinToString(" + ") { it.displayName }
        else -> "${sounds.first().displayName} + ${levels.size - 1} more"
    }

    fun serialize(): String =
        if (isEmpty) NONE
        else sounds.joinToString(",") { "${it.name}:${(levels.getValue(it) * 100).roundToInt()}" }

    companion object {
        const val NONE = "NONE"
        const val DEFAULT_LEVEL = 0.7f
        private const val MIN_LEVEL = 0.05f

        fun parse(text: String): AmbientMix = text.split(',').fold(AmbientMix()) { mix, part ->
            val type = AmbientSoundType.entries.find { it.name == part.substringBefore(':').trim() }
            val percent = part.substringAfter(':', "").trim().toIntOrNull()
            when {
                type == null -> mix
                percent == null -> mix.withLevel(type, DEFAULT_LEVEL)
                else -> mix.withLevel(type, percent / 100f)
            }
        }
    }
}

/** Ready-made mixes offered as a starting point. */
enum class AmbientPreset(val displayName: String, val mix: AmbientMix) {
    RAINY_CABIN(
        "Rainy cabin",
        AmbientMix(mapOf(AmbientSoundType.RAIN to 0.7f, AmbientSoundType.FIRE to 0.6f))
    ),
    STORMY_NIGHT(
        "Stormy night",
        AmbientMix(mapOf(AmbientSoundType.THUNDER to 0.8f, AmbientSoundType.WHITE_NOISE to 0.3f))
    ),
    FOREST_STREAM(
        "Forest stream",
        AmbientMix(mapOf(AmbientSoundType.FOREST to 0.6f, AmbientSoundType.STREAM to 0.6f))
    ),
    BEACH_CAMPFIRE(
        "Beach campfire",
        AmbientMix(mapOf(AmbientSoundType.BEACH to 0.7f, AmbientSoundType.FIRE to 0.55f))
    ),
    SUMMER_CAMP(
        "Summer camp",
        AmbientMix(
            mapOf(
                AmbientSoundType.NIGHT to 0.5f,
                AmbientSoundType.FIRE to 0.6f,
                AmbientSoundType.STREAM to 0.35f
            )
        )
    )
}
