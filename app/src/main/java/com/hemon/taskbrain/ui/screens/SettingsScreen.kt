package com.hemon.taskbrain.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hemon.taskbrain.TaskBrainApp
import com.hemon.taskbrain.ai.ApiPingResult
import com.hemon.taskbrain.data.settings.AiProviderPreset
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.ui.components.ObsidianCanvas
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.theme.ObsidianColors

/**
 * 界面 4：深空黑曜石 · 设置、多厂商 API 连通测试、防杀后台保活体检与 SAF 备份
 * 严格遵循无内部横线的 Inset Grouped 大圆角分组卡片，所有按钮与胶囊单行永不折行。
 */
@Composable
fun SettingsScreen(
    settings: SettingsState,
    isTestingApi: Boolean,
    apiPingResult: ApiPingResult?,
    onBack: () -> Unit,
    onSelectPreset: (AiProviderPreset) -> Unit,
    onSaveApiConfig: (String, String, String) -> Unit,
    onTestApiConnection: (String, String, String) -> Unit,
    onSetDisableThinking: (Boolean) -> Unit,
    onSetAutoSaveAfterAi: (Boolean) -> Unit,
    onUpdateTimezone: (String) -> Unit,
    onUpdateNagInterval: (Int) -> Unit,
    onSetQuietHoursForNag: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = context.applicationContext as TaskBrainApp

    var baseUrl by remember(settings.providerId, settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var model by remember(settings.providerId, settings.model) { mutableStateOf(settings.model) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var timezoneInput by remember(settings.timezone) { mutableStateOf(settings.timezone) }

    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var hasNotifPerm by remember { mutableStateOf(false) }
    var hasExactAlarmPerm by remember { mutableStateOf(false) }
    var isIgnoringBattery by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTick) {
        hasNotifPerm = app.notificationHelper.hasNotificationPermission()
        hasExactAlarmPerm = app.reminderScheduler.canScheduleExactAlarms()
        isIgnoringBattery = checkBatteryOptimizationIgnored(context)
    }

    ObsidianCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 自定义顶部导航栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ObsidianGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    onClick = onBack
                )
                Column {
                    Text(
                        text = "设置与保活体检",
                        style = MaterialTheme.typography.titleLarge,
                        color = ObsidianColors.TextPrimary
                    )
                    Text(
                        text = "纯本地配置 · API Key 仅存本机沙盒",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianColors.TextSecondary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ==================== 分组 1：AI 大脑与多厂商预设 ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.AutoAwesome,
                            tint = ObsidianColors.AccentBlue,
                            title = "AI 大脑与厂商预设",
                            subtitle = "一键切换 Base URL 与默认模型"
                        )

                        // 2×2 整齐双行预设卡片（杜绝不规则换行）
                        val presetPairs = listOf(
                            AiProviderPreset.ZHIPU to AiProviderPreset.VOLCENGINE,
                            AiProviderPreset.DEEPSEEK to AiProviderPreset.CUSTOM
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            presetPairs.forEach { (left, right) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ProviderPresetCard(
                                        title = shortPresetTitle(left),
                                        subtitle = left.defaultModel.ifBlank { "自由配置" },
                                        selected = settings.providerId == left.id,
                                        onClick = { onSelectPreset(left) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ProviderPresetCard(
                                        title = shortPresetTitle(right),
                                        subtitle = right.defaultModel.ifBlank { "自由配置" },
                                        selected = settings.providerId == right.id,
                                        onClick = { onSelectPreset(right) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Text(
                            text = settings.providerPreset.modelHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianColors.TextSecondary
                        )

                        ObsidianTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = "Base URL",
                            modifier = Modifier.fillMaxWidth()
                        )
                        ObsidianTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = "模型名称 / 推理接入点 ID",
                            modifier = Modifier.fillMaxWidth()
                        )
                        ObsidianTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = "API Key（仅存本机）",
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "显示/隐藏 Key",
                                        tint = ObsidianColors.TextSecondary
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 单行等宽双按钮（绝不折行）
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSaveApiConfig(baseUrl, model, apiKey) },
                                shape = RoundedCornerShape(999.dp),
                                color = ObsidianColors.SurfaceSubtle,
                                border = BorderStroke(0.75.dp, ObsidianColors.RimBorderStrong)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Save, null, tint = ObsidianColors.TextPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "保存配置",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ObsidianColors.TextPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Button(
                                onClick = { onTestApiConnection(baseUrl, model, apiKey) },
                                enabled = !isTestingApi,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ObsidianColors.AccentBlue,
                                    contentColor = Color(0xFF041426)
                                ),
                                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isTestingApi) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF041426)
                                    )
                                } else {
                                    Icon(Icons.Default.NetworkCheck, null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isTestingApi) "测试中..." else "测试连通性",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        apiPingResult?.let { res ->
                            val tint = if (res.success) ObsidianColors.SemanticGreen else ObsidianColors.SemanticUrgent
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tint.copy(alpha = 0.14f),
                                border = BorderStroke(0.6.dp, tint.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = res.message,
                                    color = tint,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        ObsidianSwitchRow(
                            title = "关闭思考模式（提速省费）",
                            subtitle = "附带 thinking: disabled，不支持时自动降级重试",
                            checked = settings.disableThinking,
                            onCheckedChange = onSetDisableThinking
                        )
                        ObsidianSwitchRow(
                            title = "AI 解析后直接自动入库",
                            subtitle = "关闭则先展示预览卡片，微调后确认入库",
                            checked = settings.autoSaveAfterAi,
                            onCheckedChange = onSetAutoSaveAfterAi
                        )
                    }
                }

                // ==================== 分组 2：死磕提醒与时区 ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.NotificationsActive,
                            tint = ObsidianColors.SemanticWarning,
                            title = "死磕提醒与时区",
                            subtitle = "不完成就持续催办，自动适配冬夏令时"
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ObsidianTextField(
                                value = timezoneInput,
                                onValueChange = { timezoneInput = it },
                                label = "默认时区 (IANA)",
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                modifier = Modifier.clickable { onUpdateTimezone(timezoneInput) },
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianColors.AccentBlue.copy(alpha = 0.16f),
                                border = BorderStroke(0.75.dp, ObsidianColors.AccentBlue.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "应用",
                                    color = ObsidianColors.AccentBlue,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                                )
                            }
                        }

                        // 横向滚动常用时区胶囊（零空白断层、不挤占）
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("Europe/Belgrade", "Asia/Shanghai", "Europe/Berlin")) { tz ->
                                val active = settings.timezone == tz
                                Surface(
                                    modifier = Modifier.clickable {
                                        timezoneInput = tz
                                        onUpdateTimezone(tz)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) ObsidianColors.AccentBlue.copy(alpha = 0.18f) else ObsidianColors.SurfaceSubtle,
                                    border = BorderStroke(
                                        0.6.dp,
                                        if (active) ObsidianColors.AccentBlue else ObsidianColors.RimBorder
                                    )
                                ) {
                                    Text(
                                        text = tz,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) ObsidianColors.AccentBlue else ObsidianColors.TextSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "未完成任务死磕复催间隔",
                            style = MaterialTheme.typography.labelMedium,
                            color = ObsidianColors.TextSecondary
                        )

                        // 三列等宽单行复催间隔（绝不折行）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(15, 30, 60).forEach { minutes ->
                                val selected = settings.nagIntervalMinutes == minutes
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onUpdateNagInterval(minutes) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) ObsidianColors.AccentBlue.copy(alpha = 0.18f) else ObsidianColors.SurfaceSubtle,
                                    border = BorderStroke(
                                        0.75.dp,
                                        if (selected) ObsidianColors.AccentBlue else ObsidianColors.RimBorder
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${minutes} 分钟",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) ObsidianColors.AccentBlue else ObsidianColors.TextPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        ObsidianSwitchRow(
                            title = "仅自动复催启用夜间静默",
                            subtitle = "自动复催落 23:30–08:30 挂起至 09:00；晚间显式首次提醒不受限",
                            checked = settings.quietHoursForNag,
                            onCheckedChange = onSetQuietHoursForNag
                        )
                    }
                }

                // ==================== 分组 3：安卓防杀后台保活体检 ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.Shield,
                            tint = ObsidianColors.SemanticGreen,
                            title = "安卓防杀后台保活体检",
                            subtitle = "3 项全绿即可保证锁屏准点死磕不漏催"
                        )

                        HealthCheckRow(
                            title = "通知权限（Android 13+）",
                            subtitle = "锁屏横幅与 1ms 快捷操作按钮",
                            passed = hasNotifPerm,
                            onAction = { openNotificationSettings(context) }
                        )
                        HealthCheckRow(
                            title = "精准闹钟权限（Android 12+）",
                            subtitle = "毫秒级准点唤醒与死磕复催",
                            passed = hasExactAlarmPerm,
                            onAction = { openExactAlarmSettings(context) }
                        )
                        HealthCheckRow(
                            title = "忽略电池优化白名单",
                            subtitle = "防止息屏或国产 ROM 杀后台",
                            passed = isIgnoringBattery,
                            onAction = { openBatteryOptimizationSettings(context) }
                        )
                    }
                }

                // ==================== 分组 4：纯本地 SAF 数据备份 ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.CloudDone,
                            tint = ObsidianColors.SemanticIndigo,
                            title = "纯本地数据备份",
                            subtitle = "随时通过系统文件选择器导出/恢复 JSON"
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onExportBackup),
                                shape = RoundedCornerShape(999.dp),
                                color = ObsidianColors.SurfaceSubtle,
                                border = BorderStroke(0.75.dp, ObsidianColors.RimBorderStrong)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CloudUpload, null, tint = ObsidianColors.AccentBlue, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "导出备份",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ObsidianColors.TextPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onImportBackup),
                                shape = RoundedCornerShape(999.dp),
                                color = ObsidianColors.SurfaceSubtle,
                                border = BorderStroke(0.75.dp, ObsidianColors.RimBorderStrong)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CloudDownload, null, tint = ObsidianColors.SemanticGreen, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "导入恢复",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ObsidianColors.TextPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

