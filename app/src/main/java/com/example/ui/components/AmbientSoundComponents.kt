package com.example.ui.components

import com.example.ui.theme.soft
import com.example.ui.theme.BlockShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AmbientMix
import com.example.data.model.AmbientPreset
import com.example.data.model.AmbientSoundType
import kotlin.math.roundToInt

/** Everything the soundscape UI can ask for. */
class AmbientActions(
    val onToggleSound: (AmbientSoundType) -> Unit = {},
    val onSoundLevelChange: (AmbientSoundType, Float) -> Unit = { _, _ -> },
    val onMixChange: (AmbientMix) -> Unit = {},
    val onTogglePlay: () -> Unit = {},
    val onVolumeChange: (Float) -> Unit = {}
)

fun getAmbientIcon(type: AmbientSoundType): ImageVector = when (type) {
    AmbientSoundType.RAIN -> Icons.Default.WaterDrop
    AmbientSoundType.THUNDER -> Icons.Default.Thunderstorm
    AmbientSoundType.FIRE -> Icons.Default.LocalFireDepartment
    AmbientSoundType.FOREST -> Icons.Default.Park
    AmbientSoundType.STREAM -> Icons.Default.Water
    AmbientSoundType.BEACH -> Icons.Default.Waves
    AmbientSoundType.NIGHT -> Icons.Default.Bedtime
    AmbientSoundType.WHITE_NOISE -> Icons.Default.GraphicEq
}

fun getAmbientAccentColor(type: AmbientSoundType): Color = when (type) {
    AmbientSoundType.RAIN -> Color(0xFF0288D1)
    AmbientSoundType.THUNDER -> Color(0xFF546E7A)
    AmbientSoundType.FIRE -> Color(0xFFF4511E)
    AmbientSoundType.FOREST -> Color(0xFF43A047)
    AmbientSoundType.STREAM -> Color(0xFF00897B)
    AmbientSoundType.BEACH -> Color(0xFF00ACC1)
    AmbientSoundType.NIGHT -> Color(0xFF7E57C2)
    AmbientSoundType.WHITE_NOISE -> Color(0xFF8D6E63)
}

/**
 * Animated sound wave equalizer visualizer bars.
 */
@Composable
fun SoundWaveVisualizer(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sound_wave")

    val h1 by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(330, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h3"
    )
    val h4 by transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h4"
    )

    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val heights = listOf(h1, h2, h3, h4)
        heights.forEach { factor ->
            val effectiveFactor = if (isPlaying) factor else 0.25f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp * effectiveFactor)
                    .background(color, shape = RoundedCornerShape(2.dp))
            )
        }
    }
}

