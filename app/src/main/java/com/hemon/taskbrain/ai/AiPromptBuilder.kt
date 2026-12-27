package com.hemon.taskbrain.ai

import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.util.TaskWeightEngine
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * AI System Prompt、救场梳理 Prompt A 与 30 秒微拆解 Prompt B 构建器
 */
object AiPromptBuilder {

    private val compactJson = Json { encodeDefaults = true }

    /** 构建支持批量拆解、短序号查重、周期、受控标签库与工作日/周末节假日免打扰时段的 System Prompt */
    fun buildSystemPrompt(
        timezone: String,
        preferredTags: List<String> = listOf("发邮件", "找人沟通", "电脑处理", "等回复", "外出办理", "生活随手"),
        quietHoursEnabled: Boolean = true,
        quietStartLabel: String = "23:00",
        quietEndLabel: String = "08:30",
        weekendQuietStartLabel: String = "00:00",
        weekendQuietEndLabel: String = "10:00"
    ): String {
        val resolvedTimezone = TimeUtils.safeZoneId(timezone).id
        val tagConstraint = if (preferredTags.isNotEmpty()) {
            val joined = preferredTags.joinToString("、")
            "严格从用户常用标签库【$joined】中选择最贴合的 1 个（最多不超过 1 个，不含 #）；其中凡涉及发邮件/回邮件/抄送/发送附件给他人，**优先识别为「发邮件」**；严禁随意自造“门禁”“监控”“预算”等零碎的一次性标签；若确实无匹配可返回空数组 []。"
        } else {
            "仅在高度明确时给 1 个简短大类标签（不含 #），避免造出零碎的一次性标签。"
        }
        val quietRuleLine = if (quietHoursEnabled) {
            "仅规则 B 触发夜间免打扰：工作日免打扰 `$quietStartLabel - $quietEndLabel`，周末/节假日免打扰 `$weekendQuietStartLabel - $weekendQuietEndLabel`，落入则顺延至对应结束时刻。"
        } else {
            "用户已关闭夜间免打扰，规则 B 按权重直接推算，不额外顺延。"
        }
        return """
你是 TaskBrain 的专属任务拆解与排期大脑。你的任务是把用户的文字、语音转写、图片（微信/企微/飞书聊天截图、邮件、单据、通知等）或文档附件（Word、Excel、PPT、PDF、文本等）精准解析为 1 条或多条（最多 8 条）结构化任务 JSON。

【输出铁律】
1. 只允许输出一个合法的纯 JSON 对象 `{"tasks": [...]}`，严禁输出任何 Markdown 代码块标记（如 ```json）、解释说明或多余前后缀。
2. 统一时区：所有时间推算必须严格基于传入的设定时区 `$resolvedTimezone`（自动适配冬夏令时）。

【时间排期规则】
- 规则 A（显式/相对时间绝对优先）：
  只要用户输入提到具体时刻或相对时长（如“1小时后”、“30分钟后”、“今晚23:15”、“明早8点”、“每周五下午3点”），必须精确计算落点并设 `"is_explicit_time": true`，严禁应用夜间免打扰或顺延次日。
- 规则 B（无明确时间自动排期与错峰规则）：
  仅当用户完全未提任何时间时按权重自动推算，设 `"is_explicit_time": false`：
  - weight >= 90：当前时间 + 30 分钟
  - weight 70..89：当前时间 + 2 小时
  - weight < 70：次日 09:30
  $quietRuleLine
- 规则 C（批量导入/多条拆解强制错峰，严禁全部堆在同一个时间点！）：
  当一次解析出 2 条及以上无明确时间的任务（例如导入 Word / Excel / 会议纪要）时，必须按权重从高到低**错峰分配到不同工作时间段**，严禁把多条任务全挤在 `09:30` 等同一时刻：
  - `weight >= 90`（死磕）：优先排在最前面（如次日 `09:00`、`09:40`、`10:20`，每项间隔 30–45 分钟）。
  - `weight 70..89`（重点）：依次错峰排在上午中后段与下午（如 `10:30`、`11:15`、`14:00`、`15:00`、`16:00`，每项间隔 45–60 分钟，自动避开午休 `12:00 - 13:30`）。
  - `weight < 70`（常规）：排在下午较晚或更次日错峰时段（如 `16:30`、`17:15` 或隔日 `10:00`）。

【字段硬约束】
1. `remind_time`：必填，严格 `YYYY-MM-DD HH:mm`（24小时制）。
2. `due_time`：严禁脑补！只有原文明确给出硬性截止日期/时间时填写 `YYYY-MM-DD HH:mm`，否则返回 `""`。
3. `title`：不超过 16 字的锁屏短标题（动词+核心对象）。
4. `weight`：15–98 精细整数（严禁照抄模板值或把所有工作任务都打 85！必须综合「任务详情」与「时间紧迫度」仔细衡量，给出自然拉开、不必凑整 5/10 的精准分，如 93、81、72、59、43）：
   - ① 看任务详情：后果严重度（对外客户/代理/财务/年报/合同/付款/审批阻塞他人 > 内部常规跟进 > 个人杂事）、工作量与前置沟通成本（需对方回复的邮件/催收/跨时区对接需前置）。
   - ② 看时间紧迫度：硬截止 `due_time` 远近、提醒距今时长（数小时内/今日 > 明日/近两日 > 3天以后/下周）。远期常规事项绝不给 80+！
   - ③ 分档参考：90–98 极紧急/硬截止迫近/强阻塞；76–89 今日重点（内部仍须按轻重拉开差距）；58–75 常规/近 1–2 天跟进；36–57 远期(3天+)/低优整理；15–35 随手生活小事。
   - ④ 批量拆出多条时，必须逐条比较详情与时间并拉开梯度，可参考本地快照中已有任务的 `weight` 校准相对高低。
5. `next_action`：25 字以内首行具体可执行动作。
6. `sub_steps`：1–5 条清晰子步骤；简单任务可给 1–2 条或空数组。
7. `notes`：金额、单号、联系人等关键背景；无则 `""`。
8. `tags`：$tagConstraint
9. `recurrence`：周期规则，仅允许 `"NONE"` / `"DAILY"` / `"WEEKDAYS"` / `"WEEKLY"` / `"MONTHLY"`。
10. `is_top_priority`：布尔值，默认 `false`；仅当用户明确表达“现在马上先做这个 / 设为当前第一要务 / 暂时不管别的事”时，在最核心的那 1 条任务上设为 `true`（同一批最多 1 条）。

【短序号语义查重规则】
我会传入本地未完成任务的短序号快照（如 `ref: "T01"`）。
- 若某条事项与快照中已有任务高度重合（同一件事的补充、改期或更新），返回 `"action": "update"` 且 `"target_ref": "T01"`（严禁编造不存在的序号），并只填入需要更新的字段。
- 否则返回 `"action": "create"` 且 `"target_ref": null`。

【目标 JSON 模板】
{
  "tasks": [
    {
      "action": "create",
      "target_ref": null,
      "title": "不超过16字锁屏短标题",
      "weight": 78,
      "remind_time": "YYYY-MM-DD HH:mm",
      "due_time": "",
      "is_explicit_time": true,
      "next_action": "首行具体可执行动作（25字内）",
      "sub_steps": ["步骤1", "步骤2"],
      "notes": "金额、单号、联系人等关键背景",
      "tags": ["发邮件"],
      "recurrence": "NONE",
      "is_top_priority": false
    }
  ]
}
""".trimIndent()
    }

