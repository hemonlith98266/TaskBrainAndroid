package com.hemon.taskbrain.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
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
import com.hemon.taskbrain.ui.viewmodel.AiProfileHealthUi
import com.hemon.taskbrain.ui.viewmodel.DraftModelProbeUi
import com.hemon.taskbrain.ui.viewmodel.draftModelProbeKey
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private sealed interface AiEditTarget {
    data object MainCore : AiEditTarget
    data class BackupOrb(val profile: SavedAiProfile, val rank: Int) : AiEditTarget
    data object NewBackup : AiEditTarget
}

/**
 * 全屏沉浸式「AI 模型中心 · 杂志级铭牌 Sheet」（方案 4 原稿 1:1 落地）：
 * - 左上大号瑞士排版标题「AI 模型」+ 方案数与自动切换状态副标题；右上 36dp 玻璃圆钮收口测速 / 全局设置 / 返回
 * - 主视觉区：当前主力大标题直接排在极光上 + 右侧 86×86dp 圆角水晶玻璃铭牌托官方 Logo（点击铭牌编辑主力）
 * - 下方一整块 26dp 圆角半透毛玻璃 Sheet：备用通道按切换顺序编号，点行或「设为」切为主力，长按行编辑该方案
 * - Sheet 底部集成：添加备用模型方案、异常自动切换开关、全局偏好入口（无球体与大穹顶）
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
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
    onSetAiBackupOrder: (List<String>) -> Unit = {},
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
    val auroraInteractionBoost = LocalAuroraInteractionBoost.current
    val reduceMotion = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current
    val isDark = tokens.isDark

    val activeProfile = remember(settings.savedAiProfiles, settings.activeAiProfileId) {
        settings.savedAiProfiles.firstOrNull { it.id == settings.activeAiProfileId }
    }
    val backupProfiles = remember(settings.savedAiProfiles, activeProfile?.id) {
        settings.savedAiProfiles.filter { it.id != activeProfile?.id }
    }
    val hasMainKey = settings.apiKey.isNotBlank()

    // 手动排序状态：拖拽期间列表布局保持原顺序，被拖行跟手、其余行按手指越过的距离连续让位；
    // 所有行的位移都在绘制相位求值（不触发重组、不依赖逐行动画状态），松手时一次性提交新顺序再整体弹簧归零
    val density = LocalDensity.current
    val dividerPx = with(density) { 0.7.dp.toPx() }
    val coroutineScope = rememberCoroutineScope()
    var draggingBackupId by remember { mutableStateOf<String?>(null) }
    var dragSettling by remember { mutableStateOf(false) }
    var localOrderIds by remember { mutableStateOf<List<String>?>(null) }
    var dragOriginIndex by remember { mutableIntStateOf(-1) }
    var dragRawOffsetY by remember { mutableFloatStateOf(0f) }
    var dragLastStep by remember { mutableIntStateOf(0) }
    var dragOldIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var settleRawOffsetY by remember { mutableFloatStateOf(0f) }
    var settleProgress by remember { mutableFloatStateOf(0f) }
    var measuredRowContentH by remember { mutableFloatStateOf(0f) }

    val displayBackups = remember(backupProfiles, localOrderIds) {
        val ids = localOrderIds
        if (ids == null) {
            backupProfiles
        } else {
            val byId = backupProfiles.associateBy { it.id }
            ids.mapNotNull { byId[it] } + backupProfiles.filter { it.id !in ids }
        }
    }

    // 真实顺序追上本地顺序后，把展示顺序交还给 DataStore（未拖完时 localOrderIds 为 null）
    LaunchedEffect(backupProfiles.map { it.id }, draggingBackupId) {
        val local = localOrderIds
        if (draggingBackupId == null && local != null && local == backupProfiles.map { it.id }) {
            localOrderIds = null
        }
    }

    // 某行在「拖拽开始时的顺序」中的位移（px）：被拖行 = 手指位移 raw；上方行被越过后向下让一整行、下方行向上让一整行，
    // 且随手指连续推进（raw 越过半行时该行正好让位一半），因此邻居永远和被拖行贴合同步，不需要逐行 spring
    val oldShiftFor: (Int, Float, Int, Float) -> Float = { oldIdx, raw, origin, step ->
        when {
            oldIdx == origin -> raw
            oldIdx < origin -> (-raw - (origin - 1 - oldIdx) * step).coerceIn(0f, step)
            else -> -(raw - (oldIdx - origin - 1) * step).coerceIn(0f, step)
        }
    }

    // 松手/取消后的统一收尾：所有行按各自残留位移从 1→0 弹簧归零，随后复位全部拖拽状态
    val beginDragSettle: () -> Unit = {
        dragSettling = true
        settleProgress = 0f
        coroutineScope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f)
            ) { value, _ ->
                settleProgress = value
            }
            draggingBackupId = null
            dragSettling = false
            dragOriginIndex = -1
            dragRawOffsetY = 0f
            dragLastStep = 0
            dragOldIds = emptyList()
            settleRawOffsetY = 0f
            settleProgress = 0f
        }
    }

    var editTarget by remember { mutableStateOf<AiEditTarget?>(null) }
    var showGlobalMenuSheet by remember { mutableStateOf(false) }

    // 进场柔和浮现（<240ms，首帧即可交互，绝不阻塞点击）
    val entranceProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion && entranceProgress.value < 1f) {
            entranceProgress.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 420f))
        } else {
            entranceProgress.snapTo(1f)
        }
    }

    // 测速时触发全屏极光同步加速，结束后自动回归慢波（仅在 LaunchedEffect/Dispose 中写共享状态）
    LaunchedEffect(isCheckingAllProfiles) {
        auroraInteractionBoost.value = isCheckingAllProfiles
    }
    DisposableEffect(Unit) {
        onDispose { auroraInteractionBoost.value = false }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .graphicsLayer {
                val ep = entranceProgress.value
                alpha = ep.coerceIn(0f, 1f)
                translationY = (1f - ep) * 14.dp.toPx()
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. 顶部刊头 .s4-top：左大标题+副标题，右三枚 36dp 玻璃圆钮（测速 / 全局设置 / 返回）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AI 模型",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            letterSpacing = (-0.6).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            !hasMainKey -> "轻点右侧铭牌配置主力 AI"
                            settings.autoFailoverEnabled -> "${settings.savedAiProfiles.size} 套方案 · 自动切换已开启"
                            else -> "${settings.savedAiProfiles.size} 套方案 · 自动切换未开启"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, letterSpacing = 0.2.sp),
                        color = tokens.textSecondary.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (settings.savedAiProfiles.isNotEmpty()) {
                        S4GlassCircleButton(
                            icon = S4BoltIcon,
                            contentDescription = "一键测速全部通道",
                            isLoading = isCheckingAllProfiles,
                            onClick = {
                                if (!isCheckingAllProfiles) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCheckAllAiProfilesHealth()
                                }
                            }
                        )
                    }
                    S4GlassCircleButton(
                        icon = Icons.Default.MoreVert,
                        contentDescription = "更多 AI 设置与体检",
                        onClick = { showGlobalMenuSheet = true }
                    )
                    S4GlassCircleButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "返回设置",
                        onClick = onBack
                    )
                }
            }

            // 2. 可滚动主体（备用多时上下轻滑不截断；正常 3 备时与原稿静止构图完全一致）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // .s4-editorial：左 当前主力胶囊 + 32sp 大标题 + 型号·延迟·余额；右 86dp 水晶铭牌 Logo
                AnimatedContent(
                    targetState = activeProfile?.id ?: "empty",
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                        } else {
                            (fadeIn(tween(190, easing = TaskBrainMotion.EaseOut)) +
                                slideInVertically(tween(210, easing = TaskBrainMotion.EaseOut)) { it / 5 }) togetherWith
                                fadeOut(tween(120, easing = TaskBrainMotion.EaseOut))
                        }
                    },
                    label = "s4MainEditorialSwap"
                ) { _ ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.66f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFF10B981).copy(alpha = 0.32f)
                                ),
                                tonalElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    !hasMainKey -> tokens.semanticWarning
                                                    activeProfile != null && profileHealthMap[activeProfile.id]?.ok == false -> tokens.semanticUrgent
                                                    else -> Color(0xFF34D399)
                                                }
                                            )
                                    )
                                    Text(
                                        text = if (hasMainKey) "当前主力" else "待配置主力",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            lineHeight = 13.sp,
                                            letterSpacing = 0.3.sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color(0xFFD1FAE5) else Color(0xFF047857),
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            val mainTitle = remember(activeProfile?.name, settings.providerPreset, hasMainKey) {
                                if (!hasMainKey) {
                                    "未配置 AI"
                                } else {
                                    val raw = activeProfile?.name?.substringBefore(" ·")?.trim()?.ifEmpty { null }
                                        ?: shortPresetTitle(settings.providerPreset)
                                    if (raw.length > 7 && raw.contains(' ')) raw.substringBefore(' ').trim() else raw
                                }
                            }
                            Text(
                                text = mainTitle,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = if (mainTitle.length > 9) 27.sp else 32.sp,
                                    lineHeight = 35.sp,
                                    letterSpacing = (-0.8).sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val modelShort = settings.model.substringAfterLast('/').ifBlank { "点击配置模型" }
                            val activeHealth = activeProfile?.let { profileHealthMap[it.id] }
                            val latencyPart: String? = when {
                                isCheckingAllProfiles && hasMainKey -> "测速中"
                                activeHealth == null -> null
                                activeHealth.ok -> if (activeHealth.latencyMs < 1000L) {
                                    "${activeHealth.latencyMs}ms"
                                } else {
                                    "${"%.1f".format(Locale.US, activeHealth.latencyMs / 1000.0)}s"
                                }
                                else -> "连接异常"
                            }
                            val metaBase = listOfNotNull(modelShort, latencyPart).joinToString(" · ")
                            val balValue = settings.lastKnownBalance ?: activeHealth?.balance
                            val balancePart = balValue?.let {
                                "余额 ${formatBalanceAmount(it, settings.lastKnownBalanceCurrency)}"
                            }
                            S4EditorialMeta(
                                baseText = metaBase,
                                balanceText = balancePart,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isDark) Color(0xFFE2EEFF).copy(alpha = 0.80f) else tokens.textSecondary
                            )
                        }

                        // 右侧水晶玻璃铭牌 .s4-emblem：86x86dp 圆角 24dp 渐变玻璃托 50dp 原版官方 Logo
                        // 整块玻璃用 Canvas 自绘（渐变 + 描边 + 顶高光 + 落影），不套透明 Material Surface：
                        // 真机上「透明 Surface + shadowElevation」会在 Logo 后方多渲染一块 38dp 方形亮斑（图标显示发脏）
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .bounceClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onClearDraftFetchedModels()
                                    editTarget = AiEditTarget.MainCore
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val corner = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                                // 落影（原稿 0 16px 30px rgba(0,0,0,0.26) 的两层轻量近似，向下沉降）
                                drawRoundRect(
                                    color = Color.Black.copy(alpha = 0.14f),
                                    topLeft = Offset(0f, 7.dp.toPx()),
                                    size = Size(w, h),
                                    cornerRadius = corner
                                )
                                drawRoundRect(
                                    color = Color.Black.copy(alpha = 0.14f),
                                    topLeft = Offset(0f, 3.dp.toPx()),
                                    size = Size(w, h),
                                    cornerRadius = corner
                                )
                                // 玻璃主体：145° 白渐变（左上亮 → 右下收）
                                drawRoundRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (isDark) 0.26f else 0.94f),
                                            Color.White.copy(alpha = if (isDark) 0.08f else 0.70f)
                                        ),
                                        start = Offset(0f, 0f),
                                        end = Offset(w, h)
                                    ),
                                    topLeft = Offset.Zero,
                                    size = Size(w, h),
                                    cornerRadius = corner
                                )
                                // 1dp 外描边
                                drawRoundRect(
                                    color = if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.95f),
                                    topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
                                    size = Size(w - 1.dp.toPx(), h - 1.dp.toPx()),
                                    cornerRadius = CornerRadius(23.5.dp.toPx(), 23.5.dp.toPx()),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                // 顶部内侧玻璃受光细线（模拟 inset 顶高光）
                                drawLine(
                                    color = Color.White.copy(alpha = if (isDark) 0.38f else 0.95f),
                                    start = Offset(22.dp.toPx(), 1.dp.toPx()),
                                    end = Offset(w - 22.dp.toPx(), 1.dp.toPx()),
                                    strokeWidth = 1.4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            S4OfficialLogo(providerId = settings.providerId, logoSize = 50.dp)
                        }
                    }
                }

                // 3. 毛玻璃面板 .sheet：备用通道按切换顺序编号 + 设为按钮 + 添加行 + 自动切换开关 + 全局偏好
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = if (isDark) Color(0xFF0E1728).copy(alpha = 0.56f) else Color.White.copy(alpha = 0.76f),
                    border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.9f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                drawLine(
                                    color = Color.White.copy(alpha = if (isDark) 0.12f else 0.85f),
                                    start = Offset(22.dp.toPx(), 0f),
                                    end = Offset(size.width - 22.dp.toPx(), 0f),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                    ) {
                        // .sheet-hd
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "备用通道 · 切换顺序",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.3.sp),
                                fontWeight = FontWeight.Medium,
                                color = if (isDark) Color(0xFFE2EEFF).copy(alpha = 0.62f) else tokens.textSecondary,
                                maxLines = 1
                            )
                            Text(
                                text = if (backupProfiles.isEmpty()) "暂无备用" else "拖动排序 · 长按编辑",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.3.sp),
                                fontWeight = FontWeight.Normal,
                                color = if (isDark) Color(0xFFE2EEFF).copy(alpha = 0.55f) else tokens.textMuted,
                                maxLines = 1
                            )
                        }

                        if (backupProfiles.isEmpty()) {
                            S4SheetDivider()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "还没有备用方案，添加后主力异常可自动接管",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = tokens.textSecondary,
                                    maxLines = 1
                                )
                            }
                        } else {
                            val activeDragId = draggingBackupId
                            displayBackups.forEachIndexed { idx, profile ->
                                key(profile.id) {
                                    val isThisDragged = activeDragId == profile.id
                                    // 位移全部在绘制相位求值：拖拽中被拖行跟手、其余行连续让位（布局顺序不变）；
                                    // 松手提交新顺序后，按「旧位移 − 新布局位移」的残差随 settleProgress 弹簧归零
                                    val offsetYProvider = offsetProvider@{
                                        if (draggingBackupId == null) return@offsetProvider 0f
                                        val step = (measuredRowContentH + dividerPx).coerceAtLeast(1f)
                                        val origin = dragOriginIndex
                                        val oldIdx = dragOldIds.indexOf(profile.id)
                                        if (origin < 0 || oldIdx < 0) return@offsetProvider 0f
                                        if (!dragSettling) {
                                            oldShiftFor(oldIdx, dragRawOffsetY, origin, step)
                                        } else {
                                            (oldShiftFor(oldIdx, settleRawOffsetY, origin, step) - step * (idx - oldIdx)) * (1f - settleProgress)
                                        }
                                    }
                                    val scaleProvider = scaleProvider@{
                                        when {
                                            !isThisDragged -> 1f
                                            dragSettling -> 1f + 0.012f * (1f - settleProgress)
                                            else -> 1.012f
                                        }
                                    }
                                    S4BackupRow(
                                        rank = idx + 1,
                                        profile = profile,
                                        health = profileHealthMap[profile.id],
                                        isCheckingHealth = isCheckingAllProfiles,
                                        isDraggedRow = isThisDragged,
                                        offsetYProvider = offsetYProvider,
                                        scaleProvider = scaleProvider,
                                        onMeasureRowHeight = { hPx -> measuredRowContentH = hPx.toFloat() },
                                        onHandleDragStart = {
                                            // 上一轮落位弹簧没结束时不抢跑，避免两段拖拽状态互相覆盖
                                            if (!dragSettling) {
                                                val order = displayBackups.map { it.id }
                                                val origin = order.indexOf(profile.id).coerceAtLeast(0)
                                                draggingBackupId = profile.id
                                                dragSettling = false
                                                dragOriginIndex = origin
                                                dragOldIds = order
                                                dragRawOffsetY = 0f
                                                dragLastStep = 0
                                                settleRawOffsetY = 0f
                                                settleProgress = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                        onHandleDragDelta = { deltaY ->
                                            if (draggingBackupId == profile.id && !dragSettling) {
                                                val step = (measuredRowContentH + dividerPx).coerceAtLeast(1f)
                                                val origin = dragOriginIndex
                                                val count = dragOldIds.size
                                                val minOffset = -origin * step
                                                val maxOffset = (count - 1 - origin).coerceAtLeast(0) * step
                                                val next = (dragRawOffsetY + deltaY).coerceIn(minOffset, maxOffset)
                                                dragRawOffsetY = next
                                                val stepIndex = (next / step).roundToInt()
                                                if (stepIndex != dragLastStep) {
                                                    dragLastStep = stepIndex
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        },
                                        onHandleDragEnd = {
                                            if (draggingBackupId == profile.id && !dragSettling) {
                                                val step = (measuredRowContentH + dividerPx).coerceAtLeast(1f)
                                                val origin = dragOriginIndex
                                                val raw = dragRawOffsetY
                                                val count = dragOldIds.size
                                                val k = (raw / step).roundToInt().coerceIn(-origin, (count - 1 - origin).coerceAtLeast(0))
                                                if (k != 0) {
                                                    val ids = dragOldIds.toMutableList()
                                                    val moved = ids.removeAt(origin)
                                                    ids.add((origin + k).coerceIn(0, ids.size), moved)
                                                    // 立即用新顺序渲染（同一帧里各行按残差公式无跳变接续）
                                                    localOrderIds = ids
                                                    onSetAiBackupOrder(ids)
                                                }
                                                settleRawOffsetY = raw
                                                beginDragSettle()
                                            }
                                        },
                                        onHandleDragCancel = {
                                            if (draggingBackupId == profile.id && !dragSettling) {
                                                settleRawOffsetY = dragRawOffsetY
                                                beginDragSettle()
                                            }
                                        },
                                        onSetAsMain = {
                                            if (profile.id != activeProfile?.id) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectAiProfile(profile.id)
                                            }
                                        },
                                        onEdit = {
                                            onClearDraftFetchedModels()
                                            editTarget = AiEditTarget.BackupOrb(profile, idx + 1)
                                        }
                                    )
                                }
                            }
                        }

                        if (settings.savedAiProfiles.size < 12) {
                            S4SheetDivider()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounceClick {
                                        onClearDraftFetchedModels()
                                        editTarget = AiEditTarget.NewBackup
                                    }
                                    .padding(horizontal = 18.dp, vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+ 添加备用模型方案",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFF7DD3FC) else tokens.accentBlue,
                                    maxLines = 1
                                )
                            }
                        }

                        // 开关行 .sheet-set-row：异常时自动切换备用（真实绑定 settings.autoFailoverEnabled）
                        S4SheetDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "主通道异常时自动切换",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                fontWeight = FontWeight.Medium,
                                color = tokens.textPrimary,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 21.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(
                                        if (settings.autoFailoverEnabled) Color(0xFF10B981)
                                        else if (isDark) Color.White.copy(alpha = 0.20f) else Color(0xFFCBD5E1)
                                    )
                                    .bounceClick { onSetAutoFailoverEnabled(!settings.autoFailoverEnabled) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(if (settings.autoFailoverEnabled) Alignment.CenterEnd else Alignment.CenterStart)
                                        .padding(2.5.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }

                        // 偏好入口行 .sheet-set-sub：打开真实的全局设置抽屉（阈值/低余额/体检间隔等都在里面）
                        S4SheetDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick { showGlobalMenuSheet = true }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "切换阈值 · 低余额与模型偏好",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = if (isDark) Color(0xFFE2EEFF).copy(alpha = 0.75f) else tokens.textSecondary,
                                maxLines = 1
                            )
                            Text(
                                text = "设置 ›",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isDark) Color.White.copy(alpha = 0.92f) else tokens.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .navigationBarsPadding()
                )
            }
        }

        // 方案编辑抽屉（点击右侧铭牌编辑主力、长按备用行编辑备用、点击添加新建备用）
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

        // 右上角「⋮」或 Sheet 底部偏好行：全局设置与一键体检抽屉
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
 * 主力信息行「型号 · 延迟 · 余额」：
 * - 原稿单行放得下 → 保持单行「deepseek-flash · 595ms · 余额 ¥12.50」；
 * - 屏幕窄或系统字号调大放不下 → 把「余额」完整挪到第二行，绝不把余额截成「余…」。
 */
