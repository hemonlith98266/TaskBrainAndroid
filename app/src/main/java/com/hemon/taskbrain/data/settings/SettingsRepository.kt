package com.hemon.taskbrain.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "taskbrain_settings"
)

/**
 * 提醒音效模式（支持 4 种不同听感 + 仅震动静音模式）
 */
enum class ReminderSoundMode(val id: String, val label: String) {
    MARIMBA("marimba", "气泡木琴"),
    CHIME("chime", "晶莹风铃"),
    DROP("drop", "清脆水滴"),
    SYSTEM("system", "系统默认"),
    VIBRATE_ONLY("vibrate", "仅震动");

    companion object {
        fun fromId(id: String?): ReminderSoundMode =
            entries.firstOrNull { it.id == id } ?: MARIMBA
    }
}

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
    val modelHint: String
) {
    ZHIPU(
        id = "zhipu",
        displayName = "智谱 AI（免费起步推荐）",
        baseUrl = "https://open.bigmodel.cn/api/paas/v4",
        defaultModel = "glm-4.6v-flash",
        modelHint = "推荐 glm-4.6v-flash，也可选 glm-4.6v-flashx / glm-5.3-flash"
    ),
    VOLCENGINE(
        id = "volcengine",
        displayName = "火山方舟 / 豆包",
        baseUrl = "https://ark.cn-beijing.volces.com/api/v3",
        defaultModel = "doubao-seed-1.6-flash",
        modelHint = "支持 doubao-seed-1.6-flash 或手动填写自定义推理接入点 ID (ep-...)"
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        baseUrl = "https://api.deepseek.com",
        defaultModel = "deepseek-flash",
        modelHint = "默认 deepseek-flash，可随时修改为 deepseek-chat 等模型"
    ),
    CUSTOM(
        id = "custom",
        displayName = "自定义 OpenAI 兼容",
        baseUrl = "",
        defaultModel = "",
        modelHint = "自由填写兼容 /chat/completions 协议的 Base URL 与模型名"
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
data class TagColorConfig(
    val autoColor: Boolean = true,
    val palette: TagCeramicPalette = TagCeramicPalette.CERAMIC_BLUE
)

/**
 * 应用全部本地偏好配置快照
 */
data class SettingsState(
    val providerId: String = AiProviderPreset.ZHIPU.id,
    val baseUrl: String = AiProviderPreset.ZHIPU.baseUrl,
    val model: String = AiProviderPreset.ZHIPU.defaultModel,
    val apiKey: String = "",
    val disableThinking: Boolean = true,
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
    val tempFocusTaskId: Long? = null,
    val tempFocusUntilMillis: Long = 0L,
    val tempFocusSavedWeight: Int? = null,
    val tempFocusDefaultMinutes: Int = 10,
    val customTags: List<String> = DEFAULT_CUSTOM_TAGS,
    val tagColorConfigs: Map<String, TagColorConfig> = DEFAULT_TAG_COLOR_CONFIGS,
    val githubToken: String = ""
) {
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
        val TEMP_FOCUS_TASK_ID = longPreferencesKey("temp_focus_task_id")
        val TEMP_FOCUS_UNTIL_MILLIS = longPreferencesKey("temp_focus_until_millis")
        val TEMP_FOCUS_SAVED_WEIGHT = intPreferencesKey("temp_focus_saved_weight")
        val TEMP_FOCUS_DEFAULT_MINUTES = intPreferencesKey("temp_focus_default_minutes")
        val CUSTOM_TAGS = stringPreferencesKey("custom_tags")
        val TAG_COLOR_CONFIGS = stringPreferencesKey("tag_color_configs")
        val GITHUB_TOKEN = stringPreferencesKey("github_token")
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
            tempFocusTaskId = rawFocusId.takeIf { it > 0L },
            tempFocusUntilMillis = prefs[Keys.TEMP_FOCUS_UNTIL_MILLIS] ?: 0L,
            tempFocusSavedWeight = prefs[Keys.TEMP_FOCUS_SAVED_WEIGHT]?.takeIf { it in 0..100 },
            tempFocusDefaultMinutes = (prefs[Keys.TEMP_FOCUS_DEFAULT_MINUTES] ?: 10).coerceIn(5, 120),
            customTags = prefs[Keys.CUSTOM_TAGS]?.let { raw ->
                raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            } ?: SettingsState.DEFAULT_CUSTOM_TAGS,
            tagColorConfigs = decodeTagColorConfigs(prefs[Keys.TAG_COLOR_CONFIGS]),
            githubToken = prefs[Keys.GITHUB_TOKEN] ?: ""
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
