package com.hemon.taskbrain.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.hemon.taskbrain.R
import com.hemon.taskbrain.ai.ApiPingResult
import com.hemon.taskbrain.data.settings.AiModelTier
import com.hemon.taskbrain.data.settings.AiProviderPreset
import com.hemon.taskbrain.data.settings.SavedAiProfile
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.data.settings.resolveAiModelInsight
import com.hemon.taskbrain.ui.components.ObsidianInWindowBottomSheet
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.components.rememberReduceMotion
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.viewmodel.AiProfileHealthUi
import com.hemon.taskbrain.ui.viewmodel.DraftModelProbeUi
import com.hemon.taskbrain.ui.viewmodel.draftModelProbeKey
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.hypot

private sealed interface AiEditTarget {
    data object MainCore : AiEditTarget
    data class BackupOrb(val profile: SavedAiProfile, val rank: Int) : AiEditTarget
    data object NewBackup : AiEditTarget
}

/**
 * 全屏沉浸式「AI 模型中心」（荣耀设备中心 / 信任环风格）：
 * - 底部半圆发光穹顶 = 当前主力 AI（含蓝色「主力」标牌 + 实时健康/余额）
 * - 上方磨砂玻璃悬浮球 = 备1 / 备2 容灾卫星球（含厂商微光 + 电量槽式健康指示条）
 * - 支持直接向下拖拽备用球落入底部主力穹顶松手切换主力，轻点任意球弹出纵向编辑抽屉
 * - 右上角玻璃「⋮」按钮收口一键全通道体检、添加备用与全部全局 AI 开关
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiHubScreen(
    settings: SettingsState,
    isTestingApi: Boolean,
    apiPingResult: ApiPingResult?,
    isCheckingAllProfiles: Boolean,
    profileHealthMap: Map<String, AiProfileHealthUi>,
    isCheckingBalance: Boolean,
    balanceStatusMessage: String?,
    isProbingModels: Boolean,
    modelProbeMessage: String?,
    draftFetchedModels: List<String>,
    draftModelProbeMap: Map<String, DraftModelProbeUi> = emptyMap(),
    isBatchProbingDraftModels: Boolean = false,
    isEnrichingModelInsights: Boolean,
    onBack: () -> Unit,
    onSaveAiProfile: (String, String, String, String, String, Boolean, String?, Boolean) -> Unit,
    onSelectAiProfile: (String) -> Unit,
    onDeleteAiProfile: (String) -> Unit,
    onMoveAiProfileOrder: (String, Int) -> Unit,
    onSetAutoFailoverEnabled: (Boolean) -> Unit,
    onCheckAllAiProfilesHealth: () -> Unit,
    onTestApiConnection: (String, String, String) -> Unit,
    onSetDisableThinking: (Boolean) -> Unit,
    onSetAllowThinkingForReorder: (Boolean) -> Unit,
    onSetAutoSaveAfterAi: (Boolean) -> Unit,
    onCheckApiBalance: () -> Unit,
    onUpdateLowBalanceAlertEnabled: (Boolean) -> Unit,
    onUpdateLowBalanceThreshold: (Double) -> Unit,
    onProbeOfficialModels: (String, String, String) -> Unit,
    onEnrichModelsWithMainApi: (String, List<String>) -> Unit,
    onClearDraftFetchedModels: () -> Unit,
    onProbeDraftModelsConnectivity: (String, String, String, List<String>) -> Unit = { _, _, _, _ -> },
    onProbeSingleDraftModel: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onUpdateModelProbeIntervalHours: (Int) -> Unit,
    onApplyDiscoveredModel: (String) -> Unit,
    onDismissPendingNewModels: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val reduceMotion = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current

    val activeProfile = remember(settings.savedAiProfiles, settings.activeAiProfileId) {
        settings.savedAiProfiles.firstOrNull { it.id == settings.activeAiProfileId }
    }
    val backupProfiles = remember(settings.savedAiProfiles, activeProfile?.id) {
        settings.savedAiProfiles.filter { it.id != activeProfile?.id }
    }

    var editTarget by remember { mutableStateOf<AiEditTarget?>(null) }
    var showGlobalMenuSheet by remember { mutableStateOf(false) }

    // 拖拽磁吸状态：直接映射手指位置与底部主力穹顶的实时距离（Linked Value）
    var coreDomeBounds by remember { mutableStateOf(Rect.Zero) }
    var draggingProfileId by remember { mutableStateOf<String?>(null) }
    var draggingOrbCenterInRoot by remember { mutableStateOf<Offset?>(null) }

    val coreMagneticProgress = remember(draggingOrbCenterInRoot, coreDomeBounds) {
        val pt = draggingOrbCenterInRoot ?: return@remember 0f
        if (coreDomeBounds.isEmpty) return@remember 0f
        val domeCenter = coreDomeBounds.center
        val dist = hypot((pt.x - domeCenter.x).toDouble(), (pt.y - domeCenter.y).toDouble()).toFloat()
        val maxRange = (coreDomeBounds.width * 1.15f).coerceAtLeast(320f)
        val captureRadius = (coreDomeBounds.width * 0.42f).coerceAtLeast(155f)
        when {
            dist <= captureRadius -> 1f
            dist >= maxRange -> 0f
            else -> ((maxRange - dist) / (maxRange - captureRadius)).coerceIn(0f, 1f)
        }
    }
    val isHoveringCoreDome = draggingProfileId != null && coreMagneticProgress >= 0.88f
    LaunchedEffect(isHoveringCoreDome) {
        if (isHoveringCoreDome) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val coreDomeAccent = remember(settings.providerId) { vendorOrbTint(settings.providerId) }
    val hasMainKey = settings.apiKey.isNotBlank()

    // 极轻呼吸微光（遵循省电/减动效开关，reduceMotion 下零后台无限动画开销）
    val corePulse by if (reduceMotion) {
        remember { mutableStateOf(0.5f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "aiHubAtmosphere")
        infiniteTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "corePulse"
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. 全屏柔和暗夜/云雾散景 + 同心磨砂穹顶弧
        AiHubAtmosphereCanvas(
            isDark = tokens.isDark,
            coreAccent = coreDomeAccent,
            magneticProgress = coreMagneticProgress,
            failoverActive = settings.autoFailoverEnabled && backupProfiles.isNotEmpty(),
            corePulse = corePulse,
            modifier = Modifier.fillMaxSize()
        )

        // 2. 前景星环布局：顶栏 / 中部悬浮备用球 / 底部主力发光穹顶
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 顶栏（复刻参考图：左圆玻璃返回、中标题、右圆玻璃 ⋮）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HubGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "返回设置",
                    iconSize = 24.dp,
                    onClick = onBack
                )

                Text(
                    text = "AI 模型中心",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary
                )

                HubGlassCircleButton(
                    icon = Icons.Default.MoreVert,
                    contentDescription = "更多 AI 设置与体检",
                    iconSize = 20.dp,
                    onClick = { showGlobalMenuSheet = true }
                )
            }

            // 极克制单行提示胶囊（体检中 / 拖拽磁吸提示 / 容灾守护态）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                val hintText = when {
                    isHoveringCoreDome -> "松手即可设为当前主力"
                    draggingProfileId != null -> "拖到底部穹顶即可切换主力"
                    isCheckingAllProfiles -> "正在并发体检全部通道…"
                    !hasMainKey -> "点击底部穹顶，30 秒配置主力 AI"
                    backupProfiles.isEmpty() -> "再加 1 颗备用球，主通道崩溃自动接管"
                    settings.autoFailoverEnabled -> "自动容灾已就绪 · 拖动备用球到底部可切主力"
                    else -> "共 ${settings.savedAiProfiles.size} 套方案 · 点右上角可开启自动容灾"
                }
                val hintColor = when {
                    isHoveringCoreDome -> tokens.accentBlue
                    isCheckingAllProfiles -> tokens.accentBlue
                    else -> tokens.textSecondary.copy(alpha = 0.85f)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isHoveringCoreDome) {
                        tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                    } else {
                        if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
                    },
                    border = BorderStroke(
                        0.6.dp,
                        if (isHoveringCoreDome) tokens.accentBlue.copy(alpha = 0.55f)
                        else if (tokens.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
                    ),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isCheckingAllProfiles) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(11.dp),
                                strokeWidth = 1.6.dp,
                                color = tokens.accentBlue
                            )
                        } else if (settings.autoFailoverEnabled && backupProfiles.isNotEmpty() && draggingProfileId == null) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(tokens.semanticGreen)
                            )
                        }
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.labelSmall,
                            color = hintColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 中部轨道区：悬浮磨砂玻璃备用球（对称双列 / 单球，绝不横向滚动）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .zIndex(if (draggingProfileId != null) 8f else 2f),
                contentAlignment = Alignment.Center
            ) {
                val orbitalColumnScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(orbitalColumnScroll, enabled = backupProfiles.size > 4)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // 0 备用：居单颗虚线「+ 添加备用」大球
                    // 1 备用：[备1] + [+ 添加备用] 经典对称双球（与参考图完全同构）
                    // 2 备用：[备1] + [备2] 经典对称双球 + 下方极简「+ 添加备用」微胶囊
                    // >=3 备用：每行 2 颗对称星阵（纵向排布，绝不横滑）
                    if (backupProfiles.isEmpty()) {
                        AddBackupGlassOrb(
                            onClick = {
                                onClearDraftFetchedModels()
                                editTarget = AiEditTarget.NewBackup
                            }
                        )
                    } else if (backupProfiles.size == 1) {
                        val b1 = backupProfiles[0]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BackupSatelliteGlassOrb(
                                profile = b1,
                                rank = 1,
                                health = profileHealthMap[b1.id],
                                isCheckingHealth = isCheckingAllProfiles,
                                isBeingDragged = draggingProfileId == b1.id,
                                onDragStateChanged = { dragging, centerInRoot ->
                                    draggingProfileId = if (dragging) b1.id else null
                                    draggingOrbCenterInRoot = if (dragging) centerInRoot else null
                                },
                                onDroppedOnCore = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectAiProfile(b1.id)
                                },
                                coreDomeBoundsProvider = { coreDomeBounds },
                                onTap = {
                                    onClearDraftFetchedModels()
                                    editTarget = AiEditTarget.BackupOrb(b1, 1)
                                }
                            )
                            AddBackupGlassOrb(
                                onClick = {
                                    onClearDraftFetchedModels()
                                    editTarget = AiEditTarget.NewBackup
                                }
                            )
                        }
                    } else {
                        val indexedBackups = backupProfiles.mapIndexed { idx, p -> (idx + 1) to p }
                        indexedBackups.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                pair.forEach { (rank, profile) ->
                                    BackupSatelliteGlassOrb(
                                        profile = profile,
                                        rank = rank,
                                        health = profileHealthMap[profile.id],
                                        isCheckingHealth = isCheckingAllProfiles,
                                        isBeingDragged = draggingProfileId == profile.id,
                                        onDragStateChanged = { dragging, centerInRoot ->
                                            draggingProfileId = if (dragging) profile.id else null
                                            draggingOrbCenterInRoot = if (dragging) centerInRoot else null
                                        },
                                        onDroppedOnCore = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSelectAiProfile(profile.id)
                                        },
                                        coreDomeBoundsProvider = { coreDomeBounds },
                                        onTap = {
                                            onClearDraftFetchedModels()
                                            editTarget = AiEditTarget.BackupOrb(profile, rank)
                                        }
                                    )
                                }
                            }
                        }

                        if (settings.savedAiProfiles.size < 12) {
                            Surface(
                                modifier = Modifier.bounceClick {
                                    onClearDraftFetchedModels()
                                    editTarget = AiEditTarget.NewBackup
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    0.7.dp,
                                    if (tokens.isDark) Color.White.copy(alpha = 0.16f) else tokens.rimBorderStrong
                                ),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "添加备用方案",
                                        tint = tokens.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "添加备用",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 底部中央发光主力穹顶（复刻参考图底部 Magic7 RSR [本机]）
            MainCoreDomeHub(
                settings = settings,
                activeProfile = activeProfile,
                health = activeProfile?.let { profileHealthMap[it.id] },
                isCheckingHealth = isCheckingAllProfiles,
                magneticProgress = coreMagneticProgress,
                isHoveringCapture = isHoveringCoreDome,
                onBoundsMeasured = { coreDomeBounds = it },
                onClick = {
                    onClearDraftFetchedModels()
                    editTarget = AiEditTarget.MainCore
                }
            )
        }

        // 3. 方案编辑抽屉（点击底部主力穹顶 / 任意备用球 / 添加备用时平滑弹出）
        val activeEditTarget = editTarget
        ObsidianInWindowBottomSheet(
            visible = activeEditTarget != null,
            onDismiss = {
                editTarget = null
                onClearDraftFetchedModels()
            },
            containerColor = tokens.surfaceCardElevated,
            maxHeightFraction = 0.88f
        ) { _ ->
            if (activeEditTarget != null) {
                AiProfileEditorSheetContent(
                    target = activeEditTarget,
                    settings = settings,
                    activeProfile = activeProfile,
                    isTestingApi = isTestingApi,
                    apiPingResult = apiPingResult,
                    profileHealthMap = profileHealthMap,
                    isProbingModels = isProbingModels,
                    modelProbeMessage = modelProbeMessage,
                    draftFetchedModels = draftFetchedModels,
                    draftModelProbeMap = draftModelProbeMap,
                    isBatchProbingDraftModels = isBatchProbingDraftModels,
                    isEnrichingModelInsights = isEnrichingModelInsights,
                    onSaveAiProfile = { name, pid, url, mdl, key, noThink, overwriteId, activate ->
                        onSaveAiProfile(name, pid, url, mdl, key, noThink, overwriteId, activate)
                        editTarget = null
                    },
                    onPromoteToMain = { profileId ->
                        onSelectAiProfile(profileId)
                        editTarget = null
                    },
                    onDeleteProfile = { profileId ->
                        onDeleteAiProfile(profileId)
                        editTarget = null
                    },
                    onMoveProfileOrder = onMoveAiProfileOrder,
                    onTestApiConnection = onTestApiConnection,
                    onProbeOfficialModels = onProbeOfficialModels,
                    onEnrichModelsWithMainApi = onEnrichModelsWithMainApi,
                    onClearDraftFetchedModels = onClearDraftFetchedModels,
                    onProbeDraftModelsConnectivity = onProbeDraftModelsConnectivity,
                    onProbeSingleDraftModel = onProbeSingleDraftModel,
                    onApplyDiscoveredModel = onApplyDiscoveredModel,
                    onDismissPendingNewModels = onDismissPendingNewModels
                )
            }
        }

        // 4. 右上角「⋮」全局设置与一键体检抽屉
        ObsidianInWindowBottomSheet(
            visible = showGlobalMenuSheet,
            onDismiss = { showGlobalMenuSheet = false },
            containerColor = tokens.surfaceCardElevated,
            maxHeightFraction = 0.84f
        ) { _ ->
            AiHubGlobalSettingsSheetContent(
                settings = settings,
                isCheckingAllProfiles = isCheckingAllProfiles,
                isCheckingBalance = isCheckingBalance,
                balanceStatusMessage = balanceStatusMessage,
                onCheckAllProfiles = {
                    showGlobalMenuSheet = false
                    onCheckAllAiProfilesHealth()
                },
                onAddBackup = {
                    showGlobalMenuSheet = false
                    onClearDraftFetchedModels()
                    editTarget = AiEditTarget.NewBackup
                },
                onSetAutoFailoverEnabled = onSetAutoFailoverEnabled,
                onSetAutoSaveAfterAi = onSetAutoSaveAfterAi,
                onSetDisableThinking = onSetDisableThinking,
                onSetAllowThinkingForReorder = onSetAllowThinkingForReorder,
                onCheckApiBalance = onCheckApiBalance,
                onUpdateLowBalanceAlertEnabled = onUpdateLowBalanceAlertEnabled,
                onUpdateLowBalanceThreshold = onUpdateLowBalanceThreshold,
                onUpdateModelProbeIntervalHours = onUpdateModelProbeIntervalHours
            )
        }
    }
}

/** 深空柔和散景 + 荣耀设备中心同款双层同心半透明穹顶弧 */
@Composable
private fun AiHubAtmosphereCanvas(
    isDark: Boolean,
    coreAccent: Color,
    magneticProgress: Float,
    failoverActive: Boolean,
    corePulse: Float,
    modifier: Modifier = Modifier
) {
    val animatedMagnetic by animateFloatAsState(
        targetValue = magneticProgress,
        animationSpec = tween(durationMillis = 120),
        label = "coreMagneticAnim"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. 柔和摄影级散景底色（暗夜深灰蓝+极淡暖光，或浅色云雾）
        if (isDark) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A2229).copy(alpha = 0.90f),
                        Color(0xFF13191F).copy(alpha = 0.92f),
                        Color(0xFF0A0D11).copy(alpha = 0.96f)
                    )
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2F404C).copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(w * 0.22f, h * 0.26f),
                    radius = w * 0.85f
                ),
                center = Offset(w * 0.22f, h * 0.26f),
                radius = w * 0.85f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF453B2B).copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.82f, h * 0.56f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.82f, h * 0.56f),
                radius = w * 0.72f
            )
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEAF0FA).copy(alpha = 0.92f),
                        Color(0xFFE2E9F5).copy(alpha = 0.94f),
                        Color(0xFFDCE5F4).copy(alpha = 0.96f)
                    )
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF60A5FA).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.2f, h * 0.24f),
                    radius = w * 0.8f
                ),
                center = Offset(w * 0.2f, h * 0.24f),
                radius = w * 0.8f
            )
        }

        // 2. 外层同心穹顶弧（承载上方悬浮备用球轨道）
        val outerRadius = w * 1.18f
        val outerCenter = Offset(w * 0.5f, h * 0.35f + outerRadius)
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(Color.White.copy(alpha = 0.085f), Color.White.copy(alpha = 0.025f), Color.Transparent)
                } else {
                    listOf(Color.White.copy(alpha = 0.58f), Color.White.copy(alpha = 0.22f), Color.Transparent)
                },
                center = Offset(w * 0.5f, h * 0.42f),
                radius = w * 0.92f
            ),
            radius = outerRadius,
            center = outerCenter
        )
        drawCircle(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    (if (isDark) Color.White else Color(0xFF64748B)).copy(alpha = if (isDark) 0.14f else 0.18f),
                    Color.Transparent
                )
            ),
            radius = outerRadius,
            center = outerCenter,
            style = Stroke(width = 1.dp.toPx())
        )

        // 3. 容灾守护极细虚线轨（仅在自动容灾生效时微微浮现）
        if (failoverActive) {
            val guardRadius = w * 0.72f
            val guardCenter = Offset(w * 0.5f, h * 0.70f + guardRadius * 0.58f)
            drawCircle(
                color = (if (isDark) Color.White else Color(0xFF3B82F6)).copy(alpha = 0.07f + animatedMagnetic * 0.14f),
                radius = guardRadius,
                center = guardCenter,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f), 0f)
                )
            )
        }

        // 4. 底部核心主力半圆发光穹顶（锚定「主力」核心）
        val innerRadius = w * 0.58f
        val innerCenter = Offset(w * 0.5f, h * 0.80f + innerRadius * 0.52f)
        val glowBoost = 0.10f + corePulse * 0.06f + animatedMagnetic * 0.26f
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(
                        coreAccent.copy(alpha = glowBoost),
                        Color.White.copy(alpha = 0.10f + animatedMagnetic * 0.08f),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        coreAccent.copy(alpha = 0.14f + animatedMagnetic * 0.20f),
                        Color.White.copy(alpha = 0.84f),
                        Color.White.copy(alpha = 0.10f)
                    )
                },
                center = Offset(w * 0.5f, h * 0.86f),
                radius = innerRadius * 1.15f
            ),
            radius = innerRadius,
            center = innerCenter
        )
        // 顶部镜面高光弧线
        val rimPeakColor = if (animatedMagnetic > 0.25f) {
            Color(0xFF5EA8FF).copy(alpha = (0.42f + animatedMagnetic * 0.50f).coerceAtMost(0.95f))
        } else {
            (if (isDark) Color.White else Color(0xFF3B82F6)).copy(alpha = if (isDark) 0.34f else 0.32f)
        }
        drawCircle(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, rimPeakColor, Color.Transparent)
            ),
            radius = innerRadius,
            center = innerCenter,
            style = Stroke(width = (1.35f + animatedMagnetic * 1.2f).dp.toPx())
        )
    }
}

