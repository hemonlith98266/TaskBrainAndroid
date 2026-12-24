package com.hemon.taskbrain.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.components.clearFocusOnTapOutside
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens

/**
 * 标签筛选与管理抽屉（v2.0 双主题统一风格）
 * - 手动新增 / 删除常用标签（AI 拆解也会严格优先使用此标签库）
 * - 点击任意标签即时筛选首页列表
 * - 单独列出历史任务残留的非常用标签，支持一键收入常用或从所有任务中彻底清理
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TagManageSheet(
    customTags: List<String>,
    allTaskTags: List<String>,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
    onAddCustomTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onEnterMultiSelect: () -> Unit,
    onOpenArchiveOverdue: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newTagInput by remember { mutableStateOf("") }

    val customSet = remember(customTags) { customTags.toSet() }
    val legacyTags = remember(allTaskTags, customSet) {
        allTaskTags.filterNot { it in customSet }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = tokens.bgCanvas,
        scrimColor = MaterialTheme.colorScheme.scrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clearFocusOnTapOutside()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 顶部拖拽条
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 2.dp),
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
                Surface(
                    modifier = Modifier
                        .size(34.dp)
                        .bounceClick(onClick = onDismiss),
                    shape = CircleShape,
                    color = tokens.surfaceCard,
                    border = BorderStroke(0.75.dp, tokens.rimBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, "关闭", tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // 手动新增标签卡片
            ObsidianCard(cornerRadius = 20.dp, contentPadding = PaddingValues(12.dp)) {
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

            // 我的常用标签
            ObsidianCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        if (selectedTag != null) {
                            Text(
                                text = "清除筛选",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentBlue,
                                modifier = Modifier.clickable {
                                    onSelectTag(null)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    if (customTags.isEmpty()) {
                        Text(
                            text = "暂无常用标签，可在上方输入添加",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            customTags.forEach { tag ->
                                val isSelected = selectedTag == tag
                                EditableTagPill(
                                    label = "#$tag",
                                    selected = isSelected,
                                    onClick = {
                                        onSelectTag(if (isSelected) null else tag)
                                        onDismiss()
                                    },
                                    onRemove = { onRemoveTag(tag) }
                                )
                            }
                        }
                    }
                }
            }

            // 历史任务里残留的非常用杂乱标签（如以前 AI 自动生成的 门禁/监控/预算 等）
            if (legacyTags.isNotEmpty()) {
                ObsidianCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "任务中的其他标签（点 + 收入常用，点 × 彻底清理）",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            legacyTags.forEach { tag ->
                                val isSelected = selectedTag == tag
                                EditableTagPill(
                                    label = "#$tag",
                                    selected = isSelected,
                                    onClick = {
                                        onSelectTag(if (isSelected) null else tag)
                                        onDismiss()
                                    },
                                    onPromote = { onAddCustomTag(tag) },
                                    onRemove = { onRemoveTag(tag) }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.75.dp, color = tokens.rimBorder)

            // 批量多选删除入口
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounceClick {
                        onDismiss()
                        onEnterMultiSelect()
                    },
                shape = RoundedCornerShape(16.dp),
                color = tokens.surfaceCard,
                border = BorderStroke(0.75.dp, tokens.rimBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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

            // 顺手收纳「清理过期低优备忘」入口，释放主栏空间
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounceClick {
                        onDismiss()
                        onOpenArchiveOverdue()
                    },
                shape = RoundedCornerShape(16.dp),
                color = tokens.surfaceCard,
                border = BorderStroke(0.75.dp, tokens.rimBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun EditableTagPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onPromote: (() -> Unit)? = null,
    onRemove: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
        else tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.72f else 0.90f),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.75.dp,
            color = if (selected) tokens.accentBlue else tokens.rimBorder
        ),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .bounceClick(onClick = onClick)
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) tokens.accentBlue else tokens.textPrimary
            )
            if (onPromote != null) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(tokens.accentBlue.copy(alpha = 0.16f))
                        .bounceClick(onClick = onPromote),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, "收入常用", tint = tokens.accentBlue, modifier = Modifier.size(13.dp))
                }
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(tokens.textMuted.copy(alpha = 0.16f))
                    .bounceClick(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, "删除标签", tint = tokens.textSecondary, modifier = Modifier.size(12.dp))
            }
        }
    }
}
