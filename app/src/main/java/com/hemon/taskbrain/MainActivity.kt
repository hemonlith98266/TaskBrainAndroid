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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import com.hemon.taskbrain.reminder.NotificationHelper
import com.hemon.taskbrain.ui.screens.FocusScreen
import com.hemon.taskbrain.ui.screens.QuickCaptureSheet
import com.hemon.taskbrain.ui.screens.SettingsScreen
import com.hemon.taskbrain.ui.screens.TaskDetailScreen
import com.hemon.taskbrain.ui.theme.ObsidianColors
import com.hemon.taskbrain.ui.theme.TaskBrainTheme
import com.hemon.taskbrain.ui.viewmodel.TaskBrainViewModel
import com.hemon.taskbrain.util.ImageCompressor
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

private sealed interface AppRoute {
    data object Focus : AppRoute
    data class Detail(val taskId: Long) : AppRoute
    data object Settings : AppRoute
}

/**
 * TaskBrain 主入口 Activity
 * 开启沉浸式全屏暗色边到边体验，承接 Compose 界面、系统分享直达、语音/拍照/选图与 SAF 备份。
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
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 沉浸式深空暗色边到边状态栏与导航栏
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val app = application as TaskBrainApp
            if (!app.notificationHelper.hasNotificationPermission()) {
                requestNotificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        handleIntent(intent)

        setContent {
            TaskBrainTheme {
                val tasks by viewModel.tasks.collectAsState()
                val settings by viewModel.settings.collectAsState()
                val selectedTab by viewModel.selectedTab.collectAsState()
                val sortMode by viewModel.sortMode.collectAsState()
                val captureState by viewModel.captureState.collectAsState()
                val isTestingApi by viewModel.isTestingApi.collectAsState()
                val apiPingResult by viewModel.apiPingResult.collectAsState()

                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    viewModel.messages.collectLatest { msg ->
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                BackHandler(enabled = currentRoute != AppRoute.Focus) {
                    currentRoute = AppRoute.Focus
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (val route = currentRoute) {
                        AppRoute.Focus -> {
                            FocusScreen(
                                allTasks = tasks,
                                settings = settings,
                                selectedTab = selectedTab,
                                sortMode = sortMode,
                                onSelectTab = viewModel::selectTab,
                                onToggleSort = viewModel::toggleSortMode,
                                onOpenQuickCapture = viewModel::openQuickCapture,
                                onOpenTaskDetail = { id -> currentRoute = AppRoute.Detail(id) },
                                onOpenSettings = { currentRoute = AppRoute.Settings },
                                onMarkDone = viewModel::markDone,
                                onReopenTask = viewModel::reopenTask,
                                onDeleteTask = viewModel::deleteTask,
                                onSnoozeMinutes = viewModel::snoozeMinutes,
                                onArchiveOverdueLowPriority = viewModel::archiveOverdueLowPriority,
                                onCreateManualTask = viewModel::createManualTask
                            )
                        }

                        is AppRoute.Detail -> {
                            val detailFlow = remember(route.taskId) {
                                viewModel.observeTask(route.taskId)
                            }
                            val detailItem by detailFlow.collectAsState(initial = null)
                            TaskDetailScreen(
                                taskWithSubSteps = detailItem,
                                timezone = settings.timezone,
                                onBack = { currentRoute = AppRoute.Focus },
                                onSave = viewModel::updateTaskDetails,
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
                                onBack = { currentRoute = AppRoute.Focus },
                                onSelectPreset = viewModel::selectProviderPreset,
                                onSaveApiConfig = viewModel::saveApiConfig,
                                onTestApiConnection = viewModel::testApiConnection,
                                onSetDisableThinking = viewModel::setDisableThinking,
                                onSetAutoSaveAfterAi = viewModel::setAutoSaveAfterAi,
                                onUpdateTimezone = viewModel::updateTimezone,
                                onUpdateNagInterval = viewModel::updateNagInterval,
                                onSetQuietHoursForNag = viewModel::setQuietHoursForNag,
                                onExportBackup = {
                                    val filename = "TaskBrain_backup_${LocalDate.now()}.json"
                                    exportBackupLauncher.launch(filename)
                                },
                                onImportBackup = {
                                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                }
                            )
                        }
                    }

                    QuickCaptureSheet(
                        state = captureState,
                        autoSaveEnabled = settings.autoSaveAfterAi,
                        onDismiss = viewModel::closeQuickCapture,
                        onTextChange = viewModel::updateCaptureText,
                        onRequestVoiceInput = ::launchVoiceInput,
                        onRequestCamera = ::launchCameraCapture,
                        onRequestGallery = { galleryPickerLauncher.launch("image/*") },
                        onRemoveImage = viewModel::removeCaptureImage,
                        onSubmitAi = viewModel::submitAiCapture,
                        onConfirmDraft = viewModel::confirmPreviewDraft,
                        onBackFromPreview = viewModel::clearPreviewDraft
                    )

                    // 悬浮于液态玻璃底栏上方的黑曜石 Snackbar
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(16.dp),
                            containerColor = ObsidianColors.SurfaceCardElevated,
                            contentColor = ObsidianColors.TextPrimary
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
                val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                val images = listOfNotNull(streamUri)
                if (!text.isNullOrBlank() || images.isNotEmpty()) {
                    currentRoute = AppRoute.Focus
                    viewModel.handleIncomingShare(text, images)
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val uris = IntentCompat.getParcelableArrayListExtra(
                    intent,
                    Intent.EXTRA_STREAM,
                    Uri::class.java
                ).orEmpty()
                if (!text.isNullOrBlank() || uris.isNotEmpty()) {
                    currentRoute = AppRoute.Focus
                    viewModel.handleIncomingShare(text, uris)
                }
            }
        }
    }

    private fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "请说出你的任务与提醒时间")
        }
        runCatching {
            voiceRecognizerLauncher.launch(intent)
        }.onFailure {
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
