package com.hemon.taskbrain.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hemon.taskbrain.TaskBrainApp
import com.hemon.taskbrain.ai.ApiPingResult
import com.hemon.taskbrain.data.settings.AiProviderPreset
import com.hemon.taskbrain.data.settings.CardPreset
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.data.settings.ReminderSoundMode
import com.hemon.taskbrain.data.settings.SavedAiProfile
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.data.settings.TagCeramicPalette
import com.hemon.taskbrain.data.settings.ThemeMode
import com.hemon.taskbrain.data.settings.TodayLeftSwipeAction
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianInWindowBottomSheet
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.components.resolveActionDisplayLabel
import com.hemon.taskbrain.BuildConfig
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.viewmodel.AppUpdateUiState
import com.hemon.taskbrain.util.TimeUtils

/**
 * 界面 4：双主题设置页
 * - 外观主题三态热切换（跟随系统 / 浅色磨砂 / 深空黑曜石）
 * - 票据卡片自定义（所见即所得实时预览卡 + 虚线槽位点选 ModalBottomSheet + 3 套懒人一键预设）
 * - AI 厂商预设与一键连通测试
 * - 死磕提醒与时区配置
 * - 安卓保活体检与 SAF 备份
 */
@Composable
fun SettingsScreen(
    settings: SettingsState,
    systemTimezoneId: String = java.time.ZoneId.systemDefault().id,
    isTestingApi: Boolean,
    apiPingResult: ApiPingResult?,
    updateState: AppUpdateUiState,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpdateCardSlot: (Int, CardQuickAction) -> Unit,
    onSetTodayLeftSwipeAction: (TodayLeftSwipeAction) -> Unit = {},
    onSetLeftSwipeWheelEnabled: (Boolean) -> Unit = {},
    onUpdateLeftSwipeWheelSlot: (Int, TodayLeftSwipeAction) -> Unit = { _, _ -> },
    onApplyCardPreset: (CardPreset) -> Unit,
    onSelectPreset: (AiProviderPreset) -> Unit,
    onSaveApiConfig: (String, String, String) -> Unit,
    onSaveAiProfile: (String, String, String, String, String, Boolean, String?) -> Unit = { _, _, _, _, _, _, _ -> },
    onSelectAiProfile: (String) -> Unit = {},
    onDeleteAiProfile: (String) -> Unit = {},
    onTestApiConnection: (String, String, String) -> Unit,
    onSetDisableThinking: (Boolean) -> Unit,
    onSetAutoSaveAfterAi: (Boolean) -> Unit,
    onUpdateTimezone: (String) -> Unit,
    onUpdateNagInterval: (Int) -> Unit,
    onUpdateTempFocusDefaultMinutes: (Int) -> Unit,
    onSetQuietHoursForNag: (Boolean) -> Unit,
    onUpdateQuietHoursWindow: (Int, Int) -> Unit,
    onUpdateWeekendQuietHoursWindow: (Int, Int) -> Unit,
    onAddCustomHoliday: (String) -> Unit,
    onRemoveCustomHoliday: (String) -> Unit,
    onSetReminderSoundMode: (ReminderSoundMode) -> Unit,
    onPreviewReminderSound: (ReminderSoundMode) -> Unit,
    onScheduleTestBackgroundReminder: () -> Unit = {},
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCheckAppUpdate: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onRetryFallbackInstall: () -> Unit = {},
    onOpenReleaseInBrowser: () -> Unit = {},
    onUpdateGithubToken: (String) -> Unit,
    onUpdateTagColorConfig: (String, Boolean, TagCeramicPalette, Long?) -> Unit,
    onRandomizeTagColor: (String) -> Unit = {},
    isCheckingBalance: Boolean = false,
    balanceStatusMessage: String? = null,
    isProbingModels: Boolean = false,
    modelProbeMessage: String? = null,
    onCheckApiBalance: () -> Unit = {},
    onUpdateLowBalanceAlertEnabled: (Boolean) -> Unit = {},
    onUpdateLowBalanceThreshold: (Double) -> Unit = {},
    onProbeOfficialModels: () -> Unit = {},
    onUpdateModelProbeIntervalHours: (Int) -> Unit = {},
    onApplyDiscoveredModel: (String) -> Unit = {},
    onDismissPendingNewModels: () -> Unit = {}
) {
    val tokens = LocalTaskBrainTokens.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = context.applicationContext as TaskBrainApp

    var baseUrl by remember(settings.providerId, settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var model by remember(settings.providerId, settings.model) { mutableStateOf(settings.model) }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var githubTokenInput by remember(settings.githubToken) { mutableStateOf(settings.githubToken) }
    var customNagExpanded by remember { mutableStateOf(false) }
    var customNagInput by remember(settings.nagIntervalMinutes) { mutableStateOf(settings.nagIntervalMinutes.toString()) }
    var showTimezonePickerSheet by remember { mutableStateOf(false) }
    var timezoneSearchQuery by remember { mutableStateOf("") }

    val activeProfile = remember(settings.savedAiProfiles, settings.activeAiProfileId) {
        settings.savedAiProfiles.firstOrNull { it.id == settings.activeAiProfileId }
    }
    var profileNameInput by remember(activeProfile?.id, settings.providerId, settings.model) {
        mutableStateOf(
            activeProfile?.name ?: "${shortPresetTitle(settings.providerPreset)} · ${settings.model.ifBlank { "默认" }}"
        )
    }
    var showAiConfigDrawer by remember { mutableStateOf(false) }
    var aiProfileDropdownExpanded by remember { mutableStateOf(false) }
    var aiProviderDropdownExpanded by remember { mutableStateOf(false) }
    var soundDropdownExpanded by remember { mutableStateOf(false) }

    // 正在配置的槽位（2 或 3，null 表示关闭弹窗）
    var pickingSlotIndex by remember { mutableStateOf<Int?>(null) }
    var pickingTodayLeftSwipe by remember { mutableStateOf(false) }
    // 正在配置的左滑轮盘槽位（0=上弧，1=正左，2=下弧，null=关闭）
    var pickingWheelSlotIndex by remember { mutableStateOf<Int?>(null) }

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

    // 全局唯一极光由 MainActivity 顶层 TaskBrainCanvas 承接，设置页透明叠加不断层
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clearFocusOnTapOutside()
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
                    Text("设置", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                    Text("主题外观、AI 模型、提醒偏好与版本更新", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ==================== 分组 1：浅/深双主题切换 ====================
                item(key = "settings_theme") {
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.Palette,
                            tint = tokens.semanticIndigo,
                            title = "外观主题",
                            subtitle = "浅色清爽 / 深色护眼，支持自动跟随系统"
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
                }

                // ==================== 分组 1.5：标签自动标色与配色（默认折叠） ====================
                item(key = "settings_tags") {
                val autoColorEnabledCount = settings.customTags.count { settings.resolveTagColorConfig(it).autoColor }
                CollapsibleSettingsCard(
                    icon = Icons.Default.Tune,
                    tint = tokens.accentBlue,
                    title = "标签自动标色与配色",
                    subtitle = "共 ${settings.customTags.size} 个标签 · 已启用自动标色 $autoColorEnabledCount 个"
                ) {
                        settings.customTags.forEach { tag ->
                            val cfg = settings.resolveTagColorConfig(tag)
                            val previewColor = Color(cfg.resolveColorHex(tokens.isDark))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.52f else 0.72f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(if (cfg.autoColor) previewColor else tokens.textMuted.copy(alpha = 0.45f))
                                        )
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.textPrimary
                                        )
                                        if (tag == "发邮件") {
                                            Text(
                                                text = "AI优先",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = previewColor
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = cfg.autoColor,
                                        onCheckedChange = { enabled ->
                                            onUpdateTagColorConfig(tag, enabled, cfg.palette, cfg.customColorHex)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = previewColor
                                        )
                                    )
                                }
                                if (cfg.autoColor) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TagCeramicPalette.entries.forEach { pal ->
                                            val palColor = Color(if (tokens.isDark) pal.darkColorHex else pal.lightColorHex)
                                            val selected = cfg.customColorHex == null && cfg.palette == pal
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .bounceClick {
                                                        onUpdateTagColorConfig(tag, true, pal, null)
                                                    }
                                                    .clip(CircleShape)
                                                    .background(palColor.copy(alpha = if (selected) 1f else 0.45f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = pal.label,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = if (cfg.customColorHex != null) "256色谱" else cfg.palette.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = previewColor
                                        )
                                    }
                                    TagSpectrumSliderBar(
                                        currentDarkHex = cfg.baseDarkHex,
                                        onPickDarkHex = { newHex ->
                                            onUpdateTagColorConfig(tag, true, cfg.palette, newHex)
                                        },
                                        onRandomize = { onRandomizeTagColor(tag) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                }
                }

                // ==================== 分组 2：票据卡片自定义（默认折叠） ====================
                item(key = "settings_card_slots") {
                val leftSummary = if (settings.leftSwipeWheelEnabled) "3槽轮盘" else settings.todayLeftSwipeAction.label
                CollapsibleSettingsCard(
                    icon = Icons.Default.Tune,
                    tint = tokens.accentBlue,
                    title = "任务卡片按钮与滑动手势",
                    subtitle = "左滑 $leftSummary · 按钮 完成 / ${settings.cardSlot2.label}"
                ) {
                        // ==================== ① 左右滑手势（所见即所得弧形直配） ====================
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.7f else 0.9f),
                            border = BorderStroke(0.8.dp, tokens.rimBorderStrong),
                            tonalElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 标题行 + 左滑模式唯一总开关（消除多余重复卡片）
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "① 左右滑手势",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(tokens.surfaceCard)
                                            .padding(2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        listOf(true to "3槽轮盘", false to "单动作").forEach { (wheelMode, label) ->
                                            val active = settings.leftSwipeWheelEnabled == wheelMode
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(
                                                        if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
                                                        else Color.Transparent
                                                    )
                                                    .clickable { onSetLeftSwipeWheelEnabled(wheelMode) }
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (active) tokens.accentBlue else tokens.textSecondary,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                // 固定规则单行条：右滑永远为完成，不与左滑配置按钮抢焦点
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.12f else 0.08f))
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Lock, null, tint = tokens.semanticGreen, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = "右滑固定",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    Text(
                                        text = "撕票移入完成 →",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.semanticGreen
                                    )
                                }

                                if (settings.leftSwipeWheelEnabled) {
                                    // 所见即所得竖向大拇指弧形示意：左侧模拟左滑卡片，右侧竖排 3 枚可点改槽位（与真实手势 1:1 同向）
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // 左侧：模拟向左滑出的任务卡
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(13.dp),
                                            color = tokens.surfaceCard,
                                            border = BorderStroke(0.75.dp, tokens.rimBorder),
                                            tonalElevation = 0.dp
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "← 左滑唤出轮盘",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.textPrimary,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "上下轻扫选槽 · 松手投递",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "拖回右侧即取消",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.textMuted,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        // 右侧：与真实手势一致的竖向弧形 3 槽（点哪个槽直接改哪个）
                                        val dirBadges = listOf("↗", "←", "↘")
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            settings.leftSwipeWheelSlots.take(3).forEachIndexed { idx, action ->
                                                val arcEndPad = if (idx == 1) 0.dp else 6.dp
                                                Surface(
                                                    modifier = Modifier
                                                        .padding(end = arcEndPad)
                                                        .bounceClick { pickingWheelSlotIndex = idx },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                                                    border = BorderStroke(0.9.dp, tokens.accentBlue.copy(alpha = 0.52f)),
                                                    tonalElevation = 0.dp
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = dirBadges[idx],
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = tokens.accentBlue.copy(alpha = 0.78f),
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = action.shortWheelLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = tokens.accentBlue,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.ArrowDropDown,
                                                            contentDescription = "修改该槽位",
                                                            tint = tokens.accentBlue.copy(alpha = 0.85f),
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = "点击右侧任意槽位即可替换 · 「全部」页直滑默认排到今天",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                } else {
                                    // 单动作模式：唯一清晰的左滑选择行
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bounceClick { pickingTodayLeftSwipe = true },
                                        shape = RoundedCornerShape(12.dp),
                                        color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.14f else 0.09f),
                                        border = BorderStroke(0.9.dp, tokens.accentBlue.copy(alpha = 0.45f)),
                                        tonalElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "← 左滑触发动作（点此更换）",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.textSecondary
                                                )
                                                Text(
                                                    text = settings.todayLeftSwipeAction.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tokens.accentBlue
                                                )
                                            }
                                            Icon(Icons.Default.ArrowDropDown, null, tint = tokens.accentBlue, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Text(
                                        text = "「今日」页按上方设定执行 · 「全部」页左滑固定排到今天",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                }
                            }
                        }

                        // ==================== ② 展开卡片后的快捷按钮 ====================
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "② 展开卡片后的快捷按钮",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "点虚线按钮可替换",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted
                            )
                        }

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
                                    Text("提交本月报销单", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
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
                                Text("▶ 核对发票明细并发送邮件", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)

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
                        Text("常用按钮组合", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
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

                // ==================== 分组 3：AI 模型配置（抽拉式 + 下拉多套配置切换） ====================
                item(key = "settings_ai") {
                val balSummary = settings.lastKnownBalance?.let { " · 余额 ${"%.2f".format(it)}" } ?: ""
                val newModelSummary = if (settings.pendingNewModels.isNotEmpty()) " · 发现新模型" else ""
                val currentProfileLabel = activeProfile?.name
                    ?: "${shortPresetTitle(settings.providerPreset)} · ${settings.model.ifBlank { "未配置" }}"
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.AutoAwesome,
                            tint = tokens.accentBlue,
                            title = "AI 模型配置",
                            subtitle = "$currentProfileLabel$balSummary$newModelSummary"
                        )

                        // 下拉切换已保存的多套 AI 配置方案
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick {
                                    if (settings.savedAiProfiles.isNotEmpty()) {
                                        aiProfileDropdownExpanded = !aiProfileDropdownExpanded
                                    } else {
                                        showAiConfigDrawer = true
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.65f else 0.88f),
                            border = BorderStroke(
                                0.8.dp,
                                if (aiProfileDropdownExpanded) tokens.accentBlue.copy(alpha = 0.55f) else tokens.rimBorderStrong
                            ),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (settings.savedAiProfiles.isEmpty()) "尚未保存配置方案（点击下方抽拉面板新建）" else currentProfileLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (settings.savedAiProfiles.isEmpty()) {
                                            "可保存多套 API 方案，随时下拉一键切换"
                                        } else {
                                            "已保存 ${settings.savedAiProfiles.size} 套方案 · 点击下拉切换"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (aiProfileDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "展开配置列表",
                                    tint = tokens.accentBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // 原地平滑下拉列表：一键秒切多套已保存配置或删除
                        AnimatedVisibility(
                            visible = aiProfileDropdownExpanded && settings.savedAiProfiles.isNotEmpty(),
                            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                settings.savedAiProfiles.forEach { profile ->
                                    val selected = profile.id == settings.activeAiProfileId
                                    val presetTitle = shortPresetTitle(AiProviderPreset.fromId(profile.providerId))
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bounceClick {
                                                onSelectAiProfile(profile.id)
                                                aiProfileDropdownExpanded = false
                                            },
                                        shape = RoundedCornerShape(13.dp),
                                        color = if (selected) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f) else tokens.surfaceCard,
                                        border = BorderStroke(
                                            if (selected) 1.dp else 0.65.dp,
                                            if (selected) tokens.accentBlue else tokens.rimBorder
                                        ),
                                        tonalElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 13.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = profile.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (selected) tokens.accentBlue else tokens.textPrimary,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "$presetTitle · ${profile.model.ifBlank { "默认模型" }}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                            if (selected) {
                                                Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(17.dp))
                                            }
                                            IconButton(
                                                onClick = { onDeleteAiProfile(profile.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "删除配置方案",
                                                    tint = tokens.textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 底部双入口：拉出编辑抽屉 / 新建一套配置
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .bounceClick {
                                        aiProfileDropdownExpanded = false
                                        showAiConfigDrawer = true
                                    },
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f),
                                border = BorderStroke(0.8.dp, tokens.accentBlue.copy(alpha = 0.45f)),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Tune, null, tint = tokens.accentBlue, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "抽拉配置 / 多方案管理",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accentBlue,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
                }

                // ==================== 分组 4：提醒与音效（独立模块，11 款音效下拉试听） ====================
                item(key = "settings_reminder_sound") {
                CollapsibleSettingsCard(
                    icon = Icons.Default.NotificationsActive,
                    tint = tokens.semanticWarning,
                    title = "提醒与音效",
                    subtitle = "${settings.reminderSoundMode.label} · 复催 ${settings.nagIntervalMinutes}m · 专注 ${settings.tempFocusDefaultMinutes}m"
                ) {
                        // 1. 提醒音效下拉选择器（支持展开试听与一键切换）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("提醒音效（共 ${ReminderSoundMode.entries.size} 款）", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                            Row(
                                modifier = Modifier
                                    .bounceClick { onPreviewReminderSound(settings.reminderSoundMode) }
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.accentBlue.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.VolumeUp, null, tint = tokens.accentBlue, modifier = Modifier.size(13.dp))
                                Text("试听当前", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = tokens.accentBlue)
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick { soundDropdownExpanded = !soundDropdownExpanded },
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.65f else 0.88f),
                            border = BorderStroke(
                                0.8.dp,
                                if (soundDropdownExpanded) tokens.accentBlue.copy(alpha = 0.55f) else tokens.rimBorderStrong
                            ),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = settings.reminderSoundMode.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Text(
                                        text = settings.reminderSoundMode.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (soundDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "展开音效列表",
                                    tint = tokens.accentBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = soundDropdownExpanded,
                            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReminderSoundMode.entries.forEach { mode ->
                                    val selected = settings.reminderSoundMode == mode
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bounceClick {
                                                onSetReminderSoundMode(mode)
                                            },
                                        shape = RoundedCornerShape(13.dp),
                                        color = if (selected) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f) else tokens.surfaceCard,
                                        border = BorderStroke(
                                            if (selected) 1.dp else 0.65.dp,
                                            if (selected) tokens.accentBlue else tokens.rimBorder
                                        ),
                                        tonalElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 13.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (selected) tokens.accentBlue else tokens.textPrimary
                                                )
                                                Text(
                                                    text = mode.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.textSecondary
                                                )
                                            }
                                            if (selected) {
                                                Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp))
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.surfaceSubtle.copy(alpha = 0.8f))
                                                    .bounceClick { onPreviewReminderSound(mode) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.VolumeUp,
                                                    contentDescription = "试听 ${mode.label}",
                                                    tint = if (selected) tokens.accentBlue else tokens.textSecondary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text("未完成任务的重复提醒间隔", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                        val isCustomNagActive = settings.nagIntervalMinutes !in listOf(15, 30, 60)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(15, 30, 60).forEach { minutes ->
                                val selected = settings.nagIntervalMinutes == minutes && !customNagExpanded
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .bounceClick {
                                            customNagExpanded = false
                                            onUpdateNagInterval(minutes)
                                        },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) tokens.accentBlue.copy(alpha = 0.18f) else tokens.surfaceSubtle,
                                    border = BorderStroke(0.75.dp, if (selected) tokens.accentBlue else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${minutes}分",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) tokens.accentBlue else tokens.textPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            val customHighlighted = isCustomNagActive || customNagExpanded
                            Surface(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .bounceClick {
                                        customNagInput = settings.nagIntervalMinutes.toString()
                                        customNagExpanded = !customNagExpanded
                                    },
                                shape = RoundedCornerShape(999.dp),
                                color = if (customHighlighted) tokens.accentBlue.copy(alpha = 0.18f) else tokens.surfaceSubtle,
                                border = BorderStroke(0.75.dp, if (customHighlighted) tokens.accentBlue else tokens.rimBorder),
                                tonalElevation = 0.dp
                            ) {
                                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isCustomNagActive) "${settings.nagIntervalMinutes}分" else "自定义",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = if (customHighlighted) FontWeight.Bold else FontWeight.Medium,
                                        color = if (customHighlighted) tokens.accentBlue else tokens.textPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = customNagExpanded,
                            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(110))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.65f else 0.85f))
                                    .padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(5, 10, 20, 45, 90, 120)) { quickMin ->
                                        val act = settings.nagIntervalMinutes == quickMin
                                        Surface(
                                            modifier = Modifier.bounceClick {
                                                customNagInput = quickMin.toString()
                                                onUpdateNagInterval(quickMin)
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (act) tokens.accentBlue.copy(alpha = 0.20f) else tokens.surfaceCard,
                                            border = BorderStroke(0.65.dp, if (act) tokens.accentBlue else tokens.rimBorder),
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = if (quickMin >= 60 && quickMin % 60 == 0) "${quickMin / 60}小时" else "${quickMin}分",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = if (act) tokens.accentBlue else tokens.textSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ObsidianTextField(
                                        value = customNagInput,
                                        onValueChange = { raw -> customNagInput = raw.filter { it.isDigit() }.take(3) },
                                        label = "自定义分钟数（1–720）",
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        modifier = Modifier.bounceClick {
                                            val parsed = customNagInput.toIntOrNull()?.coerceIn(1, 720)
                                            if (parsed != null) {
                                                customNagInput = parsed.toString()
                                                onUpdateNagInterval(parsed)
                                                customNagExpanded = false
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = tokens.accentBlue.copy(alpha = 0.18f),
                                        border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.45f)),
                                        tonalElevation = 0.dp
                                    ) {
                                        Text(
                                            text = "应用",
                                            color = tokens.accentBlue,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text("此刻专注默认时长", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 10, 15, 20, 30, 45).forEach { minutes ->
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
                }
                }

                // ==================== 分组 5：时区与免打扰（独立模块，全中文显示 + 跟随系统自动切换） ====================
                item(key = "settings_timezone_quiet") {
                val isFollowSystemTz = TimeUtils.isFollowSystemTimezone(settings.timezone)
                val tzChineseSubtitle = remember(settings.timezone, systemTimezoneId) {
                    TimeUtils.formatTimezoneChinese(
                        zoneIdStr = settings.timezone,
                        includeOffset = true,
                        includeAutoPrefix = true
                    )
                }
                val liveSystemChinese = remember(systemTimezoneId) {
                    TimeUtils.formatTimezoneChinese(systemTimezoneId, includeOffset = true)
                }
                CollapsibleSettingsCard(
                    icon = Icons.Default.Schedule,
                    tint = tokens.semanticIndigo,
                    title = "时区与免打扰",
                    subtitle = "$tzChineseSubtitle · ${if (settings.quietHoursForNag) "夜间 ${settings.quietStartLabel}–${settings.quietEndLabel}" else "免打扰已关"}"
                ) {
                        // 首选：跟随手机系统时区（旅行/跨时区自动感知切换）
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick { onUpdateTimezone(TimeUtils.SYSTEM_TIMEZONE) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isFollowSystemTz) {
                                tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.11f)
                            } else tokens.surfaceSubtle,
                            border = BorderStroke(
                                if (isFollowSystemTz) 1.dp else 0.75.dp,
                                if (isFollowSystemTz) tokens.accentBlue else tokens.rimBorder
                            ),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "跟随系统自动切换（推荐）",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isFollowSystemTz) tokens.accentBlue else tokens.textPrimary
                                    )
                                    Text(
                                        text = "当前识别：$liveSystemChinese · 系统切时区将自动同步",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                if (isFollowSystemTz) {
                                    Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // 手动固定中文城市时区
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isFollowSystemTz) "或手动固定城市时区" else "当前已固定：${TimeUtils.formatTimezoneChinese(settings.timezone)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                            Text(
                                text = "全部城市 ▾",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentBlue,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        timezoneSearchQuery = ""
                                        showTimezonePickerSheet = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TimeUtils.QUICK_PICK_TIMEZONES) { tz ->
                                val active = !isFollowSystemTz && settings.timezone == tz
                                val label = remember(tz) { TimeUtils.formatTimezoneChinese(tz, includeOffset = false) }
                                Surface(
                                    modifier = Modifier.bounceClick { onUpdateTimezone(tz) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) tokens.accentBlue.copy(alpha = 0.18f) else tokens.surfaceSubtle,
                                    border = BorderStroke(0.65.dp, if (active) tokens.accentBlue else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) tokens.accentBlue else tokens.textSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        ObsidianSwitchRow(
                            title = "夜间免打扰（不亮屏不通知）",
                            subtitle = "工作日 ${settings.quietStartLabel}–${settings.quietEndLabel} · 周末/节假日 ${settings.weekendQuietStartLabel}–${settings.weekendQuietEndLabel}",
                            checked = settings.quietHoursForNag,
                            onCheckedChange = onSetQuietHoursForNag
                        )

                        if (settings.quietHoursForNag) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // 1. 工作日免打扰
                                Text("工作日（周一至周五）", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = tokens.textSecondary)
                                QuietTimePairRow(
                                    startLabel = settings.quietStartLabel,
                                    endLabel = settings.quietEndLabel,
                                    onPickStart = {
                                        TimePickerDialog(
                                            context,
                                            { _, hour, minute ->
                                                onUpdateQuietHoursWindow(hour * 60 + minute, settings.quietEndMinutes)
                                            },
                                            settings.quietStartMinutes / 60,
                                            settings.quietStartMinutes % 60,
                                            true
                                        ).show()
                                    },
                                    onPickEnd = {
                                        TimePickerDialog(
                                            context,
                                            { _, hour, minute ->
                                                onUpdateQuietHoursWindow(settings.quietStartMinutes, hour * 60 + minute)
                                            },
                                            settings.quietEndMinutes / 60,
                                            settings.quietEndMinutes % 60,
                                            true
                                        ).show()
                                    }
                                )

                                // 2. 周末与节假日免打扰
                                Text("周末与自定义节假日", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = tokens.textSecondary)
                                QuietTimePairRow(
                                    startLabel = settings.weekendQuietStartLabel,
                                    endLabel = settings.weekendQuietEndLabel,
                                    onPickStart = {
                                        TimePickerDialog(
                                            context,
                                            { _, hour, minute ->
                                                onUpdateWeekendQuietHoursWindow(hour * 60 + minute, settings.weekendQuietEndMinutes)
                                            },
                                            settings.weekendQuietStartMinutes / 60,
                                            settings.weekendQuietStartMinutes % 60,
                                            true
                                        ).show()
                                    },
                                    onPickEnd = {
                                        TimePickerDialog(
                                            context,
                                            { _, hour, minute ->
                                                onUpdateWeekendQuietHoursWindow(settings.weekendQuietStartMinutes, hour * 60 + minute)
                                            },
                                            settings.weekendQuietEndMinutes / 60,
                                            settings.weekendQuietEndMinutes % 60,
                                            true
                                        ).show()
                                    }
                                )

                                // 3. 手动增选节假日（按周末免打扰生效）
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "自定义节假日（${settings.customHolidays.size} 天）",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textSecondary
                                    )
                                    Row(
                                        modifier = Modifier
                                            .bounceClick {
                                                val nowDate = java.time.LocalDate.now()
                                                DatePickerDialog(
                                                    context,
                                                    { _, y, m, d ->
                                                        val iso = "%04d-%02d-%02d".format(y, m + 1, d)
                                                        onAddCustomHoliday(iso)
                                                    },
                                                    nowDate.year,
                                                    nowDate.monthValue - 1,
                                                    nowDate.dayOfMonth
                                                ).show()
                                            }
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(tokens.accentBlue.copy(alpha = 0.14f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Default.Add, null, tint = tokens.accentBlue, modifier = Modifier.size(13.dp))
                                        Text("添加节假日", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = tokens.accentBlue)
                                    }
                                }

                                if (settings.customHolidays.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(settings.customHolidays) { dateStr ->
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = tokens.surfaceSubtle,
                                                border = BorderStroke(0.65.dp, tokens.rimBorderStrong),
                                                tonalElevation = 0.dp
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = dateStr,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                        color = tokens.textPrimary
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "移除节假日",
                                                        tint = tokens.textSecondary,
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .bounceClick { onRemoveCustomHoliday(dateStr) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                }
                }

                // ==================== 分组 5：后台提醒权限检查（默认折叠） ====================
                item(key = "settings_permissions") {
                val permOkCount = listOf(hasNotifPerm, hasExactAlarmPerm, isIgnoringBattery).count { it }
                CollapsibleSettingsCard(
                    icon = Icons.Default.Shield,
                    tint = if (permOkCount == 3) tokens.semanticGreen else tokens.semanticWarning,
                    title = "后台提醒权限检查",
                    subtitle = if (permOkCount == 3) "全部已开启 (3/3) · 锁屏准时响铃" else "已开启 $permOkCount/3 项 · 点此展开修复"
                ) {
                        HealthCheckRow("通知权限（Android 13+）", "允许显示锁屏提醒与快捷操作按钮", hasNotifPerm) {
                            openNotificationSettings(context)
                        }
                        HealthCheckRow("精准闹钟权限（Android 12+）", "确保到点准时唤醒提醒", hasExactAlarmPerm) {
                            openExactAlarmSettings(context)
                        }
                        HealthCheckRow("关闭省电限制", "防止系统息屏后在后台清理应用", isIgnoringBattery) {
                            openBatteryOptimizationSettings(context)
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick(onClick = onScheduleTestBackgroundReminder),
                            shape = RoundedCornerShape(13.dp),
                            color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                            border = BorderStroke(0.8.dp, tokens.accentBlue.copy(alpha = 0.42f)),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.NotificationsActive, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "5 秒后测试后台提醒（点完可立刻锁屏验证）",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue
                                )
                            }
                        }
                }
                }

                // ==================== 分组 6：数据备份与恢复 ====================
                item(key = "settings_backup") {
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.CloudDone,
                            tint = tokens.semanticIndigo,
                            title = "数据备份与恢复",
                            subtitle = "导出或恢复本地备忘记录（不含 API Key）"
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
                }

                // ==================== 分组 7：版本检测与本机在线更新 ====================
                item(key = "settings_update") {
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardGroupHeader(
                            icon = Icons.Default.SystemUpdate,
                            tint = tokens.accentBlue,
                            title = "版本与在线更新",
                            subtitle = "当前版本 v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · 对接 GitHub Releases"
                        )

                        // 公开仓库已免填 Token，仅保留极轻量默认收起的高级入口（不再占位置）
                        var showTokenEditor by remember { mutableStateOf(false) }
                        if (showTokenEditor) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ObsidianTextField(
                                    value = githubTokenInput,
                                    onValueChange = { githubTokenInput = it },
                                    label = "可选 GitHub Token（防限流/私有仓）",
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    modifier = Modifier.bounceClick {
                                        onUpdateGithubToken(githubTokenInput)
                                        showTokenEditor = false
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = tokens.accentBlue.copy(alpha = 0.16f),
                                    border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.4f)),
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = "保存",
                                        color = tokens.accentBlue,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)
                                    )
                                }
                            }
                        }

                        updateState.statusMessage?.let { msg ->
                            val highlight = updateState.info?.hasUpdate == true
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (highlight) tokens.accentBlue.copy(alpha = 0.12f) else tokens.surfaceSubtle.copy(alpha = 0.72f),
                                border = BorderStroke(0.65.dp, if (highlight) tokens.accentBlue.copy(alpha = 0.4f) else tokens.rimBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (highlight) tokens.accentBlue else tokens.textSecondary
                                    )
                                    val notes = updateState.info?.releaseNotes.orEmpty()
                                    if (highlight && notes.isNotBlank()) {
                                        Text(
                                            text = notes.take(240),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        if (updateState.isDownloading) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    progress = { updateState.downloadProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = tokens.accentBlue,
                                    trackColor = tokens.pillTrack
                                )
                                Text(
                                    text = "已下载 ${(updateState.downloadProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = tokens.textSecondary
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .bounceClick(enabled = !updateState.isChecking && !updateState.isDownloading) {
                                        if (githubTokenInput.trim() != settings.githubToken.trim()) {
                                            onUpdateGithubToken(githubTokenInput)
                                        }
                                        onCheckAppUpdate()
                                    },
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
                                    if (updateState.isChecking) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = tokens.accentBlue)
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = if (updateState.isChecking) "检查中..." else "检查新版本",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            if (updateState.info?.hasUpdate == true && updateState.info.apkDownloadUrl.isNotBlank()) {
                                Button(
                                    onClick = onDownloadAndInstallUpdate,
                                    enabled = !updateState.isDownloading,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accentBlue, contentColor = tokens.onAccent),
                                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (updateState.isDownloading) "下载中..." else "立即下载安装",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (!updateState.isDownloading && (updateState.downloadedApkPath != null || updateState.info?.hasUpdate == true)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                if (updateState.downloadedApkPath != null) {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .bounceClick { onRetryFallbackInstall() },
                                        shape = RoundedCornerShape(999.dp),
                                        color = tokens.accentBlue.copy(alpha = 0.12f),
                                        border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.42f)),
                                        tonalElevation = 0.dp
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "标准安装器重试",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tokens.accentBlue,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .bounceClick { onOpenReleaseInBrowser() },
                                    shape = RoundedCornerShape(999.dp),
                                    color = tokens.surfaceSubtle,
                                    border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
                                    tonalElevation = 0.dp
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "浏览器打开 Release",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = tokens.textSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }

        // 槽位动作选择同窗口底部抽屉（零新 Window 掉帧）
        var cachedPickingSlot by remember { mutableIntStateOf(2) }
        pickingSlotIndex?.let { cachedPickingSlot = it }
        ObsidianInWindowBottomSheet(
        visible = pickingSlotIndex != null,
        onDismiss = { pickingSlotIndex = null },
        containerColor = tokens.surfaceCardElevated,
        maxHeightFraction = 0.86f
    ) { _ ->
        val slotIdx = pickingSlotIndex ?: cachedPickingSlot
        val currentAction = if (slotIdx == 2) settings.cardSlot2 else settings.cardSlot3
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "自定义任务卡片快捷按钮",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(2 to "第 2 个按钮", 3 to "第 3 个按钮").forEach { (idx, label) ->
                    val active = slotIdx == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick { pickingSlotIndex = idx },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.14f) else tokens.surfaceSubtle,
                        border = BorderStroke(0.75.dp, if (active) tokens.accentBlue else tokens.rimBorder),
                        tonalElevation = 0.dp
                    ) {
                        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) tokens.accentBlue else tokens.textSecondary
                            )
                        }
                    }
                }
            }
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

        // 今日界面左滑自定义同窗口底部抽屉
        ObsidianInWindowBottomSheet(
            visible = pickingTodayLeftSwipe,
            onDismiss = { pickingTodayLeftSwipe = false },
            containerColor = tokens.surfaceCardElevated,
            maxHeightFraction = 0.84f
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "自定义「今日」界面左滑动作",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = "右滑固定移入完成；左滑默认排到明天 09:30，可按习惯随时更改。",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                TodayLeftSwipeAction.entries.forEach { action ->
                    val selected = action == settings.todayLeftSwipeAction
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick {
                                onSetTodayLeftSwipeAction(action)
                                pickingTodayLeftSwipe = false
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

        // 左滑扇形轮盘单个槽位自定义抽屉（上弧 / 正左 / 下弧）
        ObsidianInWindowBottomSheet(
            visible = pickingWheelSlotIndex != null,
            onDismiss = { pickingWheelSlotIndex = null },
            containerColor = tokens.surfaceCardElevated,
            maxHeightFraction = 0.84f
        ) { _ ->
            val slotIdx = pickingWheelSlotIndex ?: return@ObsidianInWindowBottomSheet
            val slotTitle = when (slotIdx) {
                0 -> "上弧微扫"
                1 -> "正左直滑"
                else -> "下弧微扫"
            }
            val currentAction = settings.leftSwipeWheelSlots.getOrNull(slotIdx)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "自定义轮盘「$slotTitle」槽位",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = "右拇指左滑卡片后沿该方向扫掠松手即可触发。",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                TodayLeftSwipeAction.WHEEL_CANDIDATES.forEach { action ->
                    val selected = action == currentAction
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick {
                                onUpdateLeftSwipeWheelSlot(slotIdx, action)
                                pickingWheelSlotIndex = null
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
                                    text = "${action.label}（轮盘显示：${action.shortWheelLabel}）",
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

        // 中文城市时区选择抽屉（支持搜索中文城市名或 UTC 偏移）
        ObsidianInWindowBottomSheet(
            visible = showTimezonePickerSheet,
            onDismiss = { showTimezonePickerSheet = false },
            containerColor = tokens.surfaceCardElevated,
            maxHeightFraction = 0.84f
        ) { _ ->
            val q = timezoneSearchQuery.trim().lowercase()
            val allCities = remember(q, systemTimezoneId) {
                TimeUtils.CHINESE_TIMEZONE_NAMES.entries.map { (id, zhName) ->
                    val fullLabel = TimeUtils.formatTimezoneChinese(id, includeOffset = true)
                    Triple(id, zhName, fullLabel)
                }.filter { (id, zhName, fullLabel) ->
                    q.isEmpty() || zhName.lowercase().contains(q) || fullLabel.lowercase().contains(q) || id.lowercase().contains(q)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "选择中文城市时区",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                ObsidianTextField(
                    value = timezoneSearchQuery,
                    onValueChange = { timezoneSearchQuery = it },
                    label = "搜索城市（如：北京、贝尔格莱德、柏林、纽约）",
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    item(key = "tz_auto") {
                        val isAuto = TimeUtils.isFollowSystemTimezone(settings.timezone)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick {
                                    onUpdateTimezone(TimeUtils.SYSTEM_TIMEZONE)
                                    showTimezonePickerSheet = false
                                },
                            shape = RoundedCornerShape(13.dp),
                            color = if (isAuto) tokens.accentBlue.copy(alpha = 0.18f) else tokens.surfaceCard,
                            border = BorderStroke(if (isAuto) 1.dp else 0.7.dp, if (isAuto) tokens.accentBlue else tokens.rimBorder),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "跟随系统自动切换（${TimeUtils.formatTimezoneChinese(systemTimezoneId)}）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isAuto) tokens.accentBlue else tokens.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isAuto) Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    items(allCities, key = { it.first }) { (id, _, fullLabel) ->
                        val selected = !TimeUtils.isFollowSystemTimezone(settings.timezone) && settings.timezone == id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick {
                                    onUpdateTimezone(id)
                                    showTimezonePickerSheet = false
                                },
                            shape = RoundedCornerShape(13.dp),
                            color = if (selected) tokens.accentBlue.copy(alpha = 0.18f) else tokens.surfaceCard,
                            border = BorderStroke(if (selected) 1.dp else 0.7.dp, if (selected) tokens.accentBlue else tokens.rimBorder),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = fullLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) tokens.accentBlue else tokens.textPrimary
                                )
                                if (selected) Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // AI 模型配置抽拉式底部抽屉（厂商下拉 + 模型下拉 + 多套配置方案保存/更新/切换）
        ObsidianInWindowBottomSheet(
            visible = showAiConfigDrawer,
            onDismiss = {
                aiProviderDropdownExpanded = false
                showAiConfigDrawer = false
            },
            containerColor = tokens.surfaceCardElevated,
            maxHeightFraction = 0.90f
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "AI 模型配置与多方案",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "可保存最多 12 套配置（纯本机存储），随时下拉切换",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                    IconButton(onClick = { showAiConfigDrawer = false }) {
                        Icon(Icons.Default.Close, "关闭", tint = tokens.textSecondary, modifier = Modifier.size(20.dp))
                    }
                }

                // 已保存方案横向快切条（抽屉内同样可一键切换或新建）
                if (settings.savedAiProfiles.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(settings.savedAiProfiles, key = { it.id }) { profile ->
                            val selected = profile.id == settings.activeAiProfileId
                            Surface(
                                modifier = Modifier.bounceClick { onSelectAiProfile(profile.id) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.14f) else tokens.surfaceSubtle,
                                border = BorderStroke(0.8.dp, if (selected) tokens.accentBlue else tokens.rimBorder),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) tokens.accentBlue else tokens.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // 方案名称
                ObsidianTextField(
                    value = profileNameInput,
                    onValueChange = { profileNameInput = it },
                    label = "配置方案名称（如：DeepSeek 日常 / 智谱识图）",
                    modifier = Modifier.fillMaxWidth()
                )

                // AI 厂商下拉选择器
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("服务商预设（下拉选择）", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick { aiProviderDropdownExpanded = !aiProviderDropdownExpanded },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.72f else 0.90f),
                        border = BorderStroke(
                            0.8.dp,
                            if (aiProviderDropdownExpanded) tokens.accentBlue.copy(alpha = 0.55f) else tokens.rimBorderStrong
                        ),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = shortPresetTitle(settings.providerPreset),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = settings.providerPreset.defaultModel.ifBlank { "自由填写 OpenAI 兼容接口" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Icon(
                                imageVector = if (aiProviderDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "展开厂商列表",
                                tint = tokens.accentBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = aiProviderDropdownExpanded,
                        enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                        exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AiProviderPreset.entries.forEach { preset ->
                                val selected = settings.providerId == preset.id
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bounceClick {
                                            onSelectPreset(preset)
                                            aiProviderDropdownExpanded = false
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f) else tokens.surfaceCard,
                                    border = BorderStroke(if (selected) 1.dp else 0.65.dp, if (selected) tokens.accentBlue else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = preset.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (selected) tokens.accentBlue else tokens.textPrimary
                                            )
                                            Text(
                                                text = preset.defaultModel.ifBlank { "自定义 Base URL 与模型名" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary
                                            )
                                        }
                                        if (selected) {
                                            Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(settings.providerPreset.modelHint, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)

                ObsidianTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = "Base URL",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // 模型名称输入框 + 预设/官网探测模型下拉选择
                var modelMenuExpanded by remember { mutableStateOf(false) }
                val allModelOptions = remember(settings.providerPreset, settings.discoveredModels) {
                    (settings.discoveredModels + settings.providerPreset.suggestedModels).distinct()
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    ObsidianTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = "模型名称 / 推理接入点 ID",
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Next
                        ),
                        trailingIcon = {
                            if (allModelOptions.isNotEmpty()) {
                                IconButton(onClick = { modelMenuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "选择模型",
                                        tint = tokens.textSecondary
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    DropdownMenu(
                        expanded = modelMenuExpanded,
                        onDismissRequest = { modelMenuExpanded = false }
                    ) {
                        allModelOptions.forEach { option ->
                            val isNew = option in settings.pendingNewModels
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(option, style = MaterialTheme.typography.bodySmall)
                                        if (isNew) {
                                            Text(
                                                "NEW",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.accentBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    model = option
                                    modelMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // 发现官网新模型提示条
                if (settings.pendingNewModels.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                        border = BorderStroke(0.6.dp, tokens.accentBlue.copy(alpha = 0.36f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "发现 ${settings.pendingNewModels.size} 个官网新模型",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentBlue
                                )
                                Text(
                                    text = "忽略",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .bounceClick(onClick = onDismissPendingNewModels)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(settings.pendingNewModels) { newModel ->
                                    Surface(
                                        modifier = Modifier.bounceClick {
                                            model = newModel
                                            onApplyDiscoveredModel(newModel)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = tokens.surfaceCardElevated,
                                        border = BorderStroke(0.6.dp, tokens.accentBlue.copy(alpha = 0.45f)),
                                        tonalElevation = 0.dp
                                    ) {
                                        Text(
                                            text = "选用 $newModel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.accentBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ObsidianTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = "API Key（仅存本机）",
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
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

                // 多套方案保存行：更新当前方案 / 另存为新方案
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (activeProfile != null) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick {
                                    onSaveAiProfile(
                                        profileNameInput,
                                        settings.providerId,
                                        baseUrl,
                                        model,
                                        apiKey,
                                        settings.disableThinking,
                                        activeProfile.id
                                    )
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.surfaceSubtle,
                            border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Save, null, tint = tokens.textPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("更新此方案", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick {
                                onSaveAiProfile(
                                    profileNameInput,
                                    settings.providerId,
                                    baseUrl,
                                    model,
                                    apiKey,
                                    settings.disableThinking,
                                    null
                                )
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.18f else 0.12f),
                        border = BorderStroke(0.75.dp, tokens.semanticGreen.copy(alpha = 0.45f)),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Add, null, tint = tokens.semanticGreen, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (activeProfile != null) "另存为新方案" else "保存为方案",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.semanticGreen,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // 仅生效当前参数 / 测试连通性
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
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
                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Check, null, tint = tokens.textPrimary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("仅应用当前", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary, maxLines = 1, softWrap = false)
                        }
                    }

                    Button(
                        onClick = { onTestApiConnection(baseUrl, model, apiKey) },
                        enabled = !isTestingApi,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentBlue, contentColor = tokens.onAccent),
                        contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isTestingApi) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = tokens.onAccent)
                        } else {
                            Icon(Icons.Default.NetworkCheck, null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(5.dp))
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

                // API 余额查询与低余额提醒阈值
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.50f else 0.72f),
                    border = BorderStroke(0.6.dp, tokens.rimBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.lastKnownBalance?.let {
                                        "API 余额：${"%.2f".format(it)} ${settings.lastKnownBalanceCurrency}"
                                    } ?: "API 余额：暂未查询",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = if (settings.lastKnownBalance != null && settings.lastKnownBalance < settings.lowBalanceThreshold) {
                                        tokens.semanticUrgent
                                    } else tokens.textPrimary
                                )
                                balanceStatusMessage?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                            }
                            Surface(
                                modifier = Modifier.bounceClick(enabled = !isCheckingBalance, onClick = onCheckApiBalance),
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.surfaceCardElevated,
                                border = BorderStroke(0.6.dp, tokens.rimBorderStrong),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isCheckingBalance) {
                                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.6.dp, color = tokens.accentBlue)
                                    } else {
                                        Icon(Icons.Default.Refresh, null, tint = tokens.accentBlue, modifier = Modifier.size(13.dp))
                                    }
                                    Text("查余额", style = MaterialTheme.typography.labelSmall, color = tokens.accentBlue, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        ObsidianSwitchRow(
                            title = "低余额打开提醒",
                            subtitle = "低于 ${"%.2f".format(settings.lowBalanceThreshold)} ${settings.lastKnownBalanceCurrency} 时弹窗提醒",
                            checked = settings.lowBalanceAlertEnabled,
                            onCheckedChange = onUpdateLowBalanceAlertEnabled
                        )

                        if (settings.lowBalanceAlertEnabled) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(0.5, 1.0, 2.0, 5.0, 10.0)) { th ->
                                    val active = kotlin.math.abs(settings.lowBalanceThreshold - th) < 0.01
                                    Surface(
                                        modifier = Modifier.bounceClick { onUpdateLowBalanceThreshold(th) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.14f) else tokens.surfaceCardElevated,
                                        border = BorderStroke(0.65.dp, if (active) tokens.accentBlue else tokens.rimBorder),
                                        tonalElevation = 0.dp
                                    ) {
                                        Text(
                                            text = "<${if (th % 1.0 == 0.0) th.toInt() else th}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) tokens.accentBlue else tokens.textSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 官网模型动态探测与频率设置
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.50f else 0.72f),
                    border = BorderStroke(0.6.dp, tokens.rimBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "官网模型动态探测",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = modelProbeMessage ?: "每次新版本发布启动时也会自动顺便探测一次",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            Surface(
                                modifier = Modifier.bounceClick(enabled = !isProbingModels, onClick = onProbeOfficialModels),
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.surfaceCardElevated,
                                border = BorderStroke(0.6.dp, tokens.rimBorderStrong),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isProbingModels) {
                                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.6.dp, color = tokens.accentBlue)
                                    } else {
                                        Icon(Icons.Default.AutoAwesome, null, tint = tokens.accentBlue, modifier = Modifier.size(13.dp))
                                    }
                                    Text("立即探测", style = MaterialTheme.typography.labelSmall, color = tokens.accentBlue, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0 to "关闭", 12 to "12h", 24 to "每天", 72 to "3天", 168 to "每周")) { (hours, label) ->
                                val active = settings.modelProbeIntervalHours == hours
                                Surface(
                                    modifier = Modifier.bounceClick { onUpdateModelProbeIntervalHours(hours) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.14f) else tokens.surfaceCardElevated,
                                    border = BorderStroke(0.65.dp, if (active) tokens.accentBlue else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) tokens.accentBlue else tokens.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                ObsidianSwitchRow(
                    title = "关闭深度思考（响应更快）",
                    subtitle = "优先快速返回结果，若当前模型不支持会自动兼容",
                    checked = settings.disableThinking,
                    onCheckedChange = onSetDisableThinking
                )
                ObsidianSwitchRow(
                    title = "单条备忘自动保存",
                    subtitle = "识别出多条或需修改已有备忘时，仍会先弹出确认",
                    checked = settings.autoSaveAfterAi,
                    onCheckedChange = onSetAutoSaveAfterAi
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuietTimePairRow(
    startLabel: String,
    endLabel: String,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .bounceClick(onClick = onPickStart),
            shape = RoundedCornerShape(14.dp),
            color = tokens.surfaceSubtle.copy(alpha = 0.78f),
            border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("开始免打扰", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Text(
                    text = startLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
            }
        }
        Text("至", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
        Surface(
            modifier = Modifier
                .weight(1f)
                .bounceClick(onClick = onPickEnd),
            shape = RoundedCornerShape(14.dp),
            color = tokens.surfaceSubtle.copy(alpha = 0.78f),
            border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("结束并恢复", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                Text(
                    text = endLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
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
            .background(tokens.surfaceCard),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val inset = 1.dp.toPx()
            drawRoundRect(
                color = tokens.accentBlue.copy(alpha = 0.72f),
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                style = Stroke(
                    width = 1.1.dp.toPx(),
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
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
private fun CollapsibleSettingsCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    initiallyExpanded: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ObsidianIconSquircle(icon = icon, tint = tint, size = 38.dp, iconSize = 20.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 1)
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.86f, stiffness = 460f)) + fadeIn(tween(150)),
                exit = shrinkVertically(spring(dampingRatio = 0.90f, stiffness = 520f)) + fadeOut(tween(110))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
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
