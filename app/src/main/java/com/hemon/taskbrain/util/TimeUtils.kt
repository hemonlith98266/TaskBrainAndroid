package com.hemon.taskbrain.util

import com.hemon.taskbrain.data.local.RecurrenceRule
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * 时区、周期锚点与提醒时间计算工具类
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

    /** 获取指定时间戳在设定时区下的 LocalDate */
    fun toLocalDate(millis: Long, zoneIdStr: String): LocalDate {
        val zone = safeZoneId(zoneIdStr)
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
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

    /** 格式化简洁倒计时/逾期时长（如 剩45m / 逾期2h / 剩3天） */
    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = (targetMillis - nowMillis) / 60_000L
        val absMin = abs(diffMin)
        val amount = when {
            absMin < 60 -> "${absMin.coerceAtLeast(1)}m"
            absMin < 24 * 60 -> "${absMin / 60}h"
            else -> "${absMin / (24 * 60)}天"
        }
        return if (diffMin >= 0) "剩 $amount" else "逾期 $amount"
    }

    /** 解析 YYYY-MM-DD HH:mm 或 ISO-8601 时间字符串为毫秒时间戳 */
    fun parseDateTimeMillis(raw: String?, zoneIdStr: String): Long? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        // 优先尝试带时区偏移的 ISO-8601（例如 2026-12-24T09:00:00+01:00）
        runCatching {
            return ZonedDateTime.parse(trimmed).toInstant().toEpochMilli()
        }
        val cleaned = trimmed.replace('T', ' ')
        val zone = safeZoneId(zoneIdStr)
        val candidates = listOf(cleaned.take(16), cleaned)
        for (text in candidates) {
            runCatching {
                val ldt = LocalDateTime.parse(text, fullFormatter)
                return ldt.atZone(zone).toInstant().toEpochMilli()
            }
        }
        return runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()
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
     * 智能顺延：上午显示并落 下午 14:00；下午显示并落 今晚 20:00；20:00 后显示并落 明早 9:30
     */
    fun computeSmartSnooze(zoneIdStr: String, nowMillis: Long = System.currentTimeMillis()): Pair<String, Long> {
        val zone = safeZoneId(zoneIdStr)
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zone)
        return when {
            nowZoned.hour < 12 -> {
                val target = ZonedDateTime.of(nowZoned.toLocalDate(), LocalTime.of(14, 0), zone)
                "下午 14:00" to target.toInstant().toEpochMilli()
            }
            nowZoned.hour < 20 -> {
                val target = ZonedDateTime.of(nowZoned.toLocalDate(), LocalTime.of(20, 0), zone)
                "今晚 20:00" to target.toInstant().toEpochMilli()
            }
            else -> {
                "明早 9:30" to computeNextMorning930(zoneIdStr, nowMillis)
            }
        }
    }

    /** 计算“今晚 20:00”（若已过 19:50 则顺延至明晚 20:00） */
    fun computeTonight20(zoneIdStr: String, nowMillis: Long = System.currentTimeMillis()): Long {
        val zone = safeZoneId(zoneIdStr)
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val today20 = ZonedDateTime.of(nowZoned.toLocalDate(), LocalTime.of(20, 0), zone)
        val target = if (nowZoned.isBefore(today20.minusMinutes(10))) today20 else today20.plusDays(1)
        return target.toInstant().toEpochMilli()
    }

    /** 计算“周末”（本周六 10:00，若当前已是周六 10:00 后或周日则落下一周六 10:00） */
    fun computeWeekend10(zoneIdStr: String, nowMillis: Long = System.currentTimeMillis()): Long {
        val zone = safeZoneId(zoneIdStr)
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var date = nowZoned.toLocalDate()
        while (date.dayOfWeek != DayOfWeek.SATURDAY) {
            date = date.plusDays(1)
        }
        var target = ZonedDateTime.of(date, LocalTime.of(10, 0), zone)
        if (!target.isAfter(nowZoned.plusMinutes(5))) {
            target = target.plusWeeks(1)
        }
        return target.toInstant().toEpochMilli()
    }

    /**
     * 周期重复任务下一期计算（严格基于原计划锚点 + 周期，只取严格晚于 nowMillis 的最近一期）：
     * - DAILY：每天保持当地墙钟时刻
     * - WEEKDAYS：仅周一至周五，自动跳过周末
     * - WEEKLY：每周同星期几同墙钟时刻
     * - MONTHLY：严格基于 anchorDay（1-31）与 YearMonth，1/31 -> 2/28 -> 3/31 永不漂移
     */
    fun computeNextRecurrenceMillis(
        baseOccurrenceMillis: Long,
        rule: String,
        anchorDay: Int?,
        nowMillis: Long,
        zoneIdStr: String
    ): Long {
        val zone = safeZoneId(zoneIdStr)
        val baseZdt = Instant.ofEpochMilli(baseOccurrenceMillis).atZone(zone)
        val wallTime = baseZdt.toLocalTime()
        val effectiveAnchorDay = (anchorDay ?: baseZdt.dayOfMonth).coerceIn(1, 31)

        var candidate: ZonedDateTime = when (RecurrenceRule.sanitize(rule)) {
            RecurrenceRule.DAILY -> baseZdt.plusDays(1)
            RecurrenceRule.WEEKDAYS -> {
                var d = baseZdt.toLocalDate().plusDays(1)
                while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) {
                    d = d.plusDays(1)
                }
                ZonedDateTime.of(d, wallTime, zone)
            }
            RecurrenceRule.WEEKLY -> baseZdt.plusWeeks(1)
            RecurrenceRule.MONTHLY -> {
                val ym = YearMonth.from(baseZdt.toLocalDate()).plusMonths(1)
                val day = minOf(effectiveAnchorDay, ym.lengthOfMonth())
                ZonedDateTime.of(ym.atDay(day), wallTime, zone)
            }
            else -> return baseOccurrenceMillis
        }

        // 若逾期多期，直接快进到严格晚于 nowMillis 的最近一期，绝不补生成欠账
        var guard = 0
        while (candidate.toInstant().toEpochMilli() <= nowMillis && guard < 1000) {
            guard++
            candidate = when (RecurrenceRule.sanitize(rule)) {
                RecurrenceRule.DAILY -> candidate.plusDays(1)
                RecurrenceRule.WEEKDAYS -> {
                    var d = candidate.toLocalDate().plusDays(1)
                    while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) {
                        d = d.plusDays(1)
                    }
                    ZonedDateTime.of(d, wallTime, zone)
                }
                RecurrenceRule.WEEKLY -> candidate.plusWeeks(1)
                RecurrenceRule.MONTHLY -> {
                    val ym = YearMonth.from(candidate.toLocalDate()).plusMonths(1)
                    val day = minOf(effectiveAnchorDay, ym.lengthOfMonth())
                    ZonedDateTime.of(ym.atDay(day), wallTime, zone)
                }
                else -> break
            }
        }
        return candidate.toInstant().toEpochMilli()
    }

    /** 判断指定时间戳是否落在用户设定的夜间免打扰区间内 */
    fun isInQuietHours(
        millis: Long,
        zoneIdStr: String,
        quietStartMinutes: Int,
        quietEndMinutes: Int
    ): Boolean {
        if (quietStartMinutes == quietEndMinutes) return false
        val zone = safeZoneId(zoneIdStr)
        val localTime = Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
        val s = quietStartMinutes.coerceIn(0, 23 * 60 + 59)
        val e = quietEndMinutes.coerceIn(0, 23 * 60 + 59)
        val quietStart = LocalTime.of(s / 60, s % 60)
        val quietEnd = LocalTime.of(e / 60, e % 60)
        return if (quietStart.isAfter(quietEnd)) {
            !localTime.isBefore(quietStart) || localTime.isBefore(quietEnd)
        } else {
            !localTime.isBefore(quietStart) && localTime.isBefore(quietEnd)
        }
    }

    /** 计算下一次夜间免打扰结束的精确时间戳 */
    fun nextQuietEndMillis(
        nowMillis: Long,
        zoneIdStr: String,
        quietStartMinutes: Int,
        quietEndMinutes: Int
    ): Long {
        val zone = safeZoneId(zoneIdStr)
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val s = quietStartMinutes.coerceIn(0, 23 * 60 + 59)
        val e = quietEndMinutes.coerceIn(0, 23 * 60 + 59)
        val quietStart = LocalTime.of(s / 60, s % 60)
        val quietEnd = LocalTime.of(e / 60, e % 60)
        val targetDate = if (quietStart.isAfter(quietEnd) && !nowZdt.toLocalTime().isBefore(quietStart)) {
            nowZdt.toLocalDate().plusDays(1)
        } else {
            nowZdt.toLocalDate()
        }
        return ZonedDateTime.of(targetDate, quietEnd, zone).toInstant().toEpochMilli()
    }

    /**
     * 计算自动复催的下一次触发时间：
     * 开启夜间免打扰时，若目标时间落在用户设定的 [quietStartMinutes, quietEndMinutes) 区间内，
     * 自动顺延至该免打扰时段结束时刻（quietEnd）准点恢复提醒（支持跨午夜与同日区间）。
     */
    fun computeNextNagTime(
        nowMillis: Long,
        intervalMinutes: Int,
        quietHoursEnabled: Boolean,
        zoneIdStr: String,
        quietStartMinutes: Int = 23 * 60,
        quietEndMinutes: Int = 8 * 60 + 30
    ): Long {
        val rawNextMillis = nowMillis + intervalMinutes.coerceAtLeast(1) * 60_000L
        if (!quietHoursEnabled || quietStartMinutes == quietEndMinutes) return rawNextMillis

        val zone = safeZoneId(zoneIdStr)
        val candidate = Instant.ofEpochMilli(rawNextMillis).atZone(zone)
        val localTime = candidate.toLocalTime()
        val s = quietStartMinutes.coerceIn(0, 23 * 60 + 59)
        val e = quietEndMinutes.coerceIn(0, 23 * 60 + 59)
        val quietStart = LocalTime.of(s / 60, s % 60)
        val quietEnd = LocalTime.of(e / 60, e % 60)

        return if (quietStart.isAfter(quietEnd)) {
            // 跨午夜免打扰（如 23:00 – 08:30）
            when {
                !localTime.isBefore(quietStart) -> {
                    ZonedDateTime.of(candidate.toLocalDate().plusDays(1), quietEnd, zone)
                        .toInstant()
                        .toEpochMilli()
                }
                localTime.isBefore(quietEnd) -> {
                    ZonedDateTime.of(candidate.toLocalDate(), quietEnd, zone)
                        .toInstant()
                        .toEpochMilli()
                }
                else -> rawNextMillis
            }
        } else {
            // 同日免打扰（如 01:00 – 08:00）
            if (!localTime.isBefore(quietStart) && localTime.isBefore(quietEnd)) {
                ZonedDateTime.of(candidate.toLocalDate(), quietEnd, zone)
                    .toInstant()
                    .toEpochMilli()
            } else {
                rawNextMillis
            }
        }
    }

    /** 获取设定时区下“今天结束（次日 00:00）”的时间戳 */
    fun endOfTodayMillis(zoneIdStr: String, nowMillis: Long = System.currentTimeMillis()): Long {
        val zone = safeZoneId(zoneIdStr)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return ZonedDateTime.of(today.plusDays(1), LocalTime.MIDNIGHT, zone)
            .toInstant()
            .toEpochMilli()
    }
}