/** 顶栏液态玻璃圆形按钮（< / ⋮） */
@Composable
private fun HubGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Surface(
        modifier = Modifier
            .size(42.dp)
            .bounceClick(onClick = onClick),
        shape = CircleShape,
        color = if (tokens.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.72f),
        border = BorderStroke(
            0.8.dp,
            if (tokens.isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.08f)
        ),
        tonalElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tokens.textPrimary,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/** 上方悬浮备用球（支持 1:1 跟手拖拽磁吸至底部主力穹顶 + 轻点编辑） */
@Composable
private fun BackupSatelliteGlassOrb(
    profile: SavedAiProfile,
    rank: Int,
    health: AiProfileHealthUi?,
    isCheckingHealth: Boolean,
    isBeingDragged: Boolean,
    onDragStateChanged: (Boolean, Offset?) -> Unit,
    onDroppedOnCore: () -> Unit,
    coreDomeBoundsProvider: () -> Rect,
    onTap: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val dragOffset = remember(profile.id) { Animatable(Offset.Zero, Offset.VectorConverter) }
    var restCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnDragStateChanged by rememberUpdatedState(onDragStateChanged)
    val latestOnDroppedOnCore by rememberUpdatedState(onDroppedOnCore)
    val latestCoreDomeBoundsProvider by rememberUpdatedState(coreDomeBoundsProvider)
    val scale by animateFloatAsState(
        targetValue = if (isBeingDragged) 1.07f else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 150),
        label = "orbDragScale_${profile.id}"
    )

    val tint = remember(profile.providerId) { vendorOrbTint(profile.providerId) }
    val preset = remember(profile.providerId) { AiProviderPreset.fromId(profile.providerId) }
    val orbTitle = remember(profile.name, preset) {
        val clean = profile.name.substringBefore(" ·").trim()
        clean.ifEmpty { shortPresetTitle(preset) }
    }
    val modelShort = remember(profile.model) {
        profile.model.substringAfterLast('/').ifBlank { "未设模型" }
    }

    Box(
        modifier = Modifier
            .size(138.dp)
            .zIndex(if (isBeingDragged) 20f else 1f)
            .onGloballyPositioned { coords ->
                if (!isBeingDragged) {
                    restCenterInRoot = coords.boundsInRoot().center
                }
            }
            .graphicsLayer {
                translationX = dragOffset.value.x
                translationY = dragOffset.value.y
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .pointerInput(profile.id) {
                detectTapGestures(onTap = { latestOnTap() })
            }
            .pointerInput(profile.id) {
                detectDragGestures(
                    onDragStart = {
                        latestOnDragStateChanged(true, restCenterInRoot + dragOffset.value)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = dragOffset.value + dragAmount
                        scope.launch { dragOffset.snapTo(next) }
                        latestOnDragStateChanged(true, restCenterInRoot + next)
                    },
                    onDragCancel = {
                        latestOnDragStateChanged(false, null)
                        scope.launch {
                            dragOffset.animateTo(
                                Offset.Zero,
                                animationSpec = if (reduceMotion) tween(120)
                                else spring(dampingRatio = 0.74f, stiffness = 420f)
                            )
                        }
                    },
                    onDragEnd = {
                        val dropCenter = restCenterInRoot + dragOffset.value
                        val dome = latestCoreDomeBoundsProvider()
                        val hitCore = !dome.isEmpty && (
                            dome.inflate(36f).contains(dropCenter) ||
                                (dropCenter.y >= dome.top - 28f && kotlin.math.abs(dropCenter.x - dome.center.x) <= dome.width * 0.56f)
                            )
                        latestOnDragStateChanged(false, null)
                        if (hitCore) {
                            scope.launch {
                                dragOffset.snapTo(Offset.Zero)
                            }
                            latestOnDroppedOnCore()
                        } else {
                            scope.launch {
                                dragOffset.animateTo(
                                    Offset.Zero,
                                    animationSpec = if (reduceMotion) tween(120)
                                    else spring(dampingRatio = 0.74f, stiffness = 420f)
                                )
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // 3D 磨砂玻璃球体渲染（厂商极淡微光 + 45° 镜面高光描边）
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val baseFill = if (tokens.isDark) {
                Brush.radialGradient(
                    colors = listOf(
                        tint.copy(alpha = 0.24f),
                        Color(0xFF282E35).copy(alpha = 0.78f),
                        Color(0xFF1A1F24).copy(alpha = 0.88f)
                    ),
                    center = Offset(r * 0.72f, r * 0.62f),
                    radius = r * 1.35f
                )
            } else {
                Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.94f),
                        tint.copy(alpha = 0.14f),
                        Color(0xFFE5ECF6).copy(alpha = 0.88f)
                    ),
                    center = Offset(r * 0.72f, r * 0.62f),
                    radius = r * 1.35f
                )
            }
            drawCircle(brush = baseFill, radius = r)

            // 顶部柔和玻璃反光高光
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (tokens.isDark) 0.14f else 0.55f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.52f
                ),
                radius = r - 1.dp.toPx()
            )

            // 立体微光描边（故障时微泛珊瑚红，拖拽时提亮）
            val rimTopColor = when {
                isBeingDragged -> tokens.accentBlue.copy(alpha = 0.85f)
                health != null && !health.ok -> tokens.semanticUrgent.copy(alpha = 0.75f)
                tokens.isDark -> Color.White.copy(alpha = 0.36f)
                else -> Color.White.copy(alpha = 0.90f)
            }
            val rimBottomColor = when {
                isBeingDragged -> tokens.accentBlue.copy(alpha = 0.35f)
                tokens.isDark -> Color.White.copy(alpha = 0.10f)
                else -> Color.Black.copy(alpha = 0.08f)
            }
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(rimTopColor, rimBottomColor, rimTopColor.copy(alpha = 0.22f)),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                ),
                radius = r - 0.6.dp.toPx(),
                style = Stroke(width = if (isBeingDragged) 1.5.dp.toPx() else 1.dp.toPx())
            )
        }

        // 球内 3 层居中排布：厂商图标 → 名称/模型 → 电量槽式健康条
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            VendorEmblemBadge(
                providerId = profile.providerId,
                size = 42.dp,
                isCore = false
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = orbTitle,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = modelShort,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            OrbHealthBatteryPill(
                rank = rank,
                health = health,
                isChecking = isCheckingHealth
            )
        }
    }
}

