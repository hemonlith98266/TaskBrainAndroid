package com.hemon.taskbrain.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 传入给 AI 用于语义查重的精简未完成任务摘要
 */
@Serializable
data class ExistingTaskBrief(
    val id: Long,
    val title: String,
    @SerialName("remind_time")
    val remindTime: String
)

/**
 * AI 解析输出的结构化任务草稿
 */
@Serializable
data class AiTaskDraft(
    val operation: String = "create",
    @SerialName("target_task_id")
    val targetTaskId: Long? = null,
    val title: String = "",
    val weight: Int = 75,
    @SerialName("remind_time")
    val remindTime: String = "",
    @SerialName("due_time")
    val dueTime: String = "",
    @SerialName("is_explicit_time")
    val isExplicitTime: Boolean = false,
    @SerialName("next_action")
    val nextAction: String = "",
    @SerialName("sub_steps")
    val subSteps: List<String> = emptyList(),
    val notes: String = ""
)

/**
 * API 连通性测试结果
 */
data class ApiPingResult(
    val success: Boolean,
    val latencyMs: Long,
    val message: String
)
