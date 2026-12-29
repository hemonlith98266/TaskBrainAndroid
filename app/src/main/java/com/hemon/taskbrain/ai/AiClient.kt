package com.hemon.taskbrain.ai

import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.AiModelInsight
import com.hemon.taskbrain.data.settings.AiModelTier
import com.hemon.taskbrain.data.settings.AiProviderPreset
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
import kotlinx.serialization.json.booleanOrNull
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
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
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

    // 有备用方案时的主通道快速熔断客户端（最多 20s 即无缝切备胎，绝不让用户干等 45s）
    private val failoverFastHttpClient = httpClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(17, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    // 轻量探测客户端（连通性测试 / 余额 / 模型列表，硬上限 18s）
    private val quickHttpClient = httpClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .build()

    // 缓存已确认不支持 thinking 字段的 (endpoint|model)，避免重复 400/422 往返
    private val thinkingUnsupportedKeys = ConcurrentHashMap.newKeySet<String>()

    data class HealedModelEvent(
        val baseUrl: String,
        val oldModel: String,
        val newModel: String
    )

    private val lastFailoverNotice = AtomicReference<String?>(null)
    private val lastHealedModel = AtomicReference<HealedModelEvent?>(null)

    fun consumeLastFailoverNotice(): String? = lastFailoverNotice.getAndSet(null)
    fun consumeLastHealedModel(): HealedModelEvent? = lastHealedModel.getAndSet(null)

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

    data class ModelConnectivityProbe(
        val ok: Boolean,
        val latencyMs: Long,
        val shortLabel: String,
        val detail: String,
        val isAccountFatal: Boolean = false
    )

    private fun formatLatencyShort(latencyMs: Long): String =
        if (latencyMs < 1000L) "${latencyMs}ms"
        else "%.1fs".format(Locale.US, latencyMs / 1000.0)

    /**
     * 轻量单模型真连通实测（专供「拉取模型列表」批量并发探测，带账号级熔断标识）
     */
    suspend fun probeModelConnectivity(
        providerId: String,
        baseUrl: String,
        apiKey: String,
        model: String,
        disableThinking: Boolean = true
    ): ModelConnectivityProbe = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val tempSettings = SettingsState(
            providerId = providerId,
            baseUrl = baseUrl.trim(),
            model = model.trim(),
            apiKey = apiKey.trim(),
            disableThinking = disableThinking
        )
        try {
            validateSettings(tempSettings)
            executeChatCompletion(
                settings = tempSettings,
                systemPrompt = "Reply OK only.",
                userText = "OK",
                imageDataUrls = emptyList(),
                maxTokens = 48,
                trackAsParseCall = false,
                client = quickHttpClient,
                allowFailover = false
            )
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            ModelConnectivityProbe(
                ok = true,
                latencyMs = latency,
                shortLabel = formatLatencyShort(latency),
                detail = "实测畅通 (${formatLatencyShort(latency)})"
            )
        } catch (_: LengthTruncatedException) {
            // 服务商已正常返回 HTTP 200 并生成内容（如默认带思考链的模型），连通性完全正常
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            ModelConnectivityProbe(
                ok = true,
                latencyMs = latency,
                shortLabel = formatLatencyShort(latency),
                detail = "实测畅通 (${formatLatencyShort(latency)})"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpStatusException) {
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            val low = e.rawBody.lowercase(Locale.US)
            val (shortLabel, fatal) = when {
                e.code == 401 && !low.contains("invalid_model") -> "Key无效" to true
                e.code == 402 || low.contains("30001") || low.contains("insufficient") || low.contains("余额不足") || low.contains("arrearage") ->
                    "余额不足" to true
                e.code == 409 || low.contains("provider_api_key_not_configured") || low.contains("magicubes") ->
                    "需魔力币" to false
                isModelDeprecatedError(e.code, e.rawBody) ->
                    "无节点" to false
                e.code == 429 || low.contains("1305") || low.contains("rate limit") ->
                    "限流" to false
                e.code in 500..599 ->
                    "服务异常" to false
                else ->
                    "报错${e.code}" to false
            }
            ModelConnectivityProbe(
                ok = false,
                latencyMs = latency,
                shortLabel = shortLabel,
                detail = formatFriendlyAiError(e.code, e.rawBody, providerId, apiKey),
                isAccountFatal = fatal
            )
        } catch (e: Exception) {
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            val (shortLabel, fatal) = when (e) {
                is SocketTimeoutException, is InterruptedIOException -> "超时" to false
                is UnknownHostException, is ConnectException -> "网络不通" to true
                else -> "不可用" to false
            }
            ModelConnectivityProbe(
                ok = false,
                latencyMs = latency,
                shortLabel = shortLabel,
                detail = formatFriendlyThrowable(e, providerId, apiKey),
                isAccountFatal = fatal
            )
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
                maxTokens = 64,
                trackAsParseCall = false,
                client = quickHttpClient,
                allowFailover = false
            )
            val latency = System.currentTimeMillis() - start
            val healed = consumeLastHealedModel()
            val healNote = if (healed != null) " · 原模型已下线，自动换用 ${healed.newModel}" else ""
            ApiPingResult(
                success = true,
                message = "连接成功 (${latency}ms)$healNote"
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val latency = System.currentTimeMillis() - start
            val friendly = when (e) {
                is HttpStatusException -> formatFriendlyAiError(e.code, e.rawBody, settings.providerId, settings.apiKey)
                else -> formatFriendlyThrowable(e, settings.providerId, settings.apiKey)
            }
            ApiPingResult(
                success = false,
                message = "连接失败 (${latency}ms)：$friendly"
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
     * 探测官网 / 账号可用模型列表（OpenAI 兼容 GET /models），并自动过滤非对话模型、按主力对话家族置顶排序
     */
    suspend fun probeAvailableModels(settings: SettingsState): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val rawModels = fetchRawModelsSync(settings.baseUrl, settings.apiKey)
            filterAndRankChatModels(rawModels)
        }
    }

    private fun fetchRawModelsSync(baseUrl: String, apiKey: String): List<String> {
        if (baseUrl.isBlank()) throw IllegalArgumentException("请先填写 Base URL")
        val base = baseUrl.trim().trimEnd('/').removeSuffix("/chat/completions")
        val modelsUrl = if (base.contains("api.siliconflow.cn", ignoreCase = true)) {
            "$base/models?type=text&sub_type=chat"
        } else {
            "$base/models"
        }
        val reqBuilder = Request.Builder().url(modelsUrl).get()
        if (apiKey.isNotBlank()) {
            reqBuilder.addHeader("Authorization", "Bearer ${apiKey.trim()}")
        }
        quickHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException(formatFriendlyAiError(resp.code, raw, "", apiKey))
            }
            val root = json.parseToJsonElement(raw) as? JsonObject
                ?: throw IllegalStateException("模型列表响应格式异常")
            val dataArr = root["data"] as? JsonArray
                ?: throw IllegalStateException("响应缺少 data 模型列表")
            return dataArr.mapNotNull { item ->
                ((item as? JsonObject)?.get("id") as? JsonPrimitive)?.contentOrNull?.trim()
            }.filter { it.isNotEmpty() }.distinct()
        }
    }

    /**
     * 当主 API 可用时，批量让主 AI 解读其他 API 拉取到的模型 ID（返回简短中文用途、好不好用及适用分层，供本地持久化缓存）
     */
    suspend fun describeModelsWithMainApi(
        settings: SettingsState,
        modelIds: List<String>,
        targetProviderName: String
    ): Result<Map<String, AiModelInsight>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanIds = modelIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(24)
            if (cleanIds.isEmpty()) return@runCatching emptyMap()
            val systemPrompt = """
                你是移动待办 App 的 AI 模型选型顾问。用户刚从「$targetProviderName」拉取了一批模型 ID。
                请用大白话中文为每个模型写出极简画像，帮助普通用户一眼判断「它是干嘛的、拿来拆中文待办好不好用」。
                要求：
                1. 只输出严格 JSON 对象，禁止任何多余解释或 Markdown 代码块：
                   {"models":[{"id":"原样返回模型ID","badge":"2-5字标签，如推荐·快稳/推荐·识图/备选/偏英文/代码专用/冷门","summary":"16-34字中文说明：它是什么+拿来拆中文待办好不好用","tier":"RECOMMENDED或STANDARD或SPECIALIZED","vision":false}]}
                2. 诚实客观：中文拆解强且快标 RECOMMENDED；一般/偏英文/偏慢标 STANDARD；纯代码/专用工具/完全不认识的冷门模型标 SPECIALIZED（不确定的模型可据前缀与参数规模如实说明，勿编造）。
            """.trimIndent()
            val userText = "请依次解读以下 ${cleanIds.size} 个模型：\n" + cleanIds.joinToString("\n") { "- $it" }
            val raw = executeChatCompletion(
                settings = settings,
                systemPrompt = systemPrompt,
                userText = userText,
                imageDataUrls = emptyList(),
                maxTokens = 1800,
                trackAsParseCall = false,
                thinkingMode = ThinkingMode.DISABLED,
                client = httpClient,
                allowFailover = true
            )
            val cleaned = stripWrappers(raw)
            val root = json.parseToJsonElement(cleaned).jsonObject
            val arr = root["models"]?.jsonArray ?: return@runCatching emptyMap()
            val result = LinkedHashMap<String, AiModelInsight>()
            for (elem in arr) {
                val obj = elem as? JsonObject ?: continue
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val summary = obj["summary"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (id.isEmpty() || summary.isEmpty()) continue
                val badge = obj["badge"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?.take(12)?.ifBlank { "AI 解读" } ?: "AI 解读"
                val tier = when (obj["tier"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase(Locale.US)) {
                    "RECOMMENDED" -> AiModelTier.RECOMMENDED
                    "SPECIALIZED" -> AiModelTier.SPECIALIZED
                    else -> AiModelTier.STANDARD
                }
                val vision = obj["vision"]?.jsonPrimitive?.booleanOrNull ?: false
                result[id.lowercase(Locale.US)] = AiModelInsight(
                    badge = badge,
                    summary = summary.take(48),
                    tier = tier,
                    supportsVision = vision,
                    isFallback = false
                )
            }
            result
        }
    }

    /** 过滤向量/路由/安全审核/OCR/翻译/语音/视频专用模型，并把适合中文待办拆解的主流对话模型排在前面（专治 NVIDIA / 聚合站杂乱模型列表） */
    private fun filterAndRankChatModels(models: List<String>): List<String> {
        val nonChatMarkers = listOf(
            "embed", "rerank", "guard", "nvclip", "clip", "gliner", "pii",
            "detector", "calibration", "translate", "whisper", "tts", "asr",
            "audio", "speech", "voice", "video", "diffusion", "flux", "dall-e",
            "moderation", "realtime", "starcoder", "codellama",
            "decider", "router", "reward", "judge", "ocr", "parse",
            "cosmos", "paligemma", "deplot", "kosmos", "retriever",
            "bge-", "e5-", "safety", "shield", "nemoguard",
            "image-edit", "z-image", "moss-image", "lora/", "captioner",
            "antangelmed", "gui-owl", "autoglm-phone", "xiyansql", "-mt-", "-0.3b"
        )
        val chatOnly = models.filter { id ->
            val low = id.lowercase(Locale.US)
            nonChatMarkers.none { low.contains(it) }
        }
        val pool = if (chatOnly.isNotEmpty()) chatOnly else models
        val preferredOrder = listOf(
            "qwen4-35b", "qwen3.8-flash", "qwen3.8-27b",
            "deepseek-flash", "deepseek-v3.2", "deepseek-v4.1-flash", "deepseek-v4", "deepseek-v3", "deepseek-chat", "deepseek",
            "glm-4.7-flash", "glm-4.6v-flashx", "glm-4.5-air", "glm-5.3-flash", "glm-4.7", "glm-5", "glm-4.6", "glm-4.5",
            "qwen3.6-35b", "qwen4", "qwen3", "qwen-flash", "qwen-turbo", "qwen-plus", "qwen",
            "ling-3.0-flash", "hy4.1-flash", "doubao-seed", "hunyuan-turbo", "hunyuan-lite",
            "kimi", "moonshot", "minimax",
            "gemini-2.5-flash", "gemini-2.5", "gpt-4o-mini", "gpt-4.1-mini", "gpt-4o", "claude-sonnet",
            "gemma-3", "llama-3.3", "nemotron-3.5-lightning"
        )
        val specializedDeprioritize = listOf("poolside", "laguna", "coder", "codestral", "devstral", "-code")
        return pool.sortedWith(
            compareBy<String> { id ->
                val low = id.lowercase(Locale.US)
                val proPenalty = if (low.startsWith("pro/")) 500 else 0
                val autoPenalty = if (low.endsWith(":auto")) 120 else 0
                when {
                    specializedDeprioritize.any { low.contains(it) } -> 2000 + proPenalty
                    else -> {
                        val rank = preferredOrder.indexOfFirst { low.contains(it) }
                        (if (rank >= 0) rank else 999) + proPenalty + autoPenalty
                    }
                }
            }.thenBy { it.lowercase(Locale.US) }
        )
    }

    /** 404/无节点模型下线自愈：在线拉取该端点最新 /models，优先匹配同家族前缀，其次选最推荐的在线对话模型 */
    private fun findBestReplacementModel(baseUrl: String, apiKey: String, oldModel: String): String? {
        val liveModels = runCatching { filterAndRankChatModels(fetchRawModelsSync(baseUrl, apiKey)) }
            .getOrNull()
            ?.filterNot { it.equals(oldModel.trim(), ignoreCase = true) }
            .orEmpty()
        if (liveModels.isEmpty()) return null
        if (baseUrl.contains("modelscope.cn", ignoreCase = true)) {
            val verifiedDirect = listOf(
                "Qwen/Qwen4-35B-A3B",
                "Qwen/Qwen3.8-Flash-Next",
                "Qwen/Qwen3.8-27B",
                "inclusionAI/Ling-3.0-flash:auto"
            )
            verifiedDirect.firstOrNull { candidate ->
                !candidate.equals(oldModel.trim(), ignoreCase = true) &&
                    liveModels.any { it.equals(candidate, ignoreCase = true) }
            }?.let { return it }
        }
        val oldLow = oldModel.trim().lowercase(Locale.US)
        val vendorPrefix = oldLow.substringBefore("/", missingDelimiterValue = "")
        if (vendorPrefix.isNotEmpty()) {
            liveModels.firstOrNull { it.lowercase(Locale.US).startsWith("$vendorPrefix/") }?.let { return it }
        }
        val familyToken = listOf("deepseek", "glm", "qwen", "doubao", "hunyuan", "kimi", "minimax", "gemma", "llama", "gemini", "gpt")
            .firstOrNull { oldLow.contains(it) }
        if (familyToken != null) {
            liveModels.firstOrNull { it.lowercase(Locale.US).contains(familyToken) }?.let { return it }
        }
        return liveModels.firstOrNull()
    }

    private data class AsrCandidate(
        val name: String,
        val providerId: String,
        val baseUrl: String,
        val apiKey: String,
        val model: String
    )

    /**
     * 调用原生 / 兼容语音识别接口将本地 16kHz 16-bit PCM WAV 转文字（支持多方案自动容灾）：
     * - DeepSeek 官方直连 POST /v1/tools/asr（自动识别语种，仅传 file 字段）
     * - 智谱 BigModel 自动使用官方 glm-asr-2512；Groq / SiliconFlow / OpenAI 兼容接口走 /audio/transcriptions
     * - 主语音通道崩溃/限流/超时时，自动顺延到已保存的下一套支持语音的备用方案完成转写
     */
    suspend fun transcribeAudio(
        settings: SettingsState,
        audioFile: File
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = resolveTranscriptionCandidates(settings)
            val useFastPrimary = settings.autoFailoverEnabled && candidates.size > 1
            var lastError: Throwable? = null

            for ((idx, cand) in candidates.withIndex()) {
                val activeClient = if (idx == 0 && useFastPrimary) failoverFastHttpClient else httpClient
                try {
                    val endpoint = buildTranscriptionUrl(cand.baseUrl)
                    val multipartBuilder = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                    if (cand.model.isNotBlank()) {
                        multipartBuilder.addFormDataPart("model", cand.model)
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
                        .header("Authorization", "Bearer ${cand.apiKey.trim()}")
                        .post(multipart)
                        .build()

                    val text = activeClient.newCall(req).execute().use { resp ->
                        val raw = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            throw HttpStatusException(resp.code, raw)
                        }
                        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
                        val parsed = (root?.get("text") as? JsonPrimitive)?.contentOrNull?.trim()
                            ?: raw.trim().takeIf { it.isNotEmpty() && !it.startsWith("{") }
                            ?: ""
                        if (parsed.isBlank()) {
                            throw IllegalStateException("未听清语音内容，请靠近麦克风重试")
                        }
                        parsed
                    }
                    if (idx > 0) {
                        lastFailoverNotice.set("主语音通道繁忙，已自动由「${cand.name}」完成转写")
                    }
                    return@runCatching text
                } catch (e: CancellationException) {
                    throw e
                } catch (e: HttpStatusException) {
                    lastError = e
                    val hasNext = idx < candidates.lastIndex && settings.autoFailoverEnabled
                    if (hasNext && (e.code in setOf(401, 402, 404, 408, 429, 500, 502, 503, 504) || isContentFilteredError(e.code, e.rawBody))) {
                        continue
                    }
                    val friendly = when (e.code) {
                        413 -> "语音文件超过 8 MiB 上限，请缩短录音时长"
                        429 -> "语音识别请求过于频繁，请稍后重试"
                        503 -> "语音识别服务繁忙，请稍后重试"
                        504, 408 -> "语音识别超时，请重试"
                        else -> formatFriendlyAiError(e.code, e.rawBody, cand.providerId, cand.apiKey)
                    }
                    throw IOException(friendly, e)
                } catch (e: IOException) {
                    lastError = e
                    val hasNext = idx < candidates.lastIndex && settings.autoFailoverEnabled
                    if (hasNext) continue
                    throw IOException(formatFriendlyThrowable(e, cand.providerId, cand.apiKey), e)
                }
            }
            throw lastError ?: IllegalStateException("语音转写失败，请检查 AI 配置")
        }
    }

    private fun resolveTranscriptionCandidates(settings: SettingsState): List<AsrCandidate> {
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

        val list = mutableListOf<AsrCandidate>()
        val seen = HashSet<String>()
        fun addIfCapable(name: String, providerId: String, baseUrl: String, apiKey: String) {
            if (apiKey.isBlank() || !isDirectAsrCapable(providerId, baseUrl)) return
            val sig = "${baseUrl.trim().lowercase(Locale.US)}|${apiKey.trim()}"
            if (seen.add(sig)) {
                list.add(AsrCandidate(name, providerId, baseUrl.trim(), apiKey.trim(), pickModel(providerId, baseUrl)))
            }
        }

        val activeName = settings.savedAiProfiles.firstOrNull { it.id == settings.activeAiProfileId }?.name
            ?: AiProviderPreset.fromId(settings.providerId).displayName
        addIfCapable(activeName, settings.providerId, settings.baseUrl, settings.apiKey)
        settings.savedAiProfiles.forEach { p ->
            addIfCapable(p.name, p.providerId, p.baseUrl, p.apiKey)
        }
        if (list.isEmpty()) {
            throw IllegalStateException("当前服务商不支持语音转写，请在「AI 模型配置」中保存一套 DeepSeek、智谱或支持 Whisper 的备用方案")
        }
        return list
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

    private class ContentFilteredException(message: String) : IOException(message)

    private class HttpStatusException(val code: Int, val rawBody: String) : IOException(
        "HTTP $code: ${rawBody.take(220).ifBlank { "空响应体" }}"
    )

    private data class ChatCandidate(
        val name: String,
        val providerId: String,
        val baseUrl: String,
        val model: String,
        val apiKey: String,
        val disableThinking: Boolean
    )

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
            "integrate.api.nvidia.com",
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

    private fun isModelDeprecatedError(code: Int, rawBody: String): Boolean {
        if (code == 404) return true
        val low = rawBody.lowercase(Locale.US)
        return (code == 400 || code == 401) && (
            low.contains("model_not_found") ||
                low.contains("model not found") ||
                low.contains("invalid_model") ||
                low.contains("has no provider supported") ||
                low.contains("does not exist") ||
                low.contains("deprecated") ||
                low.contains("unknown model") ||
                low.contains("模型不存在")
            )
    }

    private fun isContentFilteredError(code: Int, rawBody: String): Boolean {
        if (code == 451) return true
        if (code !in setOf(400, 403, 422)) return false
        val low = rawBody.lowercase(Locale.US)
        return low.contains("content exists risk") ||
            low.contains("content_exists_risk") ||
            low.contains("content_filter") ||
            low.contains("content_policy") ||
            low.contains("content_management_policy") ||
            low.contains("safety_check") ||
            low.contains("datainspectionfailed") ||
            low.contains("inappropriate content") ||
            low.contains("sensitive") ||
            low.contains("moderation") ||
            low.contains("\"1301\"") ||
            low.contains(":1301") ||
            low.contains(" 1301") ||
            low.contains("内容安全") ||
            low.contains("内容审核") ||
            low.contains("敏感内容") ||
            low.contains("不安全或敏感") ||
            low.contains("存在风险")
    }

    private fun isFailoverEligible(code: Int, rawBody: String, hasImages: Boolean): Boolean {
        if (code in setOf(402, 404, 408, 409, 429, 500, 502, 503, 504)) return true
        if (isContentFilteredError(code, rawBody)) return true
        val low = rawBody.lowercase(Locale.US)
        if (
            low.contains("insufficient") ||
            low.contains("balance") ||
            low.contains("quota") ||
            low.contains("余额不足") ||
            low.contains("30001") ||
            low.contains("1305") ||
            low.contains("has no provider supported") ||
            low.contains("provider_api_key_not_configured") ||
            low.contains("magicubes")
        ) {
            return true
        }
        if (hasImages && code == 400 && (low.contains("image") || low.contains("vision") || low.contains("multimodal") || low.contains("图片"))) {
            return true
        }
        return false
    }

    /** 把晦涩英文 HTTP 报错翻译成小白一眼看懂的中文原因与修复建议 */
    private fun formatFriendlyAiError(code: Int, rawBody: String, providerId: String, apiKey: String): String {
        val low = rawBody.lowercase(Locale.US)
        return when {
            code == 401 && !low.contains("invalid_model") -> {
                if ((providerId == "zhipu" || low.contains("令牌")) && !apiKey.contains('.')) {
                    "智谱 API Key 不完整（缺少中间小数点后的密钥部分），请点控制台复制图标重填"
                } else {
                    "API Key 无效或已过期，请检查是否复制完整"
                }
            }
            code == 402 || low.contains("insufficient") || low.contains("余额不足") || low.contains("arrearage") || low.contains("30001") ->
                "当前 API 账户余额不足或该 Key 限额已用尽，请充值/调整限额或添加免费备用方案"
            code == 409 || low.contains("provider_api_key_not_configured") || low.contains("magicubes") ->
                "魔搭社区魔力币不足或该模型未开放免费路由，请换选 Qwen/Qwen4-35B-A3B 等千问直连模型"
            low.contains("has no provider supported") ->
                "该模型在平台暂无可用推理节点，请到「AI 模型中心」改选 Qwen/Qwen4-35B-A3B 等推荐模型"
            isModelDeprecatedError(code, rawBody) ->
                "当前模型已下线或无访问权限，请到「AI 模型中心」点「拉取」改选最新模型"
            isContentFilteredError(code, rawBody) ->
                "触发了服务商内容安全审核（部分平台已默认开启内容风控），可换个表述、检查截图文字，或在「AI 模型配置」添加备用方案自动兜底"
            code == 429 || low.contains("1305") || low.contains("rate limit") ->
                "当前模型访问拥堵或触发并发限流，建议改用低价付费档或添加备用方案"
            code in 500..599 ->
                "服务商官方接口临时崩溃 (HTTP $code)，建议在「AI 模型配置」多存 1 套备用方案自动兜底"
            code == 400 && (low.contains("image") || low.contains("vision") || low.contains("multimodal")) ->
                "当前模型不支持识图，建议添加智谱 glm-4.6v-flashx / 通义千问等视觉方案作备用"
            else -> "请求失败 (HTTP $code)：${rawBody.take(140).ifBlank { "空响应" }}"
        }
    }

    private fun formatFriendlyThrowable(e: Throwable, providerId: String, apiKey: String): String {
        return when (e) {
            is HttpStatusException -> formatFriendlyAiError(e.code, e.rawBody, providerId, apiKey)
            is ContentFilteredException ->
                "触发了服务商内容安全审核（部分平台已默认开启内容风控），可换个表述、检查截图文字，或在「AI 模型配置」添加备用方案自动兜底"
            is UnknownHostException -> "无法解析 API 服务器域名，请检查网络连接或 Base URL"
            is ConnectException -> "无法连接该 API 服务器，请检查网络或代理设置"
            is SocketTimeoutException, is InterruptedIOException ->
                "AI 响应超时，请检查网络、切换更快模型或添加国内备用方案"
            else -> e.message ?: e.javaClass.simpleName
        }
    }

    private fun buildChatCandidates(settings: SettingsState, allowFailover: Boolean): List<ChatCandidate> {
        val list = mutableListOf<ChatCandidate>()
        val seen = HashSet<String>()
        fun addIfValid(name: String, providerId: String, baseUrl: String, model: String, apiKey: String, disableThinking: Boolean) {
            val cleanBase = baseUrl.trim()
            val cleanModel = model.trim()
            val cleanKey = apiKey.trim()
            if (cleanBase.isBlank() || cleanModel.isBlank() || cleanKey.isBlank()) return
            val sig = "${cleanBase.lowercase(Locale.US)}|${cleanModel.lowercase(Locale.US)}|$cleanKey"
            if (seen.add(sig)) {
                list.add(ChatCandidate(name, providerId, cleanBase, cleanModel, cleanKey, disableThinking))
            }
        }

        val activeName = settings.savedAiProfiles.firstOrNull { it.id == settings.activeAiProfileId }?.name
            ?: AiProviderPreset.fromId(settings.providerId).displayName
        addIfValid(activeName, settings.providerId, settings.baseUrl, settings.model, settings.apiKey, settings.disableThinking)

        if (allowFailover && settings.autoFailoverEnabled) {
            settings.savedAiProfiles.forEach { p ->
                addIfValid(p.name, p.providerId, p.baseUrl, p.model, p.apiKey, p.disableThinking)
            }
        }
        return list
    }

    private suspend fun executeChatCompletion(
        settings: SettingsState,
        systemPrompt: String,
        userText: String,
        imageDataUrls: List<String>,
        maxTokens: Int,
        trackAsParseCall: Boolean,
        thinkingMode: ThinkingMode = if (settings.disableThinking) ThinkingMode.DISABLED else ThinkingMode.DEFAULT,
        client: OkHttpClient = httpClient,
        allowFailover: Boolean = true
    ): String {
        val candidates = buildChatCandidates(settings, allowFailover)
        if (candidates.isEmpty()) {
            validateSettings(settings)
        }
        val useFastPrimary = allowFailover && candidates.size > 1 && client === httpClient
        var primaryFailure: Throwable? = null

        for ((idx, cand) in candidates.withIndex()) {
            val candThinkingMode = if (idx == 0) {
                thinkingMode
            } else {
                if (cand.disableThinking) ThinkingMode.DISABLED else ThinkingMode.DEFAULT
            }
            val activeClient = if (idx == 0 && useFastPrimary) failoverFastHttpClient else client
            val hasNext = idx < candidates.lastIndex

            try {
                val content = executeSingleCandidate(
                    candidate = cand,
                    systemPrompt = systemPrompt,
                    userText = userText,
                    imageDataUrls = imageDataUrls,
                    maxTokens = maxTokens,
                    trackAsParseCall = trackAsParseCall,
                    thinkingMode = candThinkingMode,
                    client = activeClient
                )
                if (idx > 0) {
                    val pf = primaryFailure
                    val primaryFiltered = pf is ContentFilteredException ||
                        (pf is HttpStatusException && isContentFilteredError(pf.code, pf.rawBody))
                    lastFailoverNotice.set(
                        if (primaryFiltered) "主通道触发内容审核，已自动由备用「${cand.name}」兜底完成"
                        else "主通道异常，已自动由备用「${cand.name}」兜底完成"
                    )
                }
                return content
            } catch (e: CancellationException) {
                throw e
            } catch (e: LengthTruncatedException) {
                // 截断交由上层做关思考重试，不做跨通道盲切
                throw e
            } catch (e: HttpStatusException) {
                // 专治 NVIDIA 等厂商频繁更名下线：遇到 404/模型不存在时自动拉取 /models 换新模型原地自愈一次
                if (isModelDeprecatedError(e.code, e.rawBody)) {
                    val replacement = findBestReplacementModel(cand.baseUrl, cand.apiKey, cand.model)
                    if (replacement != null) {
                        val healedCand = cand.copy(model = replacement)
                        try {
                            val healedContent = executeSingleCandidate(
                                candidate = healedCand,
                                systemPrompt = systemPrompt,
                                userText = userText,
                                imageDataUrls = imageDataUrls,
                                maxTokens = maxTokens,
                                trackAsParseCall = trackAsParseCall,
                                thinkingMode = candThinkingMode,
                                client = activeClient
                            )
                            lastHealedModel.set(HealedModelEvent(cand.baseUrl, cand.model, replacement))
                            lastFailoverNotice.set(
                                if (idx == 0) "原模型已下线，已自动切至最新可用模型：$replacement"
                                else "主通道异常，已由备用「${cand.name}」自动换用 $replacement 完成"
                            )
                            return healedContent
                        } catch (healErr: CancellationException) {
                            throw healErr
                        } catch (_: Throwable) {
                            // 自愈重试仍失败，继续按容灾策略切下一个备用方案
                        }
                    }
                }
                if (primaryFailure == null) primaryFailure = e
                if (hasNext && isFailoverEligible(e.code, e.rawBody, imageDataUrls.isNotEmpty())) {
                    continue
                }
                if (!allowFailover) throw e
                val suffix = if (idx > 0) "（已尝试 ${idx + 1} 套方案均失败）" else ""
                throw IOException(formatFriendlyAiError(e.code, e.rawBody, cand.providerId, cand.apiKey) + suffix, e)
            } catch (e: IOException) {
                if (primaryFailure == null) primaryFailure = e
                if (hasNext) continue
                if (!allowFailover) throw e
                val primaryErr = primaryFailure ?: e
                val primaryCand = candidates.first()
                val suffix = if (idx > 0) "（主通道及 ${idx} 套备用方案均不可用）" else ""
                throw IOException(formatFriendlyThrowable(primaryErr, primaryCand.providerId, primaryCand.apiKey) + suffix, e)
            }
        }
        val firstCand = candidates.first()
        throw IOException(formatFriendlyThrowable(primaryFailure ?: IOException("未知错误"), firstCand.providerId, firstCand.apiKey))
    }

    private suspend fun executeSingleCandidate(
        candidate: ChatCandidate,
        systemPrompt: String,
        userText: String,
        imageDataUrls: List<String>,
        maxTokens: Int,
        trackAsParseCall: Boolean,
        thinkingMode: ThinkingMode,
        client: OkHttpClient
    ): String {
        val endpoint = buildEndpointUrl(candidate.baseUrl)
        val modelTrimmed = candidate.model.trim()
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

        val firstResponse = postJson(endpoint, candidate.apiKey.trim(), firstBody, trackAsParseCall, client)
        if (
            (firstResponse.code == 400 || firstResponse.code == 422) &&
            effectiveThinkingMode != ThinkingMode.DEFAULT &&
            !isModelDeprecatedError(firstResponse.code, firstResponse.body) &&
            !isContentFilteredError(firstResponse.code, firstResponse.body)
        ) {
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
            val retryResponse = postJson(endpoint, candidate.apiKey.trim(), fallbackBody, trackAsParseCall, client)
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
            throw HttpStatusException(reply.code, reply.body)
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
        if (
            finishReason.equals("content_filter", ignoreCase = true) ||
            finishReason.equals("sensitive", ignoreCase = true) ||
            finishReason.equals("safety", ignoreCase = true)
        ) {
            throw ContentFilteredException("触发服务商内容安全审核（finish_reason=$finishReason）")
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
