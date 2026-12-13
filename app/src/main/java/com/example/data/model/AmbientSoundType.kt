package com.example.data.model

/**
 * Sounds that can be layered in the soundscape mixer.
 *
 * Entry names are stored in user settings and backups: do not rename them.
 */
enum class AmbientSoundType(
    val displayName: String,
    val description: String
) {
    RAIN("Rainfall", "Steady rain with drops on leaves"),
    THUNDER("Thunderstorm", "Rolling thunder over rain"),
    FIRE("Campfire", "Crackling wood fire"),
    FOREST("Forest Birds", "Songbirds in a quiet wood"),
    STREAM("Stream", "Small creek over stones"),
    BEACH("Ocean Waves", "Waves breaking on the shore"),
    NIGHT("Night Crickets", "Crickets chirping after dark"),
    WHITE_NOISE("Brown Noise", "Deep, even rumble to mask distractions")
}
