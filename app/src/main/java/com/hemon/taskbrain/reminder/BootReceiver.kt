package com.hemon.taskbrain.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hemon.taskbrain.TaskBrainApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 开机、系统时间修改、跨时区、覆盖安装及精准闹钟权限变更后的闹钟自愈接收器
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in validActions) return

        val pendingResult = goAsync()
        val app = context.applicationContext as TaskBrainApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val todos = app.database.taskDao().getAllTodoTasks()
                var settings = app.settingsRepository.getCurrentSettings()
                val now = System.currentTimeMillis()
                if (settings.tempFocusTaskId != null && !settings.hasActiveTempFocus(now)) {
                    app.settingsRepository.clearTempFocus()
                    settings = app.settingsRepository.getCurrentSettings()
                }
                app.reminderScheduler.rescheduleAllTodo(todos, settings)
            } catch (_: Throwable) {
                // 吞掉广播协程异常，防止后台静默崩溃进程
            } finally {
                pendingResult.finish()
            }
        }
    }
}