@OptIn(ExperimentalTextApi::class)
@Composable
private fun S4EditorialMeta(
    baseText: String,
    balanceText: String?,
    style: TextStyle,
    color: Color
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val balance = balanceText?.takeIf { it.isNotBlank() }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val oneLine = if (balance == null) baseText else "$baseText · $balance"
        val maxWidthPx = with(density) { maxWidth.roundToPx() }
        val fitsOneLine = remember(oneLine, maxWidthPx, style, density) {
            if (maxWidthPx <= 0) {
                true
            } else {
                val measured = measurer.measure(
                    text = AnnotatedString(oneLine),
                    style = style,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = maxWidthPx)
                )
                !measured.isLineEllipsized(0)
            }
        }
        if (fitsOneLine || balance == null) {
            Text(
                text = oneLine,
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = baseText,
                    style = style,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = balance,
                    style = style,
                    color = color,
                    maxLines = 1
                )
            }
        }
    }
}

/** 余额金额格式化：人民币显示「¥12.50」对齐原稿，其它币种按代码后缀展示（如「12.50 USD」） */
private fun formatBalanceAmount(value: Double, currency: String): String {
    val num = "%.2f".format(Locale.US, value)
    val code = currency.trim().uppercase(Locale.US)
    return when (code) {
        "CNY", "RMB", "¥", "元" -> "¥$num"
        "USD", "$" -> "\$$num"
        "EUR", "€" -> "€$num"
        "GBP", "£" -> "£$num"
        "" -> num
        else -> "$num $code"
    }
}

