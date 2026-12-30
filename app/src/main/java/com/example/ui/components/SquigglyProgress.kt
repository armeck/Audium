package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AudiumMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * Compact wavy (squiggly) progress bar in the Material 3 Expressive media style.
 * Gently ripples while [isAnimating] is true and flattens smoothly when paused.
 */
@Composable
fun SquigglyProgressBar(
    progress: Float,
    isAnimating: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
    strokeWidth: Dp = 2.8.dp,
    amplitude: Dp = 2.2.dp,
    wavelength: Dp = 18.dp,
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedAmplitudeFactor by animateFloatAsState(
        targetValue = if (isAnimating && clampedProgress > 0.005f) 1f else 0f,
        animationSpec = AudiumMotion.scaleSpring(),
        label = "squiggly_bar_amplitude",
    )

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isAnimating) {
        if (!isAnimating) return@LaunchedEffect
        var lastFrameNanos = 0L
        val twoPi = (2.0 * PI).toFloat()
        val speedRadPerSec = twoPi / 1.5f
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    phase = (phase + deltaSec * speedRadPerSec) % twoPi
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(amplitude * 2 + strokeWidth + 2.dp),
    ) {
        val centerY = size.height / 2f
        val strokePx = strokeWidth.toPx()
        val ampPx = amplitude.toPx() * animatedAmplitudeFactor
        val waveLenPx = wavelength.toPx().coerceAtLeast(4f)
        val activeEndX = (size.width * clampedProgress).coerceIn(0f, size.width)
        val gapPx = strokePx * 1.6f

        // Inactive straight track
        val trackStartX = (activeEndX + if (activeEndX > 0f && activeEndX < size.width) gapPx else 0f)
            .coerceAtMost(size.width)
        if (trackStartX < size.width) {
            drawLine(
                color = trackColor,
                start = Offset(trackStartX, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }

        // Active wavy line
        if (activeEndX > strokePx * 0.5f) {
            wavePath.reset()
            val stepPx = 3f
            var x = 0f
            val firstY = centerY + sin(phase) * ampPx
            wavePath.moveTo(0f, firstY)
            while (x < activeEndX) {
                x = (x + stepPx).coerceAtMost(activeEndX)
                val edgeTaper = if (activeEndX - x < 12f) {
                    ((activeEndX - x) / 12f).coerceIn(0f, 1f)
                } else {
                    1f
                }
                val angle = (x / waveLenPx) * (2.0 * PI).toFloat() - phase
                val y = centerY + sin(angle) * ampPx * edgeTaper
                wavePath.lineTo(x, y)
            }
            drawPath(
                path = wavePath,
                color = color,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

/**
 * Interactive Material 3 Expressive wavy (squiggly) seek bar for the full player.
 * Supports tap-to-seek, drag-to-seek, smooth amplitude flattening when paused/scrubbing,
 * and a morphing vertical-pill thumb handle with TalkBack range semantics.
 */
@Composable
fun SquigglySeekBar(
    value: Float,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    strokeWidth: Dp = 4.dp,
    amplitude: Dp = 3.5.dp,
    wavelength: Dp = 28.dp,
) {
    val clampedValue = value.coerceIn(0f, 1f)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)

    val animateWave = isPlaying && !isScrubbing
    val amplitudeFactor by animateFloatAsState(
        targetValue = if (animateWave && clampedValue > 0.005f) 1f else 0f,
        animationSpec = AudiumMotion.scaleSpring(),
        label = "squiggly_seek_amplitude",
    )

    val thumbWidth by animateDpAsState(
        targetValue = if (isScrubbing) 6.dp else 4.5.dp,
        animationSpec = AudiumMotion.morphCornerSpring(),
        label = "squiggly_thumb_width",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isScrubbing) 30.dp else 22.dp,
        animationSpec = AudiumMotion.morphCornerSpring(),
        label = "squiggly_thumb_height",
    )

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animateWave) {
        if (!animateWave) return@LaunchedEffect
        var lastFrameNanos = 0L
        val twoPi = (2.0 * PI).toFloat()
        val speedRadPerSec = twoPi / 1.6f
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    phase = (phase + deltaSec * speedRadPerSec) % twoPi
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(clampedValue, 0f..1f)
                setProgress { target ->
                    latestOnValueChange(target.coerceIn(0f, 1f))
                    latestOnFinished()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val fraction = (offset.x / width).coerceIn(0f, 1f)
                    latestOnValueChange(fraction)
                    latestOnFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        latestOnValueChange((offset.x / width).coerceIn(0f, 1f))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        latestOnValueChange((change.position.x / width).coerceIn(0f, 1f))
                    },
                    onDragEnd = { latestOnFinished() },
                    onDragCancel = { latestOnFinished() },
                )
            },
    ) {
        val centerY = size.height / 2f
        val strokePx = strokeWidth.toPx()
        val ampPx = amplitude.toPx() * amplitudeFactor
        val waveLenPx = wavelength.toPx().coerceAtLeast(6f)
        val thumbW = thumbWidth.toPx()
        val thumbH = thumbHeight.toPx()
        val trackGap = 8.dp.toPx()

        val usableStart = thumbW / 2f
        val usableEnd = (size.width - thumbW / 2f).coerceAtLeast(usableStart + 1f)
        val thumbX = usableStart + (usableEnd - usableStart) * clampedValue

        // Inactive straight track to the right of the thumb
        val inactiveStart = (thumbX + trackGap).coerceAtMost(usableEnd)
        if (inactiveStart < usableEnd) {
            drawLine(
                color = trackColor,
                start = Offset(inactiveStart, centerY),
                end = Offset(usableEnd, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }

        // Active wavy progress track to the left of the thumb
        val activeEnd = (thumbX - trackGap).coerceAtLeast(usableStart)
        if (activeEnd > usableStart + 1f) {
            wavePath.reset()
            val stepPx = 3f
            var x = usableStart
            val startAngle = (x / waveLenPx) * (2.0 * PI).toFloat() - phase
            wavePath.moveTo(x, centerY + sin(startAngle) * ampPx)
            while (x < activeEnd) {
                x = (x + stepPx).coerceAtMost(activeEnd)
                // Taper gently right before the thumb gap for a polished join
                val distToEnd = activeEnd - x
                val endTaper = if (distToEnd < 18f) (distToEnd / 18f).coerceIn(0f, 1f) else 1f
                val angle = (x / waveLenPx) * (2.0 * PI).toFloat() - phase
                val y = centerY + sin(angle) * ampPx * endTaper
                wavePath.lineTo(x, y)
            }
            drawPath(
                path = wavePath,
                color = activeColor,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }

        // Expressive vertical pill handle thumb
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(thumbX - thumbW / 2f, centerY - thumbH / 2f),
            size = Size(thumbW, thumbH),
            cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f),
        )
    }
}
