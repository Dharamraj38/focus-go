package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.data.model.SessionType
import com.example.ui.theme.LocalAmbientLight
import com.example.ui.theme.Space
import com.example.ui.theme.TABULAR_DIGITS
import com.example.ui.theme.soft
import com.example.ui.viewmodel.TimerStatus
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** Share of the session that is over, from 0 to 1. */
fun elapsedShare(remainingSeconds: Int, totalSeconds: Int): Float =
    if (totalSeconds > 0) (1f - remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f) else 0f

/**
 * The timer, edge to edge. A session is one day of light: the sun rises on the left when it
 * starts and sets on the right when it ends. The countdown below it fills the screen width.
 */
@Composable
fun TimerHero(
    remainingSeconds: Int,
    totalSeconds: Int,
    currentPhase: SessionType,
    timerStatus: TimerStatus,
    completedCycles: Int,
    targetCycles: Int,
    modifier: Modifier = Modifier,
    height: Dp = 304.dp,
    countdownTag: String = "timer_countdown_text"
) {
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .testTag("timer_hero"),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Sized to the screen, not to the text size setting: it is as large as it can get already.
        val widthPerSize = if (minutes >= 100) 3.3f else 2.75f
        val digits = min((maxWidth - Space.x4) / widthPerSize, height * 0.5f)
        val skyHeight = height - digits

        SunPath(
            elapsed = elapsedShare(remainingSeconds, totalSeconds),
            running = timerStatus == TimerStatus.RUNNING,
            sun = MaterialTheme.soft.strong(currentPhase),
            skyHeight = skyHeight
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when (timerStatus) {
                    TimerStatus.RUNNING -> if (currentPhase == SessionType.FOCUS) "Focusing" else currentPhase.shortLabel
                    TimerStatus.PAUSED -> "Paused"
                    TimerStatus.IDLE -> "Ready"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier = Modifier.testTag("timer_state_label")
            )
            Text(
                text = if (currentPhase == SessionType.FOCUS) {
                    "Session ${(completedCycles + 1).coerceAtMost(targetCycles)} of $targetCycles"
                } else {
                    "$completedCycles of $targetCycles sessions done"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.testTag("cycle_indicators_row")
            )
            val digitSize = with(LocalDensity.current) { digits.toSp() }
            Text(
                text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = digitSize,
                    lineHeight = digitSize,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                    fontFeatureSettings = TABULAR_DIGITS
                ),
                maxLines = 1,
                softWrap = false,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag(countdownTag)
            )
        }
    }
}

/** The arc from one screen edge to the other, and the sun on it. */
@Composable
private fun SunPath(elapsed: Float, running: Boolean, sun: Color, skyHeight: Dp) {
    val soft = MaterialTheme.soft
    val light = LocalAmbientLight.current
    val restOfPath = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
    val position by animateFloatAsState(elapsed, tween(600, easing = FastOutSlowInEasing), label = "sun_position")
    val breath = if (running) {
        rememberInfiniteTransition(label = "sun_breath").animateFloat(
            initialValue = 0.75f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "sun_glow"
        )
    } else {
        remember { mutableFloatStateOf(0.75f) }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val top = Space.x4.toPx()
        val rise = (skyHeight.toPx() - top).coerceIn(1f, size.width * 0.45f)
        val half = size.width / 2f
        // Circle through both screen edges and the highest point.
        val radius = (half * half + rise * rise) / (2f * rise)
        val center = Offset(half, top + radius)
        val reach = asin((half / radius).coerceAtMost(1f))
        val degrees = Math.toDegrees(reach.toDouble()).toFloat()
        // The sun itself always stays completely on the screen.
        val sunRadius = Space.x2.toPx()
        val limit = asin(((half - Space.x4.toPx()) / radius).coerceIn(0f, 1f))
        val angle = -limit + 2f * limit * position
        val sunAt = Offset(center.x + radius * sin(angle), center.y - radius * cos(angle))
        val box = Size(radius * 2f, radius * 2f)
        val corner = Offset(center.x - radius, center.y - radius)

        // Light in the air around the sun
        val glow = light.color.value.takeIf { it.alpha > 0f } ?: sun
        val airRadius = size.width * 0.62f
        drawCircle(
            brush = Brush.radialGradient(
                0f to glow.copy(alpha = if (soft.isDark) 0.62f else 0.95f),
                0.35f to glow.copy(alpha = if (soft.isDark) 0.26f else 0.50f),
                1f to glow.copy(alpha = 0f),
                center = sunAt,
                radius = airRadius
            ),
            radius = airRadius,
            center = sunAt,
            alpha = breath.value
        )

        drawArc(
            color = restOfPath,
            startAngle = -90f - degrees,
            sweepAngle = degrees * 2f,
            useCenter = false,
            topLeft = corner,
            size = box,
            style = Stroke(2.dp.toPx())
        )
        drawArc(
            brush = Brush.horizontalGradient(
                listOf(sun.copy(alpha = 0f), sun),
                startX = 0f,
                endX = sunAt.x.coerceAtLeast(1f)
            ),
            startAngle = -90f - degrees,
            sweepAngle = degrees + Math.toDegrees(angle.toDouble()).toFloat(),
            useCenter = false,
            topLeft = corner,
            size = box,
            style = Stroke(4.dp.toPx(), cap = StrokeCap.Butt)
        )

        // The sun: a hot center and a soft edge
        drawCircle(
            brush = Brush.radialGradient(
                0f to sun.copy(alpha = 0.5f), 0.5f to sun.copy(alpha = 0.32f), 1f to sun.copy(alpha = 0f),
                center = sunAt, radius = sunRadius * 3f
            ),
            radius = sunRadius * 3f,
            center = sunAt
        )
        val hot = lerp(sun, Color.White, if (soft.isDark) 0.85f else 0.45f)
        val rim = lerp(sun, Color.White, if (soft.isDark) 0.45f else 0f)
        drawCircle(
            brush = Brush.radialGradient(0f to hot, 1f to rim, center = sunAt, radius = sunRadius),
            radius = sunRadius,
            center = sunAt
        )
    }
}
