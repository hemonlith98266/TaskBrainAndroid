package com.hemon.taskbrain.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.ai.AiClient
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.ui.components.GeminiFourPointStarIcon
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.TaskBrainCanvas
import com.hemon.taskbrain.ui.components.auroraSquircleTileSurface
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.weightLevelLabel
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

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
    var expandedTimePicker by remember(task.id) { mutableStateOf<String?>(null) }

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

    val saveCurrentChanges = {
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

    TaskBrainCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clearFocusOnTapOutside()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 顶部栏：左侧 weight(1f) 留足呼吸空间，右侧 3 个方瓷砖按钮保持等宽正方不挤压
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ObsidianGlassCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        onClick = onBack
                    )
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
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (task.status == TaskStatus.TODO) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .bounceClick(onClick = { onStartStepGuide(task.id) })
                                .auroraSquircleTileSurface(
                                    cornerRadius = 11.dp,
                                    tokens = tokens,
                                    elevation = if (tokens.isDark) 8.dp else 10.dp,
                                    geminiNeonBorder = true
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            GeminiFourPointStarIcon(size = 24.dp)
                        }
                    }
                    ObsidianGlassCircleButton(
                        icon = Icons.Default.Save,
                        contentDescription = "保存",
                        tint = tokens.semanticGreen,
                        onClick = saveCurrentChanges
                    )
                    ObsidianGlassCircleButton(
                        icon = Icons.Default.DeleteOutline,
                        contentDescription = "删除",
                        tint = tokens.semanticUrgent,
                        onClick = { showDeleteConfirm = true }
                    )
                }
            }

            // 固定 5 张卡片含 4 个 Material3 TextField：verticalScroll 一次性构建绝不回收重建，滚动零掉帧
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 62° 双光带各向异性金属拉丝状态卡（drawWithCache 缓存渐变刷，滚动零内存分配）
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
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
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
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$currentWeight",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 34.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "权重分",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                        }
                    }
                }

                // 分组 1：核心信息、标签与权重
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Column {
                        Text(
                            text = "核心信息",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = tokens.textPrimary
                        )
                        Spacer(Modifier.height(14.dp))
                        ObsidianTextField(title, { title = it }, "标题", Modifier.fillMaxWidth())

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

                        Spacer(Modifier.height(14.dp))
                        ObsidianTextField(
                            value = nextAction,
                            onValueChange = { nextAction = it },
                            label = "下一步可执行动作",
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(14.dp))
                        ObsidianTextField(
                            value = tagsText,
                            onValueChange = { tagsText = it },
                            label = "标签（逗号分隔）",
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(Modifier.height(18.dp))
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = tokens.rimBorder.copy(alpha = 0.6f)
                        )
                        Spacer(Modifier.height(16.dp))

                        // 权重区：清晰层次 + 纤细滑块 + 激活态预设胶囊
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
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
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
                                color = weightTint.copy(alpha = if (tokens.isDark) 0.20f else 0.12f),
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

                        Spacer(Modifier.height(12.dp))
                        DetailWeightSlider(
                            value = weightSlider,
                            onValueChange = { weightSlider = it },
                            accentColor = weightTint,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DetailQuickPill(
                                text = "死磕 95",
                                tint = tokens.semanticUrgent,
                                active = currentWeight >= 90,
                                modifier = Modifier.weight(1f)
                            ) { weightSlider = 95f }
                            DetailQuickPill(
                                text = "重点 85",
                                tint = tokens.semanticWarning,
                                active = currentWeight in 70..89,
                                modifier = Modifier.weight(1f)
                            ) { weightSlider = 85f }
                            DetailQuickPill(
                                text = "常规 55",
                                tint = tokens.accentBlue,
                                active = currentWeight < 70,
                                modifier = Modifier.weight(1f)
                            ) { weightSlider = 55f }
                        }
                    }
                }

                // 分组 2：时间与重复周期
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
                                text = timezone,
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
                            onSelectDateTime = { remindTimeText = it },
                            modifier = Modifier.fillMaxWidth()
                        )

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
                                remindTimeText = TimeUtils.formatDateTime(System.currentTimeMillis() + 30 * 60_000L, timezone)
                            }
                            DetailQuickPill(
                                text = "+2h",
                                tint = tokens.textPrimary,
                                active = false,
                                modifier = Modifier.weight(1f)
                            ) {
                                remindTimeText = TimeUtils.formatDateTime(System.currentTimeMillis() + 120 * 60_000L, timezone)
                            }
                            DetailQuickPill(
                                text = "明早 9:30",
                                tint = tokens.accentBlue,
                                active = false,
                                modifier = Modifier.weight(1f)
                            ) {
                                remindTimeText = TimeUtils.formatDateTime(TimeUtils.computeNextMorning930(timezone), timezone)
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
                            // 苹果风一体化分段条：5 档等宽对齐，彻底消除旧版右侧贴边拥挤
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
                                            .clickable { recurrence = code }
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
                            onSelectDateTime = { dueTimeText = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 分组 3：执行子步骤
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
                                    text = if (hasDraftSubStepsChanges) {
                                        "${draftSubSteps.count { it.second }} / ${draftSubSteps.size} 草稿"
                                    } else {
                                        "${steps.count { it.isDone }} / ${steps.size}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (hasDraftSubStepsChanges) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                draftSubSteps.forEachIndexed { idx, (content, isDone) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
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
                                    if (idx < draftSubSteps.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = tokens.rimBorder.copy(alpha = 0.45f),
                                            modifier = Modifier.padding(start = 42.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                steps.forEachIndexed { idx, step ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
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
                                    if (idx < steps.lastIndex) {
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
                ObsidianCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "背景与备注",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = tokens.textPrimary
                        )
                        ObsidianTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = "金额、单号、联系人等补充信息",
                            singleLine = false,
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 底部主操作区
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = saveCurrentChanges,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentBlue,
                            contentColor = tokens.onAccent
                        ),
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

/**
 * 苹果风纤细权重滑块（6dp 圆角轨道 + 20dp 柔影圆形滑珠，替代 Material 3 默认粗条滑块）
 */
@Composable
private fun DetailWeightSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val density = LocalDensity.current
    val fraction = (value / 100f).coerceIn(0f, 1f)
    val thumbSize = 22.dp

    BoxWithConstraints(
        modifier = modifier
            .height(32.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    onValueChange(((offset.x / w).coerceIn(0f, 1f) * 100f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    onValueChange(((change.position.x / w).coerceIn(0f, 1f) * 100f))
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val thumbPx = with(density) { thumbSize.toPx() }
        val trackWidthPx = (constraints.maxWidth - thumbPx).coerceAtLeast(1f)
        val thumbOffsetX = (trackWidthPx * fraction).roundToInt()

        // 轨道底槽
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.78f else 0.90f))
        ) {
            // 激活进度条
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(accentColor)
            )
        }

        // 圆形滑珠
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetX, 0) }
                .size(thumbSize)
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    ambientColor = tokens.shadowAmbient,
                    spotColor = tokens.shadowContact
                )
                .clip(CircleShape)
                .background(if (tokens.isDark) tokens.surfaceCardElevated else Color.White)
                .border(2.dp, accentColor, CircleShape)
        )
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
            tint.copy(alpha = if (tokens.isDark) 0.22f else 0.13f)
        } else {
            tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.62f else 0.78f)
        },
        border = BorderStroke(
            width = if (active) 1.dp else 0.6.dp,
            color = if (active) tint.copy(alpha = 0.55f) else tokens.rimBorder.copy(alpha = 0.7f)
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

/**
 * 与 ObsidianTextField / ObsidianCard 视觉完全统一的内联下拉日期时间选择器：
 * - 收起态：与黑曜/冰瓷输入框一致的圆角玻璃框 + 旋转箭头（选填项支持一键清空）
 * - 展开态：直接卡片内展开迷你月历 + 快捷时刻 + 小时/分钟胶囊条，无系统原生弹窗割裂感
 */
@Composable
private fun ObsidianDateTimeDropdownField(
    label: String,
    value: String,
    placeholder: String,
    timezone: String,
    expanded: Boolean,
    allowClear: Boolean,
    onToggleExpand: () -> Unit,
    onSelectDateTime: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val zone = remember(timezone) { TimeUtils.safeZoneId(timezone) }
    val today = remember(zone) { LocalDate.now(zone) }
    val parsedDateTime = remember(value, timezone) {
        val millis = TimeUtils.parseDateTimeMillis(value, timezone)
        if (millis != null) {
            Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
        } else {
            LocalDateTime.now(zone).withSecond(0).withNano(0)
        }
    }
    var visibleMonth by remember(parsedDateTime.year, parsedDateTime.monthValue) {
        mutableStateOf(YearMonth.of(parsedDateTime.year, parsedDateTime.monthValue))
    }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "dateDropdownArrow"
    )

    fun emitDateTime(date: LocalDate, hour: Int, minute: Int) {
        val zdt = LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, hour, minute).atZone(zone)
        onSelectDateTime(TimeUtils.formatDateTime(zdt.toInstant().toEpochMilli(), timezone))
    }

    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.54f else 0.72f))
            .border(
                width = if (expanded) 1.dp else 0.75.dp,
                color = if (expanded) tokens.accentBlue.copy(alpha = 0.65f) else tokens.rimBorder.copy(alpha = 0.80f),
                shape = shape
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = if (expanded) tokens.accentBlue else tokens.textSecondary
                )
                Text(
                    text = value.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = if (value.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                    color = if (value.isNotBlank()) tokens.textPrimary else tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (allowClear && value.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onSelectDateTime("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "清空时间",
                        tint = tokens.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "收起日期选择" else "展开日期选择",
                tint = if (expanded) tokens.accentBlue else tokens.textSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(arrowRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(200)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            val hourListState = rememberLazyListState()
            val minuteOptions = remember { listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55) }
            val minuteListState = rememberLazyListState()
            LaunchedEffect(expanded) {
                if (expanded) {
                    hourListState.scrollToItem((parsedDateTime.hour - 2).coerceAtLeast(0))
                    val nearestMinIdx = (parsedDateTime.minute / 5).coerceIn(0, minuteOptions.lastIndex)
                    minuteListState.scrollToItem((nearestMinIdx - 2).coerceAtLeast(0))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = tokens.rimBorder.copy(alpha = 0.55f), thickness = 0.6.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, "上月", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = visibleMonth.format(monthFormatter),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                        IconButton(
                            onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronRight, "下月", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.20f else 0.12f))
                            .clickable {
                                visibleMonth = YearMonth.from(today)
                                emitDateTime(today, parsedDateTime.hour, parsedDateTime.minute)
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "今天",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accentBlue
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { w ->
                        Text(
                            text = w,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = tokens.textMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                val firstOfMonth = visibleMonth.atDay(1)
                val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1).coerceIn(0, 6)
                val daysInMonth = visibleMonth.lengthOfMonth()
                val rows = (leadingBlanks + daysInMonth + 6) / 7
                val selectedDate = parsedDateTime.toLocalDate()

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (row in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val dayNum = row * 7 + col - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val cellDate = visibleMonth.atDay(dayNum)
                                    val isSelected = value.isNotBlank() && cellDate == selectedDate
                                    val isToday = cellDate == today
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .padding(horizontal = 2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .then(
                                                when {
                                                    isSelected -> Modifier.background(tokens.accentBlue)
                                                    isToday -> Modifier
                                                        .background(tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.16f else 0.10f))
                                                        .border(0.8.dp, tokens.accentBlue.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                                    else -> Modifier
                                                }
                                            )
                                            .clickable {
                                                emitDateTime(cellDate, parsedDateTime.hour, parsedDateTime.minute)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 13.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isSelected -> tokens.onAccent
                                                isToday -> tokens.accentBlue
                                                else -> tokens.textPrimary
                                            }
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).height(34.dp))
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = tokens.rimBorder.copy(alpha = 0.45f), thickness = 0.6.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(9 to 0, 9 to 30, 14 to 0, 18 to 0, 20 to 0).forEach { (h, m) ->
                        val active = value.isNotBlank() && parsedDateTime.hour == h && parsedDateTime.minute == m
                        val labelText = "%02d:%02d".format(h, m)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.15f)
                                    else tokens.pillTrack.copy(alpha = if (tokens.isDark) 0.65f else 0.78f)
                                )
                                .border(
                                    width = if (active) 0.9.dp else 0.5.dp,
                                    color = if (active) tokens.accentBlue.copy(alpha = 0.6f) else tokens.rimBorder.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { emitDateTime(selectedDate, h, m) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontFeatureSettings = "tnum"),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) tokens.accentBlue else tokens.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "时",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                        modifier = Modifier.width(18.dp)
                    )
                    LazyRow(
                        state = hourListState,
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items((0..23).toList()) { h ->
                            val active = value.isNotBlank() && parsedDateTime.hour == h
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) tokens.accentBlue else tokens.pillTrack.copy(alpha = 0.60f))
                                    .clickable { emitDateTime(selectedDate, h, parsedDateTime.minute) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "%02d".format(h),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) tokens.onAccent else tokens.textPrimary
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "分",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                        modifier = Modifier.width(18.dp)
                    )
                    LazyRow(
                        state = minuteListState,
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(minuteOptions) { m ->
                            val active = value.isNotBlank() && parsedDateTime.minute == m
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) tokens.accentBlue else tokens.pillTrack.copy(alpha = 0.60f))
                                    .clickable { emitDateTime(selectedDate, parsedDateTime.hour, m) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "%02d".format(m),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) tokens.onAccent else tokens.textPrimary
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.accentBlue)
                            .bounceClick(onClick = onToggleExpand)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "完成",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.onAccent
                        )
                    }
                }
            }
        }
    }
}
