package com.hemon.taskbrain.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import com.hemon.taskbrain.ui.theme.LocalAuroraAccentState
import com.hemon.taskbrain.ui.theme.sampleAuroraHuePalette
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.data.settings.TodayLeftSwipeAction
import com.hemon.taskbrain.ui.components.AuroraReactiveIcon
import com.hemon.taskbrain.ui.components.CustomizableTaskTicketCard
import com.hemon.taskbrain.ui.components.LocalAuroraCardFocusBoost
import com.hemon.taskbrain.ui.components.LocalAuroraInteractionBoost
import com.hemon.taskbrain.ui.components.MetallicSpotlightTaskCard
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianDateTimeDropdownField
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianInWindowBottomSheet
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.TopViewSegmentedSwitcher
import com.hemon.taskbrain.ui.components.auroraSquircleTileSurface
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.components.liquidGlassSurface
import com.hemon.taskbrain.ui.components.rememberReduceMotion
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.viewmodel.AiReorderFeedbackUi
import com.hemon.taskbrain.ui.viewmodel.CalendarIndex
import com.hemon.taskbrain.ui.viewmodel.FocusTab
import com.hemon.taskbrain.ui.viewmodel.TaskSortMode
import com.hemon.taskbrain.ui.viewmodel.TopSection
import com.hemon.taskbrain.data.settings.TagCeramicPalette
import com.hemon.taskbrain.data.settings.TagColorSpectrum
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 界面 1：Apple 艺术品级极简备忘录首页
 * - 固定顶栏：轻量水滴分段（清单 / 日历）+ 2 枚 5 层菲涅尔水晶圆钮（搜索 / 设置），彻底无硬框
 * - 开放式杂志大标题与大数字直接呼吸在氛围光晕中 + 实体电影票锯齿进度条
 * - 无框横向清爽筛选文字流 + 真物理锯齿实体票据列表（右滑撕票完成、轻点原地弹簧展开自定义 3 槽位）
 * - 固定底栏：唯一常驻 5 层菲涅尔液态水晶「打字 / 语音 / 发图 / AI 发送」极速输入岛
 */
