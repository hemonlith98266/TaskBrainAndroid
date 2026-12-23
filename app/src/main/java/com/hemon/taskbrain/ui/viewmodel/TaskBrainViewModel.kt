package com.hemon.taskbrain.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hemon.taskbrain.TaskBrainApp
import com.hemon.taskbrain.ai.AiTaskDraft
import com.hemon.taskbrain.ai.ApiPingResult
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.AiProviderPreset
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.util.ImageCompressor
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 首页列表排序方式 */
enum class TaskSortMode {
    WEIGHT_DESC,
    REMIND_ASC
}

/** 首页 Tab 枚举 */
enum class FocusTab(val label: String) {
    TODAY_AND_OVERDUE("今日与逾期"),
    ALL_TODO("全部待办"),
    DONE_AND_ARCHIVED("已完成/归档")
}

/** 快速 AI 录入弹窗 UI 状态 */
data class QuickCaptureUiState(
    val isVisible: Boolean = false,
    val inputText: String = "",
    val imageUris: List<Uri> = emptyList(),
    val isAnalyzing: Boolean = false,
    val previewDraft: AiTaskDraft? = null,
    val statusSummary: String? = null,
    val errorMessage: String? = null
)

/**
 * TaskBrain 全局主 ViewModel
 */
class TaskBrainViewModel(application: Application) : AndroidViewModel(application) {

    private val app: TaskBrainApp = application as TaskBrainApp
    private val taskRepo = app.taskRepository
    private val settingsRepo = app.settingsRepository
    private val aiClient = app.aiClient

    val tasks: StateFlow<List<TaskWithSubSteps>> = taskRepo.allTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<SettingsState> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    private val _selectedTab = MutableStateFlow(FocusTab.TODAY_AND_OVERDUE)
    val selectedTab: StateFlow<FocusTab> = _selectedTab.asStateFlow()

    private val _sortMode = MutableStateFlow(TaskSortMode.WEIGHT_DESC)
    val sortMode: StateFlow<TaskSortMode> = _sortMode.asStateFlow()

    private val _captureState = MutableStateFlow(QuickCaptureUiState())
    val captureState: StateFlow<QuickCaptureUiState> = _captureState.asStateFlow()

    private val _isTestingApi = MutableStateFlow(false)
    val isTestingApi: StateFlow<Boolean> = _isTestingApi.asStateFlow()

    private val _apiPingResult = MutableStateFlow<ApiPingResult?>(null)
    val apiPingResult: StateFlow<ApiPingResult?> = _apiPingResult.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun observeTask(taskId: Long): Flow<TaskWithSubSteps?> = taskRepo.observeTask(taskId)

    fun selectTab(tab: FocusTab) {
        _selectedTab.value = tab
    }

    fun toggleSortMode() {
        _sortMode.update {
            if (it == TaskSortMode.WEIGHT_DESC) TaskSortMode.REMIND_ASC else TaskSortMode.WEIGHT_DESC
        }
    }

    // ==================== 快速 AI 录入与系统分享 ====================

    fun openQuickCapture() {
        _captureState.update {
            it.copy(
                isVisible = true,
                errorMessage = null,
                statusSummary = null
            )
        }
    }

    fun closeQuickCapture() {
        _captureState.value = QuickCaptureUiState(isVisible = false)
    }

    fun updateCaptureText(text: String) {
        _captureState.update { it.copy(inputText = text, errorMessage = null) }
    }

    fun appendVoiceText(recognizedText: String) {
        if (recognizedText.isBlank()) return
        _captureState.update { state ->
            val combined = if (state.inputText.isBlank()) recognizedText.trim()
            else "${state.inputText.trim()}\n${recognizedText.trim()}"
            state.copy(inputText = combined, errorMessage = null)
        }
    }

