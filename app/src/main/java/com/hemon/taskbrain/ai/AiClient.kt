package com.hemon.taskbrain.ai

import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.SettingsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * OpenAI 兼容多模态 AI 客户端 (v2)
 * - 支持批量拆解（兼容 {"tasks":[...]} / 顶层数组 / 旧单对象，最多 8 条）
 * - 检测 finish_reason == "length" 拒绝半截截断 JSON
 * - 支持取消正在进行的请求（防连点）
 * - 支持救场梳理（Prompt A）与 30 秒微拆解（Prompt B）
 */
class AiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    // 日常 AI 解析/拆解/救场客户端：强制 45s 全链路 callTimeout，防止中转站或弱网慢包无限转圈
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()

    // 一键 AI 重排客户端（共享连接池，允许长思维链，硬上限 110s）
    private val reorderHttpClient = httpClient.newBuilder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(95, TimeUnit.SECONDS)
        .callTimeout(110, TimeUnit.SECONDS)
        .build()

    // 轻量探测客户端（连通性测试 / 余额 / 模型列表，硬上限 18s）
    private val quickHttpClient = httpClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .build()

    // 缓存已确认不支持 thinking 字段的 (endpoint|model)，避免重复 400/422 往返
    private val thinkingUnsupportedKeys = ConcurrentHashMap.newKeySet<String>()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val activeParseCall = AtomicReference<Call?>(null)

    /** 取消当前正在进行的解析请求 */
    fun cancelActiveParse() {
        activeParseCall.getAndSet(null)?.cancel()
    }

    /**
     * 调用多模态模型批量解析用户输入、文档正文与图片，返回 1..8 条结构化任务草稿
     */
    suspend fun parseTasksBatch(
        settings: SettingsState,
        nowFormatted: String,
        existingTodos: List<ExistingTaskBrief>,
        userInput: String,
        imageDataUrls: List<String>,
        documentTexts: List<Pair<String, String>> = emptyList()
    ): Result<List<AiTaskDraft>> = withContext(Dispatchers.IO) {
        runCatching {
            validateSettings(settings)

            val systemPrompt = AiPromptBuilder.buildSystemPrompt(
                timezone = settings.timezone,
                preferredTags = settings.customTags,
                quietHoursEnabled = settings.quietHoursForNag,
                quietStartLabel = settings.quietStartLabel,
                quietEndLabel = settings.quietEndLabel,
                weekendQuietStartLabel = settings.weekendQuietStartLabel,
                weekendQuietEndLabel = settings.weekendQuietEndLabel
            )
            val userContextText = AiPromptBuilder.buildUserContextText(
                nowFormatted = nowFormatted,
                timezone = settings.timezone,
                existingTodos = existingTodos,
                userInput = userInput,
                imageCount = imageDataUrls.size,
                documentTexts = documentTexts
            )

            val rawContent = try {
                executeChatCompletion(
                    settings = settings,
                    systemPrompt = systemPrompt,
                    userText = userContextText,
                    imageDataUrls = imageDataUrls,
                    maxTokens = 2048,
                    trackAsParseCall = true
                )
            } catch (_: LengthTruncatedException) {
                // 若开启了默认思考模式（如 deepseek-flash 默认 high effort）导致思考超长截断，自动切非思考并扩至 3072 重试一次
                executeChatCompletion(
                    settings = settings,
                    systemPrompt = systemPrompt,
                    userText = userContextText,
                    imageDataUrls = imageDataUrls,
                    maxTokens = 3072,
                    trackAsParseCall = true,
                    thinkingMode = ThinkingMode.DISABLED
                )
            }

            val cleaned = stripWrappers(rawContent)
            val element = json.parseToJsonElement(cleaned)
            val drafts: List<AiTaskDraft> = when {
                element is JsonObject && element["tasks"] is JsonArray -> {
                    element["tasks"]!!.jsonArray.map { item ->
                        json.decodeFromString<AiTaskDraft>(item.toString())
                    }
                }
                element is JsonArray -> {
                    element.map { item ->
                        json.decodeFromString<AiTaskDraft>(item.toString())
                    }
                }
                element is JsonObject -> {
                    listOf(json.decodeFromString<AiTaskDraft>(element.toString()))
                }
                else -> emptyList()
            }

            val valid = drafts
                .filter { it.title.isNotBlank() || it.normalizedAction == "update" }
                .take(8)
            if (valid.isEmpty()) {
                throw IllegalStateException("未识别到有效任务，请换一种说法或补充细节")
            }
            valid
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
    }

    /**
     * Prompt A：精疲力尽时的傻瓜救场梳理（1–2s 极速返回温情建议）
     */
    suspend fun analyzeRescue(
        settings: SettingsState,
        nowFormatted: String,
        todos: List<TaskEntity>
    ): Result<AiRescueAdvice> = withContext(Dispatchers.IO) {
        runCatching {
            validateSettings(settings)
            val raw = executeChatCompletion(
                settings = settings,
                systemPrompt = AiPromptBuilder.buildRescueSystemPrompt(),
                userText = AiPromptBuilder.buildRescueUserPrompt(nowFormatted, settings.timezone, todos),
                imageDataUrls = emptyList(),
                maxTokens = 320,
                trackAsParseCall = false
            )
            val cleaned = extractJsonObject(raw)
            json.decodeFromString<AiRescueAdvice>(cleaned)
        }
    }

    /**
     * Prompt B：30 秒极限微拆解（返回 2–3 个极小物理动作）
     */
    suspend fun breakDownMicroSteps(
        settings: SettingsState,
        taskTitle: String,
        currentStep: String
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            validateSettings(settings)
            val raw = executeChatCompletion(
                settings = settings,
                systemPrompt = AiPromptBuilder.buildMicroStepSystemPrompt(),
                userText = AiPromptBuilder.buildMicroStepUserPrompt(taskTitle, currentStep),
                imageDataUrls = emptyList(),
                maxTokens = 256,
                trackAsParseCall = false
            )
            val cleaned = extractJsonArray(raw)
            val arr = json.parseToJsonElement(cleaned).jsonArray
            val steps = arr.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
                .filter { it.isNotEmpty() }
                .take(3)
            if (steps.isEmpty()) throw IllegalStateException("AI 未返回可拆解微步骤")
            steps
        }
    }

    /** 详情页 AI 智能重排结果（仅含首行动作 / 子步骤 / 备注，绝不覆盖时间、权重、周期或标签） */
    data class ReplanDraftResult(
        val nextAction: String,
        val subSteps: List<String>,
        val notes: String
    )

    /**
     * Prompt C：详情页修改标题后的 AI 智能重排
     */
    suspend fun replanTaskContent(
        settings: SettingsState,
        oldTitle: String,
        newTitle: String,
        oldNextAction: String,
        oldNotes: String,
        completedSteps: List<String>,
        pendingSteps: List<String>
    ): Result<ReplanDraftResult> = withContext(Dispatchers.IO) {
        runCatching {
            validateSettings(settings)
            val raw = executeChatCompletion(
                settings = settings,
                systemPrompt = AiPromptBuilder.buildReplanSystemPrompt(),
                userText = AiPromptBuilder.buildReplanUserPrompt(
                    oldTitle = oldTitle,
                    newTitle = newTitle,
                    oldNextAction = oldNextAction,
                    oldNotes = oldNotes,
                    completedSteps = completedSteps,
                    pendingSteps = pendingSteps
                ),
                imageDataUrls = emptyList(),
                maxTokens = 512,
                trackAsParseCall = false
            )
            val cleaned = extractJsonObject(raw)
            val obj = json.parseToJsonElement(cleaned) as? JsonObject
                ?: throw IllegalStateException("AI 重排结果不是有效 JSON 对象")
            val nextAction = (obj["next_action"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val notes = (obj["notes"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val steps = (obj["sub_steps"] as? JsonArray)
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
                ?.filter { it.isNotEmpty() }
                ?.take(6)
                .orEmpty()
            ReplanDraftResult(
                nextAction = nextAction,
                subSteps = steps,
                notes = notes
            )
        }
    }

    /**
     * Prompt D：一键 AI 智能重排序（自动拉开权重梯度并错峰分配新提醒时间）
     */
    suspend fun smartReorderTasks(
        settings: SettingsState,
        nowMillis: Long,
        scopeLabel: String,
        quietHoursDesc: String,
        indexedTasks: List<Pair<String, TaskWithSubSteps>>
    ): Result<AiReorderResult> = withContext(Dispatchers.IO) {
        try {
            validateSettings(settings)
            val systemPrompt = AiPromptBuilder.buildSmartReorderSystemPrompt()
            val userText = AiPromptBuilder.buildSmartReorderUserPrompt(
                nowMillis = nowMillis,
                timezone = settings.timezone,
                scopeLabel = scopeLabel,
                quietHoursDesc = quietHoursDesc,
                indexedTasks = indexedTasks
            )
            val reorderThinkingMode = if (settings.allowThinkingForReorder) {
                ThinkingMode.ENABLED
            } else {
                ThinkingMode.DISABLED
            }
            val primaryMaxTokens = if (settings.allowThinkingForReorder) 8192 else 2560
            val raw = try {
                executeChatCompletion(
                    settings = settings,
                    systemPrompt = systemPrompt,
                    userText = userText,
                    imageDataUrls = emptyList(),
                    maxTokens = primaryMaxTokens,
                    trackAsParseCall = false,
                    thinkingMode = reorderThinkingMode,
                    client = reorderHttpClient
                )
            } catch (_: LengthTruncatedException) {
                // 深度思考思维链超长或中转站忽略关思考参数导致 length 截断时，自动降级关思考并放大预算重试一次
                val fallbackMaxTokens = if (settings.allowThinkingForReorder) 4096 else 8192
                try {
                    executeChatCompletion(
                        settings = settings,
                        systemPrompt = systemPrompt,
                        userText = userText,
                        imageDataUrls = emptyList(),
                        maxTokens = fallbackMaxTokens,
                        trackAsParseCall = false,
                        thinkingMode = ThinkingMode.DISABLED,
                        client = reorderHttpClient
                    )
                } catch (_: LengthTruncatedException) {
                    throw IllegalStateException("AI 思考或输出超出长度上限，可在设置→AI高级选项关闭「重排允许深度思考」后重试")
                }
            }
            val cleaned = extractJsonObject(raw)
            val obj = json.parseToJsonElement(cleaned) as? JsonObject
                ?: throw IllegalStateException("AI 重排返回不是有效 JSON 对象")
            val summary = (obj["summary"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty().take(36)
            val itemsArr = obj["items"] as? JsonArray
                ?: throw IllegalStateException("AI 重排结果缺少 items 列表")
            val parsedItems = itemsArr.mapNotNull { elem ->
                val itemObj = elem as? JsonObject ?: return@mapNotNull null
                val ref = (itemObj["ref"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                if (ref.isEmpty()) return@mapNotNull null
                val weightPrim = itemObj["weight"] as? JsonPrimitive
                val weight = weightPrim?.intOrNull
                    ?: weightPrim?.doubleOrNull?.toInt()
                    ?: return@mapNotNull null
                val remindTime = (itemObj["remind_time"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                AiReorderItem(
                    ref = ref,
                    weight = weight.coerceIn(1, 100),
                    remindTime = remindTime
                )
            }
            if (parsedItems.isEmpty()) {
                throw IllegalStateException("AI 未返回有效的重排条目")
            }
            Result.success(AiReorderResult(summary = summary, items = parsedItems))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }

    /**
     * 一键测试 API 连通性
     */
    suspend fun testConnection(settings: SettingsState): ApiPingResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            validateSettings(settings)
            val reply = executeChatCompletion(
                settings = settings,
                systemPrompt = "You are a connectivity probe.",
                userText = "Reply with OK only.",
                imageDataUrls = emptyList(),
                maxTokens = 16,
                trackAsParseCall = false,
                client = quickHttpClient
            )
            val latency = System.currentTimeMillis() - start
            ApiPingResult(
                success = true,
                message = "连接成功 (${latency}ms) · 响应：${reply.trim().take(24)}"
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val latency = System.currentTimeMillis() - start
            ApiPingResult(
                success = false,
                message = "连接失败 (${latency}ms)：${e.message ?: e.javaClass.simpleName}"
            )
        }
    }

    data class ApiBalanceResult(
        val supported: Boolean,
        val balance: Double? = null,
        val currency: String = "CNY",
        val message: String
    )

    /**
     * 查询服务商 API 账户余额：
     * - DeepSeek / 兼容 /user/balance 协议的服务商返回实时 total_balance 与 currency
     * - 不支持余额查询接口的服务商返回 supported = false 与友好提示
     */
    suspend fun fetchApiBalance(settings: SettingsState): ApiBalanceResult = withContext(Dispatchers.IO) {
        if (settings.apiKey.isBlank() || settings.baseUrl.isBlank()) {
            return@withContext ApiBalanceResult(supported = false, message = "请先填写 Base URL 与 API Key")
        }
        val base = settings.baseUrl.trim().trimEnd('/').removeSuffix("/chat/completions")
        val balanceUrl = when {
            base.contains("api.deepseek.com", ignoreCase = true) -> "https://api.deepseek.com/user/balance"
            else -> "$base/user/balance"
        }
        runCatching {
            val req = Request.Builder()
                .url(balanceUrl)
                .addHeader("Authorization", "Bearer ${settings.apiKey.trim()}")
                .get()
                .build()
            quickHttpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@runCatching ApiBalanceResult(
                        supported = false,
                        message = if (resp.code == 404 || resp.code == 405) {
                            "当前服务商暂未开放余额查询接口"
                        } else {
                            "余额查询失败 (HTTP ${resp.code})"
                        }
                    )
                }
                val root = json.parseToJsonElement(raw) as? JsonObject
                val infos = root?.get("balance_infos") as? JsonArray
                val infoObjects = infos?.mapNotNull { it as? JsonObject }.orEmpty()
                if (infoObjects.isNotEmpty()) {
                    // 优先取 CNY，其次取第一项
                    val chosen = infoObjects.firstOrNull {
                        (it["currency"] as? JsonPrimitive)?.contentOrNull.equals("CNY", ignoreCase = true)
                    } ?: infoObjects.first()
                    val currency = (chosen["currency"] as? JsonPrimitive)?.contentOrNull ?: "CNY"
                    val total = (chosen["total_balance"] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()
                    if (total != null) {
                        return@runCatching ApiBalanceResult(
                            supported = true,
                            balance = total,
                            currency = currency,
                            message = "当前余额 ${"%.2f".format(Locale.US, total)} $currency"
                        )
                    }
                }
                ApiBalanceResult(supported = false, message = "未解析到有效余额字段")
            }
        }.getOrElse { err ->
            if (err is CancellationException) throw err
            ApiBalanceResult(supported = false, message = "查询余额失败：${err.message ?: err.javaClass.simpleName}")
        }
    }

    /**
     * 探测官网 / 账号可用模型列表（OpenAI 兼容 GET /models）
     */
    suspend fun probeAvailableModels(settings: SettingsState): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            if (settings.baseUrl.isBlank()) throw IllegalArgumentException("请先填写 Base URL")
            val base = settings.baseUrl.trim().trimEnd('/').removeSuffix("/chat/completions")
            val modelsUrl = "$base/models"
            val reqBuilder = Request.Builder().url(modelsUrl).get()
            if (settings.apiKey.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer ${settings.apiKey.trim()}")
            }
            quickHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code}: ${raw.take(180).ifBlank { "无法拉取模型列表" }}")
                }
                val root = json.parseToJsonElement(raw) as? JsonObject
                    ?: throw IllegalStateException("模型列表响应格式异常")
                val dataArr = root["data"] as? JsonArray
                    ?: throw IllegalStateException("响应缺少 data 模型列表")
                dataArr.mapNotNull { item ->
                    ((item as? JsonObject)?.get("id") as? JsonPrimitive)?.contentOrNull?.trim()
                }.filter { it.isNotEmpty() }.distinct().sorted()
            }
        }
    }

    /**
     * 调用原生 / 兼容语音识别接口将本地 16kHz 16-bit PCM WAV 转文字：
     * - DeepSeek 官方直连 POST /v1/tools/asr（自动识别语种，仅传 file 字段）
     * - 智谱 BigModel 自动使用官方 glm-asr-2512；Groq / SiliconFlow / OpenAI 兼容接口走 /audio/transcriptions
     * - 若当前主模型无原生语音端点（如豆包），自动从已保存的多套 AI 配置中借用支持 ASR 的方案 Key
     */
    suspend fun transcribeAudio(
        settings: SettingsState,
        audioFile: File
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val (targetBaseUrl, targetApiKey, targetModel) = resolveTranscriptionConfig(settings)
            val endpoint = buildTranscriptionUrl(targetBaseUrl)
            val multipartBuilder = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
            if (targetModel.isNotBlank()) {
                multipartBuilder.addFormDataPart("model", targetModel)
            }
            val multipart = multipartBuilder
                .addFormDataPart(
                    "file",
                    audioFile.name,
                    audioFile.asRequestBody("audio/wav".toMediaType())
                )
                .build()

            val req = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer ${targetApiKey.trim()}")
                .post(multipart)
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val friendly = when (resp.code) {
                        413 -> "语音文件超过 8 MiB 上限，请缩短录音时长"
                        429 -> "语音识别请求过于频繁，请稍后重试"
                        503 -> "语音识别服务繁忙，请稍后重试"
                        504, 408 -> "语音识别超时，请重试"
                        else -> {
                            val snippet = raw.take(180).ifBlank { "语音转写失败" }
                            "HTTP ${resp.code}: $snippet"
                        }
                    }
                    throw IOException(friendly)
                }
                val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
                val text = (root?.get("text") as? JsonPrimitive)?.contentOrNull?.trim()
                    ?: raw.trim().takeIf { it.isNotEmpty() && !it.startsWith("{") }
                    ?: ""
                if (text.isBlank()) {
                    throw IllegalStateException("未听清语音内容，请靠近麦克风重试")
                }
                text
            }
        }
    }

    private fun resolveTranscriptionConfig(settings: SettingsState): Triple<String, String, String> {
        fun isDirectAsrCapable(providerId: String, baseUrl: String): Boolean {
            if (baseUrl.isBlank()) return false
            val low = baseUrl.lowercase(Locale.US)
            return providerId == "deepseek" ||
                low.contains("deepseek.com") ||
                providerId == "zhipu" ||
                low.contains("bigmodel.cn") ||
                low.contains("openai.com") ||
                low.contains("groq.com") ||
                low.contains("siliconflow") ||
                providerId == "custom"
        }

        fun pickModel(providerId: String, baseUrl: String): String {
            val low = baseUrl.lowercase(Locale.US)
            return when {
                // DeepSeek /v1/tools/asr 不接收 model 参数，仅传 multipart file 字段
                providerId == "deepseek" || low.contains("deepseek.com") -> ""
                low.contains("bigmodel.cn") -> "glm-asr-2512"
                low.contains("groq.com") -> "whisper-large-v3-turbo"
                low.contains("siliconflow") -> "FunAudioLLM/SenseVoiceSmall"
                else -> "whisper-1"
            }
        }

        if (settings.apiKey.isNotBlank() && isDirectAsrCapable(settings.providerId, settings.baseUrl)) {
            return Triple(settings.baseUrl, settings.apiKey, pickModel(settings.providerId, settings.baseUrl))
        }

        // 当前主模型不支持原生语音识别时，自动从已保存的多套 AI 配置中借用 DeepSeek / 智谱 / 兼容方案
        val fallback = settings.savedAiProfiles.firstOrNull {
            it.apiKey.isNotBlank() && isDirectAsrCapable(it.providerId, it.baseUrl)
        }
        if (fallback != null) {
            return Triple(fallback.baseUrl, fallback.apiKey, pickModel(fallback.providerId, fallback.baseUrl))
        }

        throw IllegalStateException("当前服务商不支持语音转写，请在设置→AI模型配置中保存一套 DeepSeek、智谱或支持 Whisper 的配置方案")
    }

    private fun buildTranscriptionUrl(baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        val low = trimmed.lowercase(Locale.US)
        if (low.contains("deepseek.com")) {
            if (low.endsWith("/tools/asr")) return trimmed
            val root = trimmed
                .removeSuffix("/chat/completions")
                .removeSuffix("/v1")
                .trimEnd('/')
            return "$root/v1/tools/asr"
        }
        return when {
            trimmed.endsWith("/tools/asr") -> trimmed
            trimmed.endsWith("/audio/transcriptions") -> trimmed
            trimmed.endsWith("/chat/completions") -> trimmed.removeSuffix("/chat/completions") + "/audio/transcriptions"
            else -> "$trimmed/audio/transcriptions"
        }
    }

    private fun validateSettings(settings: SettingsState) {
        if (settings.baseUrl.isBlank()) throw IllegalArgumentException("请先在设置页填写 Base URL")
        if (settings.model.isBlank()) throw IllegalArgumentException("请先在设置页填写模型名称")
        if (settings.apiKey.isBlank()) throw IllegalArgumentException("请先在设置页填写 API Key")
    }

    private fun buildEndpointUrl(baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        return if (trimmed.endsWith("/chat/completions")) trimmed else "$trimmed/chat/completions"
    }

    private class LengthTruncatedException(message: String) : IllegalStateException(message)

    private enum class ThinkingMode {
        DEFAULT,
        ENABLED,
        DISABLED
    }

    private fun supportsThinkingParam(endpoint: String, model: String): Boolean {
        val cacheKey = "$endpoint|$model"
        if (cacheKey in thinkingUnsupportedKeys) return false
        val lower = endpoint.lowercase(Locale.US)
        // 以下主流 OpenAI 兼容端点不采用 DeepSeek/智谱/火山风格的 thinking:{type} 扩展字段，避免盲发触发 400/422 甚至网关卡死
        // 注意：DeepSeek V4.1 (deepseek-flash / deepseek-v4-pro) 默认开启思考模式，必须保留 thinking:{type:"disabled"/"enabled"}
        val knownUnsupportedHosts = listOf(
            "hunyuan.cloud.tencent.com",
            "lkeap.cloud.tencent.com",
            "dashscope.aliyuncs.com",
            "api.moonshot.cn",
            "api.minimax.chat",
            "generativelanguage.googleapis.com",
            "api.openai.com",
            "api.groq.com",
            "openrouter.ai",
            "api.siliconflow.cn"
        )
        return knownUnsupportedHosts.none { lower.contains(it) }
    }

    private suspend fun executeChatCompletion(
        settings: SettingsState,
        systemPrompt: String,
        userText: String,
        imageDataUrls: List<String>,
        maxTokens: Int,
        trackAsParseCall: Boolean,
        thinkingMode: ThinkingMode = if (settings.disableThinking) ThinkingMode.DISABLED else ThinkingMode.DEFAULT,
        client: OkHttpClient = httpClient
    ): String {
        val endpoint = buildEndpointUrl(settings.baseUrl)
        val modelTrimmed = settings.model.trim()
        val effectiveThinkingMode = if (
            thinkingMode != ThinkingMode.DEFAULT && !supportsThinkingParam(endpoint, modelTrimmed)
        ) {
            ThinkingMode.DEFAULT
        } else {
            thinkingMode
        }
        val reasoningEffort = if (
            effectiveThinkingMode == ThinkingMode.ENABLED &&
            endpoint.contains("deepseek.com", ignoreCase = true)
        ) {
            "low"
        } else {
            null
        }
        val firstBody = buildRequestBody(
            model = modelTrimmed,
            systemPrompt = systemPrompt,
            userText = userText,
            imageDataUrls = imageDataUrls,
            thinkingMode = effectiveThinkingMode,
            maxTokens = maxTokens,
            reasoningEffort = reasoningEffort
        )

        val firstResponse = postJson(endpoint, settings.apiKey.trim(), firstBody, trackAsParseCall, client)
        if ((firstResponse.code == 400 || firstResponse.code == 422) && effectiveThinkingMode != ThinkingMode.DEFAULT) {
            thinkingUnsupportedKeys.add("$endpoint|$modelTrimmed")
            val fallbackTokens = if (effectiveThinkingMode == ThinkingMode.DISABLED) {
                maxOf(maxTokens, 3072)
            } else {
                maxTokens
            }
            val fallbackBody = buildRequestBody(
                model = modelTrimmed,
                systemPrompt = systemPrompt,
                userText = userText,
                imageDataUrls = imageDataUrls,
                thinkingMode = ThinkingMode.DEFAULT,
                maxTokens = fallbackTokens,
                reasoningEffort = null
            )
            val retryResponse = postJson(endpoint, settings.apiKey.trim(), fallbackBody, trackAsParseCall, client)
            return parseAssistantContent(retryResponse)
        }
        return parseAssistantContent(firstResponse)
    }

    private fun buildRequestBody(
        model: String,
        systemPrompt: String,
        userText: String,
        imageDataUrls: List<String>,
        thinkingMode: ThinkingMode,
        maxTokens: Int,
        reasoningEffort: String? = null
    ): String {
        val payload = buildJsonObject {
            put("model", model)
            put("temperature", 0.15)
            put("max_tokens", maxTokens)
            when (thinkingMode) {
                ThinkingMode.DISABLED -> put("thinking", buildJsonObject { put("type", "disabled") })
                ThinkingMode.ENABLED -> put("thinking", buildJsonObject { put("type", "enabled") })
                ThinkingMode.DEFAULT -> Unit
            }
            if (!reasoningEffort.isNullOrBlank()) {
                put("reasoning_effort", reasoningEffort)
            }
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    if (imageDataUrls.isEmpty()) {
                        put("content", userText)
                    } else {
                        put("content", buildJsonArray {
                            add(buildJsonObject {
                                put("type", "text")
                                put("text", userText)
                            })
                            imageDataUrls.forEach { dataUrl ->
                                add(buildJsonObject {
                                    put("type", "image_url")
                                    put("image_url", buildJsonObject { put("url", dataUrl) })
                                })
                            }
                        })
                    }
                })
            })
        }
        return payload.toString()
    }

    private data class HttpReply(val code: Int, val body: String)

    private suspend fun postJson(
        url: String,
        apiKey: String,
        jsonBody: String,
        trackAsParseCall: Boolean,
        client: OkHttpClient = httpClient
    ): HttpReply {
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody(jsonMediaType))
            .build()

        val call = client.newCall(request)
        if (trackAsParseCall) {
            activeParseCall.getAndSet(call)?.cancel()
        }
        return suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation {
                call.cancel()
                if (trackAsParseCall) {
                    activeParseCall.compareAndSet(call, null)
                }
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (trackAsParseCall) {
                        activeParseCall.compareAndSet(call, null)
                    }
                    if (cont.isActive) {
                        val mapped = if (!call.isCanceled() && (e is SocketTimeoutException || e is InterruptedIOException)) {
                            IOException("AI 响应超时，请检查网络或切换更快的模型", e)
                        } else {
                            e
                        }
                        cont.resumeWithException(mapped)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    try {
                        val reply = response.use { resp ->
                            HttpReply(resp.code, resp.body?.string().orEmpty())
                        }
                        if (cont.isActive) {
                            cont.resume(reply)
                        }
                    } catch (e: Throwable) {
                        if (cont.isActive) {
                            val mapped = if (!call.isCanceled() && (e is SocketTimeoutException || e is InterruptedIOException)) {
                                IOException("AI 读取响应超时，请稍后重试", e)
                            } else {
                                e
                            }
                            cont.resumeWithException(mapped)
                        }
                    } finally {
                        if (trackAsParseCall) {
                            activeParseCall.compareAndSet(call, null)
                        }
                    }
                }
            })
        }
    }

    private fun parseAssistantContent(reply: HttpReply): String {
        if (reply.code !in 200..299) {
            val detail = reply.body.take(280).ifBlank { "空响应体" }
            throw IOException("HTTP ${reply.code}: $detail")
        }
        val root = json.parseToJsonElement(reply.body).jsonObject
        val choices = root["choices"]?.jsonArray
            ?: throw IllegalStateException("响应缺少 choices 字段")
        if (choices.isEmpty()) throw IllegalStateException("响应 choices 为空")

        val firstChoice = choices[0].jsonObject
        val finishReason = firstChoice["finish_reason"]?.jsonPrimitive?.contentOrNull
        if (finishReason.equals("length", ignoreCase = true)) {
            throw LengthTruncatedException("AI 返回内容过长被截断，请减少一次输入的事项数量后重试")
        }

        val message = firstChoice["message"]?.jsonObject
            ?: throw IllegalStateException("响应缺少 message 字段")
        val contentElement = message["content"]
            ?: throw IllegalStateException("响应缺少 content 字段")

        return when (contentElement) {
            is JsonPrimitive -> contentElement.contentOrNull.orEmpty()
            is JsonArray -> contentElement.mapNotNull { item ->
                (item as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull
            }.joinToString("\n")
            else -> contentElement.toString()
        }
    }

    private fun stripThinkBlocks(raw: String): String {
        var text = raw.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "").trim()
        // 兼容部分推理代理漏输出开标签 <think>、仅返回 "...\n</think>\n{...}" 的情况
        val orphanEnd = text.indexOf("</think>", ignoreCase = true)
        if (orphanEnd >= 0) {
            text = text.substring(orphanEnd + "</think>".length).trim()
        }
        return text
    }

    private fun stripWrappers(raw: String): String {
        var text = stripThinkBlocks(raw)
        if (text.startsWith("```")) {
            text = text.removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .trim()
            if (text.endsWith("```")) text = text.removeSuffix("```").trim()
        }
        // 优先匹配最外层 JSON 对象（防止解释文本中出现 "[注]" 误判为数组）
        if (text.startsWith("[")) {
            return extractJsonArray(text)
        }
        val objStart = text.indexOf('{')
        val arrStart = text.indexOf('[')
        return when {
            objStart >= 0 -> extractJsonObject(text)
            arrStart >= 0 -> extractJsonArray(text)
            else -> throw IllegalStateException("AI 返回内容中未找到合法 JSON：$raw")
        }
    }

    private fun extractJsonObject(raw: String): String {
        val text = stripThinkBlocks(raw)
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start >= 0 && end > start) return text.substring(start, end + 1)
        throw IllegalStateException("未找到合法 JSON 对象：$raw")
    }

    private fun extractJsonArray(raw: String): String {
        val text = stripThinkBlocks(raw)
        val start = text.indexOf('[')
        val end = text.lastIndexOf(']')
        if (start >= 0 && end > start) return text.substring(start, end + 1)
        throw IllegalStateException("未找到合法 JSON 数组：$raw")
    }
}
