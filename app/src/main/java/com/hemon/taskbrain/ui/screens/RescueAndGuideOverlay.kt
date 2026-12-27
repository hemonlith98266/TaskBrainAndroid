package com.hemon.taskbrain.ui.screens

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.rememberReduceMotion
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.util.TimeUtils

/**
 * 阶段一：精疲力尽时的「傻瓜救场梳理态」全屏覆层
 * - 0ms 本地秒开极简二选一（救火项 vs 热身项）
 * - 1–2s 异步注入 AI 温情引导语
 * - 支持一键视觉清场（推迟其余低优项至明早 9:30）
 */
@Composable
fun RescueTriageOverlay(
    firefight: TaskWithSubSteps?,
    warmup: TaskWithSubSteps?,
    aiSuggestedAlt: TaskWithSubSteps?,
    empathyLine: String?,
    isLoadingAi: Boolean,
    deferrableIds: List<Long>,
    timezone: String,
    onDismiss: () -> Unit,
    onStartStepGuide: (Long) -> Unit,
    onOpenTaskMyself: (Long) -> Unit,
    onSwitchToAiAlt: (TaskWithSubSteps) -> Unit,
    onDeferOthersToTomorrow: (List<Long>) -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    var selectedTaskId by remember(firefight?.task?.id, warmup?.task?.id) {
        mutableStateOf(firefight?.task?.id ?: warmup?.task?.id)
    }
    val touchBlocker = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(interactionSource = touchBlocker, indication = null) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 顶部极简栏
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
                        icon = Icons.Default.AutoAwesome,
                        tint = tokens.accentBlue,
                        size = 38.dp,
                        iconSize = 20.dp
                    )
                    Column {
                        Text("先别看其他事", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                        Text("已为你挑出最值得先动的 2 个选项", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                    }
                }
                ObsidianGlassCircleButton(
                    icon = Icons.Default.Close,
                    contentDescription = "关闭救场",
                    onClick = onDismiss
                )
            }

            // AI 温情引导语卡片
            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = tokens.accentBlue.copy(alpha = if (tokens.isDark) 0.14f else 0.08f),
                borderColor = tokens.accentBlue.copy(alpha = 0.30f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isLoadingAi && empathyLine.isNullOrBlank()) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = tokens.accentBlue
                        )
                        Text(
                            text = "先喘口气，AI 正在帮你轻声梳理优先级...",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    } else {
                        Text(
                            text = empathyLine?.takeIf { it.isNotBlank() }
                                ?: "累了就别自己做判断，选一张卡，剩下的先放一边。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                firefight?.let { item ->
                    RescueChoiceCard(
                        badgeText = "卡 A · 救火项（最要紧）",
                        badgeIcon = Icons.Default.LocalFireDepartment,
                        badgeTint = tokens.semanticUrgent,
                        item = item,
                        timezone = timezone,
                        selected = selectedTaskId == item.task.id,
                        onSelect = { selectedTaskId = item.task.id }
                    )
                }

                warmup?.let { item ->
                    RescueChoiceCard(
                        badgeText = "卡 B · 热身项（5 分钟易启动）",
                        badgeIcon = Icons.Default.SelfImprovement,
                        badgeTint = tokens.semanticGreen,
                        item = item,
                        timezone = timezone,
                        selected = selectedTaskId == item.task.id,
                        onSelect = { selectedTaskId = item.task.id }
                    )
                }

                if (aiSuggestedAlt != null &&
                    aiSuggestedAlt.task.id != firefight?.task?.id &&
                    aiSuggestedAlt.task.id != warmup?.task?.id
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick {
                                onSwitchToAiAlt(aiSuggestedAlt)
                                selectedTaskId = aiSuggestedAlt.task.id
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surfaceSubtle,
                        border = BorderStroke(0.75.dp, tokens.rimBorderStrong)
                    ) {
                        Text(
                            text = "✦ 换 AI 推荐的另一条：${aiSuggestedAlt.task.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentBlue,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // 主操作区：带我一步步做 vs 我自己来
            val targetId = selectedTaskId
            if (targetId != null) {
                Button(
                    onClick = { onStartStepGuide(targetId) },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentBlue,
                        contentColor = tokens.onAccent
                    ),
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("带我一步步做（进入引导模式）", fontWeight = FontWeight.Bold)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick { onOpenTaskMyself(targetId) },
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.surfaceCard,
                    border = BorderStroke(0.8.dp, tokens.rimBorderStrong)
                ) {
                    Box(modifier = Modifier.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                        Text("我自己来（返回并打开此任务）", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                    }
                }
            }

            // 视觉清场按钮
            if (deferrableIds.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick { onDeferOthersToTomorrow(deferrableIds) },
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surfaceSubtle.copy(alpha = 0.85f),
                    border = BorderStroke(0.7.dp, tokens.rimBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.NightsStay, null, tint = tokens.semanticIndigo, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "把其余 ${deferrableIds.size} 项低优先推到明早 9:30，眼不见心不烦",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RescueChoiceCard(
    badgeText: String,
    badgeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeTint: Color,
    item: TaskWithSubSteps,
    timezone: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val task = item.task

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onSelect),
        shape = RoundedCornerShape(22.dp),
        color = tokens.surfaceCard,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 0.8.dp,
            color = if (selected) tokens.accentBlue else tokens.rimBorder
        ),
        tonalElevation = 0.dp,
        shadowElevation = if (tokens.isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeTint.copy(alpha = if (tokens.isDark) 0.18f else 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(badgeIcon, null, tint = badgeTint, modifier = Modifier.size(14.dp))
                        Text(badgeText, style = MaterialTheme.typography.labelSmall, color = badgeTint, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = TimeUtils.formatFriendly(task.remindAtMillis, timezone),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = tokens.textSecondary
                )
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary
            )

            if (task.nextAction.isNotBlank()) {
                Text(
                    text = "▶ ${task.nextAction}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }

            if (item.subSteps.isNotEmpty()) {
                val done = item.subSteps.count { it.isDone }
                Text(
                    text = "已拆解步骤：$done / ${item.subSteps.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accentBlue
                )
            }
        }
    }
}

/**
 * 阶段二：「教小孩式」全屏单步引导态
 * - 绝对视觉隔离：隐藏顶栏、红章、逾期计数与输入条，中央只悬浮 1 张放大版实体存根卡
 * - 单步翻卡弹簧动效 + 250ms 防抖 + CONFIRM 震动
 * - 破冰按钮「还是不想动，再拆小点」调用 Prompt B 插入原任务 sub_steps（Room 单源同步）
 */
@Composable
fun FullScreenStepGuideOverlay(
    taskWithSubSteps: TaskWithSubSteps,
    isBreakingDown: Boolean,
    onCompleteCurrentStep: (SubStepEntity?) -> Unit,
    onBreakDownSmaller: (SubStepEntity?, String) -> Unit,
    onSuspendToTomorrow: () -> Unit,
    onExitWithoutSuspend: () -> Unit
) {
    val tokens = LocalTaskBrainTokens.current
    val reduceMotion = rememberReduceMotion()
    val view = LocalView.current
    val task = taskWithSubSteps.task
    val orderedSteps = taskWithSubSteps.orderedSubSteps
    val undoneSteps = orderedSteps.filter { !it.isDone }
    val currentSubStep: SubStepEntity? = undoneSteps.firstOrNull()

    val currentStepText = currentSubStep?.content
        ?: task.nextAction.ifBlank { task.title }

    val totalCount = orderedSteps.size.coerceAtLeast(1)
    val doneCount = orderedSteps.count { it.isDone }
    val currentVisualIndex = if (orderedSteps.isEmpty()) 0 else doneCount.coerceAtMost(totalCount - 1)

    var lastClickAt by remember { mutableLongStateOf(0L) }
    var showSuspendDialog by remember { mutableStateOf(false) }
    val guideTouchBlocker = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(interactionSource = guideTouchBlocker, indication = null) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 顶部极简导航：任务标题 + 右上角「今天先到这」
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "单步引导中",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        maxLines = 1
                    )
                }

                Surface(
                    modifier = Modifier.bounceClick { showSuspendDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.surfaceSubtle,
                    border = BorderStroke(0.75.dp, tokens.rimBorderStrong)
                ) {
                    Text(
                        text = "今天先到这",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // 中央放大版单步实体卡（带单步翻卡过渡动画）
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AnimatedContent(
                    targetState = currentSubStep?.id to currentStepText,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut)) togetherWith
                                fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))
                        } else {
                            (slideInVertically(spring(0.76f, 380f)) { it / 3 } +
                                scaleIn(spring(0.78f, 400f), initialScale = 0.92f) +
                                fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))) togetherWith
                                (slideOutVertically(spring(0.85f, 440f)) { -it / 3 } +
                                    scaleOut(targetScale = 0.95f) +
                                    fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)))
                        }
                    },
                    label = "guideStepFlip"
                ) { (_, stepText) ->
                    ObsidianCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 28.dp,
                        containerColor = tokens.surfaceCardElevated,
                        borderColor = tokens.accentBlue.copy(alpha = 0.32f),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 34.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "眼下只做这一小步",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.accentBlue
                            )
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 23.sp,
                                    lineHeight = 32.sp
                                ),
                                color = tokens.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "不用管后面的事，做完这一个动作就点下面",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // 极简步骤进度点（超过 10 步时自动滑动窗口并附文字步数，保证当前步始终高亮）
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val windowSize = totalCount.coerceAtMost(10)
                    val windowStart = if (totalCount <= 10) {
                        0
                    } else {
                        (currentVisualIndex - windowSize / 2).coerceIn(0, totalCount - windowSize)
                    }
                    repeat(windowSize) { offset ->
                        val stepIdx = windowStart + offset
                        val isDoneDot = stepIdx < doneCount
                        val isCurrentDot = stepIdx == currentVisualIndex
                        Box(
                            modifier = Modifier
                                .size(if (isCurrentDot) 10.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isDoneDot -> tokens.semanticGreen
                                        isCurrentDot -> tokens.accentBlue
                                        else -> tokens.rimBorderStrong
                                    }
                                )
                        )
                    }
                    if (totalCount > 10) {
                        Text(
                            text = "${(currentVisualIndex + 1).coerceAtMost(totalCount)}/$totalCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = tokens.textMuted
                        )
                    }
                }
            }

            // 底部双按钮：做完了下一步 + 还是不想动再拆小点
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    enabled = !isBreakingDown,
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (now - lastClickAt < 250L) return@Button
                        lastClickAt = now
                        val fb = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            HapticFeedbackConstants.CONFIRM
                        } else {
                            HapticFeedbackConstants.LONG_PRESS
                        }
                        view.performHapticFeedback(fb)
                        onCompleteCurrentStep(currentSubStep)
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.semanticGreen,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (undoneSteps.size <= 1) "做完了，完成这项任务！" else "做完了，下一步",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick(enabled = !isBreakingDown) {
                            onBreakDownSmaller(currentSubStep, currentStepText)
                        },
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.surfaceCard,
                    border = BorderStroke(0.85.dp, tokens.rimBorderStrong)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isBreakingDown) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = tokens.accentBlue
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在帮你拆成 30 秒就能动的微动作...", style = MaterialTheme.typography.labelMedium, color = tokens.accentBlue)
                        } else {
                            Icon(Icons.Default.AutoAwesome, null, tint = tokens.accentBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("还是不想动，再拆小点（30 秒微步骤）", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showSuspendDialog) {
        AlertDialog(
            onDismissRequest = { showSuspendDialog = false },
            containerColor = tokens.surfaceCardElevated,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text("辛苦了，进度已安全存好", color = tokens.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "已推进 $doneCount/$totalCount 步。剩下的要不要先推到明早 9:30 再接上？",
                    color = tokens.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showSuspendDialog = false
                    onSuspendToTomorrow()
                }) { Text("明早 9:30 接上", color = tokens.accentBlue, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSuspendDialog = false
                    onExitWithoutSuspend()
                }) { Text("直接退出", color = tokens.textSecondary) }
            }
        )
    }
}
