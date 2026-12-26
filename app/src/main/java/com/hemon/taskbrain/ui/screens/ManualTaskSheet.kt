package com.hemon.taskbrain.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianDateTimeDropdownField
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianInWindowBottomSheet
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.rememberReduceMotion
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.weightLevelLabel
import com.hemon.taskbrain.util.TimeUtils
import kotlin.math.roundToInt

/**
 * 手动新增备忘同窗口底部抽屉（零新 Window 冷启动掉帧，统一 120Hz 滑入/滑出）
 */
@Composable
fun ManualTaskSheet(
    visible: Boolean,
    timezone: String,
    defaultTempFocusMinutes: Int,
    existingTags: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, Int, String, String, String, String, Boolean) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current

    var title by remember { mutableStateOf("") }
    var nextAction by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var weightSlider by remember { mutableFloatStateOf(75f) }
    var remindTime by remember {
        mutableStateOf(TimeUtils.formatDateTime(System.currentTimeMillis() + 60 * 60_000L, timezone))
    }
    var selectedQuickTime by remember { mutableStateOf<String?>(null) }
    var dueTime by remember { mutableStateOf("") }
    var expandedTimePicker by remember { mutableStateOf<String?>(null) }
    var tagsText by remember { mutableStateOf("") }
    var recurrence by remember { mutableStateOf(RecurrenceRule.NONE) }
    var setAsTopPriority by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    // 每次重新打开时刷新默认时间并重置表单状态
    LaunchedEffect(visible) {
        if (visible) {
            isSubmitting = false
            title = ""
            nextAction = ""
            notes = ""
            weightSlider = 75f
            remindTime = TimeUtils.formatDateTime(System.currentTimeMillis() + 60 * 60_000L, timezone)
            selectedQuickTime = null
            dueTime = ""
            expandedTimePicker = null
            tagsText = ""
            recurrence = RecurrenceRule.NONE
            setAsTopPriority = false
            showAdvanced = false
        }
    }

    val weightInt = weightSlider.roundToInt().coerceIn(0, 100)
    val weightAccent by animateColorAsState(
        targetValue = tokens.weightAccent(weightInt),
        animationSpec = tween(180),
        label = "weightAccent"
    )
    val (stubStart, stubEnd) = tokens.stubGradientForWeight(weightInt)
    val advancedFilledCount = listOf(tagsText, dueTime, notes).count { it.isNotBlank() }

    ObsidianInWindowBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        containerColor = tokens.bgCanvas,
        fillMaxHeight = true,
        maxHeightFraction = 0.92f
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // 头部标题栏（与 BatchPreviewSheet 统一风格）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ObsidianIconSquircle(
                    icon = Icons.Default.EditNote,
                    tint = tokens.accentBlue,
                    size = 38.dp,
                    iconSize = 20.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "手动新增备忘",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "录入任务卡片 · 自动接入智能提醒",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
                Surface(
                    modifier = Modifier
                        .size(34.dp)
                        .bounceClick(onClick = onDismiss),
                    shape = CircleShape,
                    color = tokens.surfaceCard,
                    border = BorderStroke(0.75.dp, tokens.rimBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 可滚动分组内容区
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 区块 1：核心内容（锁屏短标题 + 首行具体动作）
                ObsidianCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SheetFormField(
                            value = title,
                            onValueChange = { title = it },
                            label = "锁屏短标题",
                            required = true,
                            placeholder = "例如：提交本月报销单",
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                        )
                        SheetFormField(
                            value = nextAction,
                            onValueChange = { nextAction = it },
                            label = "首行具体动作",
                            placeholder = "第一步最小可执行动作（选填）",
                            leadingIcon = Icons.Default.PlayArrow
                        )
                    }
                }

                // 区块 2：优先级权重（左侧实体票据存根联动色带）+ 此刻专注开关
                ObsidianCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        // 与首页实体票据呼应的左侧色温存根条
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.verticalGradient(listOf(weightAccent, weightAccent.copy(alpha = 0.55f)))
                                )
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 标题行：权重评分 + 实时存根胶囊
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "权重评分",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textSecondary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Brush.horizontalGradient(listOf(stubStart, stubEnd)))
                                            .border(
                                                width = 0.75.dp,
                                                color = weightAccent.copy(alpha = 0.30f),
                                                shape = RoundedCornerShape(999.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = weightLevelLabel(weightInt),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = weightAccent
                                        )
                                    }
                                    Text(
                                        text = "$weightInt",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = weightAccent
                                    )
                                }
                            }

                            // 三档快捷预设胶囊
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val presets = listOf(
                                    Triple("常规", 50, weightInt < 70),
                                    Triple("重点", 75, weightInt in 70..89),
                                    Triple("死磕", 95, weightInt >= 90)
                                )
                                presets.forEach { (label, presetVal, active) ->
                                    val presetColor = tokens.weightAccent(presetVal)
                                    SheetSelectPill(
                                        label = "$label · $presetVal",
                                        selected = active,
                                        activeColor = presetColor,
                                        onClick = { weightSlider = presetVal.toFloat() },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // 自定义精致细轨权重滑块
                            RefinedWeightSlider(
                                value = weightSlider,
                                onValueChange = { weightSlider = it },
                                activeColor = weightAccent,
                                trackColor = tokens.pillTrack,
                                thumbFill = if (tokens.isDark) tokens.surfaceCardElevated else Color.White,
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = tokens.rimBorder
                            )

                            // 此刻专注开关行
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (setAsTopPriority) tokens.semanticWarning.copy(alpha = if (tokens.isDark) 0.14f else 0.10f)
                                        else Color.Transparent
                                    )
                                    .clickable { setAsTopPriority = !setAsTopPriority }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (setAsTopPriority) tokens.semanticWarning.copy(alpha = 0.18f)
                                            else tokens.surfaceSubtle
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = if (setAsTopPriority) tokens.semanticWarning else tokens.textSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "设为此刻专注",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (setAsTopPriority) tokens.semanticWarning else tokens.textPrimary
                                    )
                                    Text(
                                        text = "创建后立即置顶并专注 ${defaultTempFocusMinutes} 分钟",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textSecondary
                                    )
                                }
                                Switch(
                                    checked = setAsTopPriority,
                                    onCheckedChange = { setAsTopPriority = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = tokens.semanticWarning,
                                        uncheckedThumbColor = tokens.surfaceCardElevated,
                                        uncheckedTrackColor = tokens.pillTrack,
                                        uncheckedBorderColor = tokens.rimBorderStrong
                                    )
                                )
                            }
                        }
                    }
                }

                // 区块 3：提醒时间与重复周期
                ObsidianCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            onSelectDateTime = {
                                remindTime = it
                                selectedQuickTime = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 收起态快捷时间胶囊组（展开时间面板时隐藏，消除框内外重复按钮与拥挤）
                        if (expandedTimePicker != "remind") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val quickTimes = listOf(
                                    "+30m" to { TimeUtils.formatDateTime(System.currentTimeMillis() + 30 * 60_000L, timezone) },
                                    "+2h" to { TimeUtils.formatDateTime(System.currentTimeMillis() + 120 * 60_000L, timezone) },
                                    "今晚20:00" to { TimeUtils.formatDateTime(TimeUtils.computeTonight20(timezone), timezone) },
                                    "明早9:30" to { TimeUtils.formatDateTime(TimeUtils.computeNextMorning930(timezone), timezone) }
                                )
                                items(quickTimes) { (label, compute) ->
                                    SheetSelectPill(
                                        label = label,
                                        selected = selectedQuickTime == label,
                                        activeColor = tokens.accentBlue,
                                        onClick = {
                                            remindTime = compute()
                                            selectedQuickTime = label
                                        }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.75.dp, color = tokens.rimBorder)

                        // 重复周期选择
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "重复周期",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textSecondary
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val rules = listOf(
                                RecurrenceRule.NONE to "不重复",
                                RecurrenceRule.DAILY to "每天",
                                RecurrenceRule.WEEKDAYS to "工作日",
                                RecurrenceRule.WEEKLY to "每周",
                                RecurrenceRule.MONTHLY to "每月"
                            )
                            items(rules) { (code, label) ->
                                SheetSelectPill(
                                    label = label,
                                    selected = recurrence == code,
                                    activeColor = tokens.accentBlue,
                                    onClick = { recurrence = code }
                                )
                            }
                        }
                    }
                }

                // 区块 4：更多细节（可折叠，避免首屏过长截断）
                ObsidianCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column {
                        val reduceMotion = rememberReduceMotion()
                        val arrowRotation by animateFloatAsState(
                            targetValue = if (showAdvanced) 180f else 0f,
                            animationSpec = tween(durationMillis = if (reduceMotion) 0 else TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut),
                            label = "advancedArrow"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick { showAdvanced = !showAdvanced }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "标签、截止时间与备注",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                                if (advancedFilledCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(tokens.accentBlue.copy(alpha = 0.14f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "已填 $advancedFilledCount 项",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.accentBlue
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "选填",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.textMuted
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = if (showAdvanced) "收起" else "展开",
                                tint = tokens.textSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = arrowRotation }
                            )
                        }

                        AnimatedVisibility(
                            visible = showAdvanced,
                            enter = if (reduceMotion) fadeIn(tween(120)) else expandVertically(tween(200, easing = TaskBrainMotion.EaseOut)) + fadeIn(tween(140, easing = TaskBrainMotion.EaseOut)),
                            exit = if (reduceMotion) fadeOut(tween(90)) else shrinkVertically(tween(150, easing = TaskBrainMotion.EaseOut)) + fadeOut(tween(100, easing = TaskBrainMotion.EaseOut))
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SheetFormField(
                                    value = tagsText,
                                    onValueChange = { tagsText = it },
                                    label = "标签",
                                    placeholder = "逗号分隔，如 工作, 财务"
                                )
                                if (existingTags.isNotEmpty()) {
                                    val currentTagList = remember(tagsText) {
                                        tagsText.split(",", "，")
                                            .map { it.trim() }
                                            .filter { it.isNotEmpty() }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(existingTags.take(10)) { tag ->
                                            val isSelected = currentTagList.contains(tag)
                                            SheetSelectPill(
                                                label = "#$tag",
                                                selected = isSelected,
                                                activeColor = tokens.semanticIndigo,
                                                onClick = {
                                                    val updated = if (isSelected) {
                                                        currentTagList.filterNot { it == tag }
                                                    } else {
                                                        currentTagList + tag
                                                    }
                                                    tagsText = updated.joinToString(", ")
                                                }
                                            )
                                        }
                                    }
                                }
                                ObsidianDateTimeDropdownField(
                                    label = "硬截止时间（选填）",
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
                                SheetFormField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = "备注背景",
                                    placeholder = "补充上下文、相关人或参考信息",
                                    singleLine = false,
                                    minLines = 3,
                                    maxLines = 5
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }

            // 底部吸底高架操作栏（与 BatchPreviewSheet 统一双胶囊布局）
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = tokens.surfaceCardElevated,
                tonalElevation = 0.dp
            ) {
                Column {
                    HorizontalDivider(thickness = 0.75.dp, color = tokens.rimBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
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
                                modifier = Modifier.padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "取消",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textSecondary
                                )
                            }
                        }

                        Button(
                            enabled = visible && !isSubmitting && title.isNotBlank(),
                            onClick = {
                                if (!isSubmitting) {
                                    isSubmitting = true
                                    onConfirm(
                                        title.trim(),
                                        nextAction.trim(),
                                        notes.trim(),
                                        weightInt,
                                        remindTime.trim(),
                                        dueTime.trim(),
                                        tagsText.trim(),
                                        recurrence,
                                        setAsTopPriority
                                    )
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentBlue,
                                contentColor = tokens.onAccent,
                                disabledContainerColor = tokens.pillTrack,
                                disabledContentColor = tokens.textMuted
                            ),
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier.weight(1.45f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "创建备忘",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 顶置标签 + 无切口圆角填充输入槽，彻底告别 OutlinedTextField 悬浮白洞
 */
@Composable
private fun SheetFormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    textStyle: TextStyle? = null
) {
    val tokens = LocalTaskBrainTokens.current
    var isFocused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) tokens.accentBlue.copy(alpha = 0.85f) else tokens.rimBorder,
        animationSpec = tween(150),
        label = "fieldBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) {
            tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.90f else 0.96f)
        } else {
            tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.62f else 0.78f)
        },
        animationSpec = tween(150),
        label = "fieldBg"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isFocused) tokens.accentBlue else tokens.textSecondary
            )
            if (required) {
                Text(
                    text = "*",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.semanticUrgent
                )
            }
        }

        val resolvedTextStyle = textStyle ?: MaterialTheme.typography.bodyMedium.copy(
            color = tokens.textPrimary
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            textStyle = resolvedTextStyle,
            cursorBrush = SolidColor(tokens.accentBlue),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused },
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .border(
                            width = if (isFocused) 1.25.dp else 0.75.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(
                            horizontal = 13.dp,
                            vertical = if (singleLine) 12.dp else 11.dp
                        ),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (isFocused) tokens.accentBlue else tokens.textMuted,
                            modifier = Modifier
                                .padding(end = 8.dp, top = if (singleLine) 0.dp else 2.dp)
                                .size(17.dp)
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = resolvedTextStyle.copy(
                                    color = tokens.textMuted,
                                    fontWeight = FontWeight.Normal
                                ),
                                maxLines = if (singleLine) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            }
        )
    }
}