/**
 * The mixer itself: ready-made mixes, a chip per sound (tap several to layer them), and a
 * volume slider for each active sound plus the whole mix.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundMixer(
    mix: AmbientMix,
    volume: Float,
    actions: AmbientActions,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MixerLabel("Tap sounds to mix them")
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AmbientSoundType.entries.forEach { sound ->
                MixerChip(
                    text = sound.displayName,
                    icon = getAmbientIcon(sound),
                    accent = getAmbientAccentColor(sound),
                    selected = sound in mix,
                    modifier = Modifier
                        .toggleable(
                            value = sound in mix,
                            role = Role.Checkbox,
                            onValueChange = { actions.onToggleSound(sound) }
                        )
                        .testTag("ambient_chip_${sound.name.lowercase()}")
                )
            }
        }

        MixerLabel("Or start from a ready-made mix")
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AmbientPreset.entries.forEach { preset ->
                MixerChip(
                    text = preset.displayName,
                    icon = null,
                    accent = MaterialTheme.colorScheme.primary,
                    selected = mix.levels.keys == preset.mix.levels.keys,
                    modifier = Modifier
                        .clickable(role = Role.Button) { actions.onMixChange(preset.mix) }
                        .testTag("ambient_preset_${preset.name.lowercase()}")
                )
            }
        }

        if (!mix.isEmpty) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MixerLabel("Volume")
                TextButton(
                    onClick = { actions.onMixChange(AmbientMix()) },
                    modifier = Modifier.testTag("ambient_clear_button")
                ) { Text("Clear mix") }
            }
            mix.sounds.forEach { sound ->
                LevelRow(
                    label = sound.displayName,
                    icon = getAmbientIcon(sound),
                    accent = getAmbientAccentColor(sound),
                    level = mix.levels.getValue(sound),
                    minimum = 0.05f,
                    onLevelChange = { actions.onSoundLevelChange(sound, it) },
                    testTag = "ambient_level_${sound.name.lowercase()}"
                )
            }
            LevelRow(
                label = "Everything",
                icon = if (volume <= 0.05f) Icons.AutoMirrored.Filled.VolumeMute else Icons.AutoMirrored.Filled.VolumeUp,
                accent = MaterialTheme.colorScheme.primary,
                level = volume,
                minimum = 0f,
                onLevelChange = actions.onVolumeChange,
                testTag = "ambient_volume_slider"
            )
        }
    }
}

@Composable
private fun MixerLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** [modifier] carries the click behaviour, so it is applied after clipping to the chip shape. */
@Composable
private fun MixerChip(
    text: String,
    icon: ImageVector?,
    accent: Color,
    selected: Boolean,
    modifier: Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val background = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.soft.inner
    val border = if (selected) accent else Color.Transparent
    Row(
        modifier = Modifier
            .clip(shape)
            .background(background)
            .border(if (selected) 1.5.dp else 1.dp, border, shape)
            .then(modifier)
            .heightIn(min = 44.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LevelRow(
    label: String,
    icon: ImageVector,
    accent: Color,
    level: Float,
    minimum: Float,
    onLevelChange: (Float) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(96.dp)
        )
        Slider(
            value = level,
            onValueChange = onLevelChange,
            valueRange = minimum..1f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MaterialTheme.soft.inner
            ),
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = "$label volume" }
                .testTag(testTag)
        )
        Text(
            text = "${(level * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Composable
private fun PlayPauseButton(isPlaying: Boolean, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(44.dp)
            .background(if (isPlaying) accent else MaterialTheme.soft.inner, CircleShape)
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (isPlaying) "Pause soundscape" else "Play soundscape",
            tint = if (isPlaying) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
    }
}

/** Compact soundscape bar on the Timer screen. Expands into the full [SoundMixer]. */
@Composable
fun AmbientSoundQuickBar(
    mix: AmbientMix,
    isPlaying: Boolean,
    volume: Float,
    actions: AmbientActions,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false
) {
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }
    val mainSound = mix.sounds.firstOrNull()
    val accent = mainSound?.let(::getAmbientAccentColor) ?: MaterialTheme.colorScheme.primary

    Card(
        shape = BlockShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.soft.sky),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ambient_sound_quick_bar")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { isExpanded = !isExpanded }
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                if (isPlaying) accent.copy(alpha = 0.18f) else MaterialTheme.soft.inner,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = mainSound?.let(::getAmbientIcon) ?: Icons.Default.Headphones,
                            contentDescription = null,
                            tint = if (isPlaying) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = mix.label(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (mix.levels.size) {
                                0 -> "Mix real nature sounds"
                                1 -> mix.sounds.first().description
                                else -> "${mix.levels.size} sounds mixed"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isPlaying) SoundWaveVisualizer(isPlaying = true, color = accent)
                }

                PlayPauseButton(
                    isPlaying = isPlaying,
                    accent = accent,
                    onClick = actions.onTogglePlay,
                    modifier = Modifier.testTag("ambient_quick_play_button")
                )
                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("ambient_expand_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Sound mixer",
                        tint = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SoundMixer(mix, volume, actions, Modifier.padding(top = 14.dp))
            }
        }
    }
}

/** Soundscape section of the Settings screen. */
@Composable
fun FullAmbientSoundSettingsSection(
    mix: AmbientMix,
    isPlaying: Boolean,
    volume: Float,
    onlyDuringFocus: Boolean,
    actions: AmbientActions,
    onOnlyDuringFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = BlockShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.soft.neutral),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ambient_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Background Focus Soundscapes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Real nature recordings, stored in the app and played offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PlayPauseButton(
                    isPlaying = isPlaying,
                    accent = mix.sounds.firstOrNull()?.let(::getAmbientAccentColor) ?: MaterialTheme.colorScheme.primary,
                    onClick = actions.onTogglePlay
                )
            }

            SoundMixer(mix, volume, actions)

            // Auto-pause during breaks toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Play Only During Focus",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Automatically pause ambient audio when taking a break",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = onlyDuringFocus,
                    onCheckedChange = onOnlyDuringFocusChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("switch_ambient_only_focus")
                )
            }
        }
    }
}
