package com.hemon.taskbrain.data.settings

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hemon.taskbrain.util.QuietHoursConfig
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "taskbrain_settings"
)

/**
 * 提醒音效模式（9 款高辨识度内置提示音 + 系统默认 + 仅震动）
 */
enum class ReminderSoundMode(
    val id: String,
    val label: String,
    val subtitle: String
) {
    MARIMBA("marimba", "气泡木琴", "默认 · 温润双音叮咚"),
    CHIME("chime", "晶莹风铃", "清越铃音余韵"),
    DROP("drop", "清脆水滴", "短促灵动水波声"),
    HARP("harp", "晶莹竖琴", "上行五声大调拨弦"),
    GLASS("glass", "清脆玻璃铃", "通透高频晶振叮咚"),
    PIANO("piano", "柔和钢琴", "温暖办公电钢双音"),
    PULSE("pulse", "科技脉冲", "干脆利落双脉冲"),
    BAMBOO("bamboo", "晨露竹韵", "空灵木质竹管双敲"),
    TRIPLE_DING("triple_ding", "清脆三连叮", "高优死磕防漏听三连音"),
    SYSTEM("system", "系统默认", "跟随手机系统提示音"),
    VIBRATE_ONLY("vibrate", "仅震动", "静音场合纯触感提醒");

    companion object {
        fun fromId(id: String?): ReminderSoundMode =
            entries.firstOrNull { it.id == id } ?: MARIMBA
    }
}

/**
 * 本地保存的多套 AI 模型配置方案（纯本机 DataStore 持久化）
 */
@Immutable
data class SavedAiProfile(
    val id: String,
    val name: String,
    val providerId: String,
    val baseUrl: String,
    val model: String,
    val apiKey: String,
    val disableThinking: Boolean = true
)

/**
 * 主题模式三态：跟随系统 / 浅色模式 / 深色模式
 */
enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色模式"),
    DARK("dark", "深色模式");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

/**
 * 票据卡片底部自定义快捷动作池（槽位 2、槽位 3 可选）
 */
enum class CardQuickAction(
    val id: String,
    val label: String,
    val description: String
) {
    SMART_SNOOZE("SMART_SNOOZE", "智能顺延", "上午→14:00 · 下午→20:00 · 晚间→明早9:30"),
    SNOOZE_15M("SNOOZE_15M", "+15m", "延后 15 分钟并重排闹钟"),
    SNOOZE_30M("SNOOZE_30M", "+30m", "延后 30 分钟并重排闹钟"),
    SNOOZE_1H("SNOOZE_1H", "+1h", "延后 1 小时并重排闹钟"),
    SNOOZE_2H("SNOOZE_2H", "+2h", "延后 2 小时并重排闹钟"),
    TONIGHT_20("TONIGHT_20", "今晚 20:00", "顺延至今天 20:00（已过则明晚）"),
    TOMORROW_930("TOMORROW_930", "明早 9:30", "顺延至设定时区下一个 09:30"),
    WEEKEND("WEEKEND", "周末", "顺延至本周六 10:00"),
    HARD_URGE_10M("HARD_URGE_10M", "10m 强催", "提升权重至 95 并 10 分钟后强闹钟"),
    AI_MICRO_STEP("AI_MICRO_STEP", "AI 拆一步", "直接进入手把手单步引导模式"),
    PIN_TODAY("PIN_TODAY", "置顶", "吸顶/取消吸顶锁定在列表顶部"),
    COPY_CONTENT("COPY_CONTENT", "复制", "一键复制标题与动作至剪贴板"),
    PICK_TIME("PICK_TIME", "改时间", "打开轻量快捷改时面板");

    companion object {
        fun fromId(id: String?, fallback: CardQuickAction): CardQuickAction =
            entries.firstOrNull { it.id == id } ?: fallback
    }
}

/**
 * 「今日」界面任务卡左滑快捷动作（默认排到明天 09:30，可在设置页自定义；右滑固定移入完成）
 */
