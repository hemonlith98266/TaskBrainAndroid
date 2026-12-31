package com.hemon.taskbrain.data.settings

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.util.QuietHoursConfig
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "taskbrain_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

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
 * 「今日」界面任务卡左滑快捷动作（默认启用 Q 弹大拇指扇形轮盘，也可切回单一左滑动作；右滑固定移入完成）
 */
enum class TodayLeftSwipeAction(
    val id: String,
    val label: String,
    val shortWheelLabel: String,
    val swipeHint: String,
    val releaseHint: String,
    val description: String,
    val removesFromToday: Boolean
) {
    TODAY_NOW("TODAY_NOW", "排到今天", "排今天", "左滑排到今天", "松手排到今天", "立即拉回今日待办列表并同步提醒时间", false),
    TOMORROW_930("TOMORROW_930", "排到明天", "排明天", "左滑排到明天", "松手排到明早 9:30", "顺延至明天 09:30 并自动移出今日列表", true),
    SMART_SNOOZE("SMART_SNOOZE", "智能顺延", "顺延", "左滑智能顺延", "松手智能顺延", "上午→14:00 · 下午→20:00 · 晚间→明早9:30", false),
    SNOOZE_1H("SNOOZE_1H", "延后 1 小时", "延 1h", "左滑延后 1 小时", "松手延后 +1h", "提醒时间向后顺延 1 小时", false),
    SNOOZE_2H("SNOOZE_2H", "延后 2 小时", "延 2h", "左滑延后 2 小时", "松手延后 +2h", "提醒时间向后顺延 2 小时", false),
    TONIGHT_20("TONIGHT_20", "今晚 20:00", "排今晚", "左滑今晚 20:00", "松手今晚 20:00", "顺延至今天 20:00（已过则明晚）", false),
    WEEKEND("WEEKEND", "排到周末", "排周末", "左滑排到周末", "松手排到周末", "顺延至本周六 10:00", true),
    TEMP_FOCUS("TEMP_FOCUS", "临时置顶焦点", "专心干", "左滑置顶焦点", "松手置顶焦点", "置顶为当前唯一专注焦点卡", false),
    PIN_TODAY("PIN_TODAY", "置顶 / 取消置顶", "置顶", "左滑切换置顶", "松手切换置顶", "锁定或取消锁定在列表顶部", false),
    ARCHIVE("ARCHIVE", "直接归档", "归档", "左滑归档", "松手归档", "直接收纳至历史档案库", true),
    DELETE("DELETE", "删除备忘", "删除", "左滑删除", "松手删除", "删除该条备忘（底部弹出撤销）", true),
    DISABLED("DISABLED", "关闭左滑", "关闭", "", "", "禁用今日卡片左滑手势，仅保留右滑完成", false);

    companion object {
        val DEFAULT_WHEEL_SLOTS: List<TodayLeftSwipeAction> = listOf(
            TONIGHT_20,
            TOMORROW_930,
            SNOOZE_1H
        )

        val WHEEL_CANDIDATES: List<TodayLeftSwipeAction> = entries.filter { it != DISABLED }

        fun fromId(id: String?): TodayLeftSwipeAction =
            entries.firstOrNull { it.id == id } ?: TOMORROW_930
    }
}

/**
 * 底部常驻输入栏可自定义多功能采集按键（语音 / 拍照 / 相册 / 附件）
 * - 勾选外显的按键按顺序展示在输入条右侧（0..3 项），未外显项自动收纳进「+」液态玻璃悬浮气泡条
 */
enum class CaptureBarTool(
    val id: String,
    val label: String,
    val description: String
) {
    VOICE("VOICE", "语音", "点击免提录音转文字（输入框内麦克风仍常驻）"),
    CAMERA("CAMERA", "拍照", "拍摄纸质单据、白板或笔记直接 AI 拆解"),
    GALLERY("GALLERY", "相册", "选取聊天或邮件截图批量识别任务"),
    DOCUMENT("DOCUMENT", "附件", "导入 Word / Excel / PPT / PDF / 文本文件");

    companion object {
        val DEFAULT_PINNED: List<CaptureBarTool> = listOf(CAMERA, GALLERY, DOCUMENT)

        fun fromId(id: String?): CaptureBarTool? =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) }
    }
}

/**
 * 内置主流 OpenAI 兼容厂商预设（支持下拉快选 + 小白定位标签 + API Key 自动识别）
 */
enum class AiProviderPreset(
    val id: String,
    val displayName: String,
    val baseUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>,
    val tagline: String
) {
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek",
        baseUrl = "https://api.deepseek.com",
        defaultModel = "deepseek-flash",
        suggestedModels = listOf("deepseek-flash", "deepseek-v4-pro"),
        tagline = "V4.1 高智商主力 · 原生支持语音转写"
    ),
    ZHIPU(
        id = "zhipu",
        displayName = "智谱 AI",
        baseUrl = "https://open.bigmodel.cn/api/paas/v4",
        defaultModel = "glm-4.7-flash",
        suggestedModels = listOf("glm-4.7-flash", "glm-4.7-flashx", "glm-4.6v-flashx", "glm-4.6v-flash", "glm-4.5v"),
        tagline = "国内稳 · 4.7-flash 免费 · 含识图与语音"
    ),
    QWEN(
        id = "qwen",
        displayName = "通义千问 / 阿里云百炼",
        baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        defaultModel = "qwen-flash",
        suggestedModels = listOf("qwen-flash", "qwen-plus", "qwen-turbo", "qwen-max", "qwen-vl-max"),
        tagline = "阿里云极稳 · 白菜价 / 原生识图"
    ),
    VOLCENGINE(
        id = "volcengine",
        displayName = "火山方舟 / 豆包",
        baseUrl = "https://ark.cn-beijing.volces.com/api/v3",
        defaultModel = "doubao-seed-1.6-flash",
        suggestedModels = listOf("doubao-seed-1.6-flash", "doubao-seed-1.6", "doubao-1.5-pro-32k", "doubao-1.5-vision-pro-32k"),
        tagline = "极速响应 · 缓存省 80% · 支持识图"
    ),
    TENCENT_HUNYUAN(
        id = "tencent_hunyuan",
        displayName = "腾讯云混元",
        baseUrl = "https://api.hunyuan.cloud.tencent.com/v1",
        defaultModel = "hunyuan-turbos-latest",
        suggestedModels = listOf("hunyuan-turbos-latest", "hunyuan-lite", "hunyuan-t1-latest", "hunyuan-vision"),
        tagline = "大厂机房极稳 · hunyuan-lite 永久免费 5 并发"
    ),
    TENCENT_LKEAP(
        id = "tencent_lkeap",
        displayName = "腾讯云 LKEAP / DeepSeek",
        baseUrl = "https://api.lkeap.cloud.tencent.com/v1",
        defaultModel = "deepseek-v3",
        suggestedModels = listOf("deepseek-v3", "deepseek-r1", "deepseek-v3-0324"),
        tagline = "腾讯云独立托管 DeepSeek 节点"
    ),
    NVIDIA(
        id = "nvidia",
        displayName = "NVIDIA NIM",
        baseUrl = "https://integrate.api.nvidia.com/v1",
        defaultModel = "qwen/qwen4-35b-a3b",
        suggestedModels = listOf(
            "qwen/qwen4-35b-a3b",
            "z-ai/glm-5.3-flash",
            "minimaxai/minimax-m3.1-flash",
            "google/gemma-3-12b-it",
            "nvidia/nemotron-3.5-lightning-30b-a3b"
        ),
        tagline = "免费 40RPM 旗舰 · 模型常更，已内置 404 自动换新"
    ),
    SILICONFLOW(
        id = "siliconflow",
        displayName = "硅基流动 SiliconFlow",
        baseUrl = "https://api.siliconflow.cn/v1",
        defaultModel = "deepseek-ai/DeepSeek-V3.2",
        suggestedModels = listOf(
            "deepseek-ai/DeepSeek-V3.2",
            "deepseek-ai/DeepSeek-V4.1-Flash",
            "zai-org/GLM-4.5-Air",
            "Qwen/Qwen3.6-35B-A3B",
            "zai-org/GLM-5.3-Flash",
            "Qwen/Qwen3-VL-8B-Instruct"
        ),
        tagline = "国内多模型聚合 · 支持 SenseVoice 语音（需账户有余额）"
    ),
    MODELSCOPE(
        id = "modelscope",
        displayName = "魔搭社区 ModelScope",
        baseUrl = "https://api-inference.modelscope.cn/v1",
        defaultModel = "Qwen/Qwen4-35B-A3B",
        suggestedModels = listOf(
            "Qwen/Qwen4-35B-A3B",
            "Qwen/Qwen3.8-Flash-Next",
            "Qwen/Qwen3.8-27B",
            "inclusionAI/Ling-3.0-flash:auto",
            "ZhipuAI/GLM-5.3-Flash:auto"
        ),
        tagline = "阿里魔搭社区推理 · 千问 4 / 3.8 直连实测稳快"
    ),
    MOONSHOT(
        id = "moonshot",
        displayName = "Kimi / 月之暗面",
        baseUrl = "https://api.moonshot.cn/v1",
        defaultModel = "kimi-k2-0711-preview",
        suggestedModels = listOf("kimi-k2-0711-preview", "moonshot-v1-8k", "moonshot-v1-32k", "moonshot-v1-128k"),
        tagline = "中文长文本理解强"
    ),
    MINIMAX(
        id = "minimax",
        displayName = "MiniMax",
        baseUrl = "https://api.minimax.chat/v1",
        defaultModel = "MiniMax-Text-01",
        suggestedModels = listOf("MiniMax-Text-01", "abab6.5s-chat"),
        tagline = "高性价比国产对话模型"
    ),
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        defaultModel = "gemini-2.5-flash",
        suggestedModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash"),
        tagline = "多模态识图强 · 需海外网络"
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        baseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "o4-mini"),
        tagline = "原生 Whisper 语音与多模态 · 需海外网络"
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        baseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "google/gemini-2.5-flash",
        suggestedModels = listOf(
            "google/gemini-2.5-flash",
            "anthropic/claude-sonnet-4",
            "openai/gpt-4o-mini",
            "deepseek/deepseek-chat-v3-0324"
        ),
        tagline = "全球全模型聚合网关 · 需海外网络"
    ),
    GROQ(
        id = "groq",
        displayName = "Groq",
        baseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        suggestedModels = listOf("llama-3.3-70b-versatile", "qwen-qwq-32b"),
        tagline = "免费极速推理 + Whisper 语音 · 需海外网络"
    ),
    CUSTOM(
        id = "custom",
        displayName = "自定义 OpenAI 兼容",
        baseUrl = "",
        defaultModel = "",
        suggestedModels = emptyList(),
        tagline = "手动填写任意中转站或自建接口地址"
    );

    companion object {
        private val ZHIPU_FULL_KEY_REGEX = Regex("""^[0-9a-fA-F]{24,64}\.[A-Za-z0-9_\-]{8,}$""")

        fun fromId(id: String?): AiProviderPreset =
            entries.firstOrNull { it.id == id } ?: ZHIPU

        /** 根据粘贴的 API Key 前缀/特征智能识别服务商，降低小白选错厂商概率 */
        fun detectFromApiKey(rawKey: String): AiProviderPreset? {
            val k = rawKey.trim()
            if (k.length < 12) return null
            return when {
                k.startsWith("nvapi-") -> NVIDIA
                k.startsWith("ms-") -> MODELSCOPE
                k.startsWith("pk-") -> SILICONFLOW
                k.startsWith("gsk_") -> GROQ
                k.startsWith("sk-or-v1-") -> OPENROUTER
                k.startsWith("AIza") -> GEMINI
                ZHIPU_FULL_KEY_REGEX.matches(k) -> ZHIPU
                else -> null
            }
        }
    }
}

