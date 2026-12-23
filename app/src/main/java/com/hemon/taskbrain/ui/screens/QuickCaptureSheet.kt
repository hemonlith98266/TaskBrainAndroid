package com.hemon.taskbrain.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hemon.taskbrain.ai.AiTaskDraft
import com.hemon.taskbrain.ui.components.ObsidianIconSquircle
import com.hemon.taskbrain.ui.components.ObsidianTextField
import com.hemon.taskbrain.ui.theme.ObsidianColors
import com.hemon.taskbrain.ui.theme.weightBadgeColor
import com.hemon.taskbrain.ui.viewmodel.QuickCaptureUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * 界面 3：深空黑曜石 · AI 多模态极速录入底部液态玻璃抽屉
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
        sheetState = sheetState,
        containerColor = ObsidianColors.SurfaceCardElevated,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ObsidianIconSquircle(
                    icon = Icons.Default.AutoAwesome,
                    tint = ObsidianColors.AccentBlue,
                    size = 38.dp,
                    iconSize = 20.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.previewDraft != null) "预览与微调任务" else "AI 极速多模态录入",
                        style = MaterialTheme.typography.titleMedium,
                        color = ObsidianColors.TextPrimary
                    )
                    Text(
                        text = if (autoSaveEnabled) "解析完成自动入库并排闹钟" else "解析完成后预览微调入库",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianColors.TextSecondary
                    )
                }
            }

            if (state.isAnalyzing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp)),
                    color = ObsidianColors.AccentBlue,
                    trackColor = ObsidianColors.SurfaceSubtle
                )
                state.statusSummary?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianColors.AccentBlue
                    )
                }
            }

            state.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianColors.SemanticUrgent.copy(alpha = 0.14f),
                    border = BorderStroke(0.6.dp, ObsidianColors.SemanticUrgent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = ObsidianColors.SemanticUrgent,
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
                ObsidianTextField(
                    value = state.inputText,
                    onValueChange = onTextChange,
                    label = "说话或粘贴任务（如“1小时后提醒我核对账单”）",
                    singleLine = false,
                    minLines = 3,
                    maxLines = 6,
                    enabled = !state.isAnalyzing,
                    modifier = Modifier.fillMaxWidth()
                )

                // 多模态彩色超椭圆三联入口
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CaptureActionTile(
                        label = "语音速记",
                        icon = Icons.Default.Mic,
                        tint = ObsidianColors.AccentBlue,
                        enabled = !state.isAnalyzing,
                        onClick = onRequestVoiceInput,
                        modifier = Modifier.weight(1f)
                    )
                    CaptureActionTile(
                        label = "拍照识别",
                        icon = Icons.Default.CameraAlt,
                        tint = ObsidianColors.SemanticWarning,
                        enabled = !state.isAnalyzing,
                        onClick = onRequestCamera,
                        modifier = Modifier.weight(1f)
                    )
                    CaptureActionTile(
                        label = "相册选图",
                        icon = Icons.Default.PhotoLibrary,
                        tint = ObsidianColors.SemanticGreen,
                        enabled = !state.isAnalyzing,
                        onClick = onRequestGallery,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (state.imageUris.isNotEmpty()) {
                    Text(
                        text = "已附加 ${state.imageUris.size} 张图片（本地自动压图 ≤1280px）",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianColors.TextSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianColors.AccentBlue,
                        contentColor = Color(0xFF041426),
                        disabledContainerColor = ObsidianColors.SurfaceSubtle,
                        disabledContentColor = ObsidianColors.TextMuted
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isAnalyzing) "AI 大脑解析中..." else "提交 AI 拆解与排期",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CaptureActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianColors.SurfaceCard,
        border = BorderStroke(0.75.dp, ObsidianColors.RimBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ObsidianIconSquircle(icon = icon, tint = tint, size = 34.dp, iconSize = 18.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) ObsidianColors.TextPrimary else ObsidianColors.TextMuted,
                maxLines = 1,
                softWrap = false
            )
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
        "语义查重命中 · 将合并更新任务 #${draft.targetTaskId}"
    } else {
        "AI 解析草稿 · 确认后自动排闹钟"
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = ObsidianColors.AccentBlue.copy(alpha = 0.14f)
    ) {
        Text(
            text = opLabel,
            style = MaterialTheme.typography.labelSmall,
            color = ObsidianColors.AccentBlue,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }

    ObsidianTextField(
        value = title,
        onValueChange = { title = it },
        label = "锁屏短标题",
        modifier = Modifier.fillMaxWidth()
    )
    ObsidianTextField(
        value = nextAction,
        onValueChange = { nextAction = it },
        label = "首行可执行动作",
        singleLine = false,
        maxLines = 3,
        modifier = Modifier.fillMaxWidth()
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("权重评分", style = MaterialTheme.typography.labelMedium, color = ObsidianColors.TextSecondary)
        Text(
            "${weight.roundToInt()}",
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = weightBadgeColor(weight.roundToInt())
        )
    }
    Slider(
        value = weight,
        onValueChange = { weight = it },
        valueRange = 0f..100f,
        colors = SliderDefaults.colors(
            thumbColor = weightBadgeColor(weight.roundToInt()),
            activeTrackColor = weightBadgeColor(weight.roundToInt()),
            inactiveTrackColor = ObsidianColors.SurfaceSubtle
        )
    )
    ObsidianTextField(
        value = remindTime,
        onValueChange = { remindTime = it },
        label = "提醒时间 (YYYY-MM-DD HH:mm)",
        modifier = Modifier.fillMaxWidth()
    )
    ObsidianTextField(
        value = dueTime,
        onValueChange = { dueTime = it },
        label = "硬截止时间（无则留空）",
        modifier = Modifier.fillMaxWidth()
    )
    ObsidianTextField(
        value = stepsText,
        onValueChange = { stepsText = it },
        label = "子步骤（每行一条）",
        singleLine = false,
        minLines = 2,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth()
    )
    ObsidianTextField(
        value = notes,
        onValueChange = { notes = it },
        label = "关键背景备注",
        singleLine = false,
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onBack),
            shape = RoundedCornerShape(999.dp),
            color = ObsidianColors.SurfaceSubtle,
            border = BorderStroke(0.75.dp, ObsidianColors.RimBorderStrong)
        ) {
            Box(modifier = Modifier.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                Text("返回重录", color = ObsidianColors.TextPrimary, fontWeight = FontWeight.Medium)
            }
        }
        Button(
            enabled = title.isNotBlank(),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianColors.AccentBlue,
                contentColor = Color(0xFF041426)
            ),
            contentPadding = PaddingValues(vertical = 13.dp),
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
            Text("确认入库", fontWeight = FontWeight.Bold)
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
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianColors.SurfaceSubtle)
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
                    .padding(4.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "移除图片",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}
