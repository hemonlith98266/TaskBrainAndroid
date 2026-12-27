package com.hemon.taskbrain.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.ai.AiTaskDraft
import com.hemon.taskbrain.ai.BatchPreviewItem
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.ui.components.ObsidianDateTimeDropdownField
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianInWindowBottomSheet
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.PrismaticPullToScoreBadge
import com.hemon.taskbrain.ui.components.samplePrioritySpectrum
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.weightLevelLabel
import com.hemon.taskbrain.util.TimeUtils
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * AI 批量预览勾选同窗口抽屉（集成 Gemini 流光磁吸手拉调分 + 左侧存根色温实时联动）
 * 遵循审计第 7 节：批量页只做勾选、拉分与变化摘要，点某条以宽敞同窗口抽屉微调细节。
 */
@Composable
fun BatchPreviewSheet(
    items: List<BatchPreviewItem>,
    isVisible: Boolean = true,
    timezone: String = ZoneId.systemDefault().id,
    onMinimize: () -> Unit,
    onDiscard: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onToggleTopPriority: (String) -> Unit,
    onScoreChange: (String, Int) -> Unit,
    onUpdateItemDraft: (String, AiTaskDraft) -> Unit,
    onCommitSelected: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    var cachedItems by remember { mutableStateOf(items) }
    var editingItem by remember { mutableStateOf<BatchPreviewItem?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val sheetVisible = items.isNotEmpty() && isVisible
    LaunchedEffect(items) {
        if (items.isNotEmpty()) {
            cachedItems = items
        } else {
            editingItem = null
        }
    }
    LaunchedEffect(sheetVisible) {
        if (sheetVisible) isSubmitting = false
    }

    val activeItems = if (items.isNotEmpty()) items else cachedItems
    val selectedCount = activeItems.count { it.selected }

    ObsidianInWindowBottomSheet(
        visible = sheetVisible,
        onDismiss = onMinimize,
        containerColor = tokens.surfaceCardElevated,
        maxHeightFraction = 0.88f
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ObsidianIconSquircle(
                    icon = Icons.Default.AutoAwesome,
                    tint = tokens.accentBlue,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI 已拆解 ${activeItems.size} 条备忘",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "横拉右侧分值胶囊可实时磁吸调分 · 点击卡片微调细节",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                activeItems.forEach { item ->
                    key(item.localKey) {
                        BatchPreviewTicketRow(
                            item = item,
                            timezone = timezone,
                            onToggleSelect = { onToggleSelect(item.localKey) },
                            onToggleTopPriority = { onToggleTopPriority(item.localKey) },
                            onScoreChange = { newScore -> onScoreChange(item.localKey, newScore) },
                            onEdit = { editingItem = item }
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    modifier = Modifier
                        .weight(0.85f)
                        .bounceClick(onClick = onDiscard),
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.surfaceSubtle,
                    border = BorderStroke(0.75.dp, tokens.rimBorderStrong)
                ) {
                    Box(modifier = Modifier.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                        Text("放弃", color = tokens.textSecondary, fontWeight = FontWeight.Medium)
                    }
                }
                Button(
                    enabled = sheetVisible && selectedCount > 0 && !isSubmitting,
                    onClick = {
                        if (!isSubmitting) {
                            isSubmitting = true
                            onCommitSelected()
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentBlue,
                        contentColor = tokens.onAccent
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("确认入库已选 $selectedCount 项", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    SingleDraftEditSheet(
        item = editingItem,
        timezone = timezone,
        onDismiss = { editingItem = null },
        onConfirm = { localKey, updated ->
            onUpdateItemDraft(localKey, updated)
            editingItem = null
        }
    )
}

@Composable
private fun BatchPreviewTicketRow(
    item: BatchPreviewItem,
    timezone: String,
    onToggleSelect: () -> Unit,
    onToggleTopPriority: () -> Unit,
    onScoreChange: (Int) -> Unit,
    onEdit: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val draft = item.draft
    val initialScore = draft.priorityScore
    val initProgress = ((initialScore - 1) / 4f).coerceIn(0f, 1f)
    var stubColors by remember(item.localKey) {
        mutableStateOf(samplePrioritySpectrum(initProgress))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = tokens.surfaceCard,
        border = BorderStroke(
            width = 0.85.dp,
            color = if (item.selected) stubColors.second.copy(alpha = 0.45f) else tokens.rimBorder
        ),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // 左侧联动色温存根条（随 Gemini 手拉调分实时从冰蓝燃成绯红）
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(Brush.verticalGradient(listOf(stubColors.first, stubColors.second)))
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .bounceClick(onClick = onEdit)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Checkbox(
                        checked = item.selected,
                        onCheckedChange = { onToggleSelect() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = tokens.accentBlue,
                            uncheckedColor = tokens.textMuted,
                            checkmarkColor = tokens.onAccent
                        ),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = draft.title.ifBlank { item.resolvedTargetTitle ?: "未命名备忘" },
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "编辑",
                        tint = tokens.textMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }

                if (draft.nextAction.isNotBlank()) {
                    Text(
                        text = "▶ ${draft.nextAction}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                item.warningBanner?.let { banner ->
                    Text(
                        text = "⚠ $banner",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.semanticWarning,
                        maxLines = 2
                    )
                }

                // 底行：时间 + 周期/标签 + 右侧 Gemini 流光磁吸手拉调分胶囊
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val recur = RecurrenceRule.displayLabel(draft.recurrence)
                    val formattedTime = remember(draft.remindTime, timezone) {
                        val raw = draft.remindTime.trim()
                        if (raw.isEmpty()) ""
                        else TimeUtils.parseDateTimeMillis(raw, timezone)
                            ?.let { TimeUtils.formatFriendly(it, timezone) }
                            ?: raw.take(16)
                    }
                    val meta = buildString {
                        if (formattedTime.isNotBlank()) append(formattedTime)
                        if (recur.isNotEmpty()) append(" · $recur")
                        draft.tags.firstOrNull()?.let { append(" · #$it") }
                    }
                    Text(
                        text = meta.ifBlank { "自动排期" },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        modifier = Modifier.bounceClick(onClick = onToggleTopPriority),
                        shape = RoundedCornerShape(999.dp),
                        color = if (item.setAsTopPriority) tokens.semanticWarning.copy(alpha = 0.16f) else tokens.surfaceSubtle,
                        border = BorderStroke(
                            width = 0.75.dp,
                            color = if (item.setAsTopPriority) tokens.semanticWarning else tokens.rimBorder
                        )
                    ) {
                        Text(
                            text = if (item.setAsTopPriority) "此刻" else "专注",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (item.setAsTopPriority) FontWeight.Bold else FontWeight.Medium,
                            color = if (item.setAsTopPriority) tokens.semanticWarning else tokens.textSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    PrismaticPullToScoreBadge(
                        score = draft.priorityScore,
                        onScoreChange = onScoreChange,
                        isDarkTheme = tokens.isDark,
                        exactWeight = draft.weight,
                        onSpectrumColorsChanged = { colors -> stubColors = colors }
                    )
                }
            }
        }
    }
}

/**
 * 微调备忘细节同窗口底部抽屉（替代窄 AlertDialog，展开内联下拉月历宽敞舒展、滚动顺滑）
 */
@Composable
private fun SingleDraftEditSheet(
    item: BatchPreviewItem?,
    timezone: String,
    onDismiss: () -> Unit,
    onConfirm: (String, AiTaskDraft) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    var cachedItem by remember { mutableStateOf(item) }
    LaunchedEffect(item) {
        if (item != null) cachedItem = item
    }
    val active = item ?: cachedItem

    ObsidianInWindowBottomSheet(
        visible = item != null,
        onDismiss = onDismiss,
        containerColor = tokens.surfaceCardElevated,
        fillMaxHeight = true,
        maxHeightFraction = 0.90f
    ) { _ ->
        if (active != null) {
            val draft = active.draft
            var title by remember(active.localKey, draft) { mutableStateOf(draft.title) }
            var nextAction by remember(active.localKey, draft) { mutableStateOf(draft.nextAction) }
            var weightSlider by remember(active.localKey, draft) { mutableFloatStateOf(draft.weight.coerceIn(0, 100).toFloat()) }
            var remindTime by remember(active.localKey, draft) { mutableStateOf(draft.remindTime) }
            var dueTime by remember(active.localKey, draft) { mutableStateOf(draft.dueTime) }
            var tagsText by remember(active.localKey, draft) { mutableStateOf(draft.tags.joinToString(", ")) }
            var notes by remember(active.localKey, draft) { mutableStateOf(draft.notes) }
            var stepsText by remember(active.localKey, draft) { mutableStateOf(draft.subSteps.joinToString("\n")) }
            var expandedTimePicker by remember(active.localKey, draft) { mutableStateOf<String?>(null) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ObsidianIconSquircle(
                            icon = Icons.Default.Edit,
                            tint = tokens.accentBlue,
                            size = 34.dp,
                            iconSize = 17.dp
                        )
                        Text(
                            text = "微调备忘细节",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.Bold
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

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianTextField(title, { title = it }, "锁屏短标题", Modifier.fillMaxWidth())
                    ObsidianTextField(nextAction, { nextAction = it }, "首行可执行动作", Modifier.fillMaxWidth())
                    val editWeight = weightSlider.roundToInt().coerceIn(0, 100)
                    val editWeightAccent = tokens.weightAccent(editWeight)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surfaceSubtle,
                        border = BorderStroke(0.75.dp, tokens.rimBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "权重 · ${weightLevelLabel(editWeight)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.textSecondary
                                )
                                Text(
                                    text = "$editWeight",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = editWeightAccent
                                )
                            }
                            Slider(
                                value = weightSlider,
                                onValueChange = { weightSlider = it },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = editWeightAccent,
                                    activeTrackColor = editWeightAccent,
                                    inactiveTrackColor = tokens.rimBorderStrong
                                )
                            )
                        }
                    }
                    ObsidianDateTimeDropdownField(
                        label = "提醒时间",
                        value = remindTime,
                        placeholder = "点击选择提醒日期与时间",
                        timezone = timezone,
                        expanded = expandedTimePicker == "remind",
                        allowClear = false,
                        onToggleExpand = {
                            expandedTimePicker = if (expandedTimePicker == "remind") null else "remind"
                        },
                        onSelectDateTime = { remindTime = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ObsidianDateTimeDropdownField(
                        label = "硬截止时间（可选）",
                        value = dueTime,
                        placeholder = "点击选择硬截止日期与时间",
                        timezone = timezone,
                        expanded = expandedTimePicker == "due",
                        allowClear = true,
                        onToggleExpand = {
                            expandedTimePicker = if (expandedTimePicker == "due") null else "due"
                        },
                        onSelectDateTime = { dueTime = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ObsidianTextField(tagsText, { tagsText = it }, "标签（逗号分隔）", Modifier.fillMaxWidth())
                    ObsidianTextField(
                        value = stepsText,
                        onValueChange = { stepsText = it },
                        label = "子步骤（每行一条）",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ObsidianTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "关键背景备注",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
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
                        Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("取消", color = tokens.textSecondary, fontWeight = FontWeight.Medium)
                        }
                    }
                    Button(
                        onClick = {
                            val parsedTags = tagsText.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }
                            onConfirm(
                                active.localKey,
                                draft.copy(
                                    title = title.trim(),
                                    nextAction = nextAction.trim(),
                                    weight = weightSlider.roundToInt().coerceIn(0, 100),
                                    remindTime = remindTime.trim(),
                                    dueTime = dueTime.trim(),
                                    tags = parsedTags,
                                    notes = notes.trim(),
                                    subSteps = stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                )
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentBlue,
                            contentColor = tokens.onAccent
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("保存修改", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
