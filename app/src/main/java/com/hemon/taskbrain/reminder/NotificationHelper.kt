package com.hemon.taskbrain.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hemon.taskbrain.MainActivity
import com.hemon.taskbrain.R
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.util.TimeUtils

/**
 * 统一单渠道任务提醒通知构建器
 * - 全应用仅维护唯一高优先级提醒通道 `channel_task_reminder`（系统默认提示音 + 震动 + 锁屏可见），
 *   彻底避免多铃声派生 20+ 冗余渠道，也防止国产 ROM 把普通提醒静默折叠进「更多资讯内容」
 * - 首次初始化自动清除所有历史分铃声/旧版通知渠道
 */
class NotificationHelper(private val context: Context) {

    @Volatile
    private var channelsInitialized = false

    companion object {
        const val CHANNEL_REMINDER = "channel_task_reminder"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_ACTION_TYPE = "extra_action_type"
        const val EXTRA_IS_TEMP_FOCUS = "extra_is_temp_focus"
        const val EXTRA_IS_TEST_REMINDER = "extra_is_test_reminder"
        private const val TEST_NOTIFICATION_ID = 990_002

        const val ACTION_DONE = "com.hemon.taskbrain.ACTION_DONE"
        const val ACTION_SNOOZE_1H = "com.hemon.taskbrain.ACTION_SNOOZE_1H"
        const val ACTION_SNOOZE_MORNING = "com.hemon.taskbrain.ACTION_SNOOZE_MORNING"
        const val ACTION_UNDO_DONE = "com.hemon.taskbrain.ACTION_UNDO_DONE"
    }

    /** 注册唯一高优先级提醒渠道，并一次性清理全部历史旧版/分铃声渠道 */
    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (!channelsInitialized) {
            channelsInitialized = true
            runCatching {
                manager.notificationChannels.forEach { existing ->
                    if (existing.id != CHANNEL_REMINDER) {
                        manager.deleteNotificationChannel(existing.id)
                    }
                }
            }
        }

        val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDER,
            context.getString(R.string.channel_reminder_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_reminder_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 320L, 160L, 320L)
            enableLights(true)
            if (defaultSound != null) {
                setSound(defaultSound, audioAttrs)
            }
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        manager.createNotificationChannel(reminderChannel)
    }

    /** 提醒到达时唤醒熄屏点亮屏幕（4 秒后自动释放，不额外耗电） */
    @Suppress("DEPRECATION")
    fun wakeScreenForReminder() {
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isInteractive) {
                val wl = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    "DingDongJi:ReminderWake"
                )
                wl.acquire(4_000L)
            }
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    /** 弹出任务提醒通知（统一高优主渠道 + 息屏亮屏）；返回是否成功投递 */
    fun showTaskNotification(
        task: TaskEntity,
        timezone: String,
        isTempFocusCheckIn: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels()
        wakeScreenForReminder()

        val prefix = when {
            isTempFocusCheckIn -> "此刻 · "
            task.nagCount > 0 -> "⚠️第${task.nagCount}次催办 "
            else -> ""
        }
        val contentTitle = "$prefix${task.title}"

        val firstLine = if (isTempFocusCheckIn) {
            if (task.nextAction.isNotBlank()) "▶ ${task.nextAction}"
            else "▶ 时间到了，看看进展"
        } else if (task.nextAction.isNotBlank()) {
            "▶ ${task.nextAction}"
        } else {
            "▶ 请立即处理该待办任务"
        }

        val metaParts = mutableListOf<String>()
        if (task.snoozeCount > 0) metaParts.add("已顺延${task.snoozeCount}次")
        if (task.dueAtMillis != null) {
            metaParts.add("硬截止 ${TimeUtils.formatFriendly(task.dueAtMillis, timezone)}")
        }
        val bodyText = buildString {
            append(firstLine)
            if (metaParts.isNotEmpty()) {
                append("\n")
                append(metaParts.joinToString(" · "))
            }
            if (task.notes.isNotBlank()) {
                append("\n")
                append(task.notes.take(120))
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, task.id)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationIdFor(task.id),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val donePi = buildActionPendingIntent(task.id, ACTION_DONE, 1)
        val snooze1hPi = buildActionPendingIntent(task.id, ACTION_SNOOZE_1H, 2)
        val morningPi = buildActionPendingIntent(task.id, ACTION_SNOOZE_MORNING, 3)

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF4F7CFF.toInt())
            .setContentTitle(contentTitle)
            .setContentText(firstLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            .setContentIntent(openPendingIntent)
            .addAction(0, "已完成", donePi)
            .addAction(0, "+1小时", snooze1hPi)
            .addAction(0, "明早9:30", morningPi)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationIdFor(task.id), notification)
            true
        }.getOrDefault(false)
    }

    /**
     * 周期任务通知栏点击「已完成」后，在主渠道以静默模式展示 4 秒反馈并附「撤销」按钮（不再额外创建次级渠道）
     */
    fun showRecurringDoneFeedback(
        completedTaskId: Long,
        taskTitle: String,
        nextRemindMillis: Long,
        timezone: String
    ) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val nextText = TimeUtils.formatFriendly(nextRemindMillis, timezone)
        val undoPi = buildActionPendingIntent(completedTaskId, ACTION_UNDO_DONE, 4)

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF4F7CFF.toInt())
            .setContentTitle("已完成 · $taskTitle")
            .setContentText("已自动排好下一期：$nextText")
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setTimeoutAfter(4_000L)
            .setAutoCancel(true)
            .addAction(0, "撤销", undoPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationIdFor(completedTaskId), notification)
        }
    }

    /** 弹出 5 秒后台提醒自测通知（用于验证锁屏/后台亮屏、横幅与提醒通道畅通） */
    fun showTestReminderNotification() {
        if (!hasNotificationPermission()) return
        ensureChannels()
        wakeScreenForReminder()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF4F7CFF.toInt())
            .setContentTitle("后台提醒通道正常")
            .setContentText("系统闹钟已准点穿透后台冻结并送达通知")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
        }
    }

    /** 立刻消除指定任务的通知 */
    fun cancelNotification(taskId: Long) {
        NotificationManagerCompat.from(context).cancel(notificationIdFor(taskId))
    }

    private fun buildActionPendingIntent(taskId: Long, action: String, slot: Int): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_ACTION_TYPE, action)
        }
        val requestCode = (((taskId % 100_000L).toInt() * 10) + slot).coerceAtLeast(1)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notificationIdFor(taskId: Long): Int =
        (taskId % Int.MAX_VALUE).toInt().coerceAtLeast(1)
}
