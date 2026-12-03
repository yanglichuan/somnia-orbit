package com.somnia.orbit.ui.screens.sanctuary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.somnia.orbit.domain.model.ConstellationBadge
import com.somnia.orbit.domain.model.SleepLogEntry
import com.somnia.orbit.ui.theme.LocalAppColors

/**
 * Smooth cubic-bezier chart plotting recent sleep duration hours and mood color markers.
 */
@Composable
fun SleepQualityTrendChart(
    logs: List<SleepLogEntry>,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val recentLogs = logs.take(7).reversed()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(145.dp)
    ) {
        if (recentLogs.isEmpty()) return@Canvas

        val padHorizontal = 14.dp.toPx()
        val padVertical = 14.dp.toPx()
        val chartWidth = (size.width - padHorizontal * 2).coerceAtLeast(1f)
        val chartHeight = (size.height - padVertical * 2).coerceAtLeast(1f)

        // Ideal 8h sleep guideline
        val idealY = padVertical + chartHeight * (1f - ((8f - 4f) / 6f))
        drawLine(
            color = colors.inkMuted.copy(alpha = 0.32f),
            start = Offset(padHorizontal, idealY),
            end = Offset(size.width - padHorizontal, idealY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )

        val points = recentLogs.mapIndexed { index, entry ->
            val xFrac = if (recentLogs.size == 1) 0.5f else index / (recentLogs.size - 1).toFloat()
            val hours = (entry.durationMinutes / 60f).coerceIn(4f, 10f)
            val yFrac = ((hours - 4f) / 6f).coerceIn(0f, 1f)
            Offset(
                x = padHorizontal + xFrac * chartWidth,
                y = padVertical + chartHeight * (1f - yFrac)
            )
        }

        if (points.size >= 2) {
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, size.height - padVertical)
                lineTo(points.first().x, size.height - padVertical)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.28f), Color.Transparent),
                    startY = padVertical,
                    endY = size.height
                )
            )
            drawPath(
                path = linePath,
                color = colors.accent,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        points.forEachIndexed { index, pt ->
            val dotColor = Color(recentLogs[index].mood.colorHex)
            drawCircle(
                color = dotColor.copy(alpha = 0.28f),
                radius = 8.dp.toPx(),
                center = pt
            )
            drawCircle(
                color = dotColor,
                radius = 4.dp.toPx(),
                center = pt
            )
        }
    }
}

/**
 * Miniature celestial star-map canvas rendering a collectible constellation's stars and edges.
 */
@Composable
fun ConstellationStarMap(
    badge: ConstellationBadge,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val accent = Color(badge.accentHex)

    Canvas(modifier = modifier.fillMaxSize()) {
        val points = badge.starPoints.map { (xFrac, yFrac) ->
            Offset(xFrac * size.width, yFrac * size.height)
        }
        val lineColor = if (badge.isUnlocked) accent.copy(alpha = 0.65f) else colors.inkMuted.copy(alpha = 0.28f)
        val starColor = if (badge.isUnlocked) accent else colors.inkMuted.copy(alpha = 0.45f)

        badge.connections.forEach { (startIdx, endIdx) ->
            if (startIdx in points.indices && endIdx in points.indices) {
                drawLine(
                    color = lineColor,
                    start = points[startIdx],
                    end = points[endIdx],
                    strokeWidth = if (badge.isUnlocked) 1.8.dp.toPx() else 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        points.forEachIndexed { index, pt ->
            if (badge.isUnlocked) {
                drawCircle(
                    color = starColor.copy(alpha = 0.28f),
                    radius = (if (index == 0) 7f else 5.5f).dp.toPx(),
                    center = pt
                )
            }
            drawCircle(
                color = if (badge.isUnlocked && index == 0) Color.White else starColor,
                radius = (if (index == 0) 3.4f else 2.5f).dp.toPx(),
                center = pt
            )
        }
    }
}
