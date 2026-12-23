package com.hemon.taskbrain.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hemon.taskbrain.TaskBrainApp
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 到点死磕提醒广播接收器
 * 触发时校验任务仍为 TODO -> 弹出通知 -> nagCount + 1 & lifetimeNagCount + 1 -> 预约下一次复催闹钟。
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as TaskBrainApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = app.database.taskDao()
                val task = dao.getTaskById(taskId) ?: return@launch
                if (task.status != TaskStatus.TODO) {
                    app.reminderScheduler.cancelTask(taskId)
                    return@launch
                }

                val settings = app.settingsRepository.getCurrentSettings()
                val now = System.currentTimeMillis()

                app.notificationHelper.showTaskNotification(task, settings.timezone)

                val updatedTask = task.copy(
                    nagCount = task.nagCount + 1,
                    lifetimeNagCount = task.lifetimeNagCount + 1,
                    updatedAtMillis = now
                )
                dao.updateTask(updatedTask)

                val nextNagMillis = TimeUtils.computeNextNagTime(
                    nowMillis = now,
                    intervalMinutes = settings.nagIntervalMinutes,
                    quietHoursEnabled = settings.quietHoursForNag,
                    zoneIdStr = settings.timezone
                )
                app.reminderScheduler.scheduleTask(taskId, nextNagMillis)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
