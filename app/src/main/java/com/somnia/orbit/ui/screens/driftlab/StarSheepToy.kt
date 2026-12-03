package com.somnia.orbit.ui.screens.driftlab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.somnia.orbit.ui.theme.LocalAppColors
import kotlin.math.sin
import kotlinx.coroutines.delay

private class JumpingSheep(
    var progress: Float = 0f,
    val tint: Color
)

/**
 * Whimsical sleep-aid star-sheep counter where neon-wool sheep leap smoothly over a moonlit fence.
 */
@Composable
fun StarSheepToy(
    totalSheepCounted: Int,
    sessionSheepCount: Int,
    isAutoCruise: Boolean,
    isAutoDimEnabled: Boolean,
    onToggleAutoCruise: (Boolean) -> Unit,
    onToggleAutoDim: (Boolean) -> Unit,
    onJumpSheep: (Float) -> Unit
) {
    val colors = LocalAppColors.current
    val haptics = LocalHapticFeedback.current
    val sheepList = remember { mutableStateListOf<JumpingSheep>() }
    var tick by remember { mutableLongStateOf(0L) }

    fun spawnSheep(fromTap: Boolean) {
        if (sheepList.size < 4) {
            sheepList.add(
                JumpingSheep(
                    progress = 0f,
                    tint = if (sheepList.size % 2 == 0) Color(0xFFF8FAFC) else colors.accent
                )
            )
            onJumpSheep(if (fromTap) 0.55f else 0.45f)
        }
    }

    LaunchedEffect(isAutoCruise) {
        var autoTimerMs = 0L
        while (true) {
            delay(16L)
            tick++
            val it = sheepList.listIterator()
            while (it.hasNext()) {
                val sheep = it.next()
                sheep.progress += 0.011f
                if (sheep.progress >= 1f) {
                    it.remove()
                }
            }
            if (isAutoCruise) {
                autoTimerMs += 16L
                if (autoTimerMs >= 2600L) {
                    autoTimerMs = 0L
                    spawnSheep(fromTap = false)
                }
            }
        }
    }

    val meadowDimAlpha = if (isAutoDimEnabled) {
        (sessionSheepCount.coerceAtMost(40) / 40f) * 0.42f
    } else {
        0f
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    spawnSheep(fromTap = true)
                },
            shape = RoundedCornerShape(24.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val frameRead = tick
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF050919), Color(0xFF0E1B3A), Color(0xFF0A1429))
                        )
                    )

                    // Twinkling stars
                    for (i in 0 until 26) {
                        val sx = ((i * 53 + 17) % 100) / 100f * size.width
                        val sy = ((i * 29 + 13) % 62) / 100f * size.height
                        val twinkle = 0.35f + 0.35f * sin(frameRead * 0.04f + i)
                        drawCircle(
                            color = Color.White.copy(alpha = twinkle.coerceIn(0.15f, 0.75f)),
                            radius = (1.2f + (i % 2) * 0.7f).dp.toPx(),
                            center = Offset(sx, sy)
                        )
                    }

                    // Glowing crescent moon at top-right
                    val moonCenter = Offset(size.width * 0.80f, size.height * 0.22f)
                    drawCircle(color = colors.accentWarm.copy(alpha = 0.22f), radius = 34.dp.toPx(), center = moonCenter)
                    drawCircle(color = Color(0xFFFDE68A), radius = 19.dp.toPx(), center = moonCenter)
                    drawCircle(
                        color = Color(0xFF070F24),
                        radius = 16.dp.toPx(),
                        center = Offset(moonCenter.x + 8.dp.toPx(), moonCenter.y - 4.dp.toPx())
                    )

                    // Rolling dark-emerald night hill
                    val groundTop = size.height * 0.74f
                    val hillPath = Path().apply {
                        moveTo(0f, groundTop + 14.dp.toPx())
                        quadraticTo(size.width * 0.5f, groundTop - 22.dp.toPx(), size.width, groundTop + 10.dp.toPx())
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path = hillPath, color = Color(0xFF102A3A))

                    // Neon dream fence in center
                    val fenceX = size.width * 0.50f
                    val fenceBaseY = groundTop - 4.dp.toPx()
                    val fenceTopY = fenceBaseY - 40.dp.toPx()
                    drawLine(
                        color = colors.accentSecondary.copy(alpha = 0.8f),
                        start = Offset(fenceX - 18.dp.toPx(), fenceBaseY),
                        end = Offset(fenceX - 18.dp.toPx(), fenceTopY),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = colors.accentSecondary.copy(alpha = 0.8f),
                        start = Offset(fenceX + 18.dp.toPx(), fenceBaseY),
                        end = Offset(fenceX + 18.dp.toPx(), fenceTopY),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = colors.accent.copy(alpha = 0.85f),
                        start = Offset(fenceX - 30.dp.toPx(), fenceTopY + 12.dp.toPx()),
                        end = Offset(fenceX + 30.dp.toPx(), fenceTopY + 12.dp.toPx()),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Jumping sheep along parabolic trajectory
                    sheepList.forEach { sheep ->
                        val t = sheep.progress.coerceIn(0f, 1f)
                        val sx = size.width * (0.12f + t * 0.76f)
                        val arcHeight = size.height * 0.38f
                        val sy = groundTop - 18.dp.toPx() - (4f * t * (1f - t)) * arcHeight
                        drawFluffySheep(Offset(sx, sy), sheep.tint, colors.accentSecondary, t)
                    }

                    // Progressive sleep dimmer
                    if (meadowDimAlpha > 0.01f) {
                        drawRect(color = Color.Black.copy(alpha = meadowDimAlpha))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.elevatedSurface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "本晚第 $sessionSheepCount 只 · 累计 $totalSheepCounted 只",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Text(
                    text = if (isAutoCruise) "自动巡航催眠中 · 轻触屏幕可随时召唤" else "轻触夜空草地，数一只星羊越过栅栏",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("自动催眠巡航", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                        Text("每 2.6 秒自动跃过一只星羊，彻底解放双手", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                    Switch(checked = isAutoCruise, onCheckedChange = onToggleAutoCruise)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("随计数渐暗夜空", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                        Text("越数越柔和暗淡，顺滑进入困意", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                    Switch(checked = isAutoDimEnabled, onCheckedChange = onToggleAutoDim)
                }
            }
        }
    }
}

private fun DrawScope.drawFluffySheep(
    center: Offset,
    woolColor: Color,
    headAccent: Color,
    jumpProgress: Float
) {
    // Soft trailing star halo
    drawCircle(
        color = headAccent.copy(alpha = 0.20f),
        radius = 22.dp.toPx(),
        center = center
    )
    // Fluffy wool cloud clusters
    val puffs = listOf(
        Offset(-8f, -2f),
        Offset(0f, -7f),
        Offset(8f, -2f),
        Offset(-4f, 4f),
        Offset(5f, 4f)
    )
    puffs.forEach { offset ->
        drawCircle(
            color = woolColor,
            radius = 8.5.dp.toPx(),
            center = Offset(center.x + offset.x.dp.toPx(), center.y + offset.y.dp.toPx())
        )
    }
    // Cute head facing right
    val headPos = Offset(center.x + 14.dp.toPx(), center.y - 3.dp.toPx())
    drawCircle(
        color = Color(0xFF1E293B),
        radius = 6.5.dp.toPx(),
        center = headPos
    )
    drawCircle(
        color = woolColor,
        radius = 1.6.dp.toPx(),
        center = Offset(headPos.x + 2.dp.toPx(), headPos.y - 1.dp.toPx())
    )
    // Animated legs tucking during jump peak
    val legLift = sin(jumpProgress * 3.14159f) * 5.dp.toPx()
    val legStartY = center.y + 8.dp.toPx()
    val legEndY = center.y + 15.dp.toPx() - legLift
    drawLine(
        color = Color(0xFF334155),
        start = Offset(center.x - 6.dp.toPx(), legStartY),
        end = Offset(center.x - 9.dp.toPx(), legEndY),
        strokeWidth = 2.6.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF334155),
        start = Offset(center.x + 6.dp.toPx(), legStartY),
        end = Offset(center.x + 9.dp.toPx(), legEndY),
        strokeWidth = 2.6.dp.toPx(),
        cap = StrokeCap.Round
    )
}
