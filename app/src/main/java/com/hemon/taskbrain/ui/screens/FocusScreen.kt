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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.ui.components.CompactStatusStrip
import com.hemon.taskbrain.ui.components.CustomizableTaskTicketCard
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.PermanentQuickCaptureBar
import com.hemon.taskbrain.ui.components.TaskBrainCanvas
import com.hemon.taskbrain.ui.components.TopViewSegmentedSwitcher
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.viewmodel.CaptureBarUiState
import com.hemon.taskbrain.ui.viewmodel.FocusTab
import com.hemon.taskbrain.ui.viewmodel.TaskSortMode
import com.hemon.taskbrain.ui.viewmodel.TopSection
import com.hemon.taskbrain.util.TimeUtils
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 界面 1：TaskBrain V2 极简备忘录主界面
 * - 固定顶栏：仅留「清单 / 日历」2 段弹簧切换 + 右上角「搜索」「设置」两枚圆形玻璃钮
 * - 固定底栏：永远专属于一条常驻液态玻璃「打字 / 语音 / 发图 / AI 发送」一体极速输入条
 * - 态势条、筛选/#标签胶囊与条件浮现的「傻瓜救场」胶囊全部放进 LazyColumn 随滚动自然让位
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
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onArchiveOverdueLowPriority: () -> Unit,
    onCreateManualTask: (String, String, String, Int, String, String, String, String) -> Unit,
    onCaptureTextChange: (String) -> Unit,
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
    val now = System.currentTimeMillis()
    val endOfToday = remember(settings.timezone, allTasks.size) {
        TimeUtils.endOfTodayMillis(settings.timezone, now)
    }

    val allTodo = remember(allTasks) { allTasks.filter { it.task.status == TaskStatus.TODO } }
    val overdueCount = remember(allTodo, now) { allTodo.count { it.task.remindAtMillis < now } }
    val urgentCount = remember(allTodo) { allTodo.count { it.task.weight >= 90 } }
    val showRescueCapsule = allTodo.size >= 5 || overdueCount >= 2

    val allTags = remember(allTasks) {
        allTasks.flatMap { it.task.tagList }.distinct().take(12)
    }

    // 日历视图状态
    val todayDate = remember(settings.timezone) { TimeUtils.toLocalDate(now, settings.timezone) }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(todayDate)) }
    var selectedDate by remember { mutableStateOf(todayDate) }

    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    TaskBrainCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 1. 唯一固定顶栏：清单 / 日历 2 段弹簧胶囊 + 搜索 / 设置两枚玻璃圆钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TopViewSegmentedSwitcher(
                    labels = TopSection.entries.map { it.label },
                    selectedIndex = topSection.ordinal,
                    onSelect = { idx -> onSelectTopSection(TopSection.entries[idx]) },
                    modifier = Modifier.weight(1f)
                )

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

            // 可展开全局关键词搜索条
            AnimatedVisibility(visible = searchActive) {
                ObsidianTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = "搜标题、动作、备注、子步骤或 #标签...",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            // 2. 中间可滚动主内容区（清单 / 日历交叉淡入）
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
                                urgentCount = urgentCount,
                                showRescueCapsule = showRescueCapsule,
                                allTags = allTags,
                                settings = settings,
                                endOfToday = endOfToday,
                                selectedTab = selectedTab,
                                sortMode = sortMode,
                                selectedTag = selectedTag,
                                searchQuery = searchQuery,
                                onSelectTab = onSelectTab,
                                onToggleSort = onToggleSort,
                                onToggleTag = onToggleTag,
                                onOpenRescueMode = onOpenRescueMode,
                                onOpenManualAdd = { showManualDialog = true },
                                onOpenArchiveConfirm = { showArchiveConfirm = true },
                                onOpenTaskDetail = onOpenTaskDetail,
                                onMarkDone = onMarkDone,
                                onExecuteCustomAction = onExecuteCustomAction,
                                onReopenTask = onReopenTask,
                                onDeleteTask = onDeleteTask
                            )
                        }

                        TopSection.CALENDAR -> {
                            CalendarSectionContent(
                                allTasks = allTasks,
                                settings = settings,
                                todayDate = todayDate,
                                visibleMonth = visibleMonth,
                                selectedDate = selectedDate,
                                onChangeMonth = { visibleMonth = it },
                                onSelectDate = {
                                    selectedDate = it
                                    visibleMonth = YearMonth.from(it)
                                },
                                onOpenTaskDetail = onOpenTaskDetail,
                                onMarkDone = onMarkDone,
                                onExecuteCustomAction = onExecuteCustomAction,
                                onReopenTask = onReopenTask,
                                onDeleteTask = onDeleteTask
                            )
                        }
                    }
                }
            }

            // 3. 底部唯一常驻液态玻璃一体极速输入条（单处消费 navigationBarsPadding().imePadding()）
            val placeholder = if (topSection == TopSection.CALENDAR) {
                "为 ${selectedDate.monthValue}月${selectedDate.dayOfMonth}日 记一条备忘..."
            } else {
                "记一条备忘，支持语音或贴图..."
            }
            PermanentQuickCaptureBar(
                inputText = captureBarState.inputText,
                imageUris = captureBarState.imageUris,
                isAnalyzing = captureBarState.isAnalyzing,
                placeholder = placeholder,
                onTextChange = onCaptureTextChange,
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
            text = {
                Text(
                    "将把所有已过提醒时间且权重 < 70 的待办移入归档并取消闹钟。确认继续？",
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
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text("取消", color = tokens.textSecondary)
                }
            }
        )
    }

    if (showManualDialog) {
        ManualTaskDialog(
            timezone = settings.timezone,
            onDismiss = { showManualDialog = false },
            onConfirm = { title, nextAction, notes, weight, remindStr, dueStr, tagsStr, recur ->
                showManualDialog = false
                onCreateManualTask(title, nextAction, notes, weight, remindStr, dueStr, tagsStr, recur)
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
    urgentCount: Int,
    showRescueCapsule: Boolean,
    allTags: List<String>,
    settings: SettingsState,
    endOfToday: Long,
    selectedTab: FocusTab,
    sortMode: TaskSortMode,
    selectedTag: String?,
    searchQuery: String,
    onSelectTab: (FocusTab) -> Unit,
    onToggleSort: () -> Unit,
    onToggleTag: (String?) -> Unit,
    onOpenRescueMode: () -> Unit,
    onOpenManualAdd: () -> Unit,
    onOpenArchiveConfirm: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onExecuteCustomAction: (TaskWithSubSteps, CardQuickAction) -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val now = System.currentTimeMillis()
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
    val nextLine = remember(nextUpcoming, settings.timezone) {
        when {
            nextUpcoming == null -> "待办已清零，随时在底部输入框记一条或微信分享截图"
            nextUpcoming.task.remindAtMillis < now -> "已有逾期：${nextUpcoming.task.title} · 建议优先处理"
            else -> "下次提醒 ${TimeUtils.formatFriendly(nextUpcoming.task.remindAtMillis, settings.timezone)} · ${nextUpcoming.task.title}"
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 条件浮现「傻瓜救场」极薄液态玻璃胶囊（待办 >= 5 或 逾期 >= 2 时出现）
        if (showRescueCapsule) {
            item(key = "rescue_capsule") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick(onClick = onOpenRescueMode),
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                    border = BorderStroke(
                        width = 0.85.dp,
                        brush = Brush.horizontalGradient(listOf(tokens.accentBlue.copy(alpha = 0.5f), tokens.semanticIndigo.copy(alpha = 0.5f)))
                    ),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, tint = tokens.accentBlue, modifier = Modifier.size(15.dp))
                            Text(
                                text = "脑子累了？点我接管，先干 1 件 →",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.accentBlue,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 精简态势票据条（随滚动让位）
        item(key = "status_strip") {
            CompactStatusStrip(
                todoCount = allTodo.size,
                urgentCount = urgentCount,
                nextReminderLine = nextLine
            )
        }

        // 单行横向滚动筛选 + #标签 + 排序 + 手动新增 + 归档胶囊
        item(key = "filter_row") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val tabCounts = listOf(todayAndOverdue.size, allTodoFiltered.size, doneAndArchived.size)
                items(FocusTab.entries.size) { idx ->
                    val tab = FocusTab.entries[idx]
                    val active = selectedTab == tab
                    FilterPill(
                        label = "${tab.label} ${tabCounts[idx]}",
                        selected = active,
                        onClick = { onSelectTab(tab) }
                    )
                }

                item {
                    FilterPill(
                        label = if (sortMode == TaskSortMode.WEIGHT_DESC) "权重↓" else "时间↑",
                        selected = false,
                        icon = Icons.Default.SwapVert,
                        onClick = onToggleSort
                    )
                }

                items(allTags) { tag ->
                    FilterPill(
                        label = "#$tag",
                        selected = selectedTag == tag,
                        onClick = { onToggleTag(tag) }
                    )
                }

                item {
                    FilterPill(
                        label = "手动记",
                        selected = false,
                        icon = Icons.Default.Add,
                        onClick = onOpenManualAdd
                    )
                }

                item {
                    FilterPill(
                        label = "清低优",
                        selected = false,
                        icon = Icons.Default.CleaningServices,
                        onClick = onOpenArchiveConfirm
                    )
                }
            }
        }

        // 任务票据列表
        if (displayed.isEmpty()) {
            item(key = "empty_list") {
                ObsidianCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp)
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
                                FocusTab.TODAY_AND_OVERDUE -> "今日清单已清空"
                                FocusTab.ALL_TODO -> "暂无待办备忘"
                                FocusTab.DONE_AND_ARCHIVED -> "暂无已完成或归档记录"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "直接在底部输入文字、点麦说话或选图，AI 自动拆解排闹钟",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(displayed, key = { it.task.id }) { item ->
                CustomizableTaskTicketCard(
                    item = item,
                    timezone = settings.timezone,
                    slot2Action = settings.cardSlot2,
                    slot3Action = settings.cardSlot3,
                    onClick = { onOpenTaskDetail(item.task.id) },
                    onDone = { onMarkDone(item.task.id) },
                    onExecuteCustomAction = { action -> onExecuteCustomAction(item, action) },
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
    onChangeMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onExecuteCustomAction: (TaskWithSubSteps, CardQuickAction) -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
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
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6) // 周一=0
    val daysInMonth = visibleMonth.lengthOfMonth()
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
    val monthTitle = remember(visibleMonth) {
        visibleMonth.format(DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "calendar_card") {
            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                // 月份头部
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onChangeMonth(visibleMonth.minusMonths(1)) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ChevronLeft, "上月", tint = tokens.textSecondary)
                        }
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                        IconButton(onClick = { onChangeMonth(visibleMonth.plusMonths(1)) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ChevronRight, "下月", tint = tokens.textSecondary)
                        }
                    }

                    FilterPill(
                        label = "回今天",
                        selected = selectedDate == todayDate && visibleMonth == YearMonth.from(todayDate),
                        onClick = { onSelectDate(todayDate) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 星期表头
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

                Spacer(modifier = Modifier.height(6.dp))

                // 7 列圆角日历格子
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (rowStart in 0 until totalCells step 7) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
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

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clickable { onSelectDate(date) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            isSelected -> tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
                                            isToday -> tokens.surfaceSubtle
                                            else -> tokens.surfaceSubtle.copy(alpha = 0.45f)
                                        },
                                        border = when {
                                            isSelected -> BorderStroke(1.dp, tokens.accentBlue)
                                            isToday -> BorderStroke(0.9.dp, tokens.stampColor.copy(alpha = 0.65f))
                                            else -> null
                                        },
                                        tonalElevation = 0.dp
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isToday -> tokens.stampColor
                                                    isSelected -> tokens.accentBlue
                                                    else -> tokens.textPrimary
                                                }
                                            )
                                            if (dayTodos.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(tokens.weightAccent(maxWeight))
                                                    )
                                                    Text(
                                                        text = "${dayTodos.size}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                        color = tokens.textSecondary
                                                    )
                                                }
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
                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
            )
        }

        if (selectedDayTasks.isEmpty()) {
            item(key = "calendar_empty") {
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Text(
                        text = "这一天暂无安排，可在底部直接输入为该日添加备忘",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            items(selectedDayTasks, key = { it.task.id }) { item ->
                CustomizableTaskTicketCard(
                    item = item,
                    timezone = settings.timezone,
                    slot2Action = settings.cardSlot2,
                    slot3Action = settings.cardSlot3,
                    onClick = { onOpenTaskDetail(item.task.id) },
                    onDone = { onMarkDone(item.task.id) },
                    onExecuteCustomAction = { action -> onExecuteCustomAction(item, action) },
                    onReopen = { onReopenTask(item.task.id) },
                    onDelete = { onDeleteTask(item.task.id) },
                    modifier = Modifier.animateItem(placementSpec = spring(0.82f, 380f))
                )
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val tokens = LocalTaskBrainTokens.current
    Surface(
        modifier = Modifier.bounceClick(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.14f) else tokens.surfaceCard,
        border = BorderStroke(
            width = if (selected) 0.9.dp else 0.7.dp,
            color = if (selected) tokens.accentBlue else tokens.rimBorder
        ),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) tokens.accentBlue else tokens.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) tokens.accentBlue else tokens.textSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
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
                ObsidianTextField(
                    value = timeText,
                    onValueChange = { timeText = it },
                    label = "提醒时间 (YYYY-MM-DD HH:mm)",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterPill("+30m", false, {
                        timeText = TimeUtils.formatDateTime(System.currentTimeMillis() + 30 * 60_000L, timezone)
                    })
                    FilterPill("+2h", false, {
                        timeText = TimeUtils.formatDateTime(System.currentTimeMillis() + 120 * 60_000L, timezone)
                    })
                    FilterPill("今晚20:00", false, {
                        timeText = TimeUtils.formatDateTime(TimeUtils.computeTonight20(timezone), timezone)
                    })
                    FilterPill("明早9:30", false, {
                        timeText = TimeUtils.formatDateTime(TimeUtils.computeNextMorning930(timezone), timezone)
                    })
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
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Int, String, String, String, String) -> Unit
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("权重评分", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    Text(
                        text = "${weightSlider.roundToInt()}",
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
                        FilterPill("+30m", false, {
                            remindTime = TimeUtils.formatDateTime(System.currentTimeMillis() + 30 * 60_000L, timezone)
                        })
                    }
                    item {
                        FilterPill("+2h", false, {
                            remindTime = TimeUtils.formatDateTime(System.currentTimeMillis() + 120 * 60_000L, timezone)
                        })
                    }
                    item {
                        FilterPill("明早9:30", false, {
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
                        FilterPill(label, recurrence == code, { recurrence = code })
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
                        recurrence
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
