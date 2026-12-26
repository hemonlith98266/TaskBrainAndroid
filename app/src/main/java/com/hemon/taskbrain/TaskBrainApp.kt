package com.hemon.taskbrain

import android.app.Application
import com.hemon.taskbrain.ai.AiClient
import com.hemon.taskbrain.data.local.TaskDatabase
import com.hemon.taskbrain.data.repository.TaskRepository
import com.hemon.taskbrain.data.settings.SettingsRepository
import com.hemon.taskbrain.reminder.NotificationHelper
import com.hemon.taskbrain.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * TaskBrain 应用程序入口，集中持有本地单机依赖图
 */
class TaskBrainApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: TaskDatabase
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var notificationHelper: NotificationHelper
        private set

    lateinit var reminderScheduler: ReminderScheduler
        private set

    lateinit var taskRepository: TaskRepository
        private set

    lateinit var aiClient: AiClient
        private set

    override fun onCreate() {
        super.onCreate()
        database = TaskDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        notificationHelper = NotificationHelper(this)
        reminderScheduler = ReminderScheduler(this)
        taskRepository = TaskRepository(
            database = database,
            dao = database.taskDao(),
            scheduler = reminderScheduler,
            notificationHelper = notificationHelper
        )
        aiClient = AiClient()

        // 启动时仅同步注册静默反馈渠道，再异步按用户实际音效注册提醒渠道，避免反复重建未使用的默认音效渠道
        notificationHelper.ensureInfoChannel()
        appScope.launch {
            runCatching {
                val saved = settingsRepository.getCurrentSettings()
                notificationHelper.ensureChannels(saved.reminderSoundMode)
            }
        }
    }
}
