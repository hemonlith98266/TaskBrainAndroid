package com.hemon.taskbrain.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.ui.components.LiquidGlassFloatingDock
import com.hemon.taskbrain.ui.components.ObsidianCanvas
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianSegmentedBar
import com.hemon.taskbrain.ui.components.ObsidianTaskTicketCard
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.ObsidianTicketSummaryCard
import com.hemon.taskbrain.ui.theme.ObsidianColors
import com.hemon.taskbrain.ui.theme.weightBadgeColor
import com.hemon.taskbrain.ui.viewmodel.FocusTab
import com.hemon.taskbrain.ui.viewmodel.TaskSortMode
import com.hemon.taskbrain.util.TimeUtils
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 界面 1：深空黑曜石 · 液态玻璃聚焦首页
 */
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

    val todayLabel = remember(settings.timezone) {
        val zone = TimeUtils.safeZoneId(settings.timezone)
        val fmt = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)
        Instant.ofEpochMilli(now).atZone(zone).format(fmt)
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

    val urgentCount = remember(allTodo) { allTodo.count { it.task.weight >= 90 } }
    val doneOnlyCount = remember(allTasks) { allTasks.count { it.task.status == TaskStatus.DONE } }
    val nextUpcoming = remember(allTodo) { allTodo.minByOrNull { it.task.remindAtMillis } }

    val decisionLine = remember(nextUpcoming, urgentCount, settings.timezone) {
        when {
            nextUpcoming == null -> "所有待办已清空，随时点右下角 AI 速记或微信分享截图"
            nextUpcoming.task.remindAtMillis < now ->
                "已有任务逾期：${nextUpcoming.task.title} · 建议优先处理"
            else ->
                "下次提醒 ${TimeUtils.formatFriendly(nextUpcoming.task.remindAtMillis, settings.timezone)} · ${nextUpcoming.task.title}"
        }
    }

    var showArchiveConfirm by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    ObsidianCanvas {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. 顶部大标题栏（左上角对齐 + 排序轻切换 + 2 枚圆形玻璃动作钮）
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TaskBrain",
                                style = MaterialTheme.typography.headlineMedium,
                                color = ObsidianColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = todayLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ObsidianColors.TextSecondary
                                )
                                Surface(
                                    modifier = Modifier.clickable(onClick = onToggleSort),
                                    shape = RoundedCornerShape(999.dp),
                                    color = ObsidianColors.SurfaceSubtle.copy(alpha = 0.85f),
                                    border = BorderStroke(0.6.dp, ObsidianColors.RimBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SwapVert,
                                            contentDescription = "切换排序",
                                            tint = ObsidianColors.AccentBlue,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (sortMode == TaskSortMode.WEIGHT_DESC) "权重优先" else "时间优先",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ObsidianColors.AccentBlue,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ObsidianGlassCircleButton(
                                icon = Icons.Default.CleaningServices,
                                contentDescription = "一键归档过期低优任务",
                                tint = ObsidianColors.SemanticWarning,
                                onClick = { showArchiveConfirm = true }
                            )
                            ObsidianGlassCircleButton(
                                icon = Icons.Default.Add,
                                contentDescription = "手动新增任务",
                                tint = ObsidianColors.TextPrimary,
                                onClick = { showManualDialog = true }
                            )
                        }
                    }
                }

                // 2. Hero 决策级票据汇总卡
                item(key = "hero_summary") {
                    ObsidianTicketSummaryCard(
                        todoCount = allTodo.size,
                        urgentCount = urgentCount,
                        doneCount = doneOnlyCount,
                        decisionLine = decisionLine
                    )
                }

                // 3. 液态玻璃分段胶囊切换条（短文案永不截断）
                item(key = "segmented_bar") {
                    ObsidianSegmentedBar(
                        items = listOf(
                            "今日" to todayAndOverdue.size,
                            "全部" to allTodo.size,
                            "已完" to doneAndArchived.size
                        ),
                        selectedIndex = selectedTab.ordinal,
                        onSelect = { idx -> onSelectTab(FocusTab.entries[idx]) }
                    )
                }

                // 4. 任务票据列表或精致空态
                if (displayedTasks.isEmpty()) {
                    item(key = "empty_state") {
                        ObsidianCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 36.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ObsidianIconSquircle(
                                    icon = Icons.Default.AutoAwesome,
                                    tint = ObsidianColors.AccentBlue,
                                    size = 52.dp,
                                    iconSize = 26.dp
                                )
                                Text(
                                    text = when (selectedTab) {
                                        FocusTab.TODAY_AND_OVERDUE -> "今日与逾期清单已清空"
                                        FocusTab.ALL_TODO -> "暂无待办任务"
                                        FocusTab.DONE_AND_ARCHIVED -> "暂无已完成或归档记录"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ObsidianColors.TextPrimary
                                )
                                Text(
                                    text = "点击右下角液态玻璃 AI 按钮语音/发图速记，或在微信截图后直接「分享 → TaskBrain」",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ObsidianColors.TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(displayedTasks, key = { it.task.id }) { item ->
                        ObsidianTaskTicketCard(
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

            // 5. 底部悬浮分离式液态玻璃导航（左侧主导航长胶囊 + 右侧独立圆形 AI 速记高光钮）
            LiquidGlassFloatingDock(
                selectedRouteIndex = if (selectedTab == FocusTab.ALL_TODO) 1 else 0,
                onSelectNav = { navIdx ->
                    when (navIdx) {
                        0 -> onSelectTab(FocusTab.TODAY_AND_OVERDUE)
                        1 -> onSelectTab(FocusTab.ALL_TODO)
                        2 -> onOpenSettings()
                    }
                },
                onOpenAiCapture = onOpenQuickCapture,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showArchiveConfirm) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            containerColor = ObsidianColors.SurfaceCardElevated,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    "一键归档过期低优任务",
                    color = ObsidianColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "将把所有已过提醒时间且权重 < 70 的待办移入归档并取消闹钟，防止低优事项积压。确认继续？",
                    color = ObsidianColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showArchiveConfirm = false
                    onArchiveOverdueLowPriority()
                }) { Text("确认归档", color = ObsidianColors.SemanticWarning) }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text("取消", color = ObsidianColors.TextSecondary)
                }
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
        containerColor = ObsidianColors.SurfaceCardElevated,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "手动新增任务",
                style = MaterialTheme.typography.titleLarge,
                color = ObsidianColors.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ObsidianTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "锁屏短标题 *",
                    modifier = Modifier.fillMaxWidth()
                )
                ObsidianTextField(
                    value = nextAction,
                    onValueChange = { nextAction = it },
                    label = "首行具体可执行动作",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("权重等级", style = MaterialTheme.typography.labelMedium, color = ObsidianColors.TextSecondary)
                    Text(
                        text = "${weightSlider.roundToInt()}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = weightBadgeColor(weightSlider.roundToInt())
                    )
                }
                Slider(
                    value = weightSlider,
                    onValueChange = { weightSlider = it },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = weightBadgeColor(weightSlider.roundToInt()),
                        activeTrackColor = weightBadgeColor(weightSlider.roundToInt()),
                        inactiveTrackColor = ObsidianColors.SurfaceSubtle
                    )
                )
                ObsidianTextField(
                    value = remindTime,
                    onValueChange = { remindTime = it },
                    label = "提醒时间 (YYYY-MM-DD HH:mm)",
                    modifier = Modifier.fillMaxWidth()
                )
                // 单行等宽快捷时间胶囊（永不折行）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickTimeChip(
                        label = "+30m",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            remindTime = TimeUtils.formatDateTime(
                                System.currentTimeMillis() + 30 * 60_000L,
                                timezone
                            )
                        }
                    )
                    QuickTimeChip(
                        label = "+1h",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            remindTime = TimeUtils.formatDateTime(
                                System.currentTimeMillis() + 60 * 60_000L,
                                timezone
                            )
                        }
                    )
                    QuickTimeChip(
                        label = "明早9:30",
                        modifier = Modifier.weight(1.25f),
                        onClick = {
                            remindTime = TimeUtils.formatDateTime(
                                TimeUtils.computeNextMorning930(timezone),
                                timezone
                            )
                        }
                    )
                }
                ObsidianTextField(
                    value = dueTime,
                    onValueChange = { dueTime = it },
                    label = "硬截止时间（可选，留空）",
                    modifier = Modifier.fillMaxWidth()
                )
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = ObsidianColors.AccentBlue,
                    contentColor = Color(0xFF041426)
                ),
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
            ) { Text("创建", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = ObsidianColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun QuickTimeChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = ObsidianColors.SurfaceSubtle,
        border = BorderStroke(0.6.dp, ObsidianColors.RimBorderStrong)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianColors.TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun taskComparator(mode: TaskSortMode): Comparator<TaskWithSubSteps> {
    return when (mode) {
        TaskSortMode.WEIGHT_DESC -> compareByDescending<TaskWithSubSteps> { it.task.weight }
            .thenBy { it.task.remindAtMillis }
        TaskSortMode.REMIND_ASC -> compareBy<TaskWithSubSteps> { it.task.remindAtMillis }
            .thenByDescending { it.task.weight }
    }
}
