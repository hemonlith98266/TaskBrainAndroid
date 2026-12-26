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
import java.time.temporal.ChronoUnit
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
 * 默认跟随手机系统时区（SYSTEM），自动适配跨时区移动与冬夏令时，并提供全中文城市显示。
 */
object TimeUtils {

    /** 特殊哨兵值：动态读取手机系统当前时区（系统时区变更时自动切换） */
    const val SYSTEM_TIMEZONE = "SYSTEM"
    const val DEFAULT_TIMEZONE = SYSTEM_TIMEZONE

    /** 常用中文城市时区目录（IANA ID -> 中文城市名） */
    val CHINESE_TIMEZONE_NAMES: LinkedHashMap<String, String> = linkedMapOf(
        "Asia/Shanghai" to "北京 / 上海",
        "Asia/Chongqing" to "重庆",
        "Asia/Hong_Kong" to "香港",
        "Asia/Macau" to "澳门",
        "Asia/Taipei" to "台北",
        "Asia/Tokyo" to "东京",
        "Asia/Seoul" to "首尔",
        "Asia/Singapore" to "新加坡",
        "Asia/Kuala_Lumpur" to "吉隆坡",
        "Asia/Bangkok" to "曼谷",
        "Asia/Ho_Chi_Minh" to "胡志明市",
        "Asia/Jakarta" to "雅加达",
        "Asia/Manila" to "马尼拉",
        "Asia/Kolkata" to "新德里 / 孟买",
        "Asia/Dubai" to "迪拜",
        "Asia/Riyadh" to "利雅得",
        "Europe/Belgrade" to "贝尔格莱德",
        "Europe/Berlin" to "柏林",
        "Europe/Munich" to "慕尼黑",
        "Europe/Frankfurt" to "法兰克福",
        "Europe/London" to "伦敦",
        "Europe/Paris" to "巴黎",
        "Europe/Zurich" to "苏黎世",
        "Europe/Vienna" to "维也纳",
        "Europe/Amsterdam" to "阿姆斯特丹",
        "Europe/Brussels" to "布鲁塞尔",
        "Europe/Rome" to "罗马",
        "Europe/Madrid" to "马德里",
        "Europe/Lisbon" to "里斯本",
        "Europe/Prague" to "布拉格",
        "Europe/Budapest" to "布达佩斯",
        "Europe/Warsaw" to "华沙",
        "Europe/Athens" to "雅典",
        "Europe/Istanbul" to "伊斯坦布尔",
        "Europe/Stockholm" to "斯德哥尔摩",
        "Europe/Oslo" to "奥斯陆",
        "Europe/Helsinki" to "赫尔辛基",
        "Europe/Moscow" to "莫斯科",
        "America/New_York" to "纽约",
        "America/Chicago" to "芝加哥",
        "America/Denver" to "丹佛",
        "America/Los_Angeles" to "洛杉矶",
        "America/Toronto" to "多伦多",
        "America/Vancouver" to "温哥华",
        "America/Mexico_City" to "墨西哥城",
        "America/Sao_Paulo" to "圣保罗",
        "Australia/Sydney" to "悉尼",
        "Australia/Melbourne" to "墨尔本",
        "Australia/Brisbane" to "布里斯班",
        "Australia/Perth" to "珀斯",
        "Pacific/Auckland" to "奥克兰",
        "UTC" to "协调世界时"
    )

    /** 设置页高频快捷城市列表 */
    val QUICK_PICK_TIMEZONES: List<String> = listOf(
        "Asia/Shanghai",
        "Europe/Belgrade",
        "Europe/Berlin",
        "Europe/London",
        "Asia/Tokyo",
        "Asia/Singapore",
        "America/New_York",
        "America/Los_Angeles"
    )

    private val fullFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    private val flexibleDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-M-d H:mm", Locale.US)

    private val flexibleDateTimeSecFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-M-d H:mm:ss", Locale.US)

    private val flexibleDateOnlyFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-M-d", Locale.US)

