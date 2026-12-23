package com.hemon.taskbrain.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "taskbrain_settings"
)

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
    val quietHoursForNag: Boolean = true
) {
    val providerPreset: AiProviderPreset
        get() = AiProviderPreset.fromId(providerId)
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
    }

    val settingsFlow: Flow<SettingsState> = context.settingsDataStore.data.map { prefs ->
        val provider = AiProviderPreset.fromId(prefs[Keys.PROVIDER_ID])
        SettingsState(
            providerId = provider.id,
            baseUrl = prefs[Keys.BASE_URL] ?: provider.baseUrl,
            model = prefs[Keys.MODEL] ?: provider.defaultModel,
            apiKey = prefs[Keys.API_KEY] ?: "",
            disableThinking = prefs[Keys.DISABLE_THINKING] ?: true,
            autoSaveAfterAi = prefs[Keys.AUTO_SAVE_AFTER_AI] ?: true,
            timezone = prefs[Keys.TIMEZONE] ?: TimeUtils.DEFAULT_TIMEZONE,
            nagIntervalMinutes = prefs[Keys.NAG_INTERVAL_MINUTES] ?: 30,
            quietHoursForNag = prefs[Keys.QUIET_HOURS_FOR_NAG] ?: true
        )
    }

    suspend fun getCurrentSettings(): SettingsState = settingsFlow.first()

    /** 切换厂商预设：自动填充 Base URL 与默认模型，保留或供用户填写 API Key */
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
}
