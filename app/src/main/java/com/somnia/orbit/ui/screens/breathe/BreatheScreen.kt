package com.somnia.orbit.ui.screens.breathe

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.somnia.orbit.domain.model.BreathPhase
import com.somnia.orbit.domain.model.BreathingMoment
import com.somnia.orbit.domain.model.BreathingProtocol
import com.somnia.orbit.ui.theme.LocalAppColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive guided breathing meditation screen powered by sacred-geometry particle animation
 * and optional synchronized haptic and singing-bowl cues.
 */
@Composable
fun BreatheScreen(viewModel: BreatheViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val haptics = LocalHapticFeedback.current
    val protocolAccent = Color(state.selectedProtocol.accentHex)

    LaunchedEffect(Unit) {
        viewModel.hapticPulseEvent.collect {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "呼吸宇宙 · 心流引导",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.inkPrimary
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.accentSoft
                ) {
                    Text(
                        text = "已冥想 ${state.totalSessionsCompleted} 轮",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = state.selectedProtocol.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.protocols, key = { it.id }) { protocol ->
                ProtocolOptionChip(
                    protocol = protocol,
                    isSelected = protocol.id == state.selectedProtocol.id,
                    onClick = { viewModel.selectProtocol(protocol) }
                )
            }
        }

        // Sacred Geometry Mandala Sphere
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(26.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(275.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = viewModel::toggleStartPause
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    SacredGeometryBreathCanvas(
                        moment = state.moment,
                        accentColor = protocolAccent,
                        secondaryColor = colors.accentSecondary,
                        isRunning = state.isRunning
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.moment.phase.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.moment.phaseRemainingSec}",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Light,
                            color = protocolAccent
                        )
                        Text(
                            text = "第 ${(state.moment.completedCycles + 1).coerceAtMost(state.selectedProtocol.targetCycles)} / ${state.selectedProtocol.targetCycles} 轮",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary
                        )
                    }
                }

                Text(
                    text = state.moment.phase.poeticHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center
                )

                if (state.hasFinishedTargetCycles) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.success.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "太棒了！本组助眠呼吸已达标，可继续闭眼呼吸",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.success
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = viewModel::toggleStartPause,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = protocolAccent,
                            contentColor = colors.canvasBackground
                        )
                    ) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (state.isRunning) "暂停呼吸" else "开始引导",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    OutlinedButton(
                        onClick = viewModel::resetSession,
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "重置呼吸轮次"
                        )
                    }
                }
            }
        }

        // Sensory cues card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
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
                        Text("阶段颂钵提示音", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                        Text("吸气与呼气切换时轻鸣空灵钵音", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                    Switch(
                        checked = state.isAudioCueEnabled,
                        onCheckedChange = viewModel::toggleAudioCue
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("闭眼触觉律动", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                        Text("无需看屏幕，凭掌心轻震把握节奏", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }
                    Switch(
                        checked = state.isBreathHapticsEnabled,
                        onCheckedChange = viewModel::toggleBreathHaptics
                    )
                }
            }
        }
    }
}

@Composable
private fun ProtocolOptionChip(
    protocol: BreathingProtocol,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val accent = Color(protocol.accentHex)
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) accent.copy(alpha = 0.16f) else colors.cardSurface,
        border = BorderStroke(1.dp, if (isSelected) accent else colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = protocol.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (isSelected) accent else colors.inkPrimary
            )
            Text(
                text = protocol.ratioLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary
            )
        }
    }
}

@Composable
private fun SacredGeometryBreathCanvas(
    moment: BreathingMoment,
    accentColor: Color,
    secondaryColor: Color,
    isRunning: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension * 0.45f
        val baseRadius = maxRadius * (0.42f + moment.expansionFactor * 0.46f)
        val rotationOffset = (moment.phaseProgress + moment.completedCycles) * 0.45f

        // Soft outer radial aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.25f * (0.5f + moment.expansionFactor * 0.5f)),
                    secondaryColor.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = center,
                radius = maxRadius * 1.15f
            ),
            radius = maxRadius * 1.15f,
            center = center
        )

        // 6 overlapping Flower-of-Life orbital petals
        val petalCount = 6
        val petalSpread = baseRadius * (0.28f + moment.expansionFactor * 0.24f)
        for (i in 0 until petalCount) {
            val angle = rotationOffset + (2.0 * PI * i / petalCount).toFloat()
            val petalCenter = Offset(
                center.x + cos(angle) * petalSpread,
                center.y + sin(angle) * petalSpread
            )
            val petalColor = if (i % 2 == 0) accentColor else secondaryColor
            drawCircle(
                color = petalColor.copy(alpha = if (isRunning) 0.34f else 0.20f),
                radius = baseRadius * 0.62f,
                center = petalCenter,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Core concentric halo rings
        drawCircle(
            color = accentColor.copy(alpha = 0.72f),
            radius = baseRadius * 0.72f,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = secondaryColor.copy(alpha = 0.45f),
            radius = baseRadius * 0.94f,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )

        // Converging/expanding breathing starlight particles
        val particleCount = 18
        val particleRadiusFactor = when (moment.phase) {
            BreathPhase.INHALE -> 1.08f - moment.phaseProgress * 0.48f
            BreathPhase.HOLD_IN -> 0.62f + 0.03f * sin(moment.phaseProgress * 6f)
            BreathPhase.EXHALE -> 0.60f + moment.phaseProgress * 0.50f
            BreathPhase.HOLD_OUT -> 1.05f
        }
        for (p in 0 until particleCount) {
            val angle = (2.0 * PI * p / particleCount).toFloat() - rotationOffset * 0.6f
            val dist = maxRadius * particleRadiusFactor * (0.85f + (p % 3) * 0.08f)
            val dotPos = Offset(
                center.x + cos(angle) * dist,
                center.y + sin(angle) * dist
            )
            drawCircle(
                color = (if (p % 2 == 0) accentColor else Color.White).copy(alpha = 0.65f),
                radius = (2.2f + (p % 2)).dp.toPx(),
                center = dotPos
            )
        }
    }
}