@Composable
fun FocusScreen(
    allTasks: List<TaskWithSubSteps>,
    settings: SettingsState,
    systemTimezoneId: String = java.time.ZoneId.systemDefault().id,
    topSection: TopSection,
    selectedTab: FocusTab,
    sortMode: TaskSortMode,
    selectedTag: String?,
    searchActive: Boolean,
    searchQuery: String,
    pickTimeTarget: TaskWithSubSteps?,
    isAiReordering: Boolean = false,
    onAiReorder: (List<Long>, String) -> Unit = { _, _ -> },
    onCancelAiReorder: () -> Unit = {},
    aiReorderFeedback: AiReorderFeedbackUi? = null,
    onUndoAiReorder: () -> Unit = {},
    onDismissAiReorderFeedback: () -> Unit = {},
    onSelectTopSection: (TopSection) -> Unit,
    onSelectTab: (FocusTab) -> Unit,
    onToggleSort: () -> Unit,
    onSelectTag: (String?) -> Unit,
    calendarIndex: CalendarIndex,
    legacyTags: List<String>,
    onAddCustomTag: (String) -> Unit,
    onRemoveCustomTag: (String) -> Unit,
    onUpdateTagColorConfig: (String, Boolean, TagCeramicPalette, Long?) -> Unit = { _, _, _, _ -> },
    onRandomizeTagColor: (String) -> Unit = {},
    onToggleHoliday: (String) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onOpenRescueMode: () -> Unit,
    onMarkDone: (Long) -> Unit,
    onMarkTasksDone: (Collection<Long>) -> Unit = { ids -> ids.forEach(onMarkDone) },
    onExecuteCustomAction: (TaskWithSubSteps, CardQuickAction) -> Unit,
    onTodayLeftSwipe: (TaskWithSubSteps, TodayLeftSwipeAction) -> Unit = { _, _ -> },
    onToggleSubStep: (SubStepEntity) -> Unit,
    onActivateTempFocus: (Long, Int?) -> Unit,
    onClearTempFocus: () -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onDeleteTasks: (Collection<Long>) -> Unit,
    onArchiveAllDone: () -> Unit,
    onClearDoneAndArchived: () -> Unit,
    onClearArchived: () -> Unit,
    onArchiveOverdueLowPriority: () -> Unit,
    onCreateManualTask: (String, String, String, Int, String, String, String, String, Boolean) -> Unit,
    onDismissPickTime: () -> Unit,
    onApplyPickedTime: (Long, String) -> Unit,
    onReorderTask: (Long, Long?, Long?) -> Unit,
    onMergeTasksIntoProject: (List<Long>, String, Long) -> Unit = { _, _, _ -> },
    onSplitProjectTask: (Long) -> Unit = {},
    bottomCaptureBar: @Composable () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var liveNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                liveNowMillis = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(settings.tempFocusTaskId, settings.tempFocusUntilMillis) {
        liveNowMillis = System.currentTimeMillis()
        while (true) {
            val isTempFocusRunning = settings.tempFocusTaskId != null && settings.tempFocusUntilMillis > liveNowMillis
            delay(if (isTempFocusRunning) 15_000L else 60_000L)
            liveNowMillis = System.currentTimeMillis()
        }
    }
    val now = liveNowMillis
    val todayDate = remember(settings.timezone, systemTimezoneId, now) { TimeUtils.toLocalDate(now, settings.timezone) }
    val endOfToday = remember(settings.timezone, systemTimezoneId, todayDate) {
        TimeUtils.endOfTodayMillis(settings.timezone, now)
    }

    val allTodo = remember(allTasks) { allTasks.filter { it.task.status == TaskStatus.TODO } }
    val archivedOnly = remember(allTasks) {
        allTasks
            .filter { it.task.status == TaskStatus.ARCHIVED }
            .sortedByDescending { it.task.completedAtMillis ?: it.task.updatedAtMillis }
    }
    val overdueCount = remember(allTodo, now) { allTodo.count { it.task.remindAtMillis < now } }
    val overdueLowPriorityCount = remember(allTodo, now) {
        allTodo.count { it.task.remindAtMillis < now && it.task.weight < 70 }
    }
    val showRescueCapsule = allTodo.size >= 5 || overdueCount >= 2

    val dateSubtitle = remember(settings.timezone, systemTimezoneId, todayDate) {
        val zone = TimeUtils.safeZoneId(settings.timezone)
        Instant.ofEpochMilli(now).atZone(zone)
            .format(DateTimeFormatter.ofPattern("EEEE · M月d日", Locale.CHINA))
    }

    var visibleMonth by remember { mutableStateOf(YearMonth.from(todayDate)) }
    var selectedDate by remember { mutableStateOf(todayDate) }
    var focusedTaskId by remember { mutableStateOf<Long?>(null) }
    val auroraCardFocusBoost = LocalAuroraCardFocusBoost.current
    DisposableEffect(focusedTaskId) {
        auroraCardFocusBoost.value = focusedTaskId != null
        onDispose { auroraCardFocusBoost.value = false }
    }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedTaskIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showMergeProjectSheet by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showClearDoneConfirm by remember { mutableStateOf(false) }
    var showArchiveVault by remember { mutableStateOf(false) }

    // 日历视图在首屏列表稳定后空闲预热一次，之后常驻保活：切换零冷挂载
    var calendarPreloaded by remember { mutableStateOf(topSection == TopSection.CALENDAR) }
    LaunchedEffect(Unit) {
        if (!calendarPreloaded) {
            delay(180)
            calendarPreloaded = true
        }
    }
    LaunchedEffect(topSection) {
        if (topSection == TopSection.CALENDAR && !calendarPreloaded) {
            calendarPreloaded = true
        }
    }

    // 返回键分层拦截：日历视图先退回清单视图，不直接退出应用；搜索/多选态优先收起
    BackHandler(enabled = topSection == TopSection.CALENDAR) {
        onSelectTopSection(TopSection.LIST)
    }
    BackHandler(enabled = searchActive) {
        onToggleSearch(false)
    }
    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedTaskIds = emptySet()
    }

    // 多选全选用集合仅在多选态计算，与列表筛选口径严格一致（含子步骤关键词与此刻专注卡）
    val currentVisibleIds = remember(
        allTasks,
        selectedTab,
        selectedTag,
        searchQuery,
        endOfToday,
        isSelectionMode,
        settings.tempFocusTaskId,
        settings.tempFocusUntilMillis,
        now
    ) {
        if (!isSelectionMode) {
            emptySet()
        } else {
            val q = searchQuery.trim().lowercase()
            val selectedTagLower = selectedTag?.trim()?.lowercase()
            val base = allTasks.filter { item ->
                val t = item.task
                val tagOk = selectedTagLower == null || selectedTagLower in t.lowercaseTagSet
                val queryOk = q.isEmpty() ||
                    t.title.lowercase().contains(q) ||
                    t.nextAction.lowercase().contains(q) ||
                    t.notes.lowercase().contains(q) ||
                    t.tags.lowercase().contains(q) ||
                    item.subSteps.any { it.content.lowercase().contains(q) }
                tagOk && queryOk
            }
            val activeFocusId = settings.tempFocusTaskId?.takeIf { settings.hasActiveTempFocus(now) }
            when (selectedTab) {
                FocusTab.TODAY_AND_OVERDUE -> base.filter {
                    it.task.status == TaskStatus.TODO && (it.task.remindAtMillis < endOfToday || it.task.id == activeFocusId)
                }
                FocusTab.ALL_TODO -> base.filter { it.task.status == TaskStatus.TODO }
                FocusTab.DONE_AND_ARCHIVED -> base.filter { it.task.status == TaskStatus.DONE }
            }.map { it.task.id }.toSet()
        }
    }

    // 切离清单视图或切换 Tab 时自动退出多选，防止多选条滞留日历页或跨 Tab 误删
    LaunchedEffect(topSection, selectedTab) {
        if (isSelectionMode && (topSection != TopSection.LIST || selectedTaskIds.isNotEmpty())) {
            if (topSection != TopSection.LIST) {
                isSelectionMode = false
                selectedTaskIds = emptySet()
            } else {
                selectedTaskIds = emptySet()
            }
        }
    }
    // 筛选/搜索收窄时同步剔除已不可见的勾选 ID，杜绝误操作隐藏项
    LaunchedEffect(currentVisibleIds, isSelectionMode) {
        if (isSelectionMode) {
            val pruned = selectedTaskIds.intersect(currentVisibleIds)
            if (pruned.size != selectedTaskIds.size) {
                selectedTaskIds = pruned
            }
        }
    }

    fun toggleSelectTask(id: Long) {
        selectedTaskIds = if (id in selectedTaskIds) selectedTaskIds - id else selectedTaskIds + id
    }

    fun enterMultiSelect(initialId: Long? = null) {
        focusedTaskId = null
        isSelectionMode = true
        selectedTaskIds = if (initialId != null) setOf(initialId) else emptySet()
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // 切换视图、筛选、搜索或任务消失时自动退出聚焦并收起键盘
    LaunchedEffect(topSection, selectedTab, selectedTag, searchActive, selectedDate) {
        focusedTaskId = null
        if (!searchActive) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }
    LaunchedEffect(allTasks) {
        if (focusedTaskId != null && allTasks.none { it.task.id == focusedTaskId }) {
            focusedTaskId = null
        }
    }

    // 全局唯一极光背景由 MainActivity 最外层 TaskBrainCanvas 承接，首页透明叠加零双倍过绘
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clearFocusOnTapOutside()
                .statusBarsPadding()
        ) {
            // 1. 一体化杂志氛围头部：左上大标题+日期，右上两枚水晶圆钮+精巧「清单/日历」胶囊（支持左右滑动切换 今日/全部/已完）
            val headerView = LocalView.current
            val headerDensity = LocalDensity.current
            val headerSwipeThresholdPx = remember(headerDensity) { with(headerDensity) { 52.dp.toPx() } }
            val reduceMotion = rememberReduceMotion()
            var headerSwipeAccum by remember { mutableFloatStateOf(0f) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (topSection == TopSection.LIST && !isSelectionMode) {
                            Modifier.pointerInput(selectedTab, headerSwipeThresholdPx) {
                                detectHorizontalDragGestures(
                                    onDragStart = { headerSwipeAccum = 0f },
                                    onHorizontalDrag = { _, dragAmount -> headerSwipeAccum += dragAmount },
                                    onDragEnd = {
                                        val tabs = FocusTab.entries
                                        val curIdx = selectedTab.ordinal
                                        if (headerSwipeAccum <= -headerSwipeThresholdPx && curIdx < tabs.lastIndex) {
                                            headerView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            focusedTaskId = null
                                            onSelectTab(tabs[curIdx + 1])
                                        } else if (headerSwipeAccum >= headerSwipeThresholdPx && curIdx > 0) {
                                            headerView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            focusedTaskId = null
                                            onSelectTab(tabs[curIdx - 1])
                                        }
                                        headerSwipeAccum = 0f
                                    },
                                    onDragCancel = { headerSwipeAccum = 0f }
                                )
                            }
                        } else Modifier
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        focusedTaskId = null
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                    .padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val headerTitleKey = if (topSection == TopSection.CALENDAR) 3 else selectedTab.ordinal
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AnimatedContent(
                        targetState = headerTitleKey,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)) togetherWith
                                    fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                            } else {
                                val dir = if (targetState > initialState) 1 else -1
                                (fadeIn(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut)) +
                                    slideInHorizontally(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut)) { it * dir / 6 }) togetherWith
                                    (fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)) +
                                        slideOutHorizontally(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)) { -it * dir / 6 })
                            }
                        },
                        label = "headerTitleSwitch"
                    ) { key ->
                        val titleText = when (key) {
                            3 -> "日历"
                            0 -> "今天"
                            1 -> "全部"
                            else -> "已完成"
                        }
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.headlineLarge,
                            color = tokens.textPrimary
                        )
                    }
                    Text(
                        text = dateSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (topSection == TopSection.LIST) {
                            ObsidianGlassCircleButton(
                                icon = Icons.Default.Checklist,
                                contentDescription = if (isSelectionMode) "退出多选" else "批量多选",
                                tint = if (isSelectionMode) tokens.accentBlue else null,
                                auroraPhaseOffset = -0.15f,
                                onClick = {
                                    if (isSelectionMode) {
                                        isSelectionMode = false
                                        selectedTaskIds = emptySet()
                                    } else {
                                        enterMultiSelect(null)
                                    }
                                }
                            )
                        }
                        ObsidianGlassCircleButton(
                            icon = if (searchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "搜索",
                            tint = if (searchActive) tokens.accentBlue else null,
                            auroraPhaseOffset = -0.18f,
                            onClick = { onToggleSearch(!searchActive) }
                        )
                        ObsidianGlassCircleButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = "设置",
                            auroraPhaseOffset = -0.21f,
                            onClick = onOpenSettings
                        )
                    }
                    TopViewSegmentedSwitcher(
                        labels = TopSection.entries.map { it.label },
                        selectedIndex = topSection.ordinal,
                        onSelect = { idx -> onSelectTopSection(TopSection.entries[idx]) },
                        modifier = Modifier.width(126.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = searchActive,
                enter = if (reduceMotion) {
                    fadeIn(tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut))
                } else {
                    expandVertically(
                        animationSpec = tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut),
                        expandFrom = Alignment.Top
                    ) + fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                } else {
                    shrinkVertically(
                        animationSpec = tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(tween(90, easing = TaskBrainMotion.EaseOut))
                }
            ) {
                ObsidianTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = "搜标题、动作、备注、子步骤或 #标签...",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // 2. 滚动内容舞台：清单与日历常驻保活 + 纯 GPU 层交叉淡入/微位移，切换不再销毁或冷挂载整棵列表树
            val calendarFractionState = updateTransition(
                targetState = topSection,
                label = "topSectionStageTransition"
            ).animateFloat(
                transitionSpec = {
                    tween(
                        durationMillis = if (reduceMotion) 100 else TaskBrainMotion.TAB_ENTER_MS,
                        easing = TaskBrainMotion.EaseOut
                    )
                },
                label = "calendarSectionFraction"
            ) { section -> if (section == TopSection.CALENDAR) 1f else 0f }
            val stageSlidePx = if (reduceMotion) 0f else with(LocalDensity.current) { 20.dp.toPx() }

            Box(modifier = Modifier.weight(1f)) {
                if (calendarPreloaded) {
                    val calActive = topSection == TopSection.CALENDAR
                    CalendarSectionContent(
                        calendarIndex = calendarIndex,
                        settings = settings,
                        nowMillis = now,
                        todayDate = todayDate,
                        visibleMonth = visibleMonth,
                        selectedDate = selectedDate,
                        focusedTaskId = focusedTaskId,
                        isActive = calActive,
                        onToggleHoliday = onToggleHoliday,
                        onToggleFocus = { id ->
                            if (calActive) focusedTaskId = if (focusedTaskId == id) null else id
                        },
                        onChangeMonth = { visibleMonth = it },
                        onSelectDate = {
                            selectedDate = it
                            visibleMonth = YearMonth.from(it)
                        },
                        onOpenTaskDetail = onOpenTaskDetail,
                        onMarkDone = { id ->
                            if (focusedTaskId == id) focusedTaskId = null
                            onMarkDone(id)
                        },
                        onExecuteCustomAction = onExecuteCustomAction,
                        onToggleSubStep = onToggleSubStep,
                        onActivateTempFocus = { id, mins ->
                            focusedTaskId = null
                            onActivateTempFocus(id, mins)
                        },
                        onClearTempFocus = onClearTempFocus,
                        onReopenTask = onReopenTask,
                        onDeleteTask = { id ->
                            if (focusedTaskId == id) focusedTaskId = null
                            onDeleteTask(id)
                        },
                        modifier = remember(calActive, stageSlidePx, reduceMotion) {
                            Modifier
                                .zIndex(if (calActive) 1f else 0f)
                                .graphicsLayer {
                                    val p = calendarFractionState.value
                                    val shapedAlpha = if (calActive) {
                                        if (reduceMotion) ((p - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                        else ((p - 0.22f) / 0.78f).coerceIn(0f, 1f)
                                    } else {
                                        if (reduceMotion) (p * 1.5f - 0.5f).coerceIn(0f, 1f)
                                        else (p * 1.6f - 0.6f).coerceIn(0f, 1f)
                                    }
                                    alpha = shapedAlpha
                                    translationX = (1f - p) * stageSlidePx
                                }
                                .drawWithContent {
                                    val p = calendarFractionState.value
                                    val visibleAlpha = if (calActive) p else (p * 1.6f - 0.6f)
                                    if (visibleAlpha > 0.001f) drawContent()
                                }
                                .blockInactiveSection(!calActive)
                                .then(if (calActive) Modifier else Modifier.clearAndSetSemantics {})
                        }
                    )
                }

                val listActive = topSection == TopSection.LIST
                ListSectionContent(
                    allTasks = allTasks,
                    allTodo = allTodo,
                    showRescueCapsule = showRescueCapsule,
                    settings = settings,
                    endOfToday = endOfToday,
                    selectedTab = selectedTab,
                    sortMode = sortMode,
                    selectedTag = selectedTag,
                    searchQuery = searchQuery,
                    nowMillis = now,
                    focusedTaskId = focusedTaskId,
                    isSelectionMode = isSelectionMode,
                    selectedTaskIds = selectedTaskIds,
                    onToggleSelectTask = ::toggleSelectTask,
                    onEnterMultiSelect = ::enterMultiSelect,
                    onExitMultiSelect = {
                        isSelectionMode = false
                        selectedTaskIds = emptySet()
                    },
                    archivedCount = archivedOnly.size,
                    onOpenArchiveVault = { showArchiveVault = true },
                    onArchiveAllDone = onArchiveAllDone,
                    onOpenClearDoneConfirm = { showClearDoneConfirm = true },
                    onToggleFocus = { id ->
                        if (listActive) focusedTaskId = if (focusedTaskId == id) null else id
                    },
                    onClearFocus = { focusedTaskId = null },
                    onSelectTab = onSelectTab,
                    onToggleSort = onToggleSort,
                    isAiReordering = isAiReordering,
                    onAiReorder = onAiReorder,
                    onCancelAiReorder = onCancelAiReorder,
                    aiReorderFeedback = aiReorderFeedback,
                    onUndoAiReorder = onUndoAiReorder,
                    onDismissAiReorderFeedback = onDismissAiReorderFeedback,
                    overdueLowPriorityCount = overdueLowPriorityCount,
                    onOpenArchiveOverdue = {
                        if (overdueLowPriorityCount > 0) {
                            showArchiveConfirm = true
                        } else {
                            onArchiveOverdueLowPriority()
                        }
                    },
                    onOpenTagSheet = { showTagSheet = true },
                    onOpenRescueMode = onOpenRescueMode,
                    onOpenManualAdd = { showManualDialog = true },
                    onOpenTaskDetail = onOpenTaskDetail,
                    onMarkDone = { id ->
                        if (focusedTaskId == id) focusedTaskId = null
                        onMarkDone(id)
                    },
                    onExecuteCustomAction = onExecuteCustomAction,
                    onTodayLeftSwipe = onTodayLeftSwipe,
                    onToggleSubStep = onToggleSubStep,
                    onActivateTempFocus = { id, mins ->
                        focusedTaskId = null
                        onActivateTempFocus(id, mins)
                    },
                    onClearTempFocus = onClearTempFocus,
                    onReopenTask = onReopenTask,
                    onDeleteTask = { id ->
                        if (focusedTaskId == id) focusedTaskId = null
                        onDeleteTask(id)
                    },
                    onReorderTask = onReorderTask,
                    onSplitProjectTask = onSplitProjectTask,
                    modifier = remember(listActive, stageSlidePx, reduceMotion) {
                        Modifier
                            .zIndex(if (listActive) 1f else 0f)
                            .graphicsLayer {
                                val p = calendarFractionState.value
                                val listP = 1f - p
                                val shapedAlpha = if (listActive) {
                                    if (reduceMotion) ((listP - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                    else ((listP - 0.22f) / 0.78f).coerceIn(0f, 1f)
                                } else {
                                    if (reduceMotion) (listP * 1.5f - 0.5f).coerceIn(0f, 1f)
                                    else (listP * 1.6f - 0.6f).coerceIn(0f, 1f)
                                }
                                alpha = shapedAlpha
                                translationX = -p * stageSlidePx
                            }
                            .drawWithContent {
                                val listP = 1f - calendarFractionState.value
                                val visibleAlpha = if (listActive) listP else (listP * 1.6f - 0.6f)
                                if (visibleAlpha > 0.001f) drawContent()
                            }
                            .blockInactiveSection(!listActive)
                            .then(if (listActive) Modifier else Modifier.clearAndSetSemantics {})
                    }
                )
            }

            // 3. 多选模式下切换为两行紧凑液态水晶批量操作条（杜绝单行挤压竖排折行）
            if (isSelectionMode) {
                val allSelected = currentVisibleIds.isNotEmpty() && selectedTaskIds.containsAll(currentVisibleIds)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .liquidGlassSurface(cornerRadius = 24.dp, tokens = tokens, elevation = 14.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 上行：单行状态提示 + 全选 / 取消
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "已选 ${selectedTaskIds.size} 项",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (selectedTab != FocusTab.DONE_AND_ARCHIVED) {
                                Text(
                                    text = if (sortMode == TaskSortMode.WEIGHT_DESC) {
                                        "· 拖动右侧 ≡ 排序"
                                    } else {
                                        "· 切回「按权重」可拖拽排序"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .bounceClick {
                                        selectedTaskIds = if (allSelected) emptySet() else currentVisibleIds
                                    }
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.surfaceSubtle)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (allSelected) "全不选" else "全选",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .bounceClick {
                                        isSelectionMode = false
                                        selectedTaskIds = emptySet()
                                    }
                                    .clip(RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "取消",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // 下行：清透玻璃质感三主操作胶囊（合并项目 / 完成 / 删除，低饱和底色 + 彩色文字层级，去实心大色块 AI 感）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val hasSelection = selectedTaskIds.isNotEmpty()
                        if (selectedTab != FocusTab.DONE_AND_ARCHIVED) {
                            val canMerge = selectedTaskIds.size >= 2
                            Box(
                                modifier = Modifier
                                    .weight(1.12f)
                                    .bounceClick(enabled = canMerge) { showMergeProjectSheet = true }
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (canMerge) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                                        else tokens.surfaceSubtle
                                    )
                                    .border(
                                        0.75.dp,
                                        if (canMerge) tokens.accentBlue.copy(alpha = 0.40f) else tokens.rimBorder,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Merge,
                                        contentDescription = "合并为项目",
                                        tint = if (canMerge) tokens.accentBlue else tokens.textMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "合并项目",
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (canMerge) tokens.accentBlue else tokens.textMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .bounceClick(enabled = hasSelection) {
                                        val toComplete = selectedTaskIds.toList()
                                        isSelectionMode = false
                                        selectedTaskIds = emptySet()
                                        onMarkTasksDone(toComplete)
                                    }
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (hasSelection) tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.20f else 0.13f)
                                        else tokens.surfaceSubtle
                                    )
                                    .border(
                                        0.75.dp,
                                        if (hasSelection) tokens.semanticGreen.copy(alpha = 0.36f) else tokens.rimBorder,
                                        RoundedCornerShape(999.dp)
                                    )
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "批量完成",
                                        tint = if (hasSelection) tokens.semanticGreen else tokens.textMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "完成",
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hasSelection) tokens.semanticGreen else tokens.textMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick(enabled = hasSelection) {
                                    showBatchDeleteConfirm = true
                                }
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (hasSelection) tokens.semanticUrgent.copy(alpha = if (tokens.isDark) 0.18f else 0.11f)
                                    else tokens.surfaceSubtle
                                )
                                .border(
                                    0.75.dp,
                                    if (hasSelection) tokens.semanticUrgent.copy(alpha = 0.34f) else tokens.rimBorder,
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "批量删除",
                                    tint = if (hasSelection) tokens.semanticUrgent else tokens.textMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "删除(${selectedTaskIds.size})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasSelection) tokens.semanticUrgent else tokens.textMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            } else {
                // 独立状态插槽：打字仅重组输入条，彻底隔离首页列表与顶栏
                bottomCaptureBar()
            }
        }

        // 所有高频底部抽屉统一在当前窗口内渲染（零新 Dialog Window 冷启动掉帧）
        val todoCountByTag = remember(allTodo) {
            val map = LinkedHashMap<String, Int>()
            allTodo.forEach { item ->
                item.task.tagList.forEach { tag ->
                    map[tag] = (map[tag] ?: 0) + 1
                }
            }
            map
        }
        TagManageSheet(
            visible = showTagSheet,
            customTags = settings.customTags,
            legacyTags = legacyTags,
            selectedTag = selectedTag,
            taskCountByTag = todoCountByTag,
            totalTaskCount = allTodo.size,
            tagColorConfigs = settings.tagColorConfigs,
            onSelectTag = onSelectTag,
            onAddCustomTag = onAddCustomTag,
            onRemoveTag = onRemoveCustomTag,
            onUpdateTagColorConfig = onUpdateTagColorConfig,
            onRandomizeTagColor = onRandomizeTagColor,
            onEnterMultiSelect = { enterMultiSelect(null) },
            onDismiss = { showTagSheet = false }
        )

        ManualTaskSheet(
            visible = showManualDialog,
            timezone = settings.timezone,
            defaultTempFocusMinutes = settings.tempFocusDefaultMinutes,
            existingTags = settings.customTags,
            onDismiss = { showManualDialog = false },
            onConfirm = { title, nextAction, notes, weight, remindStr, dueStr, tagsStr, recur, setTop ->
                showManualDialog = false
                onCreateManualTask(title, nextAction, notes, weight, remindStr, dueStr, tagsStr, recur, setTop)
            }
        )

        ArchiveVaultSheet(
            visible = showArchiveVault,
            archivedTasks = archivedOnly,
            timezone = settings.timezone,
            onDismiss = { showArchiveVault = false },
            onReopenTask = { id ->
                onReopenTask(id)
            },
            onDeleteTask = onDeleteTask,
            onClearArchived = onClearArchived
        )

        QuickPickTimeSheet(
            target = pickTimeTarget,
            timezone = settings.timezone,
            onDismiss = onDismissPickTime,
            onConfirm = { id, text -> onApplyPickedTime(id, text) }
        )

        val mergeCandidateItems = remember(allTasks, selectedTaskIds, sortMode) {
            allTasks.filter { it.task.id in selectedTaskIds }.sortedWith(taskComparator(sortMode))
        }
        MergeProjectSheet(
            visible = showMergeProjectSheet,
            candidates = mergeCandidateItems,
            timezone = settings.timezone,
            onDismiss = { showMergeProjectSheet = false },
            onConfirm = { ids, title, remindMillis ->
                showMergeProjectSheet = false
                isSelectionMode = false
                selectedTaskIds = emptySet()
                focusedTaskId = null
                onMergeTasksIntoProject(ids, title, remindMillis)
            }
        )
    }

    if (showArchiveConfirm) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            containerColor = tokens.surfaceCardElevated,
            shape = RoundedCornerShape(24.dp),
            title = { Text("一键归档过期低优备忘", color = tokens.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "当前共 $overdueLowPriorityCount 条已过提醒时间且权重 < 70 的低优待办，将移入档案库并取消闹钟。确认继续？",
                    color = tokens.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showArchiveConfirm = false
                    onArchiveOverdueLowPriority()
                }) { Text("确认归档", color = tokens.semanticWarning, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) { Text("取消", color = tokens.textSecondary) }
            }
        )
    }

    if (showClearDoneConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDoneConfirm = false },
            containerColor = tokens.surfaceCardElevated,
            shape = RoundedCornerShape(24.dp),
            title = { Text("清空当前已完成列表？", color = tokens.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("仅清空「已完」列表中的待归档记录，不会影响「精简档案库」中已封存的历史档案。", color = tokens.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showClearDoneConfirm = false
                    onClearDoneAndArchived()
                }) { Text("确认清空", color = tokens.semanticUrgent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDoneConfirm = false }) { Text("取消", color = tokens.textSecondary) }
            }
        )
    }

    if (showBatchDeleteConfirm) {
        val count = selectedTaskIds.size
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = tokens.surfaceCardElevated,
            shape = RoundedCornerShape(24.dp),
            title = { Text("确认删除 $count 条备忘？", color = tokens.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("删除后将同步取消对应提醒闹钟，且无法恢复。", color = tokens.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    val toDelete = selectedTaskIds.toList()
                    showBatchDeleteConfirm = false
                    isSelectionMode = false
                    selectedTaskIds = emptySet()
                    if (focusedTaskId in toDelete) focusedTaskId = null
                    onDeleteTasks(toDelete)
                }) { Text("确认删除", color = tokens.semanticUrgent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) { Text("取消", color = tokens.textSecondary) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListSectionContent(
    allTasks: List<TaskWithSubSteps>,
    allTodo: List<TaskWithSubSteps>,
    showRescueCapsule: Boolean,
    settings: SettingsState,
    endOfToday: Long,
    selectedTab: FocusTab,
    sortMode: TaskSortMode,
    selectedTag: String?,
    searchQuery: String,
    nowMillis: Long,
    focusedTaskId: Long?,
    isSelectionMode: Boolean,
    selectedTaskIds: Set<Long>,
    onToggleSelectTask: (Long) -> Unit,
    onEnterMultiSelect: (Long?) -> Unit,
    onExitMultiSelect: () -> Unit,
    archivedCount: Int,
    onOpenArchiveVault: () -> Unit,
    onArchiveAllDone: () -> Unit,
    onOpenClearDoneConfirm: () -> Unit,
    onToggleFocus: (Long) -> Unit,
    onClearFocus: () -> Unit,
    onSelectTab: (FocusTab) -> Unit,
    onToggleSort: () -> Unit,
    isAiReordering: Boolean,
    onAiReorder: (List<Long>, String) -> Unit,
    onCancelAiReorder: () -> Unit,
    aiReorderFeedback: AiReorderFeedbackUi?,
    onUndoAiReorder: () -> Unit,
    onDismissAiReorderFeedback: () -> Unit,
    overdueLowPriorityCount: Int,
    onOpenArchiveOverdue: () -> Unit,
    onOpenTagSheet: () -> Unit,
    onOpenRescueMode: () -> Unit,
    onOpenManualAdd: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onExecuteCustomAction: (TaskWithSubSteps, CardQuickAction) -> Unit,
    onTodayLeftSwipe: (TaskWithSubSteps, TodayLeftSwipeAction) -> Unit,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onActivateTempFocus: (Long, Int?) -> Unit,
    onClearTempFocus: () -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onReorderTask: (Long, Long?, Long?) -> Unit,
    onSplitProjectTask: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val query = remember(searchQuery) { searchQuery.trim().lowercase() }
    val selectedTagLower = remember(selectedTag) {
        selectedTag?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    }

    val baseFiltered = remember(allTasks, selectedTagLower, query) {
        allTasks.filter { item ->
            val t = item.task
            val tagOk = selectedTagLower == null || selectedTagLower in t.lowercaseTagSet
            val queryOk = query.isEmpty() ||
                t.title.lowercase().contains(query) ||
                t.nextAction.lowercase().contains(query) ||
                t.notes.lowercase().contains(query) ||
                t.tags.lowercase().contains(query) ||
                item.subSteps.any { it.content.lowercase().contains(query) }
            tagOk && queryOk
        }
    }

    // 优先检测是否处于「当前第一要务（临时专心置顶）」有效窗口内（遵循当前搜索与标签筛选）
    val activeTempFocusItem = remember(baseFiltered, settings.tempFocusTaskId, settings.tempFocusUntilMillis, nowMillis) {
        if (settings.hasActiveTempFocus(nowMillis)) {
            baseFiltered.firstOrNull { it.task.status == TaskStatus.TODO && it.task.id == settings.tempFocusTaskId }
        } else null
    }
    val isTempFocusActive = activeTempFocusItem != null

    // 底部三态胶囊只需计数：单遍统计不排序（未来排期的此刻专注卡也计入今日数量，与列表展示口径一致）
    val tabCounts = remember(baseFiltered, endOfToday, activeTempFocusItem) {
        val activeFocusId = activeTempFocusItem?.task?.id
        var todayCount = 0
        var todoCount = 0
        var doneCount = 0
        for (item in baseFiltered) {
            when (item.task.status) {
                TaskStatus.TODO -> {
                    todoCount++
                    if (item.task.remindAtMillis < endOfToday || item.task.id == activeFocusId) todayCount++
                }
                TaskStatus.DONE -> doneCount++
            }
        }
        listOf(todayCount, todoCount, doneCount)
    }
    val tempFocusRemainingMinutes = remember(settings.tempFocusUntilMillis, nowMillis, isTempFocusActive) {
        if (!isTempFocusActive) 0
        else (((settings.tempFocusUntilMillis - nowMillis) + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
    }

    val listView = LocalView.current
    val listDensity = LocalDensity.current
    val tabSwipeThresholdPx = remember(listDensity) { with(listDensity) { 52.dp.toPx() } }
    val tabHintMaxPx = remember(listDensity) { with(listDensity) { 18.dp.toPx() } }
    val reduceMotion = rememberReduceMotion()
    var tabSwipeAccum by remember { mutableFloatStateOf(0f) }
    val tabCapsuleHintXState = animateFloatAsState(
        targetValue = if (reduceMotion || tabSwipeAccum == 0f) 0f
        else TaskBrainMotion.rubberband(tabSwipeAccum * 0.25f, tabHintMaxPx, constant = 0.55f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 560f),
        label = "tabCapsuleHintX"
    )

    val tabSwipeModifier = if (!isSelectionMode) {
        Modifier.pointerInput(selectedTab, tabSwipeThresholdPx) {
            detectHorizontalDragGestures(
                onDragStart = { tabSwipeAccum = 0f },
                onHorizontalDrag = { change, dragAmount ->
                    if (!change.isConsumed) {
                        tabSwipeAccum += dragAmount
                    }
                },
                onDragEnd = {
                    val tabs = FocusTab.entries
                    val curIdx = selectedTab.ordinal
                    if (tabSwipeAccum <= -tabSwipeThresholdPx && curIdx < tabs.lastIndex) {
                        listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onClearFocus()
                        onSelectTab(tabs[curIdx + 1])
                    } else if (tabSwipeAccum >= tabSwipeThresholdPx && curIdx > 0) {
                        listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onClearFocus()
                        onSelectTab(tabs[curIdx - 1])
                    }
                    tabSwipeAccum = 0f
                },
                onDragCancel = { tabSwipeAccum = 0f }
            )
        }
    } else Modifier

    var stackByTagInAll by remember { mutableStateOf(false) }
    var expandedStackTags by remember { mutableStateOf<Set<String>>(emptySet()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(tabSwipeModifier)
    ) {
        // 精简顶部工具区（救场胶囊 + 排序/堆叠/标签/新增）；「今日/全部/已完」下沉至底部拇指区
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showRescueCapsule) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick(onClick = onOpenRescueMode)
                        .liquidGlassSurface(cornerRadius = 999.dp, tokens = tokens, elevation = 6.dp)
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp))
                        Text(
                            text = "挑 1 件先做 →",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BorderlessFilterItem(
                        label = if (sortMode == TaskSortMode.WEIGHT_DESC) "按权重" else "按时间",
                        selected = false,
                        icon = Icons.Default.SwapVert,
                        onClick = onToggleSort
                    )
                    if (selectedTab != FocusTab.DONE_AND_ARCHIVED && !isSelectionMode) {
                        val reorderTargetIds = remember(baseFiltered, selectedTab, endOfToday, activeTempFocusItem) {
                            val activeFocusId = activeTempFocusItem?.task?.id
                            baseFiltered.asSequence()
                                .filter { it.task.status == TaskStatus.TODO }
                                .filter { item ->
                                    selectedTab == FocusTab.ALL_TODO ||
                                        item.task.remindAtMillis < endOfToday ||
                                        item.task.id == activeFocusId
                                }
                                .map { it.task.id }
                                .toList()
                        }
                        val canReorder = reorderTargetIds.isNotEmpty()
                        val scopeLabel = if (selectedTab == FocusTab.TODAY_AND_OVERDUE) "今日待办" else "全部待办"
                        Surface(
                            modifier = Modifier.bounceClick(enabled = isAiReordering || canReorder) {
                                listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                if (isAiReordering) {
                                    onCancelAiReorder()
                                } else {
                                    onClearFocus()
                                    onAiReorder(reorderTargetIds, scopeLabel)
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                isAiReordering -> tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.16f)
                                canReorder -> tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.14f else 0.09f)
                                else -> tokens.surfaceSubtle.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                0.7.dp,
                                if (canReorder || isAiReordering) {
                                    tokens.accentBlue.copy(alpha = if (isAiReordering) 0.65f else 0.38f)
                                } else tokens.rimBorder
                            ),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isAiReordering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.6.dp,
                                        color = tokens.accentBlue
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "一键 AI 重排权重与时间",
                                        tint = if (canReorder) tokens.accentBlue else tokens.textMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = if (isAiReordering) "重排中 · 取消" else "AI重排",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (canReorder || isAiReordering) tokens.accentBlue else tokens.textMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (isAiReordering) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "取消 AI 重排",
                                        tint = tokens.accentBlue,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (selectedTab == FocusTab.ALL_TODO && selectedTag == null && query.isEmpty()) {
                        BorderlessFilterItem(
                            label = if (stackByTagInAll) "堆叠" else "平铺",
                            selected = stackByTagInAll,
                            onClick = {
                                listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                stackByTagInAll = !stackByTagInAll
                            }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 单独拎出的「归档过期低优」快捷按钮（紧挨标签按钮，有可清理项时亮暖琥珀角标）
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .bounceClick {
                                listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onOpenArchiveOverdue()
                            }
                            .auroraSquircleTileSurface(
                                cornerRadius = 10.5.dp,
                                tokens = tokens,
                                elevation = if (tokens.isDark) 7.dp else 9.dp,
                                auroraPhaseOffset = -0.14f
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (overdueLowPriorityCount > 0) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = "归档过期低优（$overdueLowPriorityCount 条）",
                                tint = tokens.semanticWarning,
                                modifier = Modifier.size(20.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 4.dp, end = 4.dp)
                                    .clip(CircleShape)
                                    .background(tokens.semanticWarning)
                                    .padding(horizontal = 4.dp, vertical = 0.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (overdueLowPriorityCount > 9) "9+" else "$overdueLowPriorityCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF14110B),
                                    maxLines = 1
                                )
                            }
                        } else {
                            AuroraReactiveIcon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = "归档过期低优",
                                auroraPhaseOffset = -0.14f,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (selectedTag != null) {
                        BorderlessFilterItem(
                            label = "#${selectedTag.take(4)}",
                            selected = true,
                            onClick = onOpenTagSheet
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .bounceClick(onClick = onOpenTagSheet)
                                .auroraSquircleTileSurface(
                                    cornerRadius = 10.5.dp,
                                    tokens = tokens,
                                    elevation = if (tokens.isDark) 7.dp else 9.dp,
                                    auroraPhaseOffset = -0.17f
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AuroraReactiveIcon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = "标签筛选与管理",
                                auroraPhaseOffset = -0.17f,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .bounceClick(onClick = onOpenManualAdd)
                            .auroraSquircleTileSurface(
                                cornerRadius = 10.5.dp,
                                tokens = tokens,
                                elevation = if (tokens.isDark) 7.dp else 9.dp,
                                auroraPhaseOffset = -0.20f
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AuroraReactiveIcon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "手动新增备忘",
                            auroraPhaseOffset = -0.20f,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // 一键 AI 重排完成后的持久可视反馈胶囊（15s 自动收起，随时一键撤销，零遮挡）
        AnimatedVisibility(
            visible = aiReorderFeedback != null && selectedTab != FocusTab.DONE_AND_ARCHIVED,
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
            aiReorderFeedback?.let { fb ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                    border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.42f)),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 11.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = tokens.accentBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = buildString {
                                append("AI 已重排 ${fb.count} 条")
                                if (fb.summary.isNotBlank()) append(" · ${fb.summary}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            modifier = Modifier.bounceClick(onClick = onUndoAiReorder),
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.28f else 0.18f),
                            tonalElevation = 0.dp
                        ) {
                            Text(
                                text = "撤销",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .bounceClick(onClick = onDismissAiReorderFeedback),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "关闭重排提示",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // 三态 Tab 常驻保活 + 纯 GPU 交叉淡入/微位移：首次访问后保留各自 LazyListState 滚动位，切换 0ms 不再重建列表树
        var mountedTabs by remember { mutableStateOf(setOf(selectedTab)) }
        LaunchedEffect(selectedTab) {
            if (selectedTab !in mountedTabs) mountedTabs = mountedTabs + selectedTab
        }
        val tabTransition = updateTransition(targetState = selectedTab, label = "focusTabStageTransition")
        val tabSlidePx = with(LocalDensity.current) { 18.dp.toPx() }

        Box(modifier = Modifier.weight(1f)) {
            FocusTab.entries.forEach { tab ->
                if (tab in mountedTabs) {
                    val tabActive = selectedTab == tab
                    val tabAlphaState = tabTransition.animateFloat(
                        transitionSpec = {
                            val isEntering = targetState == tab
                            tween(
                                durationMillis = if (reduceMotion) {
                                    if (isEntering) TaskBrainMotion.TAB_EXIT_MS else 80
                                } else {
                                    if (isEntering) TaskBrainMotion.TAB_ENTER_MS else TaskBrainMotion.TAB_EXIT_MS
                                },
                                delayMillis = if (!reduceMotion && isEntering) 28 else 0,
                                easing = TaskBrainMotion.EaseOut
                            )
                        },
                        label = "tabAlpha_${tab.name}"
                    ) { target -> if (target == tab) 1f else 0f }
                    val tabOffsetState = tabTransition.animateFloat(
                        transitionSpec = {
                            tween(
                                durationMillis = if (reduceMotion) 100 else TaskBrainMotion.TAB_ENTER_MS,
                                easing = TaskBrainMotion.EaseOut
                            )
                        },
                        label = "tabOffset_${tab.name}"
                    ) { target ->
                        when {
                            target == tab -> 0f
                            tab.ordinal < target.ordinal -> -1f
                            else -> 1f
                        }
                    }

                    FocusTabTaskList(
                        tab = tab,
                        isTabActive = tabActive,
                        baseFiltered = baseFiltered,
                        endOfToday = endOfToday,
                        sortMode = sortMode,
                        selectedTag = selectedTag,
                        query = query,
                        settings = settings,
                        activeTempFocusItem = activeTempFocusItem,
                        isTempFocusActive = isTempFocusActive,
                        tempFocusRemainingMinutes = tempFocusRemainingMinutes,
                        focusedTaskId = focusedTaskId,
                        isSelectionMode = isSelectionMode,
                        selectedTaskIds = selectedTaskIds,
                        archivedCount = archivedCount,
                        stackByTagInAll = stackByTagInAll,
                        expandedStackTags = expandedStackTags,
                        onExpandStackTag = { tagName -> expandedStackTags = expandedStackTags + tagName },
                        onCollapseStackTag = { tagName -> expandedStackTags = expandedStackTags - tagName },
                        onToggleSelectTask = onToggleSelectTask,
                        onEnterMultiSelect = onEnterMultiSelect,
                        onExitMultiSelect = onExitMultiSelect,
                        onOpenArchiveVault = onOpenArchiveVault,
                        onArchiveAllDone = onArchiveAllDone,
                        onOpenClearDoneConfirm = onOpenClearDoneConfirm,
                        onToggleFocus = onToggleFocus,
                        onClearFocus = onClearFocus,
                        onOpenTaskDetail = onOpenTaskDetail,
                        onMarkDone = onMarkDone,
                        onExecuteCustomAction = onExecuteCustomAction,
                        onTodayLeftSwipe = onTodayLeftSwipe,
                        onToggleSubStep = onToggleSubStep,
                        onActivateTempFocus = onActivateTempFocus,
                        onClearTempFocus = onClearTempFocus,
                        onReopenTask = onReopenTask,
                        onDeleteTask = onDeleteTask,
                        onReorderTask = onReorderTask,
                        onSplitProjectTask = onSplitProjectTask,
                        aiReorderFeedback = aiReorderFeedback,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(if (tabActive) 1f else 0f)
                            .graphicsLayer {
                                alpha = tabAlphaState.value
                                val dragHint = if (tabActive) tabCapsuleHintXState.value * 0.85f else 0f
                                translationX = if (reduceMotion) 0f else (tabOffsetState.value * tabSlidePx + dragHint)
                            }
                            .drawWithContent {
                                if (tabAlphaState.value > 0.001f) drawContent()
                            }
                            .blockInactiveSection(!tabActive)
                            .then(if (tabActive) Modifier else Modifier.clearAndSetSemantics {})
                    )
                }
            }
        }

        // 方案 1A：底部悬浮 Q 弹可拖动三态液态玻璃胶囊（支持点击切页 + 直接按住滑块流畅 Q 弹拖动切页）
        if (!isSelectionMode && !WindowInsets.isImeVisible) {
            DraggableFocusTabBar(
                tabs = FocusTab.entries,
                counts = tabCounts,
                selectedTab = selectedTab,
                reduceMotion = reduceMotion,
                externalHintXProvider = { tabCapsuleHintXState.value },
                onSelectTab = { next ->
                    onClearFocus()
                    onSelectTab(next)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * 底部可拖动 Q 弹三态液态玻璃切换条（iOS 26 分段滑块手感）：
 * - 单枚悬浮液态玻璃滑块：点选时以欠阻尼 Q 弹弹簧滑入目标槽位
 * - 按住滑块或轨道左右拖动：1:1 跟手滑移 + 果冻微拉伸形变 + 跨档即轻震切页 + 边界橡皮筋阻尼 + 轻甩动量切档
 */
@Composable
private fun DraggableFocusTabBar(
    tabs: List<FocusTab>,
    counts: List<Int>,
    selectedTab: FocusTab,
    reduceMotion: Boolean,
    externalHintXProvider: () -> Float = { 0f },
    onSelectTab: (FocusTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val count = tabs.size.coerceAtLeast(1)
    val maxIdx = (count - 1).toFloat()

    val sliderPos = remember { Animatable(selectedTab.ordinal.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var dragCommittedTab by remember { mutableStateOf<FocusTab?>(null) }
    var lastHapticIdx by remember { mutableIntStateOf(selectedTab.ordinal) }
    val latestSelectedTab by rememberUpdatedState(selectedTab)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)

    LaunchedEffect(selectedTab) {
        if (!isDragging) {
            lastHapticIdx = selectedTab.ordinal
            if (dragCommittedTab == selectedTab) {
                dragCommittedTab = null
                return@LaunchedEffect
            }
            dragCommittedTab = null
            val target = selectedTab.ordinal.toFloat()
            if (kotlin.math.abs(sliderPos.value - target) > 0.005f) {
                if (reduceMotion) {
                    sliderPos.snapTo(target)
                } else {
                    sliderPos.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = 0.58f,
                            stiffness = 430f
                        )
                    )
                }
            }
        }
    }

    // 拖动时微妙 Q 弹果冻形变（横向略微拉长、纵向略压扁，松手弹性回正；仅在 graphicsLayer 延迟读取，零重组）
    val jellyScaleXState = animateFloatAsState(
        targetValue = if (isDragging && !reduceMotion) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
        label = "tabJellyScaleX"
    )
    val jellyScaleYState = animateFloatAsState(
        targetValue = if (isDragging && !reduceMotion) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
        label = "tabJellyScaleY"
    )

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                val extHint = externalHintXProvider()
                if (!reduceMotion) {
                    val rawPos = sliderPos.value
                    val trackSlotW = (size.width / count.toFloat()).coerceAtLeast(1f)
                    // 页面向右拖(extHint > 0)对应滑块向左壁推挤，反之对应向右壁推挤
                    val hintSlots = (-extHint / trackSlotW).coerceIn(-0.32f, 0.32f)
                    val combinedPos = rawPos + hintSlots
                    val leftOver = (-combinedPos).coerceIn(0f, 0.42f)
                    val rightOver = (combinedPos - maxIdx).coerceIn(0f, 0.42f)
                    val edgeHit = maxOf(leftOver, rightOver)
                    translationX = extHint * 0.25f + (rightOver - leftOver) * 6.dp.toPx()
                    // 外层液态玻璃轨道吸收撞壁冲击：极轻柔横向收紧 + 纵向微弹
                    scaleX = 1f - edgeHit * 0.032f
                    scaleY = 1f + edgeHit * 0.048f
                } else {
                    translationX = extHint
                }
            }
            .liquidGlassSurface(
                cornerRadius = 999.dp,
                tokens = tokens,
                elevation = if (tokens.isDark) 6.dp else 7.dp
            )
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .height(36.dp)
    ) {
        val trackWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val slotWidthPx = trackWidthPx / count.toFloat()
        val pillWidthDp = maxWidth / count.toFloat()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(trackWidthPx, count) {
                    val velocityTracker = VelocityTracker()
                    var rawPos = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            velocityTracker.resetTracking()
                            dragCommittedTab = null
                            isDragging = true
                            scope.launch { sliderPos.stop() }
                            val tappedSlot = ((startOffset.x / slotWidthPx) - 0.5f).coerceIn(0f, maxIdx)
                            // 若从高亮滑块起拖保持无缝续接，从其他槽位起拖也顺滑吸附到手指下
                            val curPos = sliderPos.value
                            rawPos = if (kotlin.math.abs(tappedSlot - curPos) <= 0.65f) curPos else tappedSlot
                            scope.launch { sliderPos.snapTo(rawPos) }
                            lastHapticIdx = rawPos.roundToInt().coerceIn(0, count - 1)
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            rawPos += dragAmount / slotWidthPx
                            val visualPos = when {
                                rawPos < 0f -> -TaskBrainMotion.rubberband(-rawPos, 0.34f, constant = 0.62f)
                                rawPos > maxIdx -> maxIdx + TaskBrainMotion.rubberband(rawPos - maxIdx, 0.34f, constant = 0.62f)
                                else -> rawPos
                            }
                            scope.launch { sliderPos.snapTo(visualPos) }

                            val nearest = rawPos.roundToInt().coerceIn(0, count - 1)
                            if (nearest != lastHapticIdx) {
                                lastHapticIdx = nearest
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                val nextTab = tabs[nearest]
                                if (nextTab != latestSelectedTab) {
                                    latestOnSelectTab(nextTab)
                                }
                            }
                        },
                        onDragEnd = {
                            val vxSlots = velocityTracker.calculateVelocity().x / slotWidthPx
                            val projected = (rawPos + vxSlots * 0.10f).roundToInt().coerceIn(0, count - 1)
                            isDragging = false
                            val finalTab = tabs[projected]
                            if (finalTab != latestSelectedTab) {
                                dragCommittedTab = finalTab
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                latestOnSelectTab(finalTab)
                            } else {
                                dragCommittedTab = null
                            }
                            scope.launch {
                                if (reduceMotion) {
                                    sliderPos.snapTo(projected.toFloat())
                                } else {
                                    sliderPos.animateTo(
                                        targetValue = projected.toFloat(),
                                        animationSpec = spring(
                                            dampingRatio = 0.56f,
                                            stiffness = 440f
                                        ),
                                        initialVelocity = vxSlots.coerceIn(-12f, 12f)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            dragCommittedTab = null
                            isDragging = false
                            scope.launch {
                                if (reduceMotion) {
                                    sliderPos.snapTo(latestSelectedTab.ordinal.toFloat())
                                } else {
                                    sliderPos.animateTo(
                                        targetValue = latestSelectedTab.ordinal.toFloat(),
                                        animationSpec = spring(dampingRatio = 0.60f, stiffness = 440f)
                                    )
                                }
                            }
                        }
                    )
                }
        ) {
            // 1. 单枚悬浮液态玻璃滑块：滑行时按速度果冻拉丝，挤到左右边缘时贴壁锚定做体积守恒液态挤压，绝不被硬切平
            Box(
                modifier = Modifier
                    .width(pillWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val extHint = externalHintXProvider()
                        val hintSlots = if (slotWidthPx > 1f) (-extHint / slotWidthPx).coerceIn(-0.35f, 0.35f) else 0f
                        val effectivePos = sliderPos.value + hintSlots
                        val clampedPos = effectivePos.coerceIn(0f, maxIdx)
                        val leftOver = (-effectivePos).coerceIn(0f, 0.45f)
                        val rightOver = (effectivePos - maxIdx).coerceIn(0f, 0.45f)

                        translationX = clampedPos * slotWidthPx
                        if (!reduceMotion) {
                            when {
                                leftOver > 0.001f -> {
                                    // 挤向左壁：左缘锚定，横向压缩、纵向微鼓（体积守恒液态挤压）
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    scaleX = (1f - leftOver * 0.44f).coerceAtLeast(0.76f)
                                    scaleY = (1f + leftOver * 0.22f).coerceAtMost(1.10f)
                                }
                                rightOver > 0.001f -> {
                                    // 挤向右壁：右缘锚定，横向压缩、纵向微鼓（体积守恒液态挤压）
                                    transformOrigin = TransformOrigin(1f, 0.5f)
                                    scaleX = (1f - rightOver * 0.44f).coerceAtLeast(0.76f)
                                    scaleY = (1f + rightOver * 0.22f).coerceAtMost(1.10f)
                                }
                                else -> {
                                    val speedStretch = (kotlin.math.abs(sliderPos.velocity) * 0.014f).coerceIn(0f, 0.13f)
                                    transformOrigin = TransformOrigin.Center
                                    scaleX = jellyScaleXState.value * (1f + speedStretch)
                                    scaleY = jellyScaleYState.value * (1f - speedStretch * 0.52f)
                                }
                            }
                        }
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (tokens.isDark) {
                            tokens.accentBlue.copy(alpha = if (isDragging) 0.34f else 0.24f)
                        } else {
                            tokens.accentBlue.copy(alpha = if (isDragging) 0.24f else 0.15f)
                        }
                    )
                    .border(
                        width = 0.85.dp,
                        color = tokens.accentBlue.copy(alpha = if (isDragging) 0.68f else 0.38f),
                        shape = RoundedCornerShape(999.dp)
                    )
            )

            // 2. 前景三态文字层（仅在跨过槽位中线时才触发一次文字高亮重组，拖动全程零每帧重组）
            val visualActiveIdx by remember(count) {
                derivedStateOf { sliderPos.value.roundToInt().coerceIn(0, count - 1) }
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val active = if (isDragging) idx == visualActiveIdx else (idx == selectedTab.ordinal || idx == visualActiveIdx)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (tab != selectedTab) {
                                    dragCommittedTab = null
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelectTab(tab)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${tab.label} ${counts.getOrElse(idx) { 0 }}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) tokens.accentBlue else tokens.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * 单个常驻保活 Tab 的任务列表舞台（独立持守 LazyListState 滚动位 + 弹簧挤动拖拽 + 上下边缘平滑自动滚屏）
 */
@Composable
private fun FocusTabTaskList(
    tab: FocusTab,
    isTabActive: Boolean,
    baseFiltered: List<TaskWithSubSteps>,
    endOfToday: Long,
    sortMode: TaskSortMode,
    selectedTag: String?,
    query: String,
    settings: SettingsState,
    activeTempFocusItem: TaskWithSubSteps?,
    isTempFocusActive: Boolean,
    tempFocusRemainingMinutes: Int,
    focusedTaskId: Long?,
    isSelectionMode: Boolean,
    selectedTaskIds: Set<Long>,
    archivedCount: Int,
    stackByTagInAll: Boolean,
    expandedStackTags: Set<String>,
    onExpandStackTag: (String) -> Unit,
    onCollapseStackTag: (String) -> Unit,
    onToggleSelectTask: (Long) -> Unit,
    onEnterMultiSelect: (Long?) -> Unit,
    onExitMultiSelect: () -> Unit,
    onOpenArchiveVault: () -> Unit,
    onArchiveAllDone: () -> Unit,
    onOpenClearDoneConfirm: () -> Unit,
    onToggleFocus: (Long) -> Unit,
    onClearFocus: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onExecuteCustomAction: (TaskWithSubSteps, CardQuickAction) -> Unit,
    onTodayLeftSwipe: (TaskWithSubSteps, TodayLeftSwipeAction) -> Unit,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onActivateTempFocus: (Long, Int?) -> Unit,
    onClearTempFocus: () -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onReorderTask: (Long, Long?, Long?) -> Unit,
    onSplitProjectTask: (Long) -> Unit = {},
    aiReorderFeedback: AiReorderFeedbackUi? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val listView = LocalView.current
    val density = LocalDensity.current
    val auroraDragBoost = LocalAuroraInteractionBoost.current

    val tabDisplayed = remember(baseFiltered, tab, endOfToday, sortMode) {
        when (tab) {
            FocusTab.TODAY_AND_OVERDUE -> baseFiltered
                .filter { it.task.status == TaskStatus.TODO && it.task.remindAtMillis < endOfToday }
                .sortedWith(taskComparator(sortMode))
            FocusTab.ALL_TODO -> baseFiltered
                .filter { it.task.status == TaskStatus.TODO }
                .sortedWith(taskComparator(sortMode))
            FocusTab.DONE_AND_ARCHIVED -> baseFiltered
                .filter { it.task.status == TaskStatus.DONE }
                .sortedByDescending { it.task.completedAtMillis ?: it.task.updatedAtMillis }
        }
    }
    // 多选/排序模式下将焦点置顶大卡统一归入可拖拽列表，确保首个任务也可自由调整顺序
    val tabSpotlightItem = if (isSelectionMode && tab != FocusTab.DONE_AND_ARCHIVED) {
        null
    } else if (activeTempFocusItem != null && tab != FocusTab.DONE_AND_ARCHIVED) {
        activeTempFocusItem
    } else if (tab == FocusTab.TODAY_AND_OVERDUE) {
        tabDisplayed.firstOrNull { it.task.isPinned || it.task.weight >= 90 }
    } else null
    val tabRemainingList = if (tabSpotlightItem != null) {
        tabDisplayed.filterNot { it.task.id == tabSpotlightItem.task.id }
    } else tabDisplayed

    val tabListState = rememberLazyListState()
    val tabHasManualFocus = focusedTaskId != null && (
        tabSpotlightItem?.task?.id == focusedTaskId || tabRemainingList.any { it.task.id == focusedTaskId }
    )
    val isAllTab = tab == FocusTab.ALL_TODO
    val allowRightSwipeComplete = tab == FocusTab.TODAY_AND_OVERDUE || tab == FocusTab.ALL_TODO
    val allTabWheelSlots = remember {
        listOf(
            TodayLeftSwipeAction.TONIGHT_20,
            TodayLeftSwipeAction.TODAY_NOW,
            TodayLeftSwipeAction.TOMORROW_930
        )
    }
    val effectiveLeftAction = if (isAllTab) TodayLeftSwipeAction.TODAY_NOW else settings.todayLeftSwipeAction
    val effectiveWheelSlots = if (isAllTab) allTabWheelSlots else settings.leftSwipeWheelSlots
    val fallbackSwapPx = with(density) { 86.dp.toPx() }
    val edgeScrollZonePx = with(density) { 68.dp.toPx() }
    val maxScrollStepPx = with(density) { 14.dp.toPx() }
    val dragEngageSlopPx = with(density) { 18.dp.toPx() }
    val multiSelectReleaseTolerancePx = with(density) { 28.dp.toPx() }

    val tabReduceMotion = rememberReduceMotion()
    val reorderScope = rememberCoroutineScope()
    var draggingTaskId by remember { mutableStateOf<Long?>(null) }
    var dragEngaged by remember { mutableStateOf(false) }
    var dragMaxAbsOffsetY by remember { mutableFloatStateOf(0f) }
    var dragOriginIndex by remember { mutableIntStateOf(-1) }
    var dragHoverIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var draggedItemStepPx by remember { mutableFloatStateOf(0f) }
    var dragStartedFromNormalMode by remember { mutableStateOf(false) }
    var settlingTaskId by remember { mutableStateOf<Long?>(null) }
    val settlingOffsetY = remember { Animatable(0f) }
    var pendingOrderedIds by remember { mutableStateOf<List<Long>?>(null) }
    // 拖拽开始时记录的基准 id 顺序与拖拽卡初始 layout offset：支持边拖边实时交换列表顺序，由 LazyColumn animateItem 平滑驱动邻卡让位
    var dragBaseOrderedIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var dragOriginLayoutOffsetPx by remember { mutableFloatStateOf(0f) }
    val measuredItemHeights = remember { HashMap<Long, Int>() }
    val fallbackItemHeightPx = with(density) { 96.dp.toPx() }

    val displayRemainingList = remember(tabRemainingList, pendingOrderedIds) {
        val overrideIds = pendingOrderedIds ?: return@remember tabRemainingList
        val byId = tabRemainingList.associateBy { it.task.id }
        val ordered = overrideIds.mapNotNull { byId[it] }
        if (ordered.size == tabRemainingList.size) ordered
        else ordered + tabRemainingList.filter { it.task.id !in overrideIds.toSet() }
    }

    LaunchedEffect(tabRemainingList) {
        val pending = pendingOrderedIds
        if (pending != null && tabRemainingList.map { it.task.id } == pending) {
            pendingOrderedIds = null
        }
    }

    LaunchedEffect(isTabActive) {
        if (!isTabActive) {
            draggingTaskId = null
            dragEngaged = false
            dragMaxAbsOffsetY = 0f
            dragOriginIndex = -1
            dragHoverIndex = -1
            dragOffsetY = 0f
            draggedItemStepPx = 0f
            dragStartedFromNormalMode = false
            settlingTaskId = null
            pendingOrderedIds = null
            dragBaseOrderedIds = emptyList()
            settlingOffsetY.snapTo(0f)
        }
    }

    // 展开某张卡片时若下半部被底部切换条遮挡，自动轻柔滚入舒适视区，避免展开半截硬切在视口边缘
    LaunchedEffect(focusedTaskId, isTabActive) {
        val fid = focusedTaskId ?: return@LaunchedEffect
        if (!isTabActive) return@LaunchedEffect
        delay(230L)
        withFrameNanos { }
        val layoutInfo = tabListState.layoutInfo
        val info = layoutInfo.visibleItemsInfo.firstOrNull { it.key == fid } ?: return@LaunchedEffect
        val vpStart = layoutInfo.viewportStartOffset.toFloat() + with(density) { 8.dp.toPx() }
        val vpEnd = layoutInfo.viewportEndOffset.toFloat() - with(density) { 24.dp.toPx() }
        val itemTop = info.offset.toFloat()
        val itemBottom = itemTop + info.size
        when {
            itemBottom > vpEnd && itemBottom - itemTop <= (vpEnd - vpStart) ->
                tabListState.animateScrollBy(itemBottom - vpEnd + with(density) { 6.dp.toPx() })
            itemTop < vpStart ->
                tabListState.animateScrollBy(itemTop - vpStart)
        }
    }

    val listTopEdgeFade = animateFloatAsState(
        targetValue = if (tabListState.canScrollBackward || (draggingTaskId != null && dragEngaged)) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = TaskBrainMotion.EaseOut),
        label = "listTopEdgeFade"
    )
    val listBottomEdgeFade = animateFloatAsState(
        targetValue = if (tabListState.canScrollForward || (draggingTaskId != null && dragEngaged)) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = TaskBrainMotion.EaseOut),
        label = "listBottomEdgeFade"
    )

    // 仅正式进入拖拽排序态才触发全局极光呼吸提亮加速，避免长按原地选卡时误闪整屏
    LaunchedEffect(isTabActive, draggingTaskId, dragEngaged) {
        auroraDragBoost.value = isTabActive && draggingTaskId != null && dragEngaged
    }
    DisposableEffect(Unit) {
        onDispose {
            if (draggingTaskId != null) {
                auroraDragBoost.value = false
            }
        }
    }

    val latestOrderedList by rememberUpdatedState(displayRemainingList)

    fun itemHeightPxById(id: Long): Float = measuredItemHeights[id]?.toFloat() ?: fallbackItemHeightPx

    // 以当前可见锚点按各卡真实测量高度 + 精确间距推算任意列表的 layout top（与 LazyColumn 同一坐标系，异构高度零误差）
    fun layoutTopForId(list: List<TaskWithSubSteps>, targetId: Long): Float {
        val spacingPx = tabListState.layoutInfo.mainAxisItemSpacing.toFloat()
        val infos = tabListState.layoutInfo.visibleItemsInfo.filter { it.key is Long }
        val anchor = infos.minByOrNull { it.index }
        if (anchor != null) {
            val anchorId = anchor.key as Long
            val anchorIdx = list.indexOfFirst { it.task.id == anchorId }
            val targetIdx = list.indexOfFirst { it.task.id == targetId }
            if (anchorIdx >= 0 && targetIdx >= 0) {
                var pos = anchor.offset.toFloat()
                if (targetIdx > anchorIdx) {
                    for (j in anchorIdx until targetIdx) pos += itemHeightPxById(list[j].task.id) + spacingPx
                } else if (targetIdx < anchorIdx) {
                    for (j in targetIdx until anchorIdx) pos -= itemHeightPxById(list[j].task.id) + spacingPx
                }
                return pos
            }
        }
        return anchor?.offset?.toFloat() ?: 0f
    }

    // 按拖拽卡当前视觉中心与各槽位累计中心的最短距离计算落点槽（兼容展开高卡与折叠矮卡混排，不靠单卡步长硬除）
    fun computeBestHover(): Int {
        val list = latestOrderedList
        val origin = dragOriginIndex
        if (list.size <= 1 || dragBaseOrderedIds.size != list.size || origin !in list.indices) return dragHoverIndex
        val dragId = dragBaseOrderedIds[origin]
        val dragVis = tabListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == dragId }
        val dragSize = dragVis?.size?.toFloat() ?: itemHeightPxById(dragId)
        val draggedCenter = dragOriginLayoutOffsetPx + dragOffsetY + dragSize * 0.5f
        val spacingPx = tabListState.layoutInfo.mainAxisItemSpacing.toFloat()
        val othersList = list.filter { it.task.id != dragId }
        var curTop = layoutTopForId(list, list.first().task.id)
        var bestH = dragHoverIndex.coerceIn(0, othersList.size)
        var bestDist = Float.MAX_VALUE
        for (h in 0..othersList.size) {
            val candidateCenter = curTop + dragSize * 0.5f
            val d = abs(candidateCenter - draggedCenter)
            if (d < bestDist - 1f) {
                bestDist = d
                bestH = h
            }
            if (h < othersList.size) {
                curTop += itemHeightPxById(othersList[h].task.id) + spacingPx
            }
        }
        return bestH.coerceIn(0, list.size - 1)
    }

    fun applyLiveHoverOrder(newHover: Int) {
        val origin = dragOriginIndex
        val baseIds = dragBaseOrderedIds
        if (origin !in baseIds.indices || baseIds.size < 2) return
        val othersIds = baseIds.filterIndexed { idx, _ -> idx != origin }
        val safeHover = newHover.coerceIn(0, othersIds.size)
        dragHoverIndex = safeHover
        val newOrder = othersIds.toMutableList().apply { add(safeHover, baseIds[origin]) }
        if (pendingOrderedIds != newOrder) pendingOrderedIds = newOrder
    }

    // 仅正式进入拖拽排序态（已越过 18dp 意图阈值）才启用上下边缘自动滚屏，避免长按底卡想多选时列表自己乱滚
    LaunchedEffect(draggingTaskId, dragEngaged) {
        val activeId = draggingTaskId ?: return@LaunchedEffect
        if (!dragEngaged) return@LaunchedEffect
        var lastNanos = 0L
        while (draggingTaskId == activeId && dragEngaged) {
            withFrameNanos { frameNanos ->
                val dtRatio = if (lastNanos == 0L) 1f else {
                    ((frameNanos - lastNanos).coerceIn(4_000_000L, 48_000_000L) / 16_666_667f)
                }
                lastNanos = frameNanos
                val layoutInfo = tabListState.layoutInfo
                val vis = layoutInfo.visibleItemsInfo.firstOrNull { it.key == activeId }
                if (vis != null) {
                    val vpStart = layoutInfo.viewportStartOffset.toFloat()
                    val vpEnd = layoutInfo.viewportEndOffset.toFloat()
                    val visualTop = dragOriginLayoutOffsetPx + dragOffsetY
                    val visualBottom = visualTop + vis.size
                    val rawDelta = when {
                        visualBottom > vpEnd - edgeScrollZonePx &&
                            tabListState.canScrollForward -> {
                            val depth = ((visualBottom - (vpEnd - edgeScrollZonePx)) / edgeScrollZonePx).coerceIn(0f, 1.35f)
                            maxScrollStepPx * depth * dtRatio
                        }
                        visualTop < vpStart + edgeScrollZonePx &&
                            tabListState.canScrollBackward -> {
                            val depth = (((vpStart + edgeScrollZonePx) - visualTop) / edgeScrollZonePx).coerceIn(0f, 1.35f)
                            -maxScrollStepPx * depth * dtRatio
                        }
                        else -> 0f
                    }
                    if (abs(rawDelta) > 0.25f) {
                        val consumed = tabListState.dispatchRawDelta(rawDelta)
                        if (abs(consumed) > 0.1f) {
                            val newHover = computeBestHover()
                            if (newHover != dragHoverIndex) {
                                applyLiveHoverOrder(newHover)
                                listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        state = tabListState,
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val fadeH = 24.dp.toPx()
                val topA = listTopEdgeFade.value
                if (topA > 0.01f && fadeH > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 1f - topA),
                            1f to Color.Black,
                            startY = 0f,
                            endY = fadeH
                        ),
                        topLeft = Offset.Zero,
                        size = Size(size.width, fadeH),
                        blendMode = BlendMode.DstIn
                    )
                }
                val bottomA = listBottomEdgeFade.value
                if (bottomA > 0.01f && fadeH > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Black,
                            1f to Color.Black.copy(alpha = 1f - bottomA),
                            startY = size.height - fadeH,
                            endY = size.height
                        ),
                        topLeft = Offset(0f, size.height - fadeH),
                        size = Size(size.width, fadeH),
                        blendMode = BlendMode.DstIn
                    )
                }
            },
        contentPadding = PaddingValues(
            start = if (isAllTab) 20.dp else 18.dp,
            end = if (isAllTab) 20.dp else 18.dp,
            top = if (isAllTab) 10.dp else 6.dp,
            bottom = if (isAllTab) 84.dp else 68.dp
        ),
        verticalArrangement = Arrangement.spacedBy(if (isAllTab) 16.dp else 14.dp)
    ) {
        if (tab == FocusTab.DONE_AND_ARCHIVED && !isSelectionMode && (tabDisplayed.isNotEmpty() || archivedCount > 0)) {
            item(key = "done_manage_bar") {
                val doneCount = tabDisplayed.size
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(tokens.surfaceCard.copy(alpha = if (tokens.isDark) 0.72f else 0.92f))
                        .border(0.75.dp, tokens.rimBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "已完成 $doneCount · 档案 $archivedCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = tokens.textSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (doneCount > 0) {
                            Box(
                                modifier = Modifier
                                    .bounceClick(onClick = onArchiveAllDone)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.surfaceSubtle)
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "归档已完",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .bounceClick(onClick = onOpenArchiveVault)
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.12f))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (archivedCount > 0) "档案库 $archivedCount" else "档案库",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentBlue
                            )
                        }
                        if (doneCount > 0) {
                            Box(
                                modifier = Modifier
                                    .bounceClick { onEnterMultiSelect(null) }
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.surfaceSubtle)
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "多选",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .bounceClick(onClick = onOpenClearDoneConfirm)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.semanticUrgent.copy(alpha = if (tokens.isDark) 0.20f else 0.12f))
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "清空",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.semanticUrgent
                                )
                            }
                        }
                    }
                }
            }
        }

        if (tabSpotlightItem != null) {
            item(key = "spotlight_${tabSpotlightItem.task.id}") {
                val isSpotFocused = !isSelectionMode && focusedTaskId == tabSpotlightItem.task.id
                val isSpotTempFocus = isTempFocusActive && activeTempFocusItem?.task?.id == tabSpotlightItem.task.id
                SelectableTaskWrapper(
                    taskId = tabSpotlightItem.task.id,
                    isSelectionMode = isSelectionMode,
                    isSelected = tabSpotlightItem.task.id in selectedTaskIds,
                    isOtherDragging = draggingTaskId != null && draggingTaskId != tabSpotlightItem.task.id,
                    onToggleSelect = { onToggleSelectTask(tabSpotlightItem.task.id) }
                ) {
                    MetallicSpotlightTaskCard(
                        item = tabSpotlightItem,
                        timezone = settings.timezone,
                        isFocused = isSpotFocused,
                        isDimmed = !isSelectionMode && tabHasManualFocus && !isSpotFocused,
                        isTempFocusMode = isSpotTempFocus,
                        tempFocusRemainingMinutes = tempFocusRemainingMinutes,
                        slot2Action = settings.cardSlot2,
                        slot3Action = settings.cardSlot3,
                        onToggleFocus = { onToggleFocus(tabSpotlightItem.task.id) },
                        onOpenDetail = {
                            onClearFocus()
                            onOpenTaskDetail(tabSpotlightItem.task.id)
                        },
                        onQuickGuide = { onExecuteCustomAction(tabSpotlightItem, CardQuickAction.AI_MICRO_STEP) },
                        onDone = { onMarkDone(tabSpotlightItem.task.id) },
                        onExecuteCustomAction = { action ->
                            onClearFocus()
                            onExecuteCustomAction(tabSpotlightItem, action)
                        },
                        onToggleSubStep = onToggleSubStep,
                        onActivateTempFocus = { onActivateTempFocus(tabSpotlightItem.task.id, null) },
                        onChangeTempFocusMinutes = { min -> onActivateTempFocus(tabSpotlightItem.task.id, min) },
                        onClearTempFocus = onClearTempFocus,
                        enableRightSwipe = allowRightSwipeComplete,
                        enableLeftSwipe = true,
                        flyOutOnDefer = tab == FocusTab.TODAY_AND_OVERDUE && !isSpotTempFocus,
                        todayLeftSwipeAction = effectiveLeftAction,
                        leftSwipeWheelEnabled = settings.leftSwipeWheelEnabled,
                        leftSwipeWheelSlots = effectiveWheelSlots,
                        onTodayLeftSwipeAction = { action ->
                            onClearFocus()
                            onTodayLeftSwipe(tabSpotlightItem, action)
                        },
                        onLongClick = { onEnterMultiSelect(tabSpotlightItem.task.id) }
                    )
                }
            }
        }

        if (tabDisplayed.isEmpty() && tabSpotlightItem == null) {
            item(key = "empty_list") {
                ObsidianCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 34.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianIconSquircle(
                            icon = Icons.Default.AutoAwesome,
                            tint = tokens.accentBlue,
                            size = 46.dp,
                            iconSize = 22.dp
                        )
                        Text(
                            text = if (query.isNotEmpty() || selectedTag != null) "无匹配备忘"
                            else when (tab) {
                                FocusTab.TODAY_AND_OVERDUE -> "今日已清零"
                                FocusTab.ALL_TODO -> "暂无待办"
                                FocusTab.DONE_AND_ARCHIVED -> if (archivedCount > 0) "已全部归档" else "暂无已完成"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = if (tab == FocusTab.DONE_AND_ARCHIVED) {
                                "右滑恢复 · 左滑删除"
                            } else {
                                "下方输入或发图记录"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        if (tab == FocusTab.DONE_AND_ARCHIVED && archivedCount > 0) {
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .bounceClick(onClick = onOpenArchiveVault)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f))
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "档案库 ($archivedCount)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val orderedTicketList = displayRemainingList
            // 仅权重排序模式下启用拖拽重算权重，避免「按时间排序」时拖拽打乱权重又弹回原位
            val canReorderInList = tab != FocusTab.DONE_AND_ARCHIVED && sortMode == TaskSortMode.WEIGHT_DESC && orderedTicketList.size > 1
            val useTagStacks = tab == FocusTab.ALL_TODO && stackByTagInAll && selectedTag == null && query.isEmpty() && !isSelectionMode

            if (useTagStacks) {
                val groupedByTag = orderedTicketList.groupBy { it.task.tagList.firstOrNull().orEmpty() }
                val stackableGroups = groupedByTag.entries
                    .filter { it.key.isNotEmpty() && it.value.size >= 2 }
                    .sortedByDescending { it.value.maxOf { t -> t.task.weight } }
                val flatItems = orderedTicketList.filter { item ->
                    val tag = item.task.tagList.firstOrNull().orEmpty()
                    tag.isEmpty() || (groupedByTag[tag]?.size ?: 0) < 2
                }

                stackableGroups.forEach { (tagName, groupItems) ->
                    val isExpanded = tagName in expandedStackTags
                    if (!isExpanded) {
                        item(key = "stack_collapsed_$tagName") {
                            TagTaskStackCard(
                                tagName = tagName,
                                items = groupItems,
                                timezone = settings.timezone,
                                tagColorConfig = settings.tagColorConfigs[tagName],
                                onExpand = {
                                    listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onExpandStackTag(tagName)
                                }
                            )
                        }
                    } else {
                        item(key = "stack_header_$tagName") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bounceClick {
                                        listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onCollapseStackTag(tagName)
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.56f else 0.72f))
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "#$tagName · ${groupItems.size} 条",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "收起卡堆",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "收起卡堆",
                                        tint = tokens.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        items(groupItems, key = { it.task.id }, contentType = { "ticket_card" }) { item ->
                            val isItemFocused = focusedTaskId == item.task.id
                            val isItemDimmed = when {
                                tabHasManualFocus -> !isItemFocused
                                isTempFocusActive -> true
                                else -> false
                            }
                            CustomizableTaskTicketCard(
                                item = item,
                                timezone = settings.timezone,
                                isFocused = isItemFocused,
                                isDimmed = isItemDimmed,
                                slot2Action = settings.cardSlot2,
                                slot3Action = settings.cardSlot3,
                                onToggleFocus = { onToggleFocus(item.task.id) },
                                onClick = { onOpenTaskDetail(item.task.id) },
                                onDone = { onMarkDone(item.task.id) },
                                onExecuteCustomAction = { action -> onExecuteCustomAction(item, action) },
                                onToggleSubStep = onToggleSubStep,
                                onReopen = { onReopenTask(item.task.id) },
                                onDelete = { onDeleteTask(item.task.id) },
                                onLongPress = { onEnterMultiSelect(item.task.id) },
                                isTempFocus = false,
                                onKeycapDoubleTap = { onActivateTempFocus(item.task.id, null) },
                                enableRightSwipe = true,
                                enableLeftSwipe = true,
                                flyOutOnDefer = false,
                                todayLeftSwipeAction = effectiveLeftAction,
                                leftSwipeWheelEnabled = settings.leftSwipeWheelEnabled,
                                leftSwipeWheelSlots = effectiveWheelSlots,
                                onTodayLeftSwipeAction = { action ->
                                    onClearFocus()
                                    onTodayLeftSwipe(item, action)
                                },
                                weightPyramidEnabled = sortMode == TaskSortMode.WEIGHT_DESC,
                                tagColorConfigs = settings.tagColorConfigs,
                                nagIntervalMinutes = settings.nagIntervalMinutes,
                                quietHoursConfig = settings.quietHoursConfig
                            )
                        }
                    }
                }

                items(flatItems, key = { it.task.id }, contentType = { "ticket_card" }) { item ->
                    val isItemFocused = focusedTaskId == item.task.id
                    val isItemDimmed = when {
                        tabHasManualFocus -> !isItemFocused
                        isTempFocusActive -> true
                        else -> false
                    }
                    CustomizableTaskTicketCard(
                        item = item,
                        timezone = settings.timezone,
                        isFocused = isItemFocused,
                        isDimmed = isItemDimmed,
                        slot2Action = settings.cardSlot2,
                        slot3Action = settings.cardSlot3,
                        onToggleFocus = { onToggleFocus(item.task.id) },
                        onClick = { onOpenTaskDetail(item.task.id) },
                        onDone = { onMarkDone(item.task.id) },
                        onExecuteCustomAction = { action -> onExecuteCustomAction(item, action) },
                        onToggleSubStep = onToggleSubStep,
                        onReopen = { onReopenTask(item.task.id) },
                        onDelete = { onDeleteTask(item.task.id) },
                        onLongPress = { onEnterMultiSelect(item.task.id) },
                        isTempFocus = false,
                        onKeycapDoubleTap = { onActivateTempFocus(item.task.id, null) },
                        enableRightSwipe = true,
                        enableLeftSwipe = true,
                        flyOutOnDefer = false,
                        todayLeftSwipeAction = effectiveLeftAction,
                        leftSwipeWheelEnabled = settings.leftSwipeWheelEnabled,
                        leftSwipeWheelSlots = effectiveWheelSlots,
                        onTodayLeftSwipeAction = { action ->
                            onClearFocus()
                            onTodayLeftSwipe(item, action)
                        },
                        weightPyramidEnabled = sortMode == TaskSortMode.WEIGHT_DESC,
                        tagColorConfigs = settings.tagColorConfigs,
                        nagIntervalMinutes = settings.nagIntervalMinutes,
                        quietHoursConfig = settings.quietHoursConfig
                    )
                }
            } else {
                itemsIndexed(
                    items = orderedTicketList,
                    key = { _, it -> it.task.id },
                    contentType = { _, _ -> "ticket_card" }
                ) { itemIdx, item ->
                    val isItemFocused = !isSelectionMode && focusedTaskId == item.task.id
                    val isItemDimmed = if (isSelectionMode) false else when {
                        tabHasManualFocus -> !isItemFocused
                        isTempFocusActive -> true
                        else -> false
                    }
                    val isThisDragging = draggingTaskId == item.task.id
                    val isThisPoised = isThisDragging && !dragEngaged
                    val isThisActivelyDragging = isThisDragging && dragEngaged
                    val isOtherDragging = draggingTaskId != null && !isThisDragging && dragEngaged
                    SelectableTaskWrapper(
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                                placementSpec = if (isThisDragging) {
                                    snap()
                                } else {
                                    spring(dampingRatio = 0.86f, stiffness = 420f)
                                }
                            )
                            .onSizeChanged { sz -> measuredItemHeights[item.task.id] = sz.height },
                        taskId = item.task.id,
                        isSelectionMode = isSelectionMode,
                        isSelected = item.task.id in selectedTaskIds,
                        onToggleSelect = { onToggleSelectTask(item.task.id) },
                        onEnterMultiSelect = { onEnterMultiSelect(item.task.id) },
                        enableDragReorder = canReorderInList,
                        isPoised = isThisPoised,
                        isDragging = isThisActivelyDragging,
                        isSettling = settlingTaskId == item.task.id,
                        isOtherDragging = isOtherDragging,
                        targetDisplacementY = 0f,
                        dragOffsetYProvider = {
                            if (draggingTaskId == item.task.id) {
                                val liveOffset = tabListState.layoutInfo.visibleItemsInfo
                                    .firstOrNull { it.key == item.task.id }?.offset?.toFloat()
                                    ?: dragOriginLayoutOffsetPx
                                (dragOriginLayoutOffsetPx + dragOffsetY) - liveOffset
                            } else 0f
                        },
                        settleOffsetYProvider = { if (settlingTaskId == item.task.id) settlingOffsetY.value else 0f },
                        onDragStart = { fromNormalMode ->
                            val visibleItem = tabListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == item.task.id }
                            val spacingPx = tabListState.layoutInfo.mainAxisItemSpacing.toFloat()
                            val startIds = orderedTicketList.map { it.task.id }
                            settlingTaskId = null
                            reorderScope.launch(start = CoroutineStart.UNDISPATCHED) { settlingOffsetY.snapTo(0f) }
                            dragBaseOrderedIds = startIds
                            pendingOrderedIds = startIds
                            dragOriginLayoutOffsetPx = visibleItem?.offset?.toFloat() ?: 0f
                            draggingTaskId = item.task.id
                            dragEngaged = !fromNormalMode
                            dragMaxAbsOffsetY = 0f
                            dragOriginIndex = itemIdx
                            dragHoverIndex = itemIdx
                            dragOffsetY = 0f
                            draggedItemStepPx = (visibleItem?.size?.toFloat() ?: fallbackSwapPx) + spacingPx
                            dragStartedFromNormalMode = fromNormalMode
                        },
                        onDragDelta = { deltaY ->
                            if (draggingTaskId == item.task.id) {
                                dragOffsetY += deltaY
                                val absNet = kotlin.math.abs(dragOffsetY)
                                if (absNet > dragMaxAbsOffsetY) dragMaxAbsOffsetY = absNet
                                if (!dragEngaged && absNet >= dragEngageSlopPx) {
                                    dragEngaged = true
                                    listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                if (dragEngaged) {
                                    val newHover = computeBestHover()
                                    if (newHover != dragHoverIndex) {
                                        applyLiveHoverOrder(newHover)
                                        listView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                }
                            }
                        },
                        onDragEnd = {
                            val target = dragHoverIndex
                            val startedFromNormal = dragStartedFromNormalMode
                            val maxAbsNet = dragMaxAbsOffsetY
                            val baseIds = if (dragBaseOrderedIds.isNotEmpty()) dragBaseOrderedIds else orderedTicketList.map { it.task.id }
                            val currentLayoutTop = tabListState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.key == item.task.id }?.offset?.toFloat()
                                ?: layoutTopForId(orderedTicketList, item.task.id)
                            val releaseTranslation = (dragOriginLayoutOffsetPx + dragOffsetY) - currentLayoutTop
                            val finalOrder = baseIds.toMutableList()
                            val actualOrigin = finalOrder.indexOf(item.task.id)
                            val movedSlot = actualOrigin >= 0 && target >= 0 && target != actualOrigin
                            val enterMultiSelectOnRelease = startedFromNormal &&
                                !movedSlot &&
                                maxAbsNet < multiSelectReleaseTolerancePx
                            if (movedSlot) {
                                val moved = finalOrder.removeAt(actualOrigin)
                                val safeTarget = target.coerceIn(0, finalOrder.size)
                                finalOrder.add(safeTarget, moved)
                                val belowId = finalOrder.getOrNull(safeTarget + 1)
                                val aboveId = finalOrder.getOrNull(safeTarget - 1)
                                pendingOrderedIds = finalOrder.toList()
                                onReorderTask(item.task.id, aboveId, belowId)
                            } else {
                                pendingOrderedIds = null
                            }
                            draggingTaskId = null
                            dragEngaged = false
                            dragMaxAbsOffsetY = 0f
                            dragOriginIndex = -1
                            dragHoverIndex = -1
                            dragOffsetY = 0f
                            draggedItemStepPx = 0f
                            dragStartedFromNormalMode = false
                            dragBaseOrderedIds = emptyList()
                            if (!enterMultiSelectOnRelease && kotlin.math.abs(releaseTranslation) > 0.5f && !tabReduceMotion) {
                                val settleId = item.task.id
                                settlingTaskId = settleId
                                reorderScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    settlingOffsetY.snapTo(releaseTranslation)
                                    settlingOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f)
                                    )
                                    if (settlingTaskId == settleId) settlingTaskId = null
                                }
                            }
                            if (movedSlot) {
                                val expectedOrder = finalOrder.toList()
                                reorderScope.launch {
                                    delay(650L)
                                    if (pendingOrderedIds == expectedOrder) pendingOrderedIds = null
                                }
                            } else if (enterMultiSelectOnRelease) {
                                // 正常态长按原地松手（28dp 高容错且未换位）→ 必进多选并勾选该卡，绝不因拇指微颤扑空
                                onEnterMultiSelect(item.task.id)
                            }
                        },
                        onDragCancel = {
                            val revertLayoutTop = layoutTopForId(tabRemainingList, item.task.id)
                            val cancelTranslation = (dragOriginLayoutOffsetPx + dragOffsetY) - revertLayoutTop
                            pendingOrderedIds = null
                            draggingTaskId = null
                            dragEngaged = false
                            dragMaxAbsOffsetY = 0f
                            dragOriginIndex = -1
                            dragHoverIndex = -1
                            dragOffsetY = 0f
                            draggedItemStepPx = 0f
                            dragStartedFromNormalMode = false
                            dragBaseOrderedIds = emptyList()
                            if (kotlin.math.abs(cancelTranslation) > 0.5f && !tabReduceMotion) {
                                val settleId = item.task.id
                                settlingTaskId = settleId
                                reorderScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    settlingOffsetY.snapTo(cancelTranslation)
                                    settlingOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f)
                                    )
                                    if (settlingTaskId == settleId) settlingTaskId = null
                                }
                            }
                        }
                    ) {
                        val deltaW = aiReorderFeedback?.weightDeltas?.get(item.task.id)
                        val timeMoved = aiReorderFeedback?.timeChangedIds?.contains(item.task.id) == true
                        Box(modifier = Modifier.fillMaxWidth()) {
                            CustomizableTaskTicketCard(
                                item = item,
                                timezone = settings.timezone,
                                isFocused = isItemFocused,
                                isDimmed = isItemDimmed,
                                slot2Action = settings.cardSlot2,
                                slot3Action = settings.cardSlot3,
                                onToggleFocus = { onToggleFocus(item.task.id) },
                                onClick = { onOpenTaskDetail(item.task.id) },
                                onDone = { onMarkDone(item.task.id) },
                                onExecuteCustomAction = { action -> onExecuteCustomAction(item, action) },
                                onToggleSubStep = onToggleSubStep,
                                onReopen = { onReopenTask(item.task.id) },
                                onDelete = { onDeleteTask(item.task.id) },
                                onLongPress = if (canReorderInList) null else { { onEnterMultiSelect(item.task.id) } },
                                isTempFocus = false,
                                onKeycapDoubleTap = { onActivateTempFocus(item.task.id, null) },
                                enableRightSwipe = allowRightSwipeComplete,
                                enableLeftSwipe = tab != FocusTab.DONE_AND_ARCHIVED,
                                suppressHorizontalSwipe = isThisDragging,
                                flyOutOnDefer = tab == FocusTab.TODAY_AND_OVERDUE,
                                todayLeftSwipeAction = if (tab != FocusTab.DONE_AND_ARCHIVED) effectiveLeftAction else TodayLeftSwipeAction.DISABLED,
                                leftSwipeWheelEnabled = settings.leftSwipeWheelEnabled,
                                leftSwipeWheelSlots = effectiveWheelSlots,
                                onTodayLeftSwipeAction = if (tab != FocusTab.DONE_AND_ARCHIVED) {
                                    { action ->
                                        onClearFocus()
                                        onTodayLeftSwipe(item, action)
                                    }
                                } else null,
                                weightPyramidEnabled = sortMode == TaskSortMode.WEIGHT_DESC && tab != FocusTab.DONE_AND_ARCHIVED && !isSelectionMode,
                                tagColorConfigs = settings.tagColorConfigs,
                                nagIntervalMinutes = settings.nagIntervalMinutes,
                                quietHoursConfig = settings.quietHoursConfig,
                                onSplitIntoTasks = if (item.subSteps.isNotEmpty()) {
                                    { onSplitProjectTask(item.task.id) }
                                } else null
                            )
                            if ((deltaW != null || timeMoved) && tab != FocusTab.DONE_AND_ARCHIVED && !isSelectionMode) {
                                val deltaLabel = buildString {
                                    if (deltaW != null && deltaW > 0) append("↑+$deltaW")
                                    else if (deltaW != null && deltaW < 0) append("↓$deltaW")
                                    if (timeMoved) {
                                        if (isNotEmpty()) append(" · ")
                                        append("已错峰")
                                    }
                                }
                                val badgeColor = when {
                                    deltaW != null && deltaW > 0 -> tokens.semanticUrgent
                                    deltaW != null && deltaW < 0 -> tokens.semanticGreen
                                    else -> tokens.accentBlue
                                }
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .zIndex(2f)
                                        .padding(top = 5.dp, end = 82.dp),
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeColor.copy(alpha = if (tokens.isDark) 0.24f else 0.14f),
                                    border = BorderStroke(0.6.dp, badgeColor.copy(alpha = 0.50f)),
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = deltaLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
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

/**
 * 方案 4A：Wallet 票夹式标签收纳卡堆（错层双底卡露边 + 首条高优任务预览 + 数量角标，轻点原地展开）
 */
@Composable
private fun TagTaskStackCard(
    tagName: String,
    items: List<TaskWithSubSteps>,
    timezone: String,
    tagColorConfig: com.hemon.taskbrain.data.settings.TagColorConfig?,
    onExpand: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val topTask = items.first().task
    val autoColored = tagColorConfig?.autoColor ?: true
    val accentColor = remember(tagName, tagColorConfig, autoColored, tokens.isDark) {
        if (autoColored) {
            Color(tagColorConfig?.resolveColorHex(tokens.isDark) ?: TagColorSpectrum.fallbackColorHex(tagName, tokens.isDark))
        } else {
            tokens.textSecondary
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onExpand)
            .padding(bottom = 10.dp)
    ) {
        // 第三层错位底票
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 14.dp)
                .graphicsLayer { translationY = 10.dp.toPx() }
                .clip(RoundedCornerShape(19.dp))
                .background(tokens.surfaceCard.copy(alpha = if (tokens.isDark) 0.42f else 0.56f))
                .border(0.7.dp, accentColor.copy(alpha = 0.20f), RoundedCornerShape(19.dp))
        )
        // 第二层错位底票
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 7.dp)
                .graphicsLayer { translationY = 5.dp.toPx() }
                .clip(RoundedCornerShape(19.dp))
                .background(tokens.surfaceCard.copy(alpha = if (tokens.isDark) 0.68f else 0.78f))
                .border(0.75.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(19.dp))
        )
        // 顶层主票面
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (tokens.isDark) 7.dp else 9.dp,
                    shape = RoundedCornerShape(19.dp),
                    ambientColor = tokens.shadowAmbient,
                    spotColor = tokens.shadowContact
                )
                .clip(RoundedCornerShape(19.dp))
                .background(
                    if (tokens.isDark) {
                        Brush.verticalGradient(listOf(Color(0xB810141F), Color(0xCE080B12)))
                    } else {
                        Brush.verticalGradient(listOf(tokens.surfaceCardStart, tokens.surfaceCardEnd))
                    }
                )
                .border(0.9.dp, accentColor.copy(alpha = if (tokens.isDark) 0.42f else 0.34f), RoundedCornerShape(19.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = if (tokens.isDark) 0.20f else 0.13f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "#$tagName",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                    Text(
                        text = "${items.size} 条待办",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = tokens.textSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "展开",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "展开卡堆",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = topTask.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val secondTitle = items.getOrNull(1)?.task?.title
            Text(
                text = if (secondTitle != null) {
                    "下一条：$secondTitle"
                } else {
                    com.hemon.taskbrain.util.TimeUtils.formatFriendly(topTask.remindAtMillis, timezone)
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Immutable
private data class CalendarDayCell(
    val date: LocalDate,
    val dayText: String,
    val hasTodo: Boolean,
    val todoMaxWeight: Int,
    val isCustomHoliday: Boolean,
    val isToday: Boolean
)

private val CalendarWeekdayLabels = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
private fun CalendarSectionContent(
    calendarIndex: CalendarIndex,
    settings: SettingsState,
    nowMillis: Long,
    todayDate: LocalDate,
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    focusedTaskId: Long?,
    isActive: Boolean,
    onToggleFocus: (Long) -> Unit,
    onChangeMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onToggleHoliday: (String) -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onExecuteCustomAction: (TaskWithSubSteps, CardQuickAction) -> Unit,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onActivateTempFocus: (Long, Int?) -> Unit,
    onClearTempFocus: () -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val listState = rememberLazyListState()
    val customHolidaySet = remember(settings.customHolidays) { settings.customHolidays.toHashSet() }

    // 月份格子模型一次性构建：组合阶段零 LocalDate 创建、零 maxOfOrNull、零字符串转 ISO
    val calendarWeeks: List<List<CalendarDayCell?>> = remember(
        visibleMonth,
        todayDate,
        calendarIndex.todoMaxWeightByDate,
        customHolidaySet
    ) {
        val leadingBlanks = (visibleMonth.atDay(1).dayOfWeek.value - 1).coerceIn(0, 6)
        val daysInMonth = visibleMonth.lengthOfMonth()
        val cells = ArrayList<CalendarDayCell?>(42)
        repeat(leadingBlanks) { cells.add(null) }
        for (dayNum in 1..daysInMonth) {
            val date = visibleMonth.atDay(dayNum)
            val maxTodoWeight = calendarIndex.todoMaxWeightByDate[date]
            cells.add(
                CalendarDayCell(
                    date = date,
                    dayText = dayNum.toString(),
                    hasTodo = maxTodoWeight != null,
                    todoMaxWeight = maxTodoWeight ?: 0,
                    isCustomHoliday = date.toString() in customHolidaySet,
                    isToday = date == todayDate
                )
            )
        }
        while (cells.size % 7 != 0) cells.add(null)
        cells.chunked(7)
    }

    // O(1) 查表读取已排好序的当日任务，点击日期不再全表过滤排序
    val selectedDayTasks = remember(calendarIndex, selectedDate) {
        calendarIndex.tasksByDate[selectedDate].orEmpty()
    }

    val monthTitle = remember(visibleMonth) {
        visibleMonth.format(DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA))
    }

    LaunchedEffect(isActive, focusedTaskId) {
        if (!isActive) return@LaunchedEffect
        val targetId = focusedTaskId ?: return@LaunchedEffect
        delay(175)
        val layoutInfo = listState.layoutInfo
        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == targetId } ?: return@LaunchedEffect
        val overflowBottom = (itemInfo.offset + itemInfo.size) - (layoutInfo.viewportEndOffset - 24)
        if (overflowBottom > 0) {
            listState.animateScrollBy(
                value = overflowBottom.toFloat(),
                animationSpec = tween(durationMillis = 180)
            )
        }
    }

    val hasFocus = focusedTaskId != null && selectedDayTasks.any { it.task.id == focusedTaskId }
    val calView = LocalView.current
    val calDensity = LocalDensity.current
    val monthSwipeThresholdPx = remember(calDensity) { with(calDensity) { 52.dp.toPx() } }
    val latestOnChangeMonth by rememberUpdatedState(onChangeMonth)
    var calSwipeAccum by remember { mutableFloatStateOf(0f) }
    val selectedIso = remember(selectedDate) { selectedDate.toString() }
    val isSelectedHoliday = selectedIso in customHolidaySet
    val weekdayLabelStyle = MaterialTheme.typography.labelSmall
    val activeCalTempFocusId = remember(settings.tempFocusTaskId, settings.tempFocusUntilMillis, nowMillis) {
        if (settings.hasActiveTempFocus(nowMillis)) settings.tempFocusTaskId else null
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "calendar_card") {
            ObsidianCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(visibleMonth, monthSwipeThresholdPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { calSwipeAccum = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                if (!change.isConsumed) {
                                    calSwipeAccum += dragAmount
                                }
                            },
                            onDragEnd = {
                                if (calSwipeAccum <= -monthSwipeThresholdPx) {
                                    calView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    latestOnChangeMonth(visibleMonth.plusMonths(1))
                                } else if (calSwipeAccum >= monthSwipeThresholdPx) {
                                    calView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    latestOnChangeMonth(visibleMonth.minusMonths(1))
                                }
                                calSwipeAccum = 0f
                            },
                            onDragCancel = { calSwipeAccum = 0f }
                        )
                    },
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onChangeMonth(visibleMonth.minusMonths(1)) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ChevronLeft, "上月", tint = tokens.textSecondary)
                        }
                        Text(monthTitle, style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                        IconButton(onClick = { onChangeMonth(visibleMonth.plusMonths(1)) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ChevronRight, "下月", tint = tokens.textSecondary)
                        }
                    }

                    BorderlessFilterItem(
                        label = "回今天",
                        selected = selectedDate == todayDate && visibleMonth == YearMonth.from(todayDate),
                        onClick = { onSelectDate(todayDate) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    CalendarWeekdayLabels.forEach { w ->
                        Text(
                            text = w,
                            style = weekdayLabelStyle,
                            color = tokens.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    calendarWeeks.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            week.forEach { cell ->
                                if (cell != null) {
                                    CalendarDayCellItem(
                                        cell = cell,
                                        isSelected = cell.date == selectedDate,
                                        onSelectDate = onSelectDate,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "calendar_day_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, start = 2.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日 · ${selectedDayTasks.size} 项安排",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                Box(
                    modifier = Modifier
                        .bounceClick { onToggleHoliday(selectedIso) }
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isSelectedHoliday) tokens.semanticWarning.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                            else tokens.surfaceSubtle
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (isSelectedHoliday) "已设节假日 ×" else "设为节假日",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelectedHoliday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelectedHoliday) tokens.semanticWarning else tokens.textSecondary
                    )
                }
            }
        }

        if (selectedDayTasks.isEmpty()) {
            item(key = "calendar_empty") {
                ObsidianCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
                    Text(
                        text = "这一天无安排",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            items(selectedDayTasks, key = { it.task.id }, contentType = { "calendar_task_card" }) { item ->
                val isItemFocused = focusedTaskId == item.task.id
                val isItemTempFocus = activeCalTempFocusId == item.task.id
                CustomizableTaskTicketCard(
                    item = item,
                    timezone = settings.timezone,
                    isFocused = isItemFocused,
                    isDimmed = hasFocus && !isItemFocused,
                    slot2Action = settings.cardSlot2,
                    slot3Action = settings.cardSlot3,
                    onToggleFocus = { onToggleFocus(item.task.id) },
                    onClick = { onOpenTaskDetail(item.task.id) },
                    onDone = { onMarkDone(item.task.id) },
                    onExecuteCustomAction = { action -> onExecuteCustomAction(item, action) },
                    onToggleSubStep = onToggleSubStep,
                    onReopen = { onReopenTask(item.task.id) },
                    onDelete = { onDeleteTask(item.task.id) },
                    isTempFocus = isItemTempFocus,
                    onKeycapDoubleTap = {
                        if (isItemTempFocus) onClearTempFocus()
                        else onActivateTempFocus(item.task.id, null)
                    },
                    tagColorConfigs = settings.tagColorConfigs,
                    nagIntervalMinutes = settings.nagIntervalMinutes,
                    quietHoursConfig = settings.quietHoursConfig
                )
            }
        }
    }
}

/**
 * 轻量日期格：仅 Box + Text 两层节点；背景圆角与任务圆点在同一次 drawBehind 内绘制，
 * 不使用 clip、内层 Column、Spacer 或圆点 Box，非节假日无需角标 Text。
 */
@Composable
private fun CalendarDayCellItem(
    cell: CalendarDayCell,
    isSelected: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = when {
        isSelected && !tokens.isDark -> Color(0xFF181C24)
        isSelected && tokens.isDark -> tokens.accentBlue.copy(alpha = 0.24f)
        cell.isToday -> tokens.stampColor.copy(alpha = if (tokens.isDark) 0.16f else 0.10f)
        cell.isCustomHoliday -> tokens.semanticWarning.copy(alpha = if (tokens.isDark) 0.16f else 0.12f)
        else -> tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.40f else 0.65f)
    }
    val textColor = when {
        isSelected && !tokens.isDark -> Color.White
        isSelected && tokens.isDark -> tokens.accentBlue
        cell.isToday -> tokens.stampColor
        else -> tokens.textPrimary
    }
    val dotColor = if (isSelected && !tokens.isDark) Color.White else tokens.weightAccent(cell.todoMaxWeight)
    val labelMedium = MaterialTheme.typography.labelMedium
    val labelSmall = MaterialTheme.typography.labelSmall
    val dayNumberStyle = remember(labelMedium) { labelMedium.copy(fontFeatureSettings = "tnum") }
    val holidayTextStyle = remember(labelSmall) { labelSmall.copy(fontSize = 8.5.sp) }
    val density = LocalDensity.current
    val cornerRadiusPx = remember(density) { with(density) { 12.dp.toPx() } }
    val dotRadiusPx = remember(density) { with(density) { 2.5.dp.toPx() } }
    val dotOffsetYPx = remember(density) { with(density) { 9.dp.toPx() } }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .drawBehind {
                drawRoundRect(
                    color = bgColor,
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                )
                if (cell.hasTodo) {
                    drawCircle(
                        color = dotColor,
                        radius = dotRadiusPx,
                        center = Offset(size.width * 0.5f, size.height * 0.5f + dotOffsetYPx)
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onSelectDate(cell.date) }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (cell.isCustomHoliday) {
            Text(
                text = "休",
                style = holidayTextStyle,
                fontWeight = FontWeight.Bold,
                color = if (isSelected && !tokens.isDark) Color(0xFFFFD8A8) else tokens.semanticWarning,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 3.dp)
            )
        }
        Text(
            text = cell.dayText,
            style = dayNumberStyle,
            fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            modifier = if (cell.hasTodo) Modifier.padding(bottom = 7.dp) else Modifier
        )
    }
}

/**
 * 彻底去硬框的轻量筛选文字项：
 * 选中态呈现 Apple 原生微凸白瓷/水滴小底（绝不用刺眼实心荧光蓝），未选中态完全无底无框！
 */
@Composable
private fun SelectableTaskWrapper(
    taskId: Long,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    modifier: Modifier = Modifier,
    onEnterMultiSelect: () -> Unit = {},
    enableDragReorder: Boolean = false,
    isPoised: Boolean = false,
    isDragging: Boolean = false,
    isSettling: Boolean = false,
    isOtherDragging: Boolean = false,
    targetDisplacementY: Float = 0f,
    dragOffsetYProvider: () -> Float = { 0f },
    settleOffsetYProvider: () -> Float = { 0f },
    onDragStart: (fromNormalMode: Boolean) -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val auroraState = LocalAuroraAccentState.current
    val reduceMotion = rememberReduceMotion()
    val view = LocalView.current
    val latestIsSelectionMode by rememberUpdatedState(isSelectionMode)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)
    val latestOnToggleSelect by rememberUpdatedState(onToggleSelect)

    val liftScaleState = animateFloatAsState(
        targetValue = when {
            reduceMotion -> 1f
            isDragging -> 1.032f
            isPoised -> 1.015f
            isOtherDragging -> 0.992f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 480f),
        label = "dragLiftScale"
    )
    val dimAlphaState = animateFloatAsState(
        targetValue = if (isOtherDragging) 0.96f else 1f,
        animationSpec = tween(durationMillis = TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut),
        label = "dragDimAlpha"
    )
    val animatedDisplacementYState = animateFloatAsState(
        targetValue = targetDisplacementY,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)
        } else {
            spring(dampingRatio = 0.82f, stiffness = 440f)
        },
        label = "dragSqueezeDisplacement"
    )
    // 仅在正式拖拽中且未开启减弱动效时启用原生满刷极光流光相位（纯绘制层驱动，零重组）
    val flowPhaseState = if (isDragging && !reduceMotion) {
        rememberInfiniteTransition(label = "dragAuroraFlow").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dragAuroraPhase"
        )
    } else null

    Row(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging || isPoised) 12f else if (isSettling) 10f else 0f)
            .graphicsLayer {
                // 仅在渲染层读取位移、缩放与透明度，手指滑动及兄弟卡让位全程零重组
                translationY = when {
                    isDragging || isPoised -> dragOffsetYProvider()
                    isSettling -> settleOffsetYProvider()
                    else -> animatedDisplacementYState.value
                }
                scaleX = liftScaleState.value
                scaleY = liftScaleState.value
                alpha = dimAlphaState.value
                shadowElevation = when {
                    isDragging || isSettling -> 20.dp.toPx()
                    isPoised -> 8.dp.toPx()
                    else -> 0f
                }
                shape = RoundedCornerShape(20.dp)
                clip = false
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isSelectionMode) 10.dp else 0.dp)
    ) {
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .bounceClick(onClick = onToggleSelect)
                    .clip(CircleShape)
                    .background(if (isSelected) tokens.accentBlue else Color.Transparent)
                    .border(
                        width = if (isSelected) 0.dp else 1.5.dp,
                        color = if (isSelected) Color.Transparent else tokens.textMuted,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "已选中",
                        tint = tokens.onAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .then(
                    // 方案 A：长按微浮就绪（不压暗邻卡、带轻提示）；原地松手（28dp高容错）必进多选；拖走超 18dp 无缝切入全量拖拽排序
                    if (enableDragReorder) {
                        Modifier.pointerInput(taskId, enableDragReorder) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    val startedFromNormal = !latestIsSelectionMode
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    latestOnDragStart(startedFromNormal)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    latestOnDragDelta(dragAmount.y)
                                },
                                onDragEnd = { latestOnDragEnd() },
                                onDragCancel = { latestOnDragCancel() }
                            )
                        }
                    } else Modifier
                )
                .then(
                    when {
                        isDragging -> Modifier.drawWithCache {
                            val r = 19.dp.toPx()
                            val cr = CornerRadius(r, r)
                            val center = Offset(size.width * 0.5f, size.height * 0.5f)
                            val outerStroke = Stroke(width = 4.5.dp.toPx())
                            val innerStroke = Stroke(width = 1.8.dp.toPx())
                            onDrawWithContent {
                                drawContent()
                                val aurora = auroraState.value
                                val phase = flowPhaseState?.value ?: 0f
                                val (c1, c2, c3) = sampleAuroraHuePalette(phase, isDark = tokens.isDark)
                                val (_, _, c4) = sampleAuroraHuePalette((phase + 0.45f) % 1f, isDark = tokens.isDark)
                                drawRoundRect(
                                    brush = Brush.sweepGradient(
                                        colorStops = arrayOf(
                                            0.00f to aurora.copy(alpha = 0.42f),
                                            0.25f to c1.copy(alpha = 0.36f),
                                            0.50f to c2.copy(alpha = 0.40f),
                                            0.75f to c4.copy(alpha = 0.38f),
                                            1.00f to aurora.copy(alpha = 0.42f)
                                        ),
                                        center = center
                                    ),
                                    cornerRadius = cr,
                                    style = outerStroke
                                )
                                drawRoundRect(
                                    brush = Brush.sweepGradient(
                                        colorStops = arrayOf(
                                            0.00f to aurora.copy(alpha = 0.96f),
                                            0.25f to c1.copy(alpha = 0.92f),
                                            0.50f to c3.copy(alpha = 0.95f),
                                            0.75f to c4.copy(alpha = 0.90f),
                                            1.00f to aurora.copy(alpha = 0.96f)
                                        ),
                                        center = center
                                    ),
                                    cornerRadius = cr,
                                    style = innerStroke
                                )
                            }
                        }
                        isPoised -> Modifier.drawWithCache {
                            val r = 19.dp.toPx()
                            val cr = CornerRadius(r, r)
                            val stroke = Stroke(width = 1.6.dp.toPx())
                            val rimColor = tokens.accentBlue.copy(alpha = 0.78f)
                            onDrawWithContent {
                                drawContent()
                                drawRoundRect(
                                    color = rimColor,
                                    cornerRadius = cr,
                                    style = stroke
                                )
                            }
                        }
                        else -> Modifier
                    }
                )
        ) {
            content()
            // 长按就绪微提示胶囊（独立 Composable 脱离外层 RowScope，避免 @LayoutScopeMarker 冲突）
            PoisedDragHintPill(
                visible = isPoised && !isSelectionMode,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 5.dp)
            )
            // 多选模式下拦截整张卡片单击，直接切换选中态
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { latestOnToggleSelect() }
                        )
                )
            }
        }
        // 通道二：多选态右侧 ≡ 手柄扩出 44×48dp 隐形热区，0ms 按住即拖（无需二次长按）
        if (isSelectionMode && enableDragReorder) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 48.dp)
                    .pointerInput(taskId, enableDragReorder) {
                        detectDragGestures(
                            onDragStart = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                latestOnDragStart(false)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                latestOnDragDelta(dragAmount.y)
                            },
                            onDragEnd = { latestOnDragEnd() },
                            onDragCancel = { latestOnDragCancel() }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = "按住拖拽排序",
                    tint = if (isDragging) auroraState.value else tokens.textMuted.copy(alpha = 0.68f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PoisedDragHintPill(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = 90, easing = TaskBrainMotion.EaseOut)),
        exit = fadeOut(tween(durationMillis = 70, easing = TaskBrainMotion.EaseOut)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (tokens.isDark) Color(0xE6151B27) else Color(0xEBFFFFFF),
            border = BorderStroke(0.8.dp, tokens.accentBlue.copy(alpha = 0.45f)),
            shadowElevation = 4.dp
        ) {
            Text(
                text = "松手多选 · 上下拖排序",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = tokens.accentBlue,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun BorderlessFilterItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val tokens = LocalTaskBrainTokens.current
    val bgModifier = if (selected) {
        Modifier
            .shadow(
                elevation = if (tokens.isDark) 3.dp else 5.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = tokens.shadowAmbient,
                spotColor = tokens.shadowContact
            )
            .clip(RoundedCornerShape(999.dp))
            .background(if (tokens.isDark) Color.White.copy(alpha = 0.12f) else tokens.surfaceCard)
    } else {
        Modifier.clip(RoundedCornerShape(999.dp))
    }

    Row(
        modifier = Modifier
            .bounceClick(onClick = onClick)
            .then(bgModifier)
            .padding(horizontal = if (selected) 10.dp else 7.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) tokens.textPrimary else tokens.textMuted,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) tokens.textPrimary else tokens.textSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * 快速改期同窗口底部抽屉（替代窄 AlertDialog，内联下拉月历宽敞舒展、滑入滑出零掉帧）
 */
@Composable
private fun QuickPickTimeSheet(
    target: TaskWithSubSteps?,
    timezone: String,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    var cachedTarget by remember { mutableStateOf(target) }
    if (target != null) {
        cachedTarget = target
    }
    val active = cachedTarget

    ObsidianInWindowBottomSheet(
        visible = target != null,
        onDismiss = onDismiss,
        containerColor = tokens.surfaceCardElevated
    ) { _ ->
        if (active != null) {
            var timeText by remember(active.task.id, active.task.remindAtMillis) {
                mutableStateOf(TimeUtils.formatDateTime(active.task.remindAtMillis, timezone))
            }
            var pickerExpanded by remember(active.task.id) { mutableStateOf(true) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianIconSquircle(
                        icon = Icons.Default.Schedule,
                        tint = tokens.accentBlue,
                        size = 36.dp,
                        iconSize = 19.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "快速改期",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = active.task.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .bounceClick(onClick = onDismiss),
                        shape = CircleShape,
                        color = tokens.surfaceSubtle,
                        border = BorderStroke(0.75.dp, tokens.rimBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "关闭",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        BorderlessFilterItem("+30m", true, {
                            timeText = TimeUtils.formatDateTime(System.currentTimeMillis() + 30 * 60_000L, timezone)
                        })
                    }
                    item {
                        BorderlessFilterItem("+2h", true, {
                            timeText = TimeUtils.formatDateTime(System.currentTimeMillis() + 120 * 60_000L, timezone)
                        })
                    }
                    item {
                        BorderlessFilterItem("今晚20:00", true, {
                            timeText = TimeUtils.formatDateTime(TimeUtils.computeTonight20(timezone), timezone)
                        })
                    }
                    item {
                        BorderlessFilterItem("明早9:30", true, {
                            timeText = TimeUtils.formatDateTime(TimeUtils.computeNextMorning930(timezone), timezone)
                        })
                    }
                }

                ObsidianDateTimeDropdownField(
                    label = "提醒时间",
                    value = timeText,
                    placeholder = "点击选择提醒日期与时间",
                    timezone = timezone,
                    expanded = pickerExpanded,
                    allowClear = false,
                    onToggleExpand = { pickerExpanded = !pickerExpanded },
                    onSelectDateTime = { timeText = it },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(0.85f)
                            .bounceClick(onClick = onDismiss),
                        shape = RoundedCornerShape(999.dp),
                        color = tokens.surfaceSubtle,
                        border = BorderStroke(0.75.dp, tokens.rimBorderStrong)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("取消", color = tokens.textSecondary, fontWeight = FontWeight.Medium)
                        }
                    }
                    Button(
                        onClick = { onConfirm(active.task.id, timeText) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentBlue,
                            contentColor = tokens.onAccent
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("确认改期", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** 非激活常驻分区屏蔽触摸穿透（Initial 阶段消费按压事件），不影响激活分区手势与拖拽 */
private fun Modifier.blockInactiveSection(blocked: Boolean): Modifier = pointerInput(blocked) {
    if (!blocked) return@pointerInput
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach { change ->
                if (change.pressed || change.previousPressed) change.consume()
            }
        }
    }
}

private fun taskComparator(mode: TaskSortMode): Comparator<TaskWithSubSteps> {
    return when (mode) {
        TaskSortMode.WEIGHT_DESC -> compareByDescending<TaskWithSubSteps> { it.task.isPinned }
            .thenByDescending { it.task.weight }
            .thenBy { it.task.remindAtMillis }
        TaskSortMode.REMIND_ASC -> compareByDescending<TaskWithSubSteps> { it.task.isPinned }
            .thenBy { it.task.remindAtMillis }
            .thenByDescending { it.task.weight }
    }
}

/** 智能推导项目默认名：优先取各卡标题的公共前缀，避免过长或空名 */
private fun defaultMergeProjectTitle(items: List<TaskWithSubSteps>): String {
    if (items.isEmpty()) return ""
    val titles = items.map { it.task.title.trim() }.filter { it.isNotEmpty() }
    if (titles.isEmpty()) return "新项目"
    var prefix = titles.first()
    for (t in titles.drop(1)) {
        val commonLen = prefix.zip(t).takeWhile { (a, b) -> a == b }.count()
        prefix = prefix.substring(0, commonLen)
        if (prefix.isEmpty()) break
    }
    val cleanedPrefix = prefix.trimEnd { ch -> !ch.isLetterOrDigit() && ch.code !in 0x4E00..0x9FFF }
    return when {
        cleanedPrefix.length in 2..18 -> cleanedPrefix
        else -> titles.first().take(14)
    }
}

/** 合并卡片为项目面板：纵向紧凑布局（无横向滚动），一次设置项目名称与统一提醒时间 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MergeProjectSheet(
    visible: Boolean,
    candidates: List<TaskWithSubSteps>,
    timezone: String,
    onDismiss: () -> Unit,
    onConfirm: (orderedIds: List<Long>, title: String, remindMillis: Long) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val focusManager = LocalFocusManager.current
    val idsKey = remember(candidates) { candidates.joinToString(",") { it.task.id.toString() } }
    val earliestRemind = remember(candidates) {
        candidates.minOfOrNull { it.task.remindAtMillis } ?: (System.currentTimeMillis() + 3600_000L)
    }
    var titleText by remember(idsKey, visible) { mutableStateOf(defaultMergeProjectTitle(candidates)) }
    var timeText by remember(idsKey, visible) {
        mutableStateOf(TimeUtils.formatDateTime(earliestRemind, timezone))
    }
    var pickerExpanded by remember(idsKey, visible) { mutableStateOf(false) }
    val selectedChipBg = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f)

    ObsidianInWindowBottomSheet(
        visible = visible,
        onDismiss = {
            focusManager.clearFocus()
            onDismiss()
        },
        containerColor = tokens.surfaceCardElevated,
        maxHeightFraction = 0.90f
    ) { requestClose ->
        val dismissCleanly = {
            focusManager.clearFocus()
            requestClose()
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ObsidianIconSquircle(
                    icon = Icons.Default.Merge,
                    tint = tokens.accentBlue,
                    size = 38.dp,
                    iconSize = 20.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "合并为项目",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "共 ${candidates.size} 张卡片收拢为 1 个项目，统一时间、标签与进度",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .bounceClick(onClick = dismissCleanly),
                    shape = CircleShape,
                    color = tokens.surfaceSubtle,
                    border = BorderStroke(0.75.dp, tokens.rimBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            ObsidianTextField(
                value = titleText,
                onValueChange = { titleText = it },
                label = "项目名称",
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "统一提醒时间",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val chipItem: @Composable (String, Long) -> Unit = { label, targetMillis ->
                        val formatted = remember(targetMillis, timezone) { TimeUtils.formatDateTime(targetMillis, timezone) }
                        val active = timeText == formatted
                        Box(
                            modifier = Modifier
                                .bounceClick { timeText = formatted }
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) selectedChipBg else tokens.surfaceSubtle)
                                .border(
                                    0.75.dp,
                                    if (active) tokens.accentBlue.copy(alpha = 0.45f) else tokens.rimBorder,
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = if (active) tokens.accentBlue else tokens.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    chipItem("最早提醒", earliestRemind)
                    chipItem("今晚 20:00", TimeUtils.computeTonight20(timezone))
                    chipItem("明早 9:30", TimeUtils.computeNextMorning930(timezone))
                }
            }

            ObsidianDateTimeDropdownField(
                label = "自定义提醒日期与时间",
                value = timeText,
                placeholder = "点击选择提醒日期与时间",
                timezone = timezone,
                expanded = pickerExpanded,
                allowClear = false,
                onToggleExpand = { pickerExpanded = !pickerExpanded },
                onSelectDateTime = { timeText = it },
                modifier = Modifier.fillMaxWidth()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.surfaceSubtle.copy(alpha = 0.75f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val previewItems = candidates.take(3)
                previewItems.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(tokens.textMuted)
                        )
                        Text(
                            text = item.task.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = if (candidates.size > 3) "… 以及其余 ${candidates.size - 3} 项，合并后可在卡片上展开勾选，也可随时拆回独立卡片"
                    else "合并后原卡转为项目步骤，可随时一键「拆为卡片」",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = tokens.textMuted
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(0.85f)
                        .bounceClick(onClick = dismissCleanly),
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.surfaceSubtle,
                    border = BorderStroke(0.75.dp, tokens.rimBorderStrong)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("取消", color = tokens.textSecondary, fontWeight = FontWeight.Medium)
                    }
                }
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        val parsed = TimeUtils.parseDateTimeMillis(timeText, timezone) ?: earliestRemind
                        onConfirm(candidates.map { it.task.id }, titleText.trim(), parsed)
                    },
                    enabled = candidates.size >= 2,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentBlue,
                        contentColor = tokens.onAccent
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1.5f)
                ) {
                    Text("合并为项目", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