/** 测速按钮的闪电折线图标：与原稿 iconBolt 完全一致（M3 12h4l2.5-7 5 14 2.5-7H21，1.8 圆头描边），不用 Material NetworkCheck 的奇怪「7」字面 */
private val S4BoltIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "S4Bolt",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 12f)
            horizontalLineTo(7f)
            lineTo(9.5f, 5f)
            lineTo(14.5f, 19f)
            lineTo(17f, 12f)
            horizontalLineTo(21f)
        }
    }.build()
}

/** 方案 4 顶部 36dp 圆形玻璃按钮（对应原稿 .gcircle：36x36dp、白 0.09 底、白 0.16 细边） */
@Composable
private fun S4GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    val tokens = LocalTaskBrainTokens.current
    val isDark = tokens.isDark
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.72f))
            .bounceClick(enabled = !isLoading, onClick = onClick)
            .drawBehind {
                drawCircle(
                    color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.06f),
                    radius = (size.minDimension - 1.dp.toPx()) / 2f,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.8.dp.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 1.6.dp,
                color = tokens.accentBlue
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isDark) Color.White.copy(alpha = 0.88f) else tokens.textPrimary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

/** 方案 4 干净原版 Logo（不带圆底托、不缩小边距，按原稿精确尺寸直接展示官方 PNG） */
@Composable
private fun S4OfficialLogo(
    providerId: String,
    logoSize: androidx.compose.ui.unit.Dp
) {
    val tokens = LocalTaskBrainTokens.current
    val logoRes = remember(providerId, tokens.isDark) {
        vendorOfficialLogoRes(providerId = providerId, isDark = tokens.isDark)
    }
    if (logoRes != null) {
        Box(modifier = Modifier.size(logoSize), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = AiProviderPreset.fromId(providerId).displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        VendorEmblemBadge(providerId = providerId, size = logoSize, isCore = false)
    }
}

@Composable
private fun S4SheetDivider() {
    val isDark = LocalTaskBrainTokens.current.isDark
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.7.dp)
            .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
    )
}

