package com.hemon.taskbrain.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.util.TimeUtils

/**
 * 基于 AlarmManager 的精准本地闹钟调度器
 * 无精准闹钟权限时自动优雅降级为 setAndAllowWhileIdle，绝不崩溃。
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** 判断系统是否已允许精准闹钟 */
    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /** 为指定任务预约触发闹钟 */
    fun scheduleTask(taskId: Long, triggerAtMillis: Long) {
        val pendingIntent = buildReminderPendingIntent(taskId)
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 1_000L)

        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                safeTrigger,
                pendingIntent
            )
        }
    }

    /** 取消指定任务的待触发闹钟 */
    fun cancelTask(taskId: Long) {
        val pendingIntent = buildReminderPendingIntent(taskId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /** 开机/改时间/跨时区时批量重建全部 TODO 任务的闹钟 */
    fun rescheduleAllTodo(tasks: List<TaskEntity>, settings: SettingsState) {
        val now = System.currentTimeMillis()
        var overdueIndex = 0
        tasks.filter { it.status == TaskStatus.TODO }.forEach { task ->
            val targetMillis = when {
                task.remindAtMillis > now -> task.remindAtMillis
                task.nagCount > 0 -> {
                    // 已经在死磕复催周期内的任务，按复催策略计算下一次触发
                    TimeUtils.computeNextNagTime(
                        nowMillis = now,
                        intervalMinutes = settings.nagIntervalMinutes,
                        quietHoursEnabled = settings.quietHoursForNag,
                        zoneIdStr = settings.timezone
                    )
                }
                else -> {
                    // 已过原定时间但尚未触发的任务，开机后错峰 3 秒补发提醒
                    overdueIndex += 1
                    now + overdueIndex * 3_000L
                }
            }
            scheduleTask(task.id, targetMillis)
        }
    }

    private fun buildReminderPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.hemon.taskbrain.REMINDER_TRIGGER_$taskId"
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
        }
        val requestCode = (taskId % Int.MAX_VALUE).toInt().coerceAtLeast(1)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