/**
 * 统一胶囊选择按钮（带底色、细腻描边、选中态高质感着色与按压回弹）
 */
@Composable
private fun SheetSelectPill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            activeColor.copy(alpha = if (tokens.isDark) 0.22f else 0.13f)
        } else {
            tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.65f else 0.85f)
        },
        animationSpec = tween(150),
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) activeColor.copy(alpha = 0.75f) else tokens.rimBorder,
        animationSpec = tween(150),
        label = "pillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) activeColor else tokens.textSecondary,
        animationSpec = tween(150),
        label = "pillText"
    )

    Surface(
        modifier = modifier.bounceClick(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.dp else 0.75.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 精致细轨权重滑块（6dp 圆角细轨 + 18dp 白瓷/黑曜石环状滑钮，支持点选与拖动及跨档位轻震动）
 */
@Composable
private fun RefinedWeightSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    activeColor: Color,
    trackColor: Color,
    thumbFill: Color,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val thumbRadiusPx = with(LocalDensity.current) { 9.dp.toPx() }
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    var trackWidthPx by remember { mutableIntStateOf(1) }
    var lastBucket by remember { mutableIntStateOf(weightBucket(value.roundToInt())) }

    LaunchedEffect(value.roundToInt()) {
        lastBucket = weightBucket(value.roundToInt())
    }

    fun updateFromX(x: Float) {
        val usable = (trackWidthPx - thumbRadiusPx * 2f).coerceAtLeast(1f)
        val ratio = ((x - thumbRadiusPx) / usable).coerceIn(0f, 1f)
        val newVal = (ratio * 100f).roundToInt().toFloat()
        val newBucket = weightBucket(newVal.roundToInt())
        if (newBucket != lastBucket) {
            lastBucket = newBucket
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        latestOnValueChange(newVal)
    }

    val fraction = (value / 100f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(30.dp)
            .onSizeChanged { trackWidthPx = it.width }
            .pointerInput(Unit) {
                detectTapGestures { offset -> updateFromX(offset.x) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
        ) {
            val trackHeight = 6.dp.toPx()
            val thumbRadius = 9.dp.toPx()
            val usableWidth = (size.width - thumbRadius * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val thumbCenterX = thumbRadius + usableWidth * fraction
            val cr = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            // 底层轨道
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
                size = Size(usableWidth, trackHeight),
                cornerRadius = cr
            )

            // 70 / 90 档位极细刻度点提示
            listOf(0.70f, 0.90f).forEach { mark ->
                val mx = thumbRadius + usableWidth * mark
                if (mx > thumbCenterX + thumbRadius * 0.6f) {
                    drawCircle(
                        color = activeColor.copy(alpha = 0.25f),
                        radius = 1.8.dp.toPx(),
                        center = Offset(mx, centerY)
                    )
                }
            }

            // 已填充激活渐变轨道
            val activeWidth = (thumbCenterX - thumbRadius).coerceAtLeast(0f)
            if (activeWidth > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(activeColor.copy(alpha = 0.68f), activeColor),
                        startX = thumbRadius,
                        endX = thumbCenterX
                    ),
                    topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
                    size = Size(activeWidth, trackHeight),
                    cornerRadius = cr
                )
            }

            // 滑钮外柔和阴影圈
            drawCircle(
                color = activeColor.copy(alpha = 0.18f),
                radius = thumbRadius + 3.dp.toPx(),
                center = Offset(thumbCenterX, centerY)
            )
            // 滑钮外着色环
            drawCircle(
                color = activeColor,
                radius = thumbRadius,
                center = Offset(thumbCenterX, centerY)
            )
            // 滑钮中心白瓷/黑曜石芯
            drawCircle(
                color = thumbFill,
                radius = thumbRadius - 2.6.dp.toPx(),
                center = Offset(thumbCenterX, centerY)
            )
        }
    }
}

private fun weightBucket(weight: Int): Int = when {
    weight >= 90 -> 2
    weight >= 70 -> 1
    else -> 0
}
