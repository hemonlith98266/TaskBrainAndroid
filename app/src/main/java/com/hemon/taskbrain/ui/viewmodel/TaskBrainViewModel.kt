package com.hemon.taskbrain.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hemon.taskbrain.TaskBrainApp
import com.hemon.taskbrain.ai.AiTaskDraft
import com.hemon.taskbrain.ai.ApiPingResult
import com.hemon.taskbrain.ai.BatchPreviewItem
import com.hemon.taskbrain.ai.TodoSnapshotRef
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.repository.DoneResult
import com.hemon.taskbrain.data.repository.TaskRepository
import com.hemon.taskbrain.data.settings.AiProviderPreset
import com.hemon.taskbrain.data.settings.CaptureBarTool
import com.hemon.taskbrain.data.settings.CardQuickAction
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.data.settings.TagCeramicPalette
import com.hemon.taskbrain.data.settings.ThemeMode
import com.hemon.taskbrain.data.settings.TodayLeftSwipeAction
import com.hemon.taskbrain.data.settings.describeAiModel
import com.hemon.taskbrain.util.AppUpdateInfo
import com.hemon.taskbrain.util.AppUpdateManager
import com.hemon.taskbrain.util.AttachedDocument
import com.hemon.taskbrain.util.DocumentExtractor
import com.hemon.taskbrain.util.ImageCompressor
import com.hemon.taskbrain.util.TaskWeightEngine
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean
import java.time.ZoneId
import java.util.Locale

/** 顶栏 2 段主视图：清单 / 日历 */
enum class TopSection(val label: String) {
    LIST("清单"),
    CALENDAR("日历")
}

/** 首页列表排序方式 */
enum class TaskSortMode {
    WEIGHT_DESC,
    REMIND_ASC
}

/** 清单内筛选 Tab */
enum class FocusTab(val label: String) {
    TODAY_AND_OVERDUE("今日"),
    ALL_TODO("全部"),
    DONE_AND_ARCHIVED("已完")
}

/** 底部常驻极速输入条状态 */
data class CaptureBarUiState(
    val inputText: String = "",
    val imageUris: List<Uri> = emptyList(),
    val attachedDocs: List<AttachedDocument> = emptyList(),
    val isParsingDocs: Boolean = false,
    val isAnalyzing: Boolean = false,
    val isTranscribingVoice: Boolean = false,
    val setAsTopPriority: Boolean = false
)

/** 傻瓜救场覆层 UI 状态 */
data class RescueUiState(
    val isVisible: Boolean = false,
    val firefight: TaskWithSubSteps? = null,
    val warmup: TaskWithSubSteps? = null,
    val aiSuggestedAlt: TaskWithSubSteps? = null,
    val empathyLine: String? = null,
    val isLoadingAi: Boolean = false,
    val deferrableIds: List<Long> = emptyList()
)

/** 一键 AI 重排完成后的轻量可视反馈（驱动列表顶部持久撤销条与卡片变动提示） */
@Immutable
data class AiReorderFeedbackUi(
    val count: Int,
    val summary: String,
    val weightDeltas: Map<Long, Int> = emptyMap(),
    val timeChangedIds: Set<Long> = emptySet(),
    val snapshots: List<TaskRepository.AiReorderUndoSnapshot> = emptyList()
)

/** AI 配置方案单条健康体检结果 */
@Immutable
data class AiProfileHealthUi(
    val ok: Boolean,
    val latencyMs: Long,
    val message: String,
    /** 该方案服务商账户余额（仅服务商支持 /user/balance 时有值，否则为 null 不显示） */
    val balance: Double? = null
)

/** 拉取模型列表中的单模型真实连通性探针状态 */
@Immutable
data class DraftModelProbeUi(
    val testing: Boolean = false,
    val ok: Boolean? = null,
    val latencyMs: Long = 0L,
    val shortLabel: String = "",
    val detail: String = ""
)

fun draftModelProbeKey(baseUrl: String, modelId: String): String =
    "${baseUrl.trim().trimEnd('/').lowercase(Locale.US)}|${modelId.trim().lowercase(Locale.US)}"

/** 在线更新检查与下载状态 */
data class AppUpdateUiState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val info: AppUpdateInfo? = null,
    val downloadedApkPath: String? = null,
    val statusMessage: String? = null
)

