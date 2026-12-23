package com.hemon.taskbrain.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.ui.components.ObsidianCanvas
import com.hemon.taskbrain.ui.components.ObsidianCard
import com.hemon.taskbrain.ui.components.ObsidianGlassCircleButton
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.theme.ObsidianColors
import com.hemon.taskbrain.ui.theme.weightBadgeColor
import com.hemon.taskbrain.ui.theme.weightLevelLabel
import com.hemon.taskbrain.util.TimeUtils
import kotlin.math.roundToInt

/**
 * 界面 2：深空黑曜石 · 任务详情与子步骤拆解页（金属拉丝状态卡 + Inset Grouped 无横线分组）
 */
@Composable
fun TaskDetailScreen(
    taskWithSubSteps: TaskWithSubSteps?,
    timezone: String,
    onBack: () -> Unit,
    onSave: (Long, String, String, String, Int, String, String) -> Unit,
    onToggleSubStep: (SubStepEntity) -> Unit,
    onAddSubStep: (Long, String, Int) -> Unit,
    onDeleteSubStep: (Long) -> Unit,
    onMarkDone: (Long) -> Unit,
    onReopen: (Long) -> Unit,
    onArchive: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val task = taskWithSubSteps?.task
    if (task == null) {
        ObsidianCanvas {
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
                    Text("该任务不存在或已被删除", color = ObsidianColors.TextSecondary)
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
    var newStepText by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(task.remindAtMillis) {
        remindTimeText = TimeUtils.formatDateTime(task.remindAtMillis, timezone)
    }

    val steps = taskWithSubSteps.orderedSubSteps
    val currentWeight = weightSlider.roundToInt()
    val weightTint = weightBadgeColor(currentWeight)

    val metallicGradient = when {
        currentWeight >= 90 -> listOf(Color(0xFF7B2838), Color(0xFF3E161E))
        currentWeight >= 70 -> listOf(Color(0xFF6B4423), Color(0xFF332114))
        else -> listOf(Color(0xFF28487A), Color(0xFF16243D))
    }

    ObsidianCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 自定义悬浮感顶部栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ObsidianGlassCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        onClick = onBack
                    )
                    Text(
                        text = "任务详情与拆解",
                        style = MaterialTheme.typography.titleLarge,
                        color = ObsidianColors.TextPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianGlassCircleButton(
                        icon = Icons.Default.Save,
                        contentDescription = "保存",
                        tint = ObsidianColors.AccentBlue,
                        onClick = {
                            onSave(task.id, title, nextAction, notes, currentWeight, remindTimeText, dueTimeText)
                        }
                    )
                    ObsidianGlassCircleButton(
                        icon = Icons.Default.DeleteOutline,
                        contentDescription = "删除",
                        tint = ObsidianColors.SemanticUrgent,
                        onClick = { showDeleteConfirm = true }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. 金属拉丝质感状态卡（遵循原则 4）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(metallicGradient))
                        .padding(18.dp)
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
                                text = "已顺延 ${task.snoozeCount} 次 · 已死磕催办 ${task.nagCount} 次",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Text(
                                text = "${if (task.isExplicitTime) "显式指定时间" else "AI 自动排期"} · 创建于 ${
                                    TimeUtils.formatDateTime(task.createdAtMillis, timezone)
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$currentWeight",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 36.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "权重分",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }

                // 2. Inset Grouped 分组 1：核心信息与权重
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("核心信息", style = MaterialTheme.typography.titleMedium, color = ObsidianColors.TextPrimary)
                        ObsidianTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = "锁屏短标题",
                            modifier = Modifier.fillMaxWidth()
                        )
                        ObsidianTextField(
                            value = nextAction,
                            onValueChange = { nextAction = it },
                            label = "首行具体可执行动作",
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "权重调节（≥90 闹钟强催）",
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianColors.TextSecondary
                            )
                            Text(
                                "$currentWeight",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = weightTint,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = weightSlider,
                            onValueChange = { weightSlider = it },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = weightTint,
                                activeTrackColor = weightTint,
                                inactiveTrackColor = ObsidianColors.SurfaceSubtle
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DetailQuickPill("紧急 95", ObsidianColors.SemanticUrgent, Modifier.weight(1f)) {
                                weightSlider = 95f
                            }
                            DetailQuickPill("重点 80", ObsidianColors.SemanticWarning, Modifier.weight(1f)) {
                                weightSlider = 80f
                            }
                            DetailQuickPill("常规 55", ObsidianColors.AccentBlue, Modifier.weight(1f)) {
                                weightSlider = 55f
                            }
                        }
                    }
                }

                // 3. Inset Grouped 分组 2：提醒与截止排期
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("时间排期 ($timezone)", style = MaterialTheme.typography.titleMedium, color = ObsidianColors.TextPrimary)
                        ObsidianTextField(
                            value = remindTimeText,
                            onValueChange = { remindTimeText = it },
                            label = "提醒时间 (YYYY-MM-DD HH:mm)",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DetailQuickPill("+30m", ObsidianColors.TextPrimary, Modifier.weight(1f)) {
                                remindTimeText = TimeUtils.formatDateTime(
                                    System.currentTimeMillis() + 30 * 60_000L,
                                    timezone
                                )
                            }
                            DetailQuickPill("+1h", ObsidianColors.TextPrimary, Modifier.weight(1f)) {
                                remindTimeText = TimeUtils.formatDateTime(
                                    System.currentTimeMillis() + 60 * 60_000L,
                                    timezone
                                )
                            }
                            DetailQuickPill("明早 9:30", ObsidianColors.AccentBlue, Modifier.weight(1.2f)) {
                                remindTimeText = TimeUtils.formatDateTime(
                                    TimeUtils.computeNextMorning930(timezone),
                                    timezone
                                )
                            }
                        }
                        ObsidianTextField(
                            value = dueTimeText,
                            onValueChange = { dueTimeText = it },
                            label = "硬截止时间（选填，留空）",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 4. Inset Grouped 分组 3：执行子步骤
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("执行子步骤", style = MaterialTheme.typography.titleMedium, color = ObsidianColors.TextPrimary)
                            Text(
                                text = "${steps.count { it.isDone }} / ${steps.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = ObsidianColors.AccentBlue
                            )
                        }

                        steps.forEach { step ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = step.isDone,
                                    onCheckedChange = { onToggleSubStep(step) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = ObsidianColors.SemanticGreen,
                                        uncheckedColor = ObsidianColors.TextMuted,
                                        checkmarkColor = Color.Black
                                    )
                                )
                                Text(
                                    text = step.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (step.isDone) ObsidianColors.TextMuted else ObsidianColors.TextPrimary,
                                    textDecoration = if (step.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteSubStep(step.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "删除步骤",
                                        tint = ObsidianColors.TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ObsidianTextField(
                                value = newStepText,
                                onValueChange = { newStepText = it },
                                label = "新增子步骤",
                                modifier = Modifier.weight(1f)
                            )
                            ObsidianGlassCircleButton(
                                icon = Icons.Default.Add,
                                contentDescription = "添加步骤",
                                tint = if (newStepText.isNotBlank()) ObsidianColors.AccentBlue else ObsidianColors.TextMuted,
                                onClick = {
                                    if (newStepText.isNotBlank()) {
                                        onAddSubStep(task.id, newStepText, steps.size)
                                        newStepText = ""
                                    }
                                }
                            )
                        }
                    }
                }

                // 5. Inset Grouped 分组 4：背景备注
                ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("背景与关键信息", style = MaterialTheme.typography.titleMedium, color = ObsidianColors.TextPrimary)
                        ObsidianTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = "金额、单号、联系人等背景",
                            singleLine = false,
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 6. 底部主操作区
                Button(
                    onClick = {
                        onSave(task.id, title, nextAction, notes, currentWeight, remindTimeText, dueTimeText)
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianColors.AccentBlue,
                        contentColor = Color(0xFF041426)
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("保存修改并同步闹钟", fontWeight = FontWeight.Bold)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (task.status == TaskStatus.TODO) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onMarkDone(task.id)
                                    onBack()
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = ObsidianColors.SemanticGreen.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, ObsidianColors.SemanticGreen.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Check, null, tint = ObsidianColors.SemanticGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("标记完成", color = ObsidianColors.SemanticGreen, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onArchive(task.id)
                                    onBack()
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = ObsidianColors.SurfaceSubtle,
                            border = BorderStroke(0.75.dp, ObsidianColors.RimBorderStrong)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Archive, null, tint = ObsidianColors.TextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("归档", color = ObsidianColors.TextPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onReopen(task.id) },
                            shape = RoundedCornerShape(999.dp),
                            color = ObsidianColors.AccentBlue.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, ObsidianColors.AccentBlue.copy(alpha = 0.4f))
                        ) {
                            Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text("重新激活待办", color = ObsidianColors.AccentBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ObsidianColors.SurfaceCardElevated,
            shape = RoundedCornerShape(24.dp),
            title = { Text("确认删除任务", color = ObsidianColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("删除后任务及其全部子步骤不可恢复，并会立即取消相关闹钟。", color = ObsidianColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(task.id)
                    onBack()
                }) { Text("删除", color = ObsidianColors.SemanticUrgent) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消", color = ObsidianColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DetailQuickPill(
    text: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = ObsidianColors.SurfaceSubtle,
        border = BorderStroke(0.6.dp, ObsidianColors.RimBorderStrong)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