enum class TodayLeftSwipeAction(
    val id: String,
    val label: String,
    val swipeHint: String,
    val releaseHint: String,
    val description: String,
    val removesFromToday: Boolean
) {
    TOMORROW_930("TOMORROW_930", "排到明天", "左滑排到明天", "松手排到明早 9:30", "顺延至明天 09:30 并自动移出今日列表", true),
    SMART_SNOOZE("SMART_SNOOZE", "智能顺延", "左滑智能顺延", "松手智能顺延", "上午→14:00 · 下午→20:00 · 晚间→明早9:30", false),
    SNOOZE_1H("SNOOZE_1H", "延后 1 小时", "左滑延后 1 小时", "松手延后 +1h", "提醒时间向后顺延 1 小时", false),
    SNOOZE_2H("SNOOZE_2H", "延后 2 小时", "左滑延后 2 小时", "松手延后 +2h", "提醒时间向后顺延 2 小时", false),
    TONIGHT_20("TONIGHT_20", "今晚 20:00", "左滑今晚 20:00", "松手今晚 20:00", "顺延至今天 20:00（已过则明晚）", false),
    WEEKEND("WEEKEND", "排到周末", "左滑排到周末", "松手排到周末", "顺延至本周六 10:00", true),
    TEMP_FOCUS("TEMP_FOCUS", "临时置顶焦点", "左滑置顶焦点", "松手置顶焦点", "置顶为当前唯一专注焦点卡", false),
    PIN_TODAY("PIN_TODAY", "置顶 / 取消置顶", "左滑切换置顶", "松手切换置顶", "锁定或取消锁定在列表顶部", false),
    ARCHIVE("ARCHIVE", "直接归档", "左滑归档", "松手归档", "直接收纳至历史档案库", true),
    DELETE("DELETE", "删除备忘", "左滑删除", "松手删除", "删除该条备忘（底部弹出撤销）", true),
    DISABLED("DISABLED", "关闭左滑", "", "", "禁用今日卡片左滑手势，仅保留右滑完成", false);

    companion object {
        fun fromId(id: String?): TodayLeftSwipeAction =
            entries.firstOrNull { it.id == id } ?: TOMORROW_930
    }
}

/**
 * 3 套懒人一键票据卡片预设
 */
enum class CardPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val slot2: CardQuickAction,
    val slot3: CardQuickAction
) {
    DEADLINE_GUARD(
        id = "deadline_guard",
        title = "防遗忘提醒",
        subtitle = "完成 · 延迟30分 · 智能推迟",
        slot2 = CardQuickAction.SNOOZE_30M,
        slot3 = CardQuickAction.SMART_SNOOZE
    ),
    ADHD_RELIEF(
        id = "adhd_relief",
        title = "分步拆解",
        subtitle = "完成 · 拆一步 · 今晚 20:00",
        slot2 = CardQuickAction.AI_MICRO_STEP,
        slot3 = CardQuickAction.TONIGHT_20
    ),
    QUICK_MEMO(
        id = "quick_memo",
        title = "快速处理",
        subtitle = "完成 · 智能推迟 · 复制内容",
        slot2 = CardQuickAction.SMART_SNOOZE,
        slot3 = CardQuickAction.COPY_CONTENT
    )
}

/**
 * 内置 4 套 OpenAI 兼容厂商预设
 */
enum class AiProviderPreset(
    val id: String,
    val displayName: String,
    val baseUrl: String,
    val defaultModel: String,
    val modelHint: String,
    val suggestedModels: List<String>
) {
    ZHIPU(
        id = "zhipu",
        displayName = "智谱 AI（免费起步推荐）",
        baseUrl = "https://open.bigmodel.cn/api/paas/v4",
        defaultModel = "glm-4.6v-flash",
        modelHint = "推荐 glm-4.6v-flash，支持下拉选择或探测官网最新模型",
        suggestedModels = listOf("glm-4.6v-flash", "glm-4.6v-flashx", "glm-4.5-flash", "glm-4-flash")
    ),
    VOLCENGINE(
        id = "volcengine",
        displayName = "火山方舟 / 豆包",
        baseUrl = "https://ark.cn-beijing.volces.com/api/v3",
        defaultModel = "doubao-seed-1.6-flash",
        modelHint = "支持下拉选择预设模型或手动填写自定义推理接入点 ID (ep-...)",
        suggestedModels = listOf("doubao-seed-1.6-flash", "doubao-seed-1.6", "doubao-1.5-pro-32k", "doubao-1.5-vision-pro-32k")
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        baseUrl = "https://api.deepseek.com",
        defaultModel = "deepseek-chat",
        modelHint = "支持下拉选择或探测官网动态，支持自动查询官方余额",
        suggestedModels = listOf("deepseek-chat", "deepseek-reasoner")
    ),
    CUSTOM(
        id = "custom",
        displayName = "自定义 OpenAI 兼容",
        baseUrl = "",
        defaultModel = "",
        modelHint = "自由填写兼容 /chat/completions 协议的 Base URL 与模型名",
        suggestedModels = emptyList()
    );

    companion object {
        fun fromId(id: String?): AiProviderPreset =
            entries.firstOrNull { it.id == id } ?: ZHIPU
    }
}

/**
 * 柔和陶瓷标签色板（支持每个标签独立开关自动标色与自定义配色）
 */
