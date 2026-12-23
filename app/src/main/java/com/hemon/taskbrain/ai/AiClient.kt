package com.hemon.taskbrain.ai

import com.hemon.taskbrain.data.settings.SettingsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * OpenAI 兼容多模态 AI 客户端
 * - 支持智谱 / 火山方舟豆包 / DeepSeek / 自定义 OpenAI 兼容接口
 * - 支持关闭思考模式（thinking: {type: "disabled"}），遇到 HTTP 400 自动剥离静默重试
 * - 自动清洗 Markdown 代码块与思考标签后反序列化 JSON
 */
class AiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * 调用多模态模型解析用户输入与图片，返回结构化任务草稿
     */
    suspend fun parseTask(
        settings: SettingsState,
        nowFormatted: String,
        existingTodos: List<ExistingTaskBrief>,
        userInput: String,
        imageDataUrls: List<String>
    ): Result<AiTaskDraft> = withContext(Dispatchers.IO) {
        runCatching {
            validateSettings(settings)

            val systemPrompt = AiPromptBuilder.buildSystemPrompt(settings.timezone)
            val userContextText = AiPromptBuilder.buildUserContextText(
                nowFormatted = nowFormatted,
                timezone = settings.timezone,
                existingTodos = existingTodos,
                userInput = userInput,
                imageCount = imageDataUrls.size
            )

            val rawContent = executeChatCompletion(
                settings = settings,
                systemPrompt = systemPrompt,
                userText = userContextText,
                imageDataUrls = imageDataUrls,
                maxTokens = 1024
            )

            val cleanedJson = extractCleanJsonObject(rawContent)
            val draft = json.decodeFromString<AiTaskDraft>(cleanedJson)
            if (draft.title.isBlank()) {
                throw IllegalStateException("AI 未能解析出有效任务标题，原始返回：$rawContent")
            }
            draft
        }
    }

    /**
     * 一键测试 API 连通性，真实发一条轻量请求并返回延迟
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
                maxTokens = 16
            )
            val latency = System.currentTimeMillis() - start
            ApiPingResult(
                success = true,
                latencyMs = latency,
                message = "连接成功 (${latency}ms) · 响应：${reply.trim().take(24)}"
            )
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            ApiPingResult(
                success = false,
                latencyMs = latency,
                message = "连接失败 (${latency}ms)：${e.message ?: e.javaClass.simpleName}"
            )
        }
    }

    private fun validateSettings(settings: SettingsState) {
        if (settings.baseUrl.isBlank()) {
            throw IllegalArgumentException("请先在设置页填写 Base URL")
        }
        if (settings.model.isBlank()) {
            throw IllegalArgumentException("请先在设置页填写模型名称")
        }
        if (settings.apiKey.isBlank()) {
            throw IllegalArgumentException("请先在设置页填写 API Key")
        }
    }

    private fun buildEndpointUrl(baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        return if (trimmed.endsWith("/chat/completions")) {
            trimmed
        } else {
            "$trimmed/chat/completions"
        }
    }

    /**
     * 执行 Chat Completions 请求；若开启关闭思考模式且服务端返回 HTTP 400，
     * 自动剥离 thinking 字段静默重试一次。
     */
    private fun executeChatCompletion(
        settings: SettingsState,
        systemPrompt: String,
        userText: String,
        imageDataUrls: List<String>,
        maxTokens: Int
    ): String {
        val endpoint = buildEndpointUrl(settings.baseUrl)
        val firstBody = buildRequestBody(
            model = settings.model.trim(),
            systemPrompt = systemPrompt,
            userText = userText,
            imageDataUrls = imageDataUrls,
            includeDisableThinking = settings.disableThinking,
            maxTokens = maxTokens
        )

        val firstResponse = postJson(endpoint, settings.apiKey.trim(), firstBody)
        if (firstResponse.code == 400 && settings.disableThinking) {
            // 服务端不识别 thinking 参数，剥离后静默重试一次
            val fallbackBody = buildRequestBody(
                model = settings.model.trim(),
                systemPrompt = systemPrompt,
                userText = userText,
                imageDataUrls = imageDataUrls,
                includeDisableThinking = false,
                maxTokens = maxTokens
            )
            val retryResponse = postJson(endpoint, settings.apiKey.trim(), fallbackBody)
            return parseAssistantContent(retryResponse)
        }

        return parseAssistantContent(firstResponse)
    }

    private fun buildRequestBody(
        model: String,
        systemPrompt: String,
        userText: String,
        imageDataUrls: List<String>,
        includeDisableThinking: Boolean,
        maxTokens: Int
    ): String {
        val payload = buildJsonObject {
            put("model", model)
            put("temperature", 0.1)
            put("max_tokens", maxTokens)
            if (includeDisableThinking) {
                put("thinking", buildJsonObject {
                    put("type", "disabled")
                })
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
                                    put("image_url", buildJsonObject {
                                        put("url", dataUrl)
                                    })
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

    private fun postJson(url: String, apiKey: String, jsonBody: String): HttpReply {
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            return HttpReply(response.code, bodyStr)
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
        if (choices.isEmpty()) {
            throw IllegalStateException("响应 choices 为空")
        }
        val message = choices[0].jsonObject["message"]?.jsonObject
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

    /**
     * 清洗模型输出：移除 <think> 标签、Markdown ```json 代码块，并提取最外层 JSON 对象
     */
    internal fun extractCleanJsonObject(raw: String): String {
        var text = raw.trim()
        // 剥离可能的 <think>...</think> 块
        text = text.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "").trim()
        // 剥离 Markdown 代码块围栏
        if (text.startsWith("```")) {
            text = text.removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .trim()
            if (text.endsWith("```")) {
                text = text.removeSuffix("```").trim()
            }
        }
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1)
        }
        throw IllegalStateException("AI 返回内容中未找到合法 JSON 对象：$raw")
    }
}
