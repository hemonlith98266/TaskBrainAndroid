package com.hemon.taskbrain

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.hemon.taskbrain.data.settings.CaptureBarTool
import com.hemon.taskbrain.reminder.NotificationHelper
import com.hemon.taskbrain.ui.components.CaptureBarCustomizeContent
import com.hemon.taskbrain.ui.components.ObsidianInWindowBottomSheet
import com.hemon.taskbrain.ui.components.PermanentQuickCaptureBar
import com.hemon.taskbrain.ui.components.TaskBrainCanvas
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.rememberReduceMotion
import com.hemon.taskbrain.ui.screens.AiHubScreen
import com.hemon.taskbrain.ui.screens.BatchPreviewSheet
import com.hemon.taskbrain.ui.screens.FocusScreen
import com.hemon.taskbrain.ui.screens.FullScreenStepGuideOverlay
import com.hemon.taskbrain.ui.screens.RescueTriageOverlay
import com.hemon.taskbrain.ui.screens.SettingsScreen
import com.hemon.taskbrain.ui.screens.TaskDetailScreen
import com.hemon.taskbrain.ui.theme.LocalTaskBrainTokens
import com.hemon.taskbrain.ui.theme.TaskBrainTheme
import com.hemon.taskbrain.ui.viewmodel.TaskBrainViewModel
import com.hemon.taskbrain.util.AppUpdateManager
import com.hemon.taskbrain.util.DocumentExtractor
import com.hemon.taskbrain.util.ImageCompressor
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

private sealed interface AppRoute {
    data object Focus : AppRoute
    data class Detail(val taskId: Long) : AppRoute
    data object Settings : AppRoute
    data object AiHub : AppRoute
}

/**
 * TaskBrain V2 主入口 Activity
 * - 动态跟随浅/深双主题切换系统栏（状态栏/导航栏）图标反色
 * - 挂载清单/日历主界面、详情、设置、傻瓜救场、全屏单步引导、批量预览抽屉与 5 秒撤销 Snackbar
 */
class MainActivity : ComponentActivity() {

    companion object {
        private const val STATE_CAMERA_URI = "state_pending_camera_uri"
        private const val STATE_ROUTE_KIND = "state_route_kind"
        private const val STATE_ROUTE_TASK_ID = "state_route_task_id"
    }

    private val viewModel: TaskBrainViewModel by viewModels()

    private var pendingCameraUri: Uri? = null
    private var currentRoute by mutableStateOf<AppRoute>(AppRoute.Focus)

