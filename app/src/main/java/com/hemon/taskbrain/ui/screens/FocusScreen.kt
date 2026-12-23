package com.hemon.taskbrain.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.ui.components.ArtisticProgressTicket
import com.hemon.taskbrain.ui.components.CustomizableTaskTicketCard
import com.hemon.taskbrain.ui.components.MetallicSpotlightTaskCard
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.PermanentQuickCaptureBar
import com.hemon.taskbrain.ui.components.TaskBrainCanvas
import com.hemon.taskbrain.ui.components.TopViewSegmentedSwitcher
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.liquidGlassSurface
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.viewmodel.CaptureBarUiState
import com.hemon.taskbrain.ui.viewmodel.FocusTab
import com.hemon.taskbrain.ui.viewmodel.TaskSortMode
import com.hemon.taskbrain.ui.viewmodel.TopSection
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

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
    topSection: TopSection,
    selectedTab: FocusTab,
    sortMode: TaskSortMode,
    selectedTag: String?,
    searchActive: Boolean,
    searchQuery: String,
    captureBarState: CaptureBarUiState,
    pickTimeTarget: TaskWithSubSteps?,
    onSelectTopSection: (TopSection) -> Unit,
    onSelectTab: (FocusTab) -> Unit,
    onToggleSort: () -> Unit,
    onToggleTag: (String?) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onOpenRescueMode: () -> Unit,
    onMarkDone: (Long) -> Unit,
    onExecuteCustomAction: (TaskWithSubSteps, CardQuickAction) -> Unit,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onActivateTempFocus: (Long, Int?) -> Unit,
    onClearTempFocus: () -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onArchiveOverdueLowPriority: () -> Unit,
    onCreateManualTask: (String, String, String, Int, String, String, String, String, Boolean) -> Unit,
    onCaptureTextChange: (String) -> Unit,
    onToggleCaptureTopPriority: () -> Unit,
    onRequestVoice: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestGallery: () -> Unit,
    onRemoveCaptureImage: (Uri) -> Unit,
    onSubmitCapture: () -> Unit,
    onCancelAnalyze: () -> Unit,
    onDismissPickTime: () -> Unit,
    onApplyPickedTime: (Long, String) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    var liveNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(settings.tempFocusTaskId, settings.tempFocusUntilMillis) {
        liveNowMillis = System.currentTimeMillis()
        while (settings.tempFocusTaskId != null && settings.tempFocusUntilMillis > liveNowMillis) {
            delay(15_000L)
            liveNowMillis = System.currentTimeMillis()
        }
    }
    val now = liveNowMillis
    val endOfToday = remember(settings.timezone, allTasks.size) {
        TimeUtils.endOfTodayMillis(settings.timezone, now)
    }

    val allTodo = remember(allTasks) { allTasks.filter { it.task.status == TaskStatus.TODO } }
    val doneOnlyCount = remember(allTasks) { allTasks.count { it.task.status == TaskStatus.DONE } }
    val overdueCount = remember(allTodo, now) { allTodo.count { it.task.remindAtMillis < now } }
    val urgentCount = remember(allTodo) { allTodo.count { it.task.weight >= 90 } }
    val showRescueCapsule = allTodo.size >= 5 || overdueCount >= 2

    val allTags = remember(allTasks) {
        allTasks.flatMap { it.task.tagList }.distinct().take(12)
    }

    val todayDate = remember(settings.timezone) { TimeUtils.toLocalDate(now, settings.timezone) }
    val dateSubtitle = remember(settings.timezone) {
        val zone = TimeUtils.safeZoneId(settings.timezone)
        Instant.ofEpochMilli(now).atZone(zone)
            .format(DateTimeFormatter.ofPattern("EEEE · M月d日", Locale.CHINA))
    }

    var visibleMonth by remember { mutableStateOf(YearMonth.from(todayDate)) }
    var selectedDate by remember { mutableStateOf(todayDate) }
    var focusedTaskId by remember { mutableStateOf<Long?>(null) }
    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    // 切换视图、筛选、搜索或任务消失时自动退出聚焦
    LaunchedEffect(topSection, selectedTab, selectedTag, searchActive, selectedDate) {
        focusedTaskId = null
    }
    LaunchedEffect(allTasks) {
        if (focusedTaskId != null && allTasks.none { it.task.id == focusedTaskId }) {
            focusedTaskId = null
        }
    }

    TaskBrainCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 1. 一体化杂志氛围头部：左上大标题+日期，右上两枚水晶圆钮+精巧「清单/日历」胶囊（点击空白区域自动退出聚焦）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { focusedTaskId = null }
                    .padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (topSection == TopSection.CALENDAR) "日历"
                        else when (selectedTab) {
                            FocusTab.TODAY_AND_OVERDUE -> "今天"
                            FocusTab.ALL_TODO -> "全部"
                            FocusTab.DONE_AND_ARCHIVED -> "已完成"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = tokens.textPrimary
                    )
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
                        ObsidianGlassCircleButton(
                            icon = if (searchActive) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "搜索",
                            tint = if (searchActive) tokens.accentBlue else tokens.textPrimary,
                            onClick = { onToggleSearch(!searchActive) }
                        )
                        ObsidianGlassCircleButton(
                            icon = Icons.Default.Settings,
                            contentDescription = "设置",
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

            AnimatedVisibility(visible = searchActive) {
                ObsidianTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = "搜标题、动作、备注、子步骤或 #标签...",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // 2. 滚动内容舞台
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = topSection,
                    transitionSpec = {
                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (fadeIn(spring(0.85f, 400f)) + slideInHorizontally(spring(0.82f, 420f)) { it * dir / 12 }) togetherWith
                            (fadeOut(spring(0.9f, 450f)) + slideOutHorizontally(spring(0.88f, 450f)) { -it * dir / 12 })
                    },
                    label = "topSectionSwitch"
                ) { section ->
                    when (section) {
                        TopSection.LIST -> {
                            ListSectionContent(
                                allTasks = allTasks,
                                allTodo = allTodo,
                                doneOnlyCount = doneOnlyCount,
                                urgentCount = urgentCount,
                                dateSubtitle = dateSubtitle,
                                showRescueCapsule = showRescueCapsule,
                                allTags = allTags,
                                settings = settings,
                                endOfToday = endOfToday,
                                selectedTab = selectedTab,
                                sortMode = sortMode,
                                selectedTag = selectedTag,
                                searchQuery = searchQuery,
                                nowMillis = now,
                                focusedTaskId = focusedTaskId,
                                onToggleFocus = { id ->
                                    focusedTaskId = if (focusedTaskId == id) null else id
                                },
                                onClearFocus = { focusedTaskId = null },
                                onSelectTab = onSelectTab,
                                onToggleSort = onToggleSort,
                                onToggleTag = onToggleTag,
                                onOpenRescueMode = onOpenRescueMode,
                                onOpenManualAdd = { showManualDialog = true },
                                onOpenArchiveConfirm = { showArchiveConfirm = true },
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
                                }
                            )
                        }

                        TopSection.CALENDAR -> {
                            CalendarSectionContent(
                                allTasks = allTasks,
                                settings = settings,
                                todayDate = todayDate,
                                visibleMonth = visibleMonth,
                                selectedDate = selectedDate,
                                focusedTaskId = focusedTaskId,
                                onToggleFocus = { id ->
                                    focusedTaskId = if (focusedTaskId == id) null else id
                                },
                                onClearFocus = { focusedTaskId = null },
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
                                onReopenTask = onReopenTask,
                                onDeleteTask = { id ->
                                    if (focusedTaskId == id) focusedTaskId = null
                                    onDeleteTask(id)
                                }
                            )
                        }
                    }
                }
            }

            // 3. 底部唯一常驻 5 层菲涅尔液态水晶极速输入岛
            val placeholder = if (topSection == TopSection.CALENDAR) {
                "为 ${selectedDate.monthValue}月${selectedDate.dayOfMonth}日 记一条备忘..."
            } else {
                "记一条备忘，支持语音或贴图..."
            }
            PermanentQuickCaptureBar(
                inputText = captureBarState.inputText,
                imageUris = captureBarState.imageUris,
                isAnalyzing = captureBarState.isAnalyzing,
                setAsTopPriority = captureBarState.setAsTopPriority,
                defaultTempFocusMinutes = settings.tempFocusDefaultMinutes,
                placeholder = placeholder,
                onTextChange = onCaptureTextChange,
                onToggleTopPriority = onToggleCaptureTopPriority,
                onRequestVoice = onRequestVoice,
                onRequestCamera = onRequestCamera,
                onRequestGallery = onRequestGallery,
                onRemoveImage = onRemoveCaptureImage,
                onSubmit = onSubmitCapture,
                onCancelAnalyze = onCancelAnalyze
            )
        }
    }

    if (showArchiveConfirm) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            containerColor = tokens.surfaceCardElevated,
            shape = RoundedCornerShape(24.dp),
            title = { Text("一键归档过期低优备忘", color = tokens.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("将把所有已过提醒时间且权重 < 70 的待办移入归档并取消闹钟。确认继续？", color = tokens.textSecondary) },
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

    if (showManualDialog) {
        ManualTaskDialog(
            timezone = settings.timezone,
            defaultTempFocusMinutes = settings.tempFocusDefaultMinutes,
            onDismiss = { showManualDialog = false },
            onConfirm = { title, nextAction, notes, weight, remindStr, dueStr, tagsStr, recur, setTop ->
                showManualDialog = false
                onCreateManualTask(title, nextAction, notes, weight, remindStr, dueStr, tagsStr, recur, setTop)
            }
        )
    }

    pickTimeTarget?.let { target ->
        QuickPickTimeDialog(
            taskTitle = target.task.title,
            currentMillis = target.task.remindAtMillis,
            timezone = settings.timezone,
            onDismiss = onDismissPickTime,
            onConfirm = { text -> onApplyPickedTime(target.task.id, text) }
        )
    }
}

