package com.somnia.orbit.ui.screens.driftlab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.somnia.orbit.ui.theme.LocalAppColors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private class RisingLantern(
    var xFrac: Float,
    var yFrac: Float,
    val swayPhase: Float,
    val speedPerSec: Float,
    val label: String,
    val color: Color,
    var dissolved: Boolean = false
)

private class StardustParticle(
    var xFrac: Float,
    var yFrac: Float,
    val vx: Float,
    val vy: Float,
    var alpha: Float,
    val radiusDp: Float,
    val color: Color
)

/**
 * Interactive worry-dissolving night sky where user thoughts rise as glowing lanterns
 * and burst into peaceful stardust particles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorryLanternToy(
    worryDraft: String,
    worriesDissolvedTotal: Int,
    lastReleasedText: String?,
    onDraftChange: (String) -> Unit,
    onReleaseLantern: (String?) -> Unit
) {
    val colors = LocalAppColors.current
    val haptics = LocalHapticFeedback.current
    val lanterns = remember { mutableStateListOf<RisingLantern>() }
    val particles = remember { mutableStateListOf<StardustParticle>() }
    var frameCounter by remember { mutableLongStateOf(0L) }

    val quickPrompts = listOf(
        "明天工作琐事",
        "脑袋还在高速运转",
        "担心没睡够",
        "白天遗憾小事"
    )

    fun launchVisualLantern(text: String) {
        val random = Random(System.nanoTime())
        val lanternColor = if (random.nextBoolean()) colors.accentWarm else colors.accent
        lanterns.add(
            RisingLantern(
                xFrac = 0.28f + random.nextFloat() * 0.44f,
                yFrac = 0.88f,
                swayPhase = random.nextFloat() * 6.28f,
                speedPerSec = 0.24f + random.nextFloat() * 0.06f,
                label = text,
                color = lanternColor
            )
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(16L)
            val dt = 0.016f
            frameCounter++
            val lanternIterator = lanterns.listIterator()
            while (lanternIterator.hasNext()) {
                val lantern = lanternIterator.next()
                lantern.yFrac -= lantern.speedPerSec * dt
                lantern.xFrac += sin(frameCounter * 0.05f + lantern.swayPhase) * 0.0018f
                if (!lantern.dissolved && lantern.yFrac <= 0.26f) {
                    lantern.dissolved = true
                    val burstRandom = Random(System.nanoTime())
                    repeat(56) {
                        val angle = burstRandom.nextFloat() * 6.283f
                        val speed = 0.08f + burstRandom.nextFloat() * 0.28f
                        particles.add(
                            StardustParticle(
                                xFrac = lantern.xFrac,
                                yFrac = lantern.yFrac,
                                vx = cos(angle) * speed,
                                vy = sin(angle) * speed - 0.05f,
                                alpha = 1f,
                                radiusDp = 1.6f + burstRandom.nextFloat() * 2.6f,
                                color = if (it % 2 == 0) lantern.color else colors.accentSecondary
                            )
                        )
                    }
                    lanternIterator.remove()
                }
            }
            val particleIterator = particles.listIterator()
            while (particleIterator.hasNext()) {
                val p = particleIterator.next()
                p.xFrac += p.vx * dt
                p.yFrac += p.vy * dt
                p.alpha -= 0.36f * dt
                if (p.alpha <= 0.02f) {
                    particleIterator.remove()
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val triggerRead = frameCounter
                    val skyGradient = Brush.verticalGradient(
                        listOf(
                            Color(0xFF040714),
                            Color(0xFF0C1530),
                            colors.cardSurface
                        )
                    )
                    drawRect(brush = skyGradient)

                    // Subtle horizon stars
                    for (i in 0 until 24) {
                        val sx = ((i * 59 + 13) % 100) / 100f * size.width
                        val sy = ((i * 31 + 17) % 75) / 100f * size.height
                        val alpha = 0.25f + 0.35f * sin(triggerRead * 0.04f + i)
                        drawCircle(
                            color = Color.White.copy(alpha = alpha.coerceIn(0.1f, 0.7f)),
                            radius = (1f + (i % 2) * 0.8f).dp.toPx(),
                            center = Offset(sx, sy)
                        )
                    }

                    lanterns.forEach { lantern ->
                        val cx = lantern.xFrac * size.width
                        val cy = lantern.yFrac * size.height
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(lantern.color.copy(alpha = 0.45f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = 44.dp.toPx()
                            ),
                            radius = 44.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                        drawRoundRect(
                            color = lantern.color,
                            topLeft = Offset(cx - 12.dp.toPx(), cy - 16.dp.toPx()),
                            size = Size(24.dp.toPx(), 30.dp.toPx()),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = 4.dp.toPx(),
                            center = Offset(cx, cy + 8.dp.toPx())
                        )
                    }

                    particles.forEach { p ->
                        drawCircle(
                            color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                            radius = p.radiusDp.dp.toPx(),
                            center = Offset(p.xFrac * size.width, p.yFrac * size.height)
                        )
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
                            text = "已化作星尘：$worriesDissolvedTotal 盏",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentWarm,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    if (lastReleasedText != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.accentSoft.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = "已释怀：$lastReleasedText",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (lanterns.isEmpty() && particles.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accentWarm.copy(alpha = 0.75f),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "写下一句睡前心事，看着它散入星河",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = worryDraft,
                    onValueChange = onDraftChange,
                    label = { Text("此刻让你分神的事（可留空直接放飞）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { prompt ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    launchVisualLantern(prompt)
                                    onReleaseLantern(prompt)
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = colors.elevatedSurface,
                            border = BorderStroke(1.dp, colors.cardBorder)
                        ) {
                            Text(
                                text = "+ $prompt",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val text = worryDraft.trim().ifEmpty { "今日烦恼" }
                        launchVisualLantern(text)
                        onReleaseLantern(null)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentWarm,
                        contentColor = colors.canvasBackground
                    )
                ) {
                    Icon(imageVector = Icons.Outlined.FlightTakeoff, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "点燃星灯 · 放飞星河",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