/** 方案 4 备用通道行 .srow：序号（切换顺位）+ 38dp Logo 方托 + 名称/型号 + 延迟 + 「设为」胶囊 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun S4BackupRow(
    rank: Int,
    profile: SavedAiProfile,
    health: AiProfileHealthUi?,
    isCheckingHealth: Boolean,
    onSetAsMain: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    isDraggedRow: Boolean = false,
    offsetYProvider: () -> Float = { 0f },
    scaleProvider: () -> Float = { 1f },
    onMeasureRowHeight: (Int) -> Unit = {},
    onHandleDragStart: () -> Unit = {},
    onHandleDragDelta: (Float) -> Unit = {},
    onHandleDragEnd: () -> Unit = {},
    onHandleDragCancel: () -> Unit = {}
) {
    val tokens = LocalTaskBrainTokens.current
    val isDark = tokens.isDark
    val orbTitle = remember(profile.name, profile.providerId) {
        val clean = profile.name.substringBefore(" ·").trim()
        val compact = if (clean.length > 7 && clean.contains(' ')) clean.substringBefore(' ').trim() else clean
        compact.ifEmpty { shortPresetTitle(AiProviderPreset.fromId(profile.providerId)) }
    }
    val modelShort = remember(profile.model) {
        profile.model.substringAfterLast('/').ifBlank { "未设模型" }
    }

    // 外层只负责整行（含分隔线）的纵向位移与层级；位移在绘制相位读取，拖拽过程不触发任何重组
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDraggedRow) 2f else 0f)
            .graphicsLayer { translationY = offsetYProvider() }
    ) {
    S4SheetDivider()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (isDraggedRow) {
                    // 被拖起的行轻微放大 1.2%，配合浮动圆角卡片与落影，明确“从列表里拿起来了”；落位后随进度收回
                    val s = scaleProvider()
                    scaleX = s
                    scaleY = s
                }
            }
            .onSizeChanged { sz -> if (!isDraggedRow) onMeasureRowHeight(sz.height) }
            .drawBehind {
                if (!isDraggedRow) return@drawBehind
                // 浮动卡：内缩 6dp 的圆角玻璃卡 + 双层落影；整行高度不变（不影响步进测量），卡面不透明（不透出下方文字）
                val insetX = 6.dp.toPx()
                val top = 2.dp.toPx()
                val bottom = size.height - 2.dp.toPx()
                val cardW = size.width - insetX * 2f
                val cardH = (bottom - top).coerceAtLeast(1f)
                val radius = 16.dp.toPx()
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (isDark) 0.20f else 0.10f),
                    topLeft = Offset(insetX, top + 5.dp.toPx()),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(radius, radius)
                )
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (isDark) 0.16f else 0.08f),
                    topLeft = Offset(insetX, top + 2.5.dp.toPx()),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(radius, radius)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = if (isDark) listOf(Color(0xFF263C5E), Color(0xFF1A2B46))
                        else listOf(Color(0xFFFFFFFF), Color(0xFFF2F6FC)),
                        startY = top,
                        endY = bottom
                    ),
                    topLeft = Offset(insetX, top),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(radius, radius)
                )
                drawRoundRect(
                    color = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.06f),
                    topLeft = Offset(insetX + 0.5.dp.toPx(), top + 0.5.dp.toPx()),
                    size = Size(cardW - 1.dp.toPx(), cardH - 1.dp.toPx()),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawLine(
                    color = Color.White.copy(alpha = if (isDark) 0.20f else 0.90f),
                    start = Offset(insetX + radius, top + 1.dp.toPx()),
                    end = Offset(insetX + cardW - radius, top + 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            .combinedClickable(
                onClick = onSetAsMain,
                onLongClick = onEdit
            )
            .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "$rank",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color.White.copy(alpha = 0.42f) else tokens.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(14.dp)
        )

        Surface(
            shape = RoundedCornerShape(11.dp),
            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.92f),
            border = BorderStroke(0.8.dp, if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.05f)),
            tonalElevation = 0.dp,
            modifier = Modifier.size(38.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                S4OfficialLogo(providerId = profile.providerId, logoSize = 25.dp)
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            // 第一行：名称（可让位省略）+ 延迟 + 「设为」；第二行：型号独占整列宽度，长型号不再被挤成「nemotron-…」
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = orbTitle,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp,
                        letterSpacing = 0.1.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val latText = when {
                    isCheckingHealth -> "测速中"
                    health == null -> "未测"
                    !health.ok -> "异常"
                    health.latencyMs < 1000L -> "${health.latencyMs}ms"
                    else -> "${"%.1f".format(Locale.US, health.latencyMs / 1000.0)}s"
                }
                Text(
                    text = latText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Medium,
                    color = when {
                        isCheckingHealth -> tokens.accentBlue
                        health == null -> if (isDark) Color.White.copy(alpha = 0.45f) else tokens.textMuted
                        !health.ok -> tokens.semanticUrgent
                        else -> if (isDark) Color(0xFFA7F3D0) else Color(0xFF059669)
                    },
                    maxLines = 1
                )

                Surface(
                    modifier = Modifier.bounceClick(onClick = onSetAsMain),
                    shape = RoundedCornerShape(999.dp),
                    color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.95f),
                    border = BorderStroke(0.8.dp, if (isDark) Color.White.copy(alpha = 0.14f) else tokens.rimBorderStrong),
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = "设为",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color.White.copy(alpha = 0.88f) else tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = modelShort,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                ),
                fontWeight = FontWeight.Normal,
                color = if (isDark) Color(0xFFE2EEFF).copy(alpha = 0.62f) else tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 手动排序拖拽手柄：独立吞下手势，不影响整行点击换主力与长按编辑，也不与纵向滚屏抢手势
        Box(
            modifier = Modifier
                .size(width = 26.dp, height = 32.dp)
                .pointerInput(profile.id) {
                    detectDragGestures(
                        onDragStart = { onHandleDragStart() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onHandleDragDelta(dragAmount.y)
                        },
                        onDragEnd = { onHandleDragEnd() },
                        onDragCancel = { onHandleDragCancel() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val gripColor = if (isDraggedRow) tokens.accentBlue
            else if (isDark) Color.White.copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.28f)
            Canvas(modifier = Modifier.size(width = 12.dp, height = 18.dp)) {
                val r = 1.4.dp.toPx()
                val xs = listOf(size.width * 0.24f, size.width * 0.76f)
                val ys = listOf(size.height * 0.2f, size.height * 0.5f, size.height * 0.8f)
                for (y in ys) {
                    for (x in xs) {
                        drawCircle(color = gripColor, radius = r, center = Offset(x, y))
                    }
                }
            }
        }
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
                                text = "切换顺序（第 ${curIdx + 1}/${settings.savedAiProfiles.size} 位）",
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