/** 虚线玻璃「+ 添加备用」卫星球 */
@Composable
private fun AddBackupGlassOrb(onClick: () -> Unit) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = Modifier
            .size(138.dp)
            .clip(CircleShape)
            .bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(
                color = if (tokens.isDark) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.56f),
                radius = r
            )
            drawCircle(
                color = (if (tokens.isDark) Color.White else tokens.accentBlue).copy(alpha = if (tokens.isDark) 0.24f else 0.35f),
                radius = r - 1.dp.toPx(),
                style = Stroke(
                    width = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "添加备用方案",
                    tint = tokens.accentBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "添加备用",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary
            )
            Text(
                text = "崩溃自动兜底",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tokens.textMuted
            )
        }
    }
}

/** 对应参考图球底电量图标的迷你健康信号胶囊 */
@Composable
private fun OrbHealthBatteryPill(
    rank: Int,
    health: AiProfileHealthUi?,
    isChecking: Boolean
) {
    val tokens = LocalTaskBrainTokens.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isChecking) {
            CircularProgressIndicator(
                modifier = Modifier.size(10.dp),
                strokeWidth = 1.5.dp,
                color = tokens.accentBlue
            )
            Text(
                text = "测速",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tokens.accentBlue
            )
        } else {
            val fillRatio = when {
                health == null -> 0f
                !health.ok -> 0.22f
                health.latencyMs <= 1500L -> 1f
                health.latencyMs <= 3500L -> 0.72f
                else -> 0.45f
            }
            val fillColor = when {
                health == null -> tokens.textMuted.copy(alpha = 0.45f)
                !health.ok -> tokens.semanticUrgent
                health.latencyMs <= 3500L -> tokens.semanticGreen
                else -> tokens.semanticWarning
            }
            // 迷你电量槽造型
            Canvas(modifier = Modifier.size(width = 20.dp, height = 10.dp)) {
                val bodyW = size.width - 2.5.dp.toPx()
                val bodyH = size.height
                val strokePx = 1.dp.toPx()
                val radius = 2.6.dp.toPx()
                drawRoundRect(
                    color = (if (tokens.isDark) Color.White else Color.Black).copy(alpha = 0.42f),
                    topLeft = Offset(0f, 0f),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = strokePx)
                )
                // 右侧电池正极小凸起
                drawRoundRect(
                    color = (if (tokens.isDark) Color.White else Color.Black).copy(alpha = 0.42f),
                    topLeft = Offset(bodyW + 0.8.dp.toPx(), bodyH * 0.28f),
                    size = Size(1.7.dp.toPx(), bodyH * 0.44f),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
                if (fillRatio > 0f) {
                    val pad = 2.dp.toPx()
                    val innerW = (bodyW - pad * 2f).coerceAtLeast(2f) * fillRatio
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(pad, pad),
                        size = Size(innerW, (bodyH - pad * 2f).coerceAtLeast(2f)),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }
            val label = when {
                health == null -> "备$rank"
                !health.ok -> "异常"
                health.latencyMs < 1000L -> "${health.latencyMs}ms"
                else -> "${"%.1f".format(Locale.US, health.latencyMs / 1000.0)}s"
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                fontWeight = if (health != null) FontWeight.SemiBold else FontWeight.Medium,
                color = when {
                    health == null -> tokens.textMuted
                    health.ok -> tokens.textPrimary.copy(alpha = 0.88f)
                    else -> tokens.semanticUrgent
                }
            )
        }
    }
}

