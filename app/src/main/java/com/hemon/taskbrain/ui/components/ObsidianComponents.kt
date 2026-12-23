package com.hemon.taskbrain.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.ui.theme.ObsidianColors
import com.hemon.taskbrain.ui.theme.weightBadgeColor
import com.hemon.taskbrain.ui.theme.weightShortLabel
import com.hemon.taskbrain.ui.theme.weightStubBackground
import com.hemon.taskbrain.util.TimeUtils

/**
 * 深空黑曜石主画布：纯深炭黑基底 + 顶部极柔和午夜深蓝环境光晕
 */
@Composable
fun ObsidianCanvas(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianColors.BgCanvas)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ObsidianColors.BgAmbientTop.copy(alpha = 0.72f),
                        ObsidianColors.BgAmbientTop.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = size.width * 1.05f
                )
            )
        }
        content()
    }
}

/**
 * Inset Grouped 大圆角微光描边卡片（摒弃重阴影，仅用 0.75dp 极细微光描边建立景深）
 */
@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = ObsidianColors.SurfaceCard,
    borderColor: Color = ObsidianColors.RimBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(0.75.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * 低透明彩色底超椭圆图标容器（遵循原则 5）
 */
@Composable
fun ObsidianIconSquircle(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * 顶部圆形液态玻璃微图标按钮
 */
@Composable
fun ObsidianGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = ObsidianColors.TextPrimary
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(ObsidianColors.GlassBg)
            .border(0.8.dp, ObsidianColors.GlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * 决策级票据汇总卡（遵循原则 1、2、3：大数字 + 小单位 + 决策翻译 + 实色已完成/斜纹剩余进度条）
 */
@Composable
fun ObsidianTicketSummaryCard(
    todoCount: Int,
    urgentCount: Int,
    doneCount: Int,
    decisionLine: String,
    modifier: Modifier = Modifier
) {
    val total = (todoCount + doneCount).coerceAtLeast(1)
    val completedRatio = (doneCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianColors.SurfaceCardElevated,
            border = BorderStroke(0.75.dp, ObsidianColors.RimBorderStrong)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "今日作战态势",
                            style = MaterialTheme.typography.labelMedium,
                            color = ObsidianColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        // 原则 1：大整数 + 60% 缩小单位，tabular-nums
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ObsidianColors.TextPrimary,
                                        fontFeatureSettings = "tnum"
                                    )
                                ) {
                                    append("$todoCount")
                                }
                                withStyle(
                                    SpanStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = ObsidianColors.TextSecondary
                                    )
                                ) {
                                    append(" 项待推进")
                                }
                            }
                        )
                    }

                    // 紧急死磕徽章
                    val badgeTint = if (urgentCount > 0) ObsidianColors.SemanticUrgent else ObsidianColors.SemanticGreen
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeTint.copy(alpha = 0.16f),
                        border = BorderStroke(0.6.dp, badgeTint.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = if (urgentCount > 0) "$urgentCount 项紧急死磕" else "无紧急积压",
                            color = badgeTint,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // 原则 2：决策级翻译文案
                Text(
                    text = decisionLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // 原则 3：实色 = 已完成，斜纹 = 剩余待办（无网格双态进度条）
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(ObsidianColors.SurfaceSubtle)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val doneWidth = size.width * completedRatio
                            // 右侧剩余区：斜线纹理填充
                            val stripeStep = 14f
                            var x = doneWidth - size.height
                            while (x < size.width + size.height) {
                                drawLine(
                                    color = ObsidianColors.SemanticIndigo.copy(alpha = 0.28f),
                                    start = Offset(x, size.height),
                                    end = Offset(x + size.height, 0f),
                                    strokeWidth = 3f
                                )
                                x += stripeStep
                            }
                            // 左侧已完成区：实色柔靛蓝
                            if (doneWidth > 0f) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            ObsidianColors.SemanticIndigo,
                                            ObsidianColors.AccentBlue
                                        )
                                    ),
                                    size = size.copy(width = doneWidth)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "实色 已完成 $doneCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianColors.TextMuted
                        )
                        Text(
                            text = "斜纹 待处理 $todoCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianColors.TextMuted
                        )
                    }
                }
            }
        }

        // 左右票据半圆缺口（营造精致实体票据感）
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(width = 7.dp, height = 14.dp)
                .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                .background(ObsidianColors.BgCanvas)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = 7.dp, height = 14.dp)
                .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                .background(ObsidianColors.BgCanvas)
        )
    }
}

