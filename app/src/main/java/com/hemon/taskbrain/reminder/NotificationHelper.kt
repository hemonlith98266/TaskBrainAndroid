package com.hemon.taskbrain.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hemon.taskbrain.MainActivity
import com.hemon.taskbrain.R
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.settings.ReminderSoundMode
import com.hemon.taskbrain.util.TimeUtils

/**
 * 三通知渠道与死磕提醒通知构建器
 * - channel_urgent（权重 >= 90）：强震动波形 + 系统闹钟铃声
 * - channel_normal（权重 < 90）：常规高优横幅 + 默认提示音
 * - channel_info（IMPORTANCE_LOW）：无声无震动，仅用于周期任务完成后的 4 秒撤销反馈
 */
class NotificationHelper(private val context: Context) {

    private var previewPlayer: MediaPlayer? = null
    private var previewRingtone: Ringtone? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val autoStopPreviewRunnable = Runnable { stopPreview() }

    @Volatile
    private var legacyChannelsCleaned = false

    companion object {
        private const val LEGACY_CHANNEL_URGENT = "channel_urgent"
        private const val LEGACY_CHANNEL_NORMAL = "channel_normal"
        private const val LEGACY_CHANNEL_URGENT_DD = "channel_urgent_dingdong"
        private const val LEGACY_CHANNEL_NORMAL_DD = "channel_normal_dingdong"

        const val CHANNEL_INFO = "channel_info"

        fun urgentChannelId(mode: ReminderSoundMode): String = "channel_urgent_${mode.id}"
        fun normalChannelId(mode: ReminderSoundMode): String = "channel_normal_${mode.id}"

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

    /** 仅注册无声操作反馈渠道（不触发任何默认音效渠道创建） */
    fun ensureInfoChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val infoChannel = NotificationChannel(
            CHANNEL_INFO,
            context.getString(R.string.channel_info_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_info_desc)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(infoChannel)
    }

    /** 初始化指定音效模式对应的通知渠道（Android 8+ 按音效独立建渠道确保切换立即生效） */
    fun ensureChannels(soundMode: ReminderSoundMode = ReminderSoundMode.MARIMBA) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 旧版渠道清理每进程仅执行一次，避免每次通知都发 4 次无效 IPC
        if (!legacyChannelsCleaned) {
            legacyChannelsCleaned = true
            manager.deleteNotificationChannel(LEGACY_CHANNEL_URGENT)
            manager.deleteNotificationChannel(LEGACY_CHANNEL_NORMAL)
            manager.deleteNotificationChannel(LEGACY_CHANNEL_URGENT_DD)
            manager.deleteNotificationChannel(LEGACY_CHANNEL_NORMAL_DD)
        }

        val urgentSound = soundUriFor(soundMode, isUrgent = true)
        val urgentAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val urgentChannel = NotificationChannel(
            urgentChannelId(soundMode),
            "${context.getString(R.string.channel_urgent_name)}（${soundMode.label}）",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_urgent_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 450L, 180L, 450L, 180L, 600L)
            if (urgentSound != null) {
                setSound(urgentSound, urgentAudioAttrs)
            } else {
                setSound(null, null)
            }
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val normalSound = soundUriFor(soundMode, isUrgent = false)
        val normalAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val normalChannel = NotificationChannel(
            normalChannelId(soundMode),
            "${context.getString(R.string.channel_normal_name)}（${soundMode.label}）",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_normal_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 280L, 140L, 280L)
            if (normalSound != null) {
                setSound(normalSound, normalAudioAttrs)
            } else {
                setSound(null, null)
            }
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(urgentChannel)
        manager.createNotificationChannel(normalChannel)
        ensureInfoChannel()
    }