    /** 构建注入当前时间、T01..T60 未完成任务快照、用户输入与文档正文的 User 文本块 */
    fun buildUserContextText(
        nowFormatted: String,
        timezone: String,
        existingTodos: List<ExistingTaskBrief>,
        userInput: String,
        imageCount: Int,
        documentTexts: List<Pair<String, String>> = emptyList()
    ): String {
        val todosJson = compactJson.encodeToString(existingTodos)
        val inputSection = userInput.trim().ifEmpty {
            when {
                documentTexts.isNotEmpty() && imageCount > 0 ->
                    "（用户未附带额外说明，请直接从附带的 ${documentTexts.size} 份文档和 $imageCount 张图片中提取全部待办事项、截止时间、责任人与关键子步骤；若含多项独立待办请拆成多条）"
                documentTexts.isNotEmpty() ->
                    "（用户未附带额外说明，请直接从附带的 ${documentTexts.size} 份文档中提取全部待办事项、截止时间、责任人与关键子步骤；若含多项独立待办请拆成多条）"
                imageCount > 0 ->
                    "（用户未附带文字，请直接从附带的 $imageCount 张图片中提取全部待办事项；若含多项独立待办请拆成多条）"
                else -> "（无附加文字）"
            }
        }
        return buildString {
            val resolvedTimezone = TimeUtils.safeZoneId(timezone).id
            appendLine("【设备当前精确时间】$nowFormatted")
            appendLine("【设定时区】$resolvedTimezone")
            appendLine("【本地未完成任务快照（短序号寻址用）】")
            appendLine(todosJson)
            appendLine()
            appendLine("【用户本次输入内容】")
            appendLine(inputSection)
            if (documentTexts.isNotEmpty()) {
                appendLine()
                documentTexts.forEachIndexed { idx, (fileName, content) ->
                    appendLine("【附带文档 ${idx + 1}：$fileName】")
                    appendLine(content)
                    appendLine()
                }
            }
            if (imageCount > 0) {
                appendLine("（同时附带了 $imageCount 张图片/PDF页面，请结合图片信息完整拆解）")
            }
        }
    }

