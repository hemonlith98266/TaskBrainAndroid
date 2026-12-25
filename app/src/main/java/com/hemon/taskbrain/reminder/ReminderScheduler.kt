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

    companion object {
        private const val TEMP_FOCUS_REQUEST_CODE = 990_001
        private const val TEMP_FOCUS_ACTION = "com.hemon.taskbrain.TEMP_FOCUS_TRIGGER"
    }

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

    /** 预约独立通道的「当前第一要务」临时复催闹钟（不覆盖原任务常规排期） */
    fun scheduleTempFocus(taskId: Long, triggerAtMillis: Long) {
        val pendingIntent = buildTempFocusPendingIntent(taskId)
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)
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

    /** 取消当前第一要务的临时复催闹钟 */
    fun cancelTempFocus() {
        val pendingIntent = buildTempFocusPendingIntent(-1L)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /** 开机/改时间/跨时区/退出第一要务时批量重建全部 TODO 任务的闹钟 */
    fun rescheduleAllTodo(tasks: List<TaskEntity>, settings: SettingsState) {
        val now = System.currentTimeMillis()
        val activeFocusId = settings.tempFocusTaskId?.takeIf { settings.hasActiveTempFocus(now) }
        val activeFocusTodo = activeFocusId?.let { id ->
            tasks.firstOrNull { it.id == id && it.status == TaskStatus.TODO }
        }
        if (activeFocusTodo != null) {
            scheduleTempFocus(activeFocusTodo.id, settings.tempFocusUntilMillis)
        } else {
            cancelTempFocus()
        }

        var overdueIndex = 0
        tasks.filter { it.status == TaskStatus.TODO }.forEach { task ->
            val rawTarget = when {
                task.remindAtMillis > now -> task.remindAtMillis
                task.nagCount > 0 -> {
                    // 已经在死磕复催周期内的任务：保留未到期的原定下次复催时刻，若已被系统杀掉错过期次则错峰 3 秒补发自愈
                    val expectedNext = TimeUtils.computeNextNagTime(
                        nowMillis = task.updatedAtMillis,
                        intervalMinutes = settings.nagIntervalMinutes,
                        quietConfig = settings.quietHoursConfig,
                        zoneIdStr = settings.timezone
                    )
                    if (expectedNext > now) {
                        expectedNext
                    } else {
                        overdueIndex += 1
                        now + overdueIndex * 3_000L
                    }
                }
                else -> {
                    // 已过原定时间但尚未触发的任务，错峰 3 秒补发提醒
                    overdueIndex += 1
                    now + overdueIndex * 3_000L
                }
            }
            // 第一要务专心窗口期间，其余任务的闹钟平滑顺延至窗口结束 30 秒后，零打扰且零漏催
            val targetMillis = if (activeFocusTodo != null && task.id != activeFocusTodo.id && rawTarget <= settings.tempFocusUntilMillis) {
                settings.tempFocusUntilMillis + 30_000L + overdueIndex * 2_000L
            } else {
                rawTarget
            }
            scheduleTask(task.id, targetMillis)
        }
    }

    private fun buildTempFocusPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = TEMP_FOCUS_ACTION
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
            putExtra(NotificationHelper.EXTRA_IS_TEMP_FOCUS, true)
        }
        return PendingIntent.getBroadcast(
            context,
            TEMP_FOCUS_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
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