/** 底部中央「主力 AI」核心穹顶（复刻参考图底部 Magic7 RSR [本机]） */
@Composable
private fun MainCoreDomeHub(
    settings: SettingsState,
    activeProfile: SavedAiProfile?,
    health: AiProfileHealthUi?,
    isCheckingHealth: Boolean,
    magneticProgress: Float,
    isHoveringCapture: Boolean,
    onBoundsMeasured: (Rect) -> Unit,
    onClick: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val hasKey = settings.apiKey.isNotBlank()
    val preset = settings.providerPreset
    val mainTitle = remember(activeProfile?.name, preset, hasKey) {
        if (!hasKey) "未配置 AI"
        else activeProfile?.name?.substringBefore(" ·")?.trim()?.ifEmpty { shortPresetTitle(preset) }
            ?: shortPresetTitle(preset)
    }
    val modelShort = settings.model.substringAfterLast('/').ifBlank { "点击配置" }
    val statusLine = remember(hasKey, modelShort, health, isCheckingHealth, settings.lastKnownBalance, settings.lastKnownBalanceCurrency) {
        when {
            !hasKey -> "点此填入 API Key，立即解锁智能拆解"
            isCheckingHealth -> "$modelShort · 正在体检…"
            health != null && !health.ok -> "$modelShort · 连接异常，点此排查"
            health != null -> {
                val lat = if (health.latencyMs < 1000L) "${health.latencyMs}ms"
                else "${"%.1f".format(Locale.US, health.latencyMs / 1000.0)}s"
                val bal = settings.lastKnownBalance?.let { " · 余额 ${"%.2f".format(Locale.US, it)}" } ?: ""
                "$modelShort · $lat$bal"
            }
            else -> {
                val bal = settings.lastKnownBalance?.let { " · 余额 ${"%.2f".format(Locale.US, it)}" } ?: ""
                "$modelShort$bal"
            }
        }
    }
    val coreScale by animateFloatAsState(
        targetValue = 1f + magneticProgress * 0.08f,
        animationSpec = tween(durationMillis = 120),
        label = "mainCoreScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> onBoundsMeasured(coords.boundsInRoot()) }
            .bounceClick(onClick = onClick)
            .navigationBarsPadding()
            .padding(top = 26.dp, bottom = 30.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 核心发光图标徽章（对应参考图底部中央的 Magic7 RSR 实体图标位）
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = coreScale
                scaleY = coreScale
            },
            contentAlignment = Alignment.Center
        ) {
            VendorEmblemBadge(
                providerId = settings.providerId,
                size = 56.dp,
                isCore = true,
                highlightCapture = isHoveringCapture
            )
        }

        // 主标题 + 蓝色「主力」药丸（完全复刻参考图 "Magic7 RSR [本机]"）
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = mainTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (hasKey) tokens.accentBlue else tokens.semanticWarning,
                tonalElevation = 0.dp
            ) {
                Text(
                    text = if (hasKey) "主力" else "待配置",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // 次行极简状态（模型 · 延迟 · 余额）
        Row(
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
                text = statusLine,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = when {
                    !hasKey -> tokens.semanticWarning
                    health != null && !health.ok -> tokens.semanticUrgent
                    else -> tokens.textSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 真实厂商原版品牌 Logo 徽章（离线内置 14 家主流 AI 服务商原装高清 PNG，不擅自重绘或增减图形）
 * - 悬浮球与底部主力穹顶采用轻透微光托底，让原版透明 Logo 像参考图实体图标一样自然悬浮
 * - 黑白单色系原版 Logo（OpenAI / OpenRouter / Groq / Kimi）自动随深浅主题切换官方暗色/浅色原图
 */
@Composable
internal fun VendorEmblemBadge(
    providerId: String,
    size: androidx.compose.ui.unit.Dp,
    isCore: Boolean,
    highlightCapture: Boolean = false
) {
    val tokens = LocalTaskBrainTokens.current
    val logoRes = remember(providerId, tokens.isDark) {
        vendorOfficialLogoRes(providerId = providerId, isDark = tokens.isDark)
    }
    val needsSoftLightBackplate = remember(providerId, tokens.isDark) {
        tokens.isDark && providerId in setOf(
            AiProviderPreset.QWEN.id,
            AiProviderPreset.ZHIPU.id,
            AiProviderPreset.SILICONFLOW.id,
            AiProviderPreset.MODELSCOPE.id
        )
    }

    if (logoRes != null) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            if (highlightCapture || needsSoftLightBackplate || isCore) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val glowColor = when {
                        highlightCapture -> tokens.accentBlue.copy(alpha = 0.36f)
                        needsSoftLightBackplate -> Color.White.copy(alpha = 0.24f)
                        isCore && tokens.isDark -> Color.White.copy(alpha = 0.14f)
                        else -> Color.Transparent
                    }
                    if (glowColor != Color.Transparent) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                                center = center,
                                radius = this.size.minDimension * 0.62f
                            )
                        )
                    }
                }
            }
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = AiProviderPreset.fromId(providerId).displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.88f)
            )
        }
    } else {
        // 仅「自定义 OpenAI 兼容」无固定品牌，保持简洁通用服务图标
        val accent = vendorOrbTint(providerId)
        val corner = if (isCore) 16.dp else 12.dp
        Surface(
            modifier = Modifier.size(size),
            shape = RoundedCornerShape(corner),
            color = if (highlightCapture) {
                tokens.accentBlue.copy(alpha = 0.34f)
            } else {
                accent.copy(alpha = if (tokens.isDark) 0.20f else 0.14f)
            },
            border = BorderStroke(
                width = if (isCore) 1.dp else 0.8.dp,
                color = if (highlightCapture) tokens.accentBlue else accent.copy(alpha = 0.42f)
            ),
            tonalElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = "自定义 OpenAI 兼容",
                    tint = if (tokens.isDark) accent.copy(alpha = 0.96f) else accent,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}

@DrawableRes
internal fun vendorOfficialLogoRes(providerId: String, isDark: Boolean): Int? = when (providerId) {
    AiProviderPreset.DEEPSEEK.id -> R.drawable.ic_provider_deepseek
    AiProviderPreset.ZHIPU.id -> R.drawable.ic_provider_zhipu
    AiProviderPreset.QWEN.id -> R.drawable.ic_provider_qwen
    AiProviderPreset.VOLCENGINE.id -> R.drawable.ic_provider_volcengine
    AiProviderPreset.TENCENT_HUNYUAN.id -> R.drawable.ic_provider_tencent_hunyuan
    AiProviderPreset.TENCENT_LKEAP.id -> R.drawable.ic_provider_tencent_lkeap
    AiProviderPreset.NVIDIA.id -> R.drawable.ic_provider_nvidia
    AiProviderPreset.SILICONFLOW.id -> R.drawable.ic_provider_siliconflow
    AiProviderPreset.MODELSCOPE.id -> R.drawable.ic_provider_modelscope
    AiProviderPreset.MOONSHOT.id -> if (isDark) R.drawable.ic_provider_moonshot_dark else R.drawable.ic_provider_moonshot_light
    AiProviderPreset.MINIMAX.id -> R.drawable.ic_provider_minimax
    AiProviderPreset.GEMINI.id -> R.drawable.ic_provider_gemini
    AiProviderPreset.OPENAI.id -> if (isDark) R.drawable.ic_provider_openai_dark else R.drawable.ic_provider_openai_light
    AiProviderPreset.OPENROUTER.id -> if (isDark) R.drawable.ic_provider_openrouter_dark else R.drawable.ic_provider_openrouter_light
    AiProviderPreset.GROQ.id -> if (isDark) R.drawable.ic_provider_groq_dark else R.drawable.ic_provider_groq_light
    else -> null
}

private fun vendorOrbTint(providerId: String): Color = when (providerId) {
    AiProviderPreset.DEEPSEEK.id -> Color(0xFF4D8DFF)
    AiProviderPreset.ZHIPU.id -> Color(0xFF818CF8)
    AiProviderPreset.NVIDIA.id -> Color(0xFF4ADE80)
    AiProviderPreset.QWEN.id -> Color(0xFF6366F1)
    AiProviderPreset.VOLCENGINE.id -> Color(0xFFF59E0B)
    AiProviderPreset.TENCENT_HUNYUAN.id, AiProviderPreset.TENCENT_LKEAP.id -> Color(0xFF38BDF8)
    AiProviderPreset.MOONSHOT.id -> Color(0xFF60A5FA)
    AiProviderPreset.MINIMAX.id -> Color(0xFFFB7185)
    AiProviderPreset.GEMINI.id -> Color(0xFF7DD3FC)
    AiProviderPreset.OPENAI.id -> Color(0xFF34D399)
    AiProviderPreset.OPENROUTER.id -> Color(0xFFA78BFA)
    AiProviderPreset.GROQ.id -> Color(0xFFFB923C)
    AiProviderPreset.SILICONFLOW.id -> Color(0xFF8B5CF6)
    AiProviderPreset.MODELSCOPE.id -> Color(0xFF7C6CF6)
    else -> Color(0xFF94A3B8)
}

/**
 * 拉取到的在线模型智能面板（AI 模型中心 & 设置页共用）：
 * - 顶部常驻收纳控制栏：任何时候都可直接在上端一键收起/展开，无需滑到底部
 * - 真连通并发实测：自动实测候选模型，畅通项按实测延迟从快到慢置顶标绿，不可用项标红自动沉底
 * - 单卡支持随手点「测」独立探测，支持搜索过滤后按筛选结果精准批量实测
 */
@Composable
internal fun FetchedModelsSmartPanel(
    draftProviderId: String,
    baseUrl: String,
    apiKey: String,
    selectedModel: String,
    draftFetchedModels: List<String>,
    draftModelProbeMap: Map<String, DraftModelProbeUi>,
    isBatchProbingDraftModels: Boolean,
    isEnrichingModelInsights: Boolean,
    settings: SettingsState,
    onSelectModel: (String) -> Unit,
    onEnrichModelsWithMainApi: (String, List<String>) -> Unit,
    onProbeDraftModelsConnectivity: (String, String, String, List<String>) -> Unit,
    onProbeSingleDraftModel: (String, String, String, String) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val reduceMotion = rememberReduceMotion()
    var panelExpanded by remember(draftProviderId, draftFetchedModels) { mutableStateOf(true) }
    var showAllFetchedModels by remember(draftProviderId, draftFetchedModels) { mutableStateOf(false) }
    var modelFilterQuery by remember(draftProviderId, draftFetchedModels) { mutableStateOf("") }

    val rankedModels = remember(
        draftFetchedModels,
        draftProviderId,
        baseUrl,
        settings.cachedModelInsights,
        draftModelProbeMap
    ) {
        draftFetchedModels.sortedWith(
            compareBy<String> { id ->
                val probe = draftModelProbeMap[draftModelProbeKey(baseUrl, id)]
                when {
                    probe?.ok == true -> 0
                    probe?.testing == true -> 1
                    probe?.ok == false -> 5
                    else -> when (resolveAiModelInsight(id, draftProviderId, settings.cachedModelInsights).tier) {
                        AiModelTier.RECOMMENDED -> 2
                        AiModelTier.STANDARD -> 3
                        AiModelTier.SPECIALIZED -> 4
                    }
                }
            }.thenBy { id ->
                val probe = draftModelProbeMap[draftModelProbeKey(baseUrl, id)]
                if (probe?.ok == true) probe.latencyMs else Long.MAX_VALUE
            }
        )
    }

    val filteredModels = remember(
        rankedModels,
        modelFilterQuery,
        draftProviderId,
        baseUrl,
        settings.cachedModelInsights,
        draftModelProbeMap
    ) {
        val q = modelFilterQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) rankedModels
        else rankedModels.filter { id ->
            val insight = resolveAiModelInsight(id, draftProviderId, settings.cachedModelInsights)
            val probe = draftModelProbeMap[draftModelProbeKey(baseUrl, id)]
            id.lowercase(Locale.US).contains(q) ||
                insight.badge.lowercase(Locale.US).contains(q) ||
                insight.summary.lowercase(Locale.US).contains(q) ||
                (probe?.shortLabel?.lowercase(Locale.US)?.contains(q) == true)
        }
    }

    val probeStats = remember(draftFetchedModels, baseUrl, draftModelProbeMap) {
        var ok = 0
        var fail = 0
        var testing = 0
        draftFetchedModels.forEach { id ->
            val p = draftModelProbeMap[draftModelProbeKey(baseUrl, id)]
            when {
                p == null -> Unit
                p.testing -> testing++
                p.ok == true -> ok++
                p.ok == false -> fail++
            }
        }
        Triple(ok, fail, testing)
    }
    val (okCount, failCount, testingCount) = probeStats

    val modelLooksDeprecated = remember(draftFetchedModels, selectedModel) {
        val cur = selectedModel.trim()
        draftFetchedModels.isNotEmpty() && cur.isNotEmpty() &&
            draftFetchedModels.none { it.equals(cur, ignoreCase = true) }
    }

    AnimatedVisibility(
        visible = draftFetchedModels.isNotEmpty(),
        enter = if (reduceMotion) fadeIn(tween(TaskBrainMotion.MICRO_MS))
        else expandVertically(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut)) +
            fadeIn(tween(TaskBrainMotion.MICRO_MS)),
        exit = if (reduceMotion) fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS))
        else shrinkVertically(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)) +
            fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (modelLooksDeprecated && draftFetchedModels.isNotEmpty()) {
                val topFresh = rankedModels.firstOrNull() ?: draftFetchedModels.first()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick { onSelectModel(topFresh) },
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

            // 顶部常驻收纳与实测控制条（任何展开状态下均在最上端，一键收纳无需滑到底部）
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.88f else 0.96f),
                border = BorderStroke(
                    0.7.dp,
                    if (okCount > 0) tokens.semanticGreen.copy(alpha = 0.34f) else tokens.rimBorder
                ),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick { panelExpanded = !panelExpanded },
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "在线模型 (${draftFetchedModels.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (okCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.20f else 0.14f),
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = "畅通 $okCount",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.semanticGreen,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = when {
                                isBatchProbingDraftModels || testingCount > 0 ->
                                    "正在并发实测连通性（已完成 ${okCount + failCount} 个）…"
                                okCount > 0 && failCount > 0 ->
                                    "畅通项按实测速度置顶 · $failCount 个不可用已沉底"
                                okCount > 0 ->
                                    "已按真实响应速度从快到慢置顶"
                                failCount > 0 ->
                                    "已测 $failCount 个不可用，可点「测下批」继续"
                                else ->
                                    "点「实测」并发验证真连通，避免逐个试错"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = when {
                                isBatchProbingDraftModels || testingCount > 0 -> tokens.accentBlue
                                okCount > 0 -> tokens.semanticGreen
                                failCount > 0 -> tokens.semanticWarning
                                else -> tokens.textMuted
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 顶部一键并发实测（对当前筛选结果的前 8 个未测项测速）
                    Surface(
                        modifier = Modifier.bounceClick(enabled = !isBatchProbingDraftModels) {
                            panelExpanded = true
                            val probeTargets = if (filteredModels.isNotEmpty()) filteredModels else rankedModels
                            onProbeDraftModelsConnectivity(draftProviderId, baseUrl, apiKey, probeTargets)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.18f else 0.12f),
                        border = BorderStroke(0.65.dp, tokens.semanticGreen.copy(alpha = 0.45f)),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (isBatchProbingDraftModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(11.dp),
                                    strokeWidth = 1.6.dp,
                                    color = tokens.semanticGreen
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.NetworkCheck,
                                    contentDescription = "并发实测连通性",
                                    tint = tokens.semanticGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = if (isBatchProbingDraftModels) "实测中" else if (okCount + failCount > 0) "测下批" else "实测",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.semanticGreen,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // 顶部一键收起 / 展开整个模型列表（无需滑到底部）
                    Surface(
                        modifier = Modifier.bounceClick { panelExpanded = !panelExpanded },
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.surfaceCard,
                        border = BorderStroke(0.65.dp, tokens.rimBorder),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (panelExpanded) "收起" else "展开",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = if (panelExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (panelExpanded) "收起模型列表" else "展开模型列表",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // 可收纳的模型列表正文（收起后仅留上方 1 行控制条）
            AnimatedVisibility(
                visible = panelExpanded,
                enter = if (reduceMotion) fadeIn(tween(TaskBrainMotion.MICRO_MS))
                else expandVertically(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut)) +
                    fadeIn(tween(TaskBrainMotion.MICRO_MS)),
                exit = if (reduceMotion) fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS))
                else shrinkVertically(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)) +
                    fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (draftFetchedModels.size > 5) {
                        ObsidianTextField(
                            value = modelFilterQuery,
                            onValueChange = { modelFilterQuery = it },
                            label = "搜模型或用途（共 ${draftFetchedModels.size} 个，如 qwen / 识图）",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val cachedCountInFetched = remember(draftFetchedModels, settings.cachedModelInsights) {
                        draftFetchedModels.count { it.trim().lowercase(Locale.US) in settings.cachedModelInsights }
                    }
                    val hasWorkingMainApi = settings.apiKey.isNotBlank() && settings.baseUrl.isNotBlank() && settings.model.isNotBlank()
                    val isSearchingModels = modelFilterQuery.isNotBlank()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                isEnrichingModelInsights -> "主 AI 正在解读模型并保存到本地…"
                                cachedCountInFetched > 0 -> "已本地保存 $cachedCountInFetched/${draftFetchedModels.size} 条主 AI 解读"
                                else -> "点单卡右侧「测」可单独验证连通"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isEnrichingModelInsights) tokens.accentBlue else tokens.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // 已展开全部时，在顶部同步给一个「仅看前4」快捷收拢按钮，避免滑到底部
                            if (!isSearchingModels && showAllFetchedModels && filteredModels.size > 4) {
                                Surface(
                                    modifier = Modifier.bounceClick { showAllFetchedModels = false },
                                    shape = RoundedCornerShape(999.dp),
                                    color = tokens.surfaceSubtle,
                                    border = BorderStroke(0.65.dp, tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = "仅看前4",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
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
                                            CircularProgressIndicator(modifier = Modifier.size(11.dp), strokeWidth = 1.6.dp, color = tokens.accentBlue)
                                        } else {
                                            Icon(Icons.Default.AutoAwesome, "主AI解读", tint = tokens.accentBlue, modifier = Modifier.size(12.dp))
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
                    }

                    val primaryVisibleModels = remember(filteredModels, isSearchingModels, showAllFetchedModels, selectedModel) {
                        if (isSearchingModels || showAllFetchedModels || filteredModels.size <= 4) {
                            filteredModels
                        } else {
                            val top = filteredModels.take(4).toMutableList()
                            val cur = selectedModel.trim()
                            if (cur.isNotEmpty() && cur in filteredModels && cur !in top) {
                                top.add(0, cur)
                            }
                            top
                        }
                    }
                    val hiddenModelCount = (filteredModels.size - primaryVisibleModels.size).coerceAtLeast(0)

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
                                val selected = selectedModel.trim() == fetchedModel
                                val insight = resolveAiModelInsight(fetchedModel, draftProviderId, settings.cachedModelInsights)
                                val probe = draftModelProbeMap[draftModelProbeKey(baseUrl, fetchedModel)]
                                val isFailed = probe?.ok == false
                                val isPassed = probe?.ok == true
                                val badgeTint = when (insight.tier) {
                                    AiModelTier.RECOMMENDED -> tokens.accentBlue
                                    AiModelTier.STANDARD -> tokens.textSecondary
                                    AiModelTier.SPECIALIZED -> tokens.semanticWarning
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bounceClick { onSelectModel(fetchedModel) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        selected -> tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.11f)
                                        isPassed -> tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.08f else 0.06f)
                                        isFailed -> tokens.surfaceSubtle.copy(alpha = 0.55f)
                                        else -> tokens.surfaceSubtle
                                    },
                                    border = BorderStroke(
                                        if (selected) 0.9.dp else 0.6.dp,
                                        when {
                                            selected -> tokens.accentBlue
                                            isPassed -> tokens.semanticGreen.copy(alpha = 0.36f)
                                            isFailed -> tokens.semanticUrgent.copy(alpha = 0.24f)
                                            else -> tokens.rimBorder
                                        }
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
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = fetchedModel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = when {
                                                    selected -> tokens.accentBlue
                                                    isFailed -> tokens.textMuted
                                                    else -> tokens.textPrimary
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )

                                            // 真连通实测状态徽章（实测通标绿显耗时 / 不可用标红显原因 / 未测可单点「测」）
                                            when {
                                                probe?.testing == true -> {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.12f),
                                                        tonalElevation = 0.dp
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(9.dp),
                                                                strokeWidth = 1.4.dp,
                                                                color = tokens.accentBlue
                                                            )
                                                            Text(
                                                                text = "测速",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = tokens.accentBlue,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        }
                                                    }
                                                }
                                                isPassed -> {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.22f else 0.14f),
                                                        tonalElevation = 0.dp
                                                    ) {
                                                        Text(
                                                            text = "✓ ${probe!!.shortLabel}",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 10.sp,
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            fontWeight = FontWeight.Bold,
                                                            color = tokens.semanticGreen,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                isFailed -> {
                                                    Surface(
                                                        modifier = Modifier.bounceClick {
                                                            onProbeSingleDraftModel(draftProviderId, baseUrl, apiKey, fetchedModel)
                                                        },
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = tokens.semanticUrgent.copy(alpha = if (tokens.isDark) 0.18f else 0.12f),
                                                        tonalElevation = 0.dp
                                                    ) {
                                                        Text(
                                                            text = "✕ ${probe!!.shortLabel}",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = tokens.semanticUrgent,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                else -> {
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
                                                    Surface(
                                                        modifier = Modifier.bounceClick {
                                                            onProbeSingleDraftModel(draftProviderId, baseUrl, apiKey, fetchedModel)
                                                        },
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = tokens.surfaceCard,
                                                        border = BorderStroke(0.6.dp, tokens.rimBorder),
                                                        tonalElevation = 0.dp
                                                    ) {
                                                        Text(
                                                            text = "测",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = tokens.textSecondary,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            if (selected) {
                                                Icon(Icons.Default.Check, "已选", tint = tokens.accentBlue, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        Text(
                                            text = if (isFailed && probe?.detail?.isNotBlank() == true) {
                                                "实测不可用：${probe.detail}"
                                            } else {
                                                insight.summary
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isFailed) tokens.textMuted else tokens.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (!isSearchingModels && (hiddenModelCount > 0 || (showAllFetchedModels && filteredModels.size > 4))) {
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
                                                "收起其余 ${filteredModels.size - 4} 个备选/冷门模型"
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
        }
    }
}

/** 方案编辑抽屉：点按底部主力穹顶 / 任意备用球 / 添加备用时复用全套防呆与纵向模型推荐卡 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiProfileEditorSheetContent(
    target: AiEditTarget,
    settings: SettingsState,
    activeProfile: SavedAiProfile?,
    isTestingApi: Boolean,
    apiPingResult: ApiPingResult?,
    profileHealthMap: Map<String, AiProfileHealthUi>,
    isProbingModels: Boolean,
    modelProbeMessage: String?,
    draftFetchedModels: List<String>,
    draftModelProbeMap: Map<String, DraftModelProbeUi>,
    isBatchProbingDraftModels: Boolean,
    isEnrichingModelInsights: Boolean,
    onSaveAiProfile: (String, String, String, String, String, Boolean, String?, Boolean) -> Unit,
    onPromoteToMain: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onMoveProfileOrder: (String, Int) -> Unit,
    onTestApiConnection: (String, String, String) -> Unit,
    onProbeOfficialModels: (String, String, String) -> Unit,
    onEnrichModelsWithMainApi: (String, List<String>) -> Unit,
    onClearDraftFetchedModels: () -> Unit,
    onProbeDraftModelsConnectivity: (String, String, String, List<String>) -> Unit,
    onProbeSingleDraftModel: (String, String, String, String) -> Unit,
    onApplyDiscoveredModel: (String) -> Unit,
    onDismissPendingNewModels: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val reduceMotion = rememberReduceMotion()
    val hasExistingMain = settings.savedAiProfiles.isNotEmpty() && settings.apiKey.isNotBlank()

    val editingProfile: SavedAiProfile? = when (target) {
        AiEditTarget.MainCore -> activeProfile
        is AiEditTarget.BackupOrb -> target.profile
        AiEditTarget.NewBackup -> null
    }
    val isNewBackup = target is AiEditTarget.NewBackup
    val isEditingBackup = target is AiEditTarget.BackupOrb

    val suggestedNewPreset = remember(settings.providerId, settings.savedAiProfiles) {
        val usedIds = settings.savedAiProfiles.map { it.providerId }.toSet()
        listOf(
            AiProviderPreset.MODELSCOPE,
            AiProviderPreset.SILICONFLOW,
            AiProviderPreset.ZHIPU,
            AiProviderPreset.NVIDIA,
            AiProviderPreset.DEEPSEEK,
            AiProviderPreset.QWEN,
            AiProviderPreset.TENCENT_HUNYUAN
        ).firstOrNull { it.id !in usedIds } ?: AiProviderPreset.ZHIPU
    }

    var draftProviderId by remember(target) {
        mutableStateOf(
            when (target) {
                AiEditTarget.MainCore -> activeProfile?.providerId ?: settings.providerId
                is AiEditTarget.BackupOrb -> target.profile.providerId
                AiEditTarget.NewBackup -> suggestedNewPreset.id
            }
        )
    }
    var baseUrl by remember(target) {
        mutableStateOf(
            when (target) {
                AiEditTarget.MainCore -> activeProfile?.baseUrl ?: settings.baseUrl
                is AiEditTarget.BackupOrb -> target.profile.baseUrl
                AiEditTarget.NewBackup -> suggestedNewPreset.baseUrl
            }
        )
    }
    var model by remember(target) {
        mutableStateOf(
            when (target) {
                AiEditTarget.MainCore -> activeProfile?.model ?: settings.model
                is AiEditTarget.BackupOrb -> target.profile.model
                AiEditTarget.NewBackup -> suggestedNewPreset.defaultModel
            }
        )
    }
    var apiKey by remember(target) {
        mutableStateOf(
            when (target) {
                AiEditTarget.MainCore -> activeProfile?.apiKey ?: settings.apiKey
                is AiEditTarget.BackupOrb -> target.profile.apiKey
                AiEditTarget.NewBackup -> ""
            }
        )
    }
    var profileNameInput by remember(target) {
        mutableStateOf(editingProfile?.name.orEmpty())
    }
    var showAdvancedForm by remember(target) { mutableStateOf(false) }
    var providerMenuExpanded by remember { mutableStateOf(false) }
    var modelMenuExpanded by remember { mutableStateOf(false) }

    val draftPreset = remember(draftProviderId) { AiProviderPreset.fromId(draftProviderId) }
    val showBaseUrlPrimary = draftPreset == AiProviderPreset.CUSTOM ||
        (baseUrl.isNotBlank() && baseUrl.trim() != draftPreset.baseUrl)
    val allModelOptions = remember(draftPreset, draftProviderId, settings.providerId, settings.discoveredModels, draftFetchedModels) {
        val discovered = if (draftProviderId == settings.providerId) settings.discoveredModels else emptyList()
        (draftFetchedModels + discovered + draftPreset.suggestedModels).distinct()
    }
    val detectedKeyPreset = remember(apiKey, draftProviderId) {
        AiProviderPreset.detectFromApiKey(apiKey)?.takeIf { it.id != draftProviderId }
    }
    val zhipuMissingDotWarning = remember(draftProviderId, apiKey) {
        val trimmed = apiKey.trim()
        draftProviderId == AiProviderPreset.ZHIPU.id && trimmed.length >= 20 && !trimmed.contains('.')
    }

    val roleTitle = when (target) {
        AiEditTarget.MainCore -> if (hasExistingMain) "编辑主力 AI" else "配置主力 AI"
        is AiEditTarget.BackupOrb -> "编辑备用方案 · 备${target.rank}"
        AiEditTarget.NewBackup -> "添加备用方案"
    }
    val currentHealthErr = editingProfile?.let { profileHealthMap[it.id] }?.takeIf { !it.ok && apiPingResult == null }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearFocusOnTapOutside()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 抽屉标题栏（若是备用球，右侧提供一键「设为主力」快捷钮）
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                VendorEmblemBadge(providerId = draftProviderId, size = 30.dp, isCore = false)
                Text(
                    text = roleTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
            }
            if (isEditingBackup && editingProfile != null) {
                Surface(
                    modifier = Modifier.bounceClick { onPromoteToMain(editingProfile.id) },
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f),
                    border = BorderStroke(0.7.dp, tokens.accentBlue.copy(alpha = 0.50f)),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.SwapVert, null, tint = tokens.accentBlue, modifier = Modifier.size(13.dp))
                        Text(
                            text = "设为主力",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentBlue
                        )
                    }
                }
            }
        }

        if (currentHealthErr != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.semanticUrgent.copy(alpha = 0.12f),
                border = BorderStroke(0.6.dp, tokens.semanticUrgent.copy(alpha = 0.34f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = currentHealthErr.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.semanticUrgent,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                )
            }
        }

        // 服务商下拉选择器
        val providerChevronRot by animateFloatAsState(
            targetValue = if (providerMenuExpanded) 180f else 0f,
            animationSpec = if (reduceMotion) tween(0) else tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut),
            label = "hubProviderChevron"
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounceClick { providerMenuExpanded = true },
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceSubtle,
                border = BorderStroke(0.75.dp, if (providerMenuExpanded) tokens.accentBlue else tokens.rimBorder),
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
                        Text("API 服务商", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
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
                AiProviderPreset.entries.forEach { preset ->
                    val isSelected = preset.id == draftProviderId
                    DropdownMenuItem(
                        leadingIcon = {
                            VendorEmblemBadge(
                                providerId = preset.id,
                                size = 24.dp,
                                isCore = false
                            )
                        },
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
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        trailingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp)) }
                        } else null,
                        onClick = {
                            draftProviderId = preset.id
                            onClearDraftFetchedModels()
                            if (preset != AiProviderPreset.CUSTOM) {
                                baseUrl = preset.baseUrl
                                model = preset.defaultModel
                            }
                            if (isNewBackup) profileNameInput = ""
                            providerMenuExpanded = false
                        }
                    )
                }
            }
        }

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

        // 模型名称 + 一键拉取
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
                                Icon(Icons.Default.ArrowDropDown, "选择模型", tint = tokens.textSecondary)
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
                        CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 1.8.dp, color = tokens.accentBlue)
                    } else {
                        Icon(Icons.Default.Refresh, "拉取模型", tint = tokens.accentBlue, modifier = Modifier.size(14.dp))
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

        // 拉取到的模型：顶部一键收纳控制栏 + 并发真连通实测（畅通按速度置顶，不可用自动沉底）
        FetchedModelsSmartPanel(
            draftProviderId = draftProviderId,
            baseUrl = baseUrl,
            apiKey = apiKey,
            selectedModel = model,
            draftFetchedModels = draftFetchedModels,
            draftModelProbeMap = draftModelProbeMap,
            isBatchProbingDraftModels = isBatchProbingDraftModels,
            isEnrichingModelInsights = isEnrichingModelInsights,
            settings = settings,
            onSelectModel = { model = it },
            onEnrichModelsWithMainApi = onEnrichModelsWithMainApi,
            onProbeDraftModelsConnectivity = onProbeDraftModelsConnectivity,
            onProbeSingleDraftModel = onProbeSingleDraftModel
        )

        if (!modelProbeMessage.isNullOrBlank()) {
            Text(text = modelProbeMessage, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }

        if (draftFetchedModels.isEmpty() && target is AiEditTarget.MainCore && draftProviderId == settings.providerId && settings.pendingNewModels.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("发现官网新模型（点选即可切换）", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = tokens.accentBlue)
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
                            Text("$newModel · ${insight.badge}", style = MaterialTheme.typography.labelSmall, color = tokens.accentBlue, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(insight.summary, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 双主操作按钮：测试连接 + 保存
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

            val shouldActivateOnSave = when (target) {
                AiEditTarget.MainCore -> true
                is AiEditTarget.BackupOrb -> false
                AiEditTarget.NewBackup -> !hasExistingMain
            }
            val saveLabel = when (target) {
                AiEditTarget.MainCore -> if (hasExistingMain) "保存主力" else "保存并启用"
                is AiEditTarget.BackupOrb -> "保存备用"
                AiEditTarget.NewBackup -> if (hasExistingMain) "保存为备用" else "保存并启用"
            }
            Button(
                onClick = {
                    onSaveAiProfile(
                        profileNameInput,
                        draftProviderId,
                        baseUrl,
                        model,
                        apiKey,
                        editingProfile?.disableThinking ?: settings.disableThinking,
                        editingProfile?.id,
                        shouldActivateOnSave
                    )
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.accentBlue, contentColor = tokens.onAccent),
                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Check, null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = saveLabel,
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

        // 折叠方案细节（名称 / Base URL / 顺位调整 / 删除）
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .bounceClick { showAdvancedForm = !showAdvancedForm },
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
                Text("方案细节与管理", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                Icon(
                    imageVector = if (showAdvancedForm) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = showAdvancedForm) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.42f else 0.65f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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

                if (editingProfile != null && settings.savedAiProfiles.size >= 2) {
                    val curIdx = settings.savedAiProfiles.indexOfFirst { it.id == editingProfile.id }
                    if (curIdx >= 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "容灾顺位（第 ${curIdx + 1}/${settings.savedAiProfiles.size} 位）",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    modifier = Modifier.bounceClick(enabled = curIdx > 0) {
                                        onMoveProfileOrder(editingProfile.id, -1)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = tokens.surfaceCardElevated.copy(alpha = if (curIdx > 0) 1f else 0.45f),
                                    border = BorderStroke(0.6.dp, tokens.rimBorderStrong),
                                    tonalElevation = 0.dp
                                ) {
                                    Text("前移", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = if (curIdx > 0) tokens.textPrimary else tokens.textMuted, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                                Surface(
                                    modifier = Modifier.bounceClick(enabled = curIdx < settings.savedAiProfiles.lastIndex) {
                                        onMoveProfileOrder(editingProfile.id, +1)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = tokens.surfaceCardElevated.copy(alpha = if (curIdx < settings.savedAiProfiles.lastIndex) 1f else 0.45f),
                                    border = BorderStroke(0.6.dp, tokens.rimBorderStrong),
                                    tonalElevation = 0.dp
                                ) {
                                    Text("后移", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = if (curIdx < settings.savedAiProfiles.lastIndex) tokens.textPrimary else tokens.textMuted, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }
                    }
                }

                if (editingProfile != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick { onDeleteProfile(editingProfile.id) },
                        shape = RoundedCornerShape(11.dp),
                        color = tokens.semanticUrgent.copy(alpha = 0.12f),
                        border = BorderStroke(0.65.dp, tokens.semanticUrgent.copy(alpha = 0.35f)),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.DeleteOutline, null, tint = tokens.semanticUrgent, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("删除此方案（支持撤销）", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = tokens.semanticUrgent)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

/** 右上角「⋮」全局设置与一键体检抽屉 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiHubGlobalSettingsSheetContent(
    settings: SettingsState,
    isCheckingAllProfiles: Boolean,
    isCheckingBalance: Boolean,
    balanceStatusMessage: String?,
    onCheckAllProfiles: () -> Unit,
    onAddBackup: () -> Unit,
    onSetAutoFailoverEnabled: (Boolean) -> Unit,
    onSetAutoSaveAfterAi: (Boolean) -> Unit,
    onSetDisableThinking: (Boolean) -> Unit,
    onSetAllowThinkingForReorder: (Boolean) -> Unit,
    onCheckApiBalance: () -> Unit,
    onUpdateLowBalanceAlertEnabled: (Boolean) -> Unit,
    onUpdateLowBalanceThreshold: (Double) -> Unit,
    onUpdateModelProbeIntervalHours: (Int) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val supportsBalance = settings.providerPreset == AiProviderPreset.DEEPSEEK || settings.providerPreset == AiProviderPreset.CUSTOM

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "AI 中心控制与偏好",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary
        )

        // 双快捷动作：一键全通道体检 + 添加新备用
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .bounceClick(enabled = !isCheckingAllProfiles && settings.savedAiProfiles.isNotEmpty(), onClick = onCheckAllProfiles),
                shape = RoundedCornerShape(14.dp),
                color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.11f),
                border = BorderStroke(0.7.dp, tokens.accentBlue.copy(alpha = 0.42f)),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCheckingAllProfiles) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.8.dp, color = tokens.accentBlue)
                    } else {
                        Icon(Icons.Default.NetworkCheck, null, tint = tokens.accentBlue, modifier = Modifier.size(15.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCheckingAllProfiles) "体检中..." else "一键全通道体检",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accentBlue
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .bounceClick(onClick = onAddBackup),
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceSubtle,
                border = BorderStroke(0.7.dp, tokens.rimBorderStrong),
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, null, tint = tokens.textPrimary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("添加备用方案", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                }
            }
        }

        ObsidianSwitchRow(
            title = "故障自动切备用方案",
            subtitle = "主通道崩溃 / 限流 / 超时 / 404 / 内容审核拦截时自动接管",
            checked = settings.autoFailoverEnabled,
            onCheckedChange = onSetAutoFailoverEnabled
        )

        ObsidianSwitchRow(
            title = "单条识别自动保存",
            subtitle = "多条或需修改已有备忘时仍会先确认",
            checked = settings.autoSaveAfterAi,
            onCheckedChange = onSetAutoSaveAfterAi
        )

        ObsidianSwitchRow(
            title = "关闭深度思考",
            subtitle = "日常解析快速响应，不支持的厂商自动忽略",
            checked = settings.disableThinking,
            onCheckedChange = onSetDisableThinking
        )

        ObsidianSwitchRow(
            title = "重排允许深度思考",
            subtitle = "一键 AI 重排时允许深度思考权重与排期",
            checked = settings.allowThinkingForReorder,
            onCheckedChange = onSetAllowThinkingForReorder
        )

        if (supportsBalance && settings.apiKey.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.50f else 0.75f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.lastKnownBalance?.let {
                                "主力余额：${"%.2f".format(Locale.US, it)} ${settings.lastKnownBalanceCurrency}"
                            } ?: "主力余额：未查询",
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
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        color = if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.14f) else tokens.surfaceSubtle,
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

        Spacer(modifier = Modifier.height(8.dp))
    }
}
