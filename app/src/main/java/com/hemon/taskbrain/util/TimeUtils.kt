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
 * 夜间免打扰配置（区分工作日与周末/手动节假日）
 */
data class QuietHoursConfig(
    val enabled: Boolean = true,
    val weekdayStartMinutes: Int = 23 * 60,
    val weekdayEndMinutes: Int = 8 * 60 + 30,
    val weekendStartMinutes: Int = 0,
    val weekendEndMinutes: Int = 10 * 60,
    val holidayDates: Set<String> = emptySet()
)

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

    private val defaultZoneId: ZoneId by lazy { ZoneId.of(DEFAULT_TIMEZONE) }
    @Volatile private var lastZoneRaw: String? = null
    @Volatile private var lastZoneResolved: ZoneId? = null

    /** 安全解析时区 ID（带最近结果缓存，避免批量转换时反复 ZoneId.of 查表），非法时回退至默认时区 */
    fun safeZoneId(zoneIdStr: String?): ZoneId {
        val raw = zoneIdStr?.trim()
        if (raw.isNullOrEmpty()) return defaultZoneId
        val cachedRaw = lastZoneRaw
        val cachedZone = lastZoneResolved
        if (cachedZone != null && cachedRaw == raw) return cachedZone
        val resolved = runCatching { ZoneId.of(raw) }.getOrElse { defaultZoneId }
        lastZoneRaw = raw
        lastZoneResolved = resolved
        return resolved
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
    fun toLocalDate(millis: Long, zoneIdStr: String): LocalDate =
        toLocalDate(millis, safeZoneId(zoneIdStr))

    /** 已解析时区重载：批量日期归组时复用同一个 ZoneId，避免重复解析 */
    fun toLocalDate(millis: Long, zone: ZoneId): LocalDate {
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
     * 计算“明天 09:30”时间戳（严格落到次日 09:30，供今日界面左滑「排到明天」使用）
     */
    fun computeTomorrow930(zoneIdStr: String, nowMillis: Long = System.currentTimeMillis()): Long {
        val zone = safeZoneId(zoneIdStr)
        val tomorrow = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().plusDays(1)
        return ZonedDateTime.of(tomorrow, LocalTime.of(9, 30), zone)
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
        zoneIdStr: String,
        holidayDates: Set<String> = emptySet()
    ): Long {
        val zone = safeZoneId(zoneIdStr)
        val baseZdt = Instant.ofEpochMilli(baseOccurrenceMillis).atZone(zone)
        val wallTime = baseZdt.toLocalTime()
        val effectiveAnchorDay = (anchorDay ?: baseZdt.dayOfMonth).coerceIn(1, 31)

        var candidate: ZonedDateTime = when (RecurrenceRule.sanitize(rule)) {
            RecurrenceRule.DAILY -> baseZdt.plusDays(1)
            RecurrenceRule.WEEKDAYS -> {
                var d = baseZdt.toLocalDate().plusDays(1)
                while (isRestDay(d, holidayDates)) {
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
                    while (isRestDay(d, holidayDates)) {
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

    /** 判断某日是否为休息日（周六、周日或用户手动添加的节假日 YYYY-MM-DD） */
    fun isRestDay(date: LocalDate, holidayDates: Set<String>): Boolean {
        return date.dayOfWeek == DayOfWeek.SATURDAY ||
            date.dayOfWeek == DayOfWeek.SUNDAY ||
            date.toString() in holidayDates
    }

    /** 判断指定时间戳是否落在夜间免打扰区间内（自动区分工作日与周末/节假日） */
    fun isInQuietHours(
        millis: Long,
        zoneIdStr: String,
        config: QuietHoursConfig
    ): Boolean {
        if (!config.enabled) return false
        val zone = safeZoneId(zoneIdStr)
        val zdt = Instant.ofEpochMilli(millis).atZone(zone)
        val today = zdt.toLocalDate()
        val time = zdt.toLocalTime()

        val todayRest = isRestDay(today, config.holidayDates)
        val todayStartMin = (if (todayRest) config.weekendStartMinutes else config.weekdayStartMinutes).coerceIn(0, 23 * 60 + 59)
        val todayEndMin = (if (todayRest) config.weekendEndMinutes else config.weekdayEndMinutes).coerceIn(0, 23 * 60 + 59)
        if (todayStartMin == todayEndMin) return false

        val todayStart = LocalTime.of(todayStartMin / 60, todayStartMin % 60)
        val todayEnd = LocalTime.of(todayEndMin / 60, todayEndMin % 60)

        // 1) 同日区间（如 00:00 – 10:00）
        if (!todayStart.isAfter(todayEnd)) {
            if (!time.isBefore(todayStart) && time.isBefore(todayEnd)) return true
        } else {
            // 2) 跨午夜区间的晚间段（如 >= 23:00）
            if (!time.isBefore(todayStart)) return true
            // 3) 跨午夜区间的清晨段（< 今天对应的结束时间）
            if (time.isBefore(todayEnd)) return true
        }

        // 4) 兼容前一天跨午夜进入今天清晨（如周五 23:00 开始 -> 周六 00:00..10:00）
        val yesterday = today.minusDays(1)
        val yRest = isRestDay(yesterday, config.holidayDates)
        val yStartMin = (if (yRest) config.weekendStartMinutes else config.weekdayStartMinutes).coerceIn(0, 23 * 60 + 59)
        val yEndMin = (if (yRest) config.weekendEndMinutes else config.weekdayEndMinutes).coerceIn(0, 23 * 60 + 59)
        if (yStartMin > yEndMin && time.isBefore(todayEnd)) {
            return true
        }
        return false
    }

    /** 计算下一次夜间免打扰结束的精确时间戳（按唤醒当天的工作日/周末节假日规则决定几点恢复） */
    fun nextQuietEndMillis(
        nowMillis: Long,
        zoneIdStr: String,
        config: QuietHoursConfig
    ): Long {
        val zone = safeZoneId(zoneIdStr)
        val zdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val today = zdt.toLocalDate()
        val time = zdt.toLocalTime()

        val todayRest = isRestDay(today, config.holidayDates)
        val todayEndMin = (if (todayRest) config.weekendEndMinutes else config.weekdayEndMinutes).coerceIn(0, 23 * 60 + 59)
        val todayEnd = LocalTime.of(todayEndMin / 60, todayEndMin % 60)

        return if (time.isBefore(todayEnd)) {
            ZonedDateTime.of(today, todayEnd, zone).toInstant().toEpochMilli()
        } else {
            val tomorrow = today.plusDays(1)
            val tomorrowRest = isRestDay(tomorrow, config.holidayDates)
            val tomorrowEndMin = (if (tomorrowRest) config.weekendEndMinutes else config.weekdayEndMinutes).coerceIn(0, 23 * 60 + 59)
            val tomorrowEnd = LocalTime.of(tomorrowEndMin / 60, tomorrowEndMin % 60)
            ZonedDateTime.of(tomorrow, tomorrowEnd, zone).toInstant().toEpochMilli()
        }
    }

    /**
     * 计算自动复催的下一次触发时间（支持区分工作日与周末/节假日免打扰）
     */
    fun computeNextNagTime(
        nowMillis: Long,
        intervalMinutes: Int,
        quietConfig: QuietHoursConfig,
        zoneIdStr: String
    ): Long {
        val rawNextMillis = nowMillis + intervalMinutes.coerceAtLeast(1) * 60_000L
        if (!quietConfig.enabled) return rawNextMillis
        return if (isInQuietHours(rawNextMillis, zoneIdStr, quietConfig)) {
            nextQuietEndMillis(rawNextMillis, zoneIdStr, quietConfig)
        } else {
            rawNextMillis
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
