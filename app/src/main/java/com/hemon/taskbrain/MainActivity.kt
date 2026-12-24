package com.hemon.taskbrain

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import com.hemon.taskbrain.reminder.NotificationHelper
import com.hemon.taskbrain.ui.components.TaskBrainMotion
import com.hemon.taskbrain.ui.components.bounceClick
import com.hemon.taskbrain.ui.components.rememberReduceMotion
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
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

private sealed interface AppRoute {
    data object Focus : AppRoute
    data class Detail(val taskId: Long) : AppRoute
    data object Settings : AppRoute
}

/**
 * TaskBrain V2 主入口 Activity
 * - 动态跟随浅/深双主题切换系统栏（状态栏/导航栏）图标反色
 * - 挂载清单/日历主界面、详情、设置、傻瓜救场、全屏单步引导、批量预览抽屉与 5 秒撤销 Snackbar
 */
class MainActivity : ComponentActivity() {

    private val viewModel: TaskBrainViewModel by viewModels()

    private var pendingCameraUri: Uri? = null
    private var currentRoute by mutableStateOf<AppRoute>(AppRoute.Focus)

    private val requestNotificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 权限结果自动反映在设置页体检灯中 */ }

    private val voiceRecognizerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val best = matches?.firstOrNull()
            if (!best.isNullOrBlank()) {
                viewModel.appendVoiceText(best)
            }
        }
    }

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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

        handleIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()

            TaskBrainTheme(themeMode = settings.themeMode) {
                val tokens = LocalTaskBrainTokens.current

                // 主题切换时实时同步状态栏与导航栏图标深浅色
                SideEffect {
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

                val tasks by viewModel.tasks.collectAsState()
                val topSection by viewModel.topSection.collectAsState()
                val selectedTab by viewModel.selectedTab.collectAsState()
                val sortMode by viewModel.sortMode.collectAsState()
                val selectedTag by viewModel.selectedTag.collectAsState()
                val calendarIndex by viewModel.calendarIndex.collectAsState()
                val tagCatalog by viewModel.tagCatalog.collectAsState()
                val searchActive by viewModel.searchActive.collectAsState()
                val searchQuery by viewModel.searchQuery.collectAsState()
                val captureBarState by viewModel.captureBarState.collectAsState()
                val batchPreviewItems by viewModel.batchPreviewItems.collectAsState()
                val isBatchPreviewMinimized by viewModel.isBatchPreviewMinimized.collectAsState()
                val rescueState by viewModel.rescueState.collectAsState()
                val activeGuideTaskId by viewModel.activeGuideTaskId.collectAsState()
                val isBreakingDown by viewModel.isBreakingDownMicroSteps.collectAsState()
                val pickTimeTarget by viewModel.pickTimeTargetTask.collectAsState()
                val isTestingApi by viewModel.isTestingApi.collectAsState()
                val apiPingResult by viewModel.apiPingResult.collectAsState()
                val isCheckingBalance by viewModel.isCheckingBalance.collectAsState()
                val balanceStatusMessage by viewModel.balanceStatusMessage.collectAsState()
                val isProbingModels by viewModel.isProbingModels.collectAsState()
                val modelProbeMessage by viewModel.modelProbeMessage.collectAsState()
                val showLowBalanceDialog by viewModel.showLowBalanceDialog.collectAsState()
                val updateState by viewModel.updateState.collectAsState()

                LaunchedEffect(Unit) {
                    viewModel.runStartupAiChecks()
                }

                LaunchedEffect(Unit) {
                    AppUpdateManager.pendingConfirmIntent.collect { confirmIntent ->
                        runCatching {
                            this@MainActivity.startActivity(confirmIntent)
                        }.onFailure {
                            confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { startActivity(confirmIntent) }
                        }
                    }
                }

                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    viewModel.messages.collectLatest { banner ->
                        val res = snackbarHostState.showSnackbar(
                            message = banner.text,
                            actionLabel = banner.actionLabel,
                            duration = if (banner.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            banner.onAction?.invoke()
                        }
                    }
                }

                BackHandler(enabled = activeGuideTaskId != null || rescueState.isVisible || currentRoute != AppRoute.Focus) {
                    when {
                        activeGuideTaskId != null -> viewModel.exitStepGuide()
                        rescueState.isVisible -> viewModel.closeRescueMode()
                        else -> currentRoute = AppRoute.Focus
                    }
                }

                val reduceMotion = rememberReduceMotion()
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(TaskBrainMotion.MICRO_MS)) togetherWith
                                    fadeOut(tween(TaskBrainMotion.ROUTE_EXIT_MS))
                            } else {
                                val isPush = initialState == AppRoute.Focus && targetState != AppRoute.Focus
                                val isPop = initialState != AppRoute.Focus && targetState == AppRoute.Focus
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
                            FocusScreen(
                                allTasks = tasks,
                                settings = settings,
                                topSection = topSection,
                                selectedTab = selectedTab,
                                sortMode = sortMode,
                                selectedTag = selectedTag,
                                searchActive = searchActive,
                                searchQuery = searchQuery,
                                captureBarState = captureBarState,
                                pickTimeTarget = pickTimeTarget,
                                onSelectTopSection = viewModel::selectTopSection,
                                onSelectTab = viewModel::selectTab,
                                onToggleSort = viewModel::toggleSortMode,
                                onSelectTag = viewModel::setTagFilter,
                                calendarIndex = calendarIndex,
                                legacyTags = tagCatalog.legacyTags,
                                onAddCustomTag = viewModel::addCustomTag,
                                onRemoveCustomTag = { viewModel.removeCustomTag(it) },
                                onToggleHoliday = { iso ->
                                    if (iso in settings.customHolidays) viewModel.removeCustomHoliday(iso)
                                    else viewModel.addCustomHoliday(iso)
                                },
                                onToggleSearch = viewModel::toggleSearchActive,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onOpenSettings = { currentRoute = AppRoute.Settings },
                                onOpenTaskDetail = { id -> currentRoute = AppRoute.Detail(id) },
                                onOpenRescueMode = viewModel::openRescueMode,
                                onMarkDone = viewModel::markDone,
                                onExecuteCustomAction = viewModel::executeCardQuickAction,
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
                                onCaptureTextChange = viewModel::updateCaptureText,
                                onToggleCaptureTopPriority = viewModel::toggleCaptureTopPriority,
                                onRequestVoice = ::launchVoiceInput,
                                onRequestCamera = ::launchCameraCapture,
                                onRequestGallery = { galleryPickerLauncher.launch("image/*") },
                                onRequestDocument = ::launchDocumentPicker,
                                onRemoveCaptureImage = viewModel::removeCaptureImage,
                                onRemoveCaptureDocument = viewModel::removeCaptureDocument,
                                onSubmitCapture = viewModel::submitAiCapture,
                                onCancelAnalyze = viewModel::cancelActiveAiParse,
                                onDismissPickTime = viewModel::dismissPickTimeDialog,
                                onApplyPickedTime = viewModel::applyPickedTime,
                                onReorderTask = viewModel::reorderTaskByNeighbors
                            )
                        }

                        is AppRoute.Detail -> {
                            val initialDetail = remember(route.taskId) {
                                tasks.firstOrNull { it.task.id == route.taskId }
                            }
                            val detailFlow = remember(route.taskId) { viewModel.observeTask(route.taskId) }
                            val detailItem by detailFlow.collectAsState(initial = initialDetail)
                            TaskDetailScreen(
                                taskWithSubSteps = detailItem,
                                timezone = settings.timezone,
                                onBack = { currentRoute = AppRoute.Focus },
                                onStartStepGuide = { id ->
                                    currentRoute = AppRoute.Focus
                                    viewModel.startStepGuide(id)
                                },
                                onSave = viewModel::updateTaskDetails,
                                onReplanDraft = viewModel::replanTaskDraft,
                                onToggleSubStep = viewModel::toggleSubStep,
                                onAddSubStep = viewModel::addSubStep,
                                onDeleteSubStep = viewModel::deleteSubStep,
                                onMarkDone = viewModel::markDone,
                                onReopen = viewModel::reopenTask,
                                onArchive = viewModel::archiveTask,
                                onDelete = viewModel::deleteTask
                            )
                        }

                        AppRoute.Settings -> {
                            SettingsScreen(
                                settings = settings,
                                isTestingApi = isTestingApi,
                                apiPingResult = apiPingResult,
                                updateState = updateState,
                                onBack = { currentRoute = AppRoute.Focus },
                                onSetThemeMode = viewModel::setThemeMode,
                                onUpdateCardSlot = viewModel::updateCardSlot,
                                onApplyCardPreset = viewModel::applyCardPreset,
                                onSelectPreset = viewModel::selectProviderPreset,
                                onSaveApiConfig = viewModel::saveApiConfig,
                                onTestApiConnection = viewModel::testApiConnection,
                                onSetDisableThinking = viewModel::setDisableThinking,
                                onSetAutoSaveAfterAi = viewModel::setAutoSaveAfterAi,
                                onUpdateTimezone = viewModel::updateTimezone,
                                onUpdateNagInterval = viewModel::updateNagInterval,
                                onUpdateTempFocusDefaultMinutes = viewModel::updateTempFocusDefaultMinutes,
                                onSetQuietHoursForNag = viewModel::setQuietHoursForNag,
                                onUpdateQuietHoursWindow = viewModel::updateQuietHoursWindow,
                                onUpdateWeekendQuietHoursWindow = viewModel::updateWeekendQuietHoursWindow,
                                onAddCustomHoliday = viewModel::addCustomHoliday,
                                onRemoveCustomHoliday = viewModel::removeCustomHoliday,
                                onSetReminderSoundMode = viewModel::setReminderSoundMode,
                                onPreviewReminderSound = viewModel::previewReminderSound,
                                onExportBackup = {
                                    exportBackupLauncher.launch("叮咚记_backup_${LocalDate.now()}.json")
                                },
                                onImportBackup = {
                                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onCheckAppUpdate = viewModel::checkAppUpdate,
                                onDownloadAndInstallUpdate = viewModel::downloadAndInstallUpdate,
                                onRetryFallbackInstall = viewModel::retryFallbackInstall,
                                onOpenReleaseInBrowser = viewModel::openReleaseInBrowser,
                                onUpdateGithubToken = viewModel::updateGithubToken,
                                onUpdateTagColorConfig = viewModel::updateTagColorConfig,
                                isCheckingBalance = isCheckingBalance,
                                balanceStatusMessage = balanceStatusMessage,
                                isProbingModels = isProbingModels,
                                modelProbeMessage = modelProbeMessage,
                                onCheckApiBalance = { viewModel.checkApiBalance(manual = true) },
                                onUpdateLowBalanceAlertEnabled = viewModel::updateLowBalanceAlertEnabled,
                                onUpdateLowBalanceThreshold = viewModel::updateLowBalanceThreshold,
                                onProbeOfficialModels = { viewModel.probeOfficialModels(manual = true) },
                                onUpdateModelProbeIntervalHours = viewModel::updateModelProbeIntervalHours,
                                onApplyDiscoveredModel = viewModel::applyDiscoveredModel,
                                onDismissPendingNewModels = viewModel::dismissPendingNewModels
                            )
                        }
                    }
                    }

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
                                currentRoute = AppRoute.Detail(id)
                            },
                            onSwitchToAiAlt = viewModel::swapRescueWithAiAlt,
                            onDeferOthersToTomorrow = viewModel::deferOthersInRescue
                        )
                    }

                    // 阶段二：全屏单步「教小孩式」引导覆层
                    activeGuideTaskId?.let { guideId ->
                        val guideItem = tasks.firstOrNull { it.task.id == guideId }
                        if (guideItem != null) {
                            FullScreenStepGuideOverlay(
                                taskWithSubSteps = guideItem,
                                isBreakingDown = isBreakingDown,
                                onCompleteCurrentStep = { sub -> viewModel.completeGuideStep(guideId, sub) },
                                onBreakDownSmaller = { sub, text ->
                                    viewModel.breakDownGuideStepSmaller(guideId, guideItem.task.title, sub, text)
                                },
                                onSuspendToTomorrow = { viewModel.suspendGuideToTomorrow(guideId) },
                                onExitWithoutSuspend = viewModel::exitStepGuide
                            )
                        }
                    }

                    // AI 批量预览勾选 + Gemini 流光磁吸手拉调分抽屉（误触遮罩自动暂存不丢失）
                    BatchPreviewSheet(
                        items = batchPreviewItems,
                        isVisible = !isBatchPreviewMinimized,
                        onMinimize = viewModel::minimizeBatchPreview,
                        onDiscard = viewModel::dismissBatchPreview,
                        onToggleSelect = viewModel::toggleBatchItemSelected,
                        onToggleTopPriority = viewModel::toggleBatchItemTopPriority,
                        onScoreChange = viewModel::updateBatchItemScore,
                        onUpdateItemDraft = viewModel::updateBatchItemDraft,
                        onCommitSelected = viewModel::commitBatchPreview
                    )

                    // 误触收起后的常驻恢复悬浮横条（避开双层底栏与软键盘，无灰闪按压 + 扩充关闭热区）
                    if (batchPreviewItems.isNotEmpty() && isBatchPreviewMinimized && currentRoute == AppRoute.Focus) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(bottom = 132.dp, start = 16.dp, end = 16.dp)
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

                    // 悬浮于双层底栏上方的双主题 Snackbar（随软键盘抬升，支持 5 秒撤销按钮）
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(
                                bottom = if (currentRoute == AppRoute.Focus) 132.dp else 20.dp,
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
                                        "%.2f".format(settings.lastKnownBalance)
                                    } ${settings.lastKnownBalanceCurrency}，已低于设定阈值 ${
                                        "%.2f".format(settings.lowBalanceThreshold)
                                    } ${settings.lastKnownBalanceCurrency}。建议及时充值以免影响 AI 解析。",
                                    color = tokens.textSecondary
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.closeLowBalanceDialogTemporarily()
                                    currentRoute = AppRoute.Settings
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
                dispatchIncomingShare(text, uris, intent.type)
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val uris = collectSharedUris(intent)
                dispatchIncomingShare(text, uris, intent.type)
            }

            Intent.ACTION_VIEW -> {
                val uris = collectSharedUris(intent)
                if (uris.isNotEmpty()) {
                    dispatchIncomingShare(null, uris, intent.type)
                }
            }
        }
    }

    /** 兼容微信 / 企业微信 / 飞书 / 钉钉 / WPS：合并读取 EXTRA_STREAM、intent.data 与 clipData */
    private fun collectSharedUris(intent: Intent): List<Uri> {
        val result = linkedSetOf<Uri>()
        IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let {
            result.add(it)
        }
        IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.forEach {
            result.add(it)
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

    private fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "请说出你的备忘与提醒时间")
        }
        runCatching { voiceRecognizerLauncher.launch(intent) }.onFailure {
            Toast.makeText(this, "当前设备未安装系统语音识别服务，请使用输入法语音键", Toast.LENGTH_LONG).show()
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