/**
 * 液态玻璃分段胶囊切换条（单行永不截断）
 */
@Composable
fun ObsidianSegmentedBar(
    items: List<Pair<String, Int>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(999.dp),
        color = ObsidianColors.SurfacePillTrack,
        border = BorderStroke(0.75.dp, ObsidianColors.RimBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { index, (label, count) ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (selected) ObsidianColors.SurfaceSubtle else Color.Transparent
                        )
                        .then(
                            if (selected) Modifier.border(
                                0.75.dp,
                                ObsidianColors.GlassBorder,
                                RoundedCornerShape(999.dp)
                            ) else Modifier
                        )
                        .clickable { onSelect(index) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) ObsidianColors.TextPrimary else ObsidianColors.TextSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = if (selected) ObsidianColors.AccentBlue else ObsidianColors.TextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * 锯齿票据任务卡（遵循原则 4：左侧执行内容 + 垂直虚线打孔 + 右侧低明度着色存根块 + 可选红色催办邮戳）
 */
@Composable
fun ObsidianTaskTicketCard(
    item: TaskWithSubSteps,
    timezone: String,
    onClick: () -> Unit,
    onDone: () -> Unit,
    onSnooze30m: () -> Unit,
    onSnooze1h: () -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val task = item.task
    val isTodo = task.status == TaskStatus.TODO
    val isOverdue = isTodo && task.remindAtMillis < System.currentTimeMillis()
    val accentColor = when (task.status) {
        TaskStatus.DONE -> ObsidianColors.SemanticGreen
        TaskStatus.ARCHIVED -> ObsidianColors.TextMuted
        else -> weightBadgeColor(task.weight)
    }
    val stubBg = when (task.status) {
        TaskStatus.DONE -> ObsidianColors.StubDoneBg
        TaskStatus.ARCHIVED -> ObsidianColors.StubArchivedBg
        else -> weightStubBackground(task.weight)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(18.dp),
            color = ObsidianColors.SurfaceCard,
            border = BorderStroke(
                width = 0.75.dp,
                color = if (isOverdue) ObsidianColors.SemanticUrgent.copy(alpha = 0.35f)
                else ObsidianColors.RimBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                // 左侧主体区
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ObsidianColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isOverdue) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ObsidianColors.SemanticUrgent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "已逾期",
                                    color = ObsidianColors.SemanticUrgent,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (task.nextAction.isNotBlank()) {
                        Text(
                            text = "▶ ${task.nextAction}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 元信息行：提醒时间 + 子步骤 + 顺延次数
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (isOverdue) ObsidianColors.SemanticUrgent else ObsidianColors.TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = TimeUtils.formatFriendly(task.remindAtMillis, timezone),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (isOverdue) ObsidianColors.SemanticUrgent else ObsidianColors.TextSecondary,
                                maxLines = 1
                            )
                        }

                        if (item.subSteps.isNotEmpty()) {
                            val doneSteps = item.subSteps.count { it.isDone }
                            Text(
                                text = "步骤 $doneSteps/${item.subSteps.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = ObsidianColors.AccentBlue,
                                maxLines = 1
                            )
                        }

                        if (task.snoozeCount > 0) {
                            Text(
                                text = "顺延${task.snoozeCount}次",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianColors.TextMuted,
                                maxLines = 1
                            )
                        }
                    }

                    if (task.dueAtMillis != null) {
                        Text(
                            text = "硬截止 ${TimeUtils.formatFriendly(task.dueAtMillis, timezone)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = ObsidianColors.SemanticWarning,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // 底部单行精致快捷胶囊（永不折行）
                    if (isTodo) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CompactPillButton(
                                text = "完成",
                                icon = Icons.Default.Check,
                                tint = ObsidianColors.SemanticGreen,
                                filled = true,
                                onClick = onDone
                            )
                            CompactPillButton(
                                text = "+30m",
                                tint = ObsidianColors.TextSecondary,
                                filled = false,
                                onClick = onSnooze30m
                            )
                            CompactPillButton(
                                text = "+1h",
                                tint = ObsidianColors.TextSecondary,
                                filled = false,
                                onClick = onSnooze1h
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CompactPillButton(
                                text = "恢复待办",
                                icon = Icons.Default.Restore,
                                tint = ObsidianColors.AccentBlue,
                                filled = true,
                                onClick = onReopen
                            )
                            CompactPillButton(
                                text = "删除",
                                icon = Icons.Default.DeleteOutline,
                                tint = ObsidianColors.SemanticUrgent,
                                filled = false,
                                onClick = onDelete
                            )
                        }
                    }
                }

                // 票据垂直打孔虚线分隔
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = Offset(0f, 10f),
                            end = Offset(0f, size.height - 10f),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )
                    }
                }

                // 右侧低明度着色票据存根块
                Box(
                    modifier = Modifier
                        .width(74.dp)
                        .fillMaxHeight()
                        .background(stubBg)
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${task.weight}",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = accentColor,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when (task.status) {
                                TaskStatus.DONE -> "已完成"
                                TaskStatus.ARCHIVED -> "已归档"
                                else -> weightShortLabel(task.weight)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 原则 4：催办红色圆形邮戳（仅在 nagCount > 0 且未完成时点睛叠加）
        if (isTodo && task.nagCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 52.dp)
                    .rotate(-14f)
                    .border(
                        width = 1.2.dp,
                        color = ObsidianColors.SemanticStamp.copy(alpha = 0.78f),
                        shape = CircleShape
                    )
                    .background(
                        color = ObsidianColors.SemanticStamp.copy(alpha = 0.14f),
                        shape = CircleShape
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "催办×${task.nagCount}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = ObsidianColors.SemanticStamp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CompactPillButton(
    text: String,
    tint: Color,
    filled: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (filled) tint.copy(alpha = 0.18f) else ObsidianColors.SurfaceSubtle.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 0.6.dp,
            color = if (filled) tint.copy(alpha = 0.35f) else ObsidianColors.RimBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (filled) tint else ObsidianColors.TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * 分离式液态玻璃悬浮底栏（遵循原则 6：左侧主导航长胶囊 + 右侧独立圆形 AI 速记玻璃按钮）
 */
@Composable
fun LiquidGlassFloatingDock(
    selectedRouteIndex: Int, // 0: 聚焦今日, 1: 全部清单, 2: 设置
    onSelectNav: (Int) -> Unit,
    onOpenAiCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navItems = listOf(
        Triple("聚焦", Icons.Default.Home, 0),
        Triple("清单", Icons.Default.Checklist, 1),
        Triple("设置", Icons.Default.Settings, 2)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左侧液态玻璃长胶囊
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(60.dp),
            shape = RoundedCornerShape(999.dp),
            color = ObsidianColors.GlassBg,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.08f)
                    )
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { (label, icon, index) ->
                    val selected = selectedRouteIndex == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) ObsidianColors.GlassActivePill else Color.Transparent
                            )
                            .clickable { onSelectNav(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) ObsidianColors.AccentBlue else ObsidianColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) ObsidianColors.AccentBlue else ObsidianColors.TextSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // 右侧独立高频圆形液态玻璃 AI 速记按钮
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            ObsidianColors.AccentBlue,
                            ObsidianColors.SemanticIndigo
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.50f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable(onClick = onOpenAiCapture),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "AI 速记",
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

/**
 * 统一的黑曜石圆角文本输入框
 */
@Composable
fun ObsidianTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    enabled: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        enabled = enabled,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ObsidianColors.AccentBlue,
            unfocusedBorderColor = ObsidianColors.RimBorderStrong,
            focusedContainerColor = ObsidianColors.SurfaceSubtle.copy(alpha = 0.55f),
            unfocusedContainerColor = ObsidianColors.SurfaceSubtle.copy(alpha = 0.35f),
            focusedLabelColor = ObsidianColors.AccentBlue,
            unfocusedLabelColor = ObsidianColors.TextSecondary,
            focusedTextColor = ObsidianColors.TextPrimary,
            unfocusedTextColor = ObsidianColors.TextPrimary,
            cursorColor = ObsidianColors.AccentBlue
        ),
        modifier = modifier
    )
}