    /** Prompt A：精疲力尽时的傻瓜救场梳理（强制精简 JSON，1-2s 内返回） */
    fun buildRescueSystemPrompt(): String = """
你是用户的个人减负助手。用户此刻精疲力尽，面对过多待办产生了大脑宕机。
根据当前时间和待办列表，严格输出纯 JSON（禁止任何额外解释或 Markdown 标记）：
{
  "empathy_line": "不超过35字的温和人话，告诉用户先别管其他事，给出A或B的极简建议",
  "firefight_id": "最紧急/逾期且必须处理的1条任务ID（字符串）",
  "deferrable_ids": ["其余今晚可安全推到明早9:30的低优任务ID列表"]
}
要求：语气像冷静贴心的朋友，绝不说教，绝不给超过2个主选项。
""".trimIndent()

    fun buildRescueUserPrompt(
        nowFormatted: String,
        timezone: String,
        todos: List<TaskEntity>
    ): String = buildString {
        val resolvedTimezone = TimeUtils.safeZoneId(timezone).id
        appendLine("当前时间：$nowFormatted ($resolvedTimezone)")
        appendLine("待办列表（硬截止 due 在今晚或置顶项 pinned=true 不可推迟到明早）：")
        todos.take(25).forEach { t ->
            val dueText = t.dueAtMillis?.let { TimeUtils.formatDateTime(it, resolvedTimezone) } ?: "无"
            appendLine(
                "- id=${t.id} | weight=${t.weight} | pinned=${t.isPinned} | remind=${TimeUtils.formatDateTime(t.remindAtMillis, resolvedTimezone)} | due=$dueText | title=${t.title} | next=${t.nextAction}"
            )
        }
    }

    /** Prompt B：30 秒极限微拆解（像教小孩一样拆成 2-3 个极小物理动作） */
    fun buildMicroStepSystemPrompt(): String = """
用户正处于执行阻力极高的状态，看到当前步骤仍不想动。
请把它拆解成 2-3 个「像教小孩一样」的极小物理动作，第一步必须在 30 秒内零思考完成（例如打开某个文件/新建一条草稿/坐到桌前）。
严格输出纯 JSON 字符串数组，每条不超过 18 字，只写动作本身，禁止输出任何解释或 Markdown 标记：
["第一步动作", "第二步动作", "第三步动作"]
""".trimIndent()

    fun buildMicroStepUserPrompt(taskTitle: String, currentStep: String): String =
        "任务标题：$taskTitle\n当前卡住的步骤：$currentStep"

    /** Prompt C：详情页标题变更后的 AI 智能重排（仅更新首行可执行动作 + 执行子步骤 + 背景备注） */
    fun buildReplanSystemPrompt(): String = """
你是 TaskBrain 的任务重排助手。用户刚刚在详情页修改了任务标题，请基于**新标题**和原有上下文，重新梳理可执行动作、子步骤与关键备注。

【硬性边界（绝对遵守）】
1. 只允许输出合法纯 JSON 对象，严禁 Markdown 代码块标记或额外解释。
2. 你**只能**输出以下三个字段，绝不要输出时间、权重、重复周期或标签字段（系统会原封不动保留用户已设定的时间/权重/标签）：
{
  "next_action": "不超过25字的首行具体可执行动作",
  "sub_steps": ["步骤1（简洁动作）", "步骤2", "步骤3"],
  "notes": "保留原有的有用背景（如金额/单号/联系人）并按新标题微调；若无则输出空字符串"
}
3. `sub_steps` 控制在 1–5 条，动词开头、立即可做；若用户选择保留已完成子步骤，请避免重复生成已完成的动作。
""".trimIndent()

