package com.hemon.taskbrain.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens

/**
 * 标签筛选与管理面板（性能优化版）
 * - 常驻在现有 Activity 窗口内渲染（不再每次冷创建 ModalBottomSheet Dialog Window / Scrim Window）
 * - 单 Animatable 驱动遮罩透明度与面板位移（纯 draw/graphicsLayer 读取，动画帧零重组）
 * - 点选标签先本地高亮 + 滑出退场，退场完成后才回调 onSelectTag，与首页重过滤彻底错峰
 * - 标签按小批量分块放入 LazyColumn，首帧只组合可视区内的轻量标签胶囊
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagManageSheet(
    visible: Boolean,
    customTags: List<String>,
    legacyTags: List<String>,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
    onAddCustomTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onEnterMultiSelect: () -> Unit,
    onOpenArchiveOverdue: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current
    val scrimColor = MaterialTheme.colorScheme.scrim

    val progress = remember { Animatable(0f) }
    val isClosingState = remember { mutableStateOf(false) }
    val afterDismissActionState = remember { mutableStateOf<(() -> Unit)?>(null) }
    val displayedSelectedTagState = remember { mutableStateOf(selectedTag) }
    var newTagInput by remember { mutableStateOf("") }

    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val latestOnSelectTag by rememberUpdatedState(onSelectTag)
    val latestOnAddCustomTag by rememberUpdatedState(onAddCustomTag)
    val latestOnRemoveTag by rememberUpdatedState(onRemoveTag)

    val requestCloseAction: ((() -> Unit)?) -> Unit = remember {
        { actionAfterClose ->
            if (!isClosingState.value) {
                afterDismissActionState.value = actionAfterClose
                isClosingState.value = true
                latestOnDismiss()
            }
        }
    }

    val selectTagAction: (String) -> Unit = remember(view) {
        { tag ->
            if (!isClosingState.value) {
                val current = displayedSelectedTagState.value
                val nextTag = if (current == tag) null else tag
                displayedSelectedTagState.value = nextTag
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                requestCloseAction { latestOnSelectTag(nextTag) }
            }
        }
    }

    val clearTagAction: () -> Unit = remember(view) {
        {
            if (!isClosingState.value) {
                displayedSelectedTagState.value = null
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                requestCloseAction { latestOnSelectTag(null) }
            }
        }
    }

    val promoteTagAction: (String) -> Unit = remember {
        { tag -> latestOnAddCustomTag(tag) }
    }

    val removeTagAction: (String) -> Unit = remember {
        { tag -> latestOnRemoveTag(tag) }
    }

    LaunchedEffect(visible, selectedTag) {
        if (visible) {
            if (!isClosingState.value) {
                displayedSelectedTagState.value = selectedTag
            }
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            newTagInput = ""
            displayedSelectedTagState.value = selectedTag
            isClosingState.value = false
            // 若上一次退出动画中途被重新打开，先补执行已排队的筛选，避免动作丢失
            val pending = afterDismissActionState.value
            if (pending != null) {
                afterDismissActionState.value = null
                pending()
            }
            progress.animateTo(1f, tween(durationMillis = 190, easing = TaskBrainMotion.EaseOut))
        } else if (isClosingState.value || progress.value > 0.001f) {
            progress.animateTo(0f, tween(durationMillis = 150, easing = FastOutLinearInEasing))
            isClosingState.value = false
            val action = afterDismissActionState.value
            afterDismissActionState.value = null
            action?.invoke()
        }
    }

    val shouldRender = visible || isClosingState.value
    BackHandler(enabled = shouldRender) {
        if (!isClosingState.value) requestCloseAction(null)
    }

    if (!shouldRender) return

    val customChunks = remember(customTags) { customTags.chunked(5) }
    val legacyChunks = remember(legacyTags) { legacyTags.chunked(4) }
    val sheetShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }
    val pillShape = remember { RoundedCornerShape(999.dp) }
    val sectionCardShape = remember { RoundedCornerShape(20.dp) }
    val actionRowShape = remember { RoundedCornerShape(16.dp) }
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelBackgroundInteraction = remember { MutableInteractionSource() }
    val closeInteraction = remember { MutableInteractionSource() }
    val multiSelectInteraction = remember { MutableInteractionSource() }
    val archiveOverdueInteraction = remember { MutableInteractionSource() }
    val clearFilterInteraction = remember { MutableInteractionSource() }
    val handleDragThresholdPx = with(LocalDensity.current) { 42.dp.toPx() }
    var panelHeightPx by remember { mutableIntStateOf(1400) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 遮罩：drawBehind 直接绘制半透明色，不额外分配全屏离屏 Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawRect(color = scrimColor, alpha = progress.value.coerceIn(0f, 1f)) }
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null
                ) {
                    if (!isClosingState.value) requestCloseAction(null)
                }
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .fillMaxHeight(0.86f)
                .onSizeChanged { panelHeightPx = it.height.coerceAtLeast(1) }
                .graphicsLayer {
                    val p = progress.value
                    translationY = (1f - p) * panelHeightPx
                    alpha = (p * 1.5f).coerceIn(0f, 1f)
                }
                // 消费面板空白区域点击，防止穿透到下层遮罩误触发关闭
                .clickable(
                    interactionSource = panelBackgroundInteraction,
                    indication = null
                ) {},
            color = tokens.bgCanvas,
            shape = sheetShape,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clearFocusOnTapOutside()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 顶部拖拽条（支持下拉关闭，独立于下方 LazyColumn 滚动手势）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .pointerInput(handleDragThresholdPx) {
                            var dragY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { dragY = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragY += dragAmount
                                    if (dragY > handleDragThresholdPx) {
                                        dragY = 0f
                                        requestCloseAction(null)
                                    }
                                },
                                onDragEnd = { dragY = 0f },
                                onDragCancel = { dragY = 0f }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(tokens.textMuted.copy(alpha = 0.34f))
                    )
                }

                // 头部
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ObsidianIconSquircle(
                        icon = Icons.Default.Tag,
                        tint = tokens.accentBlue,
                        size = 38.dp,
                        iconSize = 20.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "标签筛选与管理",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = "AI 拆解将优先使用你的常用标签，告别杂乱碎标签",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(tokens.surfaceCard)
                            .border(BorderStroke(0.75.dp, tokens.rimBorder), CircleShape)
                            .clickable(
                                interactionSource = closeInteraction,
                                indication = null,
                                onClick = { if (!isClosingState.value) requestCloseAction(null) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            "关闭",
                            tint = tokens.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 手动新增标签卡片（轻量无阴影渐变壳，替代重型 ObsidianCard）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(sectionCardShape)
                        .background(tokens.surfaceCard)
                        .border(BorderStroke(0.75.dp, tokens.rimBorder), sectionCardShape)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianTextField(
                            value = newTagInput,
                            onValueChange = { newTagInput = it },
                            label = "输入新标签（如 项目、出差）",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = newTagInput.trim().removePrefix("#").isNotEmpty(),
                            onClick = {
                                onAddCustomTag(newTagInput)
                                newTagInput = ""
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentBlue,
                                contentColor = tokens.onAccent
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Text("添加", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 标签列表主体：分块懒加载，首帧仅组合可视区标签；底部操作入口固定在面板底部不被挤出
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "custom_section_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "我的常用标签（点击筛选，点 × 删除）",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textSecondary
                            )
                            if (displayedSelectedTagState.value != null) {
                                Text(
                                    text = "清除筛选",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentBlue,
                                    modifier = Modifier.clickable(
                                        interactionSource = clearFilterInteraction,
                                        indication = null,
                                        onClick = clearTagAction
                                    )
                                )
                            }
                        }
                    }

                    if (customTags.isEmpty()) {
                        item(key = "custom_tags_empty") {
                            Text(
                                text = "暂无常用标签，可在上方输入添加",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textMuted
                            )
                        }
                    } else {
                        items(
                            items = customChunks,
                            key = { chunk -> "custom_chunk_${chunk.joinToString("\u001F")}" }
                        ) { chunk ->
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                chunk.forEach { tag ->
                                    EditableTagPill(
                                        tag = tag,
                                        selected = displayedSelectedTagState.value == tag,
                                        isLegacy = false,
                                        pillShape = pillShape,
                                        onSelect = selectTagAction,
                                        onPromote = promoteTagAction,
                                        onRemove = removeTagAction
                                    )
                                }
                            }
                        }
                    }

                    if (legacyTags.isNotEmpty()) {
                        item(key = "legacy_section_header") {
                            Text(
                                text = "任务中的其他标签（点 + 收入常用，点 × 彻底清理）",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(
                            items = legacyChunks,
                            key = { chunk -> "legacy_chunk_${chunk.joinToString("\u001F")}" }
                        ) { chunk ->
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                chunk.forEach { tag ->
                                    EditableTagPill(
                                        tag = tag,
                                        selected = displayedSelectedTagState.value == tag,
                                        isLegacy = true,
                                        pillShape = pillShape,
                                        onSelect = selectTagAction,
                                        onPromote = promoteTagAction,
                                        onRemove = removeTagAction
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = tokens.rimBorder)

                // 批量多选删除入口（退场完成后再进入多选，避免与抽屉滑出抢帧）
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = multiSelectInteraction,
                            indication = null,
                            onClick = { requestCloseAction { onEnterMultiSelect() } }
                        ),
                    shape = actionRowShape,
                    color = tokens.surfaceCard,
                    border = BorderStroke(0.75.dp, tokens.rimBorder),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Checklist,
                            contentDescription = null,
                            tint = tokens.accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "批量多选删除",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "勾选多条备忘一键删除（也可在首页长按任意卡片进入）",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }

                // 顺手收纳「清理过期低优备忘」入口
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = archiveOverdueInteraction,
                            indication = null,
                            onClick = { requestCloseAction { onOpenArchiveOverdue() } }
                        ),
                    shape = actionRowShape,
                    color = tokens.surfaceCard,
                    border = BorderStroke(0.75.dp, tokens.rimBorder),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = null,
                            tint = tokens.semanticWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "一键归档过期低优备忘",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "将已过提醒时间且权重 < 70 的任务移入归档",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * 轻量标签胶囊：零 bounceClick / 零 graphicsLayer / 零 Animatable，
 * 回调统一复用稳定函数引用，切换选中态只重绘变化的胶囊。
 */