    private val shortFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.US)

    private val timeOnlyFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    private val promptFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm (EEEE, zzzz, XXX)", Locale.CHINA)

    @Volatile private var lastZoneCache: Pair<String, ZoneId>? = null

    /** 判断配置是否为「跟随系统自动切换」模式 */
    fun isFollowSystemTimezone(zoneIdStr: String?): Boolean {
        val raw = zoneIdStr?.trim()
        return raw.isNullOrEmpty() || raw.equals(SYSTEM_TIMEZONE, ignoreCase = true)
    }

    /** 安全解析时区 ID：SYSTEM/空值实时读取系统时区（单次原子 Pair 缓存，避免多线程读写错配） */
    fun safeZoneId(zoneIdStr: String?): ZoneId {
        if (isFollowSystemTimezone(zoneIdStr)) {
            return ZoneId.systemDefault()
        }
        val raw = zoneIdStr!!.trim()
        val cached = lastZoneCache
        if (cached != null && cached.first == raw) return cached.second
        val resolved = runCatching { ZoneId.of(raw) }.getOrElse { ZoneId.systemDefault() }
        lastZoneCache = raw to resolved
        return resolved
    }

    /** 格式化 UTC 偏移量（如 UTC+8、UTC+1、UTC+5:30） */
    fun formatUtcOffset(zone: ZoneId, nowMillis: Long = System.currentTimeMillis()): String {
        val offset = zone.rules.getOffset(Instant.ofEpochMilli(nowMillis))
        val totalSec = offset.totalSeconds
        if (totalSec == 0) return "UTC+0"
        val sign = if (totalSec >= 0) "+" else "-"
        val absSec = abs(totalSec)
        val hours = absSec / 3600
        val mins = (absSec % 3600) / 60
        return if (mins == 0) "UTC$sign$hours" else "UTC$sign$hours:${"%02d".format(Locale.US, mins)}"
    }

    /** 将任意时区 ID（或 SYSTEM）转为自然中文显示（如「贝尔格莱德 (UTC+1)」） */
    fun formatTimezoneChinese(
        zoneIdStr: String?,
        includeOffset: Boolean = true,
        includeAutoPrefix: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val isAuto = isFollowSystemTimezone(zoneIdStr)
        val zone = safeZoneId(zoneIdStr)
        val cityName = CHINESE_TIMEZONE_NAMES[zone.id] ?: run {
            val tz = java.util.TimeZone.getTimeZone(zone.id)
            val inDst = zone.rules.isDaylightSavings(Instant.ofEpochMilli(nowMillis))
            val zh = tz.getDisplayName(inDst, java.util.TimeZone.LONG, Locale.SIMPLIFIED_CHINESE)
            if (!zh.isNullOrBlank() && !zh.startsWith("GMT")) {
                zh
            } else {
                zone.id.substringAfterLast('/').replace('_', ' ')
            }
        }
        val base = if (includeOffset) "$cityName (${formatUtcOffset(zone, nowMillis)})" else cityName
        return if (isAuto && includeAutoPrefix) "跟随系统 · $base" else base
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
        val isRemaining = targetMillis >= nowMillis
        val absMin = abs(targetMillis - nowMillis) / 60_000L
        val amount = when {
            absMin < 60 -> "${absMin.coerceAtLeast(1)}m"
            absMin < 24 * 60 -> "${absMin / 60}h"
            else -> "${absMin / (24 * 60)}天"
        }
        return if (isRemaining) "剩 $amount" else "逾期 $amount"
    }

    /** 解析 YYYY-MM-DD HH:mm、弹性单位数日期、纯日期 YYYY-MM-DD 或带时区偏移 ISO-8601 字符串 */
    fun parseDateTimeMillis(raw: String?, zoneIdStr: String): Long? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        // 1. 优先尝试带时区偏移或 Z 的 ISO-8601（兼容用空格分隔日期与时间，如 "2026-12-24 09:00:00+08:00"）
        val isoNormalized = trimmed.replace(Regex("""^(\d{4}-\d{2}-\d{2})\s+(\d{2}:\d{2})"""), "$1T$2")
        runCatching {
            return ZonedDateTime.parse(isoNormalized).toInstant().toEpochMilli()
        }
        runCatching {
            return Instant.parse(isoNormalized).toEpochMilli()
        }
        // 2. 无时区偏移的本地墙钟格式（严格 + 单位数弹性 + 带秒）
        val cleaned = trimmed.replace('T', ' ')
        val zone = safeZoneId(zoneIdStr)
        val formatters = listOf(fullFormatter, flexibleDateTimeSecFormatter, flexibleDateTimeFormatter)
        for (fmt in formatters) {
            runCatching {
                val ldt = LocalDateTime.parse(cleaned, fmt)
                return ldt.atZone(zone).toInstant().toEpochMilli()
            }
        }
        // 3. 兼容仅输出日期（如 due_time = "2026-12-24"）
        runCatching {
            val ld = LocalDate.parse(cleaned, flexibleDateOnlyFormatter)
            return ZonedDateTime.of(ld, LocalTime.of(9, 30), zone).toInstant().toEpochMilli()
        }
        return null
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
     * 将任务“排到今天”：
     * - 若原任务时间点落在今天且尚未过去（晚于当前 +5 分钟），保留原墙钟时刻拉回今天；
     * - 否则落到 当前 +30 分钟（上限当日 23:59），确保立即出现在「今日」待办并准点响铃。
     */
    fun computePullToTodayMillis(
        originalRemindMillis: Long,
        zoneIdStr: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val zone = safeZoneId(zoneIdStr)
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val today = nowZoned.toLocalDate()
        val originalWallTime = Instant.ofEpochMilli(originalRemindMillis).atZone(zone).toLocalTime()
        val candidateToday = ZonedDateTime.of(today, originalWallTime, zone).toInstant().toEpochMilli()
        val endOfTodayLatest = ZonedDateTime.of(today.plusDays(1), LocalTime.MIDNIGHT, zone)
            .toInstant().toEpochMilli() - 60_000L
        return if (candidateToday > nowMillis + 5 * 60_000L) {
            candidateToday.coerceAtMost(endOfTodayLatest)
        } else if (nowMillis < endOfTodayLatest) {
            (nowMillis + 30 * 60_000L).coerceAtMost(endOfTodayLatest)
        } else {
            nowMillis + 60_000L
        }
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
        val sanitized = RecurrenceRule.sanitize(rule)
        val baseZdt = Instant.ofEpochMilli(baseOccurrenceMillis).atZone(zone)
        val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val wallTime = baseZdt.toLocalTime()
        val effectiveAnchorDay = (anchorDay ?: baseZdt.dayOfMonth).coerceIn(1, 31)

        fun zdtOn(date: LocalDate): ZonedDateTime = ZonedDateTime.of(date, wallTime, zone)

        var candidate: ZonedDateTime = when (sanitized) {
            RecurrenceRule.DAILY -> {
                val baseDate = baseZdt.toLocalDate()
                val startDate = if (baseDate.isBefore(nowDate)) nowDate else baseDate.plusDays(1)
                zdtOn(startDate)
            }
            RecurrenceRule.WEEKDAYS -> {
                val baseDate = baseZdt.toLocalDate()
                var d = if (baseDate.isBefore(nowDate)) nowDate else baseDate.plusDays(1)
                while (isRestDay(d, holidayDates)) {
                    d = d.plusDays(1)
                }
                zdtOn(d)
            }
            RecurrenceRule.WEEKLY -> {
                val baseDate = baseZdt.toLocalDate()
                val nextDate = if (baseDate.isBefore(nowDate)) {
                    val weeksBehind = ChronoUnit.WEEKS.between(baseDate, nowDate)
                    baseDate.plusWeeks(weeksBehind.coerceAtLeast(1L))
                } else {
                    baseDate.plusWeeks(1)
                }
                zdtOn(nextDate)
            }
            RecurrenceRule.MONTHLY -> {
                val baseYm = YearMonth.from(baseZdt.toLocalDate())
                val nowYm = YearMonth.from(nowDate)
                val targetYm = if (baseYm.isBefore(nowYm)) nowYm else baseYm.plusMonths(1)
                val day = minOf(effectiveAnchorDay, targetYm.lengthOfMonth())
                zdtOn(targetYm.atDay(day))
            }
            else -> return baseOccurrenceMillis
        }

        // 精细向前步进直至严格晚于 nowMillis（跨数年逾期已在上方 O(1) 快进，此处至多循环数次）
        var guard = 0
        while (candidate.toInstant().toEpochMilli() <= nowMillis && guard < 400) {
            guard++
            candidate = when (sanitized) {
                RecurrenceRule.DAILY -> zdtOn(candidate.toLocalDate().plusDays(1))
                RecurrenceRule.WEEKDAYS -> {
                    var d = candidate.toLocalDate().plusDays(1)
                    while (isRestDay(d, holidayDates)) {
                        d = d.plusDays(1)
                    }
                    zdtOn(d)
                }
                RecurrenceRule.WEEKLY -> zdtOn(candidate.toLocalDate().plusWeeks(1))
                RecurrenceRule.MONTHLY -> {
                    val ym = YearMonth.from(candidate.toLocalDate()).plusMonths(1)
                    val day = minOf(effectiveAnchorDay, ym.lengthOfMonth())
                    zdtOn(ym.atDay(day))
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

        // 4) 兼容前一天跨午夜进入今天清晨（如周五 23:00 开始 -> 周六清晨；若今天是午间同日窗如 13:00–15:00，清晨止于昨天的结束时刻 yEnd）
        val yesterday = today.minusDays(1)
        val yRest = isRestDay(yesterday, config.holidayDates)
        val yStartMin = (if (yRest) config.weekendStartMinutes else config.weekdayStartMinutes).coerceIn(0, 23 * 60 + 59)
        val yEndMin = (if (yRest) config.weekendEndMinutes else config.weekdayEndMinutes).coerceIn(0, 23 * 60 + 59)
        if (yStartMin > yEndMin) {
            val yEnd = LocalTime.of(yEndMin / 60, yEndMin % 60)
            val spilloverEnd = if (todayStartMin == 0 || todayStartMin > todayEndMin) todayEnd else yEnd
            if (time.isBefore(spilloverEnd)) return true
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
