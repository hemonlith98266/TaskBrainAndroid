package com.hemon.taskbrain.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ComponentName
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hemon.taskbrain.TaskBrainApp
import com.hemon.taskbrain.ai.ApiPingResult
import com.hemon.taskbrain.data.settings.AiModelTier
import com.hemon.taskbrain.data.settings.AiProviderPreset
import com.hemon.taskbrain.data.settings.CaptureBarTool
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.data.settings.TagCeramicPalette
import com.hemon.taskbrain.data.settings.ThemeMode
import com.hemon.taskbrain.data.settings.TodayLeftSwipeAction
import com.hemon.taskbrain.data.settings.resolveAiModelInsight
import com.hemon.taskbrain.ui.components.CaptureBarCustomizeContent
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianInWindowBottomSheet
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.components.rememberReduceMotion
import com.hemon.taskbrain.ui.components.resolveActionDisplayLabel
import com.hemon.taskbrain.BuildConfig
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.viewmodel.AiProfileHealthUi
import com.hemon.taskbrain.ui.viewmodel.AppUpdateUiState
import com.hemon.taskbrain.util.TimeUtils
import java.util.Locale

/**
 * 界面 4：双主题设置页
 * - 外观主题三态热切换（跟随系统 / 浅色磨砂 / 深空黑曜石）
 * - 票据卡片自定义（所见即所得实时预览卡 + 虚线槽位点选 ModalBottomSheet）
 * - AI 厂商预设与一键连通测试
 * - 死磕提醒与时区配置
 * - 安卓保活体检与 SAF 备份
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: SettingsState,
    systemTimezoneId: String = java.time.ZoneId.systemDefault().id,
    isTestingApi: Boolean,
    apiPingResult: ApiPingResult?,
    updateState: AppUpdateUiState,
    onBack: () -> Unit,
    onOpenAiHub: () -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpdateCardSlot: (Int, CardQuickAction) -> Unit,
    onSetTodayLeftSwipeAction: (TodayLeftSwipeAction) -> Unit = {},
    onSetLeftSwipeWheelEnabled: (Boolean) -> Unit = {},
    onUpdateLeftSwipeWheelSlot: (Int, TodayLeftSwipeAction) -> Unit = { _, _ -> },
    onUpdatePinnedCaptureTools: (List<CaptureBarTool>) -> Unit = {},
    onSaveAiProfile: (String, String, String, String, String, Boolean, String?) -> Unit = { _, _, _, _, _, _, _ -> },
    onSelectAiProfile: (String) -> Unit = {},
    onDeleteAiProfile: (String) -> Unit = {},
    onMoveAiProfileOrder: (String, Int) -> Unit = { _, _ -> },
    onSetAutoFailoverEnabled: (Boolean) -> Unit = {},
    isCheckingAllProfiles: Boolean = false,
    profileHealthMap: Map<String, AiProfileHealthUi> = emptyMap(),
    onCheckAllAiProfilesHealth: () -> Unit = {},
    onTestApiConnection: (String, String, String) -> Unit,
    onSetDisableThinking: (Boolean) -> Unit,
    onSetAllowThinkingForReorder: (Boolean) -> Unit = {},
    onSetAutoSaveAfterAi: (Boolean) -> Unit,
    onUpdateTimezone: (String) -> Unit,
    onUpdateNagInterval: (Int) -> Unit,
    onUpdateTempFocusDefaultMinutes: (Int) -> Unit,
    onSetQuietHoursForNag: (Boolean) -> Unit,
    onUpdateQuietHoursWindow: (Int, Int) -> Unit,
    onUpdateWeekendQuietHoursWindow: (Int, Int) -> Unit,
    onAddCustomHoliday: (String) -> Unit,
    onRemoveCustomHoliday: (String) -> Unit,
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
    draftFetchedModels: List<String> = emptyList(),
    isEnrichingModelInsights: Boolean = false,
    onCheckApiBalance: () -> Unit = {},
    onUpdateLowBalanceAlertEnabled: (Boolean) -> Unit = {},
    onUpdateLowBalanceThreshold: (Double) -> Unit = {},
    onProbeOfficialModels: (String, String, String) -> Unit = { _, _, _ -> },
    onEnrichModelsWithMainApi: (String, List<String>) -> Unit = { _, _ -> },
    onClearDraftFetchedModels: () -> Unit = {},
    onUpdateModelProbeIntervalHours: (Int) -> Unit = {},
    onApplyDiscoveredModel: (String) -> Unit = {},
    onDismissPendingNewModels: () -> Unit = {}
) {
    val tokens = LocalTaskBrainTokens.current
    val reduceMotion = rememberReduceMotion()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = context.applicationContext as TaskBrainApp

    var draftProviderId by remember(settings.activeAiProfileId, settings.providerId) { mutableStateOf(settings.providerId) }
    var baseUrl by remember(settings.activeAiProfileId, settings.providerId, settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var model by remember(settings.activeAiProfileId, settings.providerId, settings.model) { mutableStateOf(settings.model) }
    var apiKey by remember(settings.activeAiProfileId, settings.apiKey) { mutableStateOf(settings.apiKey) }
    var githubTokenInput by remember(settings.githubToken) { mutableStateOf(settings.githubToken) }
    var customNagExpanded by remember { mutableStateOf(false) }
    var customNagInput by remember(settings.nagIntervalMinutes) { mutableStateOf(settings.nagIntervalMinutes.toString()) }
    var showTimezonePickerSheet by remember { mutableStateOf(false) }
    var timezoneSearchQuery by remember { mutableStateOf("") }

    val activeProfile = remember(settings.savedAiProfiles, settings.activeAiProfileId) {
        settings.savedAiProfiles.firstOrNull { it.id == settings.activeAiProfileId }
    }
    var profileNameInput by remember(activeProfile?.id) {
        mutableStateOf(activeProfile?.name.orEmpty())
    }
    var showAiConfigDrawer by remember { mutableStateOf(false) }
    var isCreatingNewProfile by remember { mutableStateOf(false) }
    var showAdvancedAiOptions by remember { mutableStateOf(false) }

    // 每次重新打开 AI 抽屉、切换或删除已保存方案时，以已落盘配置为准同步草稿
    LaunchedEffect(showAiConfigDrawer, settings.activeAiProfileId, settings.savedAiProfiles.size) {
        if (!showAiConfigDrawer) {
            onClearDraftFetchedModels()
        } else if (!isCreatingNewProfile) {
            draftProviderId = settings.providerId
            baseUrl = settings.baseUrl
            model = settings.model
            apiKey = settings.apiKey
            profileNameInput = activeProfile?.name.orEmpty()
        }
    }

    // 正在配置的槽位（2 或 3，null 表示关闭弹窗）
    var pickingSlotIndex by remember { mutableStateOf<Int?>(null) }
    var pickingTodayLeftSwipe by remember { mutableStateOf(false) }
    // 正在配置的左滑轮盘槽位（0=上弧，1=正左，2=下弧，null=关闭）
    var pickingWheelSlotIndex by remember { mutableStateOf<Int?>(null) }
    var cachedWheelSlot by remember { mutableStateOf(0) }
    LaunchedEffect(pickingWheelSlotIndex) {
        pickingWheelSlotIndex?.let { cachedWheelSlot = it }
    }

    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick += 1
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val hasNotifPerm = remember(refreshTick) { app.notificationHelper.hasNotificationPermission() }
    val hasExactAlarmPerm = remember(refreshTick) { app.reminderScheduler.canScheduleExactAlarms() }
    val isIgnoringBattery = remember(refreshTick) { checkBatteryOptimizationIgnored(context) }

    val smartLabel = remember(settings.timezone, systemTimezoneId, refreshTick) {
        TimeUtils.computeSmartSnooze(settings.timezone).first
    }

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
                                        text = "点右侧槽位替换 · 全部页直滑排今天",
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
                }
                }

                // ==================== 分组 2.5：底部输入栏按键自定义（支持选放外显 + 一键收纳进「+」） ====================
                item(key = "settings_capture_bar_tools") {
                val pinned = settings.pinnedCaptureTools
                val barSummary = if (pinned.isEmpty()) {
                    "极简全收纳 · 点击「+」弹出全部 4 项"
                } else {
                    "外显 ${pinned.size} 项 · ${pinned.joinToString(" / ") { it.label }}"
                }
                CollapsibleSettingsCard(
                    icon = Icons.Default.Tune,
                    tint = tokens.semanticIndigo,
                    title = "底部输入栏按键",
                    subtitle = barSummary
                ) {
                    CaptureBarCustomizeContent(
                        pinnedTools = settings.pinnedCaptureTools,
                        onUpdatePinnedTools = onUpdatePinnedCaptureTools
                    )
                }
                }

                // ==================== 分组 3：AI 模型配置（核心主力 + 多通道容灾兜底总控） ====================
                item(key = "settings_ai") {
                val hasKey = settings.apiKey.isNotBlank()
                val backupCount = (settings.savedAiProfiles.size - 1).coerceAtLeast(0)
                val balSummary = settings.lastKnownBalance?.let { " · 余额 ${"%.2f".format(Locale.US, it)}" } ?: ""
                val failoverTag = when {
                    !hasKey -> ""
                    backupCount > 0 && settings.autoFailoverEnabled -> " · ${backupCount} 套备用兜底"
                    backupCount == 0 -> " · 单通道（建议加备用）"
                    else -> ""
                }
                val newModelSummary = if (settings.pendingNewModels.isNotEmpty()) " · 有新模型" else ""
                val currentProfileLabel = activeProfile?.name
                    ?: "${shortPresetTitle(settings.providerPreset)} · ${settings.model.ifBlank { "未配置" }}"
                val backupOrderById = remember(settings.savedAiProfiles, settings.activeAiProfileId) {
                    var rank = 0
                    settings.savedAiProfiles.associate { p ->
                        p.id to if (p.id == settings.activeAiProfileId) 0 else ++rank
                    }
                }
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick { onOpenAiHub() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (hasKey && vendorOfficialLogoRes(settings.providerId, tokens.isDark) != null) {
                                    VendorEmblemBadge(
                                        providerId = settings.providerId,
                                        size = 36.dp,
                                        isCore = false
                                    )
                                } else {
                                    ObsidianIconSquircle(
                                        icon = Icons.Default.AutoAwesome,
                                        tint = tokens.accentBlue,
                                        size = 36.dp,
                                        iconSize = 19.dp
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "AI 模型配置",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.textPrimary
                                        )
                                        if (hasKey && backupCount > 0 && settings.autoFailoverEnabled) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.semanticGreen)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (!hasKey) "未配置 API Key · 30 秒接入即可开启 AI" else "$currentProfileLabel$balSummary$failoverTag$newModelSummary",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!hasKey) tokens.semanticWarning else tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.11f),
                                border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.42f)),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = if (!hasKey) "去配置" else "模型中心",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // 保存了多套方案（>=2）时自动换行展示主备梯队快切（杜绝横向长条滚动）
                        if (settings.savedAiProfiles.size >= 2) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                settings.savedAiProfiles.forEach { profile ->
                                    val selected = profile.id == settings.activeAiProfileId
                                    val roleRank = backupOrderById[profile.id] ?: 0
                                    val roleText = if (selected) "主力" else "备$roleRank"
                                    val health = profileHealthMap[profile.id]
                                    Surface(
                                        modifier = Modifier.bounceClick { onSelectAiProfile(profile.id) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) {
                                            tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.13f)
                                        } else tokens.surfaceSubtle,
                                        border = BorderStroke(
                                            0.75.dp,
                                            when {
                                                selected -> tokens.accentBlue
                                                health != null && !health.ok -> tokens.semanticUrgent.copy(alpha = 0.55f)
                                                else -> tokens.rimBorder
                                            }
                                        ),
                                        tonalElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (health != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(if (health.ok) tokens.semanticGreen else tokens.semanticUrgent)
                                                )
                                            }
                                            Text(
                                                text = roleText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) tokens.accentBlue else tokens.textMuted
                                            )
                                            Text(
                                                text = profile.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) tokens.accentBlue else tokens.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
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
                    title = "提醒偏好",
                    subtitle = "系统统一提示音 · 复催 ${settings.nagIntervalMinutes}m · 专注 ${settings.tempFocusDefaultMinutes}m"
                ) {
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
                            enter = if (reduceMotion) {
                                fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                            } else {
                                expandVertically(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut)) +
                                    fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                            },
                            exit = if (reduceMotion) {
                                fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                            } else {
                                shrinkVertically(tween(TaskBrainMotion.ROUTE_EXIT_MS, easing = TaskBrainMotion.EaseOut)) +
                                    fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.65f else 0.85f))
                                    .padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(5, 10, 20, 45, 90, 120).forEach { quickMin ->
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
                                    val applyCustomNag = {
                                        val parsed = customNagInput.toIntOrNull()?.coerceIn(1, 720)
                                        if (parsed != null) {
                                            customNagInput = parsed.toString()
                                            onUpdateNagInterval(parsed)
                                            customNagExpanded = false
                                        }
                                    }
                                    ObsidianTextField(
                                        value = customNagInput,
                                        onValueChange = { raw -> customNagInput = raw.filter { it.isDigit() }.take(3) },
                                        label = "自定义分钟数（1–720）",
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { applyCustomNag() }),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        modifier = Modifier.bounceClick(onClick = applyCustomNag),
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
                        var timezoneMenuExpanded by remember { mutableStateOf(false) }
                        val reduceMotion = rememberReduceMotion()
                        val tzArrowRotation by animateFloatAsState(
                            targetValue = if (timezoneMenuExpanded) 180f else 0f,
                            animationSpec = if (reduceMotion) tween(0) else tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
                            label = "tzDropdownArrow"
                        )
                        // 紧凑下拉式地区/时区选择器：直接展示当前生效时区，点击下拉快选「跟随系统」/ 常用城市 / 搜索全部城市
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounceClick { timezoneMenuExpanded = true },
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.surfaceSubtle,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (timezoneMenuExpanded) tokens.accentBlue else tokens.rimBorder
                                ),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 13.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "地区与时区",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textMuted
                                        )
                                        Text(
                                            text = tzChineseSubtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isFollowSystemTz) "跟随系统自动切换" else "已手动固定城市时区",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isFollowSystemTz) tokens.accentBlue else tokens.textSecondary
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "选择地区与时区",
                                        tint = tokens.textSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer { rotationZ = tzArrowRotation }
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = timezoneMenuExpanded,
                                onDismissRequest = { timezoneMenuExpanded = false },
                                containerColor = tokens.surfaceCardElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.heightIn(max = 340.dp)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                text = "跟随系统自动切换（推荐）",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isFollowSystemTz) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isFollowSystemTz) tokens.accentBlue else tokens.textPrimary
                                            )
                                            Text(
                                                text = "当前识别：$liveSystemChinese",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textMuted
                                            )
                                        }
                                    },
                                    trailingIcon = if (isFollowSystemTz) {
                                        { Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        onUpdateTimezone(TimeUtils.SYSTEM_TIMEZONE)
                                        timezoneMenuExpanded = false
                                    }
                                )
                                HorizontalDivider(color = tokens.rimBorder.copy(alpha = 0.5f))
                                TimeUtils.QUICK_PICK_TIMEZONES.forEach { tz ->
                                    val active = !isFollowSystemTz && settings.timezone == tz
                                    val fullLabel = TimeUtils.formatTimezoneChinese(tz, includeOffset = true)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = fullLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                                color = if (active) tokens.accentBlue else tokens.textPrimary
                                            )
                                        },
                                        trailingIcon = if (active) {
                                            { Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        onClick = {
                                            onUpdateTimezone(tz)
                                            timezoneMenuExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider(color = tokens.rimBorder.copy(alpha = 0.5f))
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Default.Search, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp))
                                    },
                                    text = {
                                        Text(
                                            text = "搜索全部城市…",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.accentBlue
                                        )
                                    },
                                    onClick = {
                                        timezoneMenuExpanded = false
                                        timezoneSearchQuery = ""
                                        showTimezonePickerSheet = true
                                    }
                                )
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
                                                val nowDate = TimeUtils.toLocalDate(System.currentTimeMillis(), settings.timezone)
                                                DatePickerDialog(
                                                    context,
                                                    { _, y, m, d ->
                                                        val iso = "%04d-%02d-%02d".format(Locale.US, y, m + 1, d)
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
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        settings.customHolidays.forEach { dateStr ->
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

                // ==================== 分组 5：后台提醒权限检查（权限不全时自动展开） ====================
                item(key = "settings_permissions") {
                val permOkCount = listOf(hasNotifPerm, hasExactAlarmPerm, isIgnoringBattery).count { it }
                val oemBrand = remember { "${Build.MANUFACTURER} ${Build.BRAND}".lowercase(Locale.US) }
                val isHonorOrHuawei = "honor" in oemBrand || "huawei" in oemBrand
                val isXiaomi = "xiaomi" in oemBrand || "redmi" in oemBrand || "poco" in oemBrand
                CollapsibleSettingsCard(
                    icon = Icons.Default.Shield,
                    tint = if (permOkCount == 3) tokens.semanticGreen else tokens.semanticWarning,
                    title = "后台提醒权限检查",
                    subtitle = if (permOkCount == 3) "基础权限已全开 (3/3) · 含后台启动防杀引导" else "基础权限 $permOkCount/3 · 点此展开修复",
                    initiallyExpanded = permOkCount < 3
                ) {
                        HealthCheckRow("通知权限（含横幅与锁屏）", "统一走「叮咚任务提醒」单通道，确保横幅已开", hasNotifPerm) {
                            openNotificationSettings(context)
                        }
                        HealthCheckRow("精准闹钟权限（Android 12+）", "确保息屏与后台到点准时唤醒", hasExactAlarmPerm) {
                            openExactAlarmSettings(context)
                        }
                        HealthCheckRow("忽略系统电池优化", "将「叮咚记」设为「不允许优化」防休眠拦截", isIgnoringBattery) {
                            openBatteryOptimizationSettings(context)
                        }
                        OemActionRow(
                            title = if (isHonorOrHuawei) "应用启动管理 → 改为手动管理（必开）" else "后台自启动与后台活动（国产机必开）",
                            subtitle = if (isHonorOrHuawei) {
                                "关闭「自动管理」，全勾自启动 / 关联启动 / 后台活动"
                            } else {
                                "未放行后台活动时，划掉软件后系统会拦截闹钟唤醒"
                            },
                            actionText = "去设置"
                        ) {
                            openAutoStartSettings(context)
                        }
                        OemActionRow(
                            title = if (isXiaomi) "应用省电策略 → 选「无限制」" else "应用信息与耗电详情",
                            subtitle = if (isXiaomi) {
                                "小米澎湃OS需单独将省电策略设为「无限制」"
                            } else {
                                "可在此核对耗电详情、启动管理与通知横幅设置"
                            },
                            actionText = "打开"
                        ) {
                            openOemPowerStrategySettings(context, isXiaomi)
                        }
                        Text(
                            text = when {
                                isHonorOrHuawei ->
                                    "荣耀 MagicOS 防漏提醒 3 步：① 设置 → 应用 → 应用启动管理 → 关掉「自动管理」并全勾 3 项 ② 电池优化设为「不允许」③ 多任务卡片下拉加锁。"
                                isXiaomi ->
                                    "小米澎湃OS 防漏提醒 3 步：① 开启「自启动」② 省电策略选「无限制」③ 多任务界面长按卡片加锁。"
                                else ->
                                    "若不打开软件不提醒，请在系统设置中允许本应用自启动、后台活动与忽略电池优化，并在多任务界面加锁。"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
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
                                    text = "5 秒后测试后台提醒（点完可立刻划掉或锁屏验证）",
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

                        // 公开仓库已免填 Token，仅保留极轻量默认收起的高级入口（点击可展开配置）
                        var showTokenEditor by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = when {
                                    showTokenEditor -> "收起 Token 配置 ▴"
                                    settings.githubToken.isNotBlank() -> "高级：已配置 GitHub Token ▾"
                                    else -> "高级：配置 GitHub Token（防限流）▾"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showTokenEditor = !showTokenEditor }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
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
            val slotIdx = pickingWheelSlotIndex ?: cachedWheelSlot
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
                        .weight(1f, fill = false)
                        .heightIn(max = 360.dp),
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

        // AI 模型配置抽屉：首屏仅呈现核心 4 项（服务商 / 模型 / Key / 测试与保存），低频项折叠进「更多选项」
        ObsidianInWindowBottomSheet(
            visible = showAiConfigDrawer,
            onDismiss = {
                isCreatingNewProfile = false
                showAdvancedAiOptions = false
                showAiConfigDrawer = false
            },
            containerColor = tokens.surfaceCardElevated,
            maxHeightFraction = 0.88f
        ) { _ ->
            val draftPreset = remember(draftProviderId) { AiProviderPreset.fromId(draftProviderId) }
            val showBaseUrlPrimary = draftPreset == AiProviderPreset.CUSTOM ||
                (baseUrl.isNotBlank() && baseUrl.trim() != draftPreset.baseUrl)
            val allModelOptions = remember(draftPreset, draftProviderId, settings.providerId, settings.discoveredModels, draftFetchedModels) {
                val discovered = if (draftProviderId == settings.providerId) settings.discoveredModels else emptyList()
                (draftFetchedModels + discovered + draftPreset.suggestedModels).distinct()
            }
            var modelMenuExpanded by remember { mutableStateOf(false) }
            var providerMenuExpanded by remember { mutableStateOf(false) }
            var modelFilterQuery by remember(draftProviderId, draftFetchedModels) { mutableStateOf("") }
            var showAllFetchedModels by remember(draftProviderId, draftFetchedModels) { mutableStateOf(false) }
            val providerPresets = AiProviderPreset.entries
            val duplicateProfileNames = remember(settings.savedAiProfiles) {
                settings.savedAiProfiles.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
            }
            val drawerBackupOrderById = remember(settings.savedAiProfiles, settings.activeAiProfileId) {
                var rank = 0
                settings.savedAiProfiles.associate { p ->
                    p.id to if (p.id == settings.activeAiProfileId) 0 else ++rank
                }
            }
            val detectedKeyPreset = remember(apiKey, draftProviderId) {
                AiProviderPreset.detectFromApiKey(apiKey)?.takeIf { it.id != draftProviderId }
            }
            val zhipuMissingDotWarning = remember(draftProviderId, apiKey) {
                val trimmed = apiKey.trim()
                draftProviderId == AiProviderPreset.ZHIPU.id &&
                    trimmed.length >= 20 &&
                    !trimmed.contains('.')
            }
            val rankedFetchedModels = remember(draftFetchedModels, draftProviderId, settings.cachedModelInsights) {
                draftFetchedModels.sortedBy { id ->
                    when (resolveAiModelInsight(id, draftProviderId, settings.cachedModelInsights).tier) {
                        AiModelTier.RECOMMENDED -> 0
                        AiModelTier.STANDARD -> 1
                        AiModelTier.SPECIALIZED -> 2
                    }
                }
            }
            val filteredFetchedModels = remember(rankedFetchedModels, modelFilterQuery, draftProviderId, settings.cachedModelInsights) {
                val q = modelFilterQuery.trim().lowercase(Locale.US)
                if (q.isEmpty()) {
                    rankedFetchedModels
                } else {
                    rankedFetchedModels.filter { id ->
                        val insight = resolveAiModelInsight(id, draftProviderId, settings.cachedModelInsights)
                        id.lowercase(Locale.US).contains(q) ||
                            insight.badge.lowercase(Locale.US).contains(q) ||
                            insight.summary.lowercase(Locale.US).contains(q)
                    }
                }
            }
            val modelLooksDeprecated = remember(draftFetchedModels, model) {
                val cur = model.trim()
                draftFetchedModels.isNotEmpty() && cur.isNotEmpty() &&
                    draftFetchedModels.none { it.equals(cur, ignoreCase = true) }
            }
            val hasUnsavedChanges = remember(
                isCreatingNewProfile,
                activeProfile,
                draftProviderId,
                baseUrl,
                model,
                apiKey,
                profileNameInput
            ) {
                isCreatingNewProfile || activeProfile == null ||
                    draftProviderId != activeProfile.providerId ||
                    baseUrl.trim() != activeProfile.baseUrl.trim() ||
                    model.trim() != activeProfile.model.trim() ||
                    apiKey.trim() != activeProfile.apiKey.trim() ||
                    (profileNameInput.trim().isNotEmpty() && profileNameInput.trim() != activeProfile.name.trim())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 极简顶栏：标题 + 新建/取消新建切换 + 关闭
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isCreatingNewProfile) "新建 AI 方案" else "AI 模型配置",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isCreatingNewProfile) {
                            Surface(
                                modifier = Modifier.bounceClick {
                                    isCreatingNewProfile = false
                                    onClearDraftFetchedModels()
                                    draftProviderId = settings.providerId
                                    baseUrl = settings.baseUrl
                                    model = settings.model
                                    apiKey = settings.apiKey
                                    profileNameInput = activeProfile?.name.orEmpty()
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.surfaceSubtle,
                                border = BorderStroke(0.65.dp, tokens.rimBorderStrong),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = "取消新建",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else if (settings.savedAiProfiles.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.bounceClick {
                                    isCreatingNewProfile = true
                                    profileNameInput = ""
                                    apiKey = ""
                                    onClearDraftFetchedModels()
                                    if (draftPreset != AiProviderPreset.CUSTOM) {
                                        baseUrl = draftPreset.baseUrl
                                        model = draftPreset.defaultModel
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.surfaceSubtle,
                                border = BorderStroke(0.65.dp, tokens.rimBorderStrong),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, tint = tokens.accentBlue, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "新建",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accentBlue
                                    )
                                }
                            }
                        }
                        IconButton(onClick = {
                            isCreatingNewProfile = false
                            showAdvancedAiOptions = false
                            showAiConfigDrawer = false
                        }) {
                            Icon(Icons.Default.Close, "关闭", tint = tokens.textSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // 容灾梯队状态条 + 一键全通道体检（让小白一眼看清主备兜底是否就绪、哪条通道活着）
                if (settings.savedAiProfiles.isNotEmpty()) {
                    val backupCount = (settings.savedAiProfiles.size - 1).coerceAtLeast(0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            backupCount > 0 && settings.autoFailoverEnabled -> tokens.semanticGreen
                                            backupCount == 0 -> tokens.semanticWarning
                                            else -> tokens.textMuted
                                        }
                                    )
                            )
                            Text(
                                text = when {
                                    backupCount > 0 && settings.autoFailoverEnabled ->
                                        "容灾就绪：主力异常自动按 备1→备$backupCount 接管"
                                    backupCount > 0 ->
                                        "共 ${settings.savedAiProfiles.size} 套方案（自动容灾已关）"
                                    else ->
                                        "当前仅 1 套方案，建议再加 1 套免费备用防崩"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (settings.savedAiProfiles.size >= 2) {
                            Surface(
                                modifier = Modifier.bounceClick(enabled = !isCheckingAllProfiles) {
                                    onCheckAllAiProfilesHealth()
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.surfaceSubtle,
                                border = BorderStroke(0.65.dp, tokens.rimBorderStrong),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isCheckingAllProfiles) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(11.dp),
                                            strokeWidth = 1.6.dp,
                                            color = tokens.accentBlue
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.NetworkCheck,
                                            contentDescription = "一键体检全部方案",
                                            tint = tokens.accentBlue,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isCheckingAllProfiles) "体检中" else "一键体检",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accentBlue,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // 已保存方案主/备梯队：改为纵向卡片列表，每条方案完整展示名称、模型、体检延迟与直删按钮（杜绝横向滚动截断）
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        settings.savedAiProfiles.forEach { profile ->
                            val selected = !isCreatingNewProfile && profile.id == settings.activeAiProfileId
                            val roleRank = drawerBackupOrderById[profile.id] ?: 0
                            val roleLabel = if (profile.id == settings.activeAiProfileId) "主力" else "备$roleRank"
                            val health = profileHealthMap[profile.id]
                            val cardBg by animateColorAsState(
                                targetValue = if (selected) {
                                    tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.11f)
                                } else tokens.surfaceSubtle,
                                animationSpec = tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
                                label = "aiProfileBg_${profile.id}"
                            )
                            val cardBorder by animateColorAsState(
                                targetValue = when {
                                    selected -> tokens.accentBlue
                                    health != null && !health.ok -> tokens.semanticUrgent.copy(alpha = 0.6f)
                                    else -> tokens.rimBorder
                                },
                                animationSpec = tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
                                label = "aiProfileBorder_${profile.id}"
                            )
                            val displayLabel = remember(profile.name, profile.apiKey, duplicateProfileNames) {
                                if (profile.name in duplicateProfileNames && profile.apiKey.length >= 4) {
                                    "${profile.name} · ${profile.apiKey.takeLast(4)}"
                                } else profile.name
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounceClick {
                                        isCreatingNewProfile = false
                                        if (profile.id != settings.activeAiProfileId) {
                                            onSelectAiProfile(profile.id)
                                        }
                                    },
                                shape = RoundedCornerShape(13.dp),
                                color = cardBg,
                                border = BorderStroke(if (selected) 0.9.dp else 0.65.dp, cardBorder),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 11.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = if (selected) {
                                            tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.28f else 0.16f)
                                        } else tokens.surfaceCardElevated,
                                        tonalElevation = 0.dp
                                    ) {
                                        Text(
                                            text = roleLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) tokens.accentBlue else tokens.textSecondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (health != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(if (health.ok) tokens.semanticGreen else tokens.semanticUrgent)
                                                )
                                            }
                                            Text(
                                                text = displayLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (selected) tokens.accentBlue else tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (health != null && health.ok) {
                                                Text(
                                                    text = if (health.latencyMs < 1000L) "${health.latencyMs}ms"
                                                    else "${"%.1f".format(Locale.US, health.latencyMs / 1000.0)}s",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                                                    color = tokens.semanticGreen
                                                )
                                            }
                                        }
                                        Text(
                                            text = profile.model.ifBlank { "未填写模型" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .bounceClick {
                                                if (profile.id == settings.activeAiProfileId) {
                                                    isCreatingNewProfile = false
                                                }
                                                onDeleteAiProfile(profile.id)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "删除方案 ${profile.name}",
                                            tint = if (selected) tokens.accentBlue.copy(alpha = 0.85f) else tokens.textMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 仅 1 套方案时顺手给出整行「+ 加个备用防崩」引导按钮
                        if (settings.savedAiProfiles.size == 1 && !isCreatingNewProfile) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounceClick {
                                        isCreatingNewProfile = true
                                        profileNameInput = ""
                                        apiKey = ""
                                        onClearDraftFetchedModels()
                                        val suggestedBackup = if (settings.providerId == AiProviderPreset.ZHIPU.id) {
                                            AiProviderPreset.DEEPSEEK
                                        } else {
                                            AiProviderPreset.ZHIPU
                                        }
                                        draftProviderId = suggestedBackup.id
                                        baseUrl = suggestedBackup.baseUrl
                                        model = suggestedBackup.defaultModel
                                    },
                                shape = RoundedCornerShape(13.dp),
                                color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.14f else 0.08f),
                                border = BorderStroke(0.7.dp, tokens.accentBlue.copy(alpha = 0.42f)),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Add, null, tint = tokens.accentBlue, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "添加免费备用方案（主通道崩了自动接管）",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accentBlue
                                    )
                                }
                            }
                        }
                    }

                    // 若当前选中的方案在最近一次一键体检中报错，直接在下方展示人话诊断，不用再点一次测连
                    val activeHealthErr = activeProfile?.let { profileHealthMap[it.id] }?.takeIf { !it.ok && !isCreatingNewProfile && apiPingResult == null }
                    if (activeHealthErr != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.semanticUrgent.copy(alpha = 0.12f),
                            border = BorderStroke(0.6.dp, tokens.semanticUrgent.copy(alpha = 0.32f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = activeHealthErr.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.semanticUrgent,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // 服务商下拉选择器（支持 12 家主流 OpenAI 兼容服务商 + 自定义中转站，与上方方案胶囊清晰分层）
                val providerReduceMotion = rememberReduceMotion()
                val providerChevronRot by animateFloatAsState(
                    targetValue = if (providerMenuExpanded) 180f else 0f,
                    animationSpec = if (providerReduceMotion) tween(0) else tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
                    label = "providerDropdownArrow"
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick { providerMenuExpanded = true },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surfaceSubtle,
                        border = BorderStroke(
                            0.75.dp,
                            if (providerMenuExpanded) tokens.accentBlue else tokens.rimBorder
                        ),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "API 服务商",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textMuted
                                )
                                Text(
                                    text = draftPreset.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = draftPreset.tagline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "切换 API 服务商",
                                tint = tokens.textSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = providerChevronRot }
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = providerMenuExpanded,
                        onDismissRequest = { providerMenuExpanded = false },
                        containerColor = tokens.surfaceCardElevated,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.heightIn(max = 360.dp)
                    ) {
                        providerPresets.forEach { preset ->
                            val isSelected = preset.id == draftProviderId
                            DropdownMenuItem(
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = preset.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) tokens.accentBlue else tokens.textPrimary
                                        )
                                        Text(
                                            text = preset.tagline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                trailingIcon = if (isSelected) {
                                    { Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    val prevPreset = AiProviderPreset.fromId(draftProviderId)
                                    val prevModel = model.ifBlank { "默认" }
                                    val prevAutoName = "${shortPresetTitle(prevPreset)} · $prevModel"
                                    val prevShortAuto = "${prevPreset.displayName.substringBefore(" /")} · $prevModel"
                                    draftProviderId = preset.id
                                    onClearDraftFetchedModels()
                                    if (preset != AiProviderPreset.CUSTOM) {
                                        baseUrl = preset.baseUrl
                                        model = preset.defaultModel
                                    }
                                    if (profileNameInput == prevAutoName || profileNameInput == prevShortAuto) {
                                        profileNameInput = ""
                                    }
                                    providerMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // 仅自定义厂商或手动改过中转站地址时，才在首屏直接展示 Base URL
                if (showBaseUrlPrimary) {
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
                }

                // API Key（普通文本输入，不启用密码模式，完整保留输入法剪贴板与快捷功能）
                ObsidianTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = "API Key",
                    visualTransformation = VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // 小白防呆 ①：贴入 Key 时自动识别所属厂商（nvapi- / 智谱 ID.密钥 / gsk_ / sk-or-v1- / AIza），一键切对厂商
                if (detectedKeyPreset != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick {
                                draftProviderId = detectedKeyPreset.id
                                baseUrl = detectedKeyPreset.baseUrl
                                model = detectedKeyPreset.defaultModel
                                onClearDraftFetchedModels()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                        border = BorderStroke(0.7.dp, tokens.accentBlue.copy(alpha = 0.45f)),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "识别到 ${detectedKeyPreset.displayName} 密钥，点此一键切换",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentBlue,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "切换 →",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentBlue
                            )
                        }
                    }
                }

                // 小白防呆 ②：智谱 Key 漏复制小数点后半段时实时提醒，避免误撞 401
                if (zhipuMissingDotWarning) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.semanticWarning.copy(alpha = 0.13f),
                        border = BorderStroke(0.65.dp, tokens.semanticWarning.copy(alpha = 0.40f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "智谱完整 Key 包含中间小数点（格式：ID.密钥），请点控制台右侧复制图标重新粘贴",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.semanticWarning,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                        )
                    }
                }

                // 模型名称（支持手动输入/修改 + 一键拉取当前 API 可用模型列表 + 下拉/点选）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ObsidianTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = "模型名称",
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Done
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
                            onDismissRequest = { modelMenuExpanded = false },
                            containerColor = tokens.surfaceCardElevated,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.heightIn(max = 360.dp)
                        ) {
                            allModelOptions.forEach { option ->
                                val isNew = option in settings.pendingNewModels
                                val insight = resolveAiModelInsight(option, draftProviderId, settings.cachedModelInsights)
                                val isSelectedOption = model.trim() == option
                                val badgeColor = when (insight.tier) {
                                    AiModelTier.RECOMMENDED -> tokens.accentBlue
                                    AiModelTier.STANDARD -> tokens.textSecondary
                                    AiModelTier.SPECIALIZED -> tokens.semanticWarning
                                }
                                DropdownMenuItem(
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (isSelectedOption) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelectedOption) tokens.accentBlue else tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Text(
                                                    text = insight.badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = badgeColor,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (isNew) {
                                                    Text(
                                                        "NEW",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = tokens.semanticGreen,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = insight.summary,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    trailingIcon = if (isSelectedOption) {
                                        { Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    onClick = {
                                        model = option
                                        modelMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.bounceClick(enabled = !isProbingModels) {
                            onProbeOfficialModels(draftProviderId, baseUrl, apiKey)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.12f),
                        border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.45f)),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isProbingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.8.dp,
                                    color = tokens.accentBlue
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "拉取模型",
                                    tint = tokens.accentBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = if (isProbingModels) "拉取中" else "拉取",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentBlue,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // 拉取到可用模型后平滑展开可点选列表（支持关键词速筛 + 专治 NVIDIA 旧模型下线的一键换新）
                AnimatedVisibility(
                    visible = draftFetchedModels.isNotEmpty(),
                    enter = if (reduceMotion) {
                        fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                    } else {
                        expandVertically(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut)) +
                            fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                    },
                    exit = if (reduceMotion) {
                        fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                    } else {
                        shrinkVertically(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)) +
                            fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (modelLooksDeprecated && draftFetchedModels.isNotEmpty()) {
                            val topFresh = draftFetchedModels.first()
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounceClick { model = topFresh },
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.semanticWarning.copy(alpha = 0.14f),
                                border = BorderStroke(0.65.dp, tokens.semanticWarning.copy(alpha = 0.42f)),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "当前模型未在最新在线列表，推荐换用 $topFresh",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.semanticWarning,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "一键替换",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.semanticWarning
                                    )
                                }
                            }
                        }

                        if (draftFetchedModels.size > 5) {
                            ObsidianTextField(
                                value = modelFilterQuery,
                                onValueChange = { modelFilterQuery = it },
                                label = "搜模型或用途（共 ${draftFetchedModels.size} 个，如 识图 / 免费 / qwen）",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // 模型解读状态栏：展示本地缓存进度 + 主 AI 一键解读并持久化保存按钮
                        val cachedCountInFetched = remember(draftFetchedModels, settings.cachedModelInsights) {
                            draftFetchedModels.count { it.trim().lowercase(Locale.US) in settings.cachedModelInsights }
                        }
                        val hasWorkingMainApi = settings.apiKey.isNotBlank() && settings.baseUrl.isNotBlank() && settings.model.isNotBlank()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    isEnrichingModelInsights -> "主 AI 正在解读模型并保存到本地…"
                                    cachedCountInFetched > 0 -> "已本地保存 $cachedCountInFetched/${draftFetchedModels.size} 条主 AI 解读"
                                    else -> "按中文待办好用度排序"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEnrichingModelInsights) tokens.accentBlue else tokens.textMuted,
                                modifier = Modifier.weight(1f)
                            )
                            if (hasWorkingMainApi) {
                                Surface(
                                    modifier = Modifier.bounceClick(enabled = !isEnrichingModelInsights) {
                                        onEnrichModelsWithMainApi(draftProviderId, draftFetchedModels)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                                    border = BorderStroke(0.65.dp, tokens.accentBlue.copy(alpha = 0.42f)),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isEnrichingModelInsights) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(11.dp),
                                                strokeWidth = 1.6.dp,
                                                color = tokens.accentBlue
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = "主AI解读模型",
                                                tint = tokens.accentBlue,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isEnrichingModelInsights) "解读中" else if (cachedCountInFetched > 0) "重新解读" else "主AI解读",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.accentBlue,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        // 纵向结构化模型推荐列表（彻底杜绝横向长条，逐条附带中文用途与好不好用说明）
                        val isSearchingModels = modelFilterQuery.isNotBlank()
                        val primaryVisibleModels = remember(filteredFetchedModels, isSearchingModels, showAllFetchedModels, model) {
                            if (isSearchingModels || showAllFetchedModels || filteredFetchedModels.size <= 4) {
                                filteredFetchedModels
                            } else {
                                val top = filteredFetchedModels.take(4).toMutableList()
                                val cur = model.trim()
                                if (cur.isNotEmpty() && cur in filteredFetchedModels && cur !in top) {
                                    top.add(0, cur)
                                }
                                top
                            }
                        }
                        val hiddenModelCount = (filteredFetchedModels.size - primaryVisibleModels.size).coerceAtLeast(0)

                        if (primaryVisibleModels.isEmpty()) {
                            Text(
                                text = "未找到匹配「$modelFilterQuery」的模型，可清空筛选词查看推荐列表",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                primaryVisibleModels.forEach { fetchedModel ->
                                    val selected = model.trim() == fetchedModel
                                    val insight = resolveAiModelInsight(fetchedModel, draftProviderId, settings.cachedModelInsights)
                                    val badgeTint = when (insight.tier) {
                                        AiModelTier.RECOMMENDED -> tokens.accentBlue
                                        AiModelTier.STANDARD -> tokens.textSecondary
                                        AiModelTier.SPECIALIZED -> tokens.semanticWarning
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bounceClick { model = fetchedModel },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.11f)
                                        } else tokens.surfaceSubtle,
                                        border = BorderStroke(
                                            if (selected) 0.9.dp else 0.6.dp,
                                            if (selected) tokens.accentBlue else tokens.rimBorder
                                        ),
                                        tonalElevation = 0.dp
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = fetchedModel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (selected) tokens.accentBlue else tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = badgeTint.copy(alpha = if (tokens.isDark) 0.18f else 0.12f),
                                                    tonalElevation = 0.dp
                                                ) {
                                                    Text(
                                                        text = insight.badge,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = badgeTint,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "已选",
                                                        tint = tokens.accentBlue,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = insight.summary,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                if (!isSearchingModels && (hiddenModelCount > 0 || (showAllFetchedModels && filteredFetchedModels.size > 4))) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bounceClick { showAllFetchedModels = !showAllFetchedModels },
                                        shape = RoundedCornerShape(10.dp),
                                        color = tokens.surfaceSubtle.copy(alpha = 0.7f),
                                        border = BorderStroke(0.6.dp, tokens.rimBorder),
                                        tonalElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = if (showAllFetchedModels) {
                                                    "收起其余 ${filteredFetchedModels.size - 4} 个备选/冷门模型"
                                                } else {
                                                    "展开其余 $hiddenModelCount 个备选/冷门模型"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = tokens.textSecondary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = if (showAllFetchedModels) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = tokens.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!modelProbeMessage.isNullOrBlank()) {
                    Text(
                        text = modelProbeMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }

                // 仅在真正发现官网新模型且当前未手动拉取草稿列表时，以纵向紧凑卡片展示
                if (draftFetchedModels.isEmpty() && draftProviderId == settings.providerId && settings.pendingNewModels.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "发现官网新模型（点选即可切换）",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentBlue
                            )
                            Text(
                                text = "忽略",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .bounceClick(onClick = onDismissPendingNewModels)
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        settings.pendingNewModels.take(3).forEach { newModel ->
                            val insight = resolveAiModelInsight(newModel, draftProviderId, settings.cachedModelInsights)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounceClick {
                                        model = newModel
                                        onApplyDiscoveredModel(newModel)
                                    },
                                shape = RoundedCornerShape(11.dp),
                                color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.14f else 0.08f),
                                border = BorderStroke(0.6.dp, tokens.accentBlue.copy(alpha = 0.36f)),
                                tonalElevation = 0.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "$newModel · ${insight.badge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.accentBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = insight.summary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 精简双按钮：测试连接 + 保存并生效（消除 4 按钮心智负担）
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick(enabled = !isTestingApi) {
                                onTestApiConnection(baseUrl, model, apiKey)
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.surfaceSubtle,
                        border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isTestingApi) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = tokens.accentBlue)
                            } else {
                                Icon(Icons.Default.NetworkCheck, null, tint = tokens.textPrimary, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isTestingApi) "测试中..." else "测试连接",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    val saveBtnContainer by animateColorAsState(
                        targetValue = if (hasUnsavedChanges) tokens.accentBlue else tokens.accentBlue.copy(alpha = 0.72f),
                        animationSpec = tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
                        label = "aiSaveBtnContainer"
                    )
                    Button(
                        onClick = {
                            val targetId = if (isCreatingNewProfile) null else activeProfile?.id
                            onSaveAiProfile(
                                profileNameInput,
                                draftProviderId,
                                baseUrl,
                                model,
                                apiKey,
                                settings.disableThinking,
                                targetId
                            )
                            isCreatingNewProfile = false
                            showAdvancedAiOptions = false
                            showAiConfigDrawer = false
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = saveBtnContainer, contentColor = tokens.onAccent),
                        contentPadding = PaddingValues(vertical = 11.dp, horizontal = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when {
                                isCreatingNewProfile -> "保存新方案"
                                hasUnsavedChanges && activeProfile != null -> "保存修改"
                                else -> "保存"
                            },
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
                        shape = RoundedCornerShape(12.dp),
                        color = tint.copy(alpha = 0.14f),
                        border = BorderStroke(0.6.dp, tint.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = res.message,
                            color = tint,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                // 核心高频开关：故障自动容灾切备用 + 单条识别自动保存
                ObsidianSwitchRow(
                    title = "故障自动切备用方案",
                    subtitle = "主通道崩溃 / 限流 / 超时 / 404 时，自动接管对话、识图与语音",
                    checked = settings.autoFailoverEnabled,
                    onCheckedChange = onSetAutoFailoverEnabled
                )

                ObsidianSwitchRow(
                    title = "单条识别自动保存",
                    subtitle = "多条或需修改已有备忘时仍会先确认",
                    checked = settings.autoSaveAfterAi,
                    onCheckedChange = onSetAutoSaveAfterAi
                )

                // 低频高级项统一折叠：仅在有实际状态时才显示精简摘要
                val supportsBalance = draftPreset == AiProviderPreset.DEEPSEEK || draftPreset == AiProviderPreset.CUSTOM
                val advancedSummary = remember(
                    supportsBalance,
                    settings.lastKnownBalance,
                    settings.disableThinking,
                    settings.allowThinkingForReorder
                ) {
                    buildList {
                        if (supportsBalance) {
                            settings.lastKnownBalance?.let { add("余额 ${"%.2f".format(Locale.US, it)}") }
                        }
                        when {
                            settings.disableThinking && settings.allowThinkingForReorder -> add("仅重排思考")
                            settings.disableThinking -> add("关思考")
                            !settings.allowThinkingForReorder -> add("重排关思考")
                            else -> Unit
                        }
                    }.joinToString(" · ")
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick { showAdvancedAiOptions = !showAdvancedAiOptions },
                    shape = RoundedCornerShape(13.dp),
                    color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.50f else 0.75f),
                    border = BorderStroke(0.65.dp, tokens.rimBorder),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "更多选项",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (advancedSummary.isNotEmpty()) {
                                Text(
                                    text = advancedSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            val advChevronRot by animateFloatAsState(
                                targetValue = if (showAdvancedAiOptions) 180f else 0f,
                                animationSpec = tween(
                                    durationMillis = if (reduceMotion) 0 else TaskBrainMotion.MICRO_MS,
                                    easing = TaskBrainMotion.EaseOut
                                ),
                                label = "aiAdvancedChevronRot"
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = if (showAdvancedAiOptions) "收起更多选项" else "展开更多选项",
                                tint = tokens.textSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = advChevronRot }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showAdvancedAiOptions,
                    enter = if (reduceMotion) {
                        fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                    } else {
                        expandVertically(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut)) +
                            fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                    },
                    exit = if (reduceMotion) {
                        fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                    } else {
                        shrinkVertically(tween(TaskBrainMotion.ROUTE_EXIT_MS, easing = TaskBrainMotion.EaseOut)) +
                            fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.42f else 0.65f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        ObsidianTextField(
                            value = profileNameInput,
                            onValueChange = { profileNameInput = it },
                            label = "方案名称（留空自动命名）",
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!showBaseUrlPrimary) {
                            ObsidianTextField(
                                value = baseUrl,
                                onValueChange = { baseUrl = it },
                                label = "Base URL（如需中转站可修改）",
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        ObsidianSwitchRow(
                            title = "关闭深度思考",
                            subtitle = "日常解析快速响应，不支持自动忽略",
                            checked = settings.disableThinking,
                            onCheckedChange = onSetDisableThinking
                        )

                        ObsidianSwitchRow(
                            title = "重排允许深度思考",
                            subtitle = "一键AI重排时深度思考权重与排期",
                            checked = settings.allowThinkingForReorder,
                            onCheckedChange = onSetAllowThinkingForReorder
                        )

                        // 仅支持余额接口的服务商（DeepSeek / 自定义中转）且已保存 Key 时才展示余额项
                        if (supportsBalance && !isCreatingNewProfile && settings.apiKey.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = settings.lastKnownBalance?.let {
                                            "API 余额：${"%.2f".format(Locale.US, it)} ${settings.lastKnownBalanceCurrency}"
                                        } ?: "API 余额：未查询",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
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
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                                title = "低余额提醒",
                                subtitle = "低于 ${"%.2f".format(Locale.US, settings.lowBalanceThreshold)} ${settings.lastKnownBalanceCurrency} 时提醒",
                                checked = settings.lowBalanceAlertEnabled,
                                onCheckedChange = onUpdateLowBalanceAlertEnabled
                            )

                            if (settings.lowBalanceAlertEnabled) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0.5, 1.0, 2.0, 5.0, 10.0).forEach { th ->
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

                        // 自动检查官网新模型频率
                        Text(
                            text = "后台自动检查新模型",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "关闭", 12 to "12h", 24 to "每天", 72 to "3天", 168 to "每周").forEach { (hours, label) ->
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

                        // 容灾顺位微调（当保存 >=2 套方案时，可自由调整备用接管先后顺序）
                        if (!isCreatingNewProfile && activeProfile != null && settings.savedAiProfiles.size >= 2) {
                            val curIdx = settings.savedAiProfiles.indexOfFirst { it.id == activeProfile.id }
                            if (curIdx >= 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "方案列表顺位（第 ${curIdx + 1}/${settings.savedAiProfiles.size} 位）",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.textSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            modifier = Modifier.bounceClick(enabled = curIdx > 0) {
                                                onMoveAiProfileOrder(activeProfile.id, -1)
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = tokens.surfaceCardElevated.copy(alpha = if (curIdx > 0) 1f else 0.45f),
                                            border = BorderStroke(0.6.dp, tokens.rimBorderStrong),
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = "前移",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (curIdx > 0) tokens.textPrimary else tokens.textMuted,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                        Surface(
                                            modifier = Modifier.bounceClick(enabled = curIdx < settings.savedAiProfiles.lastIndex) {
                                                onMoveAiProfileOrder(activeProfile.id, +1)
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = tokens.surfaceCardElevated.copy(alpha = if (curIdx < settings.savedAiProfiles.lastIndex) 1f else 0.45f),
                                            border = BorderStroke(0.6.dp, tokens.rimBorderStrong),
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = "后移",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (curIdx < settings.savedAiProfiles.lastIndex) tokens.textPrimary else tokens.textMuted,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 当前方案另存 / 删除（低频操作，不打扰主表单）
                        if (!isCreatingNewProfile && activeProfile != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .bounceClick {
                                            onSaveAiProfile(
                                                profileNameInput,
                                                draftProviderId,
                                                baseUrl,
                                                model,
                                                apiKey,
                                                settings.disableThinking,
                                                null
                                            )
                                        },
                                    shape = RoundedCornerShape(999.dp),
                                    color = tokens.surfaceCardElevated,
                                    border = BorderStroke(0.65.dp, tokens.rimBorderStrong),
                                    tonalElevation = 0.dp
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "另存为新方案",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .bounceClick {
                                            onDeleteAiProfile(activeProfile.id)
                                            showAdvancedAiOptions = false
                                        },
                                    shape = RoundedCornerShape(999.dp),
                                    color = tokens.semanticUrgent.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                                    border = BorderStroke(0.65.dp, tokens.semanticUrgent.copy(alpha = 0.35f)),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, null, tint = tokens.semanticUrgent, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "删除此方案",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.semanticUrgent,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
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

internal fun shortPresetTitle(preset: AiProviderPreset): String =
    preset.displayName.substringBefore(" /")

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
    val reduceMotion = rememberReduceMotion()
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
                enter = if (reduceMotion) {
                    fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                } else {
                    expandVertically(spring(dampingRatio = 0.86f, stiffness = 460f)) +
                        fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                } else {
                    shrinkVertically(spring(dampingRatio = 0.90f, stiffness = 520f)) +
                        fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                }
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
internal fun ObsidianSwitchRow(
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

@Composable
private fun OemActionRow(title: String, subtitle: String, actionText: String, onAction: () -> Unit) {
    val tokens = LocalTaskBrainTokens.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(tokens.accentBlue.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(tokens.accentBlue))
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
            color = tokens.accentBlue.copy(alpha = 0.14f),
            border = BorderStroke(0.6.dp, tokens.accentBlue.copy(alpha = 0.35f)),
            tonalElevation = 0.dp
        ) {
            Text(
                text = actionText,
                color = tokens.accentBlue,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

private fun openAutoStartSettings(context: Context) {
    val candidates = listOf(
        // 荣耀 MagicOS 应用启动管理（若新版拦截 START_MODULE_UI，自动安全降级至应用详情页）
        Intent().setComponent(
            ComponentName(
                "com.hihonor.systemmanager",
                "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
            )
        ),
        Intent().setComponent(
            ComponentName(
                "com.hihonor.systemmanager",
                "com.hihonor.systemmanager.appcontrol.activity.StartupAppControlActivity"
            )
        ),
        // 华为 EMUI / HarmonyOS 应用启动管理
        Intent().setComponent(
            ComponentName(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
            )
        ),
        // 小米 / 红米 / POCO（HyperOS & MIUI 自启动管理）
        Intent().setComponent(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            )
        ),
        // OPPO / 一加 / 真我
        Intent().setComponent(
            ComponentName(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity"
            )
        ),
        // vivo / iQOO
        Intent().setComponent(
            ComponentName(
                "com.iqoo.secure",
                "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"
            )
        ),
        // 兜底：系统应用详情页（荣耀 MagicOS 在此点「耗电详情 → 应用启动管理」即可）
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    )
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
}

private fun openOemPowerStrategySettings(context: Context, isXiaomi: Boolean) {
    if (isXiaomi) {
        val miuiPower = Intent().apply {
            component = ComponentName(
                "com.miui.powerkeeper",
                "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
            )
            putExtra("package_name", context.packageName)
            putExtra("package_label", context.getString(com.hemon.taskbrain.R.string.app_name))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(miuiPower) }.isSuccess) return
    }

    val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(appDetails) }.onFailure {
        openBatteryOptimizationSettings(context)
    }
}
