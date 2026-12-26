package com.hemon.taskbrain.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hemon.taskbrain.TaskBrainApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 通知栏 1ms 纯本地快捷操作按钮接收器
 * - ✅ 已完成：幂等标为 DONE；若为周期任务自动排下一期并弹 4 秒无声撤销反馈
 * - ⏰ +1小时：延后 60 分钟，snoozeCount + 1，重置 nagCount = 0（不改 occurrenceAtMillis）
 * - ☀️ 明早9:30：按设定时区排至下一个 09:30，snoozeCount + 1，重置 nagCount = 0
 * - 撤销：恢复已完成任务并清理未编辑的下一期
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val actionType = intent.getStringExtra(NotificationHelper.EXTRA_ACTION_TYPE) ?: intent.action ?: return
        val pendingResult = goAsync()
        val app = context.applicationContext as TaskBrainApp

        // 第一时间消除原提醒通知，确保 1ms 瞬时体感
        app.notificationHelper.cancelNotification(taskId)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.settingsRepository.getCurrentSettings()
                when (actionType) {
                    NotificationHelper.ACTION_DONE -> {
                        val result = app.taskRepository.markTaskDone(
                            taskId = taskId,
                            timezone = settings.timezone,
                            holidayDates = settings.customHolidays.toSet()
                        )
                        if (settings.tempFocusTaskId == taskId) {
                            app.settingsRepository.clearTempFocus()
                            app.reminderScheduler.cancelTempFocus()
                            val cleared = app.settingsRepository.getCurrentSettings()
                            app.reminderScheduler.rescheduleAllTodo(app.database.taskDao().getAllTodoTasks(), cleared)
                        }
                        if (result.wasUpdated && result.nextRemindMillis != null) {
                            app.notificationHelper.showRecurringDoneFeedback(
                                completedTaskId = taskId,
                                taskTitle = result.taskTitle,
                                nextRemindMillis = result.nextRemindMillis,
                                timezone = settings.timezone
                            )
                        }
                    }
                    NotificationHelper.ACTION_UNDO_DONE -> {
                        app.taskRepository.reopenTask(taskId, settings.timezone)
                    }
                    NotificationHelper.ACTION_SNOOZE_1H -> {
                        app.taskRepository.snoozeTaskByMinutes(taskId, 60)
                    }
                    NotificationHelper.ACTION_SNOOZE_MORNING -> {
                        app.taskRepository.snoozeTaskToNextMorning930(taskId, settings.timezone)
                    }
                }
            } catch (_: Throwable) {
                // 吞掉广播协程异常，防止通知栏快捷操作崩溃
            } finally {
                pendingResult.finish()
            }
        }
    }
}
