package com.hemon.taskbrain.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hemon.taskbrain.TaskBrainApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 通知栏 3 个纯本地 1ms 快捷操作按钮接收器
 * - ✅ 已完成：标为 DONE，取消闹钟，消除通知
 * - ⏰ +1小时：延后 60 分钟，snoozeCount + 1，重置 nagCount = 0，重排闹钟，消除通知
 * - ☀️ 明早9:30：按设定时区排至下一个 09:30，snoozeCount + 1，重置 nagCount = 0，重排闹钟，消除通知
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val actionType = intent.getStringExtra(NotificationHelper.EXTRA_ACTION_TYPE) ?: intent.action ?: return
        val pendingResult = goAsync()
        val app = context.applicationContext as TaskBrainApp

        // 第一时间消除通知，确保用户体感 1ms 瞬时响应
        app.notificationHelper.cancelNotification(taskId)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (actionType) {
                    NotificationHelper.ACTION_DONE -> {
                        app.taskRepository.markTaskDone(taskId)
                    }
                    NotificationHelper.ACTION_SNOOZE_1H -> {
                        app.taskRepository.snoozeTaskByMinutes(taskId, 60)
                    }
                    NotificationHelper.ACTION_SNOOZE_MORNING -> {
                        val settings = app.settingsRepository.getCurrentSettings()
                        app.taskRepository.snoozeTaskToNextMorning930(taskId, settings.timezone)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