@Composable
private fun ListSectionContent(
    allTasks: List<TaskWithSubSteps>,
    allTodo: List<TaskWithSubSteps>,
    doneOnlyCount: Int,
    urgentCount: Int,
    dateSubtitle: String,
    showRescueCapsule: Boolean,
    allTags: List<String>,
    settings: SettingsState,
    endOfToday: Long,
    selectedTab: FocusTab,
    sortMode: TaskSortMode,
    selectedTag: String?,
    searchQuery: String,
    nowMillis: Long,
    focusedTaskId: Long?,
    onToggleFocus: (Long) -> Unit,
    onClearFocus: () -> Unit,
    onSelectTab: (FocusTab) -> Unit,
    onToggleSort: () -> Unit,
    onToggleTag: (String?) -> Unit,
    onOpenRescueMode: () -> Unit,
    onOpenManualAdd: () -> Unit,
    onOpenArchiveConfirm: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onExecuteCustomAction: (TaskWithSubSteps, CardQuickAction) -> Unit,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onActivateTempFocus: (Long, Int?) -> Unit,
    onClearTempFocus: () -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val listState = rememberLazyListState()
    val query = searchQuery.trim().lowercase()

    val baseFiltered = remember(allTasks, selectedTag, query) {
        allTasks.filter { item ->
            val t = item.task
            val tagOk = selectedTag == null || t.tagList.any { it.equals(selectedTag, ignoreCase = true) }
            val queryOk = query.isEmpty() ||
                t.title.lowercase().contains(query) ||
                t.nextAction.lowercase().contains(query) ||
                t.notes.lowercase().contains(query) ||
                t.tags.lowercase().contains(query) ||
                item.subSteps.any { it.content.lowercase().contains(query) }
            tagOk && queryOk
        }
    }

    val todayAndOverdue = remember(baseFiltered, endOfToday, sortMode) {
        baseFiltered
            .filter { it.task.status == TaskStatus.TODO && it.task.remindAtMillis < endOfToday }
            .sortedWith(taskComparator(sortMode))
    }
    val allTodoFiltered = remember(baseFiltered, sortMode) {
        baseFiltered
            .filter { it.task.status == TaskStatus.TODO }
            .sortedWith(taskComparator(sortMode))
    }
    val doneAndArchived = remember(baseFiltered) {
        baseFiltered
            .filter { it.task.status != TaskStatus.TODO }
            .sortedByDescending { it.task.completedAtMillis ?: it.task.updatedAtMillis }
    }

    val displayed = when (selectedTab) {
        FocusTab.TODAY_AND_OVERDUE -> todayAndOverdue
        FocusTab.ALL_TODO -> allTodoFiltered
        FocusTab.DONE_AND_ARCHIVED -> doneAndArchived
    }

    val nextUpcoming = remember(allTodo) { allTodo.minByOrNull { it.task.remindAtMillis } }
    val nextTitle = nextUpcoming?.task?.title ?: "当前待办已清零"
    val nextTime = nextUpcoming?.let { TimeUtils.formatFriendly(it.task.remindAtMillis, settings.timezone) }.orEmpty()

    // 优先检测是否处于「当前第一要务（临时专心置顶）」有效窗口内
    val activeTempFocusItem = remember(allTodo, settings.tempFocusTaskId, settings.tempFocusUntilMillis, nowMillis) {
        if (settings.hasActiveTempFocus(nowMillis)) {
            allTodo.firstOrNull { it.task.id == settings.tempFocusTaskId }
        } else null
    }
    val isTempFocusActive = activeTempFocusItem != null
    val tempFocusRemainingMinutes = remember(settings.tempFocusUntilMillis, nowMillis, isTempFocusActive) {
        if (!isTempFocusActive) 0
        else (((settings.tempFocusUntilMillis - nowMillis) + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
    }

    // 焦点温润磨砂金属卡：激活第一要务时无条件独占顶部；否则在「今日」抽出首条高优/置顶项
    val spotlightItem = remember(selectedTab, displayed, activeTempFocusItem) {
        if (activeTempFocusItem != null && selectedTab != FocusTab.DONE_AND_ARCHIVED) {
            activeTempFocusItem
        } else if (selectedTab == FocusTab.TODAY_AND_OVERDUE) {
            displayed.firstOrNull { it.task.isPinned || it.task.weight >= 90 }
        } else null
    }
    val remainingTicketList = remember(displayed, spotlightItem) {
        if (spotlightItem != null) displayed.filterNot { it.task.id == spotlightItem.task.id } else displayed
    }

    // 点中任务聚焦时，柔和微滚让卡片停留在视野舒适居中带（展开后不被底栏遮挡，且不生硬跳屏）
    LaunchedEffect(focusedTaskId) {
        val targetId = focusedTaskId ?: return@LaunchedEffect
        delay(55)
        val layoutInfo = listState.layoutInfo
        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull {
            it.key == targetId || it.key == "spotlight_$targetId"
        } ?: return@LaunchedEffect
        val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
        val desiredTop = (viewportHeight * 0.28f).toInt()
        val delta = (itemInfo.offset - desiredTop).toFloat()
        if (abs(delta) > 42f) {
            listState.animateScrollBy(
                value = delta,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
            )
        }
    }

    val hasManualFocus = focusedTaskId != null && (
        spotlightItem?.task?.id == focusedTaskId || remainingTicketList.any { it.task.id == focusedTaskId }
    )
    val hasFocus = hasManualFocus

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (hasFocus) onClearFocus()
            },
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 实体电影票锯齿进度条（利落直线分界，点击亦可退出聚焦）
        item(key = "progress_ticket") {
            ArtisticProgressTicket(
                doneCount = doneOnlyCount,
                todoCount = allTodo.size,
                nextReminderTitle = nextTitle,
                nextReminderTime = nextTime,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (hasFocus) onClearFocus()
                }
            )
        }

        // 3. 条件浮现「傻瓜救场」菲涅尔液态玻璃胶囊（待办 >= 5 或 逾期 >= 2 时出现）
        if (showRescueCapsule) {
            item(key = "rescue_capsule") {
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
                            text = "脑子累了？点我接管，先干 1 件 →",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 4. 彻底去框的横向清爽文字筛选流（选中态微凸白瓷/水滴底，未选中无底无框）
        item(key = "borderless_filter_row") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val tabCounts = listOf(todayAndOverdue.size, allTodoFiltered.size, doneAndArchived.size)
                items(FocusTab.entries.size) { idx ->
                    val tab = FocusTab.entries[idx]
                    BorderlessFilterItem(
                        label = "${tab.label} ${tabCounts[idx]}",
                        selected = selectedTab == tab,
                        onClick = { onSelectTab(tab) }
                    )
                }

                item {
                    BorderlessFilterItem(
                        label = if (sortMode == TaskSortMode.WEIGHT_DESC) "权重↓" else "时间↑",
                        selected = false,
                        icon = Icons.Default.SwapVert,
                        onClick = onToggleSort
                    )
                }

                items(allTags) { tag ->
                    BorderlessFilterItem(
                        label = "#$tag",
                        selected = selectedTag == tag,
                        onClick = { onToggleTag(tag) }
                    )
                }

                item {
                    BorderlessFilterItem(
                        label = "手动记",
                        selected = false,
                        icon = Icons.Default.Add,
                        onClick = onOpenManualAdd
                    )
                }

                item {
                    BorderlessFilterItem(
                        label = "清低优",
                        selected = false,
                        icon = Icons.Default.CleaningServices,
                        onClick = onOpenArchiveConfirm
                    )
                }
            }
        }

        // 5. 温润喷砂磨砂金属焦点卡（第一要务无条件独占，纳入统一互斥景深聚焦体系）
        if (spotlightItem != null) {
            item(key = "spotlight_${spotlightItem.task.id}") {
                val isSpotFocused = focusedTaskId == spotlightItem.task.id
                val isSpotTempFocus = isTempFocusActive && activeTempFocusItem?.task?.id == spotlightItem.task.id
                MetallicSpotlightTaskCard(
                    item = spotlightItem,
                    timezone = settings.timezone,
                    isFocused = isSpotFocused,
                    isDimmed = hasManualFocus && !isSpotFocused,
                    isTempFocusMode = isSpotTempFocus,
                    tempFocusRemainingMinutes = tempFocusRemainingMinutes,
                    slot2Action = settings.cardSlot2,
                    slot3Action = settings.cardSlot3,
                    onToggleFocus = { onToggleFocus(spotlightItem.task.id) },
                    onOpenDetail = {
                        onClearFocus()
                        onOpenTaskDetail(spotlightItem.task.id)
                    },
                    onQuickGuide = { onExecuteCustomAction(spotlightItem, CardQuickAction.AI_MICRO_STEP) },
                    onDone = { onMarkDone(spotlightItem.task.id) },
                    onExecuteCustomAction = { action ->
                        onClearFocus()
                        onExecuteCustomAction(spotlightItem, action)
                    },
                    onToggleSubStep = onToggleSubStep,
                    onChangeTempFocusMinutes = { min -> onActivateTempFocus(spotlightItem.task.id, min) },
                    onClearTempFocus = onClearTempFocus,
                    modifier = Modifier.animateItem(placementSpec = spring(0.82f, 380f))
                )
            }
        }

        // 6. 精工细齿无缝纸票列表
        if (displayed.isEmpty() && spotlightItem == null) {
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
                            text = if (query.isNotEmpty() || selectedTag != null) "没有匹配的备忘"
                            else when (selectedTab) {
                                FocusTab.TODAY_AND_OVERDUE -> "今日已清零，保持松弛"
                                FocusTab.ALL_TODO -> "暂无待办备忘"
                                FocusTab.DONE_AND_ARCHIVED -> "暂无已完成或归档记录"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "直接在底部液态玻璃条打字、语音或发图，AI 自动为你拆解排期",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(remainingTicketList, key = { it.task.id }) { item ->
                val isItemFocused = focusedTaskId == item.task.id
                val isItemDimmed = when {
                    hasManualFocus -> !isItemFocused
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
                    onDoubleTapTempFocus = { onActivateTempFocus(item.task.id, null) },
                    onClick = { onOpenTaskDetail(item.task.id) },
                    onDone = { onMarkDone(item.task.id) },
                    onExecuteCustomAction = { action -> onExecuteCustomAction(item, action) },
                    onToggleSubStep = onToggleSubStep,
                    onReopen = { onReopenTask(item.task.id) },
                    onDelete = { onDeleteTask(item.task.id) },
                    modifier = Modifier.animateItem(placementSpec = spring(0.82f, 380f))
                )
            }
        }
    }
}