enum class TagCeramicPalette(
    val id: String,
    val label: String,
    val darkColorHex: Long,
    val lightColorHex: Long
) {
    CERAMIC_BLUE("ceramic_blue", "陶瓷蓝", 0xFF60A5FAL, 0xFF2563EBL),
    AMBER("amber", "琥珀", 0xFFF2B35CL, 0xFFC26A14L),
    EMERALD("emerald", "翠绿", 0xFF4ADE98L, 0xFF0E8252L),
    CORAL("coral", "珊瑚", 0xFFF47F8BL, 0xFFC93D4FL),
    INDIGO("indigo", "靛紫", 0xFF9EA2F8L, 0xFF5659C8L),
    WARM_GRAY("warm_gray", "暖灰", 0xFFA2A8B4L, 0xFF5D6678L);

    companion object {
        fun fromId(id: String?): TagCeramicPalette =
            entries.firstOrNull { it.id == id } ?: CERAMIC_BLUE
    }
}

/** 单个标签的自动标色与配色配置 */
@Immutable
data class TagColorConfig(
    val autoColor: Boolean = true,
    val palette: TagCeramicPalette = TagCeramicPalette.CERAMIC_BLUE
)

/**
 * 应用全部本地偏好配置快照
 */
@Immutable
data class SettingsState(
    val providerId: String = AiProviderPreset.ZHIPU.id,
    val baseUrl: String = AiProviderPreset.ZHIPU.baseUrl,
    val model: String = AiProviderPreset.ZHIPU.defaultModel,
    val apiKey: String = "",
    val disableThinking: Boolean = true,
    val savedAiProfiles: List<SavedAiProfile> = emptyList(),
    val activeAiProfileId: String? = null,
    val autoSaveAfterAi: Boolean = true,
    val timezone: String = TimeUtils.DEFAULT_TIMEZONE,
    val nagIntervalMinutes: Int = 30,
    val quietHoursForNag: Boolean = true,
    val quietStartMinutes: Int = 23 * 60,
    val quietEndMinutes: Int = 8 * 60 + 30,
    val weekendQuietStartMinutes: Int = 0,
    val weekendQuietEndMinutes: Int = 10 * 60,
    val customHolidays: List<String> = emptyList(),
    val reminderSoundMode: ReminderSoundMode = ReminderSoundMode.MARIMBA,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val cardSlot2: CardQuickAction = CardQuickAction.SNOOZE_30M,
    val cardSlot3: CardQuickAction = CardQuickAction.SMART_SNOOZE,
    val todayLeftSwipeAction: TodayLeftSwipeAction = TodayLeftSwipeAction.TOMORROW_930,
    val tempFocusTaskId: Long? = null,
    val tempFocusUntilMillis: Long = 0L,
    val tempFocusSavedWeight: Int? = null,
    val tempFocusDefaultMinutes: Int = 10,
    val customTags: List<String> = DEFAULT_CUSTOM_TAGS,
    val tagColorConfigs: Map<String, TagColorConfig> = DEFAULT_TAG_COLOR_CONFIGS,
    val githubToken: String = "",
    val lowBalanceAlertEnabled: Boolean = true,
    val lowBalanceThreshold: Double = 1.0,
    val lastKnownBalance: Double? = null,
    val lastKnownBalanceCurrency: String = "CNY",
    val lastKnownBalanceAtMillis: Long = 0L,
    val lowBalanceDismissedKey: String = "",
    val modelProbeIntervalHours: Int = 24,
    val lastModelProbeAtMillis: Long = 0L,
    val lastModelProbeVersionCode: Int = 0,
    val discoveredModels: List<String> = emptyList(),
    val pendingNewModels: List<String> = emptyList()
) {
    /** 当前低余额提醒抑制 Key（服务商 / 币种 / 阈值变更时会自动失效并重新提醒） */
    val currentLowBalanceDismissKey: String
        get() = "$providerId|$lastKnownBalanceCurrency|${"%.2f".format(lowBalanceThreshold)}"

    /** 是否应弹出低余额提醒弹窗 */
    fun shouldShowLowBalanceAlert(): Boolean {
        val bal = lastKnownBalance ?: return false
        if (!lowBalanceAlertEnabled) return false
        if (bal >= lowBalanceThreshold) return false
        return lowBalanceDismissedKey != currentLowBalanceDismissKey
    }
    companion object {
        val DEFAULT_CUSTOM_TAGS = listOf("发邮件", "找人沟通", "电脑处理", "等回复", "外出办理", "生活随手")

        val DEFAULT_TAG_COLOR_CONFIGS: Map<String, TagColorConfig> = mapOf(
            "发邮件" to TagColorConfig(autoColor = true, palette = TagCeramicPalette.CERAMIC_BLUE),
            "找人沟通" to TagColorConfig(autoColor = true, palette = TagCeramicPalette.INDIGO),
            "电脑处理" to TagColorConfig(autoColor = true, palette = TagCeramicPalette.EMERALD),
            "等回复" to TagColorConfig(autoColor = true, palette = TagCeramicPalette.AMBER),
            "外出办理" to TagColorConfig(autoColor = true, palette = TagCeramicPalette.CORAL),
            "生活随手" to TagColorConfig(autoColor = true, palette = TagCeramicPalette.WARM_GRAY)
        )

        fun defaultConfigForTag(tag: String): TagColorConfig =
            DEFAULT_TAG_COLOR_CONFIGS[tag] ?: TagColorConfig(autoColor = true, palette = TagCeramicPalette.WARM_GRAY)
    }

    fun resolveTagColorConfig(tag: String): TagColorConfig =
        tagColorConfigs[tag] ?: defaultConfigForTag(tag)
    val providerPreset: AiProviderPreset
        get() = AiProviderPreset.fromId(providerId)

    val quietStartLabel: String
        get() = formatMinutesOfDay(quietStartMinutes)

    val quietEndLabel: String
        get() = formatMinutesOfDay(quietEndMinutes)

    val weekendQuietStartLabel: String
        get() = formatMinutesOfDay(weekendQuietStartMinutes)

    val weekendQuietEndLabel: String
        get() = formatMinutesOfDay(weekendQuietEndMinutes)

    val quietHoursConfig: QuietHoursConfig
        get() = QuietHoursConfig(
            enabled = quietHoursForNag,
            weekdayStartMinutes = quietStartMinutes,
            weekdayEndMinutes = quietEndMinutes,
            weekendStartMinutes = weekendQuietStartMinutes,
            weekendEndMinutes = weekendQuietEndMinutes,
            holidayDates = customHolidays.toSet()
        )

    /** 当前是否处于有效的「第一要务临时专心」窗口内 */
    fun hasActiveTempFocus(nowMillis: Long = System.currentTimeMillis()): Boolean =
        tempFocusTaskId != null && tempFocusUntilMillis > nowMillis

    private fun formatMinutesOfDay(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
        return "%02d:%02d".format(clamped / 60, clamped % 60)
    }
}

