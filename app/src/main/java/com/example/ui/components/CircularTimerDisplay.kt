package com.example.ui.components

import com.example.ui.theme.soft
import com.example.ui.theme.TABULAR_DIGITS
import com.example.ui.theme.ScallopShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.SessionType
import com.example.ui.viewmodel.TimerStatus
import java.util.Locale

@Composable
fun CircularTimerDisplay(
    remainingSeconds: Int,
    totalSeconds: Int,
    currentPhase: SessionType,
    timerStatus: TimerStatus,
    completedCycles: Int,
    targetCycles: Int,
    modifier: Modifier = Modifier,
    timerSize: Dp = 270.dp
) {
    val progress = if (totalSeconds > 0) {
        (remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "timer_progress"
    )

    // Breathing pulse effect while running
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_transition")
    val pulseScale by if (timerStatus == TimerStatus.RUNNING) {
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.025f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
    } else {
        animateFloatAsState(targetValue = 1.0f, label = "idle_scale")
    }

    val soft = MaterialTheme.soft
    val blockColor by animateColorAsState(soft.block(currentPhase), tween(400), label = "dial_block")
    val arcColor = soft.strong(currentPhase)
    val trackColor = soft.inner

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

    Box(
        modifier = modifier
            .size(timerSize)
            .scale(pulseScale)
            .background(blockColor, remember { ScallopShape() })
            .testTag("circular_timer_container"),
        contentAlignment = Alignment.Center
    ) {
        // Ring showing the time that is left
        Canvas(modifier = Modifier.fillMaxSize().padding(timerSize * 0.125f)) {
            val strokeWidth = timerSize.toPx() * 0.05f
            val radius = (size.minDimension - strokeWidth) / 2f
            drawCircle(color = trackColor, radius = radius, style = Stroke(width = strokeWidth))
            val sweepAngle = animatedProgress * 360f
            if (sweepAngle > 0f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        // Center Content
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Status Tag
            Text(
                text = when (timerStatus) {
                    TimerStatus.RUNNING -> if (currentPhase == SessionType.FOCUS) "Focusing" else currentPhase.shortLabel
                    TimerStatus.PAUSED -> "Paused"
                    TimerStatus.IDLE -> "Ready"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.testTag("timer_state_label")
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Giant Countdown: sized to the dial, so enlarged system text cannot push it out of the ring
            val countdownSize = with(LocalDensity.current) { (timerSize * if (minutes >= 100) 0.165f else 0.205f).toSp() }
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = countdownSize,
                    lineHeight = countdownSize,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TABULAR_DIGITS
                ),
                maxLines = 1,
                softWrap = false,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("timer_countdown_text")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Round Cycle Progress Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("cycle_indicators_row")
            ) {
                for (i in 0 until targetCycles) {
                    val isDone = i < completedCycles
                    val isCurrent = i == completedCycles && currentPhase == SessionType.FOCUS
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 10.dp else 8.dp)
                            .background(
                                color = when {
                                    isDone -> arcColor
                                    isCurrent -> arcColor.copy(alpha = 0.5f)
                                    else -> soft.inner
                                },
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}
