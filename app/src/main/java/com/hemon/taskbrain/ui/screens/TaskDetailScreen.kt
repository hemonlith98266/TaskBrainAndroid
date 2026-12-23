package com.hemon.taskbrain.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.ui.theme.weightBadgeColor
import com.hemon.taskbrain.ui.theme.weightLevelLabel
import com.hemon.taskbrain.util.TimeUtils
import kotlin.math.roundToInt

/**
 * 界面 2：任务详情与子步骤拆解页
 */
@OptIn(ExperimentalMaterial3Api::class)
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
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("任务详情") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("该任务不存在或已被删除")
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

    // 外部顺延或通知栏修改后同步最新提醒时间
    LaunchedEffect(task.remindAtMillis) {
        remindTimeText = TimeUtils.formatDateTime(task.remindAtMillis, timezone)
    }

    val steps = taskWithSubSteps.orderedSubSteps

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("任务详情与拆解") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        onSave(
                            task.id,
                            title,
                            nextAction,
                            notes,
                            weightSlider.roundToInt(),
                            remindTimeText,
                            dueTimeText
                        )
                    }) {
                        Icon(Icons.Default.Save, contentDescription = "保存")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "删除")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 催办与顺延统计卡片
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "状态：${task.status}  ·  ${weightLevelLabel(weightSlider.roundToInt())} (${weightSlider.roundToInt()})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = weightBadgeColor(weightSlider.roundToInt())
                    )
                    Text(
                        text = "已顺延 ${task.snoozeCount} 次  ·  已死磕催办 ${task.nagCount} 次  ·  " +
                            if (task.isExplicitTime) "显式指定时间" else "AI 自动排期",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "创建于 ${TimeUtils.formatDateTime(task.createdAtMillis, timezone)} ($timezone)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("锁屏短标题") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = nextAction,
                onValueChange = { nextAction = it },
                label = { Text("首行具体可执行动作") },
                modifier = Modifier.fillMaxWidth()
            )

            // 权重滑动条 + 快捷档位
            Column {
                Text(
                    text = "任务权重：${weightSlider.roundToInt()}（≥90 触发闹钟强催）",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = weightSlider,
                    onValueChange = { weightSlider = it },
                    valueRange = 0f..100f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = { weightSlider = 95f }, label = { Text("紧急 95") })
                    AssistChip(onClick = { weightSlider = 80f }, label = { Text("重要 80") })
                    AssistChip(onClick = { weightSlider = 55f }, label = { Text("低优 55") })
                }
            }

            OutlinedTextField(
                value = remindTimeText,
                onValueChange = { remindTimeText = it },
                label = { Text("提醒时间 (YYYY-MM-DD HH:mm)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {
                        remindTimeText = TimeUtils.formatDateTime(
                            System.currentTimeMillis() + 30 * 60_000L,
                            timezone
                        )
                    },
                    label = { Text("+30分") }
                )
                AssistChip(
                    onClick = {
                        remindTimeText = TimeUtils.formatDateTime(
                            System.currentTimeMillis() + 60 * 60_000L,
                            timezone
                        )
                    },
                    label = { Text("+1小时") }
                )
                AssistChip(
                    onClick = {
                        remindTimeText = TimeUtils.formatDateTime(
                            TimeUtils.computeNextMorning930(timezone),
                            timezone
                        )
                    },
                    label = { Text("明早9:30") }
                )
            }

            OutlinedTextField(
                value = dueTimeText,
                onValueChange = { dueTimeText = it },
                label = { Text("硬截止时间（选填，YYYY-MM-DD HH:mm）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("备注背景（金额、单号、联系人等）") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            // 子步骤拆解清单
            Text(
                text = "执行子步骤 (${steps.count { it.isDone }}/${steps.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            steps.forEach { step ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = step.isDone,
                        onCheckedChange = { onToggleSubStep(step) }
                    )
                    Text(
                        text = step.content,
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (step.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onDeleteSubStep(step.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "删除步骤")
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = newStepText,
                    onValueChange = { newStepText = it },
                    label = { Text("新增子步骤") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    enabled = newStepText.isNotBlank(),
                    onClick = {
                        onAddSubStep(task.id, newStepText, steps.size)
                        newStepText = ""
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "添加")
                }
            }

            HorizontalDivider()

            // 底部快捷操作栏
            Button(
                onClick = {
                    onSave(
                        task.id,
                        title,
                        nextAction,
                        notes,
                        weightSlider.roundToInt(),
                        remindTimeText,
                        dueTimeText
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("保存修改并同步闹钟")
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (task.status == TaskStatus.TODO) {
                    OutlinedButton(
                        onClick = {
                            onMarkDone(task.id)
                            onBack()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("标记完成")
                    }
                    OutlinedButton(
                        onClick = {
                            onArchive(task.id)
                            onBack()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Archive, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("归档")
                    }
                } else {
                    OutlinedButton(
                        onClick = { onReopen(task.id) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("重新激活待办")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确认删除任务") },
            text = { Text("删除后任务及其全部子步骤不可恢复，并会立即取消相关闹钟。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(task.id)
                    onBack()
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }
}
