package com.hemon.taskbrain.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.TaskBrainCanvas
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.weightLevelLabel
import com.hemon.taskbrain.util.TimeUtils
import kotlin.math.roundToInt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import com.hemon.taskbrain.ai.AiClient
import kotlinx.coroutines.launch

private data class ReplanUndoSnapshot(
    val nextAction: String,
    val notes: String,
    val draftSubSteps: List<Pair<String, Boolean>>,
    val hadDraftChanges: Boolean
)

/**
 * 界面 2：双主题任务详情与子步骤拆解页
 * 支持编辑标签、重复周期、AI 智能重排草稿、一键进入全屏单步引导模式。
 */
@Composable
fun TaskDetailScreen(
    taskWithSubSteps: TaskWithSubSteps?,
    timezone: String,
    onBack: () -> Unit,
    onStartStepGuide: (Long) -> Unit,
    onSave: (Long, String, String, String, Int, String, String, String, String, List<Pair<String, Boolean>>?) -> Unit,
    onReplanDraft: suspend (
        oldTitle: String,
        newTitle: String,
        oldNextAction: String,
        oldNotes: String,
        completedSteps: List<String>,
        pendingSteps: List<String>
    ) -> Result<AiClient.ReplanDraftResult>,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onAddSubStep: (Long, String, Int) -> Unit,
    onDeleteSubStep: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onReopen: (Long) -> Unit,
    onArchive: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val task = taskWithSubSteps?.task
    if (task == null) {
        TaskBrainCanvas {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                ObsidianGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    onClick = onBack
                )
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("该备忘不存在或已被删除", color = tokens.textSecondary)
                }
            }
        }
        return
    }

    var title by remember(task.id) { mutableStateOf(task.title) }
    var nextAction by remember(task.id) { mutableStateOf(task.nextAction) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var weightSlider by remember(task.id) { mutableFloatStateOf(task.weight.toFloat()) }
    var remindTimeText by remember(task.id) {
        mutableStateOf(TimeUtils.formatDateTime(task.remindAtMillis, timezone))
    }
    var dueTimeText by remember(task.id) {
        mutableStateOf(task.dueAtMillis?.let { TimeUtils.formatDateTime(it, timezone) }.orEmpty())
    }
    var tagsText by remember(task.id) { mutableStateOf(task.tags) }
    var recurrence by remember(task.id) { mutableStateOf(task.recurrenceRule) }
    var newStepText by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    var draftSubSteps by remember(task.id) {
        mutableStateOf(taskWithSubSteps.orderedSubSteps.map { it.content to it.isDone })
    }
    var hasDraftSubStepsChanges by remember(task.id) { mutableStateOf(false) }
    var keepCompletedSteps by remember(task.id) { mutableStateOf(false) }
    var isReplanning by remember(task.id) { mutableStateOf(false) }
    var replanError by remember(task.id) { mutableStateOf<String?>(null) }
    var dismissedReplanForTitle by remember(task.id) { mutableStateOf<String?>(null) }
    var replanUndoSnapshot by remember(task.id) { mutableStateOf<ReplanUndoSnapshot?>(null) }

    LaunchedEffect(task.remindAtMillis) {
        remindTimeText = TimeUtils.formatDateTime(task.remindAtMillis, timezone)
    }

    val steps = taskWithSubSteps.orderedSubSteps
    LaunchedEffect(steps, hasDraftSubStepsChanges) {
        if (!hasDraftSubStepsChanges) {
            draftSubSteps = steps.map { it.content to it.isDone }
        }
    }
    val currentWeight = weightSlider.roundToInt()
    val weightTint = tokens.weightAccent(currentWeight)

    val metallicGradient = when {
        currentWeight >= 90 -> listOf(Color(0xFF9E2B3E), Color(0xFF561822))
        currentWeight >= 70 -> listOf(Color(0xFF9C5E28), Color(0xFF523015))
        else -> listOf(Color(0xFF2B60A8), Color(0xFF193561))
    }

    TaskBrainCanvas {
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ObsidianGlassCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        onClick = onBack
                    )
                    Text("备忘详情与拆解", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (task.status == TaskStatus.TODO) {
                        ObsidianGlassCircleButton(
                            icon = Icons.Default.PlayArrow,
                            contentDescription = "进入单步引导",
                            tint = tokens.accentBlue,
                            onClick = { onStartStepGuide(task.id) }
                        )
                    }
                    ObsidianGlassCircleButton(
                        icon = Icons.Default.Save,
                        contentDescription = "保存",
                        tint = tokens.semanticGreen,
                        onClick = {
                            onSave(
                                task.id,
                                title,
                                nextAction,
                                notes,
                                currentWeight,
                                remindTimeText,
                                dueTimeText,
                                tagsText,
                                recurrence,
                                if (hasDraftSubStepsChanges) draftSubSteps else null
                            )
                            if (hasDraftSubStepsChanges) {
                                hasDraftSubStepsChanges = false
                                replanUndoSnapshot = null
                            }
                        }
                    )
                    ObsidianGlassCircleButton(
                        icon = Icons.Default.DeleteOutline,
                        contentDescription = "删除",
                        tint = tokens.semanticUrgent,
                        onClick = { showDeleteConfirm = true }
                    )
                }
            }

            // 固定 5 张表单卡含 4 个 Material3 TextField：使用 verticalScroll 一次性建好绝不回收重建，彻底根治详情页滚动掉帧
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 62° 双光带各向异性金属拉丝状态卡（使用 drawWithCache 缓存渐变刷，滚动零内存分配）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(metallicGradient))
                        .drawWithCache {
                            val sheenBrush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Transparent,
                                    0.26f to Color.White.copy(alpha = 0.04f),
                                    0.38f to Color.White.copy(alpha = 0.16f),
                                    0.48f to Color.White.copy(alpha = 0.03f),
                                    0.58f to Color.White.copy(alpha = 0.11f),
                                    0.68f to Color.Transparent,
                                    1.00f to Color.Black.copy(alpha = 0.14f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height * 0.54f)
                            )
                            val topLineBrush = Brush.horizontalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    Color.White.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            )
                            onDrawBehind {
                                drawRect(brush = sheenBrush)
                                drawLine(
                                    brush = topLineBrush,
                                    start = Offset(24.dp.toPx(), 0.6.dp.toPx()),
                                    end = Offset(size.width - 24.dp.toPx(), 0.6.dp.toPx()),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${task.status} · ${weightLevelLabel(currentWeight)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "已顺延 ${task.snoozeCount} 次 · 累计催办 ${task.lifetimeNagCount} 次",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                            Text(
                                text = "${if (task.isExplicitTime) "显式时间" else "AI 自动排期"} · ${
                                    TimeUtils.formatDateTime(task.createdAtMillis, timezone)
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.70f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$currentWeight",
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 34.sp, fontFeatureSettings = "tnum"),
                                color = Color.White
                            )
                            Text("权重分", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                        }
                    }
                }

                // 分组 1：核心信息、标签与权重
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("核心信息", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Spacer(Modifier.height(12.dp))
                        ObsidianTextField(title, { title = it }, "锁屏短标题", Modifier.fillMaxWidth())

                        val trimmedTitle = title.trim()
                        val titleChanged = trimmedTitle.isNotEmpty() && trimmedTitle != task.title.trim()
                        val currentStepsPairs = if (hasDraftSubStepsChanges) draftSubSteps else steps.map { it.content to it.isDone }
                        val completedCount = currentStepsPairs.count { it.second }
                        val showReplanBanner = (titleChanged && dismissedReplanForTitle != trimmedTitle) || replanUndoSnapshot != null

                        AnimatedVisibility(visible = showReplanBanner) {
                            Column {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.14f else 0.08f),
                                border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.32f)),
                                tonalElevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = tokens.accentBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (replanUndoSnapshot != null && !titleChanged) {
                                                "已应用 AI 重排草稿（保存后生效）"
                                            } else {
                                                "标题已变更 · 仅重排动作、子步骤与备注"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Text(
                                        text = "完整保留提醒时间、硬截止时间、重复周期、权重分与标签",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )

                                    if (replanError != null) {
                                        Text(
                                            text = replanError!!,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.semanticUrgent
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (completedCount > 0 && titleChanged) {
                                            Surface(
                                                modifier = Modifier.bounceClick { keepCompletedSteps = !keepCompletedSteps },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (keepCompletedSteps) {
                                                    tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
                                                } else tokens.surfaceSubtle,
                                                border = BorderStroke(
                                                    0.75.dp,
                                                    if (keepCompletedSteps) tokens.semanticGreen.copy(alpha = 0.5f) else tokens.rimBorder
                                                ),
                                                tonalElevation = 0.dp
                                            ) {
                                                Text(
                                                    text = "保留已完成 ($completedCount)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (keepCompletedSteps) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (keepCompletedSteps) tokens.semanticGreen else tokens.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.weight(1f))

                                        replanUndoSnapshot?.let { snap ->
                                            Surface(
                                                modifier = Modifier.bounceClick {
                                                    nextAction = snap.nextAction
                                                    notes = snap.notes
                                                    draftSubSteps = snap.draftSubSteps
                                                    hasDraftSubStepsChanges = snap.hadDraftChanges
                                                    replanUndoSnapshot = null
                                                    replanError = null
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = tokens.surfaceSubtle,
                                                border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
                                                tonalElevation = 0.dp
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.Undo, null, tint = tokens.textPrimary, modifier = Modifier.size(13.dp))
                                                    Text("撤销重排", style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }

                                        if (titleChanged && dismissedReplanForTitle != trimmedTitle) {
                                            Text(
                                                text = "忽略",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable {
                                                        dismissedReplanForTitle = trimmedTitle
                                                        replanError = null
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                            )

                                            Surface(
                                                modifier = Modifier.bounceClick(enabled = !isReplanning) {
                                                    scope.launch {
                                                        isReplanning = true
                                                        replanError = null
                                                        val snapshot = ReplanUndoSnapshot(
                                                            nextAction = nextAction,
                                                            notes = notes,
                                                            draftSubSteps = currentStepsPairs,
                                                            hadDraftChanges = hasDraftSubStepsChanges
                                                        )
                                                        val completedList = currentStepsPairs.filter { it.second }.map { it.first }
                                                        val pendingList = currentStepsPairs.filter { !it.second }.map { it.first }
                                                        onReplanDraft(
                                                            task.title,
                                                            trimmedTitle,
                                                            nextAction,
                                                            notes,
                                                            completedList,
                                                            pendingList
                                                        ).fold(
                                                            onSuccess = { res ->
                                                                replanUndoSnapshot = snapshot
                                                                nextAction = res.nextAction.ifBlank { nextAction }
                                                                notes = res.notes.ifBlank { notes }
                                                                val kept = if (keepCompletedSteps) {
                                                                    currentStepsPairs.filter { it.second }
                                                                } else emptyList()
                                                                val newOnes = res.subSteps
                                                                    .map { it.trim() }
                                                                    .filter { it.isNotEmpty() }
                                                                    .map { it to false }
                                                                draftSubSteps = kept + newOnes
                                                                hasDraftSubStepsChanges = true
                                                            },
                                                            onFailure = { err ->
                                                                replanError = err.message ?: "重排失败，请检查网络或 API 配置"
                                                            }
                                                        )
                                                        isReplanning = false
                                                    }
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = tokens.accentBlue,
                                                tonalElevation = 0.dp
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    if (isReplanning) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(12.dp),
                                                            strokeWidth = 1.5.dp,
                                                            color = tokens.onAccent
                                                        )
                                                    }
                                                    Text(
                                                        text = if (isReplanning) "重排中…" else "AI 智能重排",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = tokens.onAccent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        ObsidianTextField(
                            value = nextAction,
                            onValueChange = { nextAction = it },
                            label = "首行具体可执行动作",
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        ObsidianTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = "标签（逗号分隔，如 工作,财务）",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("权重调节（≥90 闹钟强催）", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                            Text(
                                "$currentWeight",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = weightTint,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = weightSlider,
                            onValueChange = { weightSlider = it },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = weightTint,
                                activeTrackColor = weightTint,
                                inactiveTrackColor = tokens.surfaceSubtle
                            )
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailQuickPill("死磕 95", tokens.semanticUrgent, Modifier.weight(1f)) { weightSlider = 95f }
                            DetailQuickPill("重点 85", tokens.semanticWarning, Modifier.weight(1f)) { weightSlider = 85f }
                            DetailQuickPill("常规 55", tokens.accentBlue, Modifier.weight(1f)) { weightSlider = 55f }
                        }
                    }
                }

                // 分组 2：时间与重复周期
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("提醒与周期 ($timezone)", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        ObsidianTextField(remindTimeText, { remindTimeText = it }, "提醒时间 (YYYY-MM-DD HH:mm)", Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailQuickPill("+30m", tokens.textPrimary, Modifier.weight(1f)) {
                                remindTimeText = TimeUtils.formatDateTime(System.currentTimeMillis() + 30 * 60_000L, timezone)
                            }
                            DetailQuickPill("+2h", tokens.textPrimary, Modifier.weight(1f)) {
                                remindTimeText = TimeUtils.formatDateTime(System.currentTimeMillis() + 120 * 60_000L, timezone)
                            }
                            DetailQuickPill("明早 9:30", tokens.accentBlue, Modifier.weight(1.2f)) {
                                remindTimeText = TimeUtils.formatDateTime(TimeUtils.computeNextMorning930(timezone), timezone)
                            }
                        }

                        Text("重复周期", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        val ruleOptions = listOf(
                            RecurrenceRule.NONE to "不重复",
                            RecurrenceRule.DAILY to "每天",
                            RecurrenceRule.WEEKDAYS to "工作日",
                            RecurrenceRule.WEEKLY to "每周",
                            RecurrenceRule.MONTHLY to "每月"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ruleOptions) { (code, label) ->
                                val active = recurrence == code
                                Surface(
                                    modifier = Modifier.bounceClick { recurrence = code },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.14f) else tokens.surfaceSubtle,
                                    border = BorderStroke(0.75.dp, if (active) tokens.accentBlue else tokens.rimBorder),
                                    tonalElevation = 0.dp
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) tokens.accentBlue else tokens.textSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        ObsidianTextField(dueTimeText, { dueTimeText = it }, "硬截止时间（选填，留空）", Modifier.fillMaxWidth())
                    }
                }

                // 分组 3：执行子步骤
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("执行子步骤", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                            Text(
                                text = if (hasDraftSubStepsChanges) {
                                    "${draftSubSteps.count { it.second }} / ${draftSubSteps.size}（草稿）"
                                } else {
                                    "${steps.count { it.isDone }} / ${steps.size}"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = tokens.accentBlue
                            )
                        }

                        if (hasDraftSubStepsChanges) {
                            draftSubSteps.forEachIndexed { idx, (content, isDone) ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Checkbox(
                                        checked = isDone,
                                        onCheckedChange = { checked ->
                                            draftSubSteps = draftSubSteps.toMutableList().also {
                                                it[idx] = content to checked
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = tokens.semanticGreen,
                                            uncheckedColor = tokens.textMuted,
                                            checkmarkColor = Color.White
                                        )
                                    )
                                    Text(
                                        text = content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isDone) tokens.textMuted else tokens.textPrimary,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        draftSubSteps = draftSubSteps.toMutableList().also { it.removeAt(idx) }
                                    }) {
                                        Icon(Icons.Default.DeleteOutline, "删除步骤", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        } else {
                            steps.forEach { step ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Checkbox(
                                        checked = step.isDone,
                                        onCheckedChange = { onToggleSubStep(step) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = tokens.semanticGreen,
                                            uncheckedColor = tokens.textMuted,
                                            checkmarkColor = Color.White
                                        )
                                    )
                                    Text(
                                        text = step.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (step.isDone) tokens.textMuted else tokens.textPrimary,
                                        textDecoration = if (step.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onDeleteSubStep(step.id) }) {
                                        Icon(Icons.Default.DeleteOutline, "删除步骤", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ObsidianTextField(newStepText, { newStepText = it }, "新增子步骤", Modifier.weight(1f))
                            ObsidianGlassCircleButton(
                                icon = Icons.Default.Add,
                                contentDescription = "添加步骤",
                                tint = if (newStepText.isNotBlank()) tokens.accentBlue else tokens.textMuted,
                                onClick = {
                                    val clean = newStepText.trim()
                                    if (clean.isNotEmpty()) {
                                        if (hasDraftSubStepsChanges) {
                                            draftSubSteps = draftSubSteps + (clean to false)
                                        } else {
                                            onAddSubStep(task.id, clean, steps.size)
                                        }
                                        newStepText = ""
                                    }
                                }
                            )
                        }
                    }
                }

                // 分组 4：背景备注
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("背景与关键信息", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        ObsidianTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = "金额、单号、联系人等背景",
                            singleLine = false,
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        onSave(
                            task.id,
                            title,
                            nextAction,
                            notes,
                            currentWeight,
                            remindTimeText,
                            dueTimeText,
                            tagsText,
                            recurrence,
                            if (hasDraftSubStepsChanges) draftSubSteps else null
                        )
                        if (hasDraftSubStepsChanges) {
                            hasDraftSubStepsChanges = false
                            replanUndoSnapshot = null
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accentBlue, contentColor = tokens.onAccent),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("保存修改并同步闹钟", fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (task.status == TaskStatus.TODO) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick {
                                    onMarkDone(task.id)
                                    onBack()
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.18f else 0.12f),
                            border = BorderStroke(0.75.dp, tokens.semanticGreen.copy(alpha = 0.4f)),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Check, null, tint = tokens.semanticGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("标记完成", color = tokens.semanticGreen, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick {
                                    onArchive(task.id)
                                    onBack()
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.surfaceSubtle,
                            border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Archive, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("归档", color = tokens.textPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick { onReopen(task.id) },
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.accentBlue.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.4f)),
                            tonalElevation = 0.dp
                        ) {
                            Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text("重新激活待办", color = tokens.accentBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = tokens.surfaceCardElevated,
            shape = RoundedCornerShape(24.dp),
            title = { Text("确认删除备忘", color = tokens.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("删除后备忘及其全部子步骤不可恢复，并会立即取消相关闹钟。", color = tokens.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(task.id)
                    onBack()
                }) { Text("删除", color = tokens.semanticUrgent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消", color = tokens.textSecondary) }
            }
        )
    }
}

@Composable
private fun DetailQuickPill(
    text: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Surface(
        modifier = modifier.bounceClick(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = tokens.surfaceSubtle,
        border = BorderStroke(0.65.dp, tokens.rimBorderStrong),
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
