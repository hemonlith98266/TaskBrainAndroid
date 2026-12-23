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
        val isTempFocus = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_TEMP_FOCUS, false)

        val pendingResult = goAsync()
        val app = context.applicationContext as TaskBrainApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = app.database.taskDao()
                val settings = app.settingsRepository.getCurrentSettings()
                val now = System.currentTimeMillis()

                if (isTempFocus) {
                    // 独立通道：第一要务临时复催到点 -> 校验仍为当前焦点且未完成 -> 弹出专属复核通知 -> 自动解除其他任务静默
                    if (settings.tempFocusTaskId != taskId) return@launch
                    val task = dao.getTaskById(taskId)
                    app.settingsRepository.clearTempFocus()
                    if (task != null && task.status == TaskStatus.TODO) {
                        app.notificationHelper.showTaskNotification(
                            task = task,
                            timezone = settings.timezone,
                            isTempFocusCheckIn = true,
                            soundMode = settings.reminderSoundMode
                        )
                    }
                    val cleared = app.settingsRepository.getCurrentSettings()
                    app.reminderScheduler.rescheduleAllTodo(dao.getAllTodoTasks(), cleared)
                    return@launch
                }

                val task = dao.getTaskById(taskId) ?: return@launch
                if (task.status != TaskStatus.TODO) {
                    app.reminderScheduler.cancelTask(taskId)
                    return@launch
                }

                // 夜间免打扰：落入用户设定的免打扰时段内，不亮屏、不弹通知、不响铃不震动，自动顺延至结束时刻准点补发
                if (settings.quietHoursForNag && TimeUtils.isInQuietHours(
                        millis = now,
                        zoneIdStr = settings.timezone,
                        quietStartMinutes = settings.quietStartMinutes,
                        quietEndMinutes = settings.quietEndMinutes
                    )
                ) {
                    val resumeAt = TimeUtils.nextQuietEndMillis(
                        nowMillis = now,
                        zoneIdStr = settings.timezone,
                        quietStartMinutes = settings.quietStartMinutes,
                        quietEndMinutes = settings.quietEndMinutes
                    )
                    app.reminderScheduler.scheduleTask(taskId, resumeAt)
                    return@launch
                }

                // 若当前正处于其他任务的「第一要务短时专心」静默窗口内，自动顺延到窗口结束 30 秒后补发，零打扰零漏催
                if (settings.hasActiveTempFocus(now) && settings.tempFocusTaskId != taskId) {
                    app.reminderScheduler.scheduleTask(taskId, settings.tempFocusUntilMillis + 30_000L)
                    return@launch
                }

                app.notificationHelper.showTaskNotification(
                    task = task,
                    timezone = settings.timezone,
                    isTempFocusCheckIn = false,
                    soundMode = settings.reminderSoundMode
                )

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
                    zoneIdStr = settings.timezone,
                    quietStartMinutes = settings.quietStartMinutes,
                    quietEndMinutes = settings.quietEndMinutes
                )
                app.reminderScheduler.scheduleTask(taskId, nextNagMillis)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
