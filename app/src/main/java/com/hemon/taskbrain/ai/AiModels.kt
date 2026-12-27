package com.hemon.taskbrain.ai

import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.TaskEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 传入给 AI 用于语义查重的精简 TODO 快照（短序号 T01..T60 寻址，禁止回传数据库主键）
 */
@Serializable
data class ExistingTaskBrief(
    val ref: String,
    val title: String,
    val weight: Int = 75,
    @SerialName("remind_time")
    val remindTime: String,
    @SerialName("due_time")
    val dueTime: String = ""
)

/**
 * 本地保存的短序号 -> 真实任务快照映射（用于 TOCTOU 二次校验）
 */
data class TodoSnapshotRef(
    val taskId: Long,
    val title: String,
    val updatedAtMillis: Long
)

/**
 * AI 解析输出的结构化任务草稿（兼容单条与批量，支持 1–5 离散分值与周期/标签）
 */
@Serializable
data class AiTaskDraft(
    val action: String = "create",
    val operation: String = "create",
    @SerialName("target_ref")
    val targetRef: String? = null,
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
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val recurrence: String = RecurrenceRule.NONE,
    @SerialName("is_top_priority")
    val isTopPriority: Boolean = false
) {
    /** 统一识别最终操作类型（update / create） */
    val normalizedAction: String
        get() = if (action.equals("update", ignoreCase = true) || operation.equals("update", ignoreCase = true)) {
            "update"
        } else {
            "create"
        }

    /** 1–5 离散优先级分值 */
    val priorityScore: Int
        get() = TaskEntity.weightToScore(weight)
}

/**
 * 批量预览勾选条目（绑定本地校验与冲突警告信息）
 */
data class BatchPreviewItem(
    val localKey: String,
    val draft: AiTaskDraft,
    val resolvedTargetId: Long? = null,
    val resolvedTargetTitle: String? = null,
    val selected: Boolean = true,
    val setAsTopPriority: Boolean = false,
    val warningBanner: String? = null
)

/**
 * 傻瓜救场模式 AI 梳理结果（Prompt A）
 */
@Serializable
data class AiRescueAdvice(
    @SerialName("empathy_line")
    val empathyLine: String = "",
    @SerialName("firefight_id")
    val firefightId: String? = null,
    @SerialName("deferrable_ids")
    val deferrableIds: List<String> = emptyList()
)

/**
 * 一键 AI 智能重排单条结果（按短序号 R01..R30 寻址，自动分配新权重与建议提醒时间）
 */
data class AiReorderItem(
    val ref: String,
    val weight: Int,
    val remindTime: String
)

/**
 * 一键 AI 智能重排响应
 */
data class AiReorderResult(
    val summary: String,
    val items: List<AiReorderItem>
)

/**
 * API 连通性测试结果
 */
data class ApiPingResult(
    val success: Boolean,
    val message: String
)
