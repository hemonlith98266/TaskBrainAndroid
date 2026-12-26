package com.hemon.taskbrain.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.ai.AiClient
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.ui.components.GeminiFourPointStarIcon
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianDateTimeDropdownField
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.auroraSquircleTileSurface
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.weightLevelLabel
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class DetailEditSnapshot(
    val title: String,
    val nextAction: String,
    val notes: String,
    val weight: Int,
    val remindTimeText: String,
    val dueTimeText: String,
    val tagsText: String,
    val recurrence: String,
    val subSteps: List<Pair<String, Boolean>>
)

/**
 * 界面 2：双主题任务详情与子步骤拆解页
 * - 内容优先排版：任务内容（标题 / 备注 / 下一步）→ 执行子步骤 → 提醒与周期 → 优先级与标签
 * - 全自动静默保存（所改即落库并同步闹钟）+ 顶部「撤回」按钮（覆盖文本、时间、权重、周期与子步骤）
 */
@Composable
fun TaskDetailScreen(
    taskWithSubSteps: TaskWithSubSteps?,
    timezone: String,
    onBack: () -> Unit,
    onStartStepGuide: (Long) -> Unit,
    onSave: (Long, String, String, String, Int, String, String, String, String, List<Pair<String, Boolean>>?, Boolean) -> Unit,
    onReplanDraft: suspend (
        oldTitle: String,
        newTitle: String,
        oldNextAction: String,
        oldNotes: String,
        completedSteps: List<String>,
        pendingSteps: List<String>
    ) -> Result<AiClient.ReplanDraftResult>,
    onSaveAndMarkDone: (Long, String, String, String, Int, String, String, String, String, List<Pair<String, Boolean>>?) -> Unit,
    onReopen: (Long) -> Unit,
    onSaveAndArchive: (Long, String, String, String, Int, String, String, String, String, List<Pair<String, Boolean>>?) -> Unit,
    onDelete: (Long) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current
    val task = taskWithSubSteps?.task
    if (task == null) {
        Box(modifier = Modifier.fillMaxSize()) {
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

    val initialSnapshot = remember(task.id) {
        DetailEditSnapshot(
            title = task.title,
            nextAction = task.nextAction,
            notes = task.notes,
            weight = task.weight,
            remindTimeText = TimeUtils.formatDateTime(task.remindAtMillis, timezone),
            dueTimeText = task.dueAtMillis?.let { TimeUtils.formatDateTime(it, timezone) }.orEmpty(),
            tagsText = task.tags,
            recurrence = task.recurrenceRule,
            subSteps = taskWithSubSteps.orderedSubSteps.map { it.content to it.isDone }
        )
    }

    var title by remember(task.id) { mutableStateOf(initialSnapshot.title) }
    var nextAction by remember(task.id) { mutableStateOf(initialSnapshot.nextAction) }
    var notes by remember(task.id) { mutableStateOf(initialSnapshot.notes) }
    var weightSlider by remember(task.id) { mutableFloatStateOf(initialSnapshot.weight.toFloat()) }
    var remindTimeText by remember(task.id) { mutableStateOf(initialSnapshot.remindTimeText) }
    var dueTimeText by remember(task.id) { mutableStateOf(initialSnapshot.dueTimeText) }
    var tagsText by remember(task.id) { mutableStateOf(initialSnapshot.tagsText) }
    var recurrence by remember(task.id) { mutableStateOf(initialSnapshot.recurrence) }
    var localSubSteps by remember(task.id) { mutableStateOf(initialSnapshot.subSteps) }
    var newStepText by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val undoStack = remember(task.id) { mutableStateListOf<DetailEditSnapshot>() }
    var lastSavedSnapshot by remember(task.id) { mutableStateOf(initialSnapshot) }
    var statusBadgeText by remember(task.id) { mutableStateOf<String?>(null) }

    var keepCompletedSteps by remember(task.id) { mutableStateOf(false) }
    var isReplanning by remember(task.id) { mutableStateOf(false) }
    var replanError by remember(task.id) { mutableStateOf<String?>(null) }
    var dismissedReplanForTitle by remember(task.id) { mutableStateOf<String?>(null) }
    var expandedTimePicker by remember(task.id) { mutableStateOf<String?>(null) }
    var isDraggingWeight by remember(task.id) { mutableStateOf(false) }
    var weightBeforeDrag by remember(task.id) { mutableStateOf<DetailEditSnapshot?>(null) }
    var skipDisposeFlush by remember(task.id) { mutableStateOf(false) }
    var pendingSubStepTarget by remember(task.id) { mutableStateOf<List<Pair<String, Boolean>>?>(null) }

    val currentWeight = weightSlider.roundToInt()
    val weightTint = tokens.weightAccent(currentWeight)

    fun buildCurrentSnapshot(
        overrideTitle: String = title,
        overrideNextAction: String = nextAction,
        overrideNotes: String = notes,
        overrideWeight: Int = weightSlider.roundToInt(),
        overrideRemind: String = remindTimeText,
        overrideDue: String = dueTimeText,
        overrideTags: String = tagsText,
        overrideRecurrence: String = recurrence,
        overrideSubSteps: List<Pair<String, Boolean>> = localSubSteps
    ) = DetailEditSnapshot(
        title = overrideTitle,
        nextAction = overrideNextAction,
        notes = overrideNotes,
        weight = overrideWeight,
        remindTimeText = overrideRemind,
        dueTimeText = overrideDue,
        tagsText = overrideTags,
        recurrence = overrideRecurrence,
        subSteps = overrideSubSteps
    )

    fun pushUndoSnapshot(snap: DetailEditSnapshot) {
        if (undoStack.lastOrNull() != snap) {
            undoStack.add(snap)
            if (undoStack.size > 30) {
                undoStack.removeAt(0)
            }
        }
    }

    fun persistSnapshot(
        snap: DetailEditSnapshot,
        replaceSubSteps: Boolean,
        badge: String? = "已自动保存"
    ) {
        val safeTitle = snap.title.trim().ifEmpty { lastSavedSnapshot.title }
        val normalized = snap.copy(title = safeTitle)
        lastSavedSnapshot = normalized
        if (replaceSubSteps) {
            pendingSubStepTarget = normalized.subSteps
        }
        onSave(
            task.id,
            normalized.title,
            normalized.nextAction,
            normalized.notes,
            normalized.weight,
            normalized.remindTimeText,
            normalized.dueTimeText,
            normalized.tagsText,
            normalized.recurrence,
            if (replaceSubSteps) normalized.subSteps else null,
            true
        )
        if (badge != null) {
            statusBadgeText = badge
        }
    }

    fun commitDiscreteChange(
        replaceSubSteps: Boolean = false,
        beforeSnap: DetailEditSnapshot? = null,
        transform: (DetailEditSnapshot) -> DetailEditSnapshot
    ) {
        val current = buildCurrentSnapshot()
        val next = transform(current)
        if (next == current) return
        if (beforeSnap != null) {
            pushUndoSnapshot(beforeSnap)
        } else {
            if (current != lastSavedSnapshot) {
                pushUndoSnapshot(lastSavedSnapshot)
            }
            pushUndoSnapshot(current)
        }
        title = next.title
        nextAction = next.nextAction
        notes = next.notes
        weightSlider = next.weight.toFloat()
        remindTimeText = next.remindTimeText
        dueTimeText = next.dueTimeText
        tagsText = next.tagsText
        recurrence = next.recurrence
        localSubSteps = next.subSteps
        persistSnapshot(next, replaceSubSteps = replaceSubSteps)
    }

    fun flushPendingTextEdits() {
        val current = buildCurrentSnapshot()
        if (current != lastSavedSnapshot) {
            val stepsChanged = current.subSteps != lastSavedSnapshot.subSteps
            pushUndoSnapshot(lastSavedSnapshot)
            persistSnapshot(current, replaceSubSteps = stepsChanged, badge = null)
        }
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeAt(undoStack.lastIndex)
        val stepsChanged = prev.subSteps != localSubSteps
        title = prev.title
        nextAction = prev.nextAction
        notes = prev.notes
        weightSlider = prev.weight.toFloat()
        remindTimeText = prev.remindTimeText
        dueTimeText = prev.dueTimeText
        tagsText = prev.tagsText
        recurrence = prev.recurrence
        localSubSteps = prev.subSteps
        replanError = null
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        persistSnapshot(prev, replaceSubSteps = stepsChanged, badge = "已撤回")
    }

    // 顶部轻状态字 1.5s 后自动淡出，零打断
    LaunchedEffect(statusBadgeText) {
        if (statusBadgeText != null) {
            delay(1500L)
            statusBadgeText = null
        }
    }

    // 文本字段 500ms 防抖自动保存（连续打字合并为 1 条撤回记录，不丢光标）
    LaunchedEffect(title, nextAction, notes, tagsText) {
        val current = buildCurrentSnapshot()
        if (current == lastSavedSnapshot) return@LaunchedEffect
        delay(500L)
        val settled = buildCurrentSnapshot()
        if (settled != lastSavedSnapshot && settled.title.trim().isNotEmpty()) {
            pushUndoSnapshot(lastSavedSnapshot)
            persistSnapshot(settled, replaceSubSteps = false)
        }
    }

    // 外部（如 AI 引导页或通知快捷顺延）更新提醒时间或子步骤时同步到本地显示
    LaunchedEffect(task.remindAtMillis) {
        val formatted = TimeUtils.formatDateTime(task.remindAtMillis, timezone)
        if (formatted != remindTimeText && remindTimeText == lastSavedSnapshot.remindTimeText) {
            remindTimeText = formatted
            lastSavedSnapshot = lastSavedSnapshot.copy(remindTimeText = formatted)
        }
    }
    val dbSteps = taskWithSubSteps.orderedSubSteps.map { it.content to it.isDone }
    LaunchedEffect(pendingSubStepTarget) {
        if (pendingSubStepTarget != null) {
            delay(1_500L)
            pendingSubStepTarget = null
        }
    }
    LaunchedEffect(dbSteps) {
        val awaiting = pendingSubStepTarget
        if (awaiting != null) {
            if (dbSteps == awaiting) {
                pendingSubStepTarget = null
            }
            // 等待本次异步写库回流期间忽略旧中间快照，防止连续快速勾选子步骤被旧发射回滚
            return@LaunchedEffect
        }
        if (dbSteps != localSubSteps && localSubSteps == lastSavedSnapshot.subSteps) {
            localSubSteps = dbSteps
            lastSavedSnapshot = lastSavedSnapshot.copy(subSteps = dbSteps)
        }
    }

    val latestFlush by rememberUpdatedState<() -> Unit>({
        if (!skipDisposeFlush) flushPendingTextEdits()
    })
    DisposableEffect(task.id) {
        onDispose { latestFlush() }
    }
    BackHandler {
        flushPendingTextEdits()
        onBack()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clearFocusOnTapOutside()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 顶部栏：返回 + 备忘详情 + 轻状态提示 | 右侧：AI 透明极光引导键 + 撤回 + 删除
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianGlassCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        onClick = {
                            flushPendingTextEdits()
                            onBack()
                        }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "备忘详情",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        AnimatedVisibility(
                            visible = statusBadgeText != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Text(
                                text = statusBadgeText.orEmpty(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = tokens.semanticGreen,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (task.status == TaskStatus.TODO) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .bounceClick(onClick = {
                                    flushPendingTextEdits()
                                    onStartStepGuide(task.id)
                                })
                                .auroraSquircleTileSurface(
                                    cornerRadius = 11.dp,
                                    tokens = tokens,
                                    elevation = 0.dp,
                                    transparentGlass = true,
                                    auroraPhaseOffset = -0.08f
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            GeminiFourPointStarIcon(size = 24.dp, auroraPhaseOffset = -0.08f)
                        }
                    }
                    ObsidianGlassCircleButton(
                        icon = Icons.Default.Undo,
                        contentDescription = "撤回修改",
                        tint = if (undoStack.isNotEmpty()) tokens.accentBlue else tokens.textMuted,
                        enabled = undoStack.isNotEmpty(),
                        onClick = { performUndo() }
                    )
                    ObsidianGlassCircleButton(
                        icon = Icons.Default.DeleteOutline,
                        contentDescription = "删除",
                        tint = tokens.semanticUrgent,
                        onClick = { showDeleteConfirm = true }
                    )
                }
            }

            // 内容优先流：任务内容 → 执行子步骤 → 提醒与周期 → 优先级与标签 → 底部操作
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 区块 1：任务内容（打开首屏直接看全标题、背景备注与下一步动作）
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "任务内容",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "修改自动保存",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = tokens.textMuted
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        ObsidianTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = "标题",
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val trimmedTitle = title.trim()
                        val titleChanged = trimmedTitle.isNotEmpty() && trimmedTitle != initialSnapshot.title.trim()
                        val completedCount = localSubSteps.count { it.second }
                        val showReplanBanner = titleChanged && dismissedReplanForTitle != trimmedTitle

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
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
                                                text = "标题已变更 · 可用 AI 重排动作、步骤与备注",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tokens.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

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
                                            if (completedCount > 0) {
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
                                                        val beforeReplan = buildCurrentSnapshot()
                                                        val completedList = localSubSteps.filter { it.second }.map { it.first }
                                                        val pendingList = localSubSteps.filter { !it.second }.map { it.first }
                                                        onReplanDraft(
                                                            initialSnapshot.title,
                                                            trimmedTitle,
                                                            nextAction,
                                                            notes,
                                                            completedList,
                                                            pendingList
                                                        ).fold(
                                                            onSuccess = { res ->
                                                                val kept = if (keepCompletedSteps) {
                                                                    localSubSteps.filter { it.second }
                                                                } else emptyList()
                                                                val newOnes = res.subSteps
                                                                    .map { it.trim() }
                                                                    .filter { it.isNotEmpty() }
                                                                    .map { it to false }
                                                                commitDiscreteChange(
                                                                    replaceSubSteps = true,
                                                                    beforeSnap = beforeReplan
                                                                ) { cur ->
                                                                    cur.copy(
                                                                        nextAction = res.nextAction.ifBlank { cur.nextAction },
                                                                        notes = res.notes.ifBlank { cur.notes },
                                                                        subSteps = kept + newOnes
                                                                    )
                                                                }
                                                                dismissedReplanForTitle = trimmedTitle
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

                        Spacer(Modifier.height(12.dp))
                        ObsidianTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = "背景与备注（金额、单号、联系人等）",
                            singleLine = false,
                            minLines = 2,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        ObsidianTextField(
                            value = nextAction,
                            onValueChange = { nextAction = it },
                            label = "下一步可执行动作",
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 区块 2：执行子步骤（紧贴任务内容，打开详情即见即勾即加，全部支持一键撤回）
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "执行子步骤",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = tokens.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.18f else 0.10f),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = "${localSubSteps.count { it.second }} / ${localSubSteps.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (localSubSteps.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                localSubSteps.forEachIndexed { idx, (content, isDone) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = isDone,
                                            onCheckedChange = { checked ->
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                commitDiscreteChange(replaceSubSteps = true) { cur ->
                                                    cur.copy(
                                                        subSteps = cur.subSteps.toMutableList().also {
                                                            it[idx] = content to checked
                                                        }
                                                    )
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
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            commitDiscreteChange(replaceSubSteps = true) { cur ->
                                                cur.copy(
                                                    subSteps = cur.subSteps.toMutableList().also { it.removeAt(idx) }
                                                )
                                            }
                                        }) {
                                            Icon(Icons.Default.DeleteOutline, "删除步骤", tint = tokens.textMuted, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (idx < localSubSteps.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = tokens.rimBorder.copy(alpha = 0.45f),
                                            modifier = Modifier.padding(start = 42.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        commitDiscreteChange(replaceSubSteps = true) { cur ->
                                            cur.copy(subSteps = cur.subSteps + (clean to false))
                                        }
                                        newStepText = ""
                                    }
                                }
                            )
                        }
                    }
                }

                // 区块 3：提醒与周期
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "提醒与周期",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = tokens.textPrimary
                            )
                            Text(
                                text = TimeUtils.formatTimezoneChinese(timezone, includeOffset = true),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        ObsidianDateTimeDropdownField(
                            label = "提醒时间",
                            value = remindTimeText,
                            placeholder = "点击选择提醒日期与时间",
                            timezone = timezone,
                            expanded = expandedTimePicker == "remind",
                            allowClear = false,
                            onToggleExpand = {
                                expandedTimePicker = if (expandedTimePicker == "remind") null else "remind"
                            },
                            onSelectDateTime = { picked ->
                                commitDiscreteChange { cur -> cur.copy(remindTimeText = picked) }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (expandedTimePicker != "remind") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DetailQuickPill(
                                    text = "+30m",
                                    tint = tokens.textPrimary,
                                    active = false,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val next = TimeUtils.formatDateTime(System.currentTimeMillis() + 30 * 60_000L, timezone)
                                    commitDiscreteChange { cur -> cur.copy(remindTimeText = next) }
                                }
                                DetailQuickPill(
                                    text = "+2h",
                                    tint = tokens.textPrimary,
                                    active = false,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val next = TimeUtils.formatDateTime(System.currentTimeMillis() + 120 * 60_000L, timezone)
                                    commitDiscreteChange { cur -> cur.copy(remindTimeText = next) }
                                }
                                DetailQuickPill(
                                    text = "明早 9:30",
                                    tint = tokens.accentBlue,
                                    active = false,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val next = TimeUtils.formatDateTime(TimeUtils.computeNextMorning930(timezone), timezone)
                                    commitDiscreteChange { cur -> cur.copy(remindTimeText = next) }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "重复周期",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.textSecondary
                            )
                            val ruleOptions = listOf(
                                RecurrenceRule.NONE to "不重复",
                                RecurrenceRule.DAILY to "每天",
                                RecurrenceRule.WEEKDAYS to "工作日",
                                RecurrenceRule.WEEKLY to "每周",
                                RecurrenceRule.MONTHLY to "每月"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.72f else 0.85f))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                ruleOptions.forEach { (code, label) ->
                                    val active = recurrence == code
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(11.dp))
                                            .then(
                                                if (active) {
                                                    Modifier
                                                        .shadow(
                                                            elevation = if (tokens.isDark) 2.dp else 3.dp,
                                                            shape = RoundedCornerShape(11.dp),
                                                            ambientColor = tokens.shadowAmbient,
                                                            spotColor = tokens.shadowContact
                                                        )
                                                        .background(tokens.surfaceCardElevated)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                commitDiscreteChange { cur -> cur.copy(recurrence = code) }
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) tokens.accentBlue else tokens.textSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        ObsidianDateTimeDropdownField(
                            label = "硬截止时间（选填）",
                            value = dueTimeText,
                            placeholder = "点击选择硬截止日期与时间",
                            timezone = timezone,
                            expanded = expandedTimePicker == "due",
                            allowClear = true,
                            onToggleExpand = {
                                expandedTimePicker = if (expandedTimePicker == "due") null else "due"
                            },
                            onSelectDateTime = { picked ->
                                commitDiscreteChange { cur -> cur.copy(dueTimeText = picked) }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 区块 4：优先级与标签（高辨识度粗轨渐变滑块 + 70/90 门槛刻度 + 三档快选）
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "优先级权重",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = "≥90 强提醒",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textMuted
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = weightTint.copy(alpha = if (tokens.isDark) 0.22f else 0.14f),
                                border = BorderStroke(0.75.dp, weightTint.copy(alpha = 0.45f)),
                                tonalElevation = 0.dp
                            ) {
                                Text(
                                    text = "$currentWeight · ${weightLevelLabel(currentWeight)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = weightTint,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DetailQuickPill(
                                text = "死磕 95",
                                tint = tokens.semanticUrgent,
                                active = currentWeight >= 90,
                                modifier = Modifier.weight(1f)
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                commitDiscreteChange { cur -> cur.copy(weight = 95) }
                            }
                            DetailQuickPill(
                                text = "重点 85",
                                tint = tokens.semanticWarning,
                                active = currentWeight in 70..89,
                                modifier = Modifier.weight(1f)
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                commitDiscreteChange { cur -> cur.copy(weight = 85) }
                            }
                            DetailQuickPill(
                                text = "常规 55",
                                tint = tokens.accentBlue,
                                active = currentWeight < 70,
                                modifier = Modifier.weight(1f)
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                commitDiscreteChange { cur -> cur.copy(weight = 55) }
                            }
                        }

                        DetailWeightSlider(
                            value = weightSlider,
                            onDragStart = {
                                if (!isDraggingWeight) {
                                    isDraggingWeight = true
                                    weightBeforeDrag = buildCurrentSnapshot()
                                }
                            },
                            onValueChange = { weightSlider = it },
                            onValueChangeFinished = {
                                val finalWeight = weightSlider.roundToInt()
                                val base = weightBeforeDrag ?: lastSavedSnapshot
                                isDraggingWeight = false
                                weightBeforeDrag = null
                                if (finalWeight != base.weight) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    if (base != lastSavedSnapshot) {
                                        pushUndoSnapshot(lastSavedSnapshot)
                                    }
                                    pushUndoSnapshot(base)
                                    persistSnapshot(buildCurrentSnapshot(overrideWeight = finalWeight), replaceSubSteps = false)
                                }
                            },
                            accentColor = weightTint,
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = tokens.rimBorder.copy(alpha = 0.5f)
                        )

                        ObsidianTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = "标签（逗号分隔）",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 底部快捷完结 / 归档区（已彻底取消冗余“保存修改并同步闹钟”按钮）
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (task.status == TaskStatus.TODO) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .bounceClick {
                                    skipDisposeFlush = true
                                    val snap = buildCurrentSnapshot()
                                    val safeTitle = snap.title.trim().ifEmpty { lastSavedSnapshot.title }
                                    val stepsToSave = if (snap.subSteps != lastSavedSnapshot.subSteps) snap.subSteps else null
                                    onSaveAndMarkDone(
                                        task.id,
                                        safeTitle,
                                        snap.nextAction,
                                        snap.notes,
                                        snap.weight,
                                        snap.remindTimeText,
                                        snap.dueTimeText,
                                        snap.tagsText,
                                        snap.recurrence,
                                        stepsToSave
                                    )
                                    onBack()
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.semanticGreen.copy(alpha = if (tokens.isDark) 0.18f else 0.12f),
                            border = BorderStroke(0.75.dp, tokens.semanticGreen.copy(alpha = 0.4f)),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 13.dp),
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
                                    skipDisposeFlush = true
                                    val snap = buildCurrentSnapshot()
                                    val safeTitle = snap.title.trim().ifEmpty { lastSavedSnapshot.title }
                                    val stepsToSave = if (snap.subSteps != lastSavedSnapshot.subSteps) snap.subSteps else null
                                    onSaveAndArchive(
                                        task.id,
                                        safeTitle,
                                        snap.nextAction,
                                        snap.notes,
                                        snap.weight,
                                        snap.remindTimeText,
                                        snap.dueTimeText,
                                        snap.tagsText,
                                        snap.recurrence,
                                        stepsToSave
                                    )
                                    onBack()
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.surfaceSubtle,
                            border = BorderStroke(0.75.dp, tokens.rimBorderStrong),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 13.dp),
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
                                .bounceClick {
                                    flushPendingTextEdits()
                                    onReopen(task.id)
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.accentBlue.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, tokens.accentBlue.copy(alpha = 0.4f)),
                            tonalElevation = 0.dp
                        ) {
                            Box(modifier = Modifier.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                                Text("重新激活待办", color = tokens.accentBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 低调创建元信息底注（取代原先霸屏的顶部大分数横幅）
                Text(
                    text = "${if (task.isExplicitTime) "显式时间" else "AI 自动排期"} · 创建于 ${
                        TimeUtils.formatDateTime(task.createdAtMillis, timezone)
                    }" + buildString {
                        if (task.snoozeCount > 0) append(" · 已顺延 ${task.snoozeCount} 次")
                        if (task.lifetimeNagCount > 0) append(" · 催办 ${task.lifetimeNagCount} 次")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = tokens.textMuted.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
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
                    skipDisposeFlush = true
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

/**
 * 高辨识度分段刻度权重滑块：
 * - 12dp 清晰底槽 + 70/90 门槛刻度标记 + 发光渐变激活进度条 + 26dp 实体浮雕圆润滑珠
 * - 拖动过程零落库丝滑微调，点击或松手时触发 onValueChangeFinished 立即自动保存
 */
@Composable
private fun DetailWeightSlider(
    value: Float,
    onDragStart: () -> Unit,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val density = LocalDensity.current
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    val fraction = (value / 100f).coerceIn(0f, 1f)
    val thumbSize = 26.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        val thumbHalfPx = with(density) { (thumbSize / 2).toPx() }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(thumbHalfPx) {
                    detectTapGestures { offset ->
                        val usable = (size.width - thumbHalfPx * 2f).coerceAtLeast(1f)
                        val ratio = ((offset.x - thumbHalfPx) / usable).coerceIn(0f, 1f)
                        latestOnDragStart()
                        latestOnValueChange(ratio * 100f)
                        latestOnValueChangeFinished()
                    }
                }
                .pointerInput(thumbHalfPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { latestOnDragStart() },
                        onDragEnd = { latestOnValueChangeFinished() },
                        onDragCancel = { latestOnValueChangeFinished() }
                    ) { change, _ ->
                        change.consume()
                        val usable = (size.width - thumbHalfPx * 2f).coerceAtLeast(1f)
                        val ratio = ((change.position.x - thumbHalfPx) / usable).coerceIn(0f, 1f)
                        latestOnValueChange(ratio * 100f)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val thumbPx = with(density) { thumbSize.toPx() }
            val trackWidthPx = (constraints.maxWidth - thumbPx).coerceAtLeast(1f)
            val thumbOffsetX = (trackWidthPx * fraction).roundToInt()

            // 12dp 高对比度圆角凹槽底轨（含细腻边线与 70 / 90 门槛刻度线）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (tokens.isDark) Color.White.copy(alpha = 0.12f)
                        else Color(0xFF0F172A).copy(alpha = 0.10f)
                    )
                    .border(
                        width = 0.75.dp,
                        color = if (tokens.isDark) Color.White.copy(alpha = 0.14f) else tokens.rimBorder,
                        shape = RoundedCornerShape(999.dp)
                    )
            ) {
                // 发光渐变激活进度条
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    accentColor.copy(alpha = 0.62f),
                                    accentColor
                                )
                            )
                        )
                )

                // 70（重点）与 90（死磕强提醒）门槛分界刻度
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.70f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(Color.White.copy(alpha = if (tokens.isDark) 0.42f else 0.72f))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(tokens.semanticUrgent.copy(alpha = 0.85f))
                    )
                }
            }

            // 26dp 实体浮雕发光滑珠（内部高亮色芯 + 外白环，一眼醒目）
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffsetX, 0) }
                    .size(thumbSize)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = accentColor.copy(alpha = 0.55f),
                        spotColor = accentColor.copy(alpha = 0.65f)
                    )
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }

        // 底部轻标尺提示，让分档一目了然
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "0 常规",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tokens.textMuted
            )
            Text(
                text = "70 重点",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tokens.semanticWarning.copy(alpha = 0.85f)
            )
            Text(
                text = "90 死磕",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tokens.semanticUrgent.copy(alpha = 0.90f)
            )
        }
    }
}

@Composable
private fun DetailQuickPill(
    text: String,
    tint: Color,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Surface(
        modifier = modifier.bounceClick(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (active) {
            tint.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
        } else {
            tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.62f else 0.78f)
        },
        border = BorderStroke(
            width = if (active) 1.2.dp else 0.6.dp,
            color = if (active) tint.copy(alpha = 0.65f) else tokens.rimBorder.copy(alpha = 0.7f)
        ),
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = tint,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