private fun shortPresetTitle(preset: AiProviderPreset): String = when (preset) {
    AiProviderPreset.ZHIPU -> "智谱 AI"
    AiProviderPreset.VOLCENGINE -> "火山方舟 / 豆包"
    AiProviderPreset.DEEPSEEK -> "DeepSeek"
    AiProviderPreset.CUSTOM -> "自定义 OpenAI"
}

@Composable
private fun CardGroupHeader(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ObsidianIconSquircle(icon = icon, tint = tint, size = 36.dp, iconSize = 19.dp)
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ObsidianColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianColors.TextSecondary
            )
        }
    }
}

@Composable
private fun ProviderPresetCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ObsidianColors.AccentBlue.copy(alpha = 0.16f) else ObsidianColors.SurfaceSubtle.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.6.dp,
            color = if (selected) ObsidianColors.AccentBlue else ObsidianColors.RimBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) ObsidianColors.AccentBlue else ObsidianColors.TextPrimary,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianColors.TextMuted,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ObsidianSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = ObsidianColors.TextPrimary, fontWeight = FontWeight.Medium)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = ObsidianColors.TextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ObsidianColors.AccentBlue,
                uncheckedThumbColor = ObsidianColors.TextSecondary,
                uncheckedTrackColor = ObsidianColors.SurfaceSubtle
            )
        )
    }
}

@Composable
private fun HealthCheckRow(
    title: String,
    subtitle: String,
    passed: Boolean,
    onAction: () -> Unit
) {
    val statusColor = if (passed) ObsidianColors.SemanticGreen else ObsidianColors.SemanticUrgent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = ObsidianColors.TextPrimary, fontWeight = FontWeight.Medium)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = ObsidianColors.TextSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            modifier = Modifier.clickable(onClick = onAction),
            shape = RoundedCornerShape(999.dp),
            color = statusColor.copy(alpha = 0.14f),
            border = BorderStroke(0.6.dp, statusColor.copy(alpha = 0.35f))
        ) {
            Text(
                text = if (passed) "已开启" else "去开启",
                color = statusColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

private fun checkBatteryOptimizationIgnored(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openExactAlarmSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(intent) }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(directIntent)
    }.onFailure {
        val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
