package com.hemon.taskbrain.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.hemon.taskbrain.TaskBrainApp
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 到点死磕提醒广播接收器
 * - 在 onReceive 同步持有 PARTIAL_WAKE_LOCK（15 秒安全上限），防止息屏 Doze 下异步读库发通知前 CPU 立刻休眠
 * - 显式指定时间的首次到点提醒绝不被夜间/周末免打扰吞掉；自动排期与后续复催仍遵守免打扰时段
 * - 触发时校验任务仍为 TODO -> 弹出通知 -> nagCount + 1 & lifetimeNagCount + 1 -> 预约下一次复催闹钟
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val isTestReminder = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_TEST_REMINDER, false)
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (!isTestReminder && taskId <= 0L) return
        val isTempFocus = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_TEMP_FOCUS, false)

        // 同步申请 CPU 唤醒锁，确保 goAsync() 协程在息屏/深度休眠中完整执行发通知与重建下一次闹钟
        val wakeLock = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DingDongJi:ReminderReceiver").apply {
                setReferenceCounted(false)
                acquire(15_000L)
            }
        }.getOrNull()

        val pendingResult = goAsync()
        val app = context.applicationContext as TaskBrainApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.settingsRepository.getCurrentSettings()
                if (isTestReminder) {
                    app.notificationHelper.showTestReminderNotification(settings.reminderSoundMode)
                    return@launch
                }

                val dao = app.database.taskDao()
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
                    // 刚为该焦点任务弹完复核通知，重排其余任务时跳过该任务 3 秒内立刻二次响铃
                    app.reminderScheduler.rescheduleAllTodo(
                        tasks = dao.getAllTodoTasks(),
                        settings = cleared,
                        excludeImmediateTaskId = taskId
                    )
                    return@launch
                }

                val task = dao.getTaskById(taskId) ?: return@launch
                if (task.status != TaskStatus.TODO) {
                    app.reminderScheduler.cancelTask(taskId)
                    return@launch
                }

                // 夜间/周末免打扰：显式设定时间的首次准点提醒强制放行不漏响；自动排期或后续复催落入免打扰时段则顺延至结束时刻补发
                val isExplicitFirstFire = task.isExplicitTime && task.nagCount == 0
                if (!isExplicitFirstFire && TimeUtils.isInQuietHours(now, settings.timezone, settings.quietHoursConfig)) {
                    val resumeAt = TimeUtils.nextQuietEndMillis(now, settings.timezone, settings.quietHoursConfig)
                    app.reminderScheduler.scheduleTask(taskId, resumeAt)
                    return@launch
                }

                // 若当前正处于其他任务的「第一要务短时专心」静默窗口内，自动顺延到窗口结束 30 秒后补发，零打扰零漏催
                if (settings.hasActiveTempFocus(now) && settings.tempFocusTaskId != taskId) {
                    app.reminderScheduler.scheduleTask(taskId, settings.tempFocusUntilMillis + 30_000L)
                    return@launch
                }

                val shown = app.notificationHelper.showTaskNotification(
                    task = task,
                    timezone = settings.timezone,
                    isTempFocusCheckIn = false,
                    soundMode = settings.reminderSoundMode
                )
                if (!shown) {
                    // 无通知权限或系统拒绝发通知时，不再空转递增催办计数与反复拉起后台闹钟
                    return@launch
                }

                // 原子条件递增：若发通知期间用户已完成/延后/编辑该任务，绝不覆盖状态也不续排旧复催闹钟
                val updatedRows = dao.incrementNagIfTodoUnchanged(
                    taskId = taskId,
                    expectedUpdatedAt = task.updatedAtMillis,
                    nowMillis = now
                )
                if (updatedRows != 1) return@launch

                val nextNagMillis = TimeUtils.computeNextNagTime(
                    nowMillis = now,
                    intervalMinutes = settings.nagIntervalMinutes,
                    quietConfig = settings.quietHoursConfig,
                    zoneIdStr = settings.timezone
                )
                app.reminderScheduler.scheduleTask(taskId, nextNagMillis)
            } catch (_: Throwable) {
                // 吞掉广播协程异常，确保 WakeLock 释放且后台不闪退
            } finally {
                runCatching {
                    if (wakeLock != null && wakeLock.isHeld) wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }
}
