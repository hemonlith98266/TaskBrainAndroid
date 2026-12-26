package com.hemon.taskbrain.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.hemon.taskbrain.MainActivity
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.util.TimeUtils

/**
 * 基于 AlarmManager 的精准本地闹钟调度器
 * - 优先使用系统级 setAlarmClock（穿透 Honor MagicOS / 深度 Doze 后台冻结，息屏零延迟准点唤醒）
 * - 无精准闹钟权限或异常时自动优雅降级为 setExactAndAllowWhileIdle / setAndAllowWhileIdle，绝不崩溃
 */
class ReminderScheduler(private val context: Context) {

    companion object {
        private const val TEMP_FOCUS_REQUEST_CODE = 990_001
        private const val TEMP_FOCUS_ACTION = "com.hemon.taskbrain.TEMP_FOCUS_TRIGGER"
        private const val TEST_REMINDER_REQUEST_CODE = 990_002
        private const val TEST_REMINDER_ACTION = "com.hemon.taskbrain.TEST_REMINDER_TRIGGER"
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

    /** 为指定任务预约触发闹钟（优先 setAlarmClock 系统级闹钟通道，强穿透后台省电冻结） */
    fun scheduleTask(taskId: Long, triggerAtMillis: Long) {
        val pendingIntent = buildReminderPendingIntent(taskId)
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        scheduleHighPriorityAlarm(safeTrigger, pendingIntent, buildShowAppPendingIntent(taskId))
    }

    /** 预约 5 秒后后台自测提醒（用户可立刻切桌面或锁屏验证系统后台弹窗/响铃） */
    fun scheduleTestReminderIn5Seconds() {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = TEST_REMINDER_ACTION
            putExtra(NotificationHelper.EXTRA_IS_TEST_REMINDER, true)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            TEST_REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + 5_000L
        scheduleHighPriorityAlarm(triggerAt, pi, buildShowAppPendingIntent(-1L))
    }

    private fun scheduleHighPriorityAlarm(
        triggerAtMillis: Long,
        operation: PendingIntent,
        showIntent: PendingIntent
    ) {
        try {
            if (canScheduleExactAlarms()) {
                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(clockInfo, operation)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }
        } catch (_: Exception) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }.onFailure {
                runCatching {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        operation
                    )
                }
            }
        }
    }

    private fun buildShowAppPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (taskId > 0L) putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
        }
        val reqCode = if (taskId > 0L) ((taskId % 1_000_000L).toInt() + 2_000_000) else 2_990_000
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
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
        scheduleHighPriorityAlarm(safeTrigger, pendingIntent, buildShowAppPendingIntent(taskId))
    }

    /** 取消当前第一要务的临时复催闹钟 */
    fun cancelTempFocus() {
        val pendingIntent = buildTempFocusPendingIntent(-1L)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /** 开机/改时间/跨时区/退出第一要务时批量重建全部 TODO 任务的闹钟 */
    fun rescheduleAllTodo(
        tasks: List<TaskEntity>,
        settings: SettingsState,
        excludeImmediateTaskId: Long? = null
    ) {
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
        var deferredIndex = 0
        tasks.filter { it.status == TaskStatus.TODO }.forEach { task ->
            val rawTarget = when {
                task.remindAtMillis > now -> task.remindAtMillis
                task.id == excludeImmediateTaskId -> {
                    // 刚弹完专心复核通知的焦点任务：顺延到下一次常规复催间隔，避免 3 秒后重复响铃覆盖通知
                    TimeUtils.computeNextNagTime(
                        nowMillis = now,
                        intervalMinutes = settings.nagIntervalMinutes,
                        quietConfig = settings.quietHoursConfig,
                        zoneIdStr = settings.timezone
                    )
                }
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
            // 第一要务专心窗口期间，其余任务的闹钟独立错峰顺延至窗口结束 30 秒后，零打扰且零碰撞
            val targetMillis = if (activeFocusTodo != null && task.id != activeFocusTodo.id && rawTarget <= settings.tempFocusUntilMillis) {
                deferredIndex += 1
                settings.tempFocusUntilMillis + 30_000L + deferredIndex * 2_000L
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
