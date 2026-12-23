package com.hemon.taskbrain.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.weightShortLabel
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Apple 级跟手按压缩放修饰符（0.965f + graphicsLayer 零重组）
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 500f),
        label = "bounceScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * 双主题主画布：
 * - 深色：深炭黑 #0A0B0E + 顶部柔和午夜深蓝光晕（drawBehind 零重组）
 * - 浅色：Apple Cupertino 极淡冷白微渐变 #FCFDFF -> #F4F7FC
 */
@Composable
fun TaskBrainCanvas(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                if (tokens.isDark) {
                    drawRect(tokens.bgCanvas)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.bgAmbientTop.copy(alpha = 0.72f),
                                tokens.bgAmbientTop.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width * 1.05f
                        )
                    )
                } else {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(tokens.bgCanvas, tokens.bgCanvasBottom)
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.bgAmbientTop.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width * 0.95f
                        )
                    )
                }
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides tokens.textPrimary) {
            content()
        }
    }
}

/**
 * Inset Grouped 大圆角微光描边卡片（禁用 tonalElevation，严防浅/深色默认紫泄漏）
 */
@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    containerColor: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor ?: tokens.surfaceCard,
        contentColor = tokens.textPrimary,
        border = BorderStroke(0.85.dp, borderColor ?: tokens.rimBorder),
        tonalElevation = 0.dp,
        shadowElevation = if (tokens.isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/** 低透明彩色底超椭圆图标容器 */
@Composable
fun ObsidianIconSquircle(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(tint.copy(alpha = if (tokens.isDark) 0.18f else 0.12f)),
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

/** 顶部圆形液态玻璃微图标按钮（含 bounceClick） */
@Composable
fun ObsidianGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    val tokens = LocalTaskBrainTokens.current
    Box(
        modifier = modifier
            .size(40.dp)
            .bounceClick(onClick = onClick)
            .clip(CircleShape)
            .background(tokens.glassBg)
            .border(
                width = 0.85.dp,
                brush = Brush.verticalGradient(listOf(tokens.glassBorderTop, tokens.glassBorderBottom)),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: tokens.textPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * 顶栏 2 段带物理弹簧滑块胶囊（清单 / 日历）+ CLOCK_TICK 轻震
 */
@Composable
fun TopViewSegmentedSwitcher(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current

    Surface(
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(999.dp),
        color = tokens.pillTrack,
        border = BorderStroke(0.8.dp, tokens.rimBorder),
        tonalElevation = 0.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        ) {
            val segmentWidth = maxWidth / labels.size.coerceAtLeast(1)
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                label = "topSegmentSlide"
            )

            // 玻璃弹簧滑块
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (tokens.isDark) tokens.surfaceSubtle else tokens.surfaceCard)
                    .border(0.75.dp, tokens.glassBorderTop, RoundedCornerShape(999.dp))
            )

            Row(modifier = Modifier.fillMaxSize()) {
                labels.forEachIndexed { idx, label ->
                    val active = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!active) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelect(idx)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) tokens.textPrimary else tokens.textSecondary,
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
 * 精简态势票据横条（放入 LazyColumn 随滚动自然让位）
 */
@Composable
fun CompactStatusStrip(
    todoCount: Int,
    urgentCount: Int,
    nextReminderLine: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = tokens.surfaceCardElevated,
            border = BorderStroke(0.8.dp, tokens.rimBorderStrong),
            tonalElevation = 0.dp,
            shadowElevation = if (tokens.isDark) 0.dp else 1.5.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary,
                                    fontFeatureSettings = "tnum"
                                )
                            ) {
                                append("$todoCount")
                            }
                            withStyle(
                                SpanStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textSecondary
                                )
                            ) {
                                append(" 项待办")
                            }
                        }
                    )

                    val badgeTint = if (urgentCount > 0) tokens.semanticUrgent else tokens.semanticGreen
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeTint.copy(alpha = if (tokens.isDark) 0.16f else 0.12f)
                    ) {
                        Text(
                            text = if (urgentCount > 0) "$urgentCount 项死磕" else "节奏平稳",
                            color = badgeTint,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = nextReminderLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 左右票据半圆缺口
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(width = 6.dp, height = 12.dp)
                .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .background(tokens.bgCanvas)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = 6.dp, height = 12.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                .background(tokens.bgCanvas)
        )
    }
}

