package com.hemon.taskbrain.util

import com.hemon.taskbrain.ai.AiTaskDraft
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 任务权重精细评估与防扎堆校准引擎（结合「任务详情」+「时间紧迫度」双轴打分，范围 15–98）
 *
 * 解决 LLM 易受旧档位惯性影响、给所有工作任务扎堆打 85 分的问题：
 * 1. 为 AI Prompt 提供精确可读的相对时间差（如「已逾期2小时30分」「硬截止距今4小时」「5天后」）；
 * 2. 基于「时间紧迫度 + 业务影响/后果 + 外部依赖/回复窗口 + 复杂度/拖延成本」计算本地参考分；
 * 3. 在 AI 批量建单与一键 AI 重排后作为护栏：尊重 AI 语义判断，仅在出现扎堆同分、梯度过窄或明显时间-权重倒挂时介入校准。
 */
object TaskWeightEngine {

    const val MIN_WEIGHT = 15
    const val MAX_WEIGHT = 98

    private val LEGACY_BUCKET_SCORES = setOf(95, 85, 75, 55, 35)

    // 高后果/外部强约束信号词（词 -> 加权分，累计设上限防止饱和）
    private val CRITICAL_IMPACT_TERMS: List<Pair<String, Int>> = listOf(
        "违约" to 9, "故障" to 9, "宕机" to 9, "事故" to 9, "紧急" to 8, "加急" to 8,
        "立刻" to 7, "马上" to 7, "今日必须" to 8, "今天必须" to 8, "务必" to 6,
        "截止" to 6, "ddl" to 6, "deadline" to 6, "阻塞" to 7, "卡住" to 6,
        "年报" to 7, "审计" to 7, "税务" to 6, "报税" to 7, "合规" to 6, "法务" to 6,
        "打款" to 7, "付款" to 6, "回款" to 6, "结算" to 6, "财务" to 5, "发票" to 5, "报销" to 4, "预算" to 5,
        "合同" to 6, "签约" to 7, "盖章" to 6, "签字" to 5, "投标" to 7, "报价" to 6,
        "客户" to 6, "甲方" to 6, "代理" to 5, "供应商" to 5, "清关" to 7, "发货" to 6, "采购" to 5, "订单" to 5,
        "老板" to 6, "领导" to 5, "总监" to 5, "董事会" to 7, "汇报" to 5, "评审" to 5, "面试" to 6, "审批" to 5, "验收" to 5
    )

    // 外部协同与回复窗口信号词（发出越早对方越早回，适合在同级任务中靠前）
    private val EXTERNAL_LEAD_TERMS: List<Pair<String, Int>> = listOf(
        "各国" to 4, "海外" to 4, "跨时区" to 4, "催收" to 4, "催办" to 4, "催" to 2,
        "对接" to 3, "确认" to 2, "发邮件" to 3, "回邮件" to 3, "邮件" to 2, "抄送" to 2,
        "外包" to 3, "会议" to 3, "开会" to 3, "预约" to 3, "航班" to 6, "高铁" to 5, "签证" to 6
    )

    // 低压力/随手/内部弱紧迫信号词
    private val LOW_PRESSURE_TERMS: List<Pair<String, Int>> = listOf(
        "随手" to -8, "顺便" to -7, "有空" to -7, "抽空" to -6, "以后" to -7, "闲了" to -8,
        "灵感" to -7, "想法" to -6, "收藏" to -6, "试试" to -5, "了解一下" to -5,
        "取快递" to -7, "买菜" to -7, "逛街" to -8, "看书" to -6, "浇花" to -7, "充话费" to -6,
        "整理桌面" to -7, "整理" to -3, "归档" to -4, "备份" to -4, "打卡" to -5, "日常" to -4, "学习" to -4
    )

    private val DETAIL_DATA_REGEX = Regex("""(\d{3,}|¥|\$|€|%|@|PO|NO\.|单号|金额|万元|欧元|美元|人民币)""", RegexOption.IGNORE_CASE)

