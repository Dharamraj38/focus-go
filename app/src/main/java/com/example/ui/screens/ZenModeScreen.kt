package com.example.ui.screens

import com.example.ui.theme.softColors
import com.example.ui.theme.TABULAR_DIGITS
import com.example.ui.theme.ScallopShape
import com.example.ui.theme.Outfit
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.model.SessionType
import com.example.ui.theme.readableOn
import com.example.ui.viewmodel.PomodoroUiState
import com.example.ui.viewmodel.TimerStatus
import java.util.Locale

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

    // Zen mode is always dark, so it uses the dark palette in light mode too.
    val accent = softColors(state.selectedPalette, dark = true).strong(state.currentPhase)
    val isRunning = state.timerStatus == TimerStatus.RUNNING
    val progress = if (state.totalPhaseDurationSeconds > 0) {
        1f - state.remainingSeconds.toFloat() / state.totalPhaseDurationSeconds
    } else 0f

    val breath = rememberInfiniteTransition(label = "zen_breath")
    val glow by breath.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "zen_glow"
    )
    val line = remember(state.currentPhase, state.completedCyclesInRound) {
        ZEN_LINES[(state.completedCyclesInRound + state.currentPhase.ordinal) % ZEN_LINES.size]
    }
    val minutes = state.remainingSeconds / 60
    val seconds = state.remainingSeconds % 60

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF16141F))
            .testTag("zen_mode_screen"),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onExit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(20.dp)
                .testTag("zen_exit_button")
        ) {
            Icon(Icons.Default.FullscreenExit, contentDescription = "Exit Zen mode", tint = Color.White.copy(alpha = 0.6f))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .alpha(if (isRunning) glow else 0.3f)
                    .background(accent, CircleShape)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = state.currentPhase.shortLabel,
                color = accent,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds),
                color = Color.White,
                fontSize = 88.sp,
                maxLines = 1,
                softWrap = false,
                fontWeight = FontWeight.Medium,
                fontFamily = Outfit,
                style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = TABULAR_DIGITS),
                modifier = Modifier.testTag("zen_countdown_text")
            )
            if (state.currentPhase == SessionType.FOCUS && state.taskNote.isNotBlank()) {
                Text(
                    text = state.taskNote,
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = if (state.timerStatus == TimerStatus.PAUSED) "Paused" else line,
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = accent,
                trackColor = Color.White.copy(alpha = 0.14f),
                strokeCap = StrokeCap.Round,
                gapSize = (-8).dp,
                drawStopIndicator = {},
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(8.dp)
            )
            Spacer(modifier = Modifier.height(40.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Spacer(modifier = Modifier.width(48.dp))
                FilledIconButton(
                    onClick = onToggleStartPause,
                    shape = remember { ScallopShape() },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent, contentColor = readableOn(accent)),
                    modifier = Modifier.size(88.dp).testTag("zen_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isRunning) "Pause" else "Start",
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = onSkip, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Skip", tint = Color.White.copy(alpha = 0.6f))
                }
            }
        }
    }
}
