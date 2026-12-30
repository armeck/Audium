package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.min

/**
 * Theme-adaptive vector artwork for the Downloads empty state.
 * Draws directly on the screen surface using MaterialTheme.colorScheme tokens so it
 * integrates seamlessly with Light, Dark, True Black (OLED), and Dynamic Color modes.
 */
@Composable
fun DownloadsEmptyIllustration(
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val surface = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier.semantics { this.contentDescription = contentDescription },
    ) {
        val unit = min(size.width, size.height)
        val cx = size.width / 2f
        val cy = size.height * 0.47f

        // Subtle ambient disc behind the emblem for tonal grounding without a hard box
        drawCircle(
            color = primaryContainer.copy(alpha = 0.24f),
            radius = unit * 0.34f,
            center = Offset(cx, cy),
        )

        // Concentric segmented audio-wave arcs
        val strokeThin = unit * 0.015f
        val arcRadii = listOf(0.24f, 0.30f, 0.36f, 0.42f)
        val arcSegments = listOf(
            listOf(12f to 105f, 132f to 62f, 210f to 125f),
            listOf(-20f to 88f, 84f to 96f, 200f to 112f),
            listOf(28f to 74f, 118f to 82f, 224f to 92f),
            listOf(15f to 52f, 152f to 78f, 250f to 72f),
        )
        arcRadii.forEachIndexed { idx, factor ->
            val r = unit * factor
            val arcColor = when {
                idx % 2 == 0 -> secondary.copy(alpha = 0.38f - idx * 0.05f)
                else -> primary.copy(alpha = 0.34f - idx * 0.04f)
            }
            arcSegments[idx].forEach { (start, sweep) ->
                drawArc(
                    color = arcColor,
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = strokeThin, cap = StrokeCap.Round),
                )
            }
        }

        // Subtle sweeping baseline tracks representing offline commuting
        val baseY = cy + unit * 0.36f
        val trackPath = Path().apply {
            moveTo(cx - unit * 0.56f, baseY + unit * 0.08f)
            quadraticTo(cx, baseY - unit * 0.01f, cx + unit * 0.56f, baseY - unit * 0.05f)
        }
        drawPath(
            path = trackPath,
            color = outlineVariant.copy(alpha = 0.55f),
            style = Stroke(width = strokeThin * 0.9f, cap = StrokeCap.Round),
        )
        val dashPath = Path().apply {
            moveTo(cx - unit * 0.42f, baseY + unit * 0.11f)
            quadraticTo(cx + unit * 0.04f, baseY + unit * 0.03f, cx + unit * 0.48f, baseY - unit * 0.01f)
        }
        drawPath(
            path = dashPath,
            color = primary.copy(alpha = 0.32f),
            style = Stroke(width = strokeThin * 0.8f, cap = StrokeCap.Round),
        )

        // Central rounded-squircle storage badge
        val badgeSize = unit * 0.33f
        val badgeLeft = cx - badgeSize / 2f
        val badgeTop = cy - badgeSize / 2f
        val badgeCorner = unit * 0.075f
        drawRoundRect(
            color = primaryContainer,
            topLeft = Offset(badgeLeft, badgeTop),
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(badgeCorner, badgeCorner),
        )
        drawRoundRect(
            color = primary.copy(alpha = 0.45f),
            topLeft = Offset(badgeLeft, badgeTop),
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(badgeCorner, badgeCorner),
            style = Stroke(width = unit * 0.014f),
        )

        // Subtle inner vertical audio/trace lines inside badge
        val lineColor = onPrimaryContainer.copy(alpha = 0.22f)
        val lineStroke = unit * 0.011f
        val insetOffsets = listOf(-0.10f, -0.055f, 0.055f, 0.10f)
        insetOffsets.forEachIndexed { idx, xOff ->
            val x = cx + unit * xOff
            val topY = badgeTop + badgeSize * if (idx == 0 || idx == 3) 0.34f else 0.48f
            val bottomY = badgeTop + badgeSize * 0.84f
            drawLine(
                color = lineColor,
                start = Offset(x, topY),
                end = Offset(x, bottomY),
                strokeWidth = lineStroke,
                cap = StrokeCap.Round,
            )
            if (idx == 0 || idx == 3) {
                drawCircle(
                    color = lineColor,
                    radius = lineStroke * 1.15f,
                    center = Offset(x, topY),
                )
            }
        }

        // Bold curved arrow dipping into the storage badge
        val arrowStem = Path().apply {
            moveTo(cx + unit * 0.24f, cy - unit * 0.28f)
            cubicTo(
                cx + unit * 0.08f, cy - unit * 0.30f,
                cx - unit * 0.01f, cy - unit * 0.19f,
                cx, cy - unit * 0.01f,
            )
        }
        drawPath(
            path = arrowStem,
            color = surface,
            style = Stroke(width = unit * 0.082f, cap = StrokeCap.Round),
        )
        drawPath(
            path = arrowStem,
            color = tertiary,
            style = Stroke(width = unit * 0.050f, cap = StrokeCap.Round),
        )

        // Crisp chevron arrowhead with subtle surface halo
        val headWidth = unit * 0.175f
        val headTipY = cy + unit * 0.065f
        val headTopY = cy - unit * 0.055f
        val arrowHead = Path().apply {
            moveTo(cx - headWidth / 2f, headTopY)
            lineTo(cx, headTipY)
            lineTo(cx + headWidth / 2f, headTopY)
            close()
        }
        drawPath(
            path = arrowHead,
            color = surface,
            style = Stroke(width = unit * 0.032f, join = StrokeJoin.Round),
        )
        drawPath(
            path = arrowHead,
            color = tertiary,
        )
    }
}