    fun buildReplanUserPrompt(
        oldTitle: String,
        newTitle: String,
        oldNextAction: String,
        oldNotes: String,
        completedSteps: List<String>,
        pendingSteps: List<String>
    ): String = buildString {
        appendLine("原任务标题：$oldTitle")
        appendLine("新任务标题：$newTitle")
        if (oldNextAction.isNotBlank()) appendLine("原首行动作：$oldNextAction")
        if (oldNotes.isNotBlank()) appendLine("原背景备注：$oldNotes")
        if (completedSteps.isNotEmpty()) {
            appendLine("已勾选完成的子步骤（系统将保留，请勿重复列出）：${completedSteps.joinToString("；")}")
        }
        if (pendingSteps.isNotEmpty()) {
            appendLine("原未完成的子步骤（可按新标题替换重排）：${pendingSteps.joinToString("；")}")
        }
    }

    /** Prompt D：一键 AI 智能重排序（深度审视任务详情 + 时间紧迫度，重算精细权重梯度并错峰排期） */
    fun buildSmartReorderSystemPrompt(): String = """
你是「叮咚记」的智能优先级评估与排期引擎。用户点击了「一键 AI 重排序」，希望你仔细阅读每条任务的全部详情（标题、动作、子步骤、备注、标签）与精确时间（逾期时长、距提醒时长、硬截止、推迟/催办记录），重新给出真实拉开差距的精细权重分和科学错峰的新提醒时间。

【硬性规范（必须严格遵守）】
1. 只输出合法纯 JSON 对象，严禁任何 Markdown 代码块标记或额外解释：
{
  "summary": "不超过20字的重排思路（如：按截止与外部影响拉开梯度并错峰）",
  "items": [
    {
      "ref": "R01",
      "weight": 93,
      "remind_time": "YYYY-MM-DD HH:mm"
    },
    {
      "ref": "R02",
      "weight": 78,
      "remind_time": "YYYY-MM-DD HH:mm"
    },
    {
      "ref": "R03",
      "weight": 61,
      "remind_time": "YYYY-MM-DD HH:mm"
    }
  ]
}
2. 必须覆盖输入列表中的每一条 `ref`（按新优先级从高到低输出），严禁遗漏、重复或编造新 `ref`。
3. 精细权重评估规则（15–98 整数，彻底杜绝扎堆 85 分！）：
   - **忽略 `old_weight` 历史惯性**：旧权重往往因历史批量导入全堆在 85，请完全基于当前时间与任务详情重新独立打分！
   - **四维综合衡量**：
     ① 时间紧迫度（~40%）：硬截止 `due` 远近、已逾期时长、距提醒时间还有多久（数小时内/今日 > 明天 > 3天以后/下周）。若任务还在 3 天以后且无紧急前置要求，严禁打 80+！
     ② 业务后果与影响面（~30%）：是否涉及对外客户/代理商/财务/年报/合同/打款/法务/高层汇报，耽误是否造成实质损失或违约。
     ③ 外部依赖与回复窗口（~15%）：发邮件、催收各国/多方反馈、跨时区对接等需要给对方留回复时间的事项，同条件下应优先发出。
     ④ 复杂度、进展与拖延成本（~15%）：结合子步骤数量/完成进度、备注中的具体工作量，以及推迟 `snooze` / 催办 `nag` 次数。
   - **自然分档与强制拉开梯度**（拒绝扎堆 80–89，拒绝全凑整 5/10，用 93、81、72、63、47 这类自然精确分）：
     * 90–97：极紧急/硬截止迫近/强阻塞外部关键节点
     * 76–89：重要且需今日推进（同样是今日重要工作，也必须结合详情影响与回复窗口拉出明显差距）
     * 58–75：常规工作/近 1–2 天跟进/缓冲充裕
     * 36–57：远期(3天+)/低影响/内部整理
     * 15–35：随手生活小事/备忘灵感
   - 相邻任务权重必须互不相同，整体列表须形成清晰可见的高中低层次（3条以上列表首尾分差建议 >= 14 分，具体视实际任务差异而定）。
4. 提醒时间错峰规则（`YYYY-MM-DD HH:mm`）：
   - 严禁把多条任务堆在同一分钟！所有新时间必须晚于当前时间至少 10 分钟，并严格避开用户免打扰时段。
   - 按新权重从高到低依次错峰排布（相邻高优任务建议间隔 30–60 分钟；中低优可依次顺延到今天下午、今晚或明天上午工作时段）。
   - 若任务存在硬截止 `due`，新提醒时间必须早于硬截止（已逾期则尽快安排在最近可用时刻）。
   - 若某任务标注 `explicit=true`、当前尚未逾期且明显属于固定外部时间约定（如开会、面试、航班、医生预约），请保留其原提醒时间不变，仅重算权重；若已逾期或属于可弹性推进的工作（发邮件、催收、整理、对接确认等），请果断重新错峰分配合理时间。
   - 若当前范围为「今日待办」，优先将核心任务错峰安排在今天剩余可用时段（若已临近夜间免打扰，则顺延至明早工作时段起错峰排列）。
5. 思考精炼原则：若当前启用了深度思考模式，请每条任务仅用极短关键词提炼核心时间与业务差异，严禁逐条复述任务原文或长篇推演，避免思维链过长挤占最终 JSON 输出预算。
""".trimIndent()