enum class AiModelTier {
    RECOMMENDED,
    STANDARD,
    SPECIALIZED
}

@Immutable
data class AiModelInsight(
    val badge: String,
    val summary: String,
    val tier: AiModelTier,
    val supportsVision: Boolean = false,
    val isFallback: Boolean = false
)

private val MODEL_PARAM_SIZE_REGEX = Regex("""(?<!\d)(\d{1,3})b\b""")

/**
 * 把晦涩的英文模型 ID 翻译成小白一眼看懂的中文用途与适用度建议（专治 NVIDIA / 聚合站杂乱模型列表）
 */
fun describeAiModel(modelId: String, providerId: String = ""): AiModelInsight {
    val low = modelId.trim().lowercase(Locale.US)
    val isNvidia = providerId == AiProviderPreset.NVIDIA.id
    val isModelScope = providerId == AiProviderPreset.MODELSCOPE.id
    val isSiliconFlow = providerId == AiProviderPreset.SILICONFLOW.id
    val isProOnly = isSiliconFlow && low.startsWith("pro/")
    val isVision = low.contains("-vl") || low.contains("vision") || low.contains("4.6v") ||
        low.contains("4.5v") || low.contains("glm-4v") || low.contains("gemini") ||
        low.contains("gpt-4o") || low.contains("gpt-4.1")

    return when {
        low.contains("decider") || low.contains("router") || low.contains("judge") ||
            low.contains("reward") || low.contains("guard") || low.contains("shield") || low.contains("safety") ||
            low.contains("image-edit") || low.contains("captioner") || low.contains("ocr") ||
            low.contains("gui-owl") || low.contains("autoglm-phone") || low.contains("antangelmed") ->
            AiModelInsight("辅助专用", "路由/视觉工具/风控专用模型，不是日常对话模型，不建议选", AiModelTier.SPECIALIZED)

        low.contains("poolside") || low.contains("laguna") || low.contains("coder") ||
            low.contains("codestral") || low.contains("devstral") || low.contains("starcoder") ||
            low.contains("xiyansql") || low.contains("-code") ->
            AiModelInsight("代码专用", "面向编程写代码的模型，不建议用来拆解日常待办", AiModelTier.SPECIALIZED)

        low.contains("deepseek-v3.2") ->
            AiModelInsight(
                badge = if (isProOnly) "Pro · 需现金" else "推荐 · 极速",
                summary = if (isProOnly) "DeepSeek V3.2 付费专享档（仅扣充值余额），直出 JSON 极稳"
                else "DeepSeek V3.2 主力档，直出中文待办无多余思考耗时、响应稳快",
                tier = if (isProOnly) AiModelTier.STANDARD else AiModelTier.RECOMMENDED
            )

        low.contains("deepseek-v4.1-flash") || low.contains("deepseek-v4-flash") || low.contains("deepseek-flash") || low.contains("deepseek-chat") ->
            AiModelInsight(
                badge = if (isModelScope) "魔搭慎选" else "主力推荐",
                summary = if (isModelScope) "魔搭节点常需魔力币或第三方 Key 才可调用，容易报 400/409，建议改选千问直连"
                else "DeepSeek 极速主力，中文待办拆解准、响应快、性价比极高",
                tier = if (isModelScope) AiModelTier.SPECIALIZED else AiModelTier.RECOMMENDED
            )

        low.contains("deepseek-v4-pro") || low.contains("deepseek-reasoner") || low.contains("deepseek-r1") || low.endsWith("/r1") ->
            AiModelInsight("深度推理", "逻辑推理极强，适合复杂任务重排；日常单条记事略慢", AiModelTier.STANDARD)

        low.contains("deepseek") ->
            AiModelInsight(
                badge = if (isProOnly) "Pro · 需现金" else "推荐",
                summary = if (isProOnly) "DeepSeek Pro 付费通道（需充值余额），中文理解与待办拆解稳"
                else "DeepSeek 通用对话模型，中文理解与待办拆解稳",
                tier = if (isProOnly) AiModelTier.STANDARD else AiModelTier.RECOMMENDED
            )

        low.contains("glm-4.6v") || low.contains("glm-4.5v") || low.contains("glm-4v") ->
            AiModelInsight("推荐 · 识图", "智谱视觉快模型，秒级响应 + 支持聊天/账单截图识图", AiModelTier.RECOMMENDED, supportsVision = true)

        low.contains("glm-4.7-flashx") ->
            AiModelInsight("推荐 · 极速", "智谱低价独享通道，比免费版并发更稳更快", AiModelTier.RECOMMENDED)

        low.contains("glm-4.7-flash") || low.contains("glm-4-flash") ->
            AiModelInsight(
                badge = if (isModelScope) "易限流" else "推荐 · 免费",
                summary = if (isModelScope) "智谱免费档在魔搭高峰期极易触发 429 拥堵，建议优先选千问直连"
                else "智谱免费高速文字模型，日常待办拆解零成本够用",
                tier = if (isModelScope) AiModelTier.STANDARD else AiModelTier.RECOMMENDED
            )

        low.contains("glm-4.5-air") ->
            AiModelInsight("推荐 · 轻量", "智谱轻量快模型，实测响应极快（约 2 秒），日常待办性价比高", AiModelTier.RECOMMENDED)

        low.contains("glm-5.3-flash") ->
            AiModelInsight(
                badge = if (isModelScope) "备选 · 慢些" else "推荐 · 新版",
                summary = if (isModelScope) "魔搭可调用的智谱新版快模型，但自带思考链耗时约 4 秒，次于千问 4"
                else "智谱新版轻量主力，中文理解扎实、适合日常拆解待办",
                tier = if (isModelScope) AiModelTier.STANDARD else AiModelTier.RECOMMENDED
            )

        low.contains("glm") ->
            AiModelInsight(
                badge = if (isNvidia || isModelScope) "备选" else "推荐",
                summary = if (isNvidia) "智谱新版中文大模型，理解扎实，但 NVIDIA 海外节点偶发偏慢"
                else "智谱通用大模型，中文理解与结构化提取表现扎实",
                tier = if (isNvidia || isModelScope) AiModelTier.STANDARD else AiModelTier.RECOMMENDED,
                supportsVision = isVision
            )

        low.contains("qwen") && isVision ->
            AiModelInsight("推荐 · 识图", "通义千问视觉模型，擅长识别聊天记录、日程与票据截图", AiModelTier.RECOMMENDED, supportsVision = true)

        low.contains("qwen4-35b") || low.contains("qwen3.8-flash") || low.contains("qwen3.8-27b") ->
            AiModelInsight(
                badge = "主力推荐",
                summary = when {
                    isModelScope -> "魔搭实测直连秒回（1.4–2.3秒）且支持关思考，中文待办极稳"
                    isNvidia -> "通义千问轻快主力（实测 NVIDIA 稳定可用），中文待办与时间推算准确"
                    else -> "通义千问新版轻快主力，中文待办拆解与时间解析极稳"
                },
                tier = AiModelTier.RECOMMENDED
            )

        low.contains("qwen4") || low.contains("qwen3.6") || low.contains("qwen3") || low.contains("qwen-flash") || low.contains("qwen-turbo") || low.contains("qwen-plus") ->
            AiModelInsight(
                badge = if (isProOnly) "Pro · 需现金" else "推荐 · 快稳",
                summary = when {
                    isNvidia -> "通义千问轻快主力（实测 NVIDIA 稳定可用），中文待办与时间推算准确"
                    isModelScope && low.contains("qwen3.5") -> "魔搭该旧版节点常无推理提供商（易报 400），请改选 Qwen4-35B-A3B"
                    else -> "通义千问轻快主力，中文待办拆解与时间推算稳定好用"
                },
                tier = if ((isModelScope && low.contains("qwen3.5")) || isProOnly) AiModelTier.STANDARD else AiModelTier.RECOMMENDED
            )

        low.contains("qwen") ->
            AiModelInsight("推荐", "通义千问中文大模型，日常拆解任务与时间解析稳定", AiModelTier.RECOMMENDED)

        low.contains("ling-3.0-flash") || low.contains("ling-flash") || low.contains("ling-2.6") ->
            AiModelInsight("推荐 · 快稳", "蚂蚁百灵轻量快模型，魔搭实测约 2 秒直出中文待办，适合做备用", AiModelTier.RECOMMENDED)

        low.contains("hy4.1") ->
            AiModelInsight("推荐 · 轻量", "腾讯混元 4.1 轻量快模型，中文日常对话与任务拆解响应快", AiModelTier.RECOMMENDED)

        low.contains("longcat") ->
            AiModelInsight("备选", "美团龙猫国产通用大模型，中文口语理解不错，可作次级备选", AiModelTier.STANDARD)

        low.contains("mimo") ->
            AiModelInsight("备选", "小米 MiMo 轻量推理模型，魔搭路由可能受魔力币限制", AiModelTier.STANDARD)

        low.contains("ernie") ->
            AiModelInsight("备选", "百度文心开源模型，部分社区节点权限受限，建议先测连接", AiModelTier.STANDARD)

        low.contains("doubao") ->
            AiModelInsight(
                badge = if (isVision) "推荐 · 识图" else "推荐 · 极速",
                summary = "字节豆包主力模型，响应极快，适合高频日常待办记录",
                tier = AiModelTier.RECOMMENDED,
                supportsVision = isVision
            )

        low.contains("hunyuan-lite") ->
            AiModelInsight("推荐 · 免费", "腾讯混元永久免费档，大厂机房极稳，很适合做备用兜底", AiModelTier.RECOMMENDED)

        low.contains("hunyuan") ->
            AiModelInsight(
                badge = if (isVision) "推荐 · 识图" else "推荐",
                summary = "腾讯云混元大模型，机房稳定，中文指令遵循度高",
                tier = AiModelTier.RECOMMENDED,
                supportsVision = isVision
            )

        low.contains("kimi") || low.contains("moonshot") ->
            AiModelInsight("推荐 · 长文", "月之暗面 Kimi，擅长把大段会议纪要/聊天记录归纳成待办", AiModelTier.RECOMMENDED)

        low.contains("minimax") ->
            AiModelInsight(
                badge = if (isNvidia) "备选" else "通用",
                summary = if (isNvidia) "MiniMax 国产对话模型，中文自然，但 NVIDIA 节点高峰易超时"
                else "MiniMax 国产对话模型，中文表达自然、性价比高",
                tier = AiModelTier.STANDARD
            )

        low.contains("stepfun") || low.contains("step-") ->
            AiModelInsight("备选", "阶跃星辰国产大模型，中文对话可用，可作为次级备选", AiModelTier.STANDARD)

        low.contains("gemini") ->
            AiModelInsight("推荐 · 识图", "Google 多模态快模型，识图与结构化提取能力极强（需海外网络）", AiModelTier.RECOMMENDED, supportsVision = true)

        low.contains("gpt-4o") || low.contains("gpt-4.1") || low.startsWith("o3") || low.startsWith("o4") ->
            AiModelInsight("推荐 · 识图", "OpenAI 主力模型，结构化输出极稳，支持截图识图", AiModelTier.RECOMMENDED, supportsVision = isVision)

        low.contains("claude") ->
            AiModelInsight("推荐", "Anthropic Claude，语义理解与格式遵循顶尖，单价偏高", AiModelTier.RECOMMENDED, supportsVision = true)

        low.contains("gemma") ->
            AiModelInsight("轻量备选", "Google 开源轻量模型，响应快，复杂中文格式偶有小偏差", AiModelTier.STANDARD)

        low.contains("llama") ->
            AiModelInsight("偏英文", "Meta 开源大模型，英文表现强，中文待办拆解略逊于千问/DeepSeek", AiModelTier.STANDARD)

        low.contains("mistral") || low.contains("mixtral") ->
            AiModelInsight("偏英文", "欧洲开源通用模型，英文处理稳，中文口语理解一般", AiModelTier.STANDARD)

        low.contains("nemotron") ->
            AiModelInsight("NVIDIA 自研", "英伟达自研推理模型，偏英文场景，中文待办拆解表现一般", AiModelTier.STANDARD)

        else -> {
            val sizeB = MODEL_PARAM_SIZE_REGEX.find(low)?.groupValues?.getOrNull(1)?.toIntOrNull()
            when {
                sizeB != null && sizeB <= 14 ->
                    AiModelInsight("冷门 · 轻量", "未收录的小参数模型（约 ${sizeB}B），速度快但中文格式稳定性未知", AiModelTier.SPECIALIZED, isFallback = true)
                sizeB != null && sizeB >= 70 ->
                    AiModelInsight("冷门 · 大杯", "未收录的大参数模型（约 ${sizeB}B），可能响应偏慢，建议优先选上方推荐款", AiModelTier.SPECIALIZED, isFallback = true)
                low.contains("mini") || low.contains("xs") || low.contains("small") || low.contains("flash") || low.contains("lite") ->
                    AiModelInsight("冷门 · 轻量", "未收录的第三方轻量模型，建议先点「测试连接」验证中文效果", AiModelTier.SPECIALIZED, isFallback = true)
                else ->
                    AiModelInsight("冷门模型", "未收录的第三方模型，中文待办效果未知，建议优先选上方推荐款", AiModelTier.SPECIALIZED, isFallback = true)
            }
        }
    }
}

