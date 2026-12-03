package com.somnia.orbit.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.somnia.orbit.domain.model.ThemeMode
import com.somnia.orbit.ui.theme.LocalAppColors

/**
 * Settings screen configuring night visual shields, audio fade behavior, and offline privacy controls.
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "返回",
                    tint = colors.inkPrimary
                )
            }
            Text(
                text = "夜视与助眠偏好",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.inkPrimary
            )
        }

        state.statusBannerMessage?.let { banner ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.accentSoft,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Theme & Night Shield card
        SettingsCard(title = "视觉与护眼模式") {
            Text(
                text = "主题色彩",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ThemeMode.DARK to "暗夜星穹",
                    ThemeMode.LIGHT to "晨曦微光",
                    ThemeMode.SYSTEM to "跟随系统"
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = state.selectedThemeMode == mode,
                        onClick = { viewModel.selectThemeMode(mode) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accentSoft,
                            selectedLabelColor = colors.accent
                        )
                    )
                }
            }

            SettingsSwitchRow(
                title = "OLED 极夜纯黑画布",
                subtitle = "暗色模式下采用 #000000 纯黑背景以极致省电护眼",
                checked = state.isOledBlackEnabled,
                onCheckedChange = viewModel::setOledBlackEnabled
            )
            SettingsSwitchRow(
                title = "琥珀防蓝光夜灯滤镜",
                subtitle = "全界面叠加暖琥珀柔光层，避免夜间蓝光干扰睡意",
                checked = state.isNightAmberEnabled,
                onCheckedChange = viewModel::setNightAmberEnabled
            )
            SettingsSwitchRow(
                title = "定时结束前 2 分钟渐暗屏幕",
                subtitle = "伴随声音渐弱同步降低画面亮度",
                checked = state.isAutoDimOnTimerEnabled,
                onCheckedChange = viewModel::setAutoDimOnTimerEnabled
            )
        }

        // Sound & Tactile Feedback
        SettingsCard(title = "声场与触觉交互") {
            Text(
                text = "默认渐弱淡出时长",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30 to "30 秒", 60 to "60 秒", 180 to "3 分钟").forEach { (sec, label) ->
                    FilterChip(
                        selected = state.defaultFadeSeconds == sec,
                        onClick = { viewModel.setDefaultFadeSeconds(sec) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accentSoft,
                            selectedLabelColor = colors.accent
                        )
                    )
                }
            }
            SettingsSwitchRow(
                title = "界面轻触震动反馈",
                subtitle = "拨动声轨与放飞星灯时的细腻震感",
                checked = state.isHapticsEnabled,
                onCheckedChange = viewModel::setHapticsEnabled
            )
            SettingsSwitchRow(
                title = "呼吸冥想闭眼震动提示",
                subtitle = "吸气/呼气切换时的柔和掌心律动",
                checked = state.isBreathHapticsEnabled,
                onCheckedChange = viewModel::setBreathHapticsEnabled
            )
        }

        // Offline Data & Privacy
        SettingsCard(title = "离线数据与隐私") {
            Text(
                text = "Somnia 星穹助眠内置纯正 Kotlin 实时 DSP 音频合成引擎与本地 Room 数据库，所有混音、呼吸引导与梦境日记 100% 离线运行于你的设备，绝不上传任何睡眠隐私。",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::restoreStarterSamples,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("恢复示例日记")
                }
                OutlinedButton(
                    onClick = viewModel::openClearDataDialog,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.danger)
                ) {
                    Text("清空档案数据")
                }
            }
        }

        Spacer(modifier = Modifier.height(36.dp))
    }

    if (state.isConfirmClearDialogOpen) {
        AlertDialog(
            onDismissRequest = viewModel::closeClearDataDialog,
            containerColor = colors.cardSurface,
            title = { Text("确认清空睡眠档案？", color = colors.inkPrimary) },
            text = {
                Text(
                    "这将删除所有本地梦境日记并重置星座解锁进度，自定义混音将保留。",
                    color = colors.inkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::clearAllDreamData,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger)
                ) {
                    Text("确认清空")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeClearDataDialog) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = colors.inkPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