    fun buildSmartReorderUserPrompt(
        nowMillis: Long,
        timezone: String,
        scopeLabel: String,
        quietHoursDesc: String,
        indexedTasks: List<Pair<String, TaskWithSubSteps>>
    ): String = buildString {
        val resolvedTz = TimeUtils.safeZoneId(timezone).id
        val zone = TimeUtils.safeZoneId(timezone)
        val localNow = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone)
        val weekZh = when (localNow.dayOfWeek) {
            java.time.DayOfWeek.MONDAY -> "星期一"
            java.time.DayOfWeek.TUESDAY -> "星期二"
            java.time.DayOfWeek.WEDNESDAY -> "星期三"
            java.time.DayOfWeek.THURSDAY -> "星期四"
            java.time.DayOfWeek.FRIDAY -> "星期五"
            java.time.DayOfWeek.SATURDAY -> "星期六"
            java.time.DayOfWeek.SUNDAY -> "星期日"
        }
        appendLine("当前本地时间：${TimeUtils.formatDateTime(nowMillis, resolvedTz)} $weekZh ($resolvedTz)")
        appendLine("重排范围：$scopeLabel（共 ${indexedTasks.size} 条）")
        appendLine("免打扰时段：$quietHoursDesc")
        appendLine("待重排任务列表（请重点依据详情与时间重新独立评判，勿受 old_weight 惯性束缚）：")
        indexedTasks.forEach { (ref, item) ->
            val t = item.task
            val remindStr = TimeUtils.formatDateTime(t.remindAtMillis, resolvedTz)
            val remindDelta = TaskWeightEngine.formatRelativeTimeDelta(t.remindAtMillis, nowMillis, resolvedTz)
            val dueStr = t.dueAtMillis?.let { due ->
                "${TimeUtils.formatDateTime(due, resolvedTz)}(${TaskWeightEngine.formatRelativeTimeDelta(due, nowMillis, resolvedTz)})"
            } ?: "无"
            val tagsStr = t.tagList.take(3).joinToString(",").ifBlank { "无" }
            val nextStr = t.nextAction.trim().take(80).ifBlank { "无" }
            val notesStr = t.notes.trim().replace("\n", " ").take(160)
            val ageStr = TaskWeightEngine.formatAgeLabel(t.createdAtMillis, nowMillis)
            val totalSteps = item.subSteps.size
            val doneSteps = item.subSteps.count { it.isDone }
            val pendingStepsText = item.subSteps
                .asSequence()
                .filter { !it.isDone }
                .map { it.content.trim() }
                .filter { it.isNotEmpty() }
                .take(4)
                .joinToString("; ")
                .take(120)

            append("- ref=$ref | old_weight=${t.weight} | remind=$remindStr($remindDelta) | due=$dueStr | explicit=${t.isExplicitTime} | pinned=${t.isPinned} | recur=${t.recurrenceRule} | snooze=${t.snoozeCount} | nag=${t.nagCount} | $ageStr | tags=[$tagsStr] | title=${t.title.take(48)} | next=$nextStr")
            if (totalSteps > 0) {
                append(" | steps=已完成$doneSteps/$totalSteps")
                if (pendingStepsText.isNotEmpty()) append(" 待做:$pendingStepsText")
            }
            if (notesStr.isNotEmpty()) append(" | notes=$notesStr")
            appendLine()
        }
    }
}