/**
 * 双主题可自定义锯齿票据任务卡
 * - 底部固定 3 槽位：槽位 1 锁定「完成」（含撕票向右滑出动效 + CONFIRM 震动），槽位 2/3 动态读取用户自定义动作池
 * - 支持周期标记、置顶角标、#标签、子步骤进度、右侧着色存根与倾斜催办红章
 */
@Composable
fun CustomizableTaskTicketCard(
    item: TaskWithSubSteps,
    timezone: String,
    slot2Action: CardQuickAction,
    slot3Action: CardQuickAction,
    onClick: () -> Unit,
    onDone: () -> Unit,
    onExecuteCustomAction: (CardQuickAction) -> Unit,
    onReopen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val task = item.task
    val isTodo = task.status == TaskStatus.TODO
    val isOverdue = isTodo && task.remindAtMillis < System.currentTimeMillis()

    val accentColor = when (task.status) {
        TaskStatus.DONE -> tokens.stubDoneFg
        TaskStatus.ARCHIVED -> tokens.stubArchivedFg
        else -> tokens.weightAccent(task.weight)
    }
    val stubBg = when (task.status) {
        TaskStatus.DONE -> tokens.stubDoneBg
        TaskStatus.ARCHIVED -> tokens.stubArchivedBg
        else -> tokens.stubBgForWeight(task.weight)
    }

    // 票据撕下/完成归档动效状态
    var isCompleting by remember(task.id) { mutableStateOf(false) }
    val tearOffsetX = remember(task.id) { Animatable(0f) }
    val tearAlpha = remember(task.id) { Animatable(1f) }
    val tearRotation = remember(task.id) { Animatable(0f) }

    val smartLabel = remember(timezone) { TimeUtils.computeSmartSnooze(timezone).first }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = tearOffsetX.value
                alpha = tearAlpha.value
                rotationZ = tearRotation.value
            }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .bounceClick(enabled = !isCompleting, onClick = onClick),
            shape = RoundedCornerShape(18.dp),
            color = tokens.surfaceCard,
            contentColor = tokens.textPrimary,
            border = BorderStroke(
                width = 0.85.dp,
                color = if (isOverdue) tokens.semanticUrgent.copy(alpha = 0.42f) else tokens.rimBorder
            ),
            tonalElevation = 0.dp,
            shadowElevation = if (tokens.isDark) 0.dp else 1.5.dp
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
                        .padding(start = 14.dp, top = 13.dp, bottom = 13.dp, end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 标题行
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (task.isPinned && isTodo) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "置顶",
                                tint = tokens.accentBlue,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isOverdue) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = tokens.semanticUrgent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "已逾期",
                                    color = tokens.semanticUrgent,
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
                            color = tokens.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 元信息行：提醒时间 + 周期 + 标签 + 子步骤
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (isOverdue) tokens.semanticUrgent else tokens.textMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = TimeUtils.formatFriendly(task.remindAtMillis, timezone),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (isOverdue) tokens.semanticUrgent else tokens.textSecondary,
                                maxLines = 1
                            )
                        }

                        val recurLabel = RecurrenceRule.displayLabel(task.recurrenceRule)
                        if (recurLabel.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Repeat,
                                    contentDescription = null,
                                    tint = tokens.semanticIndigo,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = recurLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.semanticIndigo,
                                    maxLines = 1
                                )
                            }
                        }

                        if (item.subSteps.isNotEmpty()) {
                            val doneSteps = item.subSteps.count { it.isDone }
                            Text(
                                text = "$doneSteps/${item.subSteps.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = tokens.accentBlue,
                                maxLines = 1
                            )
                        }

                        task.tagList.firstOrNull()?.let { firstTag ->
                            Text(
                                text = "#$firstTag",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(1.dp))

                    // 底部 3 槽位单行快捷胶囊
                    if (isTodo) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            // 槽位 1：永久锁定「完成」+ 撕票动效
                            TicketActionPill(
                                text = "完成",
                                icon = Icons.Default.Check,
                                tint = tokens.semanticGreen,
                                filled = true,
                                onClick = {
                                    if (!isCompleting) {
                                        isCompleting = true
                                        val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            HapticFeedbackConstants.CONFIRM
                                        } else {
                                            HapticFeedbackConstants.LONG_PRESS
                                        }
                                        view.performHapticFeedback(fb)
                                        scope.launch {
                                            launch { tearOffsetX.animateTo(260f, tween(210)) }
                                            launch { tearRotation.animateTo(3.5f, tween(210)) }
                                            tearAlpha.animateTo(0f, tween(200))
                                            onDone()
                                        }
                                    }
                                }
                            )
                            // 槽位 2：自定义动作
                            TicketActionPill(
                                text = resolveActionDisplayLabel(slot2Action, smartLabel, task.isPinned),
                                tint = if (slot2Action == CardQuickAction.AI_MICRO_STEP) tokens.accentBlue else tokens.textPrimary,
                                filled = slot2Action == CardQuickAction.AI_MICRO_STEP,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onExecuteCustomAction(slot2Action)
                                }
                            )
                            // 槽位 3：自定义动作
                            TicketActionPill(
                                text = resolveActionDisplayLabel(slot3Action, smartLabel, task.isPinned),
                                tint = if (slot3Action == CardQuickAction.AI_MICRO_STEP) tokens.accentBlue else tokens.textPrimary,
                                filled = slot3Action == CardQuickAction.AI_MICRO_STEP,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onExecuteCustomAction(slot3Action)
                                }
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TicketActionPill(
                                text = "恢复待办",
                                icon = Icons.Default.Restore,
                                tint = tokens.accentBlue,
                                filled = true,
                                onClick = onReopen
                            )
                            TicketActionPill(
                                text = "删除",
                                icon = Icons.Default.DeleteOutline,
                                tint = tokens.semanticUrgent,
                                filled = false,
                                onClick = onDelete
                            )
                        }
                    }
                }

                // 垂直打孔虚线
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawLine(
                            color = tokens.perforationLine,
                            start = Offset(0f, 10f),
                            end = Offset(0f, size.height - 10f),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)
                        )
                    }
                }

                // 右侧低明度着色存根块
                Box(
                    modifier = Modifier
                        .width(70.dp)
                        .fillMaxHeight()
                        .background(stubBg)
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${task.weight}",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 24.sp,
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
                            color = accentColor.copy(alpha = 0.88f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 催办倾斜红章（走 graphicsLayer 零重组）
        if (isTodo && task.nagCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 50.dp)
                    .graphicsLayer { rotationZ = -14f }
                    .border(1.2.dp, tokens.stampColor.copy(alpha = 0.82f), CircleShape)
                    .background(tokens.stampColor.copy(alpha = if (tokens.isDark) 0.14f else 0.10f), CircleShape)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "催办×${task.nagCount}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = tokens.stampColor,
                    maxLines = 1
                )
            }
        }
    }
}

