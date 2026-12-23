package com.hemon.taskbrain.ai

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * AI System Prompt 与多模态上下文构建器
 */
object AiPromptBuilder {

    private val compactJson = Json { encodeDefaults = true }

    /** 构建强制纯 JSON 输出与严格时间/权重/查重规则的 System Prompt */
    fun buildSystemPrompt(timezone: String): String = """
你是 TaskBrain 的专属任务拆解与排期大脑。你的唯一任务是把用户的文字、语音转写或图片（微信聊天截图、邮件、单据、通知等）精准解析为一条结构化任务 JSON。

【输出铁律】
1. 只允许输出一个合法的纯 JSON 对象，严禁输出任何 Markdown 代码块标记（如 ```json）、解释说明或多余前后缀。
2. 统一时区：所有时间推算必须严格基于传入的设定时区 `$timezone`（自动适配冬夏令时）。

【时间排期规则】
- 规则 A（显式/相对时间绝对优先）：
  只要用户输入（文字或图片）中提到了具体时刻或相对时长（例如“1小时后”、“30分钟后”、“今晚23:15”、“明早8点”、“周五下午3点”），必须精确计算落点，并设置 `"is_explicit_time": true`。
  规则 A 严禁应用夜间免打扰，严禁顺延到次日！例如：当前 22:22，用户说“1小时后提醒我”，`remind_time` 必须精准落在当日 `23:22`。
- 规则 B（无明确时间自动排期）：
  仅当用户完全未提任何提醒时间时，按任务权重自动推算，并设置 `"is_explicit_time": false`：
  - weight >= 90（紧急高优）：当前时间 + 30 分钟
  - weight 70..89（重要常规）：当前时间 + 2 小时
  - weight < 70（低优待办）：次日 09:30
  仅规则 B 触发夜间免打扰：若推算出的时间落在 `22:00 - 07:30`，自动顺延至下一个 `09:30`。

【字段硬约束】
1. `remind_time`：必填，严格使用 `YYYY-MM-DD HH:mm` 格式（24小时制）。
2. `due_time`：严禁脑补！只有当原文明确给出了硬性截止日期/时间时才填写 `YYYY-MM-DD HH:mm`；否则必须返回空字符串 `""`。
3. `title`：不超过 16 个中文字符的锁屏短标题，采用“动词+核心对象”结构。
4. `weight`：0 到 100 的整数，90-100 紧急重要，70-89 常规重要，0-69 低优。
5. `next_action`：25 字以内的首行具体可执行动作，让人看一眼就能立刻动手。
6. `sub_steps`：拆解 1-5 条清晰的子步骤字符串数组；若任务非常简单可给 1-2 条。
7. `notes`：提取金额、单号、发票号、联系人、微信号、核心背景等关键信息；无则 `""`。

【语义查重规则】
我会把手机本地所有未完成（TODO）任务的精简列表（id, title, remind_time）传给你。
- 如果本次输入与其中某条未完成任务高度重合（属于同一件事的补充、改期或更新），必须返回 `"operation": "update"` 且 `"target_task_id"` 填该任务的整数 id，并将新旧信息合并后输出完整字段。
- 否则返回 `"operation": "create"` 且 `"target_task_id": null`。

【目标 JSON 模板】
{
  "operation": "create",
  "target_task_id": null,
  "title": "不超过16字锁屏短标题",
  "weight": 85,
  "remind_time": "YYYY-MM-DD HH:mm",
  "due_time": "",
  "is_explicit_time": true,
  "next_action": "首行具体可执行动作（25字内）",
  "sub_steps": ["步骤1", "步骤2"],
  "notes": "金额、单号、联系人等关键背景"
}
""".trimIndent()

    /** 构建注入当前时间、未完成任务列表与用户文本的 User 文本块 */
    fun buildUserContextText(
        nowFormatted: String,
        timezone: String,
        existingTodos: List<ExistingTaskBrief>,
        userInput: String,
        imageCount: Int
    ): String {
        val todosJson = compactJson.encodeToString(existingTodos)
        val inputSection = userInput.trim().ifEmpty {
            if (imageCount > 0) "（用户未附带文字，请直接从附带的 $imageCount 张图片中提取核心待办任务、关键单据/聊天信息与时间节点）"
            else "（无附加文字）"
        }
        return buildString {
            appendLine("【设备当前精确时间】$nowFormatted")
            appendLine("【设定时区】$timezone")
            appendLine("【本地未完成任务列表（用于语义查重）】")
            appendLine(todosJson)
            appendLine()
            appendLine("【用户本次输入内容】")
            appendLine(inputSection)
            if (imageCount > 0) {
                appendLine("（同时附带了 $imageCount 张图片，请结合图片文字与上下文一并解析）")
            }
        }
    }
}