/**
 * Theme-adaptive vector artwork for the Folders and Home empty states.
 * Mirrors Audium's layered folder motif using pure MaterialTheme.colorScheme tokens so it
 * adapts cleanly to Light, Dark, True Black (OLED), and Dynamic Color themes.
 */
@Composable
fun FoldersEmptyIllustration(
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val onSecondaryContainer = MaterialTheme.colorScheme.onSecondaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val onTertiaryContainer = MaterialTheme.colorScheme.onTertiaryContainer
    val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier.semantics { this.contentDescription = contentDescription },
    ) {
        val unit = min(size.width, size.height)
        val cx = size.width / 2f
        val cy = size.height * 0.50f

        // Soft ambient glow behind the folder cluster
        drawCircle(
            color = primaryContainer.copy(alpha = 0.22f),
            radius = unit * 0.42f,
            center = Offset(cx, cy),
        )

        val folderW = unit * 0.56f
        val folderH = unit * 0.39f

        // Back-left peeking folder
        drawFolderShape(
            topLeft = Offset(cx - unit * 0.54f, cy - unit * 0.31f),
            size = Size(folderW * 0.86f, folderH * 0.86f),
            fill = secondaryContainer.copy(alpha = 0.82f),
            stroke = outlineVariant.copy(alpha = 0.35f),
            strokeWidth = unit * 0.008f,
        )

        // Back-right peeking folder
        drawFolderShape(
            topLeft = Offset(cx + unit * 0.02f, cy - unit * 0.29f),
            size = Size(folderW * 0.86f, folderH * 0.86f),
            fill = tertiaryContainer.copy(alpha = 0.78f),
            stroke = outlineVariant.copy(alpha = 0.35f),
            strokeWidth = unit * 0.008f,
        )

        // Mid-ground neutral stacked folder with subtle outline
        val midTopLeft = Offset(cx - unit * 0.40f, cy - unit * 0.14f)
        drawFolderShape(
            topLeft = midTopLeft,
            size = Size(folderW * 0.90f, folderH * 0.90f),
            fill = surfaceContainerHigh,
            stroke = outlineVariant.copy(alpha = 0.50f),
            strokeWidth = unit * 0.009f,
        )

        // Hero foreground folder
        val heroTopLeft = Offset(cx - folderW * 0.48f, cy - unit * 0.06f)
        drawFolderShape(
            topLeft = heroTopLeft,
            size = Size(folderW, folderH),
            fill = primaryContainer,
            stroke = primary.copy(alpha = 0.45f),
            strokeWidth = unit * 0.012f,
        )

        // Waveform bars inside the hero folder
        val heroCx = heroTopLeft.x + folderW / 2f
        val heroCy = heroTopLeft.y + folderH * 0.56f
        val barHeights = listOf(0.05f, 0.11f, 0.07f, 0.15f, 0.19f, 0.12f, 0.08f, 0.16f, 0.10f, 0.05f)
        val spacing = folderW * 0.052f
        val startX = heroCx - ((barHeights.size - 1) * spacing) / 2f
        val barWidth = unit * 0.016f
        barHeights.forEachIndexed { idx, h ->
            val halfH = (unit * h) / 2f
            val x = startX + idx * spacing
            drawLine(
                color = if (idx in 3..5) primary else onPrimaryContainer.copy(alpha = 0.65f),
                start = Offset(x, heroCy - halfH),
                end = Offset(x, heroCy + halfH),
                strokeWidth = barWidth,
                cap = StrokeCap.Round,
            )
        }

        // Small vinyl/podcast disc accent perched cleanly on the top-right folder
        val discCenter = Offset(cx + unit * 0.28f, cy - unit * 0.10f)
        val discRadius = unit * 0.092f
        drawCircle(
            color = onTertiaryContainer.copy(alpha = 0.20f),
            radius = discRadius,
            center = discCenter,
        )
        drawCircle(
            color = onTertiaryContainer.copy(alpha = 0.55f),
            radius = discRadius * 0.64f,
            center = discCenter,
            style = Stroke(width = unit * 0.009f),
        )
        drawCircle(
            color = onTertiaryContainer.copy(alpha = 0.78f),
            radius = discRadius * 0.22f,
            center = discCenter,
        )

        // Small headphone arc badge on the top-left folder
        val hpCenter = Offset(cx - unit * 0.30f, cy - unit * 0.13f)
        val hpR = unit * 0.058f
        drawArc(
            color = onSecondaryContainer.copy(alpha = 0.72f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(hpCenter.x - hpR, hpCenter.y - hpR),
            size = Size(hpR * 2f, hpR * 2f),
            style = Stroke(width = unit * 0.014f, cap = StrokeCap.Round),
        )
        drawRoundRect(
            color = onSecondaryContainer.copy(alpha = 0.78f),
            topLeft = Offset(hpCenter.x - hpR - unit * 0.012f, hpCenter.y - unit * 0.005f),
            size = Size(unit * 0.028f, unit * 0.052f),
            cornerRadius = CornerRadius(unit * 0.012f, unit * 0.012f),
        )
        drawRoundRect(
            color = onSecondaryContainer.copy(alpha = 0.78f),
            topLeft = Offset(hpCenter.x + hpR - unit * 0.016f, hpCenter.y - unit * 0.005f),
            size = Size(unit * 0.028f, unit * 0.052f),
            cornerRadius = CornerRadius(unit * 0.012f, unit * 0.012f),
        )
    }
}

private fun DrawScope.drawFolderShape(
    topLeft: Offset,
    size: Size,
    fill: Color,
    stroke: Color,
    strokeWidth: Float,
) {
    val x = topLeft.x
    val y = topLeft.y
    val w = size.width
    val h = size.height
    val r = w * 0.075f
    val tabW = w * 0.36f
    val tabH = h * 0.16f

    val path = Path().apply {
        moveTo(x, y + r)
        quadraticTo(x, y, x + r, y)
        lineTo(x + tabW - r * 0.5f, y)
        quadraticTo(x + tabW, y, x + tabW + r * 0.5f, y + tabH * 0.5f)
        lineTo(x + tabW + r, y + tabH)
        lineTo(x + w - r, y + tabH)
        quadraticTo(x + w, y + tabH, x + w, y + tabH + r)
        lineTo(x + w, y + h - r)
        quadraticTo(x + w, y + h, x + w - r, y + h)
        lineTo(x + r, y + h)
        quadraticTo(x, y + h, x, y + h - r)
        close()
    }
    drawPath(path = path, color = fill)
    drawPath(
        path = path,
        color = stroke,
        style = Stroke(width = strokeWidth, join = StrokeJoin.Round),
    )
}