    /** 实时监听系统时区切换（旅行/跨时区无需重启 App，界面与闹钟自动同步） */
    private val timezoneChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_TIMEZONE_CHANGED) {
                viewModel.refreshSystemTimezone()
            }
        }
    }

    private val requestNotificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 权限结果自动反映在设置页体检灯中 */ }

    private val galleryPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addCaptureImages(uris)
        }
    }

    private val documentPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val images = mutableListOf<Uri>()
            val docs = mutableListOf<Uri>()
            uris.forEach { uri ->
                if (DocumentExtractor.isImageUri(this, uri)) images.add(uri) else docs.add(uri)
            }
            if (images.isNotEmpty()) viewModel.addCaptureImages(images)
            if (docs.isNotEmpty()) viewModel.addCaptureDocuments(docs)
        }
    }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.addCaptureImages(listOf(uri))
        } else if (uri != null) {
            runCatching { contentResolver.delete(uri, null, null) }
        }
        pendingCameraUri = null
    }

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importBackupFromUri(uri)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingCameraUri?.let { outState.putString(STATE_CAMERA_URI, it.toString()) }
        when (val r = currentRoute) {
            AppRoute.Focus -> outState.putString(STATE_ROUTE_KIND, "focus")
            AppRoute.Settings -> outState.putString(STATE_ROUTE_KIND, "settings")
            AppRoute.AiHub -> outState.putString(STATE_ROUTE_KIND, "ai_hub")
            is AppRoute.Detail -> {
                outState.putString(STATE_ROUTE_KIND, "detail")
                outState.putLong(STATE_ROUTE_TASK_ID, r.taskId)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            pendingCameraUri = savedInstanceState.getString(STATE_CAMERA_URI)?.let { Uri.parse(it) }
            currentRoute = when (savedInstanceState.getString(STATE_ROUTE_KIND)) {
                "settings" -> AppRoute.Settings
                "ai_hub" -> AppRoute.AiHub
                "detail" -> {
                    val id = savedInstanceState.getLong(STATE_ROUTE_TASK_ID, -1L)
                    if (id > 0L) AppRoute.Detail(id) else AppRoute.Focus
                }
                else -> AppRoute.Focus
            }
        }
        requestHighestSupportedRefreshRate()

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val app = application as TaskBrainApp
            if (!app.notificationHelper.hasNotificationPermission()) {
                requestNotificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (savedInstanceState == null) {
            handleIntent(intent)
        }

        setContent {
            // 根层仅订阅 themeMode，彻底隔绝打字/搜索/切 Tab 等高频状态，杜绝系统栏反复重绘
            val themeModeFlow = remember(viewModel) {
                viewModel.settings.map { it.themeMode }.distinctUntilChanged()
            }
            val themeMode by themeModeFlow.collectAsState(initial = viewModel.settings.value.themeMode)

            TaskBrainTheme(themeMode = themeMode) {
                val tokens = LocalTaskBrainTokens.current

                // 仅在深浅模式真正变化时同步系统栏反色（取代每帧重组即触发的 SideEffect）
                LaunchedEffect(tokens.isDark) {
                    val isDark = tokens.isDark
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                        }
                    )
                }

                LaunchedEffect(Unit) {
                    viewModel.runStartupAiChecks()
                }

                LaunchedEffect(Unit) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        AppUpdateManager.pendingConfirmIntent.collect { confirmIntent ->
                            if (confirmIntent != null) {
                                AppUpdateManager.consumePendingConfirmIntent()
                                runCatching {
                                    this@MainActivity.startActivity(confirmIntent)
                                }.onFailure {
                                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    runCatching { startActivity(confirmIntent) }
                                }
                            }
                        }
                    }
                }

                // 精准追踪第一要务倒计时到期，避免到期后极光一直停留在高活力态
                val tempFocusUntilFlow = remember(viewModel) {
                    viewModel.settings.map { it.tempFocusTaskId to it.tempFocusUntilMillis }.distinctUntilChanged()
                }
                val tempFocusPair by tempFocusUntilFlow.collectAsState(initial = null to 0L)
                var isTempFocusLive by remember { mutableStateOf(false) }
                LaunchedEffect(tempFocusPair) {
                    val (focusId, untilMs) = tempFocusPair
                    val remain = untilMs - System.currentTimeMillis()
                    if (focusId != null && remain > 0L) {
                        isTempFocusLive = true
                        delay(remain + 200L)
                    }
                    isTempFocusLive = false
                }

                // 全局极光活力呼吸联动：仅在布尔态切换时发射，打字期间 0 发射
                val auroraBusyFlow = remember(viewModel) {
                    combine(
                        viewModel.captureBarState.map { it.isAnalyzing || it.isParsingDocs }.distinctUntilChanged(),
                        viewModel.isBreakingDownMicroSteps,
                        viewModel.isAiReordering,
                        viewModel.rescueState.map { it.isLoadingAi }.distinctUntilChanged(),
                        viewModel.activeGuideTaskId.map { it != null }.distinctUntilChanged()
                    ) { analyzing, breaking, reordering, rescueAi, inGuide ->
                        analyzing || breaking || reordering || rescueAi || inGuide
                    }.distinctUntilChanged()
                }
                val auroraBusy by auroraBusyFlow.collectAsState(initial = false)
                val auroraHighEnergy = auroraBusy || isTempFocusLive

                val isOverlayCoveringFlow = remember(viewModel) {
                    combine(
                        viewModel.rescueState.map { it.isVisible }.distinctUntilChanged(),
                        viewModel.activeGuideTaskId.map { it != null }.distinctUntilChanged()
                    ) { rescueVisible, hasGuide -> rescueVisible || hasGuide }.distinctUntilChanged()
                }
                val isOverlayCovering by isOverlayCoveringFlow.collectAsState(initial = false)

                val reduceMotion = rememberReduceMotion()

                // 全 App 唯一单实例视频同款 AGSL 极光背景：切页/弹覆层相位永不断裂、零双倍全屏过绘
                TaskBrainCanvas(auroraHighEnergy = auroraHighEnergy) {
                    // 路由级返回拦截必须先于 AnimatedContent 注册，确保设置页/详情页/AI中心内的子抽屉 BackHandler 优先消费返回键
                    BackHandler(enabled = currentRoute != AppRoute.Focus) {
                        currentRoute = if (currentRoute == AppRoute.AiHub) AppRoute.Settings else AppRoute.Focus
                    }

                    var showCaptureToolCustomizeSheet by remember { mutableStateOf(false) }

                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = currentRoute,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = if (isOverlayCovering) 0f else 1f }
                                .drawWithContent { if (!isOverlayCovering) drawContent() },
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(TaskBrainMotion.MICRO_MS)) togetherWith
                                        fadeOut(tween(TaskBrainMotion.ROUTE_EXIT_MS))
                                } else {
                                    val isPush = (initialState == AppRoute.Focus && targetState != AppRoute.Focus) ||
                                        (initialState == AppRoute.Settings && targetState == AppRoute.AiHub)
                                    val isPop = (initialState != AppRoute.Focus && targetState == AppRoute.Focus) ||
                                        (initialState == AppRoute.AiHub && targetState == AppRoute.Settings)
                                    when {
                                        isPush -> (fadeIn(tween(TaskBrainMotion.ROUTE_ENTER_MS, easing = TaskBrainMotion.EaseOut)) +
                                            slideInHorizontally(tween(TaskBrainMotion.ROUTE_ENTER_MS, easing = TaskBrainMotion.EaseOut)) { it / 10 }) togetherWith
                                            (fadeOut(tween(TaskBrainMotion.ROUTE_EXIT_MS, easing = TaskBrainMotion.EaseOut)) +
                                                slideOutHorizontally(tween(TaskBrainMotion.ROUTE_EXIT_MS, easing = TaskBrainMotion.EaseOut)) { -it / 16 })
                                        isPop -> (fadeIn(tween(TaskBrainMotion.ROUTE_ENTER_MS, easing = TaskBrainMotion.EaseOut)) +
                                            slideInHorizontally(tween(TaskBrainMotion.ROUTE_ENTER_MS, easing = TaskBrainMotion.EaseOut)) { -it / 16 }) togetherWith
                                            (fadeOut(tween(TaskBrainMotion.ROUTE_EXIT_MS, easing = TaskBrainMotion.EaseOut)) +
                                                slideOutHorizontally(tween(TaskBrainMotion.ROUTE_EXIT_MS, easing = TaskBrainMotion.EaseOut)) { it / 10 })
                                        else -> fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut)) togetherWith
                                            fadeOut(tween(110, easing = TaskBrainMotion.EaseOut))
                                    }
                                }
                            },
                            label = "mainRouteTransition"
                        ) { route ->
                            when (route) {
                                AppRoute.Focus -> {
                                    FocusRouteHost(
                                        viewModel = viewModel,
                                        onOpenSettings = { currentRoute = AppRoute.Settings },
                                        onOpenTaskDetail = { id -> currentRoute = AppRoute.Detail(id) },
                                        onOpenCaptureToolCustomize = { showCaptureToolCustomizeSheet = true },
                                        onRequestCamera = ::launchCameraCapture,
                                        onRequestGallery = { galleryPickerLauncher.launch("image/*") },
                                        onRequestDocument = ::launchDocumentPicker
                                    )
                                }

                                is AppRoute.Detail -> {
                                    DetailRouteHost(
                                        viewModel = viewModel,
                                        taskId = route.taskId,
                                        onBack = { currentRoute = AppRoute.Focus },
                                        onStartStepGuide = { id ->
                                            currentRoute = AppRoute.Focus
                                            viewModel.startStepGuide(id)
                                        }
                                    )
                                }

                                AppRoute.Settings -> {
                                    SettingsRouteHost(
                                        viewModel = viewModel,
                                        onBack = { currentRoute = AppRoute.Focus },
                                        onOpenAiHub = { currentRoute = AppRoute.AiHub },
                                        onExportBackup = {
                                            exportBackupLauncher.launch("叮咚记_backup_${LocalDate.now()}.json")
                                        },
                                        onImportBackup = {
                                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        }
                                    )
                                }

                                AppRoute.AiHub -> {
                                    AiHubRouteHost(
                                        viewModel = viewModel,
                                        onBack = { currentRoute = AppRoute.Settings }
                                    )
                                }
                            }
                        }

                        MainOverlaysHost(
                            viewModel = viewModel,
                            currentRoute = currentRoute,
                            showCaptureToolCustomizeSheet = showCaptureToolCustomizeSheet,
                            onDismissCaptureToolCustomizeSheet = { showCaptureToolCustomizeSheet = false },
                            onNavigateToDetail = { id -> currentRoute = AppRoute.Detail(id) },
                            onNavigateToSettings = { currentRoute = AppRoute.AiHub }
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun FocusRouteHost(
        viewModel: TaskBrainViewModel,
        onOpenSettings: () -> Unit,
        onOpenTaskDetail: (Long) -> Unit,
        onOpenCaptureToolCustomize: () -> Unit,
        onRequestCamera: () -> Unit,
        onRequestGallery: () -> Unit,
        onRequestDocument: () -> Unit
    ) {
        val tasks by viewModel.tasks.collectAsState()
        val settings by viewModel.settings.collectAsState()
        val systemTimezoneId by viewModel.systemTimezoneId.collectAsState()
        val topSection by viewModel.topSection.collectAsState()
        val selectedTab by viewModel.selectedTab.collectAsState()
        val sortMode by viewModel.sortMode.collectAsState()
        val selectedTag by viewModel.selectedTag.collectAsState()
        val calendarIndex by viewModel.calendarIndex.collectAsState()
        val tagCatalog by viewModel.tagCatalog.collectAsState()
        val searchActive by viewModel.searchActive.collectAsState()
        val searchQuery by viewModel.searchQuery.collectAsState()
        val pickTimeTarget by viewModel.pickTimeTargetTask.collectAsState()
        val isAiReordering by viewModel.isAiReordering.collectAsState()
        val aiReorderFeedback by viewModel.aiReorderFeedback.collectAsState()

        FocusScreen(
            allTasks = tasks,
            settings = settings,
            systemTimezoneId = systemTimezoneId,
            topSection = topSection,
            selectedTab = selectedTab,
            sortMode = sortMode,
            selectedTag = selectedTag,
            searchActive = searchActive,
            searchQuery = searchQuery,
            pickTimeTarget = pickTimeTarget,
            isAiReordering = isAiReordering,
            onAiReorder = viewModel::aiReorderTasks,
            onCancelAiReorder = viewModel::cancelAiReorder,
            aiReorderFeedback = aiReorderFeedback,
            onUndoAiReorder = viewModel::undoLastAiReorder,
            onDismissAiReorderFeedback = viewModel::dismissAiReorderFeedback,
            onSelectTopSection = viewModel::selectTopSection,
            onSelectTab = viewModel::selectTab,
            onToggleSort = viewModel::toggleSortMode,
            onSelectTag = viewModel::setTagFilter,
            calendarIndex = calendarIndex,
            legacyTags = tagCatalog.legacyTags,
            onAddCustomTag = viewModel::addCustomTag,
            onRemoveCustomTag = { viewModel.removeCustomTag(it) },
            onUpdateTagColorConfig = viewModel::updateTagColorConfig,
            onRandomizeTagColor = viewModel::randomizeTagColor,
            onToggleHoliday = { iso ->
                if (iso in settings.customHolidays) viewModel.removeCustomHoliday(iso)
                else viewModel.addCustomHoliday(iso)
            },
            onToggleSearch = viewModel::toggleSearchActive,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onOpenSettings = onOpenSettings,
            onOpenTaskDetail = onOpenTaskDetail,
            onOpenRescueMode = viewModel::openRescueMode,
            onMarkDone = viewModel::markDone,
            onMarkTasksDone = viewModel::markTasksDone,
            onExecuteCustomAction = viewModel::executeCardQuickAction,
            onTodayLeftSwipe = viewModel::executeTodayLeftSwipe,
            onToggleSubStep = viewModel::toggleSubStep,
            onActivateTempFocus = viewModel::activateTempFocus,
            onClearTempFocus = { viewModel.clearTempFocus() },
            onReopenTask = viewModel::reopenTask,
            onDeleteTask = viewModel::deleteTask,
            onDeleteTasks = viewModel::deleteTasks,
            onArchiveAllDone = viewModel::archiveAllDoneTasks,
            onClearDoneAndArchived = viewModel::clearDoneOnlyTasks,
            onClearArchived = viewModel::clearArchivedTasks,
            onArchiveOverdueLowPriority = viewModel::archiveOverdueLowPriority,
            onCreateManualTask = viewModel::createManualTask,
            onDismissPickTime = viewModel::dismissPickTimeDialog,
            onApplyPickedTime = viewModel::applyPickedTime,
            onReorderTask = viewModel::reorderTaskByNeighbors,
            onMergeTasksIntoProject = viewModel::mergeTasksIntoProject,
            onSplitProjectTask = viewModel::splitProjectTask,
            bottomCaptureBar = {
                CaptureBarHost(
                    viewModel = viewModel,
                    defaultTempFocusMinutes = settings.tempFocusDefaultMinutes,
                    pinnedTools = settings.pinnedCaptureTools,
                    onOpenToolCustomize = onOpenCaptureToolCustomize,
                    onRequestCamera = onRequestCamera,
                    onRequestGallery = onRequestGallery,
                    onRequestDocument = onRequestDocument
                )
            }
        )
    }

    /** 独立订阅底部速记状态：打字仅重组输入条自身，首页列表与顶栏 0 重组 */
    @Composable
    private fun CaptureBarHost(
        viewModel: TaskBrainViewModel,
        defaultTempFocusMinutes: Int,
        pinnedTools: List<CaptureBarTool>,
        onOpenToolCustomize: () -> Unit,
        onRequestCamera: () -> Unit,
        onRequestGallery: () -> Unit,
        onRequestDocument: () -> Unit
    ) {
        val captureBarState by viewModel.captureBarState.collectAsState()
        PermanentQuickCaptureBar(
            inputText = captureBarState.inputText,
            imageUris = captureBarState.imageUris,
            attachedDocs = captureBarState.attachedDocs,
            isParsingDocs = captureBarState.isParsingDocs,
            isAnalyzing = captureBarState.isAnalyzing,
            isTranscribingVoice = captureBarState.isTranscribingVoice,
            setAsTopPriority = captureBarState.setAsTopPriority,
            defaultTempFocusMinutes = defaultTempFocusMinutes,
            pinnedTools = pinnedTools,
            onOpenToolCustomize = onOpenToolCustomize,
            onTextChange = viewModel::updateCaptureText,
            onToggleTopPriority = viewModel::toggleCaptureTopPriority,
            onVoiceAudioRecorded = viewModel::transcribeVoiceAudio,
            onRequestCamera = onRequestCamera,
            onRequestGallery = onRequestGallery,
            onRequestDocument = onRequestDocument,
            onRemoveImage = viewModel::removeCaptureImage,
            onRemoveDocument = viewModel::removeCaptureDocument,
            onSubmit = viewModel::submitAiCapture,
            onCancelAnalyze = { viewModel.cancelActiveAiParse() }
        )
    }

    @Composable
    private fun DetailRouteHost(
        viewModel: TaskBrainViewModel,
        taskId: Long,
        onBack: () -> Unit,
        onStartStepGuide: (Long) -> Unit
    ) {
        val timezoneFlow = remember(viewModel) {
            combine(
                viewModel.settings.map { it.timezone }.distinctUntilChanged(),
                viewModel.systemTimezoneId
            ) { tz, sysTz ->
                if (com.hemon.taskbrain.util.TimeUtils.isFollowSystemTimezone(tz)) sysTz else tz
            }.distinctUntilChanged()
        }
        val timezone by timezoneFlow.collectAsState(
            initial = com.hemon.taskbrain.util.TimeUtils.safeZoneId(viewModel.settings.value.timezone).id
        )
        val initialDetail = remember(taskId) {
            viewModel.tasks.value.firstOrNull { it.task.id == taskId }
        }
        val detailFlow = remember(taskId) { viewModel.observeTask(taskId) }
        val detailItem by detailFlow.collectAsState(initial = initialDetail)

        TaskDetailScreen(
            taskWithSubSteps = detailItem,
            timezone = timezone,
            onBack = onBack,
            onStartStepGuide = onStartStepGuide,
            onSave = { id, title, nextAction, notes, weight, remind, due, tags, recurrence, draftSteps, silent ->
                viewModel.updateTaskDetails(
                    taskId = id,
                    title = title,
                    nextAction = nextAction,
                    notes = notes,
                    weight = weight,
                    remindTimeText = remind,
                    dueTimeText = due,
                    tagsText = tags,
                    recurrenceRule = recurrence,
                    draftSubSteps = draftSteps,
                    silent = silent
                )
            },
            onReplanDraft = viewModel::replanTaskDraft,
            onSaveAndMarkDone = viewModel::saveTaskDetailsAndMarkDone,
            onReopen = viewModel::reopenTask,
            onSaveAndArchive = viewModel::saveTaskDetailsAndArchive,
            onDelete = viewModel::deleteTask
        )
    }

    @Composable
    private fun SettingsRouteHost(
        viewModel: TaskBrainViewModel,
        onBack: () -> Unit,
        onOpenAiHub: () -> Unit,
        onExportBackup: () -> Unit,
        onImportBackup: () -> Unit
    ) {
        val settings by viewModel.settings.collectAsState()
        val systemTimezoneId by viewModel.systemTimezoneId.collectAsState()
        val isTestingApi by viewModel.isTestingApi.collectAsState()
        val apiPingResult by viewModel.apiPingResult.collectAsState()
        val isCheckingAllProfiles by viewModel.isCheckingAllProfiles.collectAsState()
        val profileHealthMap by viewModel.profileHealthMap.collectAsState()
        val updateState by viewModel.updateState.collectAsState()
        val isCheckingBalance by viewModel.isCheckingBalance.collectAsState()
        val balanceStatusMessage by viewModel.balanceStatusMessage.collectAsState()
        val isProbingModels by viewModel.isProbingModels.collectAsState()
        val modelProbeMessage by viewModel.modelProbeMessage.collectAsState()
        val draftFetchedModels by viewModel.draftFetchedModels.collectAsState()
        val draftModelProbeMap by viewModel.draftModelProbeMap.collectAsState()
        val isBatchProbingDraftModels by viewModel.isBatchProbingDraftModels.collectAsState()
        val isEnrichingModelInsights by viewModel.isEnrichingModelInsights.collectAsState()

        SettingsScreen(
            settings = settings,
            systemTimezoneId = systemTimezoneId,
            isTestingApi = isTestingApi,
            apiPingResult = apiPingResult,
            updateState = updateState,
            onBack = onBack,
            onOpenAiHub = onOpenAiHub,
            onSetThemeMode = viewModel::setThemeMode,
            onUpdateCardSlot = viewModel::updateCardSlot,
            onSetTodayLeftSwipeAction = viewModel::setTodayLeftSwipeAction,
            onSetLeftSwipeWheelEnabled = viewModel::setLeftSwipeWheelEnabled,
            onUpdateLeftSwipeWheelSlot = viewModel::updateLeftSwipeWheelSlot,
            onUpdatePinnedCaptureTools = viewModel::updatePinnedCaptureTools,
            onSaveAiProfile = { name, pid, url, mdl, key, noThink, overwriteId ->
                viewModel.saveAiProfile(name, pid, url, mdl, key, noThink, overwriteId)
            },
            onSelectAiProfile = viewModel::selectAiProfile,
            onDeleteAiProfile = viewModel::deleteAiProfile,
            onMoveAiProfileOrder = viewModel::moveAiProfileOrder,
            onSetAutoFailoverEnabled = viewModel::setAutoFailoverEnabled,
            isCheckingAllProfiles = isCheckingAllProfiles,
            profileHealthMap = profileHealthMap,
            onCheckAllAiProfilesHealth = viewModel::checkAllAiProfilesHealth,
            onTestApiConnection = viewModel::testApiConnection,
            onSetDisableThinking = viewModel::setDisableThinking,
            onSetAllowThinkingForReorder = viewModel::setAllowThinkingForReorder,
            onSetAutoSaveAfterAi = viewModel::setAutoSaveAfterAi,
            onUpdateTimezone = viewModel::updateTimezone,
            onUpdateNagInterval = viewModel::updateNagInterval,
            onUpdateTempFocusDefaultMinutes = viewModel::updateTempFocusDefaultMinutes,
            onSetQuietHoursForNag = viewModel::setQuietHoursForNag,
            onUpdateQuietHoursWindow = viewModel::updateQuietHoursWindow,
            onUpdateWeekendQuietHoursWindow = viewModel::updateWeekendQuietHoursWindow,
            onAddCustomHoliday = viewModel::addCustomHoliday,
            onRemoveCustomHoliday = viewModel::removeCustomHoliday,
            onScheduleTestBackgroundReminder = viewModel::scheduleTestBackgroundReminder,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onCheckAppUpdate = viewModel::checkAppUpdate,
            onDownloadAndInstallUpdate = viewModel::downloadAndInstallUpdate,
            onRetryFallbackInstall = viewModel::retryFallbackInstall,
            onOpenReleaseInBrowser = viewModel::openReleaseInBrowser,
            onUpdateGithubToken = viewModel::updateGithubToken,
            onUpdateTagColorConfig = viewModel::updateTagColorConfig,
            onRandomizeTagColor = viewModel::randomizeTagColor,
            isCheckingBalance = isCheckingBalance,
            balanceStatusMessage = balanceStatusMessage,
            isProbingModels = isProbingModels,
            modelProbeMessage = modelProbeMessage,
            draftFetchedModels = draftFetchedModels,
            draftModelProbeMap = draftModelProbeMap,
            isBatchProbingDraftModels = isBatchProbingDraftModels,
            isEnrichingModelInsights = isEnrichingModelInsights,
            onCheckApiBalance = { viewModel.checkApiBalance(manual = true) },
            onUpdateLowBalanceAlertEnabled = viewModel::updateLowBalanceAlertEnabled,
            onUpdateLowBalanceThreshold = viewModel::updateLowBalanceThreshold,
            onProbeOfficialModels = { providerId, baseUrl, apiKey ->
                viewModel.probeOfficialModels(
                    manual = true,
                    draftBaseUrl = baseUrl,
                    draftApiKey = apiKey,
                    draftProviderId = providerId
                )
            },
            onEnrichModelsWithMainApi = { providerId, models ->
                viewModel.enrichFetchedModelsWithMainApi(
                    modelIds = models,
                    targetProviderId = providerId,
                    forceRefresh = true
                )
            },
            onClearDraftFetchedModels = viewModel::clearDraftFetchedModels,
            onProbeDraftModelsConnectivity = { providerId, baseUrl, apiKey, models ->
                viewModel.probeDraftModelsConnectivity(
                    providerId = providerId,
                    baseUrl = baseUrl,
                    apiKey = apiKey,
                    modelIds = models,
                    forceRetest = false,
                    limit = 8
                )
            },
            onProbeSingleDraftModel = viewModel::probeSingleDraftModel,
            onUpdateModelProbeIntervalHours = viewModel::updateModelProbeIntervalHours,
            onApplyDiscoveredModel = viewModel::applyDiscoveredModel,
            onDismissPendingNewModels = viewModel::dismissPendingNewModels
        )
    }

    @Composable
    private fun AiHubRouteHost(
        viewModel: TaskBrainViewModel,
        onBack: () -> Unit
    ) {
        val settings by viewModel.settings.collectAsState()
        val isTestingApi by viewModel.isTestingApi.collectAsState()
        val apiPingResult by viewModel.apiPingResult.collectAsState()
        val isCheckingAllProfiles by viewModel.isCheckingAllProfiles.collectAsState()
        val profileHealthMap by viewModel.profileHealthMap.collectAsState()
        val isCheckingBalance by viewModel.isCheckingBalance.collectAsState()
        val balanceStatusMessage by viewModel.balanceStatusMessage.collectAsState()
        val isProbingModels by viewModel.isProbingModels.collectAsState()
        val modelProbeMessage by viewModel.modelProbeMessage.collectAsState()
        val draftFetchedModels by viewModel.draftFetchedModels.collectAsState()
        val draftModelProbeMap by viewModel.draftModelProbeMap.collectAsState()
        val isBatchProbingDraftModels by viewModel.isBatchProbingDraftModels.collectAsState()
        val isEnrichingModelInsights by viewModel.isEnrichingModelInsights.collectAsState()

        AiHubScreen(
            settings = settings,
            isTestingApi = isTestingApi,
            apiPingResult = apiPingResult,
            isCheckingAllProfiles = isCheckingAllProfiles,
            profileHealthMap = profileHealthMap,
            isCheckingBalance = isCheckingBalance,
            balanceStatusMessage = balanceStatusMessage,
            isProbingModels = isProbingModels,
            modelProbeMessage = modelProbeMessage,
            draftFetchedModels = draftFetchedModels,
            draftModelProbeMap = draftModelProbeMap,
            isBatchProbingDraftModels = isBatchProbingDraftModels,
            isEnrichingModelInsights = isEnrichingModelInsights,
            onBack = onBack,
            onSaveAiProfile = viewModel::saveAiProfile,
            onSelectAiProfile = viewModel::selectAiProfile,
            onDeleteAiProfile = viewModel::deleteAiProfile,
            onMoveAiProfileOrder = viewModel::moveAiProfileOrder,
            onSetAiBackupOrder = viewModel::setAiBackupOrder,
            onSetAutoFailoverEnabled = viewModel::setAutoFailoverEnabled,
            onCheckAllAiProfilesHealth = viewModel::checkAllAiProfilesHealth,
            onTestApiConnection = viewModel::testApiConnection,
            onSetDisableThinking = viewModel::setDisableThinking,
            onSetAllowThinkingForReorder = viewModel::setAllowThinkingForReorder,
            onSetAutoSaveAfterAi = viewModel::setAutoSaveAfterAi,
            onCheckApiBalance = { viewModel.checkApiBalance(manual = true) },
            onUpdateLowBalanceAlertEnabled = viewModel::updateLowBalanceAlertEnabled,
            onUpdateLowBalanceThreshold = viewModel::updateLowBalanceThreshold,
            onProbeOfficialModels = { providerId, baseUrl, apiKey ->
                viewModel.probeOfficialModels(
                    manual = true,
                    draftBaseUrl = baseUrl,
                    draftApiKey = apiKey,
                    draftProviderId = providerId
                )
            },
            onEnrichModelsWithMainApi = { providerId, models ->
                viewModel.enrichFetchedModelsWithMainApi(
                    modelIds = models,
                    targetProviderId = providerId,
                    forceRefresh = true
                )
            },
            onClearDraftFetchedModels = viewModel::clearDraftFetchedModels,
            onProbeDraftModelsConnectivity = { providerId, baseUrl, apiKey, models ->
                viewModel.probeDraftModelsConnectivity(
                    providerId = providerId,
                    baseUrl = baseUrl,
                    apiKey = apiKey,
                    modelIds = models,
                    forceRetest = false,
                    limit = 8
                )
            },
            onProbeSingleDraftModel = viewModel::probeSingleDraftModel,
            onUpdateModelProbeIntervalHours = viewModel::updateModelProbeIntervalHours,
            onApplyDiscoveredModel = viewModel::applyDiscoveredModel,
            onDismissPendingNewModels = viewModel::dismissPendingNewModels
        )
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun MainOverlaysHost(
        viewModel: TaskBrainViewModel,
        currentRoute: AppRoute,
        showCaptureToolCustomizeSheet: Boolean,
        onDismissCaptureToolCustomizeSheet: () -> Unit,
        onNavigateToDetail: (Long) -> Unit,
        onNavigateToSettings: () -> Unit
    ) {
        val tokens = LocalTaskBrainTokens.current
        val rescueState by viewModel.rescueState.collectAsState()
        val activeGuideTaskId by viewModel.activeGuideTaskId.collectAsState()
        val isBreakingDown by viewModel.isBreakingDownMicroSteps.collectAsState()
        val batchPreviewItems by viewModel.batchPreviewItems.collectAsState()
        val isBatchPreviewMinimized by viewModel.isBatchPreviewMinimized.collectAsState()
        val showLowBalanceDialog by viewModel.showLowBalanceDialog.collectAsState()
        val settings by viewModel.settings.collectAsState()

        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(Unit) {
            var activeSnackJob: Job? = null
            viewModel.messages.collect { banner ->
                if (activeSnackJob?.isActive == true) {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    activeSnackJob?.cancelAndJoin()
                }
                val hasAction = banner.actionLabel != null
                val isErrorNotice = !hasAction && (
                    banner.text.contains("失败") ||
                        banner.text.contains("超时") ||
                        banner.text.contains("异常") ||
                        banner.text.contains("HTTP ") ||
                        banner.text.contains("请检查")
                    )
                activeSnackJob = launch {
                    val timeoutJob = launch {
                        // 紧凑停留时长：普通状态条 1.5s、带撤销动作 2.5s，仅报错提示留 3.5s 方便看清原因
                        val stayMs = when {
                            hasAction -> 2_500L
                            isErrorNotice -> 3_500L
                            else -> 1_500L
                        }
                        delay(stayMs)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                    try {
                        val res = snackbarHostState.showSnackbar(
                            message = banner.text,
                            actionLabel = banner.actionLabel,
                            duration = SnackbarDuration.Indefinite
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            banner.onAction?.invoke()
                        }
                    } finally {
                        timeoutJob.cancel()
                    }
                }
            }
        }

        // 仅在全屏救场/单步引导覆层激活时拦截返回，避免劫持下层页面的 BottomSheet 返回键
        BackHandler(enabled = activeGuideTaskId != null || rescueState.isVisible) {
            when {
                activeGuideTaskId != null -> viewModel.exitStepGuide()
                rescueState.isVisible -> viewModel.closeRescueMode()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // 阶段一：傻瓜救场梳理覆层
            if (rescueState.isVisible) {
                RescueTriageOverlay(
                    firefight = rescueState.firefight,
                    warmup = rescueState.warmup,
                    aiSuggestedAlt = rescueState.aiSuggestedAlt,
                    empathyLine = rescueState.empathyLine,
                    isLoadingAi = rescueState.isLoadingAi,
                    deferrableIds = rescueState.deferrableIds,
                    timezone = settings.timezone,
                    onDismiss = viewModel::closeRescueMode,
                    onStartStepGuide = viewModel::startStepGuide,
                    onOpenTaskMyself = { id ->
                        viewModel.closeRescueMode()
                        onNavigateToDetail(id)
                    },
                    onSwitchToAiAlt = viewModel::swapRescueWithAiAlt,
                    onDeferOthersToTomorrow = viewModel::deferOthersInRescue
                )
            }

            // 阶段二：全屏单步「教小孩式」引导覆层（仅在激活时订阅对应单任务流）
            activeGuideTaskId?.let { guideId ->
                val initialGuide = remember(guideId) {
                    viewModel.tasks.value.firstOrNull { it.task.id == guideId }
                }
                val guideFlow = remember(guideId) { viewModel.observeTask(guideId) }
                val guideItem by guideFlow.collectAsState(initial = initialGuide)
                guideItem?.let { currentGuide ->
                    FullScreenStepGuideOverlay(
                        taskWithSubSteps = currentGuide,
                        isBreakingDown = isBreakingDown,
                        onCompleteCurrentStep = { sub -> viewModel.completeGuideStep(guideId, sub) },
                        onBreakDownSmaller = { sub, text ->
                            viewModel.breakDownGuideStepSmaller(guideId, currentGuide.task.title, sub, text)
                        },
                        onSuspendToTomorrow = { viewModel.suspendGuideToTomorrow(guideId) },
                        onExitWithoutSuspend = viewModel::exitStepGuide
                    )
                }
            }

            // AI 批量预览勾选 + Gemini 流光磁吸手拉调分同窗口抽屉（误触遮罩自动暂存不丢失）
            BatchPreviewSheet(
                items = batchPreviewItems,
                isVisible = !isBatchPreviewMinimized,
                timezone = settings.timezone,
                onMinimize = viewModel::minimizeBatchPreview,
                onDiscard = viewModel::dismissBatchPreview,
                onToggleSelect = viewModel::toggleBatchItemSelected,
                onToggleTopPriority = viewModel::toggleBatchItemTopPriority,
                onScoreChange = viewModel::updateBatchItemScore,
                onUpdateItemDraft = viewModel::updateBatchItemDraft,
                onCommitSelected = viewModel::commitBatchPreview
            )

            val isImeVisible = WindowInsets.isImeVisible
            val hasMinimizedBatchBanner = batchPreviewItems.isNotEmpty() && isBatchPreviewMinimized && currentRoute == AppRoute.Focus
            val minimizedBannerBottomPad by animateDpAsState(
                targetValue = if (isImeVisible) 76.dp else 132.dp,
                animationSpec = tween(durationMillis = TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut),
                label = "minimizedBatchBannerBottom"
            )
            val snackbarBottomPad by animateDpAsState(
                targetValue = when {
                    currentRoute != AppRoute.Focus -> 20.dp
                    isImeVisible -> if (hasMinimizedBatchBanner) 136.dp else 76.dp
                    hasMinimizedBatchBanner -> 192.dp
                    else -> 132.dp
                },
                animationSpec = tween(durationMillis = TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut),
                label = "snackbarBottomPad"
            )

            // 误触收起后的常驻恢复悬浮横条（避开双层底栏与软键盘，无灰闪按压 + 扩充关闭热区）
            if (hasMinimizedBatchBanner) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(40f)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(bottom = minimizedBannerBottomPad, start = 16.dp, end = 16.dp)
                        .fillMaxWidth()
                        .bounceClick(onClick = viewModel::restoreBatchPreview),
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.surfaceCardElevated,
                    border = BorderStroke(1.dp, tokens.accentBlue.copy(alpha = 0.55f)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = tokens.accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "有 ${batchPreviewItems.size} 条 AI 拆解待确认 · 点击继续",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .bounceClick(onClick = viewModel::dismissBatchPreview),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "放弃待确认列表",
                                tint = tokens.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // 悬浮于所有抽屉与底栏之上的双主题 Snackbar（zIndex 60f 绝不被 BottomSheet 遮罩盖住，自动避让软键盘与最小化横条）
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(60f)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(
                        bottom = snackbarBottomPad,
                        start = 14.dp,
                        end = 14.dp
                    )
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = tokens.surfaceCardElevated,
                    contentColor = tokens.textPrimary,
                    actionColor = tokens.accentBlue
                )
            }

            // 首页直达：底部输入栏按键自定义抽屉（长按「+」键或点击气泡条「自定义」弹出，实时热生效）
            ObsidianInWindowBottomSheet(
                visible = showCaptureToolCustomizeSheet,
                onDismiss = onDismissCaptureToolCustomizeSheet,
                containerColor = tokens.surfaceCardElevated,
                maxHeightFraction = 0.82f
            ) { _ ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "底部输入栏按键",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            Text(
                                text = "勾选直接外显（最多 3 项），其余自动收纳进「+」气泡条",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                        IconButton(onClick = onDismissCaptureToolCustomizeSheet) {
                            Icon(Icons.Default.Close, contentDescription = "关闭", tint = tokens.textSecondary)
                        }
                    }
                    CaptureBarCustomizeContent(
                        pinnedTools = settings.pinnedCaptureTools,
                        onUpdatePinnedTools = viewModel::updatePinnedCaptureTools
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // 低余额提醒弹窗（支持「已知晓，后续不弹出」）
            if (showLowBalanceDialog && settings.lastKnownBalance != null) {
                AlertDialog(
                    onDismissRequest = viewModel::closeLowBalanceDialogTemporarily,
                    containerColor = tokens.surfaceCardElevated,
                    shape = RoundedCornerShape(24.dp),
                    title = {
                        Text("API 余额偏低提醒", color = tokens.textPrimary, fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Text(
                            text = "当前服务商（${settings.providerPreset.displayName}）余额为 ${
                                "%.2f".format(Locale.US, settings.lastKnownBalance)
                            } ${settings.lastKnownBalanceCurrency}，已低于设定阈值 ${
                                "%.2f".format(Locale.US, settings.lowBalanceThreshold)
                            } ${settings.lastKnownBalanceCurrency}。建议及时充值以免影响 AI 解析。",
                            color = tokens.textSecondary
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.closeLowBalanceDialogTemporarily()
                            onNavigateToSettings()
                        }) {
                            Text("去设置查看", color = tokens.accentBlue, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::dismissLowBalanceAlert) {
                            Text("已知晓，不再提醒", color = tokens.textSecondary)
                        }
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching {
            ContextCompat.registerReceiver(
                this,
                timezoneChangedReceiver,
                IntentFilter(Intent.ACTION_TIMEZONE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
    }

    override fun onStop() {
        runCatching { unregisterReceiver(timezoneChangedReceiver) }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        requestHighestSupportedRefreshRate()
        viewModel.refreshSystemTimezone()
        viewModel.ensureAlarmsHealthy()
    }

    /**
     * 自动探测并向系统请求当前物理分辨率下最高刷新率模式（120Hz / 144Hz / 未来更高刷自适应，不硬编码）：
     * 突破 MagicOS / LTPO 对非白名单自签名 App 默认锁 60Hz 的限制，保证全链路满刷丝滑。
     */
    private fun requestHighestSupportedRefreshRate() {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate } ?: return
            if (bestMode.refreshRate > 60.5f) {
                val params = window.attributes
                if (params.preferredDisplayModeId != bestMode.modeId ||
                    params.preferredRefreshRate != bestMode.refreshRate
                ) {
                    params.preferredDisplayModeId = bestMode.modeId
                    params.preferredRefreshRate = bestMode.refreshRate
                    window.attributes = params
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return

        val notifyTaskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (notifyTaskId > 0L) {
            currentRoute = AppRoute.Detail(notifyTaskId)
            intent.removeExtra(NotificationHelper.EXTRA_TASK_ID)
            return
        }

        when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val uris = collectSharedUris(intent)
                val mime = intent.type
                intent.action = null
                dispatchIncomingShare(text, uris, mime)
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val uris = collectSharedUris(intent)
                val mime = intent.type
                intent.action = null
                dispatchIncomingShare(text, uris, mime)
            }

            Intent.ACTION_VIEW -> {
                val uris = collectSharedUris(intent)
                val mime = intent.type
                intent.action = null
                if (uris.isNotEmpty()) {
                    dispatchIncomingShare(null, uris, mime)
                }
            }
        }
    }

    /** 兼容微信 / 企业微信 / 飞书 / 钉钉 / WPS：按 Action 类型精准读取 EXTRA_STREAM、intent.data 与 clipData */
    private fun collectSharedUris(intent: Intent): List<Uri> {
        val result = linkedSetOf<Uri>()
        when (intent.action) {
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.forEach {
                    result.add(it)
                }
            }
            else -> {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let {
                    result.add(it)
                }
            }
        }
        intent.data?.let { result.add(it) }
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let { result.add(it) }
            }
        }
        return result.toList()
    }

    /** 智能分流图片与文档附件并直达 AI 解析 */
    private fun dispatchIncomingShare(sharedText: String?, uris: List<Uri>, intentMime: String?) {
        if (sharedText.isNullOrBlank() && uris.isEmpty()) return
        val images = mutableListOf<Uri>()
        val docs = mutableListOf<Uri>()
        uris.forEach { uri ->
            val explicitMime = if (uris.size == 1) intentMime else null
            if (DocumentExtractor.isImageUri(this, uri, explicitMime)) {
                images.add(uri)
            } else {
                docs.add(uri)
            }
        }
        currentRoute = AppRoute.Focus
        viewModel.handleIncomingShare(sharedText, images, docs)
    }

    private fun launchDocumentPicker() {
        runCatching {
            documentPickerLauncher.launch(
                arrayOf(
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/vnd.ms-excel",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    "application/vnd.ms-powerpoint",
                    "application/pdf",
                    "text/*",
                    "application/json",
                    "application/octet-stream",
                    "*/*"
                )
            )
        }.onFailure {
            Toast.makeText(this, "无法打开系统文件选择器：${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchCameraCapture() {
        runCatching {
            val uri = ImageCompressor.createCameraTempUri(this)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(this, "无法调起系统相机：${it.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
