package com.hemon.taskbrain.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.hemon.taskbrain.data.settings.CardPreset
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.data.settings.ThemeMode
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.TaskBrainCanvas
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.resolveActionDisplayLabel
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.util.TimeUtils

/**
 * 界面 4：双主题设置页
 * - 外观主题三态热切换（跟随系统 / 浅色磨砂 / 深空黑曜石）
 * - 票据卡片自定义（所见即所得实时预览卡 + 虚线槽位点选 ModalBottomSheet + 3 套懒人一键预设）
 * - AI 厂商预设与一键连通测试
 * - 死磕提醒与时区配置
 * - 安卓保活体检与 SAF 备份
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsState,
    isTestingApi: Boolean,
    apiPingResult: ApiPingResult?,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpdateCardSlot: (Int, CardQuickAction) -> Unit,
    onApplyCardPreset: (CardPreset) -> Unit,
    onSelectPreset: (AiProviderPreset) -> Unit,
    onSaveApiConfig: (String, String, String) -> Unit,
    onTestApiConnection: (String, String, String) -> Unit,
    onSetDisableThinking: (Boolean) -> Unit,
    onSetAutoSaveAfterAi: (Boolean) -> Unit,
    onUpdateTimezone: (String) -> Unit,
    onUpdateNagInterval: (Int) -> Unit,
    onUpdateTempFocusDefaultMinutes: (Int) -> Unit,
    onSetQuietHoursForNag: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = context.applicationContext as TaskBrainApp

    var baseUrl by remember(settings.providerId, settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var model by remember(settings.providerId, settings.model) { mutableStateOf(settings.model) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var timezoneInput by remember(settings.timezone) { mutableStateOf(settings.timezone) }

    // 正在配置的槽位（2 或 3，null 表示关闭弹窗）
    var pickingSlotIndex by remember { mutableStateOf<Int?>(null) }

    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick += 1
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

    val smartLabel = remember(settings.timezone) { TimeUtils.computeSmartSnooze(settings.timezone).first }

    TaskBrainCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 顶部栏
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
                    Text("设置与外观", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                    Text("双主题 · 票据自定义 · 纯本地配置", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ==================== 分组 1：浅/深双主题切换 ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.Palette,
                            tint = tokens.semanticIndigo,
                            title = "外观主题",
                            subtitle = "浅色 Apple 清爽冷白磨砂 · 深色黑曜石液态玻璃"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = settings.themeMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .bounceClick { onSetThemeMode(mode) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.14f) else tokens.surfaceSubtle,
                                    border = BorderStroke(0.85.dp, if (selected) tokens.accentBlue else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) tokens.accentBlue else tokens.textPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 分组 2：票据卡片自定义（所见即所得预览 + 3 套预设） ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.Tune,
                            tint = tokens.accentBlue,
                            title = "票据卡片快捷操作",
                            subtitle = "点击下方预览卡的虚线槽位自由替换动作"
                        )

                        // 所见即所得实时预览票据卡
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.7f else 0.9f),
                            border = BorderStroke(0.8.dp, tokens.rimBorderStrong),
                            tonalElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("回复 SF 上线进展", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = tokens.stubImportantBg
                                    ) {
                                        Text(
                                            "85 重点",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.stubImportantFg,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text("▶ 整理进展并同步给大梅哥", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // 槽位 1：永久锁定「完成」
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = tokens.semanticGreen.copy(alpha = 0.16f),
                                        border = BorderStroke(0.6.dp, tokens.semanticGreen.copy(alpha = 0.35f)),
                                        tonalElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Default.Lock, null, tint = tokens.semanticGreen, modifier = Modifier.size(11.dp))
                                            Text("完成", style = MaterialTheme.typography.labelSmall, color = tokens.semanticGreen, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // 槽位 2：虚线可点选
                                    DashedEditableSlotPill(
                                        text = resolveActionDisplayLabel(settings.cardSlot2, smartLabel, false),
                                        onClick = { pickingSlotIndex = 2 }
                                    )

                                    // 槽位 3：虚线可点选
                                    DashedEditableSlotPill(
                                        text = resolveActionDisplayLabel(settings.cardSlot3, smartLabel, false),
                                        onClick = { pickingSlotIndex = 3 }
                                    )
                                }
                            }
                        }

                        // 3 套懒人一键预设
                        Text("一键懒人预设", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CardPreset.entries.forEach { preset ->
                                val isCurrent = settings.cardSlot2 == preset.slot2 && settings.cardSlot3 == preset.slot3
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bounceClick { onApplyCardPreset(preset) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCurrent) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.10f) else tokens.surfaceSubtle.copy(alpha = 0.65f),
                                    border = BorderStroke(if (isCurrent) 1.dp else 0.65.dp, if (isCurrent) tokens.accentBlue else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                preset.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurrent) tokens.accentBlue else tokens.textPrimary
                                            )
                                            Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                        }
                                        if (isCurrent) {
                                            Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 分组 3：AI 大脑与多厂商预设 ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.AutoAwesome,
                            tint = tokens.accentBlue,
                            title = "AI 大脑与厂商预设",
                            subtitle = "一键切换 Base URL 与默认模型"
                        )

                        val presetPairs = listOf(
                            AiProviderPreset.ZHIPU to AiProviderPreset.VOLCENGINE,
                            AiProviderPreset.DEEPSEEK to AiProviderPreset.CUSTOM
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            presetPairs.forEach { (left, right) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

                        Text(settings.providerPreset.modelHint, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)

                        ObsidianTextField(baseUrl, { baseUrl = it }, "Base URL", Modifier.fillMaxWidth())
                        ObsidianTextField(model, { model = it }, "模型名称 / 推理接入点 ID", Modifier.fillMaxWidth())
                        ObsidianTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = "API Key（仅存本机）",
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        "显示/隐藏 Key",
                                        tint = tokens.textSecondary
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .bounceClick { onSaveApiConfig(baseUrl, model, apiKey) },
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.surfaceSubtle,
                                border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Save, null, tint = tokens.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("保存配置", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary, maxLines = 1, softWrap = false)
                                }
                            }

                            Button(
                                onClick = { onTestApiConnection(baseUrl, model, apiKey) },
                                enabled = !isTestingApi,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.accentBlue, contentColor = tokens.onAccent),
                                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isTestingApi) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = tokens.onAccent)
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
                            val tint = if (res.success) tokens.semanticGreen else tokens.semanticUrgent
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

                        ObsidianSwitchRow(
                            title = "关闭思考模式（提速省费）",
                            subtitle = "附带 thinking: disabled，不支持时自动降级重试",
                            checked = settings.disableThinking,
                            onCheckedChange = onSetDisableThinking
                        )
                        ObsidianSwitchRow(
                            title = "单条新备忘自动入库",
                            subtitle = "拆出 ≥2 条或命中更新时仍会弹预览勾选卡防误操作",
                            checked = settings.autoSaveAfterAi,
                            onCheckedChange = onSetAutoSaveAfterAi
                        )
                    }
                }

                // ==================== 分组 4：死磕提醒与时区 ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.NotificationsActive,
                            tint = tokens.semanticWarning,
                            title = "死磕提醒与时区",
                            subtitle = "不完成就持续催办，自动适配冬夏令时"
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ObsidianTextField(timezoneInput, { timezoneInput = it }, "默认时区 (IANA)", Modifier.weight(1f))
                            Surface(
                                modifier = Modifier.bounceClick { onUpdateTimezone(timezoneInput) },
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.accentBlue.copy(alpha = 0.16f),
                                border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.4f)),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = "应用",
                                    color = tokens.accentBlue,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("Europe/Belgrade", "Asia/Shanghai", "Europe/Berlin")) { tz ->
                                val active = settings.timezone == tz
                                Surface(
                                    modifier = Modifier.bounceClick {
                                        timezoneInput = tz
                                        onUpdateTimezone(tz)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) tokens.accentBlue.copy(alpha = 0.18f) else tokens.surfaceSubtle,
                                    border = BorderStroke(0.65.dp, if (active) tokens.accentBlue else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = tz,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) tokens.accentBlue else tokens.textSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Text("未完成任务死磕复催间隔", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 60).forEach { minutes ->
                                val selected = settings.nagIntervalMinutes == minutes
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .bounceClick { onUpdateNagInterval(minutes) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) tokens.accentBlue.copy(alpha = 0.18f) else tokens.surfaceSubtle,
                                    border = BorderStroke(0.75.dp, if (selected) tokens.accentBlue else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$minutes 分钟",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) tokens.accentBlue else tokens.textPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Text("第一要务默认复催时长（双击临时置顶）", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 10, 15, 20, 30).forEach { minutes ->
                                val selected = settings.tempFocusDefaultMinutes == minutes
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .bounceClick { onUpdateTempFocusDefaultMinutes(minutes) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) tokens.semanticWarning.copy(alpha = 0.18f) else tokens.surfaceSubtle,
                                    border = BorderStroke(0.75.dp, if (selected) tokens.semanticWarning else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${minutes}m",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) tokens.semanticWarning else tokens.textPrimary,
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

                // ==================== 分组 5：安卓保活体检 ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.Shield,
                            tint = tokens.semanticGreen,
                            title = "安卓防杀后台保活体检",
                            subtitle = "3 项全绿即可保证锁屏准点死磕不漏催"
                        )
                        HealthCheckRow("通知权限（Android 13+）", "锁屏横幅与 1ms 快捷操作按钮", hasNotifPerm) {
                            openNotificationSettings(context)
                        }
                        HealthCheckRow("精准闹钟权限（Android 12+）", "毫秒级准点唤醒与死磕复催", hasExactAlarmPerm) {
                            openExactAlarmSettings(context)
                        }
                        HealthCheckRow("忽略电池优化白名单", "防止息屏或国产 ROM 杀后台", isIgnoringBattery) {
                            openBatteryOptimizationSettings(context)
                        }
                    }
                }

                // ==================== 分组 6：纯本地 SAF 备份 ====================
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.CloudDone,
                            tint = tokens.semanticIndigo,
                            title = "纯本地数据备份",
                            subtitle = "JSON 备份不含 API Key，支持 v1/v2 无缝恢复"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .bounceClick(onClick = onExportBackup),
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.surfaceSubtle,
                                border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CloudUpload, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("导出备份", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary, maxLines = 1, softWrap = false)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .bounceClick(onClick = onImportBackup),
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.surfaceSubtle,
                                border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CloudDownload, null, tint = tokens.semanticGreen, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("导入恢复", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // 槽位动作选择 BottomSheet
    pickingSlotIndex?.let { slotIdx ->
        val currentAction = if (slotIdx == 2) settings.cardSlot2 else settings.cardSlot3
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { pickingSlotIndex = null },
            sheetState = sheetState,
            containerColor = tokens.surfaceCardElevated,
            scrimColor = MaterialTheme.colorScheme.scrim,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "选择票据卡「槽位 $slotIdx」动作",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                CardQuickAction.entries.forEach { action ->
                    val selected = action == currentAction
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick {
                                onUpdateCardSlot(slotIdx, action)
                                pickingSlotIndex = null
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f) else tokens.surfaceCard,
                        border = BorderStroke(if (selected) 1.dp else 0.7.dp, if (selected) tokens.accentBlue else tokens.rimBorder),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) tokens.accentBlue else tokens.textPrimary
                                )
                                Text(
                                    text = action.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun DashedEditableSlotPill(
    text: String,
    onClick: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .clip(RoundedCornerShape(999.dp))
            .background(tokens.surfaceCard)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = tokens.accentBlue.copy(alpha = 0.75f),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tokens.accentBlue,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun shortPresetTitle(preset: AiProviderPreset): String = when (preset) {
    AiProviderPreset.ZHIPU -> "智谱 AI"
    AiProviderPreset.VOLCENGINE -> "火山方舟 / 豆包"
    AiProviderPreset.DEEPSEEK -> "DeepSeek"
    AiProviderPreset.CUSTOM -> "自定义 OpenAI"
}

@Composable
private fun CardGroupHeader(icon: ImageVector, tint: Color, title: String, subtitle: String) {
    val tokens = LocalTaskBrainTokens.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ObsidianIconSquircle(icon = icon, tint = tint, size = 36.dp, iconSize = 19.dp)
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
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
    val tokens = LocalTaskBrainTokens.current
    Surface(
        modifier = modifier.bounceClick(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.12f) else tokens.surfaceSubtle.copy(alpha = 0.65f),
        border = BorderStroke(if (selected) 1.dp else 0.65.dp, if (selected) tokens.accentBlue else tokens.rimBorder),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) tokens.accentBlue else tokens.textPrimary,
                maxLines = 1,
                softWrap = false
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted, maxLines = 1, softWrap = false)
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
    val tokens = LocalTaskBrainTokens.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = tokens.accentBlue,
                uncheckedThumbColor = tokens.textSecondary,
                uncheckedTrackColor = tokens.surfaceSubtle
            )
        )
    }
}

@Composable
private fun HealthCheckRow(title: String, subtitle: String, passed: Boolean, onAction: () -> Unit) {
    val tokens = LocalTaskBrainTokens.current
    val statusColor = if (passed) tokens.semanticGreen else tokens.semanticUrgent
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(statusColor))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            modifier = Modifier.bounceClick(onClick = onAction),
            shape = RoundedCornerShape(999.dp),
            color = statusColor.copy(alpha = 0.14f),
            border = BorderStroke(0.6.dp, statusColor.copy(alpha = 0.35f)),
            tonalElevation = 0.dp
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
    runCatching { context.startActivity(directIntent) }.onFailure {
        val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