fun resolveActionDisplayLabel(action: CardQuickAction, smartSnoozeLabel: String, isPinned: Boolean): String =
    when (action) {
        CardQuickAction.SMART_SNOOZE -> smartSnoozeLabel
        CardQuickAction.PIN_TODAY -> if (isPinned) "取消置顶" else "置顶"
        else -> action.label
    }

@Composable
private fun TicketActionPill(
    text: String,
    tint: Color,
    filled: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val tokens = LocalTaskBrainTokens.current
    Surface(
        modifier = Modifier.bounceClick(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (filled) tint.copy(alpha = if (tokens.isDark) 0.18f else 0.12f)
        else tokens.surfaceSubtle,
        border = BorderStroke(
            width = 0.65.dp,
            color = if (filled) tint.copy(alpha = 0.35f) else tokens.rimBorder
        ),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (filled) tint else tokens.textPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * 底部唯一常驻液态玻璃「打字 / 语音 / 发图 / AI 发送」一体极速输入条
 * 单处消费 navigationBarsPadding().imePadding()，杜绝键盘双层空白！
 */
@Composable
fun PermanentQuickCaptureBar(
    inputText: String,
    imageUris: List<Uri>,
    isAnalyzing: Boolean,
    placeholder: String,
    onTextChange: (String) -> Unit,
    onRequestVoice: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestGallery: () -> Unit,
    onRemoveImage: (Uri) -> Unit,
    onSubmit: () -> Unit,
    onCancelAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTaskBrainTokens.current
    val canSend = !isAnalyzing && (inputText.isNotBlank() || imageUris.isNotEmpty())

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.85f, stiffness = 450f)),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 已选图片紧凑缩略条（仅在有图时平滑展开）
        if (imageUris.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(imageUris, key = { it.toString() }) { uri ->
                    CompactImageThumb(uri = uri, enabled = !isAnalyzing, onRemove = { onRemoveImage(uri) })
                }
            }
        }

        // 悬浮液态玻璃输入胶囊
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = tokens.glassBg,
            contentColor = tokens.textPrimary,
            border = BorderStroke(
                width = 0.9.dp,
                brush = Brush.verticalGradient(listOf(tokens.glassBorderTop, tokens.glassBorderBottom))
            ),
            tonalElevation = 0.dp,
            shadowElevation = if (tokens.isDark) 0.dp else 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 自适应多行文本输入框（1..4 行，不遮死列表）
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onTextChange,
                        enabled = !isAnalyzing,
                        minLines = 1,
                        maxLines = 4,
                        textStyle = TextStyle(
                            color = tokens.textPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        cursorBrush = SolidColor(tokens.accentBlue),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 语音按钮
                IconButton(
                    onClick = onRequestVoice,
                    enabled = !isAnalyzing,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "语音速记",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 拍照按钮
                IconButton(
                    onClick = onRequestCamera,
                    enabled = !isAnalyzing,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "拍照",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // 相册选图按钮
                IconButton(
                    onClick = onRequestGallery,
                    enabled = !isAnalyzing,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = "相册",
                        tint = tokens.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // AI 发送 / 取消圆形高光按钮
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .bounceClick(enabled = canSend || isAnalyzing) {
                            if (isAnalyzing) onCancelAnalyze() else onSubmit()
                        }
                        .clip(CircleShape)
                        .background(
                            if (canSend || isAnalyzing) {
                                Brush.linearGradient(listOf(tokens.accentBlue, tokens.semanticIndigo))
                            } else {
                                SolidColor(tokens.surfaceSubtle)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI 解析",
                            tint = if (canSend) Color.White else tokens.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactImageThumb(
    uri: Uri,
    enabled: Boolean,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalTaskBrainTokens.current
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(initialValue = null, key1 = uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 6 }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.surfaceSubtle)
            .border(0.75.dp, tokens.rimBorderStrong, RoundedCornerShape(10.dp))
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = "已选图片",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        if (enabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = "移除", tint = Color.White, modifier = Modifier.size(11.dp))
            }
        }
    }
}

/** 统一的双主题圆角文本输入框 */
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
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val tokens = LocalTaskBrainTokens.current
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
            focusedBorderColor = tokens.accentBlue,
            unfocusedBorderColor = tokens.rimBorderStrong,
            focusedContainerColor = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.55f else 0.75f),
            unfocusedContainerColor = tokens.surfaceSubtle.copy(alpha = if (tokens.isDark) 0.35f else 0.55f),
            focusedLabelColor = tokens.accentBlue,
            unfocusedLabelColor = tokens.textSecondary,
            focusedTextColor = tokens.textPrimary,
            unfocusedTextColor = tokens.textPrimary,
            cursorColor = tokens.accentBlue
        ),
        modifier = modifier
    )
}
