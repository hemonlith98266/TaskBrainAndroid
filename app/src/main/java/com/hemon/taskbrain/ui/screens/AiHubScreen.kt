package com.hemon.taskbrain.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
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
import com.hemon.taskbrain.ui.components.LocalAuroraInteractionBoost
import com.hemon.taskbrain.ui.components.ObsidianInWindowBottomSheet
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.components.rememberReduceMotion
import com.hemon.taskbrain.ui.theme.LocalAuroraPhaseState
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.sampleAuroraHuePalette
import com.hemon.taskbrain.ui.theme.sampleAuroraIconGradient
import com.hemon.taskbrain.ui.viewmodel.AiProfileHealthUi
import com.hemon.taskbrain.ui.viewmodel.DraftModelProbeUi
import com.hemon.taskbrain.ui.viewmodel.draftModelProbeKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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
    val auroraPhaseState = LocalAuroraPhaseState.current
    val auroraInteractionBoost = LocalAuroraInteractionBoost.current
    val reduceMotion = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hubScope = rememberCoroutineScope()

    val activeProfile = remember(settings.savedAiProfiles, settings.activeAiProfileId) {
        settings.savedAiProfiles.firstOrNull { it.id == settings.activeAiProfileId }
    }
    val backupProfiles = remember(settings.savedAiProfiles, activeProfile?.id) {
        settings.savedAiProfiles.filter { it.id != activeProfile?.id }
    }

    var editTarget by remember { mutableStateOf<AiEditTarget?>(null) }
    var showGlobalMenuSheet by remember { mutableStateOf(false) }

    // 根级浮层拖拽与双球物理弧线互换编排状态（零裁剪、零回跳、真实速度交接）
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var coreDomeBounds by remember { mutableStateOf(Rect.Zero) }
    var flyingProfile by remember { mutableStateOf<SavedAiProfile?>(null) }
    var flyingRank by remember { mutableIntStateOf(1) }
    var isUserDraggingOrb by remember { mutableStateOf(false) }
    var flyingRestCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var liveDragOffset by remember { mutableStateOf(Offset.Zero) }
    var liveDragTiltDeg by remember { mutableStateOf(0f) }
    val flyingOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val flyingScale = remember { Animatable(1f) }
    val flyingAlpha = remember { Animatable(1f) }
    var flightJob by remember { mutableStateOf<Job?>(null) }

    // 被换下的旧主力球：从底部穹顶沿优雅弧线真实飞回空出的轨道槽（彻底告别硬切闪现）
    var ascendingProfile by remember { mutableStateOf<SavedAiProfile?>(null) }
    var ascendingRank by remember { mutableIntStateOf(1) }
    var ascendingStartInRoot by remember { mutableStateOf(Offset.Zero) }
    var ascendingEndInRoot by remember { mutableStateOf(Offset.Zero) }
    val ascendingProgress = remember { Animatable(0f) }
    var ascendingJob by remember { mutableStateOf<Job?>(null) }

    var coreImpactTrigger by remember { mutableIntStateOf(0) }

    // 进场柔和浮现（<240ms，首帧即可交互，绝不阻塞点击）
    val entranceProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion && entranceProgress.value < 1f) {
            entranceProgress.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 420f))
        } else {
            entranceProgress.snapTo(1f)
        }
    }

    val draggingProfileId = if (isUserDraggingOrb) flyingProfile?.id else null

    fun calcMagneticProgress(pt: Offset?, dome: Rect): Float {
        if (pt == null || dome.isEmpty) return 0f
        val domeCenter = dome.center
        val dist = hypot((pt.x - domeCenter.x).toDouble(), (pt.y - domeCenter.y).toDouble()).toFloat()
        val maxRange = (dome.width * 1.18f).coerceAtLeast(330f)
        val captureRadius = (dome.width * 0.42f).coerceAtLeast(155f)
        return when {
            dist <= captureRadius -> 1f
            dist >= maxRange -> 0f
            else -> ((maxRange - dist) / (maxRange - captureRadius)).coerceIn(0f, 1f)
        }
    }

    fun calcMagneticPull(rawOffset: Offset, restCenter: Offset, dome: Rect, mag: Float): Offset {
        if (dome.isEmpty || mag <= 0.001f) return Offset.Zero
        val curCenter = restCenter + rawOffset
        return (dome.center - curCenter) * (0.14f * mag * mag)
    }

    val draggingOrbCenterInRoot = if (isUserDraggingOrb && flyingProfile != null) {
        flyingRestCenterInRoot + liveDragOffset
    } else null

    val coreMagneticProgress = remember(draggingOrbCenterInRoot, coreDomeBounds) {
        calcMagneticProgress(draggingOrbCenterInRoot, coreDomeBounds)
    }
    val liveOrbVisualCenterInRoot = if (isUserDraggingOrb && flyingProfile != null) {
        flyingRestCenterInRoot + liveDragOffset +
            calcMagneticPull(liveDragOffset, flyingRestCenterInRoot, coreDomeBounds, coreMagneticProgress)
    } else null

    val isHoveringCoreDome = isUserDraggingOrb && coreMagneticProgress >= 0.85f
    LaunchedEffect(isHoveringCoreDome) {
        if (isHoveringCoreDome) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // 拖拽倾角（横向拨动时球体呈现轻微失重摆动，松手弹簧归零）
    val animatedDragTilt by animateFloatAsState(
        targetValue = if (isUserDraggingOrb && !reduceMotion) liveDragTiltDeg else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "flyingOrbDragTilt"
    )
    val magneticPullScale by animateFloatAsState(
        targetValue = if (isUserDraggingOrb && isHoveringCoreDome) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
        label = "flyingOrbMagneticScale"
    )

    // 拖拽中其他非主角球体与按钮退居次位，聚焦「当前球 → 底部主力穹顶」因果关系
    val ambientRecedeAlpha by animateFloatAsState(
        targetValue = if (isUserDraggingOrb) 0.48f else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 150, easing = TaskBrainMotion.EaseOut),
        label = "hubAmbientRecedeAlpha"
    )
    val ambientRecedeScale by animateFloatAsState(
        targetValue = if (isUserDraggingOrb) 0.96f else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160, easing = TaskBrainMotion.EaseOut),
        label = "hubAmbientRecedeScale"
    )

    fun startOrbFlight(profile: SavedAiProfile, rank: Int, restCenter: Offset) {
        flightJob?.cancel()
        flyingProfile = profile
        flyingRank = rank
        flyingRestCenterInRoot = restCenter
        liveDragOffset = Offset.Zero
        liveDragTiltDeg = 0f
        isUserDraggingOrb = true
        flightJob = hubScope.launch {
            flyingOffset.snapTo(Offset.Zero)
            flyingAlpha.snapTo(1f)
            if (reduceMotion) {
                flyingScale.snapTo(1.04f)
            } else {
                flyingScale.animateTo(1.06f, spring(dampingRatio = 0.78f, stiffness = 480f))
            }
        }
    }

    fun updateOrbFlight(delta: Offset) {
        if (!isUserDraggingOrb) return
        liveDragOffset += delta
        // 阻尼平滑横向瞬时位移映射为 ±5.5° 失重倾角
        liveDragTiltDeg = (liveDragTiltDeg * 0.65f + (delta.x * 0.24f).coerceIn(-5.5f, 5.5f)).coerceIn(-5.5f, 5.5f)
    }

    fun finishOrbFlight(releaseVelocity: Offset, cancelled: Boolean) {
        val currentProfile = flyingProfile ?: return
        val rawOffset = liveDragOffset
        val dome = coreDomeBounds
        val releaseMag = calcMagneticProgress(flyingRestCenterInRoot + rawOffset, dome)
        // 关键修复：从屏幕当前视觉位置（含磁吸偏移与当前缩放）连续起飞，彻底消除松手回跳！
        val presentationStartOffset = rawOffset + calcMagneticPull(rawOffset, flyingRestCenterInRoot, dome, releaseMag)
        val presentationStartScale = flyingScale.value * magneticPullScale
        val dropCenter = flyingRestCenterInRoot + presentationStartOffset
        val vacatedSlotCenter = flyingRestCenterInRoot
        val vacatedRank = flyingRank
        isUserDraggingOrb = false
        liveDragTiltDeg = 0f

        // Apple Designing Fluid Interfaces 动量投射：短距离向下轻甩也能顺滑吸入底部主力穹顶
        val projectedCenter = Offset(
            x = dropCenter.x + (releaseVelocity.x * 0.11f).coerceIn(-160f, 160f),
            y = dropCenter.y + (releaseVelocity.y * 0.15f).coerceIn(-180f, 360f)
        )
        val hitCore = !cancelled && !dome.isEmpty && (
            dome.inflate(44f).contains(dropCenter) ||
                (dropCenter.y >= dome.top - 36f && kotlin.math.abs(dropCenter.x - dome.center.x) <= dome.width * 0.58f) ||
                (releaseVelocity.y > 400f && projectedCenter.y >= dome.top - 24f && kotlin.math.abs(projectedCenter.x - dome.center.x) <= dome.width * 0.60f)
            )

        flightJob?.cancel()
        flightJob = hubScope.launch {
            flyingOffset.snapTo(presentationStartOffset)
            flyingScale.snapTo(presentationStartScale)
            if (hitCore) {
                val targetOffset = dome.center - vacatedSlotCenter
                val oldMainProfile = activeProfile
                if (reduceMotion) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    coreImpactTrigger++
                    onSelectAiProfile(currentProfile.id)
                    flyingProfile = null
                } else {
                    val moveJob = launch {
                        flyingOffset.animateTo(
                            targetValue = targetOffset,
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                            initialVelocity = Offset(
                                releaseVelocity.x.coerceIn(-1800f, 1800f),
                                releaseVelocity.y.coerceIn(-1800f, 2200f)
                            )
                        )
                    }
                    val scaleJob = launch {
                        flyingScale.animateTo(0.44f, tween(durationMillis = 175, easing = TaskBrainMotion.EaseOut))
                    }
                    val alphaJob = launch {
                        delay(55L)
                        flyingAlpha.animateTo(0f, tween(durationMillis = 125, easing = TaskBrainMotion.EaseOut))
                    }
                    // 在球体抵达穹顶核心（~75ms）同步触发：震动 + 落地光波 + 旧主力沿弧线升空至空位
                    delay(75L)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    coreImpactTrigger++
                    if (oldMainProfile != null) {
                        ascendingJob?.cancel()
                        ascendingProfile = oldMainProfile
                        ascendingRank = vacatedRank
                        ascendingStartInRoot = dome.center
                        ascendingEndInRoot = vacatedSlotCenter
                        ascendingJob = hubScope.launch {
                            ascendingProgress.snapTo(0f)
                            ascendingProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.80f, stiffness = 340f)
                            )
                            ascendingProfile = null
                        }
                    }
                    onSelectAiProfile(currentProfile.id)
                    moveJob.join()
                    scaleJob.join()
                    alphaJob.join()
                    flyingProfile = null
                }
            } else {
                if (reduceMotion) {
                    flyingOffset.snapTo(Offset.Zero)
                    flyingScale.snapTo(1f)
                    flyingProfile = null
                } else {
                    val scaleJob = launch {
                        flyingScale.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = 440f))
                    }
                    val moveJob = launch {
                        flyingOffset.animateTo(
                            targetValue = Offset.Zero,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
                            initialVelocity = Offset(
                                releaseVelocity.x.coerceIn(-1800f, 1800f),
                                releaseVelocity.y.coerceIn(-1800f, 1800f)
                            )
                        )
                    }
                    scaleJob.join()
                    moveJob.join()
                    flyingProfile = null
                }
            }
        }
    }

    val hasMainKey = settings.apiKey.isNotBlank()

    // 极轻呼吸微光 + 无重力轨道微浮相位（单时钟驱动，reduceMotion 下零后台无限动画开销）
    val ambientPhase by if (reduceMotion) {
        remember { mutableStateOf(0.5f) }
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "aiHubAtmosphere")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4400, easing = androidx.compose.animation.core.LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ambientPhase"
        )
    }
    val corePulse = if (reduceMotion) 0.5f else (0.55f + 0.30f * sin(ambientPhase * 2.0 * PI).toFloat())

    // 落地双层水面涟漪扩散（0f -> 1f），随每次主备切换从底部极光穹幕向外柔光漾开
    val impactRipple = remember { Animatable(1f) }
    LaunchedEffect(coreImpactTrigger) {
        if (coreImpactTrigger > 0 && !reduceMotion) {
            impactRipple.snapTo(0f)
            impactRipple.animateTo(1f, tween(durationMillis = 620, easing = TaskBrainMotion.EaseOut))
        }
    }

    // 拖拽/换位/测速时触发全屏 AGSL 丝绒水波极光同步加速，松手后自动柔缓回归水面慢波
    val shouldBoostAurora = isUserDraggingOrb || flyingProfile != null || ascendingProfile != null || isCheckingAllProfiles
    LaunchedEffect(shouldBoostAurora) {
        auroraInteractionBoost.value = shouldBoostAurora
    }
    DisposableEffect(Unit) {
        onDispose { auroraInteractionBoost.value = false }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> rootOriginInRoot = coords.positionInRoot() }
    ) {
        // 1. 零遮挡透明极光星环舞台（直接透出 TaskBrainCanvas 120Hz GEMINI_AURORA_AGSL 真极光 + 同色轨道/穹幕/引流束/双涟漪）
        AiHubAtmosphereCanvas(
            isDark = tokens.isDark,
            auroraPhaseState = auroraPhaseState,
            ambientPhase = ambientPhase,
            reduceMotion = reduceMotion,
            magneticProgress = coreMagneticProgress,
            failoverActive = settings.autoFailoverEnabled && backupProfiles.isNotEmpty(),
            corePulse = corePulse,
            impactRippleProgress = impactRipple.value,
            dragOrbLocalCenter = liveOrbVisualCenterInRoot?.let { it - rootOriginInRoot },
            coreDomeLocalCenter = if (coreDomeBounds.isEmpty) null else coreDomeBounds.center - rootOriginInRoot,
            coreDomeTopLocalY = if (coreDomeBounds.isEmpty) null else coreDomeBounds.top - rootOriginInRoot.y,
            ascendingStartLocal = if (ascendingProfile != null) ascendingStartInRoot - rootOriginInRoot else null,
            ascendingEndLocal = if (ascendingProfile != null) ascendingEndInRoot - rootOriginInRoot else null,
            ascendingProgress = ascendingProgress.value,
            modifier = Modifier.fillMaxSize()
        )

        // 2. 前景星环布局：顶栏 / 中部悬浮备用球 / 底部主力发光穹顶
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 顶栏（左圆玻璃返回、居中标题、右圆玻璃一键测速 + ⋮）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                HubGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "返回设置",
                    iconSize = 24.dp,
                    modifier = Modifier.align(Alignment.CenterStart),
                    onClick = onBack
                )

                Text(
                    text = "AI 模型中心",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                    modifier = Modifier.align(Alignment.Center)
                )

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.savedAiProfiles.isNotEmpty()) {
                        HubGlassCircleButton(
                            icon = Icons.Default.NetworkCheck,
                            contentDescription = "一键测速全部通道",
                            iconSize = 19.dp,
                            isLoading = isCheckingAllProfiles,
                            onClick = {
                                if (!isCheckingAllProfiles) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCheckAllAiProfilesHealth()
                                }
                            }
                        )
                    }
                    HubGlassCircleButton(
                        icon = Icons.Default.MoreVert,
                        contentDescription = "更多 AI 设置与体检",
                        iconSize = 20.dp,
                        onClick = { showGlobalMenuSheet = true }
                    )
                }
            }

            // 状态行：静置态为无边框极简书刊级状态注脚（去 AI 模板感提示框），仅在拖拽/体检/未配置等交互态浮现轻胶囊
            val isContextualHint = isHoveringCoreDome || draggingProfileId != null || isCheckingAllProfiles || !hasMainKey
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = if (isContextualHint) 2.dp else 4.dp),
                contentAlignment = Alignment.Center
            ) {
                val hintText = when {
                    isHoveringCoreDome -> "松手设为当前主力"
                    draggingProfileId != null -> "拖入底部穹顶以切换主力"
                    isCheckingAllProfiles -> "正在实测全部通道…"
                    !hasMainKey -> "轻点底部穹顶配置主力 AI"
                    backupProfiles.isEmpty() -> "添加备用通道，主线路异常时自动接管"
                    settings.autoFailoverEnabled -> "自动容灾守护中"
                    else -> "容灾守护未开启"
                }
                val hintColor = when {
                    isHoveringCoreDome || isCheckingAllProfiles -> tokens.accentBlue
                    else -> tokens.textSecondary.copy(alpha = 0.9f)
                }
                AnimatedContent(
                    targetState = isContextualHint,
                    transitionSpec = {
                        fadeIn(tween(120, easing = TaskBrainMotion.EaseOut)) togetherWith
                            fadeOut(tween(100, easing = TaskBrainMotion.EaseOut))
                    },
                    label = "hubHintContainerSwap"
                ) { contextual ->
                    if (contextual) {
                        val hintBg by animateColorAsState(
                            targetValue = if (isHoveringCoreDome) {
                                tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f)
                            } else {
                                if (tokens.isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.62f)
                            },
                            animationSpec = tween(durationMillis = 160, easing = TaskBrainMotion.EaseOut),
                            label = "hubHintBg"
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = hintBg,
                            border = BorderStroke(
                                0.6.dp,
                                if (isHoveringCoreDome) tokens.accentBlue.copy(alpha = 0.45f)
                                else Color.White.copy(alpha = if (tokens.isDark) 0.12f else 0.5f)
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
                                        modifier = Modifier.size(10.dp),
                                        strokeWidth = 1.5.dp,
                                        color = tokens.accentBlue
                                    )
                                }
                                Text(
                                    text = hintText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = hintColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            backupProfiles.isEmpty() -> tokens.textMuted.copy(alpha = 0.6f)
                                            settings.autoFailoverEnabled -> tokens.semanticGreen
                                            else -> tokens.semanticWarning.copy(alpha = 0.8f)
                                        }
                                    )
                            )
                            AnimatedContent(
                                targetState = hintText,
                                transitionSpec = {
                                    fadeIn(tween(150)) togetherWith fadeOut(tween(100))
                                },
                                label = "hubIdleStatusTextSwap"
                            ) { textValue ->
                                Text(
                                    text = textValue,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        letterSpacing = 0.6.sp
                                    ),
                                    fontWeight = FontWeight.Medium,
                                    color = hintColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 中部轨道区：悬浮磨砂玻璃备用球（进场轻柔浮起 + 无重力微浮呼吸；拖拽球在根级浮层渲染）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer {
                        val ep = entranceProgress.value
                        alpha = ep.coerceIn(0f, 1f)
                        translationY = (1f - ep) * 18.dp.toPx()
                        val s = 0.94f + 0.06f * ep
                        scaleX = s
                        scaleY = s
                    },
                contentAlignment = Alignment.Center
            ) {
                val orbitalColumnScroll = rememberScrollState()
                val needsScroll = backupProfiles.size > 4 && flyingProfile == null && ascendingProfile == null
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (needsScroll) Modifier.verticalScroll(orbitalColumnScroll) else Modifier)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (backupProfiles.isEmpty()) {
                        AddBackupGlassOrb(
                            onClick = {
                                onClearDraftFetchedModels()
                                editTarget = AiEditTarget.NewBackup
                            }
                        )
                    } else if (backupProfiles.size == 1) {
                        val b1 = backupProfiles[0]
                        val b1Hidden = flyingProfile?.id == b1.id || ascendingProfile?.id == b1.id
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BackupSatelliteGlassOrb(
                                profile = b1,
                                rank = 1,
                                health = profileHealthMap[b1.id],
                                isCheckingHealth = isCheckingAllProfiles,
                                isHiddenInFlight = b1Hidden,
                                floatOffsetY = if (reduceMotion || isUserDraggingOrb || b1Hidden) 0f else sin(ambientPhase * 2.0 * PI).toFloat() * 3.2f,
                                ambientAlpha = if (b1Hidden) 1f else ambientRecedeAlpha,
                                ambientScale = if (b1Hidden) 1f else ambientRecedeScale,
                                onDragStart = { restCenter -> startOrbFlight(b1, 1, restCenter) },
                                onDragDelta = { delta -> updateOrbFlight(delta) },
                                onDragEnd = { vel -> finishOrbFlight(vel, cancelled = false) },
                                onDragCancel = { finishOrbFlight(Offset.Zero, cancelled = true) },
                                onTap = {
                                    onClearDraftFetchedModels()
                                    editTarget = AiEditTarget.BackupOrb(b1, 1)
                                }
                            )
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    alpha = ambientRecedeAlpha
                                    scaleX = ambientRecedeScale
                                    scaleY = ambientRecedeScale
                                    if (!reduceMotion && !isUserDraggingOrb) {
                                        translationY = sin(ambientPhase * 2.0 * PI + 2.1).toFloat() * 2.6.dp.toPx()
                                    }
                                }
                            ) {
                                AddBackupGlassOrb(
                                    onClick = {
                                        onClearDraftFetchedModels()
                                        editTarget = AiEditTarget.NewBackup
                                    }
                                )
                            }
                        }
                    } else {
                        val indexedBackups = backupProfiles.mapIndexed { idx, p -> (idx + 1) to p }
                        indexedBackups.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                pair.forEach { (rank, profile) ->
                                    val hiddenInSlot = flyingProfile?.id == profile.id || ascendingProfile?.id == profile.id
                                    BackupSatelliteGlassOrb(
                                        profile = profile,
                                        rank = rank,
                                        health = profileHealthMap[profile.id],
                                        isCheckingHealth = isCheckingAllProfiles,
                                        isHiddenInFlight = hiddenInSlot,
                                        floatOffsetY = if (reduceMotion || isUserDraggingOrb || hiddenInSlot) 0f
                                        else sin(ambientPhase * 2.0 * PI + rank * 2.15).toFloat() * 3.2f,
                                        ambientAlpha = if (hiddenInSlot) 1f else ambientRecedeAlpha,
                                        ambientScale = if (hiddenInSlot) 1f else ambientRecedeScale,
                                        onDragStart = { restCenter -> startOrbFlight(profile, rank, restCenter) },
                                        onDragDelta = { delta -> updateOrbFlight(delta) },
                                        onDragEnd = { vel -> finishOrbFlight(vel, cancelled = false) },
                                        onDragCancel = { finishOrbFlight(Offset.Zero, cancelled = true) },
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
                                modifier = Modifier
                                    .graphicsLayer {
                                        alpha = ambientRecedeAlpha
                                        scaleX = ambientRecedeScale
                                        scaleY = ambientRecedeScale
                                    }
                                    .bounceClick {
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

            // 底部中央发光主力穹顶（进场轻升 + 切换吸收弹簧与内容交叉过渡）
            Box(
                modifier = Modifier.graphicsLayer {
                    val ep = entranceProgress.value
                    alpha = ep.coerceIn(0f, 1f)
                    translationY = (1f - ep) * 24.dp.toPx()
                }
            ) {
                MainCoreDomeHub(
                    settings = settings,
                    activeProfile = activeProfile,
                    health = activeProfile?.let { profileHealthMap[it.id] },
                    isCheckingHealth = isCheckingAllProfiles,
                    magneticProgress = coreMagneticProgress,
                    isHoveringCapture = isHoveringCoreDome,
                    impactTrigger = coreImpactTrigger,
                    onBoundsMeasured = { coreDomeBounds = it },
                    onClick = {
                        onClearDraftFetchedModels()
                        editTarget = AiEditTarget.MainCore
                    }
                )
            }
        }

        // 2.5 根级全屏飞行浮层：支持被拖球无裁剪飞入 + 旧主力沿柔和弧线升空入轨（真正双球物理互换）
        val activeFlyer = flyingProfile
        val activeAscender = ascendingProfile
        if (activeFlyer != null || activeAscender != null) {
            val orbRadiusPx = with(density) { 72.dp.toPx() }
            val arcBowPx = with(density) { 28.dp.toPx() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(30f)
            ) {
                if (activeAscender != null) {
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .graphicsLayer {
                                val t = ascendingProgress.value.coerceIn(0f, 1.15f)
                                val clampedT = t.coerceIn(0f, 1f)
                                val dx = ascendingEndInRoot.x - ascendingStartInRoot.x
                                val dy = ascendingEndInRoot.y - ascendingStartInRoot.y
                                // 柔和抛物线外弧，让升空旧主力与飞入新主力错身而过，视觉极具灵动感
                                val bowSign = if (dx >= 0f) 1f else -1f
                                val bowOffset = sin(clampedT * PI).toFloat() * arcBowPx * bowSign
                                val centerX = ascendingStartInRoot.x + dx * t + bowOffset
                                val centerY = ascendingStartInRoot.y + dy * t
                                translationX = centerX - rootOriginInRoot.x - orbRadiusPx
                                translationY = centerY - rootOriginInRoot.y - orbRadiusPx
                                val s = 0.52f + 0.48f * t
                                scaleX = s
                                scaleY = s
                                alpha = (clampedT * 1.8f).coerceIn(0f, 1f)
                                shadowElevation = (16f * (1f - clampedT)).dp.toPx()
                                shape = CircleShape
                                clip = false
                            }
                    ) {
                        SatelliteOrbVisualContent(
                            profile = activeAscender,
                            rank = ascendingRank,
                            health = profileHealthMap[activeAscender.id],
                            isCheckingHealth = isCheckingAllProfiles,
                            isBeingDragged = false,
                            isHoveringCapture = false,
                            auroraPhaseOffset = 0.04f - ascendingRank * 0.055f
                        )
                    }
                }

                if (activeFlyer != null) {
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .graphicsLayer {
                                val effectiveOffset = if (isUserDraggingOrb) {
                                    liveDragOffset + calcMagneticPull(liveDragOffset, flyingRestCenterInRoot, coreDomeBounds, coreMagneticProgress)
                                } else {
                                    flyingOffset.value
                                }
                                val topLeft = (flyingRestCenterInRoot - rootOriginInRoot) - Offset(orbRadiusPx, orbRadiusPx) + effectiveOffset
                                translationX = topLeft.x
                                translationY = topLeft.y
                                val s = flyingScale.value * (if (isUserDraggingOrb) magneticPullScale else 1f)
                                scaleX = s
                                scaleY = s
                                rotationZ = animatedDragTilt
                                alpha = flyingAlpha.value
                                shadowElevation = if (isUserDraggingOrb) 24.dp.toPx() else 10.dp.toPx()
                                shape = CircleShape
                                clip = false
                            }
                    ) {
                        SatelliteOrbVisualContent(
                            profile = activeFlyer,
                            rank = flyingRank,
                            health = profileHealthMap[activeFlyer.id],
                            isCheckingHealth = isCheckingAllProfiles,
                            isBeingDragged = isUserDraggingOrb,
                            isHoveringCapture = isHoveringCoreDome,
                            auroraPhaseOffset = -0.095f
                        )
                    }
                }
            }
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

/**
 * V3 极光同源透明星环舞台：
 * - 彻底移除不透明遮罩，直接透出全局 TaskBrainCanvas 120Hz GEMINI_AURORA_AGSL 丝绒水波极光
 * - 仅在 draw 阶段读取 LocalAuroraPhaseState（零重组），实时同步四色宝石极光折射色相
 * - 包含：极细玻璃外弧、流动极光虚线轨 + 2 颗巡航微粒、CONCEPT D 透明极光穹幕 + 曲面扫光、
 *   收缩捕获环、4 颗液态微珠极光引流束、旧主力升位流光尾迹与双层错峰水面涟漪
 */
@Composable
private fun AiHubAtmosphereCanvas(
    isDark: Boolean,
    auroraPhaseState: State<Float>,
    ambientPhase: Float,
    reduceMotion: Boolean,
    magneticProgress: Float,
    failoverActive: Boolean,
    corePulse: Float,
    impactRippleProgress: Float,
    dragOrbLocalCenter: Offset?,
    coreDomeLocalCenter: Offset?,
    coreDomeTopLocalY: Float? = null,
    ascendingStartLocal: Offset?,
    ascendingEndLocal: Offset?,
    ascendingProgress: Float,
    modifier: Modifier = Modifier
) {
    val animatedMagnetic by animateFloatAsState(
        targetValue = magneticProgress,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
        label = "coreMagneticAnim"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val auroraPhase = auroraPhaseState.value
        val grad = sampleAuroraIconGradient(auroraPhase - 0.095f, isDark = isDark)
        val c0 = grad[0]
        val c1 = grad[1]
        val c2 = grad[2]
        val domeGrad = sampleAuroraIconGradient(auroraPhase - 0.125f, isDark = isDark)
        val d0 = domeGrad[0]
        val d1 = domeGrad[1]
        val d2 = domeGrad[2]

        // 1. 底部极克制景深暗角（零遮挡 AGSL 真极光，仅保障底部主力标题高对比可读性）
        if (isDark) {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.62f to Color.Transparent,
                        1.00f to Color(0xFF020408).copy(alpha = 0.36f)
                    )
                )
            )
        }

        // 2. 外层静谧玻璃弧线（极克制，只交代空间轨道层次，绝不糊住极光）
        val outerRadius = w * 1.18f
        val outerCenter = Offset(w * 0.5f, h * 0.35f + outerRadius)
        drawCircle(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    (if (isDark) Color.White else Color(0xFF142646)).copy(alpha = if (isDark) 0.13f else 0.09f),
                    Color.Transparent
                )
            ),
            radius = outerRadius,
            center = outerCenter,
            style = Stroke(width = 1.dp.toPx())
        )

        // 3. 中层流动极光虚线轨 + 2 颗极克制巡航微粒（仅容灾激活或拖拽时清晰浮现）
        val guardRadius = w * 0.72f
        val guardCenter = Offset(w * 0.5f, h * 0.70f + guardRadius * 0.58f)
        if (failoverActive || animatedMagnetic > 0.03f) {
            val dashOffset = if (reduceMotion) 0f else -ambientPhase * 112f
            drawCircle(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.26f to c0.copy(alpha = (if (isDark) 0.24f else 0.22f) + animatedMagnetic * 0.24f),
                        0.50f to c1.copy(alpha = (if (isDark) 0.34f else 0.30f) + animatedMagnetic * 0.26f),
                        0.74f to c0.copy(alpha = (if (isDark) 0.24f else 0.22f) + animatedMagnetic * 0.24f),
                        1.00f to Color.Transparent
                    )
                ),
                radius = guardRadius,
                center = guardCenter,
                style = Stroke(
                    width = 1.15.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f), dashOffset)
                )
            )

            // 2 颗水面浮光感极光微粒沿弧巡航
            if (!reduceMotion) {
                val arcTopLeft = Offset(guardCenter.x - guardRadius, guardCenter.y - guardRadius)
                val arcSize = Size(guardRadius * 2f, guardRadius * 2f)
                for (i in 0..1) {
                    val u = (ambientPhase + i * 0.5f) % 1f
                    val angleDeg = 216f + u * 108f // 顶部可见弧段 (216°..324°)
                    val angleRad = angleDeg * (PI / 180.0)
                    val fade = sin(u * PI).toFloat().coerceIn(0f, 1f)
                    val px = guardCenter.x + cos(angleRad).toFloat() * guardRadius
                    val py = guardCenter.y + sin(angleRad).toFloat() * guardRadius

                    drawArc(
                        color = c1.copy(alpha = fade * (if (isDark) 0.44f else 0.34f)),
                        startAngle = angleDeg - 9f,
                        sweepAngle = 9f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val sparkR = 6.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = fade * 0.85f),
                                0.45f to c0.copy(alpha = fade * 0.45f),
                                1.00f to Color.Transparent
                            ),
                            center = Offset(px, py),
                            radius = sparkR
                        ),
                        radius = sparkR,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // 4. 底部核心主力：CONCEPT D 透明液态玻璃极光穹幕（弧顶贴合实测内容高度，消除上半截空旷灰底）
        val innerRadius = w * 0.64f
        val rawCrownY = if (coreDomeTopLocalY != null && coreDomeTopLocalY > 0f) {
            // 内容列自带 26dp 顶部留白，弧顶再上浮 6dp，令穹幕弧顶距 Logo 恰好约 32dp 呼吸边距
            coreDomeTopLocalY - 6.dp.toPx()
        } else {
            h * 0.76f
        }
        val domeTopY = rawCrownY.coerceIn(h * 0.58f, h * 0.86f)
        val innerCenter = Offset(w * 0.5f, domeTopY + innerRadius)

        // 4a. 通透玻璃体积层（上部轻透反光，底部柔暗承托文字）
        drawCircle(
            brush = Brush.verticalGradient(
                colorStops = if (isDark) {
                    arrayOf(
                        0.00f to Color.White.copy(alpha = 0.11f + animatedMagnetic * 0.05f),
                        0.32f to Color.White.copy(alpha = 0.03f),
                        0.72f to Color(0xFF03050A).copy(alpha = 0.46f),
                        1.00f to Color(0xFF020408).copy(alpha = 0.62f)
                    )
                } else {
                    arrayOf(
                        0.00f to Color.White.copy(alpha = 0.80f),
                        0.38f to Color(0xFFF4F8FE).copy(alpha = 0.58f),
                        0.80f to Color(0xFFE8EFF9).copy(alpha = 0.74f),
                        1.00f to Color(0xFFE2EBF7).copy(alpha = 0.84f)
                    )
                },
                startY = domeTopY,
                endY = h
            ),
            radius = innerRadius,
            center = innerCenter
        )

        // 4b. 穹顶顶部实时极光折射柔光（随 LocalAuroraPhaseState 同步流转宝蓝/冰青/翡翠/鎏金/绯紫）
        val crestGlowAlpha = (if (isDark) 0.18f else 0.14f) + corePulse * 0.04f + animatedMagnetic * 0.16f
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to d0.copy(alpha = crestGlowAlpha.coerceIn(0f, 0.44f)),
                    0.46f to d1.copy(alpha = (crestGlowAlpha * 0.42f).coerceIn(0f, 0.20f)),
                    1.00f to Color.Transparent
                ),
                center = Offset(w * 0.5f, domeTopY + innerRadius * 0.16f),
                radius = innerRadius * 0.96f
            ),
            radius = innerRadius,
            center = innerCenter
        )

        // 4c. 菲涅尔极光棱边（顶部纯白高光 → 极光主色 → 极光次色）
        val rimAlphaBoost = animatedMagnetic.coerceIn(0f, 1f)
        drawCircle(
            brush = Brush.verticalGradient(
                colorStops = if (isDark) {
                    arrayOf(
                        0.00f to Color.White.copy(alpha = 0.42f + rimAlphaBoost * 0.30f),
                        0.18f to d0.copy(alpha = 0.54f + rimAlphaBoost * 0.30f),
                        0.48f to d2.copy(alpha = 0.22f + rimAlphaBoost * 0.16f),
                        0.76f to Color.White.copy(alpha = 0.04f)
                    )
                } else {
                    arrayOf(
                        0.00f to Color.White,
                        0.22f to d0.copy(alpha = 0.38f + rimAlphaBoost * 0.26f),
                        0.52f to d2.copy(alpha = 0.24f),
                        0.78f to Color.White.copy(alpha = 0.12f)
                    )
                },
                startY = domeTopY,
                endY = h
            ),
            radius = innerRadius,
            center = innerCenter,
            style = Stroke(width = (1.35f + rimAlphaBoost * 1.15f).dp.toPx())
        )

        // 4d. 穹顶边缘扫过的玻璃曲面高光流带
        val domeArcTopLeft = Offset(innerCenter.x - innerRadius, innerCenter.y - innerRadius)
        val domeArcSize = Size(innerRadius * 2f, innerRadius * 2f)
        val sweepU = if (reduceMotion) 0.5f else (0.5f + 0.5f * sin(ambientPhase * 2.0 * PI).toFloat())
        val sweepCenterDeg = 242f + sweepU * 56f
        drawArc(
            color = if (isDark) {
                Color.White.copy(alpha = 0.30f + rimAlphaBoost * 0.36f)
            } else {
                d0.copy(alpha = 0.42f + rimAlphaBoost * 0.30f)
            },
            startAngle = sweepCenterDeg - 16f,
            sweepAngle = 32f,
            useCenter = false,
            topLeft = domeArcTopLeft,
            size = domeArcSize,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        // 4e. 拖拽接近穹幕时的收缩捕获柔环
        if (animatedMagnetic > 0.03f) {
            val capR = innerRadius + 24.dp.toPx() * (1f - animatedMagnetic) + 3.dp.toPx()
            drawArc(
                color = d0.copy(alpha = animatedMagnetic * (if (isDark) 0.52f else 0.42f)),
                startAngle = 224f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = Offset(innerCenter.x - capR, innerCenter.y - capR),
                size = Size(capR * 2f, capR * 2f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 5. 实时极光流体引流丝 + 4 颗流动微光水珠（颜色 100% 同步当前极光）
        if (dragOrbLocalCenter != null && coreDomeLocalCenter != null && animatedMagnetic > 0.04f) {
            val beamAlpha = (animatedMagnetic * 0.72f).coerceIn(0f, 0.72f)
            val targetPt = Offset(coreDomeLocalCenter.x, domeTopY + 14.dp.toPx())
            val mid = Offset(
                x = (dragOrbLocalCenter.x + targetPt.x) * 0.5f + (targetPt.x - dragOrbLocalCenter.x) * 0.12f,
                y = (dragOrbLocalCenter.y + targetPt.y) * 0.5f + 16.dp.toPx()
            )
            val tetherPath = Path().apply {
                moveTo(dragOrbLocalCenter.x, dragOrbLocalCenter.y)
                quadraticTo(mid.x, mid.y, targetPt.x, targetPt.y)
            }
            drawPath(
                path = tetherPath,
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to c0.copy(alpha = beamAlpha * 0.14f),
                        0.50f to c1.copy(alpha = beamAlpha * 0.52f),
                        1.00f to d0.copy(alpha = beamAlpha * 0.76f)
                    ),
                    start = dragOrbLocalCenter,
                    end = targetPt
                ),
                style = Stroke(width = (1.4f + animatedMagnetic * 1.4f).dp.toPx(), cap = StrokeCap.Round)
            )

            if (!reduceMotion) {
                val dropR = 5.5.dp.toPx()
                for (i in 0..3) {
                    val t = (ambientPhase * 2f + i * 0.25f) % 1f
                    val mt = 1f - t
                    val bx = mt * mt * dragOrbLocalCenter.x + 2f * mt * t * mid.x + t * t * targetPt.x
                    val by = mt * mt * dragOrbLocalCenter.y + 2f * mt * t * mid.y + t * t * targetPt.y
                    val a = sin(t * PI).toFloat().coerceIn(0f, 1f) * animatedMagnetic
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = a * 0.88f),
                                0.50f to c1.copy(alpha = a * 0.52f),
                                1.00f to Color.Transparent
                            ),
                            center = Offset(bx, by),
                            radius = dropR
                        ),
                        radius = dropR,
                        center = Offset(bx, by)
                    )
                }
            }
        }

        // 6. 旧主力弧线升位极光细光尾迹
        if (ascendingStartLocal != null && ascendingEndLocal != null && ascendingProgress in 0.02f..0.98f && !reduceMotion) {
            val dx = ascendingEndLocal.x - ascendingStartLocal.x
            val dy = ascendingEndLocal.y - ascendingStartLocal.y
            val bowSign = if (dx >= 0f) 1f else -1f
            val arcBowPx = 28.dp.toPx()
            val curT = ascendingProgress.coerceIn(0f, 1f)
            val tailStartT = (curT - 0.36f).coerceAtLeast(0f)
            val steps = 10
            var prevPt: Offset? = null
            for (s in 0..steps) {
                val frac = s / steps.toFloat()
                val st = tailStartT + (curT - tailStartT) * frac
                val pt = Offset(
                    x = ascendingStartLocal.x + dx * st + sin(st * PI).toFloat() * arcBowPx * bowSign,
                    y = ascendingStartLocal.y + dy * st
                )
                prevPt?.let { p0 ->
                    drawLine(
                        color = c1.copy(alpha = frac * (1f - curT * 0.65f) * 0.48f),
                        start = p0,
                        end = pt,
                        strokeWidth = (1.1f + frac * 1.8f).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                prevPt = pt
            }
        }

        // 7. 主力切换落位双层错峰水面涟漪（与丝绒水波极光一脉相承）
        if (impactRippleProgress in 0.001f..0.999f) {
            // 第一道主涟漪
            val w1 = (impactRippleProgress / 0.82f).coerceIn(0f, 1f)
            if (w1 in 0.001f..0.999f) {
                val a1 = ((1f - w1) * (1f - w1) * (if (isDark) 0.62f else 0.50f)).coerceIn(0f, 0.62f)
                val r1 = innerRadius * (1.00f + w1 * 0.58f)
                drawArc(
                    color = d0.copy(alpha = a1),
                    startAngle = 208f,
                    sweepAngle = 124f,
                    useCenter = false,
                    topLeft = Offset(innerCenter.x - r1, innerCenter.y - r1),
                    size = Size(r1 * 2f, r1 * 2f),
                    style = Stroke(width = ((1f - w1) * 2.2f + 0.7f).dp.toPx(), cap = StrokeCap.Round)
                )
            }
            // 第二道错峰余波涟漪
            val w2 = ((impactRippleProgress - 0.16f) / 0.84f).coerceIn(0f, 1f)
            if (w2 in 0.001f..0.999f) {
                val a2 = ((1f - w2) * (1f - w2) * (if (isDark) 0.36f else 0.28f)).coerceIn(0f, 0.36f)
                val r2 = innerRadius * (1.00f + w2 * 0.72f)
                drawArc(
                    color = d1.copy(alpha = a2),
                    startAngle = 206f,
                    sweepAngle = 128f,
                    useCenter = false,
                    topLeft = Offset(innerCenter.x - r2, innerCenter.y - r2),
                    size = Size(r2 * 2f, r2 * 2f),
                    style = Stroke(width = ((1f - w2) * 1.4f + 0.5f).dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

/** 顶栏 CONCEPT D 透明液态玻璃圆形按钮（< / 测速 / ⋮，零重组同步极光棱边） */
@Composable
private fun HubGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    iconSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraPhaseState = LocalAuroraPhaseState.current
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .drawBehind {
                val r = size.minDimension / 2f
                val grad = sampleAuroraIconGradient(auroraPhaseState.value, isDark = tokens.isDark)
                val c0 = grad[0]
                if (tokens.isDark) {
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.03f))
                        ),
                        radius = r
                    )
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.36f),
                                c0.copy(alpha = if (isLoading) 0.70f else 0.38f),
                                Color.White.copy(alpha = 0.12f)
                            )
                        ),
                        radius = r - 0.6.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx())
                    )
                } else {
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.78f), Color(0xFFF2F6FC).copy(alpha = 0.52f))
                        ),
                        radius = r
                    )
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White, c0.copy(alpha = if (isLoading) 0.60f else 0.28f))
                        ),
                        radius = r - 0.6.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            .bounceClick(enabled = !isLoading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 1.8.dp,
                color = tokens.accentBlue
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tokens.textPrimary,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/** 轨道槽位备用球：静置态无重力微浮呼吸，起拖后原地化作虚线轨道残影，由根级浮层无裁剪飞行 */
@Composable
private fun BackupSatelliteGlassOrb(
    profile: SavedAiProfile,
    rank: Int,
    health: AiProfileHealthUi?,
    isCheckingHealth: Boolean,
    isHiddenInFlight: Boolean,
    floatOffsetY: Float,
    ambientAlpha: Float,
    ambientScale: Float,
    onDragStart: (restCenterInRoot: Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: (releaseVelocity: Offset) -> Unit,
    onDragCancel: () -> Unit,
    onTap: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    var restCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    Box(
        modifier = Modifier
            .size(144.dp)
            .onGloballyPositioned { coords ->
                restCenterInRoot = coords.boundsInRoot().center
            }
            .graphicsLayer {
                translationY = floatOffsetY.dp.toPx()
                scaleX = ambientScale
                scaleY = ambientScale
                alpha = ambientAlpha
            }
            // 不在这里做圆形裁切：球体下方的柔落影需要自然延伸到球外，球感才立得住
            .pointerInput(profile.id) {
                detectTapGestures(onTap = { latestOnTap() })
            }
            .pointerInput(profile.id) {
                val velocityTracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        latestOnDragStart(restCenterInRoot)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        latestOnDragDelta(dragAmount)
                    },
                    onDragCancel = {
                        velocityTracker.resetTracking()
                        latestOnDragCancel()
                    },
                    onDragEnd = {
                        val v = velocityTracker.calculateVelocity()
                        velocityTracker.resetTracking()
                        latestOnDragEnd(Offset(v.x, v.y))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (isHiddenInFlight) {
            // 原地柔光虚线轨道槽（告知用户球体从何处起飞、松手将回到此处）
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(
                    color = (if (tokens.isDark) Color.White else tokens.accentBlue).copy(alpha = if (tokens.isDark) 0.05f else 0.06f),
                    radius = r - 2.dp.toPx()
                )
                drawCircle(
                    color = (if (tokens.isDark) Color.White else tokens.accentBlue).copy(alpha = if (tokens.isDark) 0.22f else 0.30f),
                    radius = r - 2.dp.toPx(),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                )
            }
        } else {
            SatelliteOrbVisualContent(
                profile = profile,
                rank = rank,
                health = health,
                isCheckingHealth = isCheckingHealth,
                isBeingDragged = false,
                isHoveringCapture = false,
                auroraPhaseOffset = 0.04f - rank * 0.055f
            )
        }
    }
}

/** 备用球纯视觉内容（V3 极光同源 CONCEPT D 透明液态玻璃球：透出背后真极光 + 相位同步菲涅尔棱边） */
@Composable
private fun SatelliteOrbVisualContent(
    profile: SavedAiProfile,
    rank: Int,
    health: AiProfileHealthUi?,
    isCheckingHealth: Boolean,
    isBeingDragged: Boolean,
    isHoveringCapture: Boolean,
    auroraPhaseOffset: Float = 0f
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraPhaseState = LocalAuroraPhaseState.current
    val preset = remember(profile.providerId) { AiProviderPreset.fromId(profile.providerId) }
    val orbTitle = remember(profile.name, preset) {
        val clean = profile.name.substringBefore(" ·").trim()
        val compact = if (clean.length > 7 && clean.contains(' ')) clean.substringBefore(' ').trim() else clean
        compact.ifEmpty { shortPresetTitle(preset) }
    }
    val modelShort = remember(profile.model) {
        profile.model.substringAfterLast('/').ifBlank { "未设模型" }
    }

    // 外层同样不裁切圆形：让球外柔落影自然晕开（所有球内绘制均收在球半径内或 clipPath 内）
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // 薄胎折光玻璃球（C 的全透净光 × A 的折射极光）：零灰黑闷底、零霓虹亮弧线、零卡通白点
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.485f
            val r = size.minDimension * 0.47f
            val sphereCenter = Offset(cx, cy)
            val isDark = tokens.isDark
            val grad = sampleAuroraIconGradient(auroraPhaseState.value + auroraPhaseOffset, isDark = isDark)
            val c0 = grad[0]
            val c1 = grad[1]
            val c2 = grad[2]
            val isUnhealthy = health != null && !health.ok
            val boost = if (isHoveringCapture) 0.18f else if (isBeingDragged) 0.10f else 0f

            // 1. 球外柔落影（横向拉伸径向渐变形成真实椭圆柔影，避免椭圆裁切径向渐变产生上下硬边）
            val shadowCenter = Offset(cx + r * 0.06f, cy + r + 2.dp.toPx())
            val shadowRy = 11.dp.toPx()
            val shadowScaleX = (r * 0.86f) / shadowRy
            val shadowAlpha = (if (isDark) 0.34f else 0.14f) + if (isBeingDragged) 0.10f else 0f
            scale(scaleX = shadowScaleX, scaleY = 1f, pivot = shadowCenter) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF02060E).copy(alpha = shadowAlpha),
                            0.55f to Color(0xFF02060E).copy(alpha = shadowAlpha * 0.45f),
                            1.00f to Color.Transparent
                        ),
                        center = shadowCenter,
                        radius = shadowRy
                    ),
                    radius = shadowRy,
                    center = shadowCenter
                )
            }

            val spherePath = Path().apply {
                addOval(Rect(center = sphereCenter, radius = r))
            }

            // 2. 球体光学层（严格裁切在球内）
            clipPath(spherePath) {
                // 极轻玻璃纱底（C 的全透净光，不灌黑灰）
                drawCircle(
                    color = Color.White.copy(alpha = if (isDark) 0.045f else 0.34f),
                    radius = r,
                    center = sphereCenter
                )
                // 折射弯曲的极光色雾（A 的折光，减淡以保留文字净光区）
                drawCircle(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to c0.copy(alpha = if (isDark) 0.17f else 0.14f),
                            0.50f to c1.copy(alpha = if (isDark) 0.07f else 0.06f),
                            1.00f to c2.copy(alpha = if (isDark) 0.19f else 0.15f)
                        ),
                        start = Offset(cx - r * 0.8f, cy - r * 0.9f),
                        end = Offset(cx + r * 0.8f, cy + r * 0.9f)
                    ),
                    radius = r,
                    center = sphereCenter
                )
                // 底部极光回弹色雾（柔和色雾，无霓虹弧线）
                val bounceCenter = Offset(cx + r * 0.06f, cy + r * 0.88f)
                scale(scaleX = 1.9f, scaleY = 1f, pivot = bounceCenter) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(c1.copy(alpha = if (isDark) 0.20f else 0.15f), Color.Transparent),
                            center = bounceCenter,
                            radius = r * 0.30f
                        ),
                        radius = r * 0.30f,
                        center = bounceCenter
                    )
                }
                // 薄胎玻璃壁亮折射环（只在外圈 12%，明亮而非黑环）
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.88f to Color.Transparent,
                            0.95f to c0.copy(alpha = 0.10f),
                            0.99f to Color.White.copy(alpha = if (isDark) 0.18f else 0.28f),
                            1.00f to Color.White.copy(alpha = 0.08f)
                        ),
                        center = sphereCenter,
                        radius = r
                    ),
                    radius = r,
                    center = sphereCenter
                )
                // 顶部大柔雾天光（球面鼓起的核心，柔无硬边）
                val skyCenter = Offset(cx - r * 0.22f, cy - r * 1.06f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color.White.copy(alpha = (if (isDark) 0.28f else 0.52f) + boost * 0.4f),
                            0.50f to Color.White.copy(alpha = if (isDark) 0.10f else 0.20f),
                            1.00f to Color.Transparent
                        ),
                        center = skyCenter,
                        radius = r * 1.12f
                    ),
                    radius = r,
                    center = sphereCenter
                )
                // 10 点钟方向仅 36° 的短弯月镀膜细弧（三层柔化叠加模拟光学柔边，无硬白点/白椭圆）
                val arcR = r - 4.4.dp.toPx()
                val arcTopLeft = Offset(cx - arcR, cy - arcR)
                val arcSize = Size(arcR * 2f, arcR * 2f)
                val arcCoreAlpha = if (isDark) 0.48f else 0.68f
                drawArc(
                    color = Color.White.copy(alpha = 0.06f),
                    startAngle = 210f,
                    sweepAngle = 36f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.13f),
                    startAngle = 210f,
                    sweepAngle = 36f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White.copy(alpha = arcCoreAlpha + boost),
                    startAngle = 210f,
                    sweepAngle = 36f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 3. 发丝双棱线（外主棱折射极光相位 + 内壁细折射线）
            val rimBrush = if (isUnhealthy) {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.62f),
                        tokens.semanticUrgent.copy(alpha = 0.66f),
                        tokens.semanticUrgent.copy(alpha = 0.34f)
                    ),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                )
            } else {
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = (0.62f + boost).coerceAtMost(0.90f)),
                        0.38f to c0.copy(alpha = (0.42f + boost).coerceAtMost(0.75f)),
                        0.76f to c2.copy(alpha = (0.34f + boost).coerceAtMost(0.68f)),
                        1.00f to Color.White.copy(alpha = 0.28f)
                    ),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                )
            }
            drawCircle(
                brush = rimBrush,
                radius = r - 0.7.dp.toPx(),
                center = sphereCenter,
                style = Stroke(width = (if (isHoveringCapture) 1.6.dp else 1.2.dp).toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isDark) 0.13f else 0.32f),
                radius = r - 2.7.dp.toPx(),
                center = sphereCenter,
                style = Stroke(width = 0.65.dp.toPx())
            )
        }

        // 球内排版收在净光区（左右各留 13dp），型号完整不压折射环与底部回弹雾
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            VendorEmblemBadge(
                providerId = profile.providerId,
                size = 40.dp,
                isCore = false,
                highlightCapture = isHoveringCapture
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = orbTitle,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp,
                    letterSpacing = 0.2.sp
                ),
                fontWeight = FontWeight.Medium,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(3.dp))
            OrbFitText(
                text = modelShort,
                maxSp = 10.5f,
                minSp = 9f,
                color = tokens.textSecondary.copy(alpha = 0.92f),
                fontWeight = FontWeight.Normal,
                modifier = Modifier.fillMaxWidth()
            )
            OrbBalanceLine(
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
            .size(144.dp)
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

/** 单行等比自适应文字：用 TextMeasurer 按实测可用宽度一次算出最佳字号，零反馈抖动且长型号不溢出球体棱线 */
@Composable
private fun OrbFitText(
    text: String,
    maxSp: Float,
    minSp: Float,
    color: Color,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val availablePx = constraints.maxWidth
        val fittedSp = remember(text, availablePx, maxSp, minSp, fontWeight, textMeasurer) {
            if (availablePx <= 0) maxSp else {
                var candidate = maxSp
                while (candidate > minSp) {
                    val layout = textMeasurer.measure(
                        text = AnnotatedString(text),
                        style = TextStyle(
                            fontSize = candidate.sp,
                            fontWeight = fontWeight,
                            letterSpacing = (-0.15).sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    if (layout.size.width <= availablePx.toFloat()) break
                    candidate = (candidate - 0.25f).coerceAtLeast(minSp)
                }
                candidate
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = fittedSp.sp,
                lineHeight = 14.sp,
                letterSpacing = (-0.15).sp
            ),
            fontWeight = fontWeight,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/** 备用球底部余额行：有余额才显示「余额 xx.xx」，无余额数据时整行不渲染（不占位） */
@Composable
private fun OrbBalanceLine(
    health: AiProfileHealthUi?,
    isChecking: Boolean
) {
    val tokens = LocalTaskBrainTokens.current
    val text = when {
        isChecking -> "测速中…"
        health?.balance != null -> "余额 ${"%.2f".format(Locale.US, health.balance)}"
        else -> null
    } ?: return
    Spacer(modifier = Modifier.height(3.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.1.sp,
            fontFeatureSettings = "tnum"
        ),
        fontWeight = FontWeight.Medium,
        color = if (isChecking) tokens.accentBlue else tokens.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
    )
}

/** 对应参考图球底电量图标的迷你健康信号胶囊（已不再用于备用球） */
@Suppress("unused")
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

/** 底部中央「主力 AI」核心穹顶（复刻参考图底部 Magic7 RSR [本机]，含切换吸收回弹与平滑过渡） */
@Composable
private fun MainCoreDomeHub(
    settings: SettingsState,
    activeProfile: SavedAiProfile?,
    health: AiProfileHealthUi?,
    isCheckingHealth: Boolean,
    magneticProgress: Float,
    isHoveringCapture: Boolean,
    impactTrigger: Int,
    onBoundsMeasured: (Rect) -> Unit,
    onClick: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraPhaseState = LocalAuroraPhaseState.current
    val auroraInteractionBoost = LocalAuroraInteractionBoost.current
    val reduceMotion = rememberReduceMotion()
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
        animationSpec = if (reduceMotion) tween(0) else spring(dampingRatio = 0.78f, stiffness = 440f),
        label = "mainCoreScale"
    )
    val impactPulse = remember { Animatable(1f) }
    LaunchedEffect(impactTrigger) {
        if (impactTrigger > 0 && !reduceMotion) {
            impactPulse.snapTo(0.92f)
            impactPulse.animateTo(1f, spring(dampingRatio = 0.66f, stiffness = 460f))
        }
    }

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
        // 核心发光图标与标题统一交叉淡入微升（主力切换零硬切）
        AnimatedContent(
            targetState = Triple(settings.providerId, mainTitle, hasKey),
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                } else {
                    (fadeIn(tween(180, easing = TaskBrainMotion.EaseOut)) +
                        slideInVertically(tween(200, easing = TaskBrainMotion.EaseOut)) { it / 6 }) togetherWith
                        (fadeOut(tween(100, easing = TaskBrainMotion.EaseOut)) +
                            slideOutVertically(tween(120, easing = TaskBrainMotion.EaseOut)) { -it / 8 })
                }
            },
            label = "mainCoreSwap"
        ) { (pid, titleText, keyReady) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val s = coreScale * impactPulse.value
                        scaleX = s
                        scaleY = s
                    },
                    contentAlignment = Alignment.Center
                ) {
                    VendorEmblemBadge(
                        providerId = pid,
                        size = 56.dp,
                        isCore = true,
                        highlightCapture = isHoveringCapture
                    )
                }

                // 主标题 + 清透细边玻璃「主力」徽标（极光小圆点代替整块实心紫色块，去廉价 AI 标签感）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, letterSpacing = (-0.2).sp),
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (tokens.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.62f)
                            )
                            .drawBehind {
                                // 仅绘制 0.7dp 极细菲涅尔玻璃边（极光相位只在 draw 阶段读取，零重组）
                                val accent = if (keyReady) {
                                    sampleAuroraHuePalette(auroraPhaseState.value - 0.125f, isDark = tokens.isDark).first
                                } else {
                                    tokens.semanticWarning
                                }
                                drawRoundRect(
                                    brush = Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = if (tokens.isDark) 0.32f else 0.9f),
                                            accent.copy(alpha = 0.32f)
                                        )
                                    ),
                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                    style = Stroke(width = 0.7.dp.toPx())
                                )
                            }
                            .padding(horizontal = 9.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .drawBehind {
                                    val dotColor = if (keyReady) {
                                        sampleAuroraHuePalette(auroraPhaseState.value - 0.125f, isDark = tokens.isDark).first
                                    } else {
                                        tokens.semanticWarning
                                    }
                                    drawCircle(color = dotColor)
                                }
                        )
                        Text(
                            text = if (keyReady) "主力" else "待配置",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, letterSpacing = 0.3.sp),
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary,
                            maxLines = 1
                        )
                    }
                }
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
                        highlightCapture -> tokens.accentBlue.copy(alpha = 0.26f)
                        needsSoftLightBackplate -> Color.White.copy(alpha = 0.09f)
                        isCore && tokens.isDark -> Color.White.copy(alpha = 0.08f)
                        else -> Color.Transparent
                    }
                    if (glowColor != Color.Transparent) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                                center = center,
                                // 柔光扩散半径放大至 0.86 倍，彻底消除原 0.62 倍半径造成的可见灰色圆饼托底
                                radius = this.size.minDimension * 0.86f
                            )
                        )
                    }
                }
            }
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = AiProviderPreset.fromId(providerId).displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.92f)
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
    val auroraPhaseState = LocalAuroraPhaseState.current
    val auroraInteractionBoost = LocalAuroraInteractionBoost.current
    val reduceMotion = rememberReduceMotion()
    val focusManager = LocalFocusManager.current
    val isUsingSuggestedFallback = draftFetchedModels.isEmpty()
    val effectiveModels = remember(draftFetchedModels, draftProviderId, baseUrl, apiKey, selectedModel) {
        if (draftFetchedModels.isNotEmpty()) {
            draftFetchedModels
        } else if (apiKey.isNotBlank() && baseUrl.isNotBlank()) {
            val preset = AiProviderPreset.fromId(draftProviderId)
            (listOf(selectedModel) + preset.suggestedModels)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        } else {
            emptyList()
        }
    }
    var panelExpanded by remember(draftProviderId, draftFetchedModels.isNotEmpty()) {
        mutableStateOf(draftFetchedModels.isNotEmpty())
    }
    var showAllFetchedModels by remember(draftProviderId, draftFetchedModels) { mutableStateOf(false) }
    var modelFilterQuery by remember(draftProviderId, draftFetchedModels) { mutableStateOf("") }

    val rankedModels = remember(
        effectiveModels,
        draftProviderId,
        baseUrl,
        settings.cachedModelInsights,
        draftModelProbeMap
    ) {
        effectiveModels.sortedWith(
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

    val probeStats = remember(effectiveModels, baseUrl, draftModelProbeMap) {
        var ok = 0
        var fail = 0
        var testing = 0
        effectiveModels.forEach { id ->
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

    val togglePanelExpanded = {
        if (panelExpanded) {
            focusManager.clearFocus()
            showAllFetchedModels = false
        }
        panelExpanded = !panelExpanded
    }

    AnimatedVisibility(
        visible = effectiveModels.isNotEmpty(),
        enter = if (reduceMotion) fadeIn(tween(TaskBrainMotion.MICRO_MS))
        else expandVertically(
            animationSpec = tween(durationMillis = 170, easing = TaskBrainMotion.EaseOut),
            expandFrom = Alignment.Top
        ) + fadeIn(tween(130, easing = TaskBrainMotion.EaseOut)),
        exit = if (reduceMotion) fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS))
        else shrinkVertically(
            animationSpec = tween(durationMillis = 135, easing = TaskBrainMotion.EaseOut),
            shrinkTowards = Alignment.Top
        ) + fadeOut(tween(95, easing = TaskBrainMotion.EaseOut))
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

            // 顶部常驻收纳与实测控制条（已配置方案重开后也常驻此条，随时一键测各推荐模型耗时）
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
                            .bounceClick { togglePanelExpanded() },
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isUsingSuggestedFallback) {
                                    "推荐模型测速 (${effectiveModels.size})"
                                } else {
                                    "在线模型 (${effectiveModels.size})"
                                },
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

                    // 顶部一键收起 / 展开整个模型列表（锚定顶部收拢 + 自动折叠 96 项避免卡顿）
                    Surface(
                        modifier = Modifier.bounceClick { togglePanelExpanded() },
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
                            val panelChevronRot by animateFloatAsState(
                                targetValue = if (panelExpanded) 180f else 0f,
                                animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160, easing = TaskBrainMotion.EaseOut),
                                label = "fetchedPanelChevronRot"
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = if (panelExpanded) "收起模型列表" else "展开模型列表",
                                tint = tokens.textSecondary,
                                modifier = Modifier
                                    .size(14.dp)
                                    .graphicsLayer { rotationZ = panelChevronRot }
                            )
                        }
                    }
                }
            }

            // 可收纳的模型列表正文（严格 shrinkTowards = Alignment.Top，消除底抽屉回弹抽搐）
            AnimatedVisibility(
                visible = panelExpanded,
                enter = if (reduceMotion) fadeIn(tween(100))
                else expandVertically(
                    animationSpec = tween(durationMillis = 165, easing = TaskBrainMotion.EaseOut),
                    expandFrom = Alignment.Top
                ) + fadeIn(tween(125, easing = TaskBrainMotion.EaseOut)),
                exit = if (reduceMotion) fadeOut(tween(80))
                else shrinkVertically(
                    animationSpec = tween(durationMillis = 125, easing = TaskBrainMotion.EaseOut),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(tween(90, easing = TaskBrainMotion.EaseOut))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (effectiveModels.size > 5) {
                        ObsidianTextField(
                            value = modelFilterQuery,
                            onValueChange = { modelFilterQuery = it },
                            label = "搜模型或用途（共 ${effectiveModels.size} 个，如 qwen / 识图）",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val cachedCountInFetched = remember(effectiveModels, settings.cachedModelInsights) {
                        effectiveModels.count { it.trim().lowercase(Locale.US) in settings.cachedModelInsights }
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
                                cachedCountInFetched > 0 -> "已本地保存 $cachedCountInFetched/${effectiveModels.size} 条主 AI 解读"
                                else -> "点单卡右侧「测」可单独验证连通与延迟"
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
                            if (hasWorkingMainApi && !isUsingSuggestedFallback) {
                                Surface(
                                    modifier = Modifier.bounceClick(enabled = !isEnrichingModelInsights) {
                                        onEnrichModelsWithMainApi(draftProviderId, effectiveModels)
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
    val auroraPhaseState = LocalAuroraPhaseState.current
    val auroraInteractionBoost = LocalAuroraInteractionBoost.current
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
                        val optionProbe = draftModelProbeMap[draftModelProbeKey(baseUrl, option)]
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
                                        when {
                                            optionProbe?.ok == true -> Text(
                                                text = "✓ ${optionProbe.shortLabel}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                                                color = tokens.semanticGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                            optionProbe?.ok == false -> Text(
                                                text = "✕ ${optionProbe.shortLabel}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = tokens.semanticUrgent,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            else -> Text(
                                                text = insight.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = badgeColor,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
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

        // 折叠方案细节（名称 / Base URL / 顺位调整 / 删除；收起前先清输入框焦点 + Alignment.Top 锚定，消除末帧卡顿）
        val editorFocusManager = LocalFocusManager.current
        val advancedChevronRot by animateFloatAsState(
            targetValue = if (showAdvancedForm) 180f else 0f,
            animationSpec = tween(durationMillis = if (reduceMotion) 0 else 170, easing = TaskBrainMotion.EaseOut),
            label = "advancedFormChevronRot"
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .bounceClick {
                    if (showAdvancedForm) editorFocusManager.clearFocus()
                    showAdvancedForm = !showAdvancedForm
                },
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
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (showAdvancedForm) "收起方案细节" else "展开方案细节",
                    tint = tokens.textSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = advancedChevronRot }
                )
            }
        }

        AnimatedVisibility(
            visible = showAdvancedForm,
            enter = if (reduceMotion) fadeIn(tween(100))
            else expandVertically(
                animationSpec = tween(durationMillis = 175, easing = TaskBrainMotion.EaseOut),
                expandFrom = Alignment.Top
            ) + fadeIn(tween(130, easing = TaskBrainMotion.EaseOut)),
            exit = if (reduceMotion) fadeOut(tween(80))
            else shrinkVertically(
                animationSpec = tween(durationMillis = 135, easing = TaskBrainMotion.EaseOut),
                shrinkTowards = Alignment.Top
            ) + fadeOut(tween(90, easing = TaskBrainMotion.EaseOut))
        ) {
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