/**
 * 基于 DataStore Preferences 的本地设置仓库（API Key 仅保存在本机沙盒）
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val PROVIDER_ID = stringPreferencesKey("provider_id")
        val BASE_URL = stringPreferencesKey("base_url")
        val MODEL = stringPreferencesKey("model")
        val API_KEY = stringPreferencesKey("api_key")
        val DISABLE_THINKING = booleanPreferencesKey("disable_thinking")
        val SAVED_AI_PROFILES = stringPreferencesKey("saved_ai_profiles_json")
        val ACTIVE_AI_PROFILE_ID = stringPreferencesKey("active_ai_profile_id")
        val AUTO_SAVE_AFTER_AI = booleanPreferencesKey("auto_save_after_ai")
        val TIMEZONE = stringPreferencesKey("timezone")
        val NAG_INTERVAL_MINUTES = intPreferencesKey("nag_interval_minutes")
        val QUIET_HOURS_FOR_NAG = booleanPreferencesKey("quiet_hours_for_nag")
        val QUIET_START_MINUTES = intPreferencesKey("quiet_start_minutes")
        val QUIET_END_MINUTES = intPreferencesKey("quiet_end_minutes")
        val WEEKEND_QUIET_START_MINUTES = intPreferencesKey("weekend_quiet_start_minutes")
        val WEEKEND_QUIET_END_MINUTES = intPreferencesKey("weekend_quiet_end_minutes")
        val CUSTOM_HOLIDAYS = stringPreferencesKey("custom_holidays")
        val REMINDER_SOUND_MODE = stringPreferencesKey("reminder_sound_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CARD_SLOT_2 = stringPreferencesKey("card_slot_2")
        val CARD_SLOT_3 = stringPreferencesKey("card_slot_3")
        val TODAY_LEFT_SWIPE_ACTION = stringPreferencesKey("today_left_swipe_action")
        val TEMP_FOCUS_TASK_ID = longPreferencesKey("temp_focus_task_id")
        val TEMP_FOCUS_UNTIL_MILLIS = longPreferencesKey("temp_focus_until_millis")
        val TEMP_FOCUS_SAVED_WEIGHT = intPreferencesKey("temp_focus_saved_weight")
        val TEMP_FOCUS_DEFAULT_MINUTES = intPreferencesKey("temp_focus_default_minutes")
        val CUSTOM_TAGS = stringPreferencesKey("custom_tags")
        val TAG_COLOR_CONFIGS = stringPreferencesKey("tag_color_configs")
        val GITHUB_TOKEN = stringPreferencesKey("github_token")
        val LOW_BALANCE_ALERT_ENABLED = booleanPreferencesKey("low_balance_alert_enabled")
        val LOW_BALANCE_THRESHOLD = doublePreferencesKey("low_balance_threshold")
        val LAST_KNOWN_BALANCE = doublePreferencesKey("last_known_balance")
        val LAST_KNOWN_BALANCE_CURRENCY = stringPreferencesKey("last_known_balance_currency")
        val LAST_KNOWN_BALANCE_AT_MILLIS = longPreferencesKey("last_known_balance_at_millis")
        val LOW_BALANCE_DISMISSED_KEY = stringPreferencesKey("low_balance_dismissed_key")
        val MODEL_PROBE_INTERVAL_HOURS = intPreferencesKey("model_probe_interval_hours")
        val LAST_MODEL_PROBE_AT_MILLIS = longPreferencesKey("last_model_probe_at_millis")
        val LAST_MODEL_PROBE_VERSION_CODE = intPreferencesKey("last_model_probe_version_code")
        val DISCOVERED_MODELS = stringPreferencesKey("discovered_models")
        val PENDING_NEW_MODELS = stringPreferencesKey("pending_new_models")
    }

    val settingsFlow: Flow<SettingsState> = context.settingsDataStore.data.map { prefs ->
        val provider = AiProviderPreset.fromId(prefs[Keys.PROVIDER_ID])
        val rawFocusId = prefs[Keys.TEMP_FOCUS_TASK_ID] ?: -1L
        SettingsState(
            providerId = provider.id,
            baseUrl = prefs[Keys.BASE_URL] ?: provider.baseUrl,
            model = prefs[Keys.MODEL] ?: provider.defaultModel,
            apiKey = prefs[Keys.API_KEY] ?: "",
            disableThinking = prefs[Keys.DISABLE_THINKING] ?: true,
            savedAiProfiles = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES]),
            activeAiProfileId = prefs[Keys.ACTIVE_AI_PROFILE_ID]?.takeIf { it.isNotBlank() },
            autoSaveAfterAi = prefs[Keys.AUTO_SAVE_AFTER_AI] ?: true,
            timezone = prefs[Keys.TIMEZONE] ?: TimeUtils.DEFAULT_TIMEZONE,
            nagIntervalMinutes = prefs[Keys.NAG_INTERVAL_MINUTES] ?: 30,
            quietHoursForNag = prefs[Keys.QUIET_HOURS_FOR_NAG] ?: true,
            quietStartMinutes = (prefs[Keys.QUIET_START_MINUTES] ?: (23 * 60)).coerceIn(0, 23 * 60 + 59),
            quietEndMinutes = (prefs[Keys.QUIET_END_MINUTES] ?: (8 * 60 + 30)).coerceIn(0, 23 * 60 + 59),
            weekendQuietStartMinutes = (prefs[Keys.WEEKEND_QUIET_START_MINUTES] ?: 0).coerceIn(0, 23 * 60 + 59),
            weekendQuietEndMinutes = (prefs[Keys.WEEKEND_QUIET_END_MINUTES] ?: (10 * 60)).coerceIn(0, 23 * 60 + 59),
            customHolidays = prefs[Keys.CUSTOM_HOLIDAYS]?.split(",")
                ?.map { it.trim() }
                ?.filter { it.matches(Regex("""\d{4}-\d{2}-\d{2}""")) }
                ?.distinct()
                ?.sorted()
                ?: emptyList(),
            reminderSoundMode = ReminderSoundMode.fromId(prefs[Keys.REMINDER_SOUND_MODE]),
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
            cardSlot2 = CardQuickAction.fromId(prefs[Keys.CARD_SLOT_2], CardQuickAction.SNOOZE_30M),
            cardSlot3 = CardQuickAction.fromId(prefs[Keys.CARD_SLOT_3], CardQuickAction.SMART_SNOOZE),
            todayLeftSwipeAction = TodayLeftSwipeAction.fromId(prefs[Keys.TODAY_LEFT_SWIPE_ACTION]),
            tempFocusTaskId = rawFocusId.takeIf { it > 0L },
            tempFocusUntilMillis = prefs[Keys.TEMP_FOCUS_UNTIL_MILLIS] ?: 0L,
            tempFocusSavedWeight = prefs[Keys.TEMP_FOCUS_SAVED_WEIGHT]?.takeIf { it in 0..100 },
            tempFocusDefaultMinutes = (prefs[Keys.TEMP_FOCUS_DEFAULT_MINUTES] ?: 10).coerceIn(5, 120),
            customTags = prefs[Keys.CUSTOM_TAGS]?.let { raw ->
                raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            } ?: SettingsState.DEFAULT_CUSTOM_TAGS,
            tagColorConfigs = decodeTagColorConfigs(prefs[Keys.TAG_COLOR_CONFIGS]),
            githubToken = prefs[Keys.GITHUB_TOKEN] ?: "",
            lowBalanceAlertEnabled = prefs[Keys.LOW_BALANCE_ALERT_ENABLED] ?: true,
            lowBalanceThreshold = (prefs[Keys.LOW_BALANCE_THRESHOLD] ?: 1.0).coerceIn(0.01, 10_000.0),
            lastKnownBalance = prefs[Keys.LAST_KNOWN_BALANCE],
            lastKnownBalanceCurrency = prefs[Keys.LAST_KNOWN_BALANCE_CURRENCY] ?: "CNY",
            lastKnownBalanceAtMillis = prefs[Keys.LAST_KNOWN_BALANCE_AT_MILLIS] ?: 0L,
            lowBalanceDismissedKey = prefs[Keys.LOW_BALANCE_DISMISSED_KEY] ?: "",
            modelProbeIntervalHours = (prefs[Keys.MODEL_PROBE_INTERVAL_HOURS] ?: 24).coerceAtLeast(0),
            lastModelProbeAtMillis = prefs[Keys.LAST_MODEL_PROBE_AT_MILLIS] ?: 0L,
            lastModelProbeVersionCode = prefs[Keys.LAST_MODEL_PROBE_VERSION_CODE] ?: 0,
            discoveredModels = prefs[Keys.DISCOVERED_MODELS]?.split(",")
                ?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct() ?: emptyList(),
            pendingNewModels = prefs[Keys.PENDING_NEW_MODELS]?.split(",")
                ?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct() ?: emptyList()
        )
    }

    private fun decodeTagColorConfigs(raw: String?): Map<String, TagColorConfig> {
        val result = LinkedHashMap<String, TagColorConfig>(SettingsState.DEFAULT_TAG_COLOR_CONFIGS)
        if (raw.isNullOrBlank()) return result
        raw.split("|").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size >= 3) {
                val tag = parts[0].trim()
                val palette = TagCeramicPalette.fromId(parts[1].trim())
                val autoColor = parts[2].trim().toBooleanStrictOrNull() ?: true
                if (tag.isNotEmpty()) {
                    result[tag] = TagColorConfig(autoColor = autoColor, palette = palette)
                }
            }
        }
        return result
    }

    private fun encodeTagColorConfigs(map: Map<String, TagColorConfig>): String =
        map.entries.joinToString("|") { (tag, cfg) ->
            val safeTag = tag.replace(":", "").replace("|", "").trim()
            "$safeTag:${cfg.palette.id}:${cfg.autoColor}"
        }

    private fun decodeAiProfiles(raw: String?): List<SavedAiProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isNotEmpty() && name.isNotEmpty()) {
                        add(
                            SavedAiProfile(
                                id = id,
                                name = name,
                                providerId = obj.optString("providerId", AiProviderPreset.ZHIPU.id),
                                baseUrl = obj.optString("baseUrl", ""),
                                model = obj.optString("model", ""),
                                apiKey = obj.optString("apiKey", ""),
                                disableThinking = obj.optBoolean("disableThinking", true)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeAiProfiles(profiles: List<SavedAiProfile>): String {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("providerId", p.providerId)
                    put("baseUrl", p.baseUrl)
                    put("model", p.model)
                    put("apiKey", p.apiKey)
                    put("disableThinking", p.disableThinking)
                }
            )
        }
        return arr.toString()
    }

    suspend fun saveAiProfile(
        name: String,
        providerId: String,
        baseUrl: String,
        model: String,
        apiKey: String,
        disableThinking: Boolean,
        overwriteProfileId: String? = null
    ): SavedAiProfile {
        val cleanName = name.trim().ifEmpty {
            "${AiProviderPreset.fromId(providerId).displayName.substringBefore(" /")} · ${model.trim().ifEmpty { "默认" }}"
        }
        var saved: SavedAiProfile? = null
        context.settingsDataStore.edit { prefs ->
            val existing = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES]).toMutableList()
            val targetIdx = overwriteProfileId?.let { id -> existing.indexOfFirst { it.id == id } } ?: -1
            val profile = SavedAiProfile(
                id = if (targetIdx >= 0) existing[targetIdx].id else UUID.randomUUID().toString().take(8),
                name = cleanName,
                providerId = providerId,
                baseUrl = baseUrl.trim(),
                model = model.trim(),
                apiKey = apiKey.trim(),
                disableThinking = disableThinking
            )
            if (targetIdx >= 0) {
                existing[targetIdx] = profile
            } else {
                existing.add(profile)
            }
            saved = profile
            prefs[Keys.SAVED_AI_PROFILES] = encodeAiProfiles(existing.take(12))
            prefs[Keys.ACTIVE_AI_PROFILE_ID] = profile.id
            prefs[Keys.PROVIDER_ID] = profile.providerId
            prefs[Keys.BASE_URL] = profile.baseUrl
            prefs[Keys.MODEL] = profile.model
            prefs[Keys.API_KEY] = profile.apiKey
            prefs[Keys.DISABLE_THINKING] = profile.disableThinking
        }
        return saved!!
    }

    suspend fun selectAiProfile(profileId: String): SavedAiProfile? {
        var chosen: SavedAiProfile? = null
        context.settingsDataStore.edit { prefs ->
            val profiles = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES])
            val found = profiles.firstOrNull { it.id == profileId } ?: return@edit
            chosen = found
            prefs[Keys.ACTIVE_AI_PROFILE_ID] = found.id
            prefs[Keys.PROVIDER_ID] = found.providerId
            prefs[Keys.BASE_URL] = found.baseUrl
            prefs[Keys.MODEL] = found.model
            prefs[Keys.API_KEY] = found.apiKey
            prefs[Keys.DISABLE_THINKING] = found.disableThinking
        }
        return chosen
    }

    suspend fun deleteAiProfile(profileId: String) {
        context.settingsDataStore.edit { prefs ->
            val updated = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES]).filterNot { it.id == profileId }
            prefs[Keys.SAVED_AI_PROFILES] = encodeAiProfiles(updated)
            if (prefs[Keys.ACTIVE_AI_PROFILE_ID] == profileId) {
                prefs.remove(Keys.ACTIVE_AI_PROFILE_ID)
            }
        }
    }

    suspend fun getCurrentSettings(): SettingsState = settingsFlow.first()

    suspend fun selectProviderPreset(preset: AiProviderPreset) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PROVIDER_ID] = preset.id
            if (preset != AiProviderPreset.CUSTOM) {
                prefs[Keys.BASE_URL] = preset.baseUrl
                prefs[Keys.MODEL] = preset.defaultModel
            }
        }
    }

    suspend fun updateApiConfig(baseUrl: String, model: String, apiKey: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = baseUrl.trim()
            prefs[Keys.MODEL] = model.trim()
            prefs[Keys.API_KEY] = apiKey.trim()
        }
    }

    suspend fun setDisableThinking(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DISABLE_THINKING] = enabled }
    }

    suspend fun setAutoSaveAfterAi(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_SAVE_AFTER_AI] = enabled }
    }

    suspend fun updateTimezone(timezone: String) {
        context.settingsDataStore.edit {
            it[Keys.TIMEZONE] = timezone.trim().ifEmpty { TimeUtils.DEFAULT_TIMEZONE }
        }
    }

    suspend fun updateNagIntervalMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[Keys.NAG_INTERVAL_MINUTES] = minutes }
    }

    suspend fun setQuietHoursForNag(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.QUIET_HOURS_FOR_NAG] = enabled }
    }

    /** 更新用户自定义的工作日夜间免打扰起止时刻 */
    suspend fun updateQuietHoursWindow(startMinutes: Int, endMinutes: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.QUIET_START_MINUTES] = startMinutes.coerceIn(0, 23 * 60 + 59)
            prefs[Keys.QUIET_END_MINUTES] = endMinutes.coerceIn(0, 23 * 60 + 59)
        }
    }

    /** 更新用户自定义的周末/节假日夜间免打扰起止时刻 */
    suspend fun updateWeekendQuietHoursWindow(startMinutes: Int, endMinutes: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.WEEKEND_QUIET_START_MINUTES] = startMinutes.coerceIn(0, 23 * 60 + 59)
            prefs[Keys.WEEKEND_QUIET_END_MINUTES] = endMinutes.coerceIn(0, 23 * 60 + 59)
        }
    }

    /** 手动添加自定义节假日（YYYY-MM-DD） */
    suspend fun addCustomHoliday(isoDate: String) {
        val clean = isoDate.trim()
        if (!clean.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_HOLIDAYS]?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()
            val updated = (current + clean).distinct().sorted().take(60)
            prefs[Keys.CUSTOM_HOLIDAYS] = updated.joinToString(",")
        }
    }

    /** 删除自定义节假日 */
    suspend fun removeCustomHoliday(isoDate: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_HOLIDAYS]?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()
            prefs[Keys.CUSTOM_HOLIDAYS] = current.filterNot { it == isoDate.trim() }.joinToString(",")
        }
    }

    /** 切换提醒音效模式（支持多种提示音与仅震动静音） */
    suspend fun setReminderSoundMode(mode: ReminderSoundMode) {
        context.settingsDataStore.edit { it[Keys.REMINDER_SOUND_MODE] = mode.id }
    }

    /** 保存私有仓库在线更新用的只读 GitHub Token（仅存本机） */
    suspend fun updateGithubToken(token: String) {
        context.settingsDataStore.edit { it[Keys.GITHUB_TOKEN] = token.trim() }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun updateCardSlot(slotIndex: Int, action: CardQuickAction) {
        context.settingsDataStore.edit { prefs ->
            if (slotIndex == 2) prefs[Keys.CARD_SLOT_2] = action.id
            else if (slotIndex == 3) prefs[Keys.CARD_SLOT_3] = action.id
        }
    }

    suspend fun setTodayLeftSwipeAction(action: TodayLeftSwipeAction) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TODAY_LEFT_SWIPE_ACTION] = action.id
        }
    }

    suspend fun applyCardPreset(preset: CardPreset) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CARD_SLOT_2] = preset.slot2.id
            prefs[Keys.CARD_SLOT_3] = preset.slot3.id
        }
    }

    suspend fun setTempFocus(taskId: Long, untilMillis: Long, savedWeight: Int? = null) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TEMP_FOCUS_TASK_ID] = taskId
            prefs[Keys.TEMP_FOCUS_UNTIL_MILLIS] = untilMillis
            if (savedWeight != null) {
                prefs[Keys.TEMP_FOCUS_SAVED_WEIGHT] = savedWeight.coerceIn(0, 100)
            } else {
                prefs.remove(Keys.TEMP_FOCUS_SAVED_WEIGHT)
            }
        }
    }

    suspend fun clearTempFocus() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.TEMP_FOCUS_TASK_ID)
            prefs.remove(Keys.TEMP_FOCUS_UNTIL_MILLIS)
            prefs.remove(Keys.TEMP_FOCUS_SAVED_WEIGHT)
        }
    }

    /** 更新单个标签的自动标色开关与柔和陶瓷色板 */
    suspend fun updateTagColorConfig(tag: String, autoColor: Boolean, palette: TagCeramicPalette) {
        val clean = tag.trim().removePrefix("#")
        if (clean.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = decodeTagColorConfigs(prefs[Keys.TAG_COLOR_CONFIGS]).toMutableMap()
            current[clean] = TagColorConfig(autoColor = autoColor, palette = palette)
            prefs[Keys.TAG_COLOR_CONFIGS] = encodeTagColorConfigs(current)
        }
    }

    suspend fun updateLowBalanceAlertEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LOW_BALANCE_ALERT_ENABLED] = enabled
        }
    }

    suspend fun updateLowBalanceThreshold(threshold: Double) {
        val safe = threshold.coerceIn(0.01, 10_000.0)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LOW_BALANCE_THRESHOLD] = safe
            // 用户主动修改阈值后，重置之前的「已知晓」抑制
            prefs[Keys.LOW_BALANCE_DISMISSED_KEY] = ""
        }
    }

    suspend fun saveBalanceSnapshot(balance: Double, currency: String, checkedAtMillis: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_KNOWN_BALANCE] = balance
            prefs[Keys.LAST_KNOWN_BALANCE_CURRENCY] = currency.ifBlank { "CNY" }
            prefs[Keys.LAST_KNOWN_BALANCE_AT_MILLIS] = checkedAtMillis
        }
    }

    suspend fun dismissLowBalanceAlert(dismissKey: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LOW_BALANCE_DISMISSED_KEY] = dismissKey
        }
    }

    suspend fun updateModelProbeIntervalHours(hours: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MODEL_PROBE_INTERVAL_HOURS] = hours.coerceAtLeast(0)
        }
    }

    suspend fun saveModelProbeResult(
        discovered: List<String>,
        newModels: List<String>,
        probedAtMillis: Long,
        versionCode: Int
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DISCOVERED_MODELS] = discovered.distinct().take(60).joinToString(",")
            prefs[Keys.PENDING_NEW_MODELS] = newModels.distinct().take(12).joinToString(",")
            prefs[Keys.LAST_MODEL_PROBE_AT_MILLIS] = probedAtMillis
            prefs[Keys.LAST_MODEL_PROBE_VERSION_CODE] = versionCode
        }
    }

    suspend fun clearPendingNewModels() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PENDING_NEW_MODELS] = ""
        }
    }

    suspend fun updateTempFocusDefaultMinutes(minutes: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TEMP_FOCUS_DEFAULT_MINUTES] = minutes.coerceIn(5, 120)
        }
    }

    /** 新增用户自定义常用标签 */
    suspend fun addCustomTag(rawTag: String) {
        val clean = rawTag.trim().removePrefix("#").replace(",", "").replace("，", "").take(12)
        if (clean.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_TAGS]?.let { raw ->
                raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            } ?: SettingsState.DEFAULT_CUSTOM_TAGS
            val updated = (current + clean).distinct().take(20)
            prefs[Keys.CUSTOM_TAGS] = updated.joinToString(",")
        }
    }

    /** 删除用户自定义常用标签 */
    suspend fun removeCustomTag(tag: String) {
        val target = tag.trim().removePrefix("#")
        if (target.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_TAGS]?.let { raw ->
                raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            } ?: SettingsState.DEFAULT_CUSTOM_TAGS
            val updated = current.filterNot { it == target }
            prefs[Keys.CUSTOM_TAGS] = updated.joinToString(",")
        }
    }
}