    /** 设置页试听当前选中的提醒音效（强引用防 GC + AssetFileDescriptor 直读 + 媒体通道确保清晰发声） */
    fun previewSound(mode: ReminderSoundMode) {
        stopPreview()
        if (mode == ReminderSoundMode.VIBRATE_ONLY) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 220L, 110L, 220L), -1))
            }
            return
        }

        if (mode == ReminderSoundMode.SYSTEM) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: return
                val ringtone = RingtoneManager.getRingtone(context, uri) ?: return
                ringtone.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                previewRingtone = ringtone
                ringtone.play()
                // 防止部分 ROM 上系统闹钟铃声循环播放不止，4 秒后自动停止试听
                mainHandler.postDelayed(autoStopPreviewRunnable, 4_000L)
            }
            return
        }

        val rawResId = when (mode) {
            ReminderSoundMode.MARIMBA -> R.raw.dingdong_normal
            ReminderSoundMode.CHIME -> R.raw.tone_chime
            ReminderSoundMode.DROP -> R.raw.tone_drop
            ReminderSoundMode.HARP -> R.raw.tone_harp
            ReminderSoundMode.GLASS -> R.raw.tone_glass
            ReminderSoundMode.PIANO -> R.raw.tone_piano
            ReminderSoundMode.PULSE -> R.raw.tone_pulse
            ReminderSoundMode.BAMBOO -> R.raw.tone_bamboo
            ReminderSoundMode.TRIPLE_DING -> R.raw.tone_triple_ding
            else -> return
        }

        runCatching {
            val afd = context.resources.openRawResourceFd(rawResId) ?: return
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                mp.setOnCompletionListener { player ->
                    if (previewPlayer === player) previewPlayer = null
                    runCatching { player.release() }
                }
                mp.setOnErrorListener { player, _, _ ->
                    if (previewPlayer === player) previewPlayer = null
                    runCatching { player.release() }
                    true
                }
                mp.prepare()
                previewPlayer = mp
                mp.start()
            } catch (t: Throwable) {
                runCatching { afd.close() }
                runCatching { mp.release() }
            }
        }
    }

    fun stopPreview() {
        mainHandler.removeCallbacks(autoStopPreviewRunnable)
        previewPlayer?.let { p ->
            runCatching { if (p.isPlaying) p.stop() }
            runCatching { p.release() }
        }
        previewPlayer = null
        previewRingtone?.let { r ->
            runCatching { if (r.isPlaying) r.stop() }
        }
        previewRingtone = null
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

    private fun soundUriFor(mode: ReminderSoundMode, isUrgent: Boolean): Uri? {
        return when (mode) {
            ReminderSoundMode.MARIMBA -> Uri.parse(
                "android.resource://${context.packageName}/${if (isUrgent) R.raw.dingdong_urgent else R.raw.dingdong_normal}"
            )
            ReminderSoundMode.CHIME -> Uri.parse("android.resource://${context.packageName}/${R.raw.tone_chime}")
            ReminderSoundMode.DROP -> Uri.parse("android.resource://${context.packageName}/${R.raw.tone_drop}")
            ReminderSoundMode.HARP -> Uri.parse("android.resource://${context.packageName}/${R.raw.tone_harp}")
            ReminderSoundMode.GLASS -> Uri.parse("android.resource://${context.packageName}/${R.raw.tone_glass}")
            ReminderSoundMode.PIANO -> Uri.parse("android.resource://${context.packageName}/${R.raw.tone_piano}")
            ReminderSoundMode.PULSE -> Uri.parse("android.resource://${context.packageName}/${R.raw.tone_pulse}")
            ReminderSoundMode.BAMBOO -> Uri.parse("android.resource://${context.packageName}/${R.raw.tone_bamboo}")
            ReminderSoundMode.TRIPLE_DING -> Uri.parse("android.resource://${context.packageName}/${R.raw.tone_triple_ding}")
            ReminderSoundMode.SYSTEM -> RingtoneManager.getDefaultUri(
                if (isUrgent) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION
            ) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ReminderSoundMode.VIBRATE_ONLY -> null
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

    /** 弹出任务提醒通知，支持多音效/纯震动模式与来提醒自动亮屏；返回是否成功投递 */
    fun showTaskNotification(
        task: TaskEntity,
        timezone: String,
        isTempFocusCheckIn: Boolean = false,
        soundMode: ReminderSoundMode = ReminderSoundMode.MARIMBA
    ): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannels(soundMode)
        wakeScreenForReminder()

        val isUrgentPriority = task.weight >= 90 || isTempFocusCheckIn
        val channelId = if (isUrgentPriority) {
            urgentChannelId(soundMode)
        } else {
            normalChannelId(soundMode)
        }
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
            .setColor(0xFF4F7CFF.toInt())
            .setContentTitle(contentTitle)
            .setContentText(firstLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(
                if (isUrgentPriority) NotificationCompat.PRIORITY_MAX
                else NotificationCompat.PRIORITY_HIGH
            )
            .setCategory(
                if (isUrgentPriority) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_REMINDER
            )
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
     * 周期任务通知栏点击「已完成」后，通过无声 channel_info 展示 4 秒反馈通知并附「撤销」按钮
     */
    fun showRecurringDoneFeedback(
        completedTaskId: Long,
        taskTitle: String,
        nextRemindMillis: Long,
        timezone: String
    ) {
        if (!hasNotificationPermission()) return
        ensureInfoChannel()

        val nextText = TimeUtils.formatFriendly(nextRemindMillis, timezone)
        val undoPi = buildActionPendingIntent(completedTaskId, ACTION_UNDO_DONE, 4)

        val notification = NotificationCompat.Builder(context, CHANNEL_INFO)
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

    /** 弹出 5 秒后台提醒自测通知（用于验证锁屏/后台亮屏、横幅与提示音通道畅通） */
    fun showTestReminderNotification(soundMode: ReminderSoundMode = ReminderSoundMode.MARIMBA) {
        if (!hasNotificationPermission()) return
        ensureChannels(soundMode)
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

        val notification = NotificationCompat.Builder(context, urgentChannelId(soundMode))
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF4F7CFF.toInt())
            .setContentTitle("后台提醒通道正常")
            .setContentText("系统闹钟已准点穿透后台冻结（当前音效：${soundMode.label}）")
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
