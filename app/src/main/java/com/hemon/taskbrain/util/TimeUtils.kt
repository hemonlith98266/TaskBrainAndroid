package com.hemon.taskbrain.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 时区与提醒时间计算工具类
 * 默认时区为 Europe/Belgrade，自动适配冬夏令时。
 */
object TimeUtils {

    const val DEFAULT_TIMEZONE = "Europe/Belgrade"

    private val fullFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    private val shortFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.US)

    private val timeOnlyFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    private val promptFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm (EEEE, zzzz, XXX)", Locale.CHINA)

    /** 安全解析时区 ID，非法时回退至默认时区 */
    fun safeZoneId(zoneIdStr: String?): ZoneId {
        if (zoneIdStr.isNullOrBlank()) return ZoneId.of(DEFAULT_TIMEZONE)
        return runCatching { ZoneId.of(zoneIdStr.trim()) }
            .getOrElse { ZoneId.of(DEFAULT_TIMEZONE) }
    }

    /** 格式化当前时间为注入给 AI Prompt 的高精度带星期与时区字符串 */
    fun formatNowForPrompt(zoneIdStr: String, nowMillis: Long = System.currentTimeMillis()): String {
        val zone = safeZoneId(zoneIdStr)
        return Instant.ofEpochMilli(nowMillis).atZone(zone).format(promptFormatter)
    }

    /** 将时间戳格式化为标准 YYYY-MM-DD HH:mm */
    fun formatDateTime(millis: Long, zoneIdStr: String): String {
        val zone = safeZoneId(zoneIdStr)
        return Instant.ofEpochMilli(millis).atZone(zone).format(fullFormatter)
    }

    /** 友好展示时间（今天/明天/具体日期） */
    fun formatFriendly(millis: Long, zoneIdStr: String, nowMillis: Long = System.currentTimeMillis()): String {
        val zone = safeZoneId(zoneIdStr)
        val target = Instant.ofEpochMilli(millis).atZone(zone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val targetDate = target.toLocalDate()
        val timePart = target.format(timeOnlyFormatter)
        return when (targetDate) {
            today -> "今天 $timePart"
            today.plusDays(1) -> "明天 $timePart"
            today.minusDays(1) -> "昨天 $timePart"
            else -> target.format(shortFormatter)
        }
    }

    /** 解析 YYYY-MM-DD HH:mm（兼容带秒或 T 分隔符）为毫秒时间戳 */
    fun parseDateTimeMillis(raw: String?, zoneIdStr: String): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().replace('T', ' ')
        val zone = safeZoneId(zoneIdStr)
        val candidates = listOf(
            cleaned.take(16),
            cleaned
        )
        for (text in candidates) {
            runCatching {
                val ldt = LocalDateTime.parse(text, fullFormatter)
                return ldt.atZone(zone).toInstant().toEpochMilli()
            }
        }
        return runCatching {
            Instant.parse(raw.trim()).toEpochMilli()
        }.getOrNull()
    }

    /**
     * 计算“明早 9:30”时间戳：
     * 按设定时区，00:00–07:59 落当日 09:30，其余时段落次日 09:30。
     */
    fun computeNextMorning930(zoneIdStr: String, nowMillis: Long = System.currentTimeMillis()): Long {
        val zone = safeZoneId(zoneIdStr)
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val targetDate: LocalDate = if (nowZoned.hour < 8) {
            nowZoned.toLocalDate()
        } else {
            nowZoned.toLocalDate().plusDays(1)
        }
        return ZonedDateTime.of(targetDate, LocalTime.of(9, 30), zone)
            .toInstant()
            .toEpochMilli()
    }

    /**
     * 计算自动复催的下一次触发时间：
     * 仅针对自动复催（nagCount >= 1）开启夜间静默时，若目标时间落在 23:30–08:30，
     * 则自动挂起到下一个 09:00 继续催办。
     */
    fun computeNextNagTime(
        nowMillis: Long,
        intervalMinutes: Int,
        quietHoursEnabled: Boolean,
        zoneIdStr: String
    ): Long {
        val rawNextMillis = nowMillis + intervalMinutes.coerceAtLeast(1) * 60_000L
        if (!quietHoursEnabled) return rawNextMillis

        val zone = safeZoneId(zoneIdStr)
        val candidate = Instant.ofEpochMilli(rawNextMillis).atZone(zone)
        val localTime = candidate.toLocalTime()
        val quietStart = LocalTime.of(23, 30)
        val quietEnd = LocalTime.of(8, 30)

        return when {
            !localTime.isBefore(quietStart) -> {
                // 23:30 - 23:59:59 -> 次日 09:00
                ZonedDateTime.of(candidate.toLocalDate().plusDays(1), LocalTime.of(9, 0), zone)
                    .toInstant()
                    .toEpochMilli()
            }
            localTime.isBefore(quietEnd) -> {
                // 00:00 - 08:29:59 -> 当日 09:00
                ZonedDateTime.of(candidate.toLocalDate(), LocalTime.of(9, 0), zone)
                    .toInstant()
                    .toEpochMilli()
            }
            else -> rawNextMillis
        }
    }

    /** 获取设定时区下“今天结束（次日 00:00）”的时间戳，用于区分今日与逾期任务 */
    fun endOfTodayMillis(zoneIdStr: String, nowMillis: Long = System.currentTimeMillis()): Long {
        val zone = safeZoneId(zoneIdStr)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return ZonedDateTime.of(today.plusDays(1), LocalTime.MIDNIGHT, zone)
            .toInstant()
            .toEpochMilli()
    }
}