    /** 权重评估统一输入特征 */
    data class TaskFeatureInput(
        val title: String,
        val nextAction: String,
        val notes: String,
        val subStepTexts: List<String>,
        val completedStepCount: Int,
        val tags: List<String>,
        val remindAtMillis: Long,
        val dueAtMillis: Long?,
        val isExplicitTime: Boolean,
        val recurrenceRule: String,
        val snoozeCount: Int,
        val nagCount: Int,
        val isPinned: Boolean,
        val createdAtMillis: Long
    )

    /** 一键 AI 重排输入与校准结果 */
    data class ReorderScoreInput(
        val item: TaskWithSubSteps,
        val aiWeight: Int,
        val aiRemindTime: String
    )

    data class ReorderScoreOutput(
        val item: TaskWithSubSteps,
        val finalWeight: Int,
        val aiRemindTime: String
    )

    /**
     * 格式化面向 AI Prompt 的精确相对时间描述（消除 LLM 日期减法幻觉）
     * 例如：「已逾期2小时35分」「已逾期2天」「距今45分钟」「距今3小时」「明天(22小时后)」「5天后」
     */
    fun formatRelativeTimeDelta(
        targetMillis: Long,
        nowMillis: Long,
        timezone: String
    ): String {
        val diffMin = (targetMillis - nowMillis) / 60_000L
        if (diffMin < 0L) {
            val absMin = -diffMin
            return when {
                absMin < 60L -> "已逾期${absMin.coerceAtLeast(1L)}分钟"
                absMin < 24L * 60L -> {
                    val h = absMin / 60L
                    val m = absMin % 60L
                    if (m >= 10L) "已逾期${h}小时${m}分" else "已逾期${h}小时"
                }
                else -> {
                    val d = absMin / (24L * 60L)
                    val remH = (absMin % (24L * 60L)) / 60L
                    if (d <= 3L && remH >= 3L) "已逾期${d}天${remH}小时" else "已逾期${d}天"
                }
            }
        }
        val zone = TimeUtils.safeZoneId(timezone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val targetDate = Instant.ofEpochMilli(targetMillis).atZone(zone).toLocalDate()
        val dayGap = ChronoUnit.DAYS.between(today, targetDate)
        return when {
            diffMin <= 2L -> "就在当下"
            diffMin < 60L -> "距今${diffMin}分钟"
            diffMin < 6L * 60L -> {
                val h = diffMin / 60L
                val m = diffMin % 60L
                if (m >= 15L) "距今${h}小时${m}分" else "距今${h}小时"
            }
            dayGap == 0L -> "今日(${diffMin / 60L}小时后)"
            dayGap == 1L -> "明天(${diffMin / 60L}小时后)"
            dayGap == 2L -> "后天(${dayGap}天后)"
            else -> "${dayGap}天后"
        }
    }

    /** 格式化任务已创建滞留天数（供 AI 识别长期悬置事项） */
    fun formatAgeLabel(createdAtMillis: Long, nowMillis: Long): String {
        val hours = ((nowMillis - createdAtMillis).coerceAtLeast(0L)) / 3_600_000L
        return when {
            hours < 1L -> "新建"
            hours < 24L -> "已建${hours}小时"
            else -> "已滞留${hours / 24L}天"
        }
    }

    /** 从 TaskWithSubSteps 评估本地多维权重参考分（15–98） */
    fun evaluateTask(
        item: TaskWithSubSteps,
        nowMillis: Long,
        timezone: String
    ): Int {
        val t = item.task
        val pendingTexts = item.subSteps.filter { !it.isDone }.map { it.content }
        val doneCount = item.subSteps.count { it.isDone }
        return evaluateFeatures(
            input = TaskFeatureInput(
                title = t.title,
                nextAction = t.nextAction,
                notes = t.notes,
                subStepTexts = pendingTexts,
                completedStepCount = doneCount,
                tags = t.tagList,
                remindAtMillis = t.remindAtMillis,
                dueAtMillis = t.dueAtMillis,
                isExplicitTime = t.isExplicitTime,
                recurrenceRule = t.recurrenceRule,
                snoozeCount = t.snoozeCount,
                nagCount = t.nagCount,
                isPinned = t.isPinned,
                createdAtMillis = t.createdAtMillis
            ),
            nowMillis = nowMillis,
            timezone = timezone
        )
    }

    /** 从 AI 解析草稿评估本地多维权重参考分（15–98） */
    fun evaluateDraft(
        draft: AiTaskDraft,
        resolvedRemindMillis: Long,
        resolvedDueMillis: Long?,
        nowMillis: Long,
        timezone: String
    ): Int = evaluateFeatures(
        input = TaskFeatureInput(
            title = draft.title,
            nextAction = draft.nextAction,
            notes = draft.notes,
            subStepTexts = draft.subSteps,
            completedStepCount = 0,
            tags = draft.tags,
            remindAtMillis = resolvedRemindMillis,
            dueAtMillis = resolvedDueMillis,
            isExplicitTime = draft.isExplicitTime,
            recurrenceRule = RecurrenceRule.sanitize(draft.recurrence),
            snoozeCount = 0,
            nagCount = 0,
            isPinned = draft.isTopPriority,
            createdAtMillis = nowMillis
        ),
        nowMillis = nowMillis,
        timezone = timezone
    )

    /** 核心双轴评分：时间紧迫度（~0..44） + 任务详情影响与复杂度（~8..48） + 交叉放大/远期衰减 */
    fun evaluateFeatures(
        input: TaskFeatureInput,
        nowMillis: Long,
        timezone: String
    ): Int {
        val zone = TimeUtils.safeZoneId(timezone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()

        // ===== 轴 1：时间紧迫度 =====
        val remindUrgency = computeRemindUrgency(
            remindMillis = input.remindAtMillis,
            nowMillis = nowMillis,
            today = today,
            zone = zone,
            isExplicitTime = input.isExplicitTime
        )
        val dueUrgency = input.dueAtMillis?.let { due ->
            computeDueUrgency(dueMillis = due, nowMillis = nowMillis, today = today, zone = zone)
        }
        var timeScore = if (dueUrgency != null) {
            // 有硬截止时以硬截止为主导（72%），提醒时间为辅（28%），且不低于硬截止本身紧迫感
            maxOf(dueUrgency, dueUrgency * 0.72f + remindUrgency * 0.28f)
        } else {
            remindUrgency
        }

        // 推迟/复催/滞留/置顶行为信号
        if (input.snoozeCount > 0) {
            timeScore += (input.snoozeCount.coerceAtMost(4) * 1.2f)
        }
        if (input.nagCount > 0) {
            timeScore += (input.nagCount.coerceAtMost(3) * 1.0f)
        }
        if (input.isPinned) {
            timeScore += 6f
        }

        // ===== 轴 2：任务详情（后果严重度 + 外部依赖 + 复杂度 + 标签） =====
        val combinedText = buildString {
            append(input.title)
            append(' ')
            append(input.nextAction)
            append(' ')
            append(input.notes)
            if (input.subStepTexts.isNotEmpty()) {
                append(' ')
                append(input.subStepTexts.joinToString(" "))
            }
        }.lowercase()

        var impactBonus = 0
        for ((term, pts) in CRITICAL_IMPACT_TERMS) {
            if (combinedText.contains(term)) {
                impactBonus += pts
            }
        }
        // 边际递减压缩，防止词多直接爆表到统一满值
        val compressedImpact = when {
            impactBonus <= 10 -> impactBonus.toFloat()
            impactBonus <= 22 -> 10f + (impactBonus - 10) * 0.55f
            else -> 16.6f + ((impactBonus - 22).coerceAtMost(16)) * 0.22f
        }

        var externalBonus = 0
        for ((term, pts) in EXTERNAL_LEAD_TERMS) {
            if (combinedText.contains(term)) {
                externalBonus += pts
            }
        }
        val compressedExternal = externalBonus.coerceAtMost(9).toFloat()

        var lowPenalty = 0
        for ((term, pts) in LOW_PRESSURE_TERMS) {
            if (combinedText.contains(term)) {
                lowPenalty += pts
            }
        }
        val compressedLow = lowPenalty.coerceAtLeast(-16).toFloat()

        val pendingCount = input.subStepTexts.size
        val complexityBonus = when {
            pendingCount >= 5 -> 5.5f
            pendingCount >= 3 -> 4.0f
            pendingCount >= 1 -> 2.0f
            else -> 0f
        } + (if (input.completedStepCount > 0 && pendingCount > 0) 2.0f else 0f) +
            (if (input.notes.trim().length >= 20) 1.8f else 0f) +
            (if (DETAIL_DATA_REGEX.containsMatchIn(combinedText)) 2.2f else 0f)

        val primaryTag = input.tags.firstOrNull().orEmpty()
        val tagAdjust = when (primaryTag) {
            "发邮件", "外出办理" -> 2.2f
            "找人沟通" -> 1.4f
            "电脑处理" -> 0.5f
            "等回复" -> -2.0f
            "生活随手" -> -7.5f
            else -> 0f
        }

        val recurrenceAdjust = if (
            input.recurrenceRule != RecurrenceRule.NONE &&
            input.dueAtMillis == null &&
            impactBonus < 10
        ) -2.5f else 0f

        val detailScore = (30f + compressedImpact + compressedExternal + compressedLow + complexityBonus + tagAdjust + recurrenceAdjust)
            .coerceIn(10f, 52f)

        // ===== 轴 3：时间 × 详情交叉修正 =====
        val effectiveAnchorMillis = minOf(input.remindAtMillis, input.dueAtMillis ?: Long.MAX_VALUE)
        val anchorDaysAway = ChronoUnit.DAYS.between(
            today,
            Instant.ofEpochMilli(effectiveAnchorMillis).atZone(zone).toLocalDate()
        )

        val interaction = when {
            // 高影响 + 极紧迫/已逾期：放大至 90+ 核心区
            (compressedImpact >= 9f || input.dueAtMillis != null) && timeScore >= 32f -> 6.0f
            (compressedImpact >= 6f) && timeScore >= 27f -> 3.0f
            // 远期任务（3天以上）且无紧迫硬截止：自然拉开至中低分区，杜绝远期 85 通胀
            anchorDaysAway >= 7L && compressedImpact < 12f -> -5.5f
            anchorDaysAway >= 3L && compressedImpact < 12f -> -3.0f
            // 低压力生活/杂事：即便到期也不要抢占核心业务高位
            compressedLow <= -7f -> -3.5f
            else -> 0f
        }

        // 细粒度微差（基于标题/时间自然特征的 ±1 连续性已融入时间浮点，不再额外造噪）
        return (timeScore + detailScore + interaction)
            .roundToInt()
            .coerceIn(MIN_WEIGHT, MAX_WEIGHT)
    }

    /**
     * AI 批量建单后的本地防扎堆与时间倒挂校准：
     * - 保留 AI 语义理解，仅在「扎堆旧档位 85」「批次多条同分/梯度极窄」「明显时间-权重倒挂」时微调。
     */
    fun calibrateDraftWeights(
        drafts: List<AiTaskDraft>,
        timezone: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AiTaskDraft> {
        if (drafts.isEmpty()) return drafts
        val zone = TimeUtils.safeZoneId(timezone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()

        val localScores = drafts.map { draft ->
            val remindMillis = TimeUtils.parseDateTimeMillis(draft.remindTime, timezone)
                ?: fallbackRemindForEval(draft.weight, timezone, nowMillis)
            val dueMillis = TimeUtils.parseDateTimeMillis(draft.dueTime, timezone)
            Triple(
                evaluateDraft(draft, remindMillis, dueMillis, nowMillis, timezone),
                remindMillis,
                dueMillis
            )
        }

        // 1. 单条明显时间-权重倒挂或懒惰套用旧档位 85/75 校准
        val adjusted = drafts.mapIndexed { idx, draft ->
            val aiW = draft.weight.coerceIn(MIN_WEIGHT, MAX_WEIGHT)
            val (localW, remindMillis, dueMillis) = localScores[idx]
            val anchorMillis = minOf(remindMillis, dueMillis ?: Long.MAX_VALUE)
            val dayGap = ChronoUnit.DAYS.between(today, Instant.ofEpochMilli(anchorMillis).atZone(zone).toLocalDate())

            val isLegacyBucket = aiW in LEGACY_BUCKET_SCORES
            val isFarFutureInflated = dayGap >= 3L && aiW >= 80 && localW <= aiW - 12
            val isImminentUnderweighted = dueMillis != null && (dueMillis - nowMillis) <= 4 * 3_600_000L && aiW <= 68 && localW >= aiW + 12
            val isLazyBucketDrift = isLegacyBucket && abs(aiW - localW) >= 14

            val calibrated = when {
                isFarFutureInflated || isImminentUnderweighted || isLazyBucketDrift ->
                    (aiW * 0.52f + localW * 0.48f).roundToInt().coerceIn(MIN_WEIGHT, MAX_WEIGHT)
                else -> aiW
            }
            draft.copy(weight = calibrated)
        }.toMutableList()

        // 2. 多条批量导入防同分扎堆：若 2 条及以上全部打成同分或梯度极窄，结合本地详情+时间分自然拉开
        if (adjusted.size >= 2) {
            val weights = adjusted.map { it.weight }
            val spread = (weights.maxOrNull() ?: 0) - (weights.minOrNull() ?: 0)
            val distinctCount = weights.toSet().size
            val needSpread = distinctCount < adjusted.size || (adjusted.size >= 3 && spread < 8)
            if (needSpread) {
                val combined = adjusted.indices.map { i ->
                    val blended = if (distinctCount == 1) {
                        // AI 全打一个分（如全 85）：以本地详情+时间分为主，参考 AI 均值作温和锚定
                        (adjusted[i].weight * 0.25f + localScores[i].first * 0.75f).roundToInt()
                    } else {
                        (adjusted[i].weight * 0.62f + localScores[i].first * 0.38f).roundToInt()
                    }
                    Triple(i, blended.coerceIn(MIN_WEIGHT, MAX_WEIGHT), localScores[i].first)
                }.sortedWith(
                    compareByDescending<Triple<Int, Int, Int>> { it.second }
                        .thenByDescending { it.third }
                )

                val minGap = if (adjusted.size <= 4) 4 else 3
                var prevAssigned: Int? = null
                for ((origIdx, score, _) in combined) {
                    val finalScore = if (prevAssigned != null && score > prevAssigned!! - minGap) {
                        (prevAssigned!! - minGap).coerceAtLeast(MIN_WEIGHT)
                    } else {
                        score
                    }
                    prevAssigned = finalScore
                    adjusted[origIdx] = adjusted[origIdx].copy(weight = finalScore)
                }
            }
        }
        return adjusted
    }

    /**
     * 一键 AI 智能重排后的本地防塌缩与精细梯度校准：
     * - 当 AI 已经结合详情与时间拉开了合理梯度时，充分尊重 AI 结果（仅消除极少数同分冲突）；
     * - 当 AI 依然出现扎堆（如全部 85 或 3 条全挤在 84–86）时，融合本地详情+时间分展开真实梯度。
     */
    fun calibrateReorderWeights(
        inputs: List<ReorderScoreInput>,
        nowMillis: Long,
        timezone: String
    ): List<ReorderScoreOutput> {
        if (inputs.isEmpty()) return emptyList()
        val zone = TimeUtils.safeZoneId(timezone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()

        val localScores = inputs.map { evaluateTask(it.item, nowMillis, timezone) }

        // 单条重排：仅纠正明显旧档位僵化/严重倒挂
        if (inputs.size == 1) {
            val single = inputs[0]
            val aiW = single.aiWeight.coerceIn(MIN_WEIGHT, MAX_WEIGHT)
            val localW = localScores[0]
            val finalW = if (aiW in LEGACY_BUCKET_SCORES && abs(aiW - localW) >= 14) {
                (aiW * 0.55f + localW * 0.45f).roundToInt().coerceIn(MIN_WEIGHT, MAX_WEIGHT)
            } else {
                aiW
            }
            return listOf(ReorderScoreOutput(single.item, finalW, single.aiRemindTime))
        }

        val aiWeights = inputs.map { it.aiWeight.coerceIn(MIN_WEIGHT, MAX_WEIGHT) }
        val aiSpread = (aiWeights.maxOrNull() ?: 0) - (aiWeights.minOrNull() ?: 0)
        val distinctAi = aiWeights.toSet().size
        val minHealthySpread = when {
            inputs.size == 2 -> 6
            inputs.size <= 4 -> 11
            else -> 16
        }
        val collapsed = distinctAi == 1 || aiSpread < minHealthySpread

        // 计算每条任务的校准得分并排序
        val scored = inputs.indices.map { i ->
            val inp = inputs[i]
            val aiW = aiWeights[i]
            val localW = localScores[i]
            val t = inp.item.task
            val anchorMillis = minOf(t.remindAtMillis, t.dueAtMillis ?: Long.MAX_VALUE)
            val dayGap = ChronoUnit.DAYS.between(today, Instant.ofEpochMilli(anchorMillis).atZone(zone).toLocalDate())

            var candidate = when {
                distinctAi == 1 ->
                    // AI 全打同分（典型 85 塌缩）：用本地详情+时间分主导排序与分差
                    (aiW * 0.22f + localW * 0.78f).roundToInt()
                collapsed ->
                    // AI 挤在极窄区间（如 86/85/84）：按 55/45 融合本地详情+时间分
                    (aiW * 0.55f + localW * 0.45f).roundToInt()
                else -> {
                    // AI 梯度本身健康，仅纠偏极端远期通胀
                    if (dayGap >= 4L && !t.isPinned && aiW >= 84 && localW <= aiW - 15) {
                        (aiW * 0.60f + localW * 0.40f).roundToInt()
                    } else {
                        aiW
                    }
                }
            }.coerceIn(MIN_WEIGHT, MAX_WEIGHT)

            // 置顶任务确保靠前且权重不偏低
            if (t.isPinned) {
                candidate = maxOf(candidate, 90)
            }

            ScoredReorderRow(
                input = inp,
                blendedWeight = candidate,
                aiWeight = aiW,
                localWeight = localW
            )
        }.sortedWith(
            compareByDescending<ScoredReorderRow> { it.input.item.task.isPinned }
                .thenByDescending { it.blendedWeight }
                .thenByDescending { it.localWeight }
                .thenBy { it.input.item.task.remindAtMillis }
        )

        // 若融合后仍过窄（例如 3 条同为今日逾期常规任务且词面接近），围绕最高项按合理步长展开清晰梯度
        val minStep = when {
            scored.size <= 3 -> 5
            scored.size <= 6 -> 4
            scored.size <= 12 -> 3
            else -> 2
        }

        val result = ArrayList<ReorderScoreOutput>(scored.size)
        var lastAssigned: Int? = null
        for (row in scored) {
            var w = row.blendedWeight
            if (lastAssigned != null) {
                val requiredGap = if (collapsed) minStep else 2
                if (w > lastAssigned!! - requiredGap) {
                    w = (lastAssigned!! - requiredGap).coerceAtLeast(MIN_WEIGHT)
                }
            }
            lastAssigned = w
            result.add(
                ReorderScoreOutput(
                    item = row.input.item,
                    finalWeight = w,
                    aiRemindTime = row.input.aiRemindTime
                )
            )
        }
        return result
    }

    private data class ScoredReorderRow(
        val input: ReorderScoreInput,
        val blendedWeight: Int,
        val aiWeight: Int,
        val localWeight: Int
    )

    private fun computeRemindUrgency(
        remindMillis: Long,
        nowMillis: Long,
        today: java.time.LocalDate,
        zone: java.time.ZoneId,
        isExplicitTime: Boolean
    ): Float {
        val diffMin = (remindMillis - nowMillis) / 60_000f
        val explicitBonus = if (isExplicitTime) 3.0f else 0f
        if (diffMin < 0f) {
            val overdueHours = (-diffMin) / 60f
            val base = when {
                overdueHours <= 1f -> 29f + overdueHours * 2f
                overdueHours <= 8f -> 31f + ((overdueHours - 1f) / 7f) * 3.5f
                overdueHours <= 48f -> 34.5f + ((overdueHours - 8f) / 40f) * 2.5f
                else -> 37f
            }
            return (base + explicitBonus).coerceAtMost(40f)
        }
        val targetDate = Instant.ofEpochMilli(remindMillis).atZone(zone).toLocalDate()
        val dayGap = ChronoUnit.DAYS.between(today, targetDate)
        val base = when {
            diffMin <= 60f -> 33.5f - (diffMin / 60f) * 2.5f
            diffMin <= 240f -> 31f - ((diffMin - 60f) / 180f) * 5.0f
            dayGap == 0L -> 26f - ((diffMin - 240f).coerceIn(0f, 720f) / 720f) * 5.0f
            dayGap == 1L -> 18.5f - ((diffMin - 720f).coerceIn(0f, 1440f) / 1440f) * 4.5f
            dayGap <= 3L -> 14f - ((dayGap - 1f) / 2f) * 4.5f
            dayGap <= 7L -> 9.5f - ((dayGap - 3f) / 4f) * 4.5f
            else -> (5f - ((dayGap - 7f).coerceAtMost(21f) / 21f) * 3.5f).coerceAtLeast(1.5f)
        }
        // 只有近 24h 内的显式约定才加分，远期预约不提前抢占今天的高优位置
        val nearExplicitBonus = if (isExplicitTime && dayGap <= 1L) explicitBonus else 0f
        return (base + nearExplicitBonus).coerceIn(1f, 40f)
    }

    private fun computeDueUrgency(
        dueMillis: Long,
        nowMillis: Long,
        today: java.time.LocalDate,
        zone: java.time.ZoneId
    ): Float {
        val diffMin = (dueMillis - nowMillis) / 60_000f
        if (diffMin <= 0f) {
            val overdueHours = (-diffMin) / 60f
            return (38f + (overdueHours / 12f).coerceAtMost(4f)).coerceAtMost(42f)
        }
        val targetDate = Instant.ofEpochMilli(dueMillis).atZone(zone).toLocalDate()
        val dayGap = ChronoUnit.DAYS.between(today, targetDate)
        return when {
            diffMin <= 120f -> 38f - (diffMin / 120f) * 2.5f
            diffMin <= 360f -> 35.5f - ((diffMin - 120f) / 240f) * 4.0f
            diffMin <= 1440f -> 31.5f - ((diffMin - 360f) / 1080f) * 6.0f
            dayGap <= 3L -> 25.5f - ((dayGap - 1f) / 2f) * 7.0f
            dayGap <= 7L -> 18.5f - ((dayGap - 3f) / 4f) * 7.5f
            else -> (11f - ((dayGap - 7f).coerceAtMost(21f) / 21f) * 6.5f).coerceAtLeast(4f)
        }
    }

    private fun fallbackRemindForEval(weight: Int, timezone: String, now: Long): Long = when {
        weight >= 90 -> now + 30 * 60_000L
        weight >= 70 -> now + 120 * 60_000L
        else -> TimeUtils.computeNextMorning930(timezone, now)
    }
}