/** 带可选撤销回调的提示消息 */
data class ToastBannerMessage(
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

/** 标签抽屉遗留标签目录快照（后台预计算，打开抽屉零全表扫描） */
@Immutable
data class TagCatalogUiState(
    val legacyTags: List<String> = emptyList()
)

/**
 * 日历预计算索引（普通 class 使用引用相等，避免 StateFlow 在主线程做深集合 equals）：
 * - todoMaxWeightByDate：仅统计「提醒日期」上的 TODO 最大权重（用于格子圆点，语义与原逻辑一致）
 * - tasksByDate：按「提醒日期或截止日期」归属到每一天的已排序任务（点击日期 O(1) 直接读取）
 */
@Immutable
class CalendarIndex(
    val todoMaxWeightByDate: Map<LocalDate, Int>,
    val tasksByDate: Map<LocalDate, List<TaskWithSubSteps>>
) {
    companion object {
        val EMPTY = CalendarIndex(emptyMap(), emptyMap())
    }
}

private val calendarDayTaskComparator: Comparator<TaskWithSubSteps> =
    compareBy<TaskWithSubSteps> { it.task.status != TaskStatus.TODO }
        .thenByDescending { it.task.weight }
        .thenBy { it.task.remindAtMillis }

private fun buildCalendarIndex(items: List<TaskWithSubSteps>, timezone: String): CalendarIndex {
    val zone = TimeUtils.safeZoneId(timezone)
    val todoMaxWeight = HashMap<LocalDate, Int>()
    val mutableDayTasks = HashMap<LocalDate, MutableList<TaskWithSubSteps>>()

    for (item in items) {
        val t = item.task
        val remindDate = Instant.ofEpochMilli(t.remindAtMillis).atZone(zone).toLocalDate()
        if (t.status == TaskStatus.TODO) {
            val prev = todoMaxWeight[remindDate]
            if (prev == null || t.weight > prev) {
                todoMaxWeight[remindDate] = t.weight
            }
        }
        mutableDayTasks.getOrPut(remindDate) { ArrayList() }.add(item)

        val dueMillis = t.dueAtMillis
        if (dueMillis != null) {
            val dueDate = Instant.ofEpochMilli(dueMillis).atZone(zone).toLocalDate()
            if (dueDate != remindDate) {
                mutableDayTasks.getOrPut(dueDate) { ArrayList() }.add(item)
            }
        }
    }

    val sortedDayTasks = HashMap<LocalDate, List<TaskWithSubSteps>>(mutableDayTasks.size)
    for ((date, list) in mutableDayTasks) {
        sortedDayTasks[date] = if (list.size > 1) list.sortedWith(calendarDayTaskComparator) else list.toList()
    }
    return CalendarIndex(todoMaxWeight, sortedDayTasks)
}

/**
 * TaskBrain V2 全局单一主 ViewModel
 */
class TaskBrainViewModel(application: Application) : AndroidViewModel(application) {

    private val app: TaskBrainApp = application as TaskBrainApp
    private val taskRepo = app.taskRepository
    private val settingsRepo = app.settingsRepository
    private val aiClient = app.aiClient

    val tasks: StateFlow<List<TaskWithSubSteps>> = taskRepo.allTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _systemTimezoneId = MutableStateFlow(ZoneId.systemDefault().id)
    val systemTimezoneId: StateFlow<String> = _systemTimezoneId.asStateFlow()

    val settings: StateFlow<SettingsState> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    /** 日历索引在 Default 线程单遍预计算并常驻缓存，跟随系统时区变化自动重算 */
    val calendarIndex: StateFlow<CalendarIndex> = combine(tasks, settings, _systemTimezoneId) { list, s, sysTz ->
        val effectiveTz = if (TimeUtils.isFollowSystemTimezone(s.timezone)) sysTz else s.timezone
        list to effectiveTz
    }
        .distinctUntilChanged()
        .map { (list, tz) -> buildCalendarIndex(list, tz) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarIndex.EMPTY)

    /** 标签抽屉目录在 Default 线程预计算，保留全部非常用遗留标签（不再被 take(12) 截断） */
    val tagCatalog: StateFlow<TagCatalogUiState> = combine(tasks, settings) { list, s -> list to s.customTags }
        .distinctUntilChanged()
        .map { (list, customTags) ->
            val customSet = customTags.toHashSet()
            val legacy = LinkedHashSet<String>()
            for (item in list) {
                for (tag in item.task.tagList) {
                    if (tag !in customSet) legacy.add(tag)
                }
            }
            TagCatalogUiState(legacyTags = legacy.toList())
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            TagCatalogUiState()
        )

    private val _topSection = MutableStateFlow(TopSection.LIST)
    val topSection: StateFlow<TopSection> = _topSection.asStateFlow()

    private val _selectedTab = MutableStateFlow(FocusTab.TODAY_AND_OVERDUE)
    val selectedTab: StateFlow<FocusTab> = _selectedTab.asStateFlow()

    private val _sortMode = MutableStateFlow(TaskSortMode.WEIGHT_DESC)
    val sortMode: StateFlow<TaskSortMode> = _sortMode.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val _searchActive = MutableStateFlow(false)
    val searchActive: StateFlow<Boolean> = _searchActive.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _captureBarState = MutableStateFlow(CaptureBarUiState())
    val captureBarState: StateFlow<CaptureBarUiState> = _captureBarState.asStateFlow()

    private val _batchPreviewItems = MutableStateFlow<List<BatchPreviewItem>>(emptyList())
    val batchPreviewItems: StateFlow<List<BatchPreviewItem>> = _batchPreviewItems.asStateFlow()
    private val _isBatchPreviewMinimized = MutableStateFlow(false)
    val isBatchPreviewMinimized: StateFlow<Boolean> = _isBatchPreviewMinimized.asStateFlow()
    private var lastSnapshotMap: Map<String, TodoSnapshotRef> = emptyMap()
    private var activeParseJob: Job? = null
    private var parseGenId: Long = 0L
    private var isCommittingBatch: Boolean = false
    private var rescueAiJob: Job? = null
    private var aiReorderJob: Job? = null
    private var aiReorderFeedbackAutoClearJob: Job? = null
    private var startupAiChecksStarted: Boolean = false

    private val _rescueState = MutableStateFlow(RescueUiState())
    val rescueState: StateFlow<RescueUiState> = _rescueState.asStateFlow()

    private val _activeGuideTaskId = MutableStateFlow<Long?>(null)
    val activeGuideTaskId: StateFlow<Long?> = _activeGuideTaskId.asStateFlow()

    private val _isBreakingDownMicroSteps = MutableStateFlow(false)
    val isBreakingDownMicroSteps: StateFlow<Boolean> = _isBreakingDownMicroSteps.asStateFlow()

    private val _isAiReordering = MutableStateFlow(false)
    val isAiReordering: StateFlow<Boolean> = _isAiReordering.asStateFlow()

    private val _aiReorderFeedback = MutableStateFlow<AiReorderFeedbackUi?>(null)
    val aiReorderFeedback: StateFlow<AiReorderFeedbackUi?> = _aiReorderFeedback.asStateFlow()

    private val _pickTimeTargetTask = MutableStateFlow<TaskWithSubSteps?>(null)
    val pickTimeTargetTask: StateFlow<TaskWithSubSteps?> = _pickTimeTargetTask.asStateFlow()

    private val _isTestingApi = MutableStateFlow(false)
    val isTestingApi: StateFlow<Boolean> = _isTestingApi.asStateFlow()

    private val _apiPingResult = MutableStateFlow<ApiPingResult?>(null)
    val apiPingResult: StateFlow<ApiPingResult?> = _apiPingResult.asStateFlow()

    private val _isCheckingAllProfiles = MutableStateFlow(false)
    val isCheckingAllProfiles: StateFlow<Boolean> = _isCheckingAllProfiles.asStateFlow()

    private val _profileHealthMap = MutableStateFlow<Map<String, AiProfileHealthUi>>(emptyMap())
    val profileHealthMap: StateFlow<Map<String, AiProfileHealthUi>> = _profileHealthMap.asStateFlow()

    private val _isCheckingBalance = MutableStateFlow(false)
    val isCheckingBalance: StateFlow<Boolean> = _isCheckingBalance.asStateFlow()

    private val _balanceStatusMessage = MutableStateFlow<String?>(null)
    val balanceStatusMessage: StateFlow<String?> = _balanceStatusMessage.asStateFlow()

    private val _isProbingModels = MutableStateFlow(false)
    val isProbingModels: StateFlow<Boolean> = _isProbingModels.asStateFlow()

    private val _modelProbeMessage = MutableStateFlow<String?>(null)
    val modelProbeMessage: StateFlow<String?> = _modelProbeMessage.asStateFlow()

    private val _draftFetchedModels = MutableStateFlow<List<String>>(emptyList())
    val draftFetchedModels: StateFlow<List<String>> = _draftFetchedModels.asStateFlow()

    private val _draftModelProbeMap = MutableStateFlow<Map<String, DraftModelProbeUi>>(emptyMap())
    val draftModelProbeMap: StateFlow<Map<String, DraftModelProbeUi>> = _draftModelProbeMap.asStateFlow()

    private val _isBatchProbingDraftModels = MutableStateFlow(false)
    val isBatchProbingDraftModels: StateFlow<Boolean> = _isBatchProbingDraftModels.asStateFlow()

    private var draftModelProbeJob: Job? = null

    private val _isEnrichingModelInsights = MutableStateFlow(false)
    val isEnrichingModelInsights: StateFlow<Boolean> = _isEnrichingModelInsights.asStateFlow()

    private val _showLowBalanceDialog = MutableStateFlow(false)
    val showLowBalanceDialog: StateFlow<Boolean> = _showLowBalanceDialog.asStateFlow()

    private val _updateState = MutableStateFlow(AppUpdateUiState())
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private val _messages = MutableSharedFlow<ToastBannerMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<ToastBannerMessage> = _messages.asSharedFlow()

    fun observeTask(taskId: Long): Flow<TaskWithSubSteps?> = taskRepo.observeTask(taskId)

    fun selectTopSection(section: TopSection) {
        _topSection.value = section
    }

    fun selectTab(tab: FocusTab) {
        _selectedTab.value = tab
    }

    fun toggleSortMode() {
        _sortMode.update {
            if (it == TaskSortMode.WEIGHT_DESC) TaskSortMode.REMIND_ASC else TaskSortMode.WEIGHT_DESC
        }
    }

    /** 显式设置标签筛选目标（抽屉退场完成后再执行，避免 toggle 语义竞态） */
    fun setTagFilter(tag: String?) {
        _selectedTag.value = tag
    }

    /** 新增常用标签 */
    fun addCustomTag(rawTag: String) {
        val clean = TaskEntity.sanitizeSingleTag(rawTag)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            settingsRepo.addCustomTag(clean)
            emitToast("已添加标签 #$clean")
        }
    }

    /** 删除常用标签（同时可清理已有任务上残留的该标签） */
    fun removeCustomTag(tag: String, alsoCleanFromTasks: Boolean = true) {
        viewModelScope.launch {
            settingsRepo.removeCustomTag(tag)
            val cleaned = if (alsoCleanFromTasks) taskRepo.removeTagFromAllTasks(tag) else 0
            if (_selectedTag.value == tag) {
                _selectedTag.value = null
            }
            val suffix = if (cleaned > 0) "（已同步清理 $cleaned 条任务）" else ""
            emitToast("已移除标签 #$tag$suffix")
        }
    }

    /** 更新标签的自动标色开关与配色（支持 6 陶瓷快捷色与 256 色广色谱自定义色） */
    fun updateTagColorConfig(
        tag: String,
        autoColor: Boolean,
        palette: TagCeramicPalette,
        customColorHex: Long? = null
    ) {
        viewModelScope.launch {
            settingsRepo.updateTagColorConfig(tag, autoColor, palette, customColorHex)
        }
    }

    /** 为标签智能生成一枚 256 色广谱不重复新颜色 */
    fun randomizeTagColor(tag: String) {
        viewModelScope.launch {
            settingsRepo.randomizeTagColor(tag)
        }
    }

    fun toggleSearchActive(active: Boolean) {
        _searchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    // ==================== 底部常驻极速输入条 & 批量 AI 解析 ====================

    fun updateCaptureText(text: String) {
        _captureBarState.update { it.copy(inputText = text) }
    }

    fun toggleCaptureTopPriority() {
        _captureBarState.update { it.copy(setAsTopPriority = !it.setAsTopPriority) }
    }

    private fun appendVoiceText(recognizedText: String) {
        if (recognizedText.isBlank()) return
        _captureBarState.update { state ->
            val combined = if (state.inputText.isBlank()) recognizedText.trim()
            else "${state.inputText.trim()} ${recognizedText.trim()}"
            state.copy(inputText = combined)
        }
    }

    /** 将底部输入框按住录制的 WAV 语音发往兼容 API 转为文字并填入输入框 */
    fun transcribeVoiceAudio(wavFile: File) {
        if (_captureBarState.value.isTranscribingVoice) {
            runCatching { wavFile.delete() }
            return
        }
        viewModelScope.launch {
            _captureBarState.update { it.copy(isTranscribingVoice = true) }
            try {
                withTimeout(48_000L) {
                    val settings = settingsRepo.getCurrentSettings()
                    aiClient.transcribeAudio(settings, wavFile).fold(
                        onSuccess = { text ->
                            appendVoiceText(text)
                            handleAiFailoverAndHealSideEffects()
                        },
                        onFailure = { err ->
                            emitToast(err.message ?: "语音转文字失败")
                        }
                    )
                }
            } catch (_: TimeoutCancellationException) {
                emitToast("语音识别超时，请重试")
            } catch (e: Throwable) {
                if (e is CancellationException) throw e
                emitToast(e.message ?: "语音转文字异常，请重试")
            } finally {
                runCatching { wavFile.delete() }
                _captureBarState.update { it.copy(isTranscribingVoice = false) }
            }
        }
    }

    fun addCaptureImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _captureBarState.update { state ->
            state.copy(imageUris = (state.imageUris + uris).distinct().take(6))
        }
    }

    fun removeCaptureImage(uri: Uri) {
        _captureBarState.update { state ->
            state.copy(imageUris = state.imageUris.filterNot { it == uri })
        }
    }

    /** 添加并立即离线解析文档附件（支持 Word / Excel / PPT / PDF / 文本，最多 3 份） */
    fun addCaptureDocuments(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val currentDocs = _captureBarState.value.attachedDocs
        val remainingSlots = (3 - currentDocs.size).coerceAtLeast(0)
        if (remainingSlots == 0) {
            emitToast("最多同时附加 3 份文档，请先移除已有附件")
            return
        }
        viewModelScope.launch {
            _captureBarState.update { it.copy(isParsingDocs = true) }
            try {
                val existingUris = _captureBarState.value.attachedDocs.map { it.uri }.toSet()
                val slotsNow = (3 - _captureBarState.value.attachedDocs.size).coerceAtLeast(0)
                val pending = uris.distinct().filterNot { it in existingUris }.take(slotsNow)
                val parsedList = mutableListOf<AttachedDocument>()
                var lastWarning: String? = null

                for (uri in pending) {
                    DocumentExtractor.extract(app, uri).fold(
                        onSuccess = { doc ->
                            if (doc.hasUsableContent) {
                                parsedList.add(doc)
                            } else {
                                lastWarning = doc.warning ?: "「${doc.displayName}」未提取到可用内容"
                            }
                        },
                        onFailure = { err ->
                            lastWarning = "读取文档失败：${err.message ?: "未知错误"}"
                        }
                    )
                }

                var actuallyAdded: List<AttachedDocument> = emptyList()
                _captureBarState.update { state ->
                    val free = (3 - state.attachedDocs.size).coerceAtLeast(0)
                    actuallyAdded = parsedList.take(free)
                    state.copy(attachedDocs = state.attachedDocs + actuallyAdded, isParsingDocs = false)
                }
                if (lastWarning != null) {
                    emitToast(lastWarning!!)
                } else if (actuallyAdded.isNotEmpty()) {
                    val names = actuallyAdded.joinToString("、") { it.displayName }
                    emitToast("已载入文档：$names")
                }
            } finally {
                _captureBarState.update { it.copy(isParsingDocs = false) }
            }
        }
    }

    fun removeCaptureDocument(docId: String) {
        val removed = _captureBarState.value.attachedDocs.firstOrNull { it.id == docId }
        _captureBarState.update { state ->
            state.copy(attachedDocs = state.attachedDocs.filterNot { it.id == docId })
        }
        if (removed != null && removed.renderedPageUris.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                removed.renderedPageUris.forEach { uri ->
                    if (uri.scheme == "file") {
                        uri.path?.let { runCatching { File(it).delete() } }
                    }
                }
            }
        }
    }

    fun cancelActiveAiParse(silent: Boolean = false) {
        parseGenId++
        activeParseJob?.cancel()
        activeParseJob = null
        aiClient.cancelActiveParse()
        _captureBarState.update { it.copy(isAnalyzing = false) }
        if (!silent) {
            emitToast("已取消本次解析")
        }
    }

    /** 接收安卓系统分享或「用其他应用打开」（微信/企业微信/飞书/钉钉/WPS/邮件/相册直达） */
    fun handleIncomingShare(
        sharedText: String?,
        sharedImages: List<Uri>,
        sharedDocuments: List<Uri> = emptyList()
    ) {
        if (sharedText.isNullOrBlank() && sharedImages.isEmpty() && sharedDocuments.isEmpty()) return
        cancelActiveAiParse(silent = true)
        viewModelScope.launch {
            _captureBarState.value = CaptureBarUiState(
                inputText = sharedText.orEmpty().trim(),
                imageUris = sharedImages.distinct().take(6),
                isParsingDocs = sharedDocuments.isNotEmpty()
            )

            // 在外部 App 临时 URI 权限有效期内立即离线提取文档内容
            val parsedDocs = mutableListOf<AttachedDocument>()
            var lastWarning: String? = null
            for (docUri in sharedDocuments.distinct().take(3)) {
                DocumentExtractor.extract(app, docUri).fold(
                    onSuccess = { doc ->
                        if (doc.hasUsableContent) {
                            parsedDocs.add(doc)
                        } else {
                            lastWarning = doc.warning ?: "「${doc.displayName}」未提取到可用内容"
                        }
                    },
                    onFailure = { err ->
                        lastWarning = "读取分享文档失败：${err.message ?: "权限受限或格式不支持"}"
                    }
                )
            }

            _captureBarState.update {
                it.copy(attachedDocs = parsedDocs, isParsingDocs = false)
            }

            if (lastWarning != null && parsedDocs.isEmpty() && sharedText.isNullOrBlank() && sharedImages.isEmpty()) {
                emitToast(lastWarning!!)
                return@launch
            }

            val currentSettings = settingsRepo.getCurrentSettings()
            if (currentSettings.apiKey.isNotBlank()) {
                submitAiCapture()
            } else {
                emitToast("已接收分享内容，请先到设置页填入 API Key")
            }
        }
    }

    /** 触发多模态 AI 批量拆解（支持文字 + 图片 + Word/Excel/PPT/PDF/文本附件） */
    fun submitAiCapture() {
        val state = _captureBarState.value
        if (state.isAnalyzing || state.isParsingDocs) return
        if (state.inputText.isBlank() && state.imageUris.isEmpty() && state.attachedDocs.isEmpty()) {
            emitToast("请输入文字、语音、图片或文档")
            return
        }

        val myGen = ++parseGenId
        activeParseJob?.cancel()
        activeParseJob = viewModelScope.launch {
            _captureBarState.update { it.copy(isAnalyzing = true) }
            try {
                val initSettings = settingsRepo.getCurrentSettings()
                val parseBudgetMs = if (initSettings.autoFailoverEnabled && initSettings.savedAiProfiles.size > 1) {
                    68_000L
                } else {
                    52_000L
                }
                withTimeout(parseBudgetMs) {
                    val currentSettings = initSettings

                    // 合并用户图片 + PDF 文档渲染页（上限 8 张，防止超出多模态接口图片数限制），并在 IO 线程压缩防卡主线程
                    val allImageUris = (state.imageUris + state.attachedDocs.flatMap { it.renderedPageUris }).take(8)
                    val compressedImages = if (allImageUris.isEmpty()) {
                        emptyList()
                    } else {
                        withContext(Dispatchers.IO) {
                            allImageUris.mapNotNull { uri ->
                                ImageCompressor.compressUriToDataUrl(app, uri)
                            }
                        }
                    }
                    if (myGen != parseGenId) return@withTimeout

                    val documentTexts = state.attachedDocs
                        .filter { it.extractedText.isNotBlank() }
                        .map { it.displayName to it.extractedText }

                    val (briefs, snapshotMap) = taskRepo.buildTodoSnapshots(currentSettings.timezone)
                    val nowFormatted = TimeUtils.formatNowForPrompt(currentSettings.timezone)

                    val result = aiClient.parseTasksBatch(
                        settings = currentSettings,
                        nowFormatted = nowFormatted,
                        existingTodos = briefs,
                        userInput = state.inputText,
                        imageDataUrls = compressedImages,
                        documentTexts = documentTexts
                    )
                    if (myGen != parseGenId) return@withTimeout

                    result.fold(
                        onSuccess = { drafts ->
                            val failoverNotice = consumeAiFailoverAndPersistHeal()
                            val previewItems = taskRepo.prepareBatchPreviewItems(
                                drafts = drafts,
                                snapshotMap = snapshotMap,
                                forceFirstAsTopPriority = state.setAsTopPriority,
                                timezone = currentSettings.timezone,
                                quietConfig = currentSettings.quietHoursConfig
                            )
                            if (myGen != parseGenId) return@withTimeout
                            lastSnapshotMap = snapshotMap

                            // 审计铁律：仅「单条 create + 无查重警告 + 开启自动入库」直接静默入库；
                            // 凡拆出 >=2 条、或包含 update、或有查重告警，一律弹出批量预览勾选卡
                            val canAutoCommit = currentSettings.autoSaveAfterAi &&
                                previewItems.size == 1 &&
                                previewItems[0].draft.normalizedAction == "create" &&
                                previewItems[0].warningBanner == null

                            if (canAutoCommit) {
                                val commit = taskRepo.commitBatchPreview(previewItems, snapshotMap, currentSettings.timezone)
                                val first = previewItems[0].draft
                                _captureBarState.value = CaptureBarUiState()
                                if (commit.topPriorityTaskId != null) {
                                    activateTempFocus(commit.topPriorityTaskId)
                                } else if (commit.createdCount > 0) {
                                    val baseMsg = "已入库：[${first.weight}] ${first.title}"
                                    emitToast(if (failoverNotice != null) "$baseMsg（$failoverNotice）" else baseMsg)
                                }
                            } else {
                                _captureBarState.update { it.copy(isAnalyzing = false) }
                                _isBatchPreviewMinimized.value = false
                                _batchPreviewItems.value = previewItems
                                if (failoverNotice != null) {
                                    emitToast(failoverNotice)
                                }
                            }
                        },
                        onFailure = { error ->
                            if (myGen != parseGenId) return@withTimeout
                            _captureBarState.update { it.copy(isAnalyzing = false) }
                            emitToast(error.message ?: "AI 解析失败，请检查网络或 API 配置")
                        }
                    )
                }
            } catch (_: TimeoutCancellationException) {
                aiClient.cancelActiveParse()
                if (myGen == parseGenId) {
                    emitToast("AI 解析超时，请检查网络或切换更快的模型")
                }
            } catch (_: CancellationException) {
                // 用户主动取消或新分享打断，静默退出且不覆盖新请求状态
            } catch (e: Throwable) {
                if (myGen == parseGenId) {
                    emitToast(e.message ?: "AI 解析异常，请检查 API 配置后重试")
                }
            } finally {
                if (myGen == parseGenId) {
                    _captureBarState.update { it.copy(isAnalyzing = false) }
                    activeParseJob = null
                }
            }
        }
    }

    fun toggleBatchItemSelected(localKey: String) {
        _batchPreviewItems.update { list ->
            list.map {
                if (it.localKey == localKey) {
                    val nextSel = !it.selected
                    it.copy(selected = nextSel, setAsTopPriority = if (nextSel) it.setAsTopPriority else false)
                } else it
            }
        }
    }

    fun toggleBatchItemTopPriority(localKey: String) {
        _batchPreviewItems.update { list ->
            val currentlyTop = list.firstOrNull { it.localKey == localKey }?.setAsTopPriority == true
            list.map { item ->
                if (item.localKey == localKey) {
                    val next = !currentlyTop
                    item.copy(selected = if (next) true else item.selected, setAsTopPriority = next)
                } else {
                    item.copy(setAsTopPriority = false)
                }
            }
        }
    }

    fun updateBatchItemScore(localKey: String, score: Int) {
        val newWeight = TaskEntity.scoreToWeight(score)
        _batchPreviewItems.update { list ->
            list.map {
                if (it.localKey == localKey) it.copy(draft = it.draft.copy(weight = newWeight)) else it
            }
        }
    }

    fun updateBatchItemDraft(localKey: String, updated: AiTaskDraft) {
        _batchPreviewItems.update { list ->
            list.map { if (it.localKey == localKey) it.copy(draft = updated) else it }
        }
    }

    /** 误触遮罩或下拉收起时暂存结果，不丢失 AI 拆解内容 */
    fun minimizeBatchPreview() {
        if (_batchPreviewItems.value.isNotEmpty()) {
            _isBatchPreviewMinimized.value = true
            emitToast("已暂存 ${_batchPreviewItems.value.size} 条拆解结果，点击底部横条可随时恢复")
        }
    }

    /** 从底部悬浮横条恢复未入库的 AI 拆解抽屉 */
    fun restoreBatchPreview() {
        if (_batchPreviewItems.value.isNotEmpty()) {
            _isBatchPreviewMinimized.value = false
        }
    }

    /** 显式放弃本次 AI 拆解结果（支持 5 秒内一键撤销恢复预览抽屉） */
    fun dismissBatchPreview() {
        val dismissed = _batchPreviewItems.value
        _batchPreviewItems.value = emptyList()
        _isBatchPreviewMinimized.value = false
        if (dismissed.isNotEmpty()) {
            _messages.tryEmit(
                ToastBannerMessage(
                    text = "已放弃 ${dismissed.size} 条待确认拆解",
                    actionLabel = "撤销",
                    onAction = {
                        _batchPreviewItems.value = dismissed
                        _isBatchPreviewMinimized.value = false
                    }
                )
            )
        }
    }

    @Volatile
    private var latestSavedGithubToken: String? = null

    private suspend fun resolveEffectiveGithubToken(): String {
        val local = latestSavedGithubToken ?: settingsRepo.getCurrentSettings().githubToken
        return local.trim().ifBlank { com.hemon.taskbrain.BuildConfig.DEFAULT_GITHUB_TOKEN }
    }

    /** 检查 GitHub 最新 Release 版本 */
    fun checkAppUpdate() {
        if (_updateState.value.isChecking || _updateState.value.isDownloading) return
        viewModelScope.launch {
            val token = resolveEffectiveGithubToken()
            _updateState.update { it.copy(isChecking = true, statusMessage = "正在连接 GitHub 检查最新版本...") }
            AppUpdateManager.checkLatestRelease(token).fold(
                onSuccess = { info ->
                    val msg = if (info.hasUpdate) {
                        "发现新版本 ${info.tagName}，点击下方按钮即可本机升级"
                    } else {
                        "当前已是最新版本（${info.tagName}）"
                    }
                    _updateState.value = AppUpdateUiState(
                        isChecking = false,
                        info = info,
                        statusMessage = msg
                    )
                },
                onFailure = { err ->
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            statusMessage = err.message ?: "检查更新失败，请稍后重试"
                        )
                    }
                }
            )
        }
    }

    /** 保存私有仓库只读 GitHub Token */
    fun updateGithubToken(token: String) {
        val trimmed = token.trim()
        latestSavedGithubToken = trimmed
        viewModelScope.launch {
            settingsRepo.updateGithubToken(trimmed)
            emitToast(if (trimmed.isBlank()) "已清空 GitHub Token" else "GitHub Token 已保存（仅存本机）")
        }
    }

    /** 下载最新 APK 并调起系统安装器完成本机更新 */
    fun downloadAndInstallUpdate() {
        val info = _updateState.value.info ?: return
        if (_updateState.value.isDownloading) return
        viewModelScope.launch {
            val token = resolveEffectiveGithubToken()
            _updateState.update {
                it.copy(isDownloading = true, downloadProgress = 0f, statusMessage = "正在下载 ${info.tagName} 安装包...")
            }
            AppUpdateManager.downloadApk(app, info, token) { progress ->
                _updateState.update { it.copy(downloadProgress = progress) }
            }.fold(
                onSuccess = { apkFile ->
                    _updateState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            downloadedApkPath = apkFile.absolutePath,
                            statusMessage = "下载完成，已拉起安装确认（若系统安装器转圈，可点下方「标准安装器重试」或「浏览器打开 Release」）"
                        )
                    }
                    val started = runCatching { AppUpdateManager.installApk(app, apkFile) }.getOrDefault(false)
                    if (!started) {
                        emitToast("请先开启「允许安装未知应用」权限，返回后再次点击即可安装")
                    }
                },
                onFailure = { err ->
                    _updateState.update {
                        it.copy(
                            isDownloading = false,
                            statusMessage = "下载失败：${err.message ?: "请检查网络"}"
                        )
                    }
                }
            )
        }
    }

    /** 使用系统标准 ACTION_VIEW 安装器重新拉起已下载 APK */
    fun retryFallbackInstall() {
        val path = _updateState.value.downloadedApkPath ?: return
        val apkFile = java.io.File(path)
        if (!apkFile.exists()) {
            emitToast("安装包缓存已清理，请重新点击下载安装")
            _updateState.update { it.copy(downloadedApkPath = null) }
            return
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            !app.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = android.content.Intent(
                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                android.net.Uri.parse("package:${app.packageName}")
            ).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { app.startActivity(permIntent) }
            emitToast("请先开启「允许安装未知应用」权限")
            return
        }
        val ok = AppUpdateManager.launchFallbackInstaller(app, apkFile)
        if (!ok) {
            emitToast("拉起系统安装器失败，请尝试在浏览器打开 Release 下载")
        }
    }

    /** 在外部浏览器打开当前 Release 页面下载安装 */
    fun openReleaseInBrowser() {
        val info = _updateState.value.info
        val targetUrl = info?.htmlUrl?.takeIf { it.isNotBlank() }
            ?: info?.apkDownloadUrl.orEmpty()
        if (targetUrl.isBlank() || !AppUpdateManager.openReleaseInBrowser(app, targetUrl)) {
            emitToast("请先点击「检查新版本」获取 Release 链接")
        }
    }

    fun commitBatchPreview() {
        val items = _batchPreviewItems.value
        if (items.isEmpty() || isCommittingBatch) return
        isCommittingBatch = true
        viewModelScope.launch {
            try {
                val tz = settingsRepo.getCurrentSettings().timezone
                val res = taskRepo.commitBatchPreview(items, lastSnapshotMap, tz)
                _batchPreviewItems.value = emptyList()
                _isBatchPreviewMinimized.value = false
                _captureBarState.value = CaptureBarUiState()
                if (res.topPriorityTaskId != null) {
                    activateTempFocus(res.topPriorityTaskId)
                    return@launch
                }
                val msg = buildString {
                    if (res.createdCount > 0) append("新建 ${res.createdCount} 项")
                    if (res.updatedCount > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("合并更新 ${res.updatedCount} 项")
                    }
                    if (res.skippedConflictCount > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${res.skippedConflictCount} 项因已变更未覆盖")
                    }
                }.ifBlank { "未入库任何任务" }
                emitToast(msg)
            } finally {
                isCommittingBatch = false
            }
        }
    }

    // ==================== 傻瓜救场 + 全屏单步引导模式 ====================

    fun openRescueMode() {
        val currentList = tasks.value
        val initialTz = settings.value.timezone
        val localPlan = taskRepo.computeLocalRescuePlan(currentList, timezone = initialTz)
        if (localPlan.firefight == null && localPlan.warmup == null) {
            emitToast("当前没有待办任务，好好休息吧")
            return
        }

        // 0ms 本地秒开，绝不干等
        rescueAiJob?.cancel()
        _rescueState.value = RescueUiState(
            isVisible = true,
            firefight = localPlan.firefight,
            warmup = localPlan.warmup,
            aiSuggestedAlt = null,
            empathyLine = null,
            isLoadingAi = true,
            deferrableIds = localPlan.deferrableIds
        )

        // 异步 1-2s 请求 AI 温情引导语（Prompt A）
        rescueAiJob = viewModelScope.launch {
            val curSettings = settingsRepo.getCurrentSettings()
            if (curSettings.apiKey.isBlank()) {
                _rescueState.update { it.copy(isLoadingAi = false) }
                return@launch
            }
            val todos = currentList.filter { it.task.status == TaskStatus.TODO }.map { it.task }
            val nowFormatted = TimeUtils.formatNowForPrompt(curSettings.timezone)
            val aiRes = aiClient.analyzeRescue(curSettings, nowFormatted, todos)
            if (!_rescueState.value.isVisible) return@launch
            aiRes.onSuccess { advice ->
                val aiFireId = advice.firefightId?.toLongOrNull()
                val aiAlt = if (aiFireId != null) {
                    currentList.firstOrNull { it.task.id == aiFireId && it.task.status == TaskStatus.TODO }
                } else null
                val nextMorning = TimeUtils.computeNextMorning930(curSettings.timezone)
                val safeDueCutoff = nextMorning + 2 * 3_600_000L
                val todoMap = todos.associateBy { it.id }
                val aiDeferIds = advice.deferrableIds.mapNotNull { it.toLongOrNull() }
                    .distinct()
                    .filter { id ->
                        val t = todoMap[id] ?: return@filter false
                        id != localPlan.firefight?.task?.id &&
                            id != localPlan.warmup?.task?.id &&
                            !t.isPinned &&
                            t.weight < 90 &&
                            t.remindAtMillis < nextMorning &&
                            (t.dueAtMillis == null || t.dueAtMillis > safeDueCutoff)
                    }

                _rescueState.update { st ->
                    if (!st.isVisible) st
                    else st.copy(
                        empathyLine = advice.empathyLine.ifBlank { st.empathyLine },
                        aiSuggestedAlt = aiAlt,
                        deferrableIds = if (aiDeferIds.isNotEmpty()) aiDeferIds else st.deferrableIds,
                        isLoadingAi = false
                    )
                }
            }.onFailure {
                _rescueState.update { it.copy(isLoadingAi = false) }
            }
        }
    }

    fun closeRescueMode() {
        rescueAiJob?.cancel()
        rescueAiJob = null
        _rescueState.value = RescueUiState(isVisible = false)
    }

    fun swapRescueWithAiAlt(alt: TaskWithSubSteps) {
        _rescueState.update { it.copy(firefight = alt, aiSuggestedAlt = null) }
    }

    fun deferOthersInRescue(taskIds: List<Long>) {
        if (taskIds.isEmpty()) return
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            val snapshots = taskRepo.deferTasksToNextMorning(taskIds, tz)
            _rescueState.update { it.copy(deferrableIds = emptyList()) }
            if (snapshots.isNotEmpty()) {
                _messages.tryEmit(
                    ToastBannerMessage(
                        text = "已把其余 ${snapshots.size} 项低优推到明早 9:30",
                        actionLabel = "撤销",
                        onAction = {
                            viewModelScope.launch {
                                taskRepo.restoreDeferredTasks(snapshots)
                                emitToast("已恢复原提醒时间")
                            }
                        }
                    )
                )
            }
        }
    }

    fun startStepGuide(taskId: Long) {
        rescueAiJob?.cancel()
        rescueAiJob = null
        _rescueState.value = RescueUiState(isVisible = false)
        _activeGuideTaskId.value = taskId
    }

    fun exitStepGuide() {
        _activeGuideTaskId.value = null
    }

    fun completeGuideStep(taskId: Long, currentSubStep: SubStepEntity?) {
        viewModelScope.launch {
            val curSettings = settingsRepo.getCurrentSettings()
            val tz = curSettings.timezone
            if (currentSubStep != null) {
                taskRepo.markSubStepDone(currentSubStep)
                // 直接查询 Room 实时剩余未完成子步骤数，杜绝读取过时缓存提前误判整条任务完成
                val remaining = taskRepo.countPendingSubSteps(taskId)
                if (remaining == 0) {
                    val done = taskRepo.markTaskDone(taskId, tz, curSettings.customHolidays.toSet())
                    clearTempFocusIfMatching(taskId)
                    _activeGuideTaskId.value = null
                    emitDoneToast(done, tz)
                }
            } else {
                val done = taskRepo.markTaskDone(taskId, tz, curSettings.customHolidays.toSet())
                clearTempFocusIfMatching(taskId)
                _activeGuideTaskId.value = null
                emitDoneToast(done, tz)
            }
        }
    }

    fun breakDownGuideStepSmaller(taskId: Long, taskTitle: String, currentSubStep: SubStepEntity?, currentText: String) {
        if (_isBreakingDownMicroSteps.value) return
        viewModelScope.launch {
            _isBreakingDownMicroSteps.value = true
            try {
                val curSettings = settingsRepo.getCurrentSettings()
                val res = aiClient.breakDownMicroSteps(curSettings, taskTitle, currentText)
                res.fold(
                    onSuccess = { microSteps ->
                        taskRepo.insertMicroStepsBefore(taskId, currentSubStep?.id, microSteps)
                        emitToast("已拆成 ${microSteps.size} 个 30 秒微动作，先做第 1 步")
                    },
                    onFailure = { err ->
                        emitToast(err.message ?: "微拆解失败，请检查网络或 API 配置")
                    }
                )
            } finally {
                _isBreakingDownMicroSteps.value = false
            }
        }
    }

    fun suspendGuideToTomorrow(taskId: Long) {
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            taskRepo.snoozeTaskToNextMorning930(taskId, tz)
            _activeGuideTaskId.value = null
            emitToast("进度已保存，明早 09:30 继续接上")
        }
    }

    // ==================== 自定义票据卡快捷动作分发 ====================

    fun executeCardQuickAction(item: TaskWithSubSteps, action: CardQuickAction) {
        val task = item.task
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            when (action) {
                CardQuickAction.SMART_SNOOZE -> {
                    val (label, target) = TimeUtils.computeSmartSnooze(tz)
                    taskRepo.snoozeTaskToTimestamp(task.id, target)
                    emitToast("已智能顺延至 $label")
                }
                CardQuickAction.SNOOZE_15M -> {
                    taskRepo.snoozeTaskByMinutes(task.id, 15)
                    emitToast("已顺延 +15 分钟")
                }
                CardQuickAction.SNOOZE_30M -> {
                    taskRepo.snoozeTaskByMinutes(task.id, 30)
                    emitToast("已顺延 +30 分钟")
                }
                CardQuickAction.SNOOZE_1H -> {
                    taskRepo.snoozeTaskByMinutes(task.id, 60)
                    emitToast("已顺延 +1 小时")
                }
                CardQuickAction.SNOOZE_2H -> {
                    taskRepo.snoozeTaskByMinutes(task.id, 120)
                    emitToast("已顺延 +2 小时")
                }
                CardQuickAction.TONIGHT_20 -> {
                    taskRepo.snoozeTaskToTimestamp(task.id, TimeUtils.computeTonight20(tz))
                    emitToast("已顺延至今晚 20:00")
                }
                CardQuickAction.TOMORROW_930 -> {
                    taskRepo.snoozeTaskToNextMorning930(task.id, tz)
                    emitToast("已顺延至明早 09:30")
                }
                CardQuickAction.WEEKEND -> {
                    taskRepo.snoozeTaskToTimestamp(task.id, TimeUtils.computeWeekend10(tz))
                    emitToast("已顺延至本周末 10:00")
                }
                CardQuickAction.HARD_URGE_10M -> {
                    taskRepo.hardUrgeIn10Min(task.id)
                    emitToast("已开启 10 分钟后强闹钟催办（权重 95）")
                }
                CardQuickAction.AI_MICRO_STEP -> {
                    startStepGuide(task.id)
                }
                CardQuickAction.PIN_TODAY -> {
                    val pinned = taskRepo.togglePinTask(task.id)
                    emitToast(if (pinned) "已置顶锁定在列表顶部" else "已取消置顶")
                }
                CardQuickAction.COPY_CONTENT -> {
                    val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val text = buildString {
                        append(task.title)
                        if (task.nextAction.isNotBlank()) append("\n▶ ${task.nextAction}")
                        if (task.notes.isNotBlank()) append("\n${task.notes}")
                    }
                    cm.setPrimaryClip(ClipData.newPlainText("叮咚记", text))
                    emitToast("已复制到剪贴板")
                }
                CardQuickAction.PICK_TIME -> {
                    _pickTimeTargetTask.value = item
                }
            }
        }
    }

    fun dismissPickTimeDialog() {
        _pickTimeTargetTask.value = null
    }

    fun applyPickedTime(taskId: Long, remindTimeText: String) {
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            val millis = TimeUtils.parseDateTimeMillis(remindTimeText, tz)
            if (millis == null) {
                emitToast("时间格式无效，请使用 YYYY-MM-DD HH:mm")
                return@launch
            }
            taskRepo.snoozeTaskToTimestamp(taskId, millis)
            _pickTimeTargetTask.value = null
            emitToast("已改期至 ${TimeUtils.formatFriendly(millis, tz)}")
        }
    }

    // ==================== 当前第一要务（临时专心置顶 + 短时复催 + 短时静默护航） ====================

    fun activateTempFocus(taskId: Long, minutes: Int? = null) {
        viewModelScope.launch {
            val curSettings = settingsRepo.getCurrentSettings()
            val durationMin = (minutes ?: curSettings.tempFocusDefaultMinutes).coerceIn(5, 120)
            val untilMillis = System.currentTimeMillis() + durationMin * 60_000L
            val allTodosBefore = taskRepo.getAllTodoTasks()
            val targetTask = allTodosBefore.firstOrNull { it.id == taskId }
            settingsRepo.setTempFocus(taskId, untilMillis)
            val updatedSettings = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(allTodosBefore, updatedSettings)
            _topSection.value = TopSection.LIST
            _selectedTab.value = FocusTab.TODAY_AND_OVERDUE
            val title = targetTask?.title.orEmpty()
            val label = if (title.isNotBlank()) "「$title」" else "该任务"
            emitToast("此刻 $label · ${durationMin}m 后提醒")
        }
    }

    fun clearTempFocus(showToast: Boolean = true) {
        viewModelScope.launch {
            settingsRepo.clearTempFocus()
            app.reminderScheduler.cancelTempFocus()
            val cleared = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), cleared)
            if (showToast) emitToast("已恢复全部提醒")
        }
    }

    fun updateTempFocusDefaultMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepo.updateTempFocusDefaultMinutes(minutes)
            emitToast("此刻专注已设为 $minutes 分钟")
        }
    }

    private suspend fun clearTempFocusIfMatching(taskId: Long) {
        val cur = settingsRepo.getCurrentSettings()
        if (cur.tempFocusTaskId == taskId) {
            settingsRepo.clearTempFocus()
            app.reminderScheduler.cancelTempFocus()
            val cleared = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), cleared)
        }
    }

    private suspend fun clearTempFocusIfMatchingAny(taskIds: Collection<Long>) {
        if (taskIds.isEmpty()) return
        val cur = settingsRepo.getCurrentSettings()
        val activeId = cur.tempFocusTaskId ?: return
        if (activeId in taskIds) {
            settingsRepo.clearTempFocus()
            app.reminderScheduler.cancelTempFocus()
            val cleared = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), cleared)
        }
    }

    // ==================== 常规任务增删改查 ====================

    fun createManualTask(
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindTimeText: String,
        dueTimeText: String,
        tagsText: String = "",
        recurrenceRule: String = RecurrenceRule.NONE,
        setAsTopPriority: Boolean = false
    ) {
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            val now = System.currentTimeMillis()
            val remindMillis = TimeUtils.parseDateTimeMillis(remindTimeText, tz) ?: (now + 60 * 60_000L)
            val dueMillis = TimeUtils.parseDateTimeMillis(dueTimeText, tz)
            val tags = tagsText.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }
            val newId = taskRepo.createManualTask(
                title = title,
                nextAction = nextAction,
                notes = notes,
                weight = weight,
                remindAtMillis = remindMillis,
                dueAtMillis = dueMillis,
                timezone = tz,
                tags = tags,
                recurrenceRule = recurrenceRule
            )
            if (setAsTopPriority) {
                activateTempFocus(newId)
            } else {
                emitToast("已创建备忘：$title")
            }
        }
    }

    private suspend fun persistTaskDetailsSync(
        taskId: Long,
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindTimeText: String,
        dueTimeText: String,
        tagsText: String,
        recurrenceRule: String,
        draftSubSteps: List<Pair<String, Boolean>>?,
        silent: Boolean
    ): Boolean {
        val tz = settingsRepo.getCurrentSettings().timezone
        val remindMillis = TimeUtils.parseDateTimeMillis(remindTimeText, tz)
        if (remindMillis == null) {
            if (!silent) emitToast("提醒时间格式无效，请使用 YYYY-MM-DD HH:mm")
            return false
        }
        val dueMillis = if (dueTimeText.isBlank()) null else {
            TimeUtils.parseDateTimeMillis(dueTimeText, tz) ?: run {
                if (!silent) emitToast("硬截止时间格式无效，请使用 YYYY-MM-DD HH:mm 或留空")
                return false
            }
        }
        val tags = tagsText.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }
        taskRepo.updateTaskDetails(
            taskId = taskId,
            title = title,
            nextAction = nextAction,
            notes = notes,
            weight = weight,
            remindAtMillis = remindMillis,
            dueAtMillis = dueMillis,
            tags = tags,
            recurrenceRule = recurrenceRule,
            timezone = tz
        )
        if (draftSubSteps != null) {
            taskRepo.replaceSubStepsForTask(taskId, draftSubSteps)
        }
        return true
    }

    fun updateTaskDetails(
        taskId: Long,
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindTimeText: String,
        dueTimeText: String,
        tagsText: String,
        recurrenceRule: String,
        draftSubSteps: List<Pair<String, Boolean>>? = null,
        silent: Boolean = false
    ) {
        viewModelScope.launch {
            val saved = persistTaskDetailsSync(
                taskId = taskId,
                title = title,
                nextAction = nextAction,
                notes = notes,
                weight = weight,
                remindTimeText = remindTimeText,
                dueTimeText = dueTimeText,
                tagsText = tagsText,
                recurrenceRule = recurrenceRule,
                draftSubSteps = draftSubSteps,
                silent = silent
            )
            if (saved && !silent) {
                emitToast("已保存并同步闹钟")
            }
        }
    }

    /** 详情页串行「先落盘文本修改 → 再标完成」，杜绝双协程并发写库回滚状态或重排闹钟 */
    fun saveTaskDetailsAndMarkDone(
        taskId: Long,
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindTimeText: String,
        dueTimeText: String,
        tagsText: String,
        recurrenceRule: String,
        draftSubSteps: List<Pair<String, Boolean>>?
    ) {
        viewModelScope.launch {
            persistTaskDetailsSync(
                taskId = taskId,
                title = title,
                nextAction = nextAction,
                notes = notes,
                weight = weight,
                remindTimeText = remindTimeText,
                dueTimeText = dueTimeText,
                tagsText = tagsText,
                recurrenceRule = recurrenceRule,
                draftSubSteps = draftSubSteps,
                silent = true
            )
            val cur = settingsRepo.getCurrentSettings()
            val res = taskRepo.markTaskDone(taskId, cur.timezone, cur.customHolidays.toSet())
            clearTempFocusIfMatching(taskId)
            if (res.wasUpdated) {
                emitDoneToast(res, cur.timezone)
            }
        }
    }

    /** 详情页串行「先落盘文本修改 → 再精简归档」，杜绝双协程并发覆盖归档态 */
    fun saveTaskDetailsAndArchive(
        taskId: Long,
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindTimeText: String,
        dueTimeText: String,
        tagsText: String,
        recurrenceRule: String,
        draftSubSteps: List<Pair<String, Boolean>>?
    ) {
        viewModelScope.launch {
            persistTaskDetailsSync(
                taskId = taskId,
                title = title,
                nextAction = nextAction,
                notes = notes,
                weight = weight,
                remindTimeText = remindTimeText,
                dueTimeText = dueTimeText,
                tagsText = tagsText,
                recurrenceRule = recurrenceRule,
                draftSubSteps = draftSubSteps,
                silent = true
            )
            taskRepo.archiveTask(taskId)
            clearTempFocusIfMatching(taskId)
            emitToast("已精简归档至档案库")
        }
    }

    /** 详情页标题变更后的 AI 智能重排（仅返回草稿，绝不直接落库，绝不篡改时间/周期/权重/标签） */
    suspend fun replanTaskDraft(
        oldTitle: String,
        newTitle: String,
        oldNextAction: String,
        oldNotes: String,
        completedSteps: List<String>,
        pendingSteps: List<String>
    ): Result<com.hemon.taskbrain.ai.AiClient.ReplanDraftResult> {
        val currentSettings = settingsRepo.getCurrentSettings()
        return aiClient.replanTaskContent(
            settings = currentSettings,
            oldTitle = oldTitle,
            newTitle = newTitle,
            oldNextAction = oldNextAction,
            oldNotes = oldNotes,
            completedSteps = completedSteps,
            pendingSteps = pendingSteps
        )
    }

    /** 两段长按拖拽排序完成后的自动重算（遵循 B 规则：显式时间绝不覆盖） */
    fun reorderTaskByNeighbors(taskId: Long, aboveId: Long?, belowId: Long?) {
        viewModelScope.launch {
            val all = tasks.value.map { it.task }
            val above = aboveId?.let { id -> all.firstOrNull { it.id == id } }
            val below = belowId?.let { id -> all.firstOrNull { it.id == id } }
            val curSettings = settingsRepo.getCurrentSettings()
            val preservedExplicit = taskRepo.reorderTaskWithAutoRecalc(
                taskId = taskId,
                aboveTask = above,
                belowTask = below,
                timezone = curSettings.timezone,
                quietConfig = curSettings.quietHoursConfig
            )
            emitToast(
                if (preservedExplicit) "已调整顺序并重算权重（保留原定时间）"
                else "已调整顺序，同步重算权重与建议提醒时间"
            )
        }
    }

    /** 主动取消正在进行的 AI 一键重排（同步断开在途 HTTP 连接） */
    fun cancelAiReorder() {
        if (!_isAiReordering.value) return
        aiReorderJob?.cancel()
        aiReorderJob = null
        _isAiReordering.value = false
        emitToast("已取消 AI 重排")
    }

    /** 手动关闭列表顶部重排反馈胶囊与变动高亮 */
    fun dismissAiReorderFeedback() {
        aiReorderFeedbackAutoClearJob?.cancel()
        aiReorderFeedbackAutoClearJob = null
        _aiReorderFeedback.value = null
    }

    /** 一键撤销最近一次 AI 重排（从列表顶部持久胶囊触发） */
    fun undoLastAiReorder() {
        val feedback = _aiReorderFeedback.value ?: return
        dismissAiReorderFeedback()
        viewModelScope.launch {
            val latestSettings = settingsRepo.getCurrentSettings()
            val restored = taskRepo.restoreAiReorderSnapshots(feedback.snapshots, latestSettings)
            if (restored > 0) {
                emitToast("已撤销本次 AI 重排")
            }
        }
    }

    /**
     * 一键 AI 智能重排序：自动拉开权重梯度并错峰分配新提醒时间，支持随时取消、变动高亮与 1 键撤销全部还原
     */
    fun aiReorderTasks(targetTaskIds: List<Long>, scopeLabel: String) {
        if (_isAiReordering.value) return
        val curSettings = settings.value
        if (curSettings.apiKey.isBlank() || curSettings.baseUrl.isBlank()) {
            emitToast("请先在右上角「设置」中配置 AI API Key")
            return
        }

        val idOrder = targetTaskIds.distinct()
        val liveById = tasks.value
            .asSequence()
            .filter { it.task.status == TaskStatus.TODO }
            .associateBy { it.task.id }
        val allLiveCandidates = idOrder.mapNotNull { liveById[it] }
        val candidates = allLiveCandidates.take(28)
        if (candidates.isEmpty()) {
            emitToast("当前列表没有可重排的待办")
            return
        }
        if (allLiveCandidates.size > 28) {
            emitToast("当前共 ${allLiveCandidates.size} 条待办，正在优先重排前 28 条")
        }

        dismissAiReorderFeedback()
        aiReorderJob?.cancel()
        aiReorderJob = viewModelScope.launch {
            _isAiReordering.value = true
            try {
                val freshSettings = settingsRepo.getCurrentSettings()
                val now = System.currentTimeMillis()
                val indexed = candidates.mapIndexed { idx, item ->
                    "R%02d".format(Locale.US, idx + 1) to item
                }
                val refToItem = indexed.toMap()
                val quietDesc = if (freshSettings.quietHoursForNag) {
                    "工作日 ${freshSettings.quietStartLabel}–${freshSettings.quietEndLabel}，周末/节假日 ${freshSettings.weekendQuietStartLabel}–${freshSettings.weekendQuietEndLabel}"
                } else {
                    "未开启免打扰"
                }

                val aiResult = aiClient.smartReorderTasks(
                    settings = freshSettings,
                    nowMillis = now,
                    scopeLabel = scopeLabel,
                    quietHoursDesc = quietDesc,
                    indexedTasks = indexed
                )
                aiResult.onFailure { err ->
                    emitToast("AI 重排失败：${err.message ?: "请检查网络或 API 配置"}")
                    return@launch
                }

                val parsed = aiResult.getOrNull() ?: return@launch
                handleAiFailoverAndHealSideEffects()
                val seenRefs = HashSet<String>()
                val rawInputs = parsed.items.mapNotNull { item ->
                    val key = item.ref.trim().uppercase(Locale.US)
                    if (!seenRefs.add(key)) return@mapNotNull null
                    val taskItem = refToItem[key] ?: return@mapNotNull null
                    TaskWeightEngine.ReorderScoreInput(
                        item = taskItem,
                        aiWeight = item.weight.coerceIn(1, 100),
                        aiRemindTime = item.remindTime
                    )
                }

                if (rawInputs.isEmpty()) {
                    emitToast("AI 未返回可匹配的重排方案，请重试")
                    return@launch
                }

                // 本地二次安全护栏：融合详情+时间防止权重塌缩扎堆，同时防止过期、免打扰或同分钟撞车
                val afterAiNow = System.currentTimeMillis()
                val minFuture = afterAiNow + 10 * 60_000L
                val tz = freshSettings.timezone
                val quietConfig = freshSettings.quietHoursConfig
                val activeFocusId = freshSettings.tempFocusTaskId?.takeIf { freshSettings.hasActiveTempFocus(afterAiNow) }

                val calibrated = TaskWeightEngine.calibrateReorderWeights(
                    inputs = rawInputs,
                    nowMillis = afterAiNow,
                    timezone = tz
                )

                val usedTimes = mutableListOf<Long>()
                var fallbackCursor = minFuture
                if (TimeUtils.isInQuietHours(fallbackCursor, tz, quietConfig)) {
                    fallbackCursor = TimeUtils.nextQuietEndMillis(fallbackCursor, tz, quietConfig)
                }

                val patches = ArrayList<TaskRepository.AiReorderPatch>(calibrated.size)

                for (entry in calibrated) {
                    val task = entry.item.task
                    val adjustedWeight = entry.finalWeight
                    val rawRemindText = entry.aiRemindTime

                    // 1. 活跃「此刻专注」任务：保留其原提醒时间不打断专心倒计时，仅更新权重
                    if (activeFocusId != null && task.id == activeFocusId) {
                        patches.add(
                            TaskRepository.AiReorderPatch(
                                taskId = task.id,
                                newWeight = adjustedWeight,
                                newRemindAtMillis = task.remindAtMillis,
                                keepExplicitTime = task.isExplicitTime
                            )
                        )
                        continue
                    }

                    val parsedRemind = TimeUtils.parseDateTimeMillis(rawRemindText, tz)
                    val isFutureExplicit = task.isExplicitTime && task.remindAtMillis > afterAiNow + 5 * 60_000L
                    val aiKeptExplicit = isFutureExplicit &&
                        (parsedRemind == null || kotlin.math.abs(parsedRemind - task.remindAtMillis) <= 5 * 60_000L)

                    val (finalRemind, keepExplicit) = if (aiKeptExplicit) {
                        usedTimes.add(task.remindAtMillis)
                        task.remindAtMillis to true
                    } else {
                        var candidate = parsedRemind?.takeIf { it >= afterAiNow + 5 * 60_000L } ?: fallbackCursor
                        if (candidate < minFuture) candidate = minFuture
                        if (TimeUtils.isInQuietHours(candidate, tz, quietConfig)) {
                            candidate = TimeUtils.nextQuietEndMillis(candidate, tz, quietConfig)
                        }
                        // 同 10 分钟内防撞车自动错峰 +20 分钟
                        var guardLoops = 0
                        while (guardLoops < 24 && usedTimes.any { kotlin.math.abs(it - candidate) < 10 * 60_000L }) {
                            candidate += 20 * 60_000L
                            if (TimeUtils.isInQuietHours(candidate, tz, quietConfig)) {
                                candidate = TimeUtils.nextQuietEndMillis(candidate, tz, quietConfig)
                            }
                            guardLoops++
                        }
                        // 严守硬截止：若原任务有未过期硬截止，确保新提醒早于硬截止
                        val due = task.dueAtMillis
                        if (due != null && due > minFuture && candidate >= due) {
                            candidate = (due - 30 * 60_000L).coerceAtLeast(minFuture)
                        }
                        usedTimes.add(candidate)
                        fallbackCursor = maxOf(fallbackCursor, candidate) + 30 * 60_000L
                        candidate to false
                    }

                    patches.add(
                        TaskRepository.AiReorderPatch(
                            taskId = task.id,
                            newWeight = adjustedWeight,
                            newRemindAtMillis = finalRemind,
                            keepExplicitTime = keepExplicit
                        )
                    )
                }

                val undoSnapshots = taskRepo.applyAiReorderBatch(patches)
                if (undoSnapshots.isEmpty()) {
                    emitToast("当前权重与提醒时间已足够合理，无需调整")
                    return@launch
                }

                val patchById = patches.associateBy { it.taskId }
                val weightDeltas = LinkedHashMap<Long, Int>()
                val timeChangedIds = LinkedHashSet<Long>()
                for (snap in undoSnapshots) {
                    val p = patchById[snap.taskId] ?: continue
                    val delta = p.newWeight - snap.oldWeight
                    if (delta != 0) weightDeltas[snap.taskId] = delta
                    if (p.newRemindAtMillis != snap.oldRemindAtMillis) timeChangedIds.add(snap.taskId)
                }

                _aiReorderFeedback.value = AiReorderFeedbackUi(
                    count = undoSnapshots.size,
                    summary = parsed.summary,
                    weightDeltas = weightDeltas,
                    timeChangedIds = timeChangedIds,
                    snapshots = undoSnapshots
                )
                aiReorderFeedbackAutoClearJob?.cancel()
                aiReorderFeedbackAutoClearJob = viewModelScope.launch {
                    delay(15_000L)
                    _aiReorderFeedback.value = null
                }
            } finally {
                _isAiReordering.value = false
            }
        }
    }

    fun markDone(taskId: Long) {
        viewModelScope.launch {
            val cur = settingsRepo.getCurrentSettings()
            val tz = cur.timezone
            val res = taskRepo.markTaskDone(taskId, tz, cur.customHolidays.toSet())
            clearTempFocusIfMatching(taskId)
            if (res.wasUpdated) {
                emitDoneToast(res, tz)
            }
        }
    }

    fun reopenTask(taskId: Long) {
        viewModelScope.launch {
            val tz = settingsRepo.getCurrentSettings().timezone
            val res = taskRepo.reopenTask(taskId, tz)
            if (res.reopened) {
                emitToast(
                    if (res.keptEditedNextOccurrence) "已恢复到「今日」待办（下一期因已修改已保留）"
                    else "已恢复到「今日」待办并重排闹钟"
                )
            }
        }
    }

    fun archiveTask(taskId: Long) {
        viewModelScope.launch {
            taskRepo.archiveTask(taskId)
            clearTempFocusIfMatching(taskId)
            emitToast("已精简归档至档案库")
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            val snapshot = taskRepo.deleteTaskReturningSnapshot(taskId)
            clearTempFocusIfMatching(taskId)
            if (snapshot != null) {
                val shortTitle = snapshot.task.title.take(14)
                val suffix = if (snapshot.task.title.length > 14) "…" else ""
                _messages.tryEmit(
                    ToastBannerMessage(
                        text = "已删除「$shortTitle$suffix」",
                        actionLabel = "撤销",
                        onAction = {
                            viewModelScope.launch {
                                taskRepo.restoreTaskSnapshot(snapshot)
                                emitToast("已撤销删除")
                            }
                        }
                    )
                )
            } else {
                emitToast("已删除备忘")
            }
        }
    }

    /** 批量标记多条选中的备忘为已完成（单协程串联 + 汇总提示，支持一键撤销） */
    fun markTasksDone(taskIds: Collection<Long>) {
        val unique = taskIds.distinct()
        if (unique.isEmpty()) return
        viewModelScope.launch {
            val cur = settingsRepo.getCurrentSettings()
            val tz = cur.timezone
            val holidays = cur.customHolidays.toSet()
            val doneResults = mutableListOf<DoneResult>()
            for (id in unique) {
                val res = taskRepo.markTaskDone(id, tz, holidays)
                if (res.wasUpdated) doneResults.add(res)
            }
            clearTempFocusIfMatchingAny(unique)
            if (doneResults.isNotEmpty()) {
                _messages.tryEmit(
                    ToastBannerMessage(
                        text = "已完成 ${doneResults.size} 条备忘",
                        actionLabel = "撤销",
                        onAction = {
                            viewModelScope.launch {
                                var restored = 0
                                for (r in doneResults) {
                                    if (taskRepo.undoMarkTaskDone(r)) restored++
                                }
                                if (restored > 0) emitToast("已撤销完成 $restored 条备忘")
                            }
                        }
                    )
                )
            }
        }
    }

    /** 将多选卡片合并为一个项目卡：统一标题/提醒/标签，原卡收拢为项目步骤，支持 Snackbar 一键撤销合并 */
    fun mergeTasksIntoProject(
        orderedTaskIds: List<Long>,
        projectTitle: String,
        remindAtMillis: Long
    ) {
        if (orderedTaskIds.size < 2) return
        viewModelScope.launch {
            val result = taskRepo.mergeTasksIntoProject(
                orderedTaskIds = orderedTaskIds,
                projectTitle = projectTitle,
                remindAtMillis = remindAtMillis
            )
            if (result != null) {
                clearTempFocusIfMatchingAny(orderedTaskIds.filter { it != result.projectId })
                _messages.tryEmit(
                    ToastBannerMessage(
                        text = "已合并为项目「${result.projectTitle}」（${result.mergedCount} 合 1）",
                        actionLabel = "撤销合并",
                        onAction = {
                            viewModelScope.launch {
                                taskRepo.restoreTasksBeforeMerge(
                                    projectId = result.projectId,
                                    snapshots = result.originalSnapshots
                                )
                                emitToast("已还原为 ${result.originalSnapshots.size} 张独立卡片")
                            }
                        }
                    )
                )
            } else {
                emitToast("可合并的有效卡片不足 2 张")
            }
        }
    }

    /** 将项目卡（或含子步骤的合并卡）拆回为独立卡片，继承项目时间与标签 */
    fun splitProjectTask(taskId: Long) {
        viewModelScope.launch {
            val count = taskRepo.splitProjectIntoTasks(taskId)
            if (count > 0) {
                emitToast("已拆分为 $count 张独立卡片")
            } else {
                emitToast("项目内可拆分的独立条目不足 2 条")
            }
        }
    }

    /** 批量删除多条选中的备忘并同步取消闹钟与专注状态（支持一键撤销恢复全部快照） */
    fun deleteTasks(taskIds: Collection<Long>) {
        if (taskIds.isEmpty()) return
        viewModelScope.launch {
            val snapshots = taskRepo.deleteTasksReturningSnapshots(taskIds)
            clearTempFocusIfMatchingAny(taskIds)
            if (snapshots.isNotEmpty()) {
                _messages.tryEmit(
                    ToastBannerMessage(
                        text = "已删除 ${snapshots.size} 条备忘",
                        actionLabel = "撤销",
                        onAction = {
                            viewModelScope.launch {
                                taskRepo.restoreTaskSnapshots(snapshots)
                                emitToast("已恢复 ${snapshots.size} 条备忘")
                            }
                        }
                    )
                )
            }
        }
    }

    /** 一键将全部已完成任务精简归档至档案库 */
    fun archiveAllDoneTasks() {
        viewModelScope.launch {
            val count = taskRepo.archiveAllDoneTasks()
            emitToast(if (count > 0) "已将 $count 条已完成精简收入档案库" else "当前没有待归档的已完成备忘")
        }
    }

    /** 仅清空当前已完成列表（保留档案库） */
    fun clearDoneOnlyTasks() {
        viewModelScope.launch {
            val count = taskRepo.clearDoneOnlyTasks()
            emitToast(if (count > 0) "已清空 $count 条已完成记录" else "已完成列表已为空")
        }
    }

    /** 清空档案库中全部归档记录 */
    fun clearArchivedTasks() {
        viewModelScope.launch {
            val count = taskRepo.clearArchivedTasks()
            emitToast(if (count > 0) "已清空档案库中 $count 条记录" else "档案库已为空")
        }
    }

    fun archiveOverdueLowPriority() {
        viewModelScope.launch {
            val count = taskRepo.archiveOverdueLowPriority()
            emitToast(if (count > 0) "已一键归档 $count 条过期低优备忘" else "当前没有已过期的低优备忘")
        }
    }

    fun toggleSubStep(step: SubStepEntity) {
        viewModelScope.launch { taskRepo.toggleSubStep(step) }
    }

    // ==================== 设置、主题、卡片自定义与 SAF 备份 ====================

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun updateCardSlot(slotIndex: Int, action: CardQuickAction) {
        viewModelScope.launch { settingsRepo.updateCardSlot(slotIndex, action) }
    }

    fun updatePinnedCaptureTools(tools: List<CaptureBarTool>) {
        viewModelScope.launch { settingsRepo.setPinnedCaptureTools(tools) }
    }

    fun setTodayLeftSwipeAction(action: TodayLeftSwipeAction) {
        viewModelScope.launch {
            settingsRepo.setTodayLeftSwipeAction(action)
            emitToast("今日左滑已设为：${action.label}")
        }
    }

    fun setLeftSwipeWheelEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setLeftSwipeWheelEnabled(enabled)
            emitToast(if (enabled) "已开启左滑 Q 弹扇形轮盘" else "已切换为单一左滑动作")
        }
    }

    fun updateLeftSwipeWheelSlot(slotIndex: Int, action: TodayLeftSwipeAction) {
        viewModelScope.launch {
            settingsRepo.updateLeftSwipeWheelSlot(slotIndex, action)
            val slotName = when (slotIndex) {
                0 -> "上弧"
                1 -> "正左"
                else -> "下弧"
            }
            emitToast("左滑轮盘「$slotName」已设为：${action.label}")
        }
    }

    /** 今日/全部列表任务卡左滑自定义快捷动作执行 */
    fun executeTodayLeftSwipe(item: TaskWithSubSteps, action: TodayLeftSwipeAction) {
        when (action) {
            TodayLeftSwipeAction.TODAY_NOW -> {
                viewModelScope.launch {
                    val tz = settingsRepo.getCurrentSettings().timezone
                    val targetToday = TimeUtils.computePullToTodayMillis(item.task.remindAtMillis, tz)
                    taskRepo.snoozeTaskToTimestamp(item.task.id, targetToday)
                    val friendly = TimeUtils.formatFriendly(targetToday, tz)
                    emitToast("已排到$friendly")
                }
            }
            TodayLeftSwipeAction.TOMORROW_930 -> {
                viewModelScope.launch {
                    val tz = settingsRepo.getCurrentSettings().timezone
                    val tomorrow930 = TimeUtils.computeTomorrow930(tz)
                    taskRepo.snoozeTaskToTimestamp(item.task.id, tomorrow930)
                    emitToast("已排到明天 09:30")
                }
            }
            TodayLeftSwipeAction.SMART_SNOOZE -> executeCardQuickAction(item, CardQuickAction.SMART_SNOOZE)
            TodayLeftSwipeAction.SNOOZE_1H -> executeCardQuickAction(item, CardQuickAction.SNOOZE_1H)
            TodayLeftSwipeAction.SNOOZE_2H -> executeCardQuickAction(item, CardQuickAction.SNOOZE_2H)
            TodayLeftSwipeAction.TONIGHT_20 -> executeCardQuickAction(item, CardQuickAction.TONIGHT_20)
            TodayLeftSwipeAction.WEEKEND -> executeCardQuickAction(item, CardQuickAction.WEEKEND)
            TodayLeftSwipeAction.TEMP_FOCUS -> activateTempFocus(item.task.id, null)
            TodayLeftSwipeAction.PIN_TODAY -> executeCardQuickAction(item, CardQuickAction.PIN_TODAY)
            TodayLeftSwipeAction.ARCHIVE -> archiveTask(item.task.id)
            TodayLeftSwipeAction.DELETE -> deleteTask(item.task.id)
            TodayLeftSwipeAction.DISABLED -> Unit
        }
    }

    fun saveAiProfile(
        name: String,
        providerId: String,
        baseUrl: String,
        model: String,
        apiKey: String,
        disableThinking: Boolean,
        overwriteProfileId: String? = null,
        activateAfterSave: Boolean = true
    ) {
        viewModelScope.launch {
            val saved = settingsRepo.saveAiProfile(
                name = name,
                providerId = providerId,
                baseUrl = baseUrl,
                model = model,
                apiKey = apiKey,
                disableThinking = disableThinking,
                overwriteProfileId = overwriteProfileId,
                activateAfterSave = activateAfterSave
            )
            _apiPingResult.value = null
            _balanceStatusMessage.value = null
            _modelProbeMessage.value = null
            _showLowBalanceDialog.value = false
            val toastText = when {
                !activateAfterSave && overwriteProfileId == null -> "已添加备用方案：${saved.name}"
                !activateAfterSave -> "已更新备用方案：${saved.name}"
                overwriteProfileId != null -> "已保存：${saved.name}"
                else -> "已保存新方案：${saved.name}"
            }
            emitToast(toastText)
            if (activateAfterSave && saved.apiKey.isNotBlank() && saved.baseUrl.isNotBlank()) {
                checkApiBalance(manual = false)
            }
        }
    }

    fun selectAiProfile(profileId: String) {
        viewModelScope.launch {
            settingsRepo.selectAiProfile(profileId)
            _apiPingResult.value = null
            _balanceStatusMessage.value = null
            _modelProbeMessage.value = null
            _showLowBalanceDialog.value = false
        }
    }

    fun deleteAiProfile(profileId: String) {
        viewModelScope.launch {
            val removed = settingsRepo.deleteAiProfile(profileId)
            _apiPingResult.value = null
            _balanceStatusMessage.value = null
            _modelProbeMessage.value = null
            _showLowBalanceDialog.value = false
            if (removed != null) {
                _messages.tryEmit(
                    ToastBannerMessage(
                        text = "已删除方案「${removed.name}」",
                        actionLabel = "撤销",
                        onAction = {
                            viewModelScope.launch {
                                settingsRepo.restoreAiProfile(removed)
                                emitToast("已恢复方案「${removed.name}」")
                            }
                        }
                    )
                )
            }
        }
    }

    fun setDisableThinking(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDisableThinking(enabled) }
    }

    fun setAutoFailoverEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoFailoverEnabled(enabled) }
    }

    fun moveAiProfileOrder(profileId: String, delta: Int) {
        viewModelScope.launch { settingsRepo.moveAiProfileOrder(profileId, delta) }
    }

    fun setAiBackupOrder(orderedIds: List<String>) {
        viewModelScope.launch { settingsRepo.setAiBackupOrder(orderedIds) }
    }

    /** 消费本次容灾/404模型自愈事件：自动把自愈后的新模型落盘，并返回可选的轻提示文本 */
    private suspend fun consumeAiFailoverAndPersistHeal(): String? {
        aiClient.consumeLastHealedModel()?.let { ev ->
            settingsRepo.persistHealedModel(ev.baseUrl, ev.oldModel, ev.newModel)
        }
        return aiClient.consumeLastFailoverNotice()
    }

    private fun handleAiFailoverAndHealSideEffects() {
        viewModelScope.launch {
            consumeAiFailoverAndPersistHeal()?.let { emitToast(it) }
        }
    }

    /** 并发一键体检所有已保存的 AI 方案（测连通性、延迟并同步 404 自愈模型），让小白一眼看出哪条活、哪条崩 */
    fun checkAllAiProfilesHealth() {
        if (_isCheckingAllProfiles.value) return
        viewModelScope.launch {
            val cur = settingsRepo.getCurrentSettings()
            val profiles = cur.savedAiProfiles
            if (profiles.isEmpty()) {
                emitToast("请先保存至少 1 套 AI 方案")
                return@launch
            }
            _isCheckingAllProfiles.value = true
            try {
                val results = coroutineScope {
                    profiles.map { p ->
                        async {
                            val t0 = System.currentTimeMillis()
                            val probeSettings = cur.copy(
                                providerId = p.providerId,
                                baseUrl = p.baseUrl,
                                model = p.model,
                                apiKey = p.apiKey,
                                disableThinking = p.disableThinking
                            )
                            val ping = aiClient.testConnection(probeSettings)
                            val elapsed = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                            aiClient.consumeLastHealedModel()?.let { ev ->
                                settingsRepo.persistHealedModel(ev.baseUrl, ev.oldModel, ev.newModel)
                            }
                            val bal = if (ping.success) {
                                aiClient.fetchApiBalance(probeSettings).takeIf { it.supported }?.balance
                            } else null
                            p.id to AiProfileHealthUi(
                                ok = ping.success,
                                latencyMs = elapsed,
                                message = ping.message,
                                balance = bal
                            )
                        }
                    }.awaitAll().toMap()
                }
                _profileHealthMap.value = results
                val okCount = results.values.count { it.ok }
                val failCount = results.size - okCount
                emitToast(
                    if (failCount == 0) "体检完成：全部 $okCount 套通道畅通"
                    else "体检完成：$okCount 套畅通，$failCount 套异常（已标红）"
                )
            } finally {
                _isCheckingAllProfiles.value = false
            }
        }
    }

    fun setAllowThinkingForReorder(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAllowThinkingForReorder(enabled) }
    }

    fun setAutoSaveAfterAi(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoSaveAfterAi(enabled) }
    }

    fun updateTimezone(timezone: String) {
        viewModelScope.launch {
            settingsRepo.updateTimezone(timezone)
            val updated = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), updated)
            val label = TimeUtils.formatTimezoneChinese(updated.timezone, includeOffset = true, includeAutoPrefix = true)
            emitToast("时区已切换：$label")
        }
    }

    /** 监听系统时区变更（旅行/跨时区自动切换），触发界面与闹钟同步刷新 */
    fun refreshSystemTimezone() {
        val current = ZoneId.systemDefault().id
        if (current != _systemTimezoneId.value) {
            _systemTimezoneId.value = current
            if (TimeUtils.isFollowSystemTimezone(settings.value.timezone)) {
                ensureAlarmsHealthy(force = true)
            }
        }
    }

    private var lastAlarmHealMillis: Long = 0L

    /** 前台恢复时防断催自愈（2 分钟节流），修补被 MagicOS 后台清理或覆盖安装后丢失的逾期复催闹钟 */
    fun ensureAlarmsHealthy(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastAlarmHealMillis < 120_000L) return
        lastAlarmHealMillis = now
        viewModelScope.launch {
            val currentSettings = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), currentSettings)
        }
    }

    fun updateNagInterval(minutes: Int) {
        val safe = minutes.coerceIn(1, 720)
        viewModelScope.launch {
            settingsRepo.updateNagIntervalMinutes(safe)
            val updated = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), updated)
            emitToast("重复提醒间隔已设为 $safe 分钟")
        }
    }

    fun setQuietHoursForNag(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setQuietHoursForNag(enabled)
            val updated = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), updated)
        }
    }

    /** 更新工作日夜间免打扰时段并同步重算闹钟 */
    fun updateQuietHoursWindow(startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            settingsRepo.updateQuietHoursWindow(startMinutes, endMinutes)
            val updated = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), updated)
            emitToast("工作日免打扰已更新为 ${updated.quietStartLabel}–${updated.quietEndLabel}")
        }
    }

    /** 更新周末/节假日夜间免打扰时段并同步重算闹钟 */
    fun updateWeekendQuietHoursWindow(startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            settingsRepo.updateWeekendQuietHoursWindow(startMinutes, endMinutes)
            val updated = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), updated)
            emitToast("周末/节假日免打扰已更新为 ${updated.weekendQuietStartLabel}–${updated.weekendQuietEndLabel}")
        }
    }

    /** 手动添加自定义节假日（自动按周末免打扰时段处理） */
    fun addCustomHoliday(isoDate: String) {
        viewModelScope.launch {
            settingsRepo.addCustomHoliday(isoDate)
            val updated = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), updated)
            emitToast("已添加节假日 $isoDate（按周末免打扰生效）")
        }
    }

    /** 移除自定义节假日 */
    fun removeCustomHoliday(isoDate: String) {
        viewModelScope.launch {
            settingsRepo.removeCustomHoliday(isoDate)
            val updated = settingsRepo.getCurrentSettings()
            app.reminderScheduler.rescheduleAllTodo(taskRepo.getAllTodoTasks(), updated)
            emitToast("已移除节假日 $isoDate")
        }
    }

    /** 预约 5 秒后后台测试闹钟（验证锁屏/切桌面后系统级闹钟穿透能力） */
    fun scheduleTestBackgroundReminder() {
        app.reminderScheduler.scheduleTestReminderIn5Seconds()
        emitToast("已预约 5 秒后提醒，可立即切回桌面或锁屏测试")
    }

    fun testApiConnection(baseUrl: String, model: String, apiKey: String) {
        if (_isTestingApi.value) return
        viewModelScope.launch {
            _isTestingApi.value = true
            _apiPingResult.value = null
            try {
                val current = settingsRepo.getCurrentSettings()
                val probeSettings = current.copy(
                    baseUrl = baseUrl.trim(),
                    model = model.trim(),
                    apiKey = apiKey.trim()
                )
                val t0 = System.currentTimeMillis()
                val ping = aiClient.testConnection(probeSettings)
                val elapsed = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                _apiPingResult.value = ping
                current.activeAiProfileId?.let { activeId ->
                    if (probeSettings.baseUrl == current.baseUrl && probeSettings.apiKey == current.apiKey) {
                        _profileHealthMap.update { it + (activeId to AiProfileHealthUi(ping.success, elapsed, ping.message)) }
                    }
                }
                aiClient.consumeLastHealedModel()?.let { ev ->
                    settingsRepo.persistHealedModel(ev.baseUrl, ev.oldModel, ev.newModel)
                }
                // 仅当测试的是当前已落盘配置时顺便刷新余额与可用模型，避免测试草稿污染当前方案
                if (ping.success &&
                    probeSettings.baseUrl == current.baseUrl &&
                    probeSettings.apiKey == current.apiKey
                ) {
                    checkApiBalance(manual = false)
                    probeOfficialModels(manual = false)
                }
            } finally {
                _isTestingApi.value = false
            }
        }
    }

    /** 启动后自动检查：余额低提醒 + 按频率或「新版本发布首次启动」顺便探测官网模型动态（单会话仅触发一次） */
    fun runStartupAiChecks() {
        if (startupAiChecksStarted) return
        startupAiChecksStarted = true
        viewModelScope.launch {
            val cur = settingsRepo.getCurrentSettings()
            if (cur.apiKey.isBlank() || cur.baseUrl.isBlank()) return@launch
            checkApiBalance(manual = false)

            val now = System.currentTimeMillis()
            val versionChanged = cur.lastModelProbeVersionCode != com.hemon.taskbrain.BuildConfig.VERSION_CODE
            val intervalMs = cur.modelProbeIntervalHours * 3_600_000L
            val intervalElapsed = cur.modelProbeIntervalHours > 0 && (now - cur.lastModelProbeAtMillis >= intervalMs)
            if (versionChanged || intervalElapsed) {
                probeOfficialModels(manual = false)
            }
        }
    }

    /** 查询 API 余额并刷新低余额弹窗状态 */
    fun checkApiBalance(manual: Boolean = false) {
        if (_isCheckingBalance.value) return
        viewModelScope.launch {
            _isCheckingBalance.value = true
            try {
                val cur = settingsRepo.getCurrentSettings()
                val res = aiClient.fetchApiBalance(cur)
                _balanceStatusMessage.value = res.message
                if (res.supported && res.balance != null) {
                    settingsRepo.saveBalanceSnapshot(res.balance, res.currency)
                    val updated = settingsRepo.getCurrentSettings()
                    if (updated.shouldShowLowBalanceAlert()) {
                        _showLowBalanceDialog.value = true
                    }
                    if (manual) emitToast(res.message)
                } else if (manual) {
                    emitToast(res.message)
                }
            } finally {
                _isCheckingBalance.value = false
            }
        }
    }

    fun clearDraftFetchedModels() {
        draftModelProbeJob?.cancel()
        draftModelProbeJob = null
        _isBatchProbingDraftModels.value = false
        _draftFetchedModels.value = emptyList()
        _modelProbeMessage.value = null
    }

    /** 拉取当前草稿或已保存配置对应的可用模型列表（OpenAI 兼容 GET /models），若主 API 可用则自动用主 AI 解读未知模型并永久缓存 */
    fun probeOfficialModels(
        manual: Boolean = false,
        draftBaseUrl: String? = null,
        draftApiKey: String? = null,
        draftProviderId: String? = null
    ) {
        if (_isProbingModels.value) return
        viewModelScope.launch {
            _isProbingModels.value = true
            try {
                val cur = settingsRepo.getCurrentSettings()
                val targetBaseUrl = (draftBaseUrl ?: cur.baseUrl).trim()
                val targetApiKey = (draftApiKey ?: cur.apiKey).trim()
                val targetProviderId = draftProviderId ?: cur.providerId
                if (targetBaseUrl.isBlank()) {
                    val msg = "请先填写 Base URL"
                    _modelProbeMessage.value = msg
                    if (manual) emitToast(msg)
                    return@launch
                }
                if (targetApiKey.isBlank()) {
                    val msg = "请先填写 API Key 再拉取可用模型"
                    _modelProbeMessage.value = msg
                    if (manual) emitToast(msg)
                    return@launch
                }
                val probeSettings = cur.copy(baseUrl = targetBaseUrl, apiKey = targetApiKey)
                val isSameAsSaved = targetBaseUrl == cur.baseUrl.trim() && targetApiKey == cur.apiKey.trim()
                val knownSet = (cur.providerPreset.suggestedModels + cur.discoveredModels).toSet()
                aiClient.probeAvailableModels(probeSettings).fold(
                    onSuccess = { models ->
                        _draftFetchedModels.value = models
                        val newOnes = if (isSameAsSaved) models.filter { it !in knownSet } else emptyList()
                        if (isSameAsSaved) {
                            settingsRepo.saveModelProbeResult(
                                discovered = models,
                                newModels = newOnes,
                                probedAtMillis = System.currentTimeMillis(),
                                versionCode = com.hemon.taskbrain.BuildConfig.VERSION_CODE
                            )
                        }
                        val hasMainApi = cur.apiKey.isNotBlank() && cur.baseUrl.isNotBlank() && cur.model.isNotBlank()
                        val uncachedTargets = if (hasMainApi) {
                            models.filter { id ->
                                val key = id.trim().lowercase(Locale.US)
                                if (key in cur.cachedModelInsights) {
                                    false
                                } else {
                                    // 拉取其他服务商模型或本地未收录的冷门模型时，自动交由可用主 API 解读并缓存
                                    !isSameAsSaved || describeAiModel(id, targetProviderId).isFallback
                                }
                            }
                        } else emptyList()

                        val msg = when {
                            models.isEmpty() -> "接口未返回可用模型，请手动输入模型名称"
                            manual -> "已拉取 ${models.size} 个对话模型，正在并发实测前排候选连通性…"
                            newOnes.isNotEmpty() -> "探测到 ${models.size} 个模型，发现 ${newOnes.size} 个新模型"
                            else -> "已探测官网动态（共 ${models.size} 个可用模型，暂无新增）"
                        }
                        _modelProbeMessage.value = msg
                        if (manual) emitToast(msg)

                        if (manual && models.isNotEmpty()) {
                            val presetSuggested = AiProviderPreset.fromId(targetProviderId)
                                .suggestedModels
                                .filter { s -> models.any { it.equals(s, ignoreCase = true) } }
                            val prioritizedCandidates = (presetSuggested + models).distinct()
                            probeDraftModelsConnectivity(
                                providerId = targetProviderId,
                                baseUrl = targetBaseUrl,
                                apiKey = targetApiKey,
                                modelIds = prioritizedCandidates,
                                forceRetest = false,
                                limit = 8
                            )
                        }

                        if (manual && uncachedTargets.isNotEmpty()) {
                            enrichFetchedModelsWithMainApi(
                                modelIds = uncachedTargets,
                                targetProviderId = targetProviderId,
                                forceRefresh = false
                            )
                        }
                    },
                    onFailure = { err ->
                        val msg = "拉取模型失败：${err.message ?: "请检查 API Key 或 Base URL"}"
                        _modelProbeMessage.value = msg
                        if (manual) emitToast(msg)
                    }
                )
            } finally {
                _isProbingModels.value = false
            }
        }
    }

    /**
     * 对拉取到的候选模型并发实测真实连通性（4 并发 + 账号级 401/402 自动熔断，实测结果实时刷回列表并置顶畅通模型）
     */
    fun probeDraftModelsConnectivity(
        providerId: String,
        baseUrl: String,
        apiKey: String,
        modelIds: List<String>,
        forceRetest: Boolean = false,
        limit: Int = 8
    ) {
        val cleanBase = baseUrl.trim()
        val cleanKey = apiKey.trim()
        if (cleanBase.isBlank() || cleanKey.isBlank()) {
            emitToast("请先填写 Base URL 与 API Key 再实测连通性")
            return
        }
        val cleanIds = modelIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanIds.isEmpty()) return

        val existing = _draftModelProbeMap.value
        val targets = if (forceRetest) {
            cleanIds.take(limit)
        } else {
            val untested = cleanIds.filter { id ->
                val st = existing[draftModelProbeKey(cleanBase, id)]
                st == null || st.ok == null
            }
            if (untested.isNotEmpty()) untested.take(limit) else cleanIds.take(limit)
        }
        if (targets.isEmpty()) return

        draftModelProbeJob?.cancel()
        draftModelProbeJob = viewModelScope.launch {
            _isBatchProbingDraftModels.value = true
            _draftModelProbeMap.update { cur ->
                val next = cur.toMutableMap()
                targets.forEach { id ->
                    next[draftModelProbeKey(cleanBase, id)] = DraftModelProbeUi(testing = true, shortLabel = "测速中")
                }
                next
            }
            val fatalAborted = AtomicBoolean(false)
            var fatalReason: String? = null
            var okCount = 0
            var failCount = 0
            var fastestMs = Long.MAX_VALUE
            try {
                val gate = Semaphore(4)
                coroutineScope {
                    targets.map { targetModel ->
                        async(Dispatchers.IO) {
                            if (fatalAborted.get()) {
                                _draftModelProbeMap.update { cur ->
                                    val next = cur.toMutableMap()
                                    val key = draftModelProbeKey(cleanBase, targetModel)
                                    if (next[key]?.testing == true) next.remove(key)
                                    next
                                }
                                return@async
                            }
                            gate.withPermit {
                                if (fatalAborted.get()) {
                                    _draftModelProbeMap.update { cur ->
                                        val next = cur.toMutableMap()
                                        val key = draftModelProbeKey(cleanBase, targetModel)
                                        if (next[key]?.testing == true) next.remove(key)
                                        next
                                    }
                                    return@withPermit
                                }
                                val res = aiClient.probeModelConnectivity(
                                    providerId = providerId,
                                    baseUrl = cleanBase,
                                    apiKey = cleanKey,
                                    model = targetModel,
                                    disableThinking = true
                                )
                                _draftModelProbeMap.update { cur ->
                                    cur + (draftModelProbeKey(cleanBase, targetModel) to DraftModelProbeUi(
                                        testing = false,
                                        ok = res.ok,
                                        latencyMs = res.latencyMs,
                                        shortLabel = res.shortLabel,
                                        detail = res.detail
                                    ))
                                }
                                if (res.ok) {
                                    synchronized(fatalAborted) {
                                        okCount++
                                        if (res.latencyMs < fastestMs) fastestMs = res.latencyMs
                                    }
                                } else {
                                    synchronized(fatalAborted) { failCount++ }
                                    if (res.isAccountFatal && fatalAborted.compareAndSet(false, true)) {
                                        fatalReason = "${res.shortLabel}：${res.detail}"
                                    }
                                }
                            }
                        }
                    }.awaitAll()
                }
                val summary = when {
                    fatalReason != null -> "实测已熔断（$fatalReason）"
                    okCount > 0 -> {
                        val fastStr = if (fastestMs < 1000L) "${fastestMs}ms" else "%.1fs".format(Locale.US, fastestMs / 1000.0)
                        if (failCount > 0) "已实测 ${okCount + failCount} 个：畅通 $okCount 个（最快 $fastStr），$failCount 个不可用已沉底"
                        else "已实测 $okCount 个模型全部畅通（最快 $fastStr）"
                    }
                    failCount > 0 -> "已实测 $failCount 个候选模型均不可用，可点击「实测」换测下一批或检查模型权限"
                    else -> null
                }
                if (summary != null) {
                    _modelProbeMessage.value = summary
                }
            } finally {
                // 取消或熔断时清理任何残留的 testing=true 占位态
                _draftModelProbeMap.update { cur ->
                    var changed = false
                    val next = cur.toMutableMap()
                    targets.forEach { id ->
                        val k = draftModelProbeKey(cleanBase, id)
                        if (next[k]?.testing == true) {
                            next.remove(k)
                            changed = true
                        }
                    }
                    if (changed) next else cur
                }
                _isBatchProbingDraftModels.value = false
            }
        }
    }

    /** 单独实测拉取列表中的某 1 个模型连通性 */
    fun probeSingleDraftModel(
        providerId: String,
        baseUrl: String,
        apiKey: String,
        modelId: String
    ) {
        val cleanBase = baseUrl.trim()
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim()
        if (cleanBase.isBlank() || cleanKey.isBlank() || cleanModel.isEmpty()) return
        val key = draftModelProbeKey(cleanBase, cleanModel)
        if (_draftModelProbeMap.value[key]?.testing == true) return
        viewModelScope.launch {
            _draftModelProbeMap.update { it + (key to DraftModelProbeUi(testing = true, shortLabel = "测速中")) }
            val res = aiClient.probeModelConnectivity(
                providerId = providerId,
                baseUrl = cleanBase,
                apiKey = cleanKey,
                model = cleanModel,
                disableThinking = true
            )
            _draftModelProbeMap.update {
                it + (key to DraftModelProbeUi(
                    testing = false,
                    ok = res.ok,
                    latencyMs = res.latencyMs,
                    shortLabel = res.shortLabel,
                    detail = res.detail
                ))
            }
            if (!res.ok) {
                emitToast("$cleanModel 不可用（${res.shortLabel}）")
            }
        }
    }

    /** 借助当前已保存且可用的主 API，批量解读其他 API 拉取的模型并持久化到本地 DataStore */
    fun enrichFetchedModelsWithMainApi(
        modelIds: List<String>,
        targetProviderId: String,
        forceRefresh: Boolean = false
    ) {
        if (_isEnrichingModelInsights.value) return
        viewModelScope.launch {
            val cur = settingsRepo.getCurrentSettings()
            if (cur.apiKey.isBlank() || cur.baseUrl.isBlank() || cur.model.isBlank()) {
                if (forceRefresh) emitToast("请先保存一套可用的主力 API，再用它帮您解读模型")
                return@launch
            }
            val targets = modelIds
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .filter { forceRefresh || it.lowercase(Locale.US) !in cur.cachedModelInsights }
                .take(24)
            if (targets.isEmpty()) {
                if (forceRefresh) emitToast("当前列表模型均已解读并缓存")
                return@launch
            }
            _isEnrichingModelInsights.value = true
            try {
                val providerName = AiProviderPreset.fromId(targetProviderId).displayName
                aiClient.describeModelsWithMainApi(cur, targets, providerName).fold(
                    onSuccess = { insights ->
                        if (insights.isNotEmpty()) {
                            settingsRepo.saveModelInsights(insights)
                            val doneMsg = "主 AI 已解读 ${insights.size} 个模型并永久保存到本地"
                            _modelProbeMessage.value = doneMsg
                            if (forceRefresh) emitToast(doneMsg)
                        } else if (forceRefresh) {
                            emitToast("主 AI 未返回有效模型说明，请稍后重试")
                        }
                    },
                    onFailure = { err ->
                        if (forceRefresh) {
                            emitToast("主 AI 解读失败：${err.message ?: "请检查主力 API 是否可用"}")
                        }
                    }
                )
            } finally {
                _isEnrichingModelInsights.value = false
            }
        }
    }

    fun updateLowBalanceAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.updateLowBalanceAlertEnabled(enabled)
            if (!enabled) _showLowBalanceDialog.value = false
        }
    }

    fun updateLowBalanceThreshold(threshold: Double) {
        viewModelScope.launch {
            settingsRepo.updateLowBalanceThreshold(threshold)
            emitToast("低余额提醒阈值已设为 ${"%.2f".format(Locale.US, threshold)}")
        }
    }

    fun dismissLowBalanceAlert() {
        viewModelScope.launch {
            val cur = settingsRepo.getCurrentSettings()
            settingsRepo.dismissLowBalanceAlert(cur.currentLowBalanceDismissKey)
            _showLowBalanceDialog.value = false
            emitToast("已知晓，当前阈值下不再重复弹出")
        }
    }

    fun closeLowBalanceDialogTemporarily() {
        _showLowBalanceDialog.value = false
    }

    fun updateModelProbeIntervalHours(hours: Int) {
        viewModelScope.launch {
            settingsRepo.updateModelProbeIntervalHours(hours)
            emitToast(if (hours == 0) "已关闭自动探测官网模型动态" else "模型探测频率已设为每 ${hours}h")
        }
    }

    fun applyDiscoveredModel(modelId: String) {
        viewModelScope.launch {
            val cur = settingsRepo.getCurrentSettings()
            val active = cur.savedAiProfiles.firstOrNull { it.id == cur.activeAiProfileId }
            if (active != null) {
                settingsRepo.saveAiProfile(
                    name = active.name,
                    providerId = cur.providerId,
                    baseUrl = cur.baseUrl,
                    model = modelId,
                    apiKey = cur.apiKey,
                    disableThinking = cur.disableThinking,
                    overwriteProfileId = active.id
                )
            } else {
                settingsRepo.updateApiConfig(cur.baseUrl, modelId, cur.apiKey)
            }
            settingsRepo.clearPendingNewModels()
            emitToast("已切换模型为 $modelId")
        }
    }

    fun dismissPendingNewModels() {
        viewModelScope.launch { settingsRepo.clearPendingNewModels() }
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
            }.onSuccess { emitToast("本地备份导出成功（不含 API Key）") }
                .onFailure { err -> emitToast("导出失败：${err.message}") }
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
                val curSettings = settingsRepo.getCurrentSettings()
                taskRepo.importBackupJson(rawText, curSettings)
            }.onSuccess { imported -> emitToast("成功恢复 $imported 条备忘并重建闹钟") }
                .onFailure { err -> emitToast("导入失败：${err.message}") }
        }
    }

    private fun emitDoneToast(doneResult: DoneResult, tz: String) {
        val shortTitle = doneResult.taskTitle.take(16)
        val suffix = if (doneResult.taskTitle.length > 16) "…" else ""
        val nextRemindMillis = doneResult.nextRemindMillis
        val text = if (nextRemindMillis != null) {
            "已完成「$shortTitle$suffix」· 下期 ${TimeUtils.formatFriendly(nextRemindMillis, tz)}"
        } else {
            "已完成「$shortTitle$suffix」"
        }
        if (doneResult.previousTask != null) {
            _messages.tryEmit(
                ToastBannerMessage(
                    text = text,
                    actionLabel = "撤销",
                    onAction = {
                        viewModelScope.launch {
                            if (taskRepo.undoMarkTaskDone(doneResult)) {
                                emitToast("已撤销完成")
                            }
                        }
                    }
                )
            )
        } else {
            emitToast(text)
        }
    }

    private fun emitToast(text: String) {
        _messages.tryEmit(ToastBannerMessage(text))
    }
}