    fun addCaptureImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _captureState.update { state ->
            val merged = (state.imageUris + uris).distinct().take(6)
            state.copy(imageUris = merged, errorMessage = null)
        }
    }

    fun removeCaptureImage(uri: Uri) {
        _captureState.update { state ->
            state.copy(imageUris = state.imageUris.filterNot { it == uri })
        }
    }

    /** 接收安卓系统分享（微信/邮件/相册等直达） */
    fun handleIncomingShare(sharedText: String?, sharedImages: List<Uri>) {
        if (sharedText.isNullOrBlank() && sharedImages.isEmpty()) return
        _captureState.value = QuickCaptureUiState(
            isVisible = true,
            inputText = sharedText.orEmpty().trim(),
            imageUris = sharedImages.distinct().take(6)
        )
        // 如果已配置 API Key，收到系统分享后自动开始解析
        viewModelScope.launch {
            val currentSettings = settingsRepo.getCurrentSettings()
            if (currentSettings.apiKey.isNotBlank()) {
                submitAiCapture()
            } else {
                _captureState.update {
                    it.copy(errorMessage = "已接收分享内容，请先到「设置」填入 API Key 后点击解析")
                }
            }
        }
    }

    /** 触发多模态 AI 解析 */
    fun submitAiCapture() {
        val state = _captureState.value
        if (state.isAnalyzing) return
        if (state.inputText.isBlank() && state.imageUris.isEmpty()) {
            _captureState.update { it.copy(errorMessage = "请输入文字、语音或添加至少一张图片") }
            return
        }

        viewModelScope.launch {
            _captureState.update {
                it.copy(isAnalyzing = true, errorMessage = null, statusSummary = "正在压缩图片并呼叫 AI 大脑...")
            }
            val currentSettings = settingsRepo.getCurrentSettings()
            val compressedImages = state.imageUris.mapNotNull { uri ->
                ImageCompressor.compressUriToDataUrl(app, uri)
            }
            val existingTodos = taskRepo.getExistingTodoBriefs(currentSettings.timezone)
            val nowFormatted = TimeUtils.formatNowForPrompt(currentSettings.timezone)

            val result = aiClient.parseTask(
                settings = currentSettings,
                nowFormatted = nowFormatted,
                existingTodos = existingTodos,
                userInput = state.inputText,
                imageDataUrls = compressedImages
            )

            result.fold(
                onSuccess = { draft ->
                    if (currentSettings.autoSaveAfterAi) {
                        val (_, isUpdated) = taskRepo.saveAiDraft(draft, currentSettings.timezone)
                        val actionLabel = if (isUpdated) "已语义合并更新" else "已自动入库"
                        val summary = "$actionLabel：[${draft.weight}] ${draft.title}（${draft.remindTime}）"
                        _messages.tryEmit(summary)
                        _captureState.value = QuickCaptureUiState(isVisible = false)
                    } else {
                        _captureState.update {
                            it.copy(
                                isAnalyzing = false,
                                previewDraft = draft,
                                statusSummary = "解析完成，可微调后确认入库"
                            )
                        }
                    }
                },
                onFailure = { error ->
                    _captureState.update {
                        it.copy(
                            isAnalyzing = false,
                            statusSummary = null,
                            errorMessage = error.message ?: "AI 解析失败，请检查网络或 API 配置"
                        )
                    }
                }
            )
        }
    }

    /** 预览模式下确认入库 */
    fun confirmPreviewDraft(editedDraft: AiTaskDraft) {
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            val (_, isUpdated) = taskRepo.saveAiDraft(editedDraft, tz)
            val actionLabel = if (isUpdated) "已合并更新" else "已入库"
            _messages.tryEmit("$actionLabel：[${editedDraft.weight}] ${editedDraft.title}")
            _captureState.value = QuickCaptureUiState(isVisible = false)
        }
    }

    fun clearPreviewDraft() {
        _captureState.update { it.copy(previewDraft = null, statusSummary = null) }
    }

    // ==================== 任务增删改查操作 ====================

    fun createManualTask(
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindTimeText: String,
        dueTimeText: String
    ) {
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            val now = System.currentTimeMillis()
            val remindMillis = TimeUtils.parseDateTimeMillis(remindTimeText, tz) ?: (now + 60 * 60_000L)
            val dueMillis = TimeUtils.parseDateTimeMillis(dueTimeText, tz)
            taskRepo.createManualTask(
                title = title,
                nextAction = nextAction,
                notes = notes,
                weight = weight,
                remindAtMillis = remindMillis,
                dueAtMillis = dueMillis
            )
            _messages.tryEmit("已创建任务：$title")
        }
    }

    fun updateTaskDetails(
        taskId: Long,
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindTimeText: String,
        dueTimeText: String
    ) {
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            val remindMillis = TimeUtils.parseDateTimeMillis(remindTimeText, tz)
            if (remindMillis == null) {
                _messages.tryEmit("提醒时间格式无效，请使用 YYYY-MM-DD HH:mm")
                return@launch
            }
            val dueMillis = if (dueTimeText.isBlank()) null else {
                TimeUtils.parseDateTimeMillis(dueTimeText, tz) ?: run {
                    _messages.tryEmit("硬截止时间格式无效，请使用 YYYY-MM-DD HH:mm 或留空")
                    return@launch
                }
            }
            taskRepo.updateTaskDetails(
                taskId = taskId,
                title = title,
                nextAction = nextAction,
                notes = notes,
                weight = weight,
                remindAtMillis = remindMillis,
                dueAtMillis = dueMillis
            )
            _messages.tryEmit("任务已保存并同步闹钟")
        }
    }

    fun markDone(taskId: Long) {
        viewModelScope.launch {
            taskRepo.markTaskDone(taskId)
            _messages.tryEmit("已标记完成")
        }
    }

    fun reopenTask(taskId: Long) {
        viewModelScope.launch {
            taskRepo.reopenTask(taskId)
            _messages.tryEmit("已恢复为待办并重排闹钟")
        }
    }

    fun archiveTask(taskId: Long) {
        viewModelScope.launch {
            taskRepo.archiveTask(taskId)
            _messages.tryEmit("已归档任务")
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            taskRepo.deleteTask(taskId)
            _messages.tryEmit("已删除任务")
        }
    }

    fun snoozeMinutes(taskId: Long, minutes: Int) {
        viewModelScope.launch {
            taskRepo.snoozeTaskByMinutes(taskId, minutes)
            _messages.tryEmit("已顺延 +${minutes} 分钟并重置催办计数")
        }
    }

    fun snoozeNextMorning(taskId: Long) {
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            taskRepo.snoozeTaskToNextMorning930(taskId, tz)
            _messages.tryEmit("已顺延至明早 09:30")
        }
    }

    fun archiveOverdueLowPriority() {
        viewModelScope.launch {
            val count = taskRepo.archiveOverdueLowPriority()
            if (count > 0) {
                _messages.tryEmit("已一键归档 $count 条过期低优任务")
            } else {
                _messages.tryEmit("当前没有已过期的低优任务")
            }
        }
    }

    fun toggleSubStep(step: SubStepEntity) {
        viewModelScope.launch { taskRepo.toggleSubStep(step) }
    }

    fun addSubStep(taskId: Long, content: String, sortOrder: Int) {
        viewModelScope.launch { taskRepo.addSubStep(taskId, content, sortOrder) }
    }

    fun deleteSubStep(stepId: Long) {
        viewModelScope.launch { taskRepo.deleteSubStep(stepId) }
    }

    // ==================== 设置、API 连通测试与 SAF 备份 ====================

    fun selectProviderPreset(preset: AiProviderPreset) {
        viewModelScope.launch {
            settingsRepo.selectProviderPreset(preset)
            _apiPingResult.value = null
        }
    }

    fun saveApiConfig(baseUrl: String, model: String, apiKey: String) {
        viewModelScope.launch {
            settingsRepo.updateApiConfig(baseUrl, model, apiKey)
            _messages.tryEmit("API 配置已保存到手机本地")
        }
    }

    fun setDisableThinking(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDisableThinking(enabled) }
    }

    fun setAutoSaveAfterAi(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoSaveAfterAi(enabled) }
    }

    fun updateTimezone(timezone: String) {
        viewModelScope.launch {
            settingsRepo.updateTimezone(timezone)
            _messages.tryEmit("默认时区已更新为 $timezone")
        }
    }

    fun updateNagInterval(minutes: Int) {
        viewModelScope.launch { settingsRepo.updateNagIntervalMinutes(minutes) }
    }

    fun setQuietHoursForNag(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setQuietHoursForNag(enabled) }
    }

    fun testApiConnection(baseUrl: String, model: String, apiKey: String) {
        viewModelScope.launch {
            _isTestingApi.value = true
            _apiPingResult.value = null
            // 先保存当前表单，再用最新配置发真实探测请求
            settingsRepo.updateApiConfig(baseUrl, model, apiKey)
            val current = settingsRepo.getCurrentSettings()
            val result = aiClient.testConnection(current)
            _apiPingResult.value = result
            _isTestingApi.value = false
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val jsonText = taskRepo.exportBackupJson()
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("无法打开输出文件")
                }
            }.onSuccess {
                _messages.tryEmit("本地任务备份导出成功")
            }.onFailure { err ->
                _messages.tryEmit("导出失败：${err.message}")
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val rawText = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: throw IllegalStateException("无法读取备份文件")
                }
                taskRepo.importBackupJson(rawText)
            }.onSuccess { imported ->
                _messages.tryEmit("成功恢复 $imported 条任务并重建闹钟")
            }.onFailure { err ->
                _messages.tryEmit("导入失败：${err.message}")
            }
        }
    }
}
