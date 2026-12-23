package com.hemon.taskbrain.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hemon.taskbrain.MainActivity
import com.hemon.taskbrain.R
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.util.TimeUtils

/**
 * 三通知渠道与死磕提醒通知构建器
 * - channel_urgent（权重 >= 90）：强震动波形 + 系统闹钟铃声
 * - channel_normal（权重 < 90）：常规高优横幅 + 默认提示音
 * - channel_info（IMPORTANCE_LOW）：无声无震动，仅用于周期任务完成后的 4 秒撤销反馈
 */
class NotificationHelper(private val context: Context) {

    companion object {
        private const val LEGACY_CHANNEL_URGENT = "channel_urgent"
        private const val LEGACY_CHANNEL_NORMAL = "channel_normal"

        // 升级渠道 ID 以确保覆盖安装后立即启用专属「叮咚」提醒音
        const val CHANNEL_URGENT = "channel_urgent_dingdong"
        const val CHANNEL_NORMAL = "channel_normal_dingdong"
        const val CHANNEL_INFO = "channel_info"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_ACTION_TYPE = "extra_action_type"
        const val EXTRA_IS_TEMP_FOCUS = "extra_is_temp_focus"

        const val ACTION_DONE = "com.hemon.taskbrain.ACTION_DONE"
        const val ACTION_SNOOZE_1H = "com.hemon.taskbrain.ACTION_SNOOZE_1H"
        const val ACTION_SNOOZE_MORNING = "com.hemon.taskbrain.ACTION_SNOOZE_MORNING"
        const val ACTION_UNDO_DONE = "com.hemon.taskbrain.ACTION_UNDO_DONE"
    }

    /** 初始化三通知渠道并绑定「叮咚记」专属叮咚提醒音 */
    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 清理旧版系统默认音渠道，避免通知设置里出现重复渠道
        manager.deleteNotificationChannel(LEGACY_CHANNEL_URGENT)
        manager.deleteNotificationChannel(LEGACY_CHANNEL_NORMAL)

        val urgentSound = Uri.parse("android.resource://${context.packageName}/${R.raw.dingdong_urgent}")
        val urgentAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val urgentChannel = NotificationChannel(
            CHANNEL_URGENT,
            context.getString(R.string.channel_urgent_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_urgent_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 450L, 180L, 450L, 180L, 600L)
            setSound(urgentSound, urgentAudioAttrs)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val normalSound = Uri.parse("android.resource://${context.packageName}/${R.raw.dingdong_normal}")
        val normalAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val normalChannel = NotificationChannel(
            CHANNEL_NORMAL,
            context.getString(R.string.channel_normal_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_normal_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 250L, 150L, 250L)
            setSound(normalSound, normalAudioAttrs)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }

        val infoChannel = NotificationChannel(
            CHANNEL_INFO,
            context.getString(R.string.channel_info_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_info_desc)
            enableVibration(false)
            setSound(null, null)
        }

        manager.createNotificationChannel(urgentChannel)
        manager.createNotificationChannel(normalChannel)
        manager.createNotificationChannel(infoChannel)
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

    /** 弹出任务提醒通知，附带 3 个纯本地 1ms 快捷操作按钮 */
    fun showTaskNotification(task: TaskEntity, timezone: String, isTempFocusCheckIn: Boolean = false) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val channelId = if (task.weight >= 90 || isTempFocusCheckIn) CHANNEL_URGENT else CHANNEL_NORMAL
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

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(contentTitle)
            .setContentText(firstLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(
                if (task.weight >= 90) NotificationCompat.PRIORITY_MAX
                else NotificationCompat.PRIORITY_HIGH
            )
            .setCategory(
                if (task.weight >= 90) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_REMINDER
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            .setContentIntent(openPendingIntent)
            .addAction(0, "✅ 已完成", donePi)
            .addAction(0, "⏰ +1小时", snooze1hPi)
            .addAction(0, "☀️ 明早9:30", morningPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationIdFor(task.id), notification)
        }
    }

    /**
     * 周期任务通知栏点击「已完成」后，通过无声 channel_info 展示 4 秒反馈通知并附「撤销」按钮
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

        val notification = NotificationCompat.Builder(context, CHANNEL_INFO)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("✅ 已完成 · $taskTitle")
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
        val reqCode = ((taskId.toInt() and 0x0FFFFFFF) * 10) + slot
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notificationIdFor(taskId: Long): Int = (taskId % Int.MAX_VALUE).toInt().coerceAtLeast(1)
}
