package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.model.SessionType
import com.example.ui.components.TimerHero
import com.example.ui.components.elapsedShare
import com.example.ui.theme.AmbientBackdrop
import com.example.ui.theme.LocalSoftColors
import com.example.ui.theme.PillShape
import com.example.ui.theme.Space
import com.example.ui.theme.buildDarkColorScheme
import com.example.ui.theme.glass
import com.example.ui.theme.soft
import com.example.ui.theme.softColors
import com.example.ui.viewmodel.PomodoroUiState
import com.example.ui.viewmodel.TimerStatus

private val ZEN_LINES = listOf(
    "One thing at a time.",
    "Breathe in. Begin again.",
    "Small steps, steady progress.",
    "Let distractions pass like clouds.",
    "This moment is enough."
)

/**
 * Distraction-free fullscreen timer: system bars hidden, screen kept awake,
 * nothing on screen but the countdown and the essential controls.
 */
@Composable
fun ZenModeScreen(
    state: PomodoroUiState,
    onToggleStartPause: () -> Unit,
    onSkip: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)

    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = true
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            view.keepScreenOn = false
        }
    }

    val isRunning = state.timerStatus == TimerStatus.RUNNING
    val line = remember(state.currentPhase, state.completedCyclesInRound) {
        ZEN_LINES[(state.completedCyclesInRound + state.currentPhase.ordinal) % ZEN_LINES.size]
    }
    val heroHeight = (LocalConfiguration.current.screenHeightDp * 0.36f).dp.coerceIn(200.dp, 320.dp)

    // Zen mode is always dark, so it uses the dark palette in light mode too.
    CompositionLocalProvider(LocalSoftColors provides softColors(state.selectedPalette, dark = true)) {
        MaterialTheme(colorScheme = buildDarkColorScheme(state.selectedPalette), typography = MaterialTheme.typography) {
            AmbientBackdrop(
                phase = state.currentPhase,
                elapsed = elapsedShare(state.remainingSeconds, state.totalPhaseDurationSeconds),
                bright = isRunning,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("zen_mode_screen"),
                sounds = state.ambientMix,
                soundPlaying = state.isAmbientPlaying,
                vivid = true
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TimerHero(
                        remainingSeconds = state.remainingSeconds,
                        totalSeconds = state.totalPhaseDurationSeconds,
                        currentPhase = state.currentPhase,
                        timerStatus = state.timerStatus,
                        completedCycles = state.completedCyclesInRound,
                        targetCycles = state.config.longBreakInterval,
                        height = heroHeight,
                        countdownTag = "zen_countdown_text"
                    )
                    Spacer(modifier = Modifier.height(Space.x2))
                    Text(
                        text = if (state.currentPhase == SessionType.FOCUS && state.taskNote.isNotBlank()) state.taskNote else line,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = Space.x4)
                    )
                    Spacer(modifier = Modifier.height(Space.x4))
                    Row(
                        modifier = Modifier
                            .glass(PillShape)
                            .padding(Space.half),
                        horizontalArrangement = Arrangement.spacedBy(Space.x1)
                    ) {
                        ZenButton(Icons.Default.FullscreenExit, "Exit Zen mode", onExit, Modifier.testTag("zen_exit_button"))
                        FilledIconButton(
                            onClick = onToggleStartPause,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.soft.ink,
                                contentColor = MaterialTheme.soft.onInk
                            ),
                            modifier = Modifier.size(width = Space.x8, height = Space.x6).testTag("zen_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isRunning) "Pause" else "Start",
                                modifier = Modifier.size(Space.x3)
                            )
                        }
                        ZenButton(Icons.Default.SkipNext, "Skip", onSkip)
                    }
                }
            }
        }
    }
}

@Composable
private fun ZenButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.size(Space.x6)) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
    }
}
