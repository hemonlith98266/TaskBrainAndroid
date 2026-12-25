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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.data.settings.TagColorConfig
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import kotlin.math.abs

/**
 * 极简直观的标签筛选与管理抽屉：
 * - 严格拆分「筛选（默认）」与「管理」两态，告别筛选/删除混在一排按钮上的误触与困惑
 * - 筛选态：纯净彩色陶瓷胶囊 + 实时关联任务数，首枚固定「全部」，点谁筛谁 0 干扰
 * - 管理态：新增常用标签 + 单行清单（色点 / 关联数 / 设为常用 / 垃圾桶删除），一眼明晰
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagManageSheet(
    visible: Boolean,
    customTags: List<String>,
    legacyTags: List<String>,
    selectedTag: String?,
    taskCountByTag: Map<String, Int> = emptyMap(),
    totalTaskCount: Int = 0,
    tagColorConfigs: Map<String, TagColorConfig> = emptyMap(),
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
    var isManageMode by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }

    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val latestOnSelectTag by rememberUpdatedState(onSelectTag)

    val requestCloseAction: ((() -> Unit)?) -> Unit = remember {
        { actionAfterClose ->
            if (!isClosingState.value) {
                afterDismissActionState.value = actionAfterClose
                isClosingState.value = true
                latestOnDismiss()
            }
        }
    }

    val selectTagAction: (String?) -> Unit = remember(view) {
        { tag ->
            if (!isClosingState.value) {
                val current = displayedSelectedTagState.value
                val nextTag = if (tag == null || current == tag) null else tag
                displayedSelectedTagState.value = nextTag
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                requestCloseAction { latestOnSelectTag(nextTag) }
            }
        }
    }

    LaunchedEffect(visible, selectedTag) {
        if (visible && !isClosingState.value) {
            displayedSelectedTagState.value = selectedTag
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            newTagInput = ""
            isManageMode = false
            displayedSelectedTagState.value = selectedTag
            isClosingState.value = false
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
        if (!isClosingState.value) {
            if (isManageMode) isManageMode = false else requestCloseAction(null)
        }
    }

    if (!shouldRender) return

    val customSet = remember(customTags) { customTags.toSet() }
    val allMergedTags = remember(customTags, legacyTags, taskCountByTag) {
        (customTags + legacyTags)
            .distinct()
            .sortedWith(
                compareByDescending<String> { taskCountByTag[it] ?: 0 }
                    .thenByDescending { it in customSet }
            )
    }

    val sheetShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }
    val pillShape = remember { RoundedCornerShape(999.dp) }
    val scrimInteraction = remember { MutableInteractionSource() }
    val panelBackgroundInteraction = remember { MutableInteractionSource() }
    val handleDragThresholdPx = with(LocalDensity.current) { 42.dp.toPx() }
    var panelHeightPx by remember { mutableIntStateOf(1200) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawRect(color = scrimColor, alpha = progress.value.coerceIn(0f, 1f)) }
                .clickable(interactionSource = scrimInteraction, indication = null) {
                    if (!isClosingState.value) requestCloseAction(null)
                }
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .fillMaxHeight(0.78f)
                .onSizeChanged { panelHeightPx = it.height.coerceAtLeast(1) }
                .graphicsLayer {
                    val p = progress.value
                    translationY = (1f - p) * panelHeightPx
                    alpha = (p * 1.5f).coerceIn(0f, 1f)
                }
                .clickable(interactionSource = panelBackgroundInteraction, indication = null) {},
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 顶部下拉关闭手柄
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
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

                // 头部：标题 + 「筛选 / 管理」极简两态分段切换 + 关闭
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianIconSquircle(
                        icon = Icons.Default.Tag,
                        tint = tokens.accentBlue,
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isManageMode) "管理标签" else "按标签筛选",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = if (isManageMode) "新增常用标签供 AI 优先归类，或清理旧标签" else "点选即刻筛选，再次点击或选「全部」恢复",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 筛选 / 管理 两态切换胶囊
                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(tokens.surfaceSubtle)
                            .border(0.7.dp, tokens.rimBorder, pillShape)
                            .padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(false to "筛选", true to "管理").forEach { (manage, label) ->
                            val active = isManageMode == manage
                            Box(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .background(
                                        if (active) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        isManageMode = manage
                                    }
                                    .padding(horizontal = 11.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) tokens.accentBlue else tokens.textSecondary
                                )
                            }
                        }
                    }
                }

                if (!isManageMode) {
                    // ==================== 筛选模式：纯净 0 误触，彩色陶瓷点 + 数量 ====================
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "filter_grid") {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                // 首枚固定「全部任务」
                                val allSelected = displayedSelectedTagState.value == null
                                Surface(
                                    modifier = Modifier.bounceClick { selectTagAction(null) },
                                    shape = pillShape,
                                    color = if (allSelected) {
                                        tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
                                    } else tokens.surfaceCard,
                                    border = BorderStroke(
                                        if (allSelected) 1.1.dp else 0.75.dp,
                                        if (allSelected) tokens.accentBlue else tokens.rimBorder
                                    ),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (allSelected) {
                                            Icon(Icons.Default.Check, null, tint = tokens.accentBlue, modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            text = "全部",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (allSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (allSelected) tokens.accentBlue else tokens.textPrimary
                                        )
                                        Text(
                                            text = "$totalTaskCount",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (allSelected) tokens.accentBlue else tokens.textMuted
                                        )
                                    }
                                }

                                // 合并后的全部标签彩色陶瓷胶囊（无 + / × 干扰）
                                allMergedTags.forEach { tag ->
                                    val selected = displayedSelectedTagState.value == tag
                                    val count = taskCountByTag[tag] ?: 0
                                    val dotColor = resolveTagAccentColor(tag, tagColorConfigs, tokens.isDark)
                                    Surface(
                                        modifier = Modifier.bounceClick { selectTagAction(tag) },
                                        shape = pillShape,
                                        color = if (selected) {
                                            dotColor.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
                                        } else tokens.surfaceCard,
                                        border = BorderStroke(
                                            if (selected) 1.1.dp else 0.75.dp,
                                            if (selected) dotColor else tokens.rimBorder
                                        ),
                                        tonalElevation = 0.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) dotColor else tokens.textPrimary
                                            )
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = if (selected) dotColor else tokens.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (allMergedTags.isEmpty()) {
                            item(key = "filter_empty") {
                                Text(
                                    text = "还没有任何标签，点右上角「管理」即可新建常用标签",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textMuted,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                } else {
                    // ==================== 管理模式：新增常用 + 单行清晰管理列表 ====================
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianTextField(
                            value = newTagInput,
                            onValueChange = { newTagInput = it },
                            label = "新标签名（如：财务、客户、出差）",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = newTagInput.trim().removePrefix("#").isNotEmpty(),
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("添加", fontWeight = FontWeight.Bold)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (allMergedTags.isEmpty()) {
                            item(key = "manage_empty") {
                                Text(
                                    text = "暂无标签，可在上方输入添加",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textMuted
                                )
                            }
                        } else {
                            items(allMergedTags, key = { "manage_$it" }) { tag ->
                                val isCustom = tag in customSet
                                val count = taskCountByTag[tag] ?: 0
                                val dotColor = resolveTagAccentColor(tag, tagColorConfigs, tokens.isDark)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = tokens.surfaceCard,
                                    border = BorderStroke(0.7.dp, tokens.rimBorder),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 13.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "#$tag",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isCustom) {
                                                    Text(
                                                        text = "常用",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = tokens.accentBlue,
                                                        modifier = Modifier
                                                            .clip(pillShape)
                                                            .background(tokens.accentBlue.copy(alpha = 0.14f))
                                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (count > 0) "$count 条待办正在使用" else "暂无待办使用",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary
                                            )
                                        }

                                        if (!isCustom) {
                                            Surface(
                                                modifier = Modifier.bounceClick {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    onAddCustomTag(tag)
                                                },
                                                shape = pillShape,
                                                color = tokens.accentBlue.copy(alpha = 0.14f),
                                                tonalElevation = 0.dp
                                            ) {
                                                Text(
                                                    text = "设为常用",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.accentBlue,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                onRemoveTag(tag)
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "删除标签",
                                                tint = tokens.semanticUrgent.copy(alpha = 0.82f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = tokens.rimBorder.copy(alpha = 0.65f))

                // 底部紧凑辅助工具条（不抢标签主角，方便顺手清理）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick { requestCloseAction { onEnterMultiSelect() } },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surfaceCard,
                        border = BorderStroke(0.7.dp, tokens.rimBorder),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Checklist, null, tint = tokens.accentBlue, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("批量多选", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bounceClick { requestCloseAction { onOpenArchiveOverdue() } },
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surfaceCard,
                        border = BorderStroke(0.7.dp, tokens.rimBorder),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CleaningServices, null, tint = tokens.semanticWarning, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("归档过期低优", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

private fun resolveTagAccentColor(
    tag: String,
    tagColorConfigs: Map<String, TagColorConfig>,
    isDark: Boolean
): Color {
    val cfg = tagColorConfigs[tag]
    if (cfg != null && !cfg.autoColor) {
        return Color(if (isDark) cfg.palette.darkColorHex else cfg.palette.lightColorHex)
    }
    val palettes = com.hemon.taskbrain.data.settings.TagCeramicPalette.entries
    val picked = cfg?.palette ?: palettes[abs(tag.hashCode()) % palettes.size]
    return Color(if (isDark) picked.darkColorHex else picked.lightColorHex)
}