@Composable
private fun CalendarSectionContent(
    allTasks: List<TaskWithSubSteps>,
    settings: SettingsState,
    todayDate: LocalDate,
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    focusedTaskId: Long?,
    onToggleFocus: (Long) -> Unit,
    onClearFocus: () -> Unit,
    onChangeMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onExecuteCustomAction: (TaskWithSubSteps, CardQuickAction) -> Unit,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onActivateTempFocus: (Long, Int?) -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val listState = rememberLazyListState()
    val todoByDate = remember(allTasks, settings.timezone) {
        allTasks
            .filter { it.task.status == TaskStatus.TODO }
            .groupBy { TimeUtils.toLocalDate(it.task.remindAtMillis, settings.timezone) }
    }

    val selectedDayTasks = remember(allTasks, selectedDate, settings.timezone) {
        allTasks
            .filter { item ->
                val remindDate = TimeUtils.toLocalDate(item.task.remindAtMillis, settings.timezone)
                val dueDate = item.task.dueAtMillis?.let { TimeUtils.toLocalDate(it, settings.timezone) }
                remindDate == selectedDate || dueDate == selectedDate
            }
            .sortedWith(
                compareBy<TaskWithSubSteps> { it.task.status != TaskStatus.TODO }
                    .thenByDescending { it.task.weight }
                    .thenBy { it.task.remindAtMillis }
            )
    }

    val firstOfMonth = visibleMonth.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6)
    val daysInMonth = visibleMonth.lengthOfMonth()
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
    val monthTitle = remember(visibleMonth) {
        visibleMonth.format(DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA))
    }

    LaunchedEffect(focusedTaskId) {
        val targetId = focusedTaskId ?: return@LaunchedEffect
        delay(55)
        val layoutInfo = listState.layoutInfo
        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == targetId } ?: return@LaunchedEffect
        val viewportHeight = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).coerceAtLeast(1)
        val desiredTop = (viewportHeight * 0.34f).toInt()
        val delta = (itemInfo.offset - desiredTop).toFloat()
        if (abs(delta) > 42f) {
            listState.animateScrollBy(
                value = delta,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
            )
        }
    }

    val hasFocus = focusedTaskId != null && selectedDayTasks.any { it.task.id == focusedTaskId }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (hasFocus) onClearFocus()
            },
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "calendar_card") {
            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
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
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { w ->
                        Text(
                            text = w,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (rowStart in 0 until totalCells step 7) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (col in 0 until 7) {
                                val cellIndex = rowStart + col
                                val dayNum = cellIndex - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val date = visibleMonth.atDay(dayNum)
                                    val dayTodos = todoByDate[date].orEmpty()
                                    val isToday = date == todayDate
                                    val isSelected = date == selectedDate
                                    val maxWeight = dayTodos.maxOfOrNull { it.task.weight } ?: 0

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    isSelected && !tokens.isDark -> Color(0xFF181C24)
                                                    isSelected && tokens.isDark -> tokens.accentBlue.copy(alpha = 0.24f)
                                                    isToday -> tokens.stampColor.copy(alpha = if (tokens.isDark) 0.16f else 0.10f)
                                                    else -> tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.40f else 0.65f)
                                                }
                                            )
                                            .clickable { onSelectDate(date) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isSelected && !tokens.isDark -> Color.White
                                                    isSelected && tokens.isDark -> tokens.accentBlue
                                                    isToday -> tokens.stampColor
                                                    else -> tokens.textPrimary
                                                }
                                            )
                                            if (dayTodos.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected && !tokens.isDark) Color.White
                                                            else tokens.weightAccent(maxWeight)
                                                        )
                                                )
                                            }
                                        }
                                    }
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
            Text(
                text = "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日 · ${selectedDayTasks.size} 项安排",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp)
            )
        }

        if (selectedDayTasks.isEmpty()) {
            item(key = "calendar_empty") {
                ObsidianCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
                    Text(
                        text = "这一天暂无安排，可在底部液态玻璃条直接记录",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            items(selectedDayTasks, key = { it.task.id }) { item ->
                val isItemFocused = focusedTaskId == item.task.id
                CustomizableTaskTicketCard(
                    item = item,
                    timezone = settings.timezone,
                    isFocused = isItemFocused,
                    isDimmed = hasFocus && !isItemFocused,
                    slot2Action = settings.cardSlot2,
                    slot3Action = settings.cardSlot3,
                    onToggleFocus = { onToggleFocus(item.task.id) },
                    onDoubleTapTempFocus = { onActivateTempFocus(item.task.id, null) },
                    onClick = { onOpenTaskDetail(item.task.id) },
                    onDone = { onMarkDone(item.task.id) },
                    onExecuteCustomAction = { action -> onExecuteCustomAction(item, action) },
                    onToggleSubStep = onToggleSubStep,
                    onReopen = { onReopenTask(item.task.id) },
                    onDelete = { onDeleteTask(item.task.id) },
                    modifier = Modifier.animateItem(placementSpec = spring(0.82f, 380f))
                )
            }
        }
    }
}