/** 优先读取已持久化保存的主 AI 解读缓存，未命中时回落到本地规则字典 */
fun resolveAiModelInsight(
    modelId: String,
    providerId: String = "",
    cachedInsights: Map<String, AiModelInsight> = emptyMap()
): AiModelInsight {
    val key = modelId.trim().lowercase(Locale.US)
    cachedInsights[key]?.let { return it }
    return describeAiModel(modelId, providerId)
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

/**
 * 256 色感知均匀广色谱标签配色引擎：
 * - 覆盖 64 档色相 × 4 档高可读明度/饱和度（共 256 色），深色黑曜底与浅色陶瓷底均自动做明度对比校准
 * - 新建标签或一键换色时基于最大最小色差贪心选色，自动微调色相与明度，杜绝撞色
 */
object TagColorSpectrum {
    const val SPECTRUM_SIZE = 256
    private const val HUE_STEPS = 64
    private val TIERS = arrayOf(
        0.64f to 0.94f, // 清透高饱和亮色
        0.52f to 0.96f, // 柔和陶瓷粉彩
        0.74f to 0.86f, // 浓郁宝石色
        0.44f to 0.84f  // 温润莫兰迪色
    )

    /** 按 0..255 色谱序号生成深色模式下高辨识度 ARGB Hex */
    fun darkHexForIndex(index: Int): Long {
        val idx = ((index % SPECTRUM_SIZE) + SPECTRUM_SIZE) % SPECTRUM_SIZE
        val hueStep = idx % HUE_STEPS
        val tierIdx = idx / HUE_STEPS
        val (sat, value) = TIERS[tierIdx.coerceIn(0, TIERS.lastIndex)]
        // 黄金相位微偏移，避免相邻阶落在相同纯红/绿尖峰
        val hue = ((hueStep * (360f / HUE_STEPS)) + tierIdx * 2.8f) % 360f
        return hsvToArgbLong(hue, sat, value)
    }

    /** 按深/浅主题自动校准对比度（深色模式通透柔和发光，浅色模式适度压深保清晰） */
    fun adaptHexForTheme(darkHex: Long, isDark: Boolean): Long {
        if (isDark) return darkHex or 0xFF000000L
        val (h, s, v) = argbLongToHsv(darkHex)
        val lightSat = (s * 1.18f).coerceIn(0.42f, 0.88f)
        val lightVal = (v * 0.68f).coerceIn(0.42f, 0.72f)
        return hsvToArgbLong(h, lightSat, lightVal)
    }

    /** 根据 0f..1f 连续色谱滑条位置（对应 256 档）生成深色基准 ARGB */
    fun darkHexFromFraction(fraction: Float): Long {
        val clamped = fraction.coerceIn(0f, 1f)
        val hue = clamped * 358f
        // 连续滑条采用高可读平衡陶瓷饱和度与亮度，并随色相做感知亮度微补偿（避开黄绿刺眼/深蓝过暗）
        val sat = if (hue in 45f..165f) 0.58f else 0.64f
        val value = if (hue in 215f..275f) 0.96f else 0.92f
        return hsvToArgbLong(hue, sat, value)
    }

    /** 反推任意颜色在 0f..1f 色相滑条上的大致位置 */
    fun fractionFromHex(hex: Long): Float {
        val (h, _, _) = argbLongToHsv(hex)
        return (h / 358f).coerceIn(0f, 1f)
    }

    /** 兜底确定性色（未配置过颜色的历史遗留标签也能落入 256 色广谱而不挤在 6 色里） */
    fun fallbackColorHex(tag: String, isDark: Boolean): Long {
        val hash = tag.hashCode() and 0x7FFFFFFF
        val idx = (hash * 37 + tag.length * 13) % SPECTRUM_SIZE
        return adaptHexForTheme(darkHexForIndex(idx), isDark)
    }

    /**
     * 从 256 色广谱中自动挑选与所有已用颜色色差最大（绝不重复）的新颜色
     * - [usedDarkHexes]: 现有全部标签已占用的深色基准 ARGB 集合
     * - [seed]: 标签名或随机扰动种子，用于同分打破平局与微调
     */
    fun pickDistinctColorHex(usedDarkHexes: Collection<Long>, seed: String = ""): Long {
        val usedHsv = usedDarkHexes.map { argbLongToHsv(it) }
        val seedOffset = ((seed.hashCode() and 0x7FFFFFFF) + (System.nanoTime().toInt() and 0xFF)) % SPECTRUM_SIZE
        if (usedHsv.isEmpty()) {
            return darkHexForIndex(seedOffset)
        }
        var bestHex = darkHexForIndex(seedOffset)
        var bestMinDist = -1f
        for (step in 0 until SPECTRUM_SIZE) {
            val idx = (seedOffset + step * 17) % SPECTRUM_SIZE
            val candidateHex = darkHexForIndex(idx)
            val candHsv = argbLongToHsv(candidateHex)
            var minDist = Float.MAX_VALUE
            for (u in usedHsv) {
                val d = perceptualHsvDistance(candHsv, u)
                if (d < minDist) minDist = d
            }
            if (minDist > bestMinDist) {
                bestMinDist = minDist
                bestHex = candidateHex
            }
        }
        return bestHex
    }

    private fun perceptualHsvDistance(a: Triple<Float, Float, Float>, b: Triple<Float, Float, Float>): Float {
        val rawHueDiff = kotlin.math.abs(a.first - b.first)
        val hueDiff = minOf(rawHueDiff, 360f - rawHueDiff) / 180f // 0..1
        val satDiff = kotlin.math.abs(a.second - b.second)
        val valDiff = kotlin.math.abs(a.third - b.third)
        return hueDiff * 2.4f + satDiff * 0.75f + valDiff * 0.65f
    }

    private fun hsvToArgbLong(hDeg: Float, s: Float, v: Float): Long {
        val h = ((hDeg % 360f) + 360f) % 360f
        val c = v * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    private fun argbLongToHsv(argb: Long): Triple<Float, Float, Float> {
        val r = ((argb shr 16) and 0xFFL) / 255f
        val g = ((argb shr 8) and 0xFFL) / 255f
        val b = (argb and 0xFFL) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val h = when {
            delta < 1e-5f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = if (max < 1e-5f) 0f else delta / max
        return Triple(h, s, max)
    }
}

/** 单个标签的自动标色与配色配置（支持 6 陶瓷快捷色与 256 色广色谱自定义色） */
@Immutable
data class TagColorConfig(
    val autoColor: Boolean = true,
    val palette: TagCeramicPalette = TagCeramicPalette.CERAMIC_BLUE,
    val customColorHex: Long? = null
) {
    /** 解析该标签在深/浅主题下的实际 ARGB 颜色值 */
    fun resolveColorHex(isDark: Boolean): Long {
        val custom = customColorHex
        if (custom != null) {
            return TagColorSpectrum.adaptHexForTheme(custom, isDark)
        }
        return if (isDark) palette.darkColorHex else palette.lightColorHex
    }

    /** 深色基准色值（供防重色差计算） */
    val baseDarkHex: Long
        get() = customColorHex ?: palette.darkColorHex
}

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
    val allowThinkingForReorder: Boolean = true,
    val savedAiProfiles: List<SavedAiProfile> = emptyList(),
    val activeAiProfileId: String? = null,
    val autoFailoverEnabled: Boolean = true,
    val autoSaveAfterAi: Boolean = true,
    val timezone: String = TimeUtils.DEFAULT_TIMEZONE,
    val nagIntervalMinutes: Int = 30,
    val quietHoursForNag: Boolean = true,
    val quietStartMinutes: Int = 23 * 60,
    val quietEndMinutes: Int = 8 * 60 + 30,
    val weekendQuietStartMinutes: Int = 0,
    val weekendQuietEndMinutes: Int = 10 * 60,
    val customHolidays: List<String> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val cardSlot2: CardQuickAction = CardQuickAction.SNOOZE_30M,
    val cardSlot3: CardQuickAction = CardQuickAction.SMART_SNOOZE,
    val todayLeftSwipeAction: TodayLeftSwipeAction = TodayLeftSwipeAction.TOMORROW_930,
    val leftSwipeWheelEnabled: Boolean = true,
    val leftSwipeWheelSlots: List<TodayLeftSwipeAction> = TodayLeftSwipeAction.DEFAULT_WHEEL_SLOTS,
    val pinnedCaptureTools: List<CaptureBarTool> = CaptureBarTool.DEFAULT_PINNED,
    val tempFocusTaskId: Long? = null,
    val tempFocusUntilMillis: Long = 0L,
    val tempFocusDefaultMinutes: Int = 10,
    val customTags: List<String> = DEFAULT_CUSTOM_TAGS,
    val tagColorConfigs: Map<String, TagColorConfig> = DEFAULT_TAG_COLOR_CONFIGS,
    val githubToken: String = "",
    val lowBalanceAlertEnabled: Boolean = true,
    val lowBalanceThreshold: Double = 1.0,
    val lastKnownBalance: Double? = null,
    val lastKnownBalanceCurrency: String = "CNY",
    val lowBalanceDismissedKey: String = "",
    val modelProbeIntervalHours: Int = 24,
    val lastModelProbeAtMillis: Long = 0L,
    val lastModelProbeVersionCode: Int = 0,
    val discoveredModels: List<String> = emptyList(),
    val pendingNewModels: List<String> = emptyList(),
    val cachedModelInsights: Map<String, AiModelInsight> = emptyMap()
) {
    /** 当前低余额提醒抑制 Key（服务商 / 币种 / 阈值变更时会自动失效并重新提醒） */
    val currentLowBalanceDismissKey: String
        get() = "$providerId|$lastKnownBalanceCurrency|${"%.2f".format(Locale.US, lowBalanceThreshold)}"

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
            DEFAULT_TAG_COLOR_CONFIGS[tag] ?: TagColorConfig(
                autoColor = true,
                palette = TagCeramicPalette.WARM_GRAY,
                customColorHex = TagColorSpectrum.fallbackColorHex(tag, isDark = true)
            )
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
        return "%02d:%02d".format(Locale.US, clamped / 60, clamped % 60)
    }
}

/**
 * 基于 DataStore Preferences 的本地设置仓库（API Key 仅保存在本机沙盒）
 */
class SettingsRepository(private val context: Context) {

    companion object {
        private val ISO_DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")

        private fun isValidIsoDate(raw: String): Boolean {
            if (!ISO_DATE_REGEX.matches(raw)) return false
            return runCatching { LocalDate.parse(raw) }.isSuccess
        }
    }

    private object Keys {
        val PROVIDER_ID = stringPreferencesKey("provider_id")
        val BASE_URL = stringPreferencesKey("base_url")
        val MODEL = stringPreferencesKey("model")
        val API_KEY = stringPreferencesKey("api_key")
        val DISABLE_THINKING = booleanPreferencesKey("disable_thinking")
        val ALLOW_THINKING_FOR_REORDER = booleanPreferencesKey("allow_thinking_for_reorder")
        val SAVED_AI_PROFILES = stringPreferencesKey("saved_ai_profiles_json")
        val ACTIVE_AI_PROFILE_ID = stringPreferencesKey("active_ai_profile_id")
        val AUTO_FAILOVER_ENABLED = booleanPreferencesKey("auto_failover_enabled")
        val AUTO_SAVE_AFTER_AI = booleanPreferencesKey("auto_save_after_ai")
        val TIMEZONE = stringPreferencesKey("timezone")
        val NAG_INTERVAL_MINUTES = intPreferencesKey("nag_interval_minutes")
        val QUIET_HOURS_FOR_NAG = booleanPreferencesKey("quiet_hours_for_nag")
        val QUIET_START_MINUTES = intPreferencesKey("quiet_start_minutes")
        val QUIET_END_MINUTES = intPreferencesKey("quiet_end_minutes")
        val WEEKEND_QUIET_START_MINUTES = intPreferencesKey("weekend_quiet_start_minutes")
        val WEEKEND_QUIET_END_MINUTES = intPreferencesKey("weekend_quiet_end_minutes")
        val CUSTOM_HOLIDAYS = stringPreferencesKey("custom_holidays")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CARD_SLOT_2 = stringPreferencesKey("card_slot_2")
        val CARD_SLOT_3 = stringPreferencesKey("card_slot_3")
        val TODAY_LEFT_SWIPE_ACTION = stringPreferencesKey("today_left_swipe_action")
        val LEFT_SWIPE_WHEEL_ENABLED = booleanPreferencesKey("left_swipe_wheel_enabled")
        val LEFT_SWIPE_WHEEL_SLOTS = stringPreferencesKey("left_swipe_wheel_slots")
        val PINNED_CAPTURE_TOOLS = stringPreferencesKey("pinned_capture_tools")
        val TEMP_FOCUS_TASK_ID = longPreferencesKey("temp_focus_task_id")
        val TEMP_FOCUS_UNTIL_MILLIS = longPreferencesKey("temp_focus_until_millis")
        val TEMP_FOCUS_DEFAULT_MINUTES = intPreferencesKey("temp_focus_default_minutes")
        val CUSTOM_TAGS = stringPreferencesKey("custom_tags")
        val TAG_COLOR_CONFIGS = stringPreferencesKey("tag_color_configs")
        val GITHUB_TOKEN = stringPreferencesKey("github_token")
        val LOW_BALANCE_ALERT_ENABLED = booleanPreferencesKey("low_balance_alert_enabled")
        val LOW_BALANCE_THRESHOLD = doublePreferencesKey("low_balance_threshold")
        val LAST_KNOWN_BALANCE = doublePreferencesKey("last_known_balance")
        val LAST_KNOWN_BALANCE_CURRENCY = stringPreferencesKey("last_known_balance_currency")
        val LOW_BALANCE_DISMISSED_KEY = stringPreferencesKey("low_balance_dismissed_key")
        val MODEL_PROBE_INTERVAL_HOURS = intPreferencesKey("model_probe_interval_hours")
        val LAST_MODEL_PROBE_AT_MILLIS = longPreferencesKey("last_model_probe_at_millis")
        val LAST_MODEL_PROBE_VERSION_CODE = intPreferencesKey("last_model_probe_version_code")
        val DISCOVERED_MODELS = stringPreferencesKey("discovered_models")
        val PENDING_NEW_MODELS = stringPreferencesKey("pending_new_models")
        val CACHED_MODEL_INSIGHTS = stringPreferencesKey("cached_model_insights_json")
    }

    val settingsFlow: Flow<SettingsState> = context.settingsDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
        val provider = AiProviderPreset.fromId(prefs[Keys.PROVIDER_ID])
        val rawFocusId = prefs[Keys.TEMP_FOCUS_TASK_ID] ?: -1L
        SettingsState(
            providerId = provider.id,
            baseUrl = prefs[Keys.BASE_URL] ?: provider.baseUrl,
            model = prefs[Keys.MODEL] ?: provider.defaultModel,
            apiKey = prefs[Keys.API_KEY] ?: "",
            disableThinking = prefs[Keys.DISABLE_THINKING] ?: true,
            allowThinkingForReorder = prefs[Keys.ALLOW_THINKING_FOR_REORDER] ?: true,
            savedAiProfiles = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES]),
            activeAiProfileId = prefs[Keys.ACTIVE_AI_PROFILE_ID]?.takeIf { it.isNotBlank() },
            autoFailoverEnabled = prefs[Keys.AUTO_FAILOVER_ENABLED] ?: true,
            autoSaveAfterAi = prefs[Keys.AUTO_SAVE_AFTER_AI] ?: true,
            timezone = prefs[Keys.TIMEZONE] ?: TimeUtils.DEFAULT_TIMEZONE,
            nagIntervalMinutes = (prefs[Keys.NAG_INTERVAL_MINUTES] ?: 30).coerceIn(1, 720),
            quietHoursForNag = prefs[Keys.QUIET_HOURS_FOR_NAG] ?: true,
            quietStartMinutes = (prefs[Keys.QUIET_START_MINUTES] ?: (23 * 60)).coerceIn(0, 23 * 60 + 59),
            quietEndMinutes = (prefs[Keys.QUIET_END_MINUTES] ?: (8 * 60 + 30)).coerceIn(0, 23 * 60 + 59),
            weekendQuietStartMinutes = (prefs[Keys.WEEKEND_QUIET_START_MINUTES] ?: 0).coerceIn(0, 23 * 60 + 59),
            weekendQuietEndMinutes = (prefs[Keys.WEEKEND_QUIET_END_MINUTES] ?: (10 * 60)).coerceIn(0, 23 * 60 + 59),
            customHolidays = prefs[Keys.CUSTOM_HOLIDAYS]?.split(",")
                ?.map { it.trim() }
                ?.filter { isValidIsoDate(it) }
                ?.distinct()
                ?.sorted()
                ?: emptyList(),
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
            cardSlot2 = CardQuickAction.fromId(prefs[Keys.CARD_SLOT_2], CardQuickAction.SNOOZE_30M),
            cardSlot3 = CardQuickAction.fromId(prefs[Keys.CARD_SLOT_3], CardQuickAction.SMART_SNOOZE),
            todayLeftSwipeAction = TodayLeftSwipeAction.fromId(prefs[Keys.TODAY_LEFT_SWIPE_ACTION]),
            leftSwipeWheelEnabled = prefs[Keys.LEFT_SWIPE_WHEEL_ENABLED] ?: true,
            leftSwipeWheelSlots = decodeWheelSlots(prefs[Keys.LEFT_SWIPE_WHEEL_SLOTS]),
            pinnedCaptureTools = decodePinnedCaptureTools(prefs[Keys.PINNED_CAPTURE_TOOLS]),
            tempFocusTaskId = rawFocusId.takeIf { it > 0L },
            tempFocusUntilMillis = prefs[Keys.TEMP_FOCUS_UNTIL_MILLIS] ?: 0L,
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
            lowBalanceDismissedKey = prefs[Keys.LOW_BALANCE_DISMISSED_KEY] ?: "",
            modelProbeIntervalHours = (prefs[Keys.MODEL_PROBE_INTERVAL_HOURS] ?: 24).coerceAtLeast(0),
            lastModelProbeAtMillis = prefs[Keys.LAST_MODEL_PROBE_AT_MILLIS] ?: 0L,
            lastModelProbeVersionCode = prefs[Keys.LAST_MODEL_PROBE_VERSION_CODE] ?: 0,
            discoveredModels = prefs[Keys.DISCOVERED_MODELS]?.split(",")
                ?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct() ?: emptyList(),
            pendingNewModels = prefs[Keys.PENDING_NEW_MODELS]?.split(",")
                ?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct() ?: emptyList(),
            cachedModelInsights = decodeCachedModelInsights(prefs[Keys.CACHED_MODEL_INSIGHTS])
        )
    }

    private fun decodeCachedModelInsights(raw: String?): Map<String, AiModelInsight> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = LinkedHashMap<String, AiModelInsight>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val key = obj.optString("id").trim().lowercase(Locale.US)
                val badge = obj.optString("badge").trim()
                val summary = obj.optString("summary").trim()
                if (key.isEmpty() || summary.isEmpty()) continue
                val tier = when (obj.optString("tier").trim().uppercase(Locale.US)) {
                    "RECOMMENDED" -> AiModelTier.RECOMMENDED
                    "SPECIALIZED" -> AiModelTier.SPECIALIZED
                    else -> AiModelTier.STANDARD
                }
                map[key] = AiModelInsight(
                    badge = badge.ifBlank { "AI 解读" },
                    summary = summary,
                    tier = tier,
                    supportsVision = obj.optBoolean("vision", false),
                    isFallback = false
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun encodeCachedModelInsights(map: Map<String, AiModelInsight>): String {
        val arr = JSONArray()
        map.entries.toList().takeLast(120).forEach { (id, insight) ->
            arr.put(
                JSONObject().apply {
                    put("id", id.trim().lowercase(Locale.US))
                    put("badge", insight.badge)
                    put("summary", insight.summary)
                    put("tier", insight.tier.name)
                    put("vision", insight.supportsVision)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeWheelSlots(raw: String?): List<TodayLeftSwipeAction> {
        if (raw.isNullOrBlank()) return TodayLeftSwipeAction.DEFAULT_WHEEL_SLOTS
        val parsed = raw.split(",")
            .map { TodayLeftSwipeAction.fromId(it.trim()) }
            .filter { it != TodayLeftSwipeAction.DISABLED }
        return if (parsed.size == 3) parsed else TodayLeftSwipeAction.DEFAULT_WHEEL_SLOTS
    }

    private fun decodePinnedCaptureTools(raw: String?): List<CaptureBarTool> {
        if (raw == null) return CaptureBarTool.DEFAULT_PINNED
        if (raw == "__NONE__" || raw.isBlank()) return emptyList()
        return raw.split(",")
            .mapNotNull { CaptureBarTool.fromId(it) }
            .distinct()
            .take(3)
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
                val customHex = parts.getOrNull(3)?.trim()?.takeIf { it.isNotEmpty() }
                    ?.removePrefix("0x")?.removePrefix("0X")
                    ?.toLongOrNull(16)
                    ?.let { it or 0xFF000000L }
                if (tag.isNotEmpty()) {
                    result[tag] = TagColorConfig(autoColor = autoColor, palette = palette, customColorHex = customHex)
                }
            }
        }
        return result
    }

    private fun encodeTagColorConfigs(map: Map<String, TagColorConfig>): String =
        map.entries.joinToString("|") { (tag, cfg) ->
            val safeTag = tag.replace(":", "").replace("|", "").trim()
            val hexPart = cfg.customColorHex?.let { ":" + (it and 0xFFFFFFFFL).toString(16).uppercase() }.orEmpty()
            "$safeTag:${cfg.palette.id}:${cfg.autoColor}$hexPart"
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

    private fun clearProviderDerivedCacheIfChanged(prefs: MutablePreferences, newProviderId: String, newBaseUrl: String) {
        val oldProviderId = prefs[Keys.PROVIDER_ID]
        val oldBaseUrl = prefs[Keys.BASE_URL]
        if (oldProviderId != newProviderId || (oldBaseUrl != null && oldBaseUrl.trim() != newBaseUrl.trim())) {
            prefs.remove(Keys.LAST_KNOWN_BALANCE)
            prefs.remove(Keys.DISCOVERED_MODELS)
            prefs.remove(Keys.PENDING_NEW_MODELS)
            prefs.remove(Keys.LAST_MODEL_PROBE_AT_MILLIS)
        }
    }

    suspend fun saveAiProfile(
        name: String,
        providerId: String,
        baseUrl: String,
        model: String,
        apiKey: String,
        disableThinking: Boolean,
        overwriteProfileId: String? = null,
        activateAfterSave: Boolean = true
    ): SavedAiProfile {
        val cleanBaseUrl = baseUrl.trim()
        val cleanModel = model.trim()
        val cleanApiKey = apiKey.trim()
        val defaultAutoName = "${AiProviderPreset.fromId(providerId).displayName.substringBefore(" /")} · ${cleanModel.ifEmpty { "默认" }}"
        var saved: SavedAiProfile? = null
        context.settingsDataStore.edit { prefs ->
            val existing = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES]).toMutableList()
            val prevActiveId = prefs[Keys.ACTIVE_AI_PROFILE_ID].orEmpty()
            val explicitIdx = overwriteProfileId?.let { id -> existing.indexOfFirst { it.id == id } } ?: -1
            // 防重复克隆：新建模式下若已存在完全相同的厂商+地址+模型+Key，直接原地更新而非叠出重复胶囊
            val dedupIdx = if (explicitIdx >= 0) {
                explicitIdx
            } else {
                existing.indexOfFirst {
                    it.providerId == providerId &&
                        it.baseUrl.equals(cleanBaseUrl, ignoreCase = true) &&
                        it.model.equals(cleanModel, ignoreCase = true) &&
                        it.apiKey == cleanApiKey
                }
            }
            val rawName = name.trim().ifEmpty { defaultAutoName }
            val otherNames = existing
                .filterIndexed { idx, _ -> idx != dedupIdx }
                .map { it.name }
                .toSet()
            val uniqueName = if (rawName in otherNames) {
                val keyTail = cleanApiKey.takeLast(4).takeIf { it.length >= 4 }
                val candidate = if (keyTail != null) "$rawName · $keyTail" else "$rawName (2)"
                if (candidate !in otherNames) candidate else "$rawName #${existing.size + 1}"
            } else {
                rawName
            }
            val profile = SavedAiProfile(
                id = if (dedupIdx >= 0) existing[dedupIdx].id else UUID.randomUUID().toString().take(8),
                name = uniqueName,
                providerId = providerId,
                baseUrl = cleanBaseUrl,
                model = cleanModel,
                apiKey = cleanApiKey,
                disableThinking = disableThinking
            )
            if (dedupIdx >= 0) {
                existing[dedupIdx] = profile
            } else {
                existing.add(profile)
            }
            saved = profile
            val updatedList = existing.takeLast(12)
            prefs[Keys.SAVED_AI_PROFILES] = encodeAiProfiles(updatedList)

            val shouldActivate = activateAfterSave ||
                prevActiveId.isBlank() ||
                updatedList.none { it.id == prevActiveId } ||
                prevActiveId == profile.id
            if (shouldActivate) {
                clearProviderDerivedCacheIfChanged(prefs, providerId, cleanBaseUrl)
                prefs[Keys.ACTIVE_AI_PROFILE_ID] = profile.id
                prefs[Keys.PROVIDER_ID] = profile.providerId
                prefs[Keys.BASE_URL] = profile.baseUrl
                prefs[Keys.MODEL] = profile.model
                prefs[Keys.API_KEY] = profile.apiKey
                prefs[Keys.DISABLE_THINKING] = profile.disableThinking
            }
        }
        return saved!!
    }

    suspend fun selectAiProfile(profileId: String): SavedAiProfile? {
        var chosen: SavedAiProfile? = null
        context.settingsDataStore.edit { prefs ->
            val profiles = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES])
            val found = profiles.firstOrNull { it.id == profileId } ?: return@edit
            chosen = found
            clearProviderDerivedCacheIfChanged(prefs, found.providerId, found.baseUrl)
            prefs[Keys.ACTIVE_AI_PROFILE_ID] = found.id
            prefs[Keys.PROVIDER_ID] = found.providerId
            prefs[Keys.BASE_URL] = found.baseUrl
            prefs[Keys.MODEL] = found.model
            prefs[Keys.API_KEY] = found.apiKey
            prefs[Keys.DISABLE_THINKING] = found.disableThinking
        }
        return chosen
    }

    /**
     * 删除指定 AI 方案并返回被删快照（供 1-Tap 撤销恢复）：
     * - 若删除的是当前激活方案且仍有剩余方案，自动无缝切到下一套并同步生效配置
     * - 若已删除最后一套方案，同步清空激活态与旧 API Key，彻底杜绝残留鬼影配置
     */
    suspend fun deleteAiProfile(profileId: String): SavedAiProfile? {
        var removed: SavedAiProfile? = null
        context.settingsDataStore.edit { prefs ->
            val existing = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES])
            removed = existing.firstOrNull { it.id == profileId } ?: return@edit
            val updated = existing.filterNot { it.id == profileId }
            prefs[Keys.SAVED_AI_PROFILES] = encodeAiProfiles(updated)
            val wasActive = prefs[Keys.ACTIVE_AI_PROFILE_ID] == profileId || prefs[Keys.ACTIVE_AI_PROFILE_ID].isNullOrBlank()
            if (wasActive) {
                val next = updated.firstOrNull()
                if (next != null) {
                    clearProviderDerivedCacheIfChanged(prefs, next.providerId, next.baseUrl)
                    prefs[Keys.ACTIVE_AI_PROFILE_ID] = next.id
                    prefs[Keys.PROVIDER_ID] = next.providerId
                    prefs[Keys.BASE_URL] = next.baseUrl
                    prefs[Keys.MODEL] = next.model
                    prefs[Keys.API_KEY] = next.apiKey
                    prefs[Keys.DISABLE_THINKING] = next.disableThinking
                } else {
                    prefs.remove(Keys.ACTIVE_AI_PROFILE_ID)
                    prefs.remove(Keys.API_KEY)
                    prefs.remove(Keys.LAST_KNOWN_BALANCE)
                    prefs.remove(Keys.DISCOVERED_MODELS)
                    prefs.remove(Keys.PENDING_NEW_MODELS)
                    prefs.remove(Keys.LAST_MODEL_PROBE_AT_MILLIS)
                }
            }
        }
        return removed
    }

    /** 从撤销快照恢复刚删除的 AI 方案并重新激活 */
    suspend fun restoreAiProfile(profile: SavedAiProfile) {
        context.settingsDataStore.edit { prefs ->
            val existing = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES]).toMutableList()
            val idx = existing.indexOfFirst { it.id == profile.id }
            if (idx >= 0) existing[idx] = profile else existing.add(profile)
            clearProviderDerivedCacheIfChanged(prefs, profile.providerId, profile.baseUrl)
            prefs[Keys.SAVED_AI_PROFILES] = encodeAiProfiles(existing.takeLast(12))
            prefs[Keys.ACTIVE_AI_PROFILE_ID] = profile.id
            prefs[Keys.PROVIDER_ID] = profile.providerId
            prefs[Keys.BASE_URL] = profile.baseUrl
            prefs[Keys.MODEL] = profile.model
            prefs[Keys.API_KEY] = profile.apiKey
            prefs[Keys.DISABLE_THINKING] = profile.disableThinking
        }
    }

    suspend fun getCurrentSettings(): SettingsState = settingsFlow.first()

    suspend fun updateApiConfig(baseUrl: String, model: String, apiKey: String) {
        context.settingsDataStore.edit { prefs ->
            val curProvider = prefs[Keys.PROVIDER_ID] ?: AiProviderPreset.ZHIPU.id
            clearProviderDerivedCacheIfChanged(prefs, curProvider, baseUrl)
            prefs.remove(Keys.ACTIVE_AI_PROFILE_ID)
            prefs[Keys.BASE_URL] = baseUrl.trim()
            prefs[Keys.MODEL] = model.trim()
            prefs[Keys.API_KEY] = apiKey.trim()
        }
    }

    suspend fun setDisableThinking(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DISABLE_THINKING] = enabled }
    }

    suspend fun setAllowThinkingForReorder(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.ALLOW_THINKING_FOR_REORDER] = enabled }
    }

    suspend fun setAutoFailoverEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_FAILOVER_ENABLED] = enabled }
    }

    /** 调整已保存 AI 方案的容灾顺位（delta = -1 靠前，+1 靠后） */
    suspend fun moveAiProfileOrder(profileId: String, delta: Int) {
        if (delta == 0) return
        context.settingsDataStore.edit { prefs ->
            val existing = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES]).toMutableList()
            val idx = existing.indexOfFirst { it.id == profileId }
            if (idx < 0) return@edit
            val targetIdx = (idx + delta).coerceIn(0, existing.lastIndex)
            if (targetIdx == idx) return@edit
            val item = existing.removeAt(idx)
            existing.add(targetIdx, item)
            prefs[Keys.SAVED_AI_PROFILES] = encodeAiProfiles(existing)
        }
    }

    /** 手动拖拽排序备用通道：只重排非主力（备用）槽位的相对顺序，主力在列表中的原位置保持不变，一次事务落盘 */
    suspend fun setAiBackupOrder(orderedBackupIds: List<String>) {
        if (orderedBackupIds.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val existing = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES])
            val activeId = prefs[Keys.ACTIVE_AI_PROFILE_ID]
            val backupMap = existing.filter { it.id != activeId }.associateBy { it.id }
            if (backupMap.size < 2) return@edit
            val orderedValid = orderedBackupIds.mapNotNull { backupMap[it] } +
                backupMap.values.filter { it.id !in orderedBackupIds }
            val reorderedIds = orderedValid.map { it.id }
            var cursor = 0
            val merged = existing.map { p ->
                if (p.id == activeId) p else orderedValid[cursor++]
            }
            if (merged.map { it.id } != existing.map { it.id } && reorderedIds.isNotEmpty()) {
                prefs[Keys.SAVED_AI_PROFILES] = encodeAiProfiles(merged)
            }
        }
    }

    /** 404 模型下线自动自愈后，同步将对应方案更新为新模型 ID，下次无需再撞 404 */
    suspend fun persistHealedModel(baseUrl: String, oldModel: String, newModel: String) {
        val cleanNew = newModel.trim()
        if (cleanNew.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val curBase = prefs[Keys.BASE_URL]?.trim().orEmpty()
            val curModel = prefs[Keys.MODEL]?.trim().orEmpty()
            if (curBase.equals(baseUrl.trim(), ignoreCase = true) && curModel.equals(oldModel.trim(), ignoreCase = true)) {
                prefs[Keys.MODEL] = cleanNew
            }
            val existing = decodeAiProfiles(prefs[Keys.SAVED_AI_PROFILES])
            var changed = false
            val updated = existing.map { p ->
                if (p.baseUrl.equals(baseUrl.trim(), ignoreCase = true) && p.model.equals(oldModel.trim(), ignoreCase = true)) {
                    changed = true
                    val oldAutoPrefix = "${AiProviderPreset.fromId(p.providerId).displayName.substringBefore(" /")} · "
                    val nextName = if (p.name.startsWith(oldAutoPrefix)) "$oldAutoPrefix$cleanNew" else p.name
                    p.copy(model = cleanNew, name = nextName)
                } else p
            }
            if (changed) {
                prefs[Keys.SAVED_AI_PROFILES] = encodeAiProfiles(updated)
            }
        }
    }

    suspend fun setAutoSaveAfterAi(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_SAVE_AFTER_AI] = enabled }
    }

    suspend fun updateTimezone(timezone: String) {
        val clean = timezone.trim()
        context.settingsDataStore.edit {
            it[Keys.TIMEZONE] = if (clean.isEmpty() || clean.equals(TimeUtils.SYSTEM_TIMEZONE, ignoreCase = true)) {
                TimeUtils.SYSTEM_TIMEZONE
            } else {
                clean
            }
        }
    }

    suspend fun updateNagIntervalMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[Keys.NAG_INTERVAL_MINUTES] = minutes.coerceIn(1, 720) }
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
        if (!isValidIsoDate(clean)) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_HOLIDAYS]?.split(",")
                ?.map { it.trim() }
                ?.filter { isValidIsoDate(it) }
                .orEmpty()
            val updated = (current + clean).distinct().sorted().takeLast(60)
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

    /** 保存底部常驻输入栏自定义外显按键有序列表（0..3 项，空列表表示全部收纳进「+」键） */
    suspend fun setPinnedCaptureTools(tools: List<CaptureBarTool>) {
        val cleaned = tools.distinct().take(3)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PINNED_CAPTURE_TOOLS] = if (cleaned.isEmpty()) {
                "__NONE__"
            } else {
                cleaned.joinToString(",") { it.id }
            }
        }
    }

    suspend fun setLeftSwipeWheelEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LEFT_SWIPE_WHEEL_ENABLED] = enabled
        }
    }

    suspend fun updateLeftSwipeWheelSlot(slotIndex: Int, action: TodayLeftSwipeAction) {
        if (slotIndex !in 0..2 || action == TodayLeftSwipeAction.DISABLED) return
        context.settingsDataStore.edit { prefs ->
            val current = decodeWheelSlots(prefs[Keys.LEFT_SWIPE_WHEEL_SLOTS]).toMutableList()
            current[slotIndex] = action
            prefs[Keys.LEFT_SWIPE_WHEEL_SLOTS] = current.joinToString(",") { it.id }
        }
    }

    suspend fun setTempFocus(taskId: Long, untilMillis: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TEMP_FOCUS_TASK_ID] = taskId
            prefs[Keys.TEMP_FOCUS_UNTIL_MILLIS] = untilMillis
        }
    }

    suspend fun clearTempFocus() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.TEMP_FOCUS_TASK_ID)
            prefs.remove(Keys.TEMP_FOCUS_UNTIL_MILLIS)
        }
    }

    /** 更新单个标签的自动标色开关与配色（支持 6 陶瓷快捷色或 256 色广色谱自定义色） */
    suspend fun updateTagColorConfig(
        tag: String,
        autoColor: Boolean,
        palette: TagCeramicPalette,
        customColorHex: Long? = null
    ) {
        val clean = TaskEntity.sanitizeSingleTag(tag)
        if (clean.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = decodeTagColorConfigs(prefs[Keys.TAG_COLOR_CONFIGS]).toMutableMap()
            current[clean] = TagColorConfig(
                autoColor = autoColor,
                palette = palette,
                customColorHex = customColorHex?.let { it or 0xFF000000L }
            )
            prefs[Keys.TAG_COLOR_CONFIGS] = encodeTagColorConfigs(current)
        }
    }

    /** 为指定标签从 256 色广谱中自动生成一枚与现有所有标签均不重复的新颜色 */
    suspend fun randomizeTagColor(tag: String) {
        val clean = TaskEntity.sanitizeSingleTag(tag)
        if (clean.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = decodeTagColorConfigs(prefs[Keys.TAG_COLOR_CONFIGS]).toMutableMap()
            val usedHexes = current.values.map { it.baseDarkHex }
            val nextHex = TagColorSpectrum.pickDistinctColorHex(usedHexes, seed = "$clean-${System.nanoTime()}")
            val prev = current[clean]
            current[clean] = TagColorConfig(
                autoColor = prev?.autoColor ?: true,
                palette = prev?.palette ?: TagCeramicPalette.CERAMIC_BLUE,
                customColorHex = nextHex
            )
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

    suspend fun saveBalanceSnapshot(balance: Double, currency: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_KNOWN_BALANCE] = balance
            prefs[Keys.LAST_KNOWN_BALANCE_CURRENCY] = currency.ifBlank { "CNY" }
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

    /** 将主 AI 解读生成的模型简介合并持久化到本地 DataStore（跨服务商共享，最多保留最近 120 条） */
    suspend fun saveModelInsights(newInsights: Map<String, AiModelInsight>) {
        if (newInsights.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val merged = LinkedHashMap<String, AiModelInsight>(
                decodeCachedModelInsights(prefs[Keys.CACHED_MODEL_INSIGHTS])
            )
            newInsights.forEach { (rawId, insight) ->
                val key = rawId.trim().lowercase(Locale.US)
                if (key.isNotEmpty() && insight.summary.isNotBlank()) {
                    // 先移除再放入，保证最新解读排在尾部不被裁剪
                    merged.remove(key)
                    merged[key] = insight.copy(isFallback = false)
                }
            }
            prefs[Keys.CACHED_MODEL_INSIGHTS] = encodeCachedModelInsights(merged)
        }
    }

    suspend fun updateTempFocusDefaultMinutes(minutes: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TEMP_FOCUS_DEFAULT_MINUTES] = minutes.coerceIn(5, 120)
        }
    }

    /** 新增用户自定义常用标签（同步从 256 色广谱自动分配绝不重复的独立配色） */
    suspend fun addCustomTag(rawTag: String) {
        val clean = TaskEntity.sanitizeSingleTag(rawTag)
        if (clean.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_TAGS]?.let { raw ->
                raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            } ?: SettingsState.DEFAULT_CUSTOM_TAGS
            val updated = (current + clean).distinct().take(20)
            prefs[Keys.CUSTOM_TAGS] = updated.joinToString(",")

            // 为新标签自动分配与所有已有标签色差最大的 256 色广谱颜色（不覆盖已有自定义色）
            val colorMap = decodeTagColorConfigs(prefs[Keys.TAG_COLOR_CONFIGS]).toMutableMap()
            if (clean !in colorMap) {
                val usedHexes = colorMap.values.map { it.baseDarkHex }
                val distinctHex = TagColorSpectrum.pickDistinctColorHex(usedHexes, seed = clean)
                colorMap[clean] = TagColorConfig(
                    autoColor = true,
                    palette = TagCeramicPalette.CERAMIC_BLUE,
                    customColorHex = distinctHex
                )
                prefs[Keys.TAG_COLOR_CONFIGS] = encodeTagColorConfigs(colorMap)
            }
        }
    }

    /** 删除用户自定义常用标签（同步清理孤立的配色条目） */
    suspend fun removeCustomTag(tag: String) {
        val target = TaskEntity.sanitizeSingleTag(tag)
        if (target.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_TAGS]?.let { raw ->
                raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            } ?: SettingsState.DEFAULT_CUSTOM_TAGS
            val updated = current.filterNot { it.equals(target, ignoreCase = true) }
            prefs[Keys.CUSTOM_TAGS] = updated.joinToString(",")

            val colorMap = decodeTagColorConfigs(prefs[Keys.TAG_COLOR_CONFIGS]).toMutableMap()
            if (colorMap.keys.removeAll { it.equals(target, ignoreCase = true) }) {
                prefs[Keys.TAG_COLOR_CONFIGS] = encodeTagColorConfigs(colorMap)
            }
        }
    }
}
