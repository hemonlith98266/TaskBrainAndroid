package com.hemon.taskbrain.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.ui.theme.WeightUrgentColor
import com.hemon.taskbrain.ui.theme.weightBadgeColor
import com.hemon.taskbrain.ui.viewmodel.FocusTab
import com.hemon.taskbrain.ui.viewmodel.TaskSortMode
import com.hemon.taskbrain.util.TimeUtils
import kotlin.math.roundToInt

/**
 * 界面 1：聚焦页（首页）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    allTasks: List<TaskWithSubSteps>,
    settings: SettingsState,
    selectedTab: FocusTab,
    sortMode: TaskSortMode,
    onSelectTab: (FocusTab) -> Unit,
    onToggleSort: () -> Unit,
    onOpenQuickCapture: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onMarkDone: (Long) -> Unit,
    onReopenTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSnoozeMinutes: (Long, Int) -> Unit,
    onArchiveOverdueLowPriority: () -> Unit,
    onCreateManualTask: (String, String, String, Int, String, String) -> Unit
) {
    val now = System.currentTimeMillis()
    val endOfToday = remember(settings.timezone, allTasks.size) {
        TimeUtils.endOfTodayMillis(settings.timezone, now)
    }

    val todayAndOverdue = remember(allTasks, endOfToday, sortMode) {
        allTasks
            .filter { it.task.status == TaskStatus.TODO && it.task.remindAtMillis < endOfToday }
            .sortedWith(taskComparator(sortMode))
    }
    val allTodo = remember(allTasks, sortMode) {
        allTasks
            .filter { it.task.status == TaskStatus.TODO }
            .sortedWith(taskComparator(sortMode))
    }
    val doneAndArchived = remember(allTasks) {
        allTasks
            .filter { it.task.status != TaskStatus.TODO }
            .sortedByDescending { it.task.updatedAtMillis }
    }

    val displayedTasks = when (selectedTab) {
        FocusTab.TODAY_AND_OVERDUE -> todayAndOverdue
        FocusTab.ALL_TODO -> allTodo
        FocusTab.DONE_AND_ARCHIVED -> doneAndArchived
    }

    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("TaskBrain", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (sortMode == TaskSortMode.WEIGHT_DESC) "按权重降序" else "按提醒时间升序",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleSort) {
                        Icon(Icons.Default.SwapVert, contentDescription = "切换排序")
                    }
                    IconButton(onClick = { showArchiveConfirm = true }) {
                        Icon(Icons.Default.CleaningServices, contentDescription = "一键归档过期低优任务")
                    }
                    IconButton(onClick = { showManualDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "手动新增任务")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "设置与体检")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenQuickCapture,
                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                text = { Text("AI 速记") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab.ordinal) {
                val counts = listOf(todayAndOverdue.size, allTodo.size, doneAndArchived.size)
                FocusTab.entries.forEachIndexed { idx, tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = {
                            Text(
                                text = "${tab.label} (${counts[idx]})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            if (displayedTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when (selectedTab) {
                                FocusTab.TODAY_AND_OVERDUE -> "今日与逾期清单已清空"
                                FocusTab.ALL_TODO -> "暂无待办任务"
                                FocusTab.DONE_AND_ARCHIVED -> "暂无已完成或归档记录"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "点右下角「AI 速记」说话/发图，或从微信截图直接分享到 TaskBrain",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayedTasks, key = { it.task.id }) { item ->
                        TaskCard(
                            item = item,
                            timezone = settings.timezone,
                            onClick = { onOpenTaskDetail(item.task.id) },
                            onDone = { onMarkDone(item.task.id) },
                            onSnooze30m = { onSnoozeMinutes(item.task.id, 30) },
                            onSnooze1h = { onSnoozeMinutes(item.task.id, 60) },
                            onReopen = { onReopenTask(item.task.id) },
                            onDelete = { onDeleteTask(item.task.id) }
                        )
                    }
                }
            }
        }
    }

    if (showArchiveConfirm) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text("一键归档过期低优任务") },
            text = { Text("将把所有已过提醒时间且权重 < 70 的待办任务移入归档，并取消其闹钟，防止低优任务积压。确认继续？") },
            confirmButton = {
                TextButton(onClick = {
                    showArchiveConfirm = false
                    onArchiveOverdueLowPriority()
                }) { Text("确认归档") }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) { Text("取消") }
            }
        )
    }

    if (showManualDialog) {
        ManualTaskDialog(
            timezone = settings.timezone,
            onDismiss = { showManualDialog = false },
            onConfirm = { title, nextAction, notes, weight, remindStr, dueStr ->
                showManualDialog = false
                onCreateManualTask(title, nextAction, notes, weight, remindStr, dueStr)
            }
        )
    }
}

@Composable
private fun TaskCard(
    item: TaskWithSubSteps,
    timezone: String,
    onClick: () -> Unit,
    onDone: () -> Unit,
    onSnooze30m: () -> Unit,
    onSnooze1h: () -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit
) {
    val task = item.task
    val isTodo = task.status == TaskStatus.TODO
    val isOverdue = isTodo && task.remindAtMillis < System.currentTimeMillis()
    val badgeColor = weightBadgeColor(task.weight)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${task.weight}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (task.status != TaskStatus.TODO) {
                    Text(
                        text = if (task.status == TaskStatus.DONE) "已完成" else "已归档",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (isOverdue) {
                    Text(
                        text = "已逾期",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = WeightUrgentColor
                    )
                }
            }

            if (task.nextAction.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "▶ ${task.nextAction}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (isOverdue) WeightUrgentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = TimeUtils.formatFriendly(task.remindAtMillis, timezone),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOverdue) WeightUrgentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (task.dueAtMillis != null) {
                    Text(
                        text = "截止 ${TimeUtils.formatFriendly(task.dueAtMillis, timezone)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WeightUrgentColor
                    )
                }

                if (item.subSteps.isNotEmpty()) {
                    val doneSteps = item.subSteps.count { it.isDone }
                    Text(
                        text = "步骤 $doneSteps/${item.subSteps.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (task.nagCount > 0 || task.snoozeCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        if (task.nagCount > 0) append("⚠️ 已死磕催办 ${task.nagCount} 次")
                        if (task.nagCount > 0 && task.snoozeCount > 0) append("  ·  ")
                        if (task.snoozeCount > 0) append("已顺延 ${task.snoozeCount} 次")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (task.nagCount > 0) WeightUrgentColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(8.dp))

            if (isTodo) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = onDone,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("完成", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onSnooze30m,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+30分", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onSnooze1h,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+1小时", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onReopen,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("恢复待办", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("删除", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualTaskDialog(
    timezone: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Int, String, String) -> Unit
) {
    val defaultRemind = remember(timezone) {
        TimeUtils.formatDateTime(System.currentTimeMillis() + 60 * 60_000L, timezone)
    }
    var title by remember { mutableStateOf("") }
    var nextAction by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var weightSlider by remember { mutableFloatStateOf(80f) }
    var remindTime by remember { mutableStateOf(defaultRemind) }
    var dueTime by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("手动新增任务") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("锁屏短标题 *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextAction,
                    onValueChange = { nextAction = it },
                    label = { Text("首行具体动作") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("权重：${weightSlider.roundToInt()}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = weightSlider,
                    onValueChange = { weightSlider = it },
                    valueRange = 0f..100f
                )
                OutlinedTextField(
                    value = remindTime,
                    onValueChange = { remindTime = it },
                    label = { Text("提醒时间 (YYYY-MM-DD HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(
                        onClick = {
                            remindTime = TimeUtils.formatDateTime(
                                System.currentTimeMillis() + 30 * 60_000L,
                                timezone
                            )
                        },
                        label = { Text("+30分") }
                    )
                    AssistChip(
                        onClick = {
                            remindTime = TimeUtils.formatDateTime(
                                System.currentTimeMillis() + 60 * 60_000L,
                                timezone
                            )
                        },
                        label = { Text("+1小时") }
                    )
                    AssistChip(
                        onClick = {
                            remindTime = TimeUtils.formatDateTime(
                                TimeUtils.computeNextMorning930(timezone),
                                timezone
                            )
                        },
                        label = { Text("明早9:30") }
                    )
                }
                OutlinedTextField(
                    value = dueTime,
                    onValueChange = { dueTime = it },
                    label = { Text("硬截止时间（可选，留空）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备注背景") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    onConfirm(
                        title.trim(),
                        nextAction.trim(),
                        notes.trim(),
                        weightSlider.roundToInt(),
                        remindTime.trim(),
                        dueTime.trim()
                    )
                }
            ) { Text("创建") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

private fun taskComparator(mode: TaskSortMode): Comparator<TaskWithSubSteps> {
    return when (mode) {
        TaskSortMode.WEIGHT_DESC -> compareByDescending<TaskWithSubSteps> { it.task.weight }
            .thenBy { it.task.remindAtMillis }
        TaskSortMode.REMIND_ASC -> compareBy<TaskWithSubSteps> { it.task.remindAtMillis }
            .thenByDescending { it.task.weight }
    }
}
