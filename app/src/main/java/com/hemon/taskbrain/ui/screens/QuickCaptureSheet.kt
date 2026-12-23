package com.hemon.taskbrain.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.ai.AiTaskDraft
import com.hemon.taskbrain.ui.viewmodel.QuickCaptureUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * 界面 3：快速 AI 多模态录入底部弹窗
 * 支持文本、原生语音转文字、拍照/多图选择，以及预览微调确认态。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCaptureSheet(
    state: QuickCaptureUiState,
    autoSaveEnabled: Boolean,
    onDismiss: () -> Unit,
    onTextChange: (String) -> Unit,
    onRequestVoiceInput: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestGallery: () -> Unit,
    onRemoveImage: (Uri) -> Unit,
    onSubmitAi: () -> Unit,
    onConfirmDraft: (AiTaskDraft) -> Unit,
    onBackFromPreview: () -> Unit
) {
    if (!state.isVisible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.previewDraft != null) "预览与微调任务" else "AI 极速多模态录入",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (autoSaveEnabled) "自动入库" else "预览确认",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (state.isAnalyzing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                state.statusSummary?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            state.errorMessage?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            val draft = state.previewDraft
            if (draft != null) {
                PreviewDraftEditor(
                    draft = draft,
                    onBack = onBackFromPreview,
                    onConfirm = onConfirmDraft
                )
            } else {
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = onTextChange,
                    label = { Text("说出或粘贴任务（支持相对时间，如“1小时后提醒我”）") },
                    minLines = 3,
                    maxLines = 6,
                    enabled = !state.isAnalyzing,
                    modifier = Modifier.fillMaxWidth()
                )

                // 多模态快捷按钮行：语音 / 拍照 / 相册
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = onRequestVoiceInput,
                        enabled = !state.isAnalyzing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("语音", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = onRequestCamera,
                        enabled = !state.isAnalyzing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("拍照", style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = onRequestGallery,
                        enabled = !state.isAnalyzing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("相册", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // 已选图片预览条
                if (state.imageUris.isNotEmpty()) {
                    Text(
                        text = "已附加 ${state.imageUris.size} 张图片（发送前自动压缩 ≤1280px）",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.imageUris, key = { it.toString() }) { uri ->
                            ThumbnailItem(
                                uri = uri,
                                enabled = !state.isAnalyzing,
                                onRemove = { onRemoveImage(uri) }
                            )
                        }
                    }
                }

                Button(
                    onClick = onSubmitAi,
                    enabled = !state.isAnalyzing && (state.inputText.isNotBlank() || state.imageUris.isNotEmpty()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.isAnalyzing) "正在解析..." else "提交 AI 拆解与排期")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PreviewDraftEditor(
    draft: AiTaskDraft,
    onBack: () -> Unit,
    onConfirm: (AiTaskDraft) -> Unit
) {
    var title by remember(draft) { mutableStateOf(draft.title) }
    var nextAction by remember(draft) { mutableStateOf(draft.nextAction) }
    var weight by remember(draft) { mutableFloatStateOf(draft.weight.toFloat()) }
    var remindTime by remember(draft) { mutableStateOf(draft.remindTime) }
    var dueTime by remember(draft) { mutableStateOf(draft.dueTime) }
    var notes by remember(draft) { mutableStateOf(draft.notes) }
    var stepsText by remember(draft) { mutableStateOf(draft.subSteps.joinToString("\n")) }

    val opLabel = if (draft.operation.equals("update", ignoreCase = true) && draft.targetTaskId != null) {
        "语义查重命中：将合并更新任务 #${draft.targetTaskId}"
    } else {
        "新建任务"
    }

    Text(
        text = opLabel,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )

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
        label = { Text("首行可执行动作") },
        modifier = Modifier.fillMaxWidth()
    )
    Text("权重：${weight.roundToInt()}", style = MaterialTheme.typography.labelMedium)
    Slider(value = weight, onValueChange = { weight = it }, valueRange = 0f..100f)

    OutlinedTextField(
        value = remindTime,
        onValueChange = { remindTime = it },
        label = { Text("提醒时间 (YYYY-MM-DD HH:mm)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = dueTime,
        onValueChange = { dueTime = it },
        label = { Text("硬截止时间（无则留空）") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = stepsText,
        onValueChange = { stepsText = it },
        label = { Text("子步骤（每行一条）") },
        minLines = 2,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("关键背景备注") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
            Text("返回重录")
        }
        Button(
            enabled = title.isNotBlank(),
            onClick = {
                onConfirm(
                    draft.copy(
                        title = title.trim(),
                        nextAction = nextAction.trim(),
                        weight = weight.roundToInt(),
                        remindTime = remindTime.trim(),
                        dueTime = dueTime.trim(),
                        notes = notes.trim(),
                        subSteps = stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    )
                )
            },
            modifier = Modifier.weight(1f)
        ) {
            Text("确认入库")
        }
    }
}

@Composable
private fun ThumbnailItem(
    uri: Uri,
    enabled: Boolean,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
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
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "移除图片",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