/**
 * 彻底去硬框的轻量筛选文字项：
 * 选中态呈现 Apple 原生微凸白瓷/水滴小底（绝不用刺眼实心荧光蓝），未选中态完全无底无框！
 */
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
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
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

@Composable
private fun QuickPickTimeDialog(
    taskTitle: String,
    currentMillis: Long,
    timezone: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    var timeText by remember(currentMillis) {
        mutableStateOf(TimeUtils.formatDateTime(currentMillis, timezone))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceCardElevated,
        shape = RoundedCornerShape(24.dp),
        title = { Text("快速改期 · $taskTitle", color = tokens.textPrimary, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ObsidianTextField(timeText, { timeText = it }, "提醒时间 (YYYY-MM-DD HH:mm)", Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(timeText) }) {
                Text("确认改期", color = tokens.accentBlue, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = tokens.textSecondary) }
        }
    )
}

@Composable
private fun ManualTaskDialog(
    timezone: String,
    defaultTempFocusMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Int, String, String, String, String, Boolean) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val defaultRemind = remember(timezone) {
        TimeUtils.formatDateTime(System.currentTimeMillis() + 60 * 60_000L, timezone)
    }
    var title by remember { mutableStateOf("") }
    var nextAction by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var weightSlider by remember { mutableFloatStateOf(75f) }
    var remindTime by remember { mutableStateOf(defaultRemind) }
    var dueTime by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }
    var recurrence by remember { mutableStateOf(RecurrenceRule.NONE) }
    var setAsTopPriority by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceCardElevated,
        shape = RoundedCornerShape(26.dp),
        title = { Text("手动新增备忘", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ObsidianTextField(title, { title = it }, "锁屏短标题 *", Modifier.fillMaxWidth())
                ObsidianTextField(nextAction, { nextAction = it }, "首行具体动作", Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("权重评分", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    Text(
                        "${weightSlider.roundToInt()}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = tokens.weightAccent(weightSlider.roundToInt())
                    )
                }
                Slider(
                    value = weightSlider,
                    onValueChange = { weightSlider = it },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.weightAccent(weightSlider.roundToInt()),
                        activeTrackColor = tokens.weightAccent(weightSlider.roundToInt()),
                        inactiveTrackColor = tokens.surfaceSubtle
                    )
                )
                ObsidianTextField(remindTime, { remindTime = it }, "提醒时间 (YYYY-MM-DD HH:mm)", Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        BorderlessFilterItem("+30m", true, {
                            remindTime = TimeUtils.formatDateTime(System.currentTimeMillis() + 30 * 60_000L, timezone)
                        })
                    }
                    item {
                        BorderlessFilterItem("+2h", true, {
                            remindTime = TimeUtils.formatDateTime(System.currentTimeMillis() + 120 * 60_000L, timezone)
                        })
                    }
                    item {
                        BorderlessFilterItem("明早9:30", true, {
                            remindTime = TimeUtils.formatDateTime(TimeUtils.computeNextMorning930(timezone), timezone)
                        })
                    }
                }
                Text("重复周期", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val rules = listOf(
                        RecurrenceRule.NONE to "不重复",
                        RecurrenceRule.DAILY to "每天",
                        RecurrenceRule.WEEKDAYS to "工作日",
                        RecurrenceRule.WEEKLY to "每周",
                        RecurrenceRule.MONTHLY to "每月"
                    )
                    items(rules) { (code, label) ->
                        BorderlessFilterItem(label, recurrence == code, { recurrence = code })
                    }
                }
                ObsidianTextField(tagsText, { tagsText = it }, "标签（逗号分隔，如 工作,财务）", Modifier.fillMaxWidth())
                ObsidianTextField(dueTime, { dueTime = it }, "硬截止时间（可选）", Modifier.fillMaxWidth())
                ObsidianTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "备注背景",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                BorderlessFilterItem(
                    label = if (setAsTopPriority) "★ 设为当前第一要务（${defaultTempFocusMinutes}m后复催，其余暂静默）"
                    else "设为当前第一要务（暂管此项）",
                    selected = setAsTopPriority,
                    onClick = { setAsTopPriority = !setAsTopPriority }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = tokens.accentBlue, contentColor = tokens.onAccent),
                onClick = {
                    onConfirm(
                        title.trim(),
                        nextAction.trim(),
                        notes.trim(),
                        weightSlider.roundToInt(),
                        remindTime.trim(),
                        dueTime.trim(),
                        tagsText.trim(),
                        recurrence,
                        setAsTopPriority
                    )
                }
            ) { Text("创建", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = tokens.textSecondary) }
        }
    )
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