@Composable
private fun EditableTagPill(
    tag: String,
    selected: Boolean,
    isLegacy: Boolean,
    pillShape: RoundedCornerShape,
    onSelect: (String) -> Unit,
    onPromote: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val pillInteraction = remember { MutableInteractionSource() }
    val promoteInteraction = remember { MutableInteractionSource() }
    val removeInteraction = remember { MutableInteractionSource() }

    val bgColor = if (selected) {
        tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
    } else {
        tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.72f else 0.90f)
    }
    val borderColor = if (selected) tokens.accentBlue else tokens.rimBorder
    val promoteBg = remember(tokens.accentBlue) { tokens.accentBlue.copy(alpha = 0.16f) }
    val removeBg = remember(tokens.textMuted) { tokens.textMuted.copy(alpha = 0.16f) }

    Row(
        modifier = Modifier
            .clip(pillShape)
            .background(bgColor)
            .border(BorderStroke(if (selected) 1.dp else 0.75.dp, borderColor), pillShape)
            .clickable(interactionSource = pillInteraction, indication = null) { onSelect(tag) }
            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "#$tag",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) tokens.accentBlue else tokens.textPrimary
        )
        if (isLegacy) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(promoteBg)
                    .clickable(interactionSource = promoteInteraction, indication = null) { onPromote(tag) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, "收入常用", tint = tokens.accentBlue, modifier = Modifier.size(13.dp))
            }
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(removeBg)
                .clickable(interactionSource = removeInteraction, indication = null) { onRemove(tag) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Close, "删除标签", tint = tokens.textSecondary, modifier = Modifier.size(12.dp))
        }
    }
}
