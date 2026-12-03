package com.somnia.orbit.ui.screens.driftlab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.somnia.orbit.ui.theme.LocalAppColors
import kotlin.random.Random
import kotlinx.coroutines.delay

private class PondRipple(
    val xFrac: Float,
    val yFrac: Float,
    var radiusFrac: Float,
    var alpha: Float,
    val color: Color
)

/**
 * Interactive tranquil lake canvas emitting concentric luminescent ripples and pentatonic chimes
 * wherever the user taps or glides a finger across the water.
 */
@Composable
fun RipplePondToy(
    selectedInstrument: PondInstrument,
    isAutoRainEnabled: Boolean,
    onSelectInstrument: (PondInstrument) -> Unit,
    onToggleAutoRain: (Boolean) -> Unit,
    onTriggerWaterNote: (Float) -> Unit
) {
    val colors = LocalAppColors.current
    val haptics = LocalHapticFeedback.current
    val ripples = remember { mutableStateListOf<PondRipple>() }
    var tickCounter by remember { mutableLongStateOf(0L) }
    var lastDragTriggerMs by remember { mutableLongStateOf(0L) }

    fun spawnRipple(xFrac: Float, yFrac: Float, playSound: Boolean) {
        val clampedX = xFrac.coerceIn(0.04f, 0.96f)
        val clampedY = yFrac.coerceIn(0.06f, 0.94f)
        val rippleColor = when {
            clampedX < 0.33f -> colors.accent
            clampedX < 0.66f -> colors.accentSecondary
            else -> colors.success
        }
        ripples.add(
            PondRipple(
                xFrac = clampedX,
                yFrac = clampedY,
                radiusFrac = 0.02f,
                alpha = 0.9f,
                color = rippleColor
            )
        )
        if (ripples.size > 28) {
            ripples.removeAt(0)
        }
        if (playSound) {
            onTriggerWaterNote(clampedX)
        }
    }

    LaunchedEffect(isAutoRainEnabled) {
        val random = Random(System.nanoTime())
        while (true) {
            delay(16L)
            tickCounter++
            val it = ripples.listIterator()
            while (it.hasNext()) {
                val ripple = it.next()
                ripple.radiusFrac += 0.0045f
                ripple.alpha -= 0.011f
                if (ripple.alpha <= 0.02f) {
                    it.remove()
                }
            }
            if (isAutoRainEnabled && tickCounter % 72L == 0L) {
                spawnRipple(
                    xFrac = 0.12f + random.nextFloat() * 0.76f,
                    yFrac = 0.16f + random.nextFloat() * 0.68f,
                    playSound = false
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                spawnRipple(
                                    xFrac = offset.x / size.width.toFloat().coerceAtLeast(1f),
                                    yFrac = offset.y / size.height.toFloat().coerceAtLeast(1f),
                                    playSound = true
                                )
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val now = System.currentTimeMillis()
                                if (now - lastDragTriggerMs >= 115L) {
                                    lastDragTriggerMs = now
                                    spawnRipple(
                                        xFrac = change.position.x / size.width.toFloat().coerceAtLeast(1f),
                                        yFrac = change.position.y / size.height.toFloat().coerceAtLeast(1f),
                                        playSound = true
                                    )
                                }
                            }
                        }
                ) {
                    val frameRead = tickCounter
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xFF030816),
                                Color(0xFF07162E),
                                Color(0xFF040D1E)
                            )
                        )
                    )

                    // Reflected soft starlight on pond surface
                    for (i in 0 until 18) {
                        val sx = ((i * 67 + 19) % 100) / 100f * size.width
                        val sy = ((i * 43 + 11) % 100) / 100f * size.height
                        val shimmer = 0.25f + 0.2f * ((frameRead + i * 7) % 30) / 30f
                        drawCircle(
                            color = colors.accent.copy(alpha = shimmer),
                            radius = 1.6.dp.toPx(),
                            center = Offset(sx, sy)
                        )
                    }

                    ripples.forEach { ripple ->
                        val center = Offset(ripple.xFrac * size.width, ripple.yFrac * size.height)
                        val baseRadius = ripple.radiusFrac * size.minDimension
                        drawCircle(
                            color = ripple.color.copy(alpha = ripple.alpha.coerceIn(0f, 1f)),
                            radius = baseRadius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        if (baseRadius > 14f) {
                            drawCircle(
                                color = ripple.color.copy(alpha = (ripple.alpha * 0.45f).coerceIn(0f, 1f)),
                                radius = baseRadius * 0.58f,
                                center = center,
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = colors.elevatedSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Text(
                        text = "轻点或滑动湖面 · 从左到右音阶渐高",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "湖面触控乐器音色（内置空间回响）",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PondInstrument.entries.forEach { instrument ->
                        FilterChip(
                            selected = selectedInstrument == instrument,
                            onClick = { onSelectInstrument(instrument) },
                            label = { Text(instrument.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentSoft,
                                selectedLabelColor = colors.accent
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("自动微雨涟漪", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                        Text("静静凝视湖面微雨自然消散", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                    Switch(
                        checked = isAutoRainEnabled,
                        onCheckedChange = onToggleAutoRain
                    )
                }
            }
        }
    }
}
