package com.hemon.taskbrain.data.repository

import androidx.room.withTransaction
import com.hemon.taskbrain.ai.AiTaskDraft
import com.hemon.taskbrain.ai.BatchPreviewItem
import com.hemon.taskbrain.ai.ExistingTaskBrief
import com.hemon.taskbrain.ai.TodoSnapshotRef
import com.hemon.taskbrain.data.local.RecurrenceRule
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskDao
import com.hemon.taskbrain.data.local.TaskDatabase
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.data.settings.SettingsState
import com.hemon.taskbrain.reminder.NotificationHelper
import com.hemon.taskbrain.reminder.ReminderScheduler
import com.hemon.taskbrain.util.QuietHoursConfig
import com.hemon.taskbrain.util.TaskWeightEngine
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.UUID

@Serializable
data class BackupPayload(
    val version: Int = 2,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val tasks: List<BackupTaskItem> = emptyList()
)

@Serializable
data class BackupTaskItem(
    val title: String,
    val nextAction: String = "",
    val notes: String = "",
    val weight: Int = 75,
    val status: String = TaskStatus.TODO,
    val remindAtMillis: Long,
    val dueAtMillis: Long? = null,
    val isExplicitTime: Boolean = false,
    val snoozeCount: Int = 0,
    val nagCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val tags: String = "",
    val recurrenceRule: String = RecurrenceRule.NONE,
    val seriesId: String? = null,
    val occurrenceAtMillis: Long? = null,
    val recurrenceAnchorDay: Int? = null,
    val completedAtMillis: Long? = null,
    val lifetimeNagCount: Int = 0,
    val isPinned: Boolean = false,
    val subSteps: List<BackupSubStepItem> = emptyList()
)

@Serializable
data class BackupSubStepItem(
    val content: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0
)

/** 幂等完成返回结果（携带原任务快照供 1-Tap 无损撤销） */
data class DoneResult(
    val wasUpdated: Boolean,
    val taskTitle: String = "",
    val nextTaskId: Long? = null,
    val nextRemindMillis: Long? = null,
    val previousTask: TaskEntity? = null
)

/** 恢复完成返回结果 */
data class ReopenResult(
    val reopened: Boolean,
    val keptEditedNextOccurrence: Boolean = false
)

/** 项目合并结果（携带合并前全部原卡完整快照供无损撤销） */
data class ProjectMergeResult(
    val projectId: Long,
    val projectTitle: String,
    val mergedCount: Int,
    val originalSnapshots: List<TaskWithSubSteps>
)

private const val PROJECT_CHILD_STEP_PREFIX = "↳ "

/** 批量提交结果 */
data class BatchCommitResult(
    val createdCount: Int,
    val updatedCount: Int,
    val skippedConflictCount: Int,
    val topPriorityTaskId: Long? = null
)

/** 本地 0ms 救场候选方案 */
data class LocalRescuePlan(
    val firefight: TaskWithSubSteps?,
    val warmup: TaskWithSubSteps?,
    val deferrableIds: List<Long>
)

/**
 * 本地任务核心仓库 (v2)
 * - 事务性幂等完成 + 周期下一期自动生成 + 撤销回滚
 * - 短序号 T01 批量解析与 TOCTOU 二次校验
 * - 0ms 本地救场打分器 + 一键视觉清场与撤销 + 引导模式单源子步骤微拆插入
 */
class TaskRepository(
    private val database: TaskDatabase,
    private val dao: TaskDao,
    private val scheduler: ReminderScheduler,
    private val notificationHelper: NotificationHelper
) {

    private val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    val allTasksFlow: Flow<List<TaskWithSubSteps>> = dao.observeAllTasksWithSubSteps()

    fun observeTask(taskId: Long): Flow<TaskWithSubSteps?> = dao.observeTaskWithSubSteps(taskId)

    /** 构建用于 AI 查重的短序号快照（最多 60 条，避免超长上下文） */
    suspend fun buildTodoSnapshots(timezone: String): Pair<List<ExistingTaskBrief>, Map<String, TodoSnapshotRef>> {
        val todos = dao.getAllTodoTasks().take(60)
        val briefs = mutableListOf<ExistingTaskBrief>()
        val map = LinkedHashMap<String, TodoSnapshotRef>()
        todos.forEachIndexed { idx, task ->
            val ref = "T%02d".format(Locale.US, idx + 1)
            val formatted = TimeUtils.formatDateTime(task.remindAtMillis, timezone)
            val dueFormatted = task.dueAtMillis?.let { TimeUtils.formatDateTime(it, timezone) }.orEmpty()
            briefs.add(
                ExistingTaskBrief(
                    ref = ref,
                    title = task.title,
                    weight = task.weight,
                    remindTime = formatted,
                    dueTime = dueFormatted
                )
            )
            map[ref] = TodoSnapshotRef(
                taskId = task.id,
                title = task.title,
                updatedAtMillis = task.updatedAtMillis
            )
        }
        return briefs to map
    }

    /**
     * 将 AI 返回的批量草稿转换为带冲突/查重标记的 BatchPreviewItem 列表
     */
    suspend fun prepareBatchPreviewItems(
        drafts: List<AiTaskDraft>,
        snapshotMap: Map<String, TodoSnapshotRef>,
        forceFirstAsTopPriority: Boolean = false,
        timezone: String = TimeUtils.DEFAULT_TIMEZONE,
        quietConfig: QuietHoursConfig = QuietHoursConfig()
    ): List<BatchPreviewItem> {
        val existingTodos = dao.getAllTodoTasks()
        val seenCreateNorms = mutableSetOf<String>()
        val mergedUpdates = LinkedHashMap<String, AiTaskDraft>()
        val mergedCounts = mutableMapOf<String, Int>()
        val rawCreates = mutableListOf<AiTaskDraft>()

        // 同目标 targetRef 的多条 update 自动合并
        for (draft in drafts) {
            val isUpdate = draft.normalizedAction == "update"
            val refKey = draft.targetRef?.trim()?.uppercase()
            if (isUpdate && !refKey.isNullOrBlank() && snapshotMap.containsKey(refKey)) {
                val prev = mergedUpdates[refKey]
                mergedUpdates[refKey] = if (prev == null) draft else mergeDraftPatch(prev, draft)
                mergedCounts[refKey] = (mergedCounts[refKey] ?: 0) + 1
            } else {
                rawCreates.add(draft)
            }
        }

        // 1. 端侧详情+时间权重防扎堆校准（先拉开真实权重梯度，再按新权重高到低错峰排期）
        val calibratedCreates = TaskWeightEngine.calibrateDraftWeights(
            drafts = rawCreates,
            timezone = timezone
        )

        // 2. 端侧智能错峰兜底：防止导入 Word/Excel 等批量拆解出多条任务时扎堆挤在同一时间点（如全堆在明早 09:30）
        val creates = staggerBatchDraftTimes(
            drafts = calibratedCreates,
            timezone = timezone,
            quietConfig = quietConfig
        )

        val items = mutableListOf<BatchPreviewItem>()
        var seq = 0

        // 1. 更新条目
        mergedUpdates.forEach { (ref, draft) ->
            seq++
            val snap = snapshotMap[ref]!!
            val count = mergedCounts[ref] ?: 1
            val banner = if (count > 1) "将合并更新「${snap.title}」（已合并 $count 条修改）"
            else "将更新已有任务「${snap.title}」"
            items.add(
                BatchPreviewItem(
                    localKey = "upd_${seq}_$ref",
                    draft = draft.copy(action = "update", operation = "update", targetRef = ref),
                    resolvedTargetId = snap.taskId,
                    resolvedTargetTitle = snap.title,
                    selected = true,
                    warningBanner = banner
                )
            )
        }

        // 2. 新建条目（含未匹配降级与本地规范化查重）
        for (draft in creates) {
            seq++
            var banner: String? = null
            var defaultSelected = true
            if (draft.normalizedAction == "update") {
                banner = "原任务序号未匹配，已自动转为新建"
            } else {
                val norm = normalizeForDup(draft.title)
                val dupTodo = existingTodos.firstOrNull { isLikelyDuplicate(norm, normalizeForDup(it.title)) }
                if (dupTodo != null) {
                    banner = "疑似与已有待办「${dupTodo.title}」重复（默认未勾选）"
                    defaultSelected = false
                } else if (norm.isNotEmpty() && !seenCreateNorms.add(norm)) {
                    banner = "与同批另一条任务高度相似（默认未勾选）"
                    defaultSelected = false
                }
            }
            items.add(
                BatchPreviewItem(
                    localKey = "crt_$seq",
                    draft = draft.copy(action = "create", operation = "create", targetRef = null),
                    resolvedTargetId = null,
                    resolvedTargetTitle = null,
                    selected = defaultSelected,
                    warningBanner = banner
                )
            )
        }
        // 确保最多只有 1 条默认勾选为「当前第一要务」（用户显式开关优先，其次采纳 AI 口语识别）
        val aiIdx = items.indexOfFirst { it.selected && it.draft.isTopPriority }
        val topIdx = when {
            aiIdx >= 0 -> aiIdx
            forceFirstAsTopPriority -> items.indexOfFirst { it.selected }.takeIf { it >= 0 }
                ?: if (items.isNotEmpty()) 0 else -1
            else -> -1
        }
        return if (topIdx >= 0) {
            items.mapIndexed { i, item ->
                if (i == topIdx) item.copy(selected = true, setAsTopPriority = true) else item
            }
        } else {
            items
        }
    }

    /**
     * 在单事务内提交批量勾选条目（含 TOCTOU updatedAtMillis 二次校验），事务成功后统一调度闹钟
     */
    suspend fun commitBatchPreview(
        items: List<BatchPreviewItem>,
        snapshotMap: Map<String, TodoSnapshotRef>,
        timezone: String
    ): BatchCommitResult {
        val selectedItems = items.filter { it.selected }
        if (selectedItems.isEmpty()) return BatchCommitResult(0, 0, 0)

        val toSchedule = mutableListOf<Pair<Long, Long>>()
        val toCancelNotif = mutableListOf<Long>()
        var created = 0
        var updated = 0
        var skipped = 0
        var topPriorityTaskId: Long? = null

        database.withTransaction {
            val now = System.currentTimeMillis()
            for (item in selectedItems) {
                val draft = item.draft
                val weight = draft.weight.coerceIn(0, 100)
                val rule = RecurrenceRule.sanitize(draft.recurrence)
                val parsedRemind = TimeUtils.parseDateTimeMillis(draft.remindTime, timezone)
                    ?: computeFallbackRemindMillis(weight, timezone, now)
                val parsedDue = TimeUtils.parseDateTimeMillis(draft.dueTime, timezone)
                val cleanTags = TaskEntity.normalizeTags(draft.tags)

                if (draft.normalizedAction == "update" && item.resolvedTargetId != null) {
                    val existing = dao.getTaskById(item.resolvedTargetId)
                    val snap = draft.targetRef?.let { snapshotMap[it] }
                    // TOCTOU 二次校验：若目标已删除、已完成或期间被用户修改，则安全跳过不静默覆盖
                    if (existing == null || existing.status != TaskStatus.TODO ||
                        (snap != null && existing.updatedAtMillis != snap.updatedAtMillis)
                    ) {
                        skipped++
                        continue
                    }

                    val nextRemind = TimeUtils.parseDateTimeMillis(draft.remindTime, timezone)
                        ?: existing.remindAtMillis
                    val mergedNotes = if (draft.notes.isNotBlank()) {
                        if (existing.notes.isBlank()) draft.notes.trim()
                        else if (existing.notes.contains(draft.notes.trim())) existing.notes
                        else "${existing.notes}\n${draft.notes.trim()}"
                    } else existing.notes

                    val mergedTags = if (cleanTags.isNotEmpty()) {
                        TaskEntity.normalizeTags(existing.tagList + draft.tags)
                    } else existing.tags

                    val mergedRule = if (rule != RecurrenceRule.NONE) rule else existing.recurrenceRule
                    val anchorDay = if (mergedRule != RecurrenceRule.NONE) {
                        existing.recurrenceAnchorDay ?: TimeUtils.toLocalDate(nextRemind, timezone).dayOfMonth
                    } else null

                    val remindChanged = nextRemind != existing.remindAtMillis
                    // 严格白名单 patch：绝不覆盖 status / snoozeCount / completedAtMillis；仅当改期时重置 nagCount
                    val patched = existing.copy(
                        title = draft.title.trim().take(24).ifEmpty { existing.title },
                        nextAction = draft.nextAction.trim().ifEmpty { existing.nextAction },
                        notes = mergedNotes,
                        weight = weight,
                        remindAtMillis = nextRemind,
                        dueAtMillis = parsedDue ?: existing.dueAtMillis,
                        isExplicitTime = draft.isExplicitTime || existing.isExplicitTime,
                        nagCount = if (remindChanged) 0 else existing.nagCount,
                        tags = mergedTags,
                        recurrenceRule = mergedRule,
                        seriesId = if (mergedRule != RecurrenceRule.NONE) existing.seriesId ?: UUID.randomUUID().toString() else null,
                        occurrenceAtMillis = if (mergedRule != RecurrenceRule.NONE) existing.occurrenceAtMillis ?: nextRemind else null,
                        recurrenceAnchorDay = anchorDay,
                        updatedAtMillis = now
                    )
                    dao.updateTask(patched)
                    if (draft.subSteps.isNotEmpty()) {
                        val existingSteps = dao.getSubStepsForTask(existing.id)
                        val startOrder = existingSteps.size
                        val appendSteps = draft.subSteps
                            .map { it.trim() }
                            .filter { it.isNotEmpty() && existingSteps.none { s -> s.content == it } }
                            .mapIndexed { i, content ->
                                SubStepEntity(taskId = existing.id, content = content, sortOrder = startOrder + i)
                            }
                        if (appendSteps.isNotEmpty()) dao.insertSubSteps(appendSteps)
                    }
                    toCancelNotif.add(existing.id)
                    toSchedule.add(existing.id to patched.remindAtMillis)
                    if (item.setAsTopPriority) topPriorityTaskId = existing.id
                    updated++
                } else {
                    val anchorDay = if (rule != RecurrenceRule.NONE) {
                        TimeUtils.toLocalDate(parsedRemind, timezone).dayOfMonth
                    } else null
                    val entity = TaskEntity(
                        title = draft.title.trim().take(24).ifEmpty { "未命名备忘" },
                        nextAction = draft.nextAction.trim(),
                        notes = draft.notes.trim(),
                        weight = weight,
                        status = TaskStatus.TODO,
                        remindAtMillis = parsedRemind,
                        dueAtMillis = parsedDue,
                        isExplicitTime = draft.isExplicitTime,
                        tags = cleanTags,
                        recurrenceRule = rule,
                        seriesId = if (rule != RecurrenceRule.NONE) UUID.randomUUID().toString() else null,
                        occurrenceAtMillis = if (rule != RecurrenceRule.NONE) parsedRemind else null,
                        recurrenceAnchorDay = anchorDay,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                    val newId = dao.insertTask(entity)
                    val steps = draft.subSteps.map { it.trim() }.filter { it.isNotEmpty() }
                        .mapIndexed { idx, s -> SubStepEntity(taskId = newId, content = s, sortOrder = idx) }
                    if (steps.isNotEmpty()) dao.insertSubSteps(steps)
                    toSchedule.add(newId to entity.remindAtMillis)
                    if (item.setAsTopPriority) topPriorityTaskId = newId
                    created++
                }
            }
        }

        toCancelNotif.forEach { notificationHelper.cancelNotification(it) }
        toSchedule.forEach { (id, millis) -> scheduler.scheduleTask(id, millis) }
        return BatchCommitResult(created, updated, skipped, topPriorityTaskId)
    }

    /** 读取全部未完成任务，供全局闹钟重建与第一要务静音窗口切换复用 */
    suspend fun getAllTodoTasks(): List<TaskEntity> = dao.getAllTodoTasks()

    /** 手动创建任务 */
    suspend fun createManualTask(
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindAtMillis: Long,
        dueAtMillis: Long?,
        timezone: String,
        tags: List<String> = emptyList(),
        recurrenceRule: String = RecurrenceRule.NONE,
        subSteps: List<String> = emptyList()
    ): Long {
        val now = System.currentTimeMillis()
        val rule = RecurrenceRule.sanitize(recurrenceRule)
        val anchorDay = if (rule != RecurrenceRule.NONE) {
            TimeUtils.toLocalDate(remindAtMillis, timezone).dayOfMonth
        } else null

        val task = TaskEntity(
            title = title.trim(),
            nextAction = nextAction.trim(),
            notes = notes.trim(),
            weight = weight.coerceIn(0, 100),
            status = TaskStatus.TODO,
            remindAtMillis = remindAtMillis,
            dueAtMillis = dueAtMillis,
            isExplicitTime = true,
            tags = TaskEntity.normalizeTags(tags),
            recurrenceRule = rule,
            seriesId = if (rule != RecurrenceRule.NONE) UUID.randomUUID().toString() else null,
            occurrenceAtMillis = if (rule != RecurrenceRule.NONE) remindAtMillis else null,
            recurrenceAnchorDay = anchorDay,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val id = dao.insertTask(task)
        if (subSteps.isNotEmpty()) {
            dao.insertSubSteps(
                subSteps.filter { it.isNotBlank() }.mapIndexed { index, text ->
                    SubStepEntity(taskId = id, content = text.trim(), sortOrder = index)
                }
            )
        }
        scheduler.scheduleTask(id, remindAtMillis)
        return id
    }

    /** 编辑更新任务详情 */
    suspend fun updateTaskDetails(
        taskId: Long,
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindAtMillis: Long,
        dueAtMillis: Long?,
        tags: List<String>,
        recurrenceRule: String,
        timezone: String
    ) {
        val existing = dao.getTaskById(taskId) ?: return
        val remindChanged = existing.remindAtMillis != remindAtMillis
        val rule = RecurrenceRule.sanitize(recurrenceRule)
        val anchorDay = if (rule != RecurrenceRule.NONE) {
            TimeUtils.toLocalDate(remindAtMillis, timezone).dayOfMonth
        } else null

        val updated = existing.copy(
            title = title.trim().ifEmpty { existing.title },
            nextAction = nextAction.trim(),
            notes = notes.trim(),
            weight = weight.coerceIn(0, 100),
            remindAtMillis = remindAtMillis,
            dueAtMillis = dueAtMillis,
            isExplicitTime = if (remindChanged) true else existing.isExplicitTime,
            tags = TaskEntity.normalizeTags(tags),
            recurrenceRule = rule,
            seriesId = if (rule != RecurrenceRule.NONE) existing.seriesId ?: UUID.randomUUID().toString() else null,
            occurrenceAtMillis = if (rule != RecurrenceRule.NONE) {
                if (remindChanged || existing.occurrenceAtMillis == null) remindAtMillis else existing.occurrenceAtMillis
            } else null,
            recurrenceAnchorDay = anchorDay,
            nagCount = if (remindChanged) 0 else existing.nagCount,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.updateTask(updated)
        if (updated.status == TaskStatus.TODO) {
            if (remindChanged) notificationHelper.cancelNotification(taskId)
            scheduler.scheduleTask(taskId, updated.remindAtMillis)
        }
    }

    /**
     * 事务性幂等完成：
     * - 用条件 UPDATE WHERE id=? AND status='TODO' 防止双击重复生成下一期
     * - 周期任务自动生成下一期 TODO（重置子步骤、snoozeCount、nagCount、lifetimeNagCount）
     */
    suspend fun markTaskDone(
        taskId: Long,
        timezone: String,
        holidayDates: Set<String> = emptySet()
    ): DoneResult {
        var result = DoneResult(wasUpdated = false)
        database.withTransaction {
            val existing = dao.getTaskById(taskId) ?: return@withTransaction
            val now = System.currentTimeMillis()
            val affected = dao.markDoneIfTodo(taskId, now)
            if (affected != 1) {
                return@withTransaction
            }

            val rule = RecurrenceRule.sanitize(existing.recurrenceRule)
            if (rule != RecurrenceRule.NONE) {
                val baseAnchor = existing.occurrenceAtMillis ?: existing.remindAtMillis
                val nextAt = TimeUtils.computeNextRecurrenceMillis(
                    baseOccurrenceMillis = baseAnchor,
                    rule = rule,
                    anchorDay = existing.recurrenceAnchorDay,
                    nowMillis = now,
                    zoneIdStr = timezone,
                    holidayDates = holidayDates
                )
                val nextTask = existing.copy(
                    id = 0L,
                    status = TaskStatus.TODO,
                    remindAtMillis = nextAt,
                    occurrenceAtMillis = nextAt,
                    dueAtMillis = null,
                    snoozeCount = 0,
                    nagCount = 0,
                    lifetimeNagCount = 0,
                    completedAtMillis = null,
                    prevOccurrenceId = existing.id,
                    seriesId = existing.seriesId ?: UUID.randomUUID().toString(),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
                val nextId = dao.insertTask(nextTask)
                val oldSteps = dao.getSubStepsForTask(existing.id)
                if (oldSteps.isNotEmpty()) {
                    dao.insertSubSteps(
                        oldSteps.mapIndexed { i, step ->
                            SubStepEntity(taskId = nextId, content = step.content, isDone = false, sortOrder = i)
                        }
                    )
                }
                result = DoneResult(
                    wasUpdated = true,
                    taskTitle = existing.title,
                    nextTaskId = nextId,
                    nextRemindMillis = nextAt,
                    previousTask = existing
                )
            } else {
                result = DoneResult(
                    wasUpdated = true,
                    taskTitle = existing.title,
                    previousTask = existing
                )
            }
        }

        scheduler.cancelTask(taskId)
        notificationHelper.cancelNotification(taskId)
        if (result.nextTaskId != null && result.nextRemindMillis != null) {
            scheduler.scheduleTask(result.nextTaskId!!, result.nextRemindMillis!!)
        }
        return result
    }

    /** 一键无损撤销「标记完成」：恢复原任务状态与原提醒时间，若曾自动生成未改动的下期周期任务则同步清理 */
    suspend fun undoMarkTaskDone(doneResult: DoneResult): Boolean {
        val prev = doneResult.previousTask ?: return false
        var restored = false
        var cancelledNextId: Long? = null
        database.withTransaction {
            val current = dao.getTaskById(prev.id) ?: return@withTransaction
            if (current.status != TaskStatus.DONE) return@withTransaction
            val nextId = doneResult.nextTaskId
            if (nextId != null) {
                val child = dao.getTaskById(nextId)
                if (child != null && child.status == TaskStatus.TODO && child.updatedAtMillis == child.createdAtMillis) {
                    dao.deleteTaskById(child.id)
                    cancelledNextId = child.id
                }
            }
            dao.updateTask(prev.copy(updatedAtMillis = System.currentTimeMillis()))
            restored = true
        }
        cancelledNextId?.let {
            scheduler.cancelTask(it)
            notificationHelper.cancelNotification(it)
        }
        if (restored && prev.status == TaskStatus.TODO) {
            val safeTarget = prev.remindAtMillis.coerceAtLeast(System.currentTimeMillis() + 15_000L)
            scheduler.scheduleTask(prev.id, safeTarget)
        }
        return restored
    }

    /**
     * 安全撤销/恢复待办：
     * - 清空 completedAtMillis
     * - 自动改期到「今日」（remindAtMillis 落入今天剩余窗口内，确保立即出现在今日待办；若有跨日截止时间亦同步调整至今日）
     * - 若该任务曾自动生成下一期且下一期未被用户编辑，则一并删除并取消其闹钟
     */
    suspend fun reopenTask(
        taskId: Long,
        timezone: String = TimeUtils.DEFAULT_TIMEZONE
    ): ReopenResult {
        var nextToCancel: Long? = null
        var keptEdited = false
        var reopenedRemind: Long? = null

        database.withTransaction {
            val task = dao.getTaskById(taskId) ?: return@withTransaction
            if (task.status == TaskStatus.TODO) return@withTransaction
            val now = System.currentTimeMillis()
            val zone = TimeUtils.safeZoneId(timezone)
            val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
            val endOfToday = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val todayLatest = endOfToday - 60_000L
            val nextRemind = if (now < todayLatest) {
                (now + 30 * 60_000L).coerceAtMost(todayLatest)
            } else {
                now + 60_000L
            }
            val adjustedDue = task.dueAtMillis?.let { oldDue ->
                // 仅把已过期的历史硬截止拉到今天，保留未来的硬截止时间不被截断
                if (oldDue < startOfToday) maxOf(todayLatest, now + 60_000L) else oldDue
            }

            val child = dao.getNextOccurrenceByPrevId(taskId)
            if (child != null) {
                val untouched = child.status == TaskStatus.TODO && child.updatedAtMillis == child.createdAtMillis
                if (untouched) {
                    dao.deleteTaskById(child.id)
                    nextToCancel = child.id
                } else {
                    dao.updateTask(child.copy(prevOccurrenceId = null))
                    keptEdited = true
                }
            }

            dao.updateTask(
                task.copy(
                    status = TaskStatus.TODO,
                    remindAtMillis = nextRemind,
                    dueAtMillis = adjustedDue,
                    completedAtMillis = null,
                    nagCount = 0,
                    updatedAtMillis = now
                )
            )
            reopenedRemind = nextRemind
        }

        nextToCancel?.let {
            scheduler.cancelTask(it)
            notificationHelper.cancelNotification(it)
        }
        reopenedRemind?.let {
            scheduler.scheduleTask(taskId, it)
            return ReopenResult(reopened = true, keptEditedNextOccurrence = keptEdited)
        }
        return ReopenResult(reopened = false)
    }

    /** 将单条任务精简归档：仅保留标题、标签、权重与完成时间，清理冗长正文与子步骤 */
    suspend fun archiveTask(taskId: Long) {
        database.withTransaction {
            val task = dao.getTaskById(taskId) ?: return@withTransaction
            val now = System.currentTimeMillis()
            dao.deleteSubStepsForTask(taskId)
            dao.updateTask(
                task.copy(
                    status = TaskStatus.ARCHIVED,
                    nextAction = "",
                    notes = "",
                    dueAtMillis = null,
                    snoozeCount = 0,
                    nagCount = 0,
                    isPinned = false,
                    recurrenceRule = RecurrenceRule.NONE,
                    seriesId = null,
                    occurrenceAtMillis = null,
                    recurrenceAnchorDay = null,
                    prevOccurrenceId = null,
                    completedAtMillis = task.completedAtMillis ?: now,
                    updatedAtMillis = now
                )
            )
        }
        scheduler.cancelTask(taskId)
        notificationHelper.cancelNotification(taskId)
    }

    /** 删除单条任务并返回完整快照，供底部 Snackbar 撤销恢复 */
    suspend fun deleteTaskReturningSnapshot(taskId: Long): TaskWithSubSteps? {
        val snapshot = dao.getTaskWithSubStepsById(taskId) ?: return null
        scheduler.cancelTask(taskId)
        notificationHelper.cancelNotification(taskId)
        dao.deleteTaskById(taskId)
        return snapshot
    }

    /** 从删除快照完整还原任务、子步骤与提醒闹钟（已过期任务平滑顺延 10 秒补响不丢闹钟） */
    suspend fun restoreTaskSnapshot(snapshot: TaskWithSubSteps) {
        database.withTransaction {
            dao.insertTask(snapshot.task)
            if (snapshot.subSteps.isNotEmpty()) {
                dao.insertSubSteps(snapshot.subSteps)
            }
        }
        if (snapshot.task.status == TaskStatus.TODO) {
            val safeTarget = snapshot.task.remindAtMillis.coerceAtLeast(System.currentTimeMillis() + 10_000L)
            scheduler.scheduleTask(snapshot.task.id, safeTarget)
        }
    }

    /** 批量删除多条任务并同步取消对应闹钟与通知 */
    suspend fun deleteTasks(taskIds: Collection<Long>): Int =
        deleteTasksReturningSnapshots(taskIds).size

    /** 批量删除多条任务并返回完整快照列表，供 1-Tap 撤销还原 */
    suspend fun deleteTasksReturningSnapshots(taskIds: Collection<Long>): List<TaskWithSubSteps> {
        val unique = taskIds.distinct()
        if (unique.isEmpty()) return emptyList()
        val snapshots = mutableListOf<TaskWithSubSteps>()
        database.withTransaction {
            unique.forEach { id ->
                dao.getTaskWithSubStepsById(id)?.let { snapshots.add(it) }
                dao.deleteTaskById(id)
            }
        }
        unique.forEach { id ->
            scheduler.cancelTask(id)
            notificationHelper.cancelNotification(id)
        }
        return snapshots
    }

    /** 从批量删除快照完整还原任务、子步骤与闹钟 */
    suspend fun restoreTaskSnapshots(snapshots: List<TaskWithSubSteps>) {
        if (snapshots.isEmpty()) return
        database.withTransaction {
            snapshots.forEach { snap ->
                dao.insertTask(snap.task)
                if (snap.subSteps.isNotEmpty()) {
                    dao.insertSubSteps(snap.subSteps)
                }
            }
        }
        val now = System.currentTimeMillis()
        var overdueIdx = 0
        snapshots.forEach { snap ->
            if (snap.task.status == TaskStatus.TODO) {
                val target = if (snap.task.remindAtMillis > now + 10_000L) {
                    snap.task.remindAtMillis
                } else {
                    overdueIdx += 1
                    now + 10_000L + overdueIdx * 2_000L
                }
                scheduler.scheduleTask(snap.task.id, target)
            }
        }
    }

    /** 将所有「已完成」任务一键精简归档至档案库 */
    suspend fun archiveAllDoneTasks(): Int {
        val now = System.currentTimeMillis()
        var count = 0
        database.withTransaction {
            val doneItems = dao.getAllTasksWithSubSteps().filter { it.task.status == TaskStatus.DONE }
            doneItems.forEach { item ->
                dao.deleteSubStepsForTask(item.task.id)
                dao.updateTask(
                    item.task.copy(
                        status = TaskStatus.ARCHIVED,
                        nextAction = "",
                        notes = "",
                        dueAtMillis = null,
                        snoozeCount = 0,
                        nagCount = 0,
                        isPinned = false,
                        recurrenceRule = RecurrenceRule.NONE,
                        seriesId = null,
                        occurrenceAtMillis = null,
                        recurrenceAnchorDay = null,
                        prevOccurrenceId = null,
                        completedAtMillis = item.task.completedAtMillis ?: now,
                        updatedAtMillis = now
                    )
                )
            }
            count = doneItems.size
        }
        return count
    }

    /** 仅清空当前「已完成」列表（保留档案库中的历史归档） */
    suspend fun clearDoneOnlyTasks(): Int {
        var ids: List<Long> = emptyList()
        var deleted = 0
        database.withTransaction {
            ids = dao.getTaskIdsByStatus(TaskStatus.DONE)
            deleted = dao.deleteTasksByStatus(TaskStatus.DONE)
        }
        ids.forEach { id ->
            scheduler.cancelTask(id)
            notificationHelper.cancelNotification(id)
        }
        return deleted
    }

    /** 清空档案库中的全部已归档记录 */
    suspend fun clearArchivedTasks(): Int {
        return database.withTransaction {
            dao.deleteTasksByStatus(TaskStatus.ARCHIVED)
        }
    }

    /**
     * 将多张卡片合并为一个项目卡：
     * - 保留首张卡 id 作为项目主体（位置稳定），项目权重取各卡最高权重、硬截止取最早值
     * - 每张原卡生成一个标题步骤，其原有子步骤以「↳ 」前缀紧随其后，拆分可精准还原层级
     * - 合并后立即重设闹钟与通知，并返回全部原卡快照供 1-Tap 撤销合并
     */
    suspend fun mergeTasksIntoProject(
        orderedTaskIds: List<Long>,
        projectTitle: String,
        remindAtMillis: Long
    ): ProjectMergeResult? {
        val uniqueOrderedIds = orderedTaskIds.distinct()
        if (uniqueOrderedIds.size < 2) return null
        val now = System.currentTimeMillis()
        var result: ProjectMergeResult? = null
        database.withTransaction {
            val items = uniqueOrderedIds.mapNotNull { dao.getTaskWithSubStepsById(it) }
            if (items.size < 2) return@withTransaction
            val baseItem = items.first()
            val projectId = baseItem.task.id
            val cleanTitle = projectTitle.trim().ifBlank { baseItem.task.title }
            val remind = if (remindAtMillis > 0L) remindAtMillis else items.minOf { it.task.remindAtMillis }
            val allDone = items.all { it.task.status == TaskStatus.DONE }
            val mergedTags = TaskEntity.normalizeTags(items.flatMap { it.task.tagList })
            val mergedNotes = items.mapNotNull { item ->
                item.task.notes.trim().takeIf { it.isNotEmpty() }?.let { note ->
                    if (item.task.id == baseItem.task.id) note
                    else "【${item.task.title.take(10)}】$note"
                }
            }.distinct().joinToString("\n").take(2000)
            val nextActionText = items.firstNotNullOfOrNull {
                it.task.nextAction.trim().takeIf { s -> s.isNotEmpty() }
            }.orEmpty()

            val newSteps = mutableListOf<SubStepEntity>()
            items.forEach { item ->
                newSteps.add(
                    SubStepEntity(
                        taskId = projectId,
                        content = item.task.title,
                        isDone = item.task.status == TaskStatus.DONE,
                        sortOrder = newSteps.size
                    )
                )
                item.subSteps.sortedBy { it.sortOrder }.forEach { child ->
                    val cleanedChild = child.content.removePrefix(PROJECT_CHILD_STEP_PREFIX).trim()
                    newSteps.add(
                        SubStepEntity(
                            taskId = projectId,
                            content = PROJECT_CHILD_STEP_PREFIX + cleanedChild,
                            isDone = child.isDone,
                            sortOrder = newSteps.size
                        )
                    )
                }
            }

            uniqueOrderedIds.forEach { id ->
                scheduler.cancelTask(id)
                notificationHelper.cancelNotification(id)
            }

            val updatedProject = baseItem.task.copy(
                title = cleanTitle,
                nextAction = nextActionText,
                notes = mergedNotes,
                weight = items.maxOf { it.task.weight },
                status = if (allDone) TaskStatus.DONE else TaskStatus.TODO,
                remindAtMillis = remind,
                dueAtMillis = items.mapNotNull { it.task.dueAtMillis }.minOrNull(),
                isExplicitTime = true,
                nagCount = 0,
                recurrenceRule = RecurrenceRule.NONE,
                seriesId = null,
                occurrenceAtMillis = null,
                recurrenceAnchorDay = null,
                completedAtMillis = if (allDone) now else null,
                isPinned = items.any { it.task.isPinned },
                updatedAtMillis = now
            )
            dao.updateTask(updatedProject)
            dao.deleteSubStepsForTask(projectId)
            if (newSteps.isNotEmpty()) dao.insertSubSteps(newSteps)
            items.drop(1).forEach { item ->
                dao.deleteSubStepsForTask(item.task.id)
                dao.deleteTaskById(item.task.id)
            }

            result = ProjectMergeResult(
                projectId = projectId,
                projectTitle = cleanTitle,
                mergedCount = items.size,
                originalSnapshots = items
            )
        }
        val res = result ?: return null
        val finalTask = dao.getTaskById(res.projectId)
        if (finalTask != null && finalTask.status == TaskStatus.TODO) {
            scheduler.scheduleTask(finalTask.id, finalTask.remindAtMillis)
        }
        return res
    }

    /** 撤销合并：删除合并生成的项目结构并按原始 id / 子步骤 / 闹钟无损还原全部原卡 */
    suspend fun restoreTasksBeforeMerge(projectId: Long, snapshots: List<TaskWithSubSteps>) {
        database.withTransaction {
            val cur = dao.getTaskById(projectId)
            if (cur != null) {
                dao.deleteSubStepsForTask(projectId)
                dao.deleteTaskById(projectId)
            }
        }
        scheduler.cancelTask(projectId)
        notificationHelper.cancelNotification(projectId)
        restoreTaskSnapshots(snapshots)
    }

    /**
     * 将项目卡拆回独立卡片：顶级步骤各自成为一张卡片，紧跟的「↳ 」子步骤归入其所属卡片下
     * 首张卡片复用原项目卡 id，其余新建卡片继承项目的统一时间、标签与权重
     */
    suspend fun splitProjectIntoTasks(taskId: Long): Int {
        val now = System.currentTimeMillis()
        val groups = mutableListOf<Triple<String, Boolean, MutableList<Pair<String, Boolean>>>>()
        val affectedIds = mutableListOf<Long>()
        database.withTransaction {
            val item = dao.getTaskWithSubStepsById(taskId) ?: return@withTransaction
            item.orderedSubSteps.forEach { step ->
                val raw = step.content.trimStart()
                if (raw.startsWith(PROJECT_CHILD_STEP_PREFIX) && groups.isNotEmpty()) {
                    val childText = raw.removePrefix(PROJECT_CHILD_STEP_PREFIX).trim()
                    if (childText.isNotEmpty()) {
                        groups.last().third.add(childText to step.isDone)
                    }
                } else {
                    val titleText = raw.trim()
                    if (titleText.isNotEmpty()) {
                        groups.add(Triple(titleText, step.isDone, mutableListOf<Pair<String, Boolean>>()))
                    }
                }
            }
            if (groups.size < 2) {
                groups.clear()
                return@withTransaction
            }
            dao.deleteSubStepsForTask(taskId)
            val baseTask = item.task
            groups.forEachIndexed { idx, g ->
                val status = if (g.second) TaskStatus.DONE else TaskStatus.TODO
                val completedAt = if (g.second) now else null
                val targetId: Long = if (idx == 0) {
                    dao.updateTask(
                        baseTask.copy(
                            title = g.first,
                            status = status,
                            completedAtMillis = completedAt,
                            updatedAtMillis = now
                        )
                    )
                    taskId
                } else {
                    dao.insertTask(
                        TaskEntity(
                            title = g.first,
                            nextAction = "",
                            notes = "",
                            weight = baseTask.weight,
                            status = status,
                            remindAtMillis = baseTask.remindAtMillis,
                            dueAtMillis = baseTask.dueAtMillis,
                            isExplicitTime = baseTask.isExplicitTime,
                            createdAtMillis = now,
                            updatedAtMillis = now,
                            tags = baseTask.tags,
                            recurrenceRule = RecurrenceRule.NONE,
                            completedAtMillis = completedAt
                        )
                    )
                }
                affectedIds.add(targetId)
                if (g.third.isNotEmpty()) {
                    dao.insertSubSteps(
                        g.third.mapIndexed { sIdx, pair ->
                            SubStepEntity(
                                taskId = targetId,
                                content = pair.first,
                                isDone = pair.second,
                                sortOrder = sIdx
                            )
                        }
                    )
                }
            }
        }
        if (affectedIds.size < 2) return 0

        affectedIds.distinct().forEach { id ->
            notificationHelper.cancelNotification(id)
            val t = dao.getTaskById(id)
            if (t != null && t.status == TaskStatus.TODO) {
                scheduler.scheduleTask(id, t.remindAtMillis)
            } else {
                scheduler.cancelTask(id)
            }
        }
        return affectedIds.distinct().size
    }

    /** 顺延指定分钟数（不修改 occurrenceAtMillis，防周期漂移） */
    suspend fun snoozeTaskByMinutes(taskId: Long, minutes: Int) {
        snoozeTaskToTimestamp(taskId, System.currentTimeMillis() + minutes * 60_000L)
    }

    /** 顺延至设定时区的下一个 09:30 */
    suspend fun snoozeTaskToNextMorning930(taskId: Long, timezone: String) {
        snoozeTaskToTimestamp(taskId, TimeUtils.computeNextMorning930(timezone))
    }

    /** 顺延至任意精确时间戳（重置 nagCount = 0，保持 occurrenceAtMillis 不变） */
    suspend fun snoozeTaskToTimestamp(taskId: Long, targetMillis: Long) {
        val task = dao.getTaskById(taskId) ?: return
        val now = System.currentTimeMillis()
        dao.updateTask(
            task.copy(
                status = TaskStatus.TODO,
                remindAtMillis = targetMillis,
                snoozeCount = task.snoozeCount + 1,
                nagCount = 0,
                updatedAtMillis = now
            )
        )
        notificationHelper.cancelNotification(taskId)
        scheduler.scheduleTask(taskId, targetMillis)
    }

    /** 10 分钟高优先级强催（权重提至 95） */
    suspend fun hardUrgeIn10Min(taskId: Long) {
        val task = dao.getTaskById(taskId) ?: return
        val now = System.currentTimeMillis()
        val target = now + 10 * 60_000L
        dao.updateTask(
            task.copy(
                status = TaskStatus.TODO,
                weight = maxOf(task.weight, 95),
                remindAtMillis = target,
                nagCount = 0,
                updatedAtMillis = now
            )
        )
        notificationHelper.cancelNotification(taskId)
        scheduler.scheduleTask(taskId, target)
    }

    /** 切换今日吸顶置顶 */
    suspend fun togglePinTask(taskId: Long): Boolean {
        val task = dao.getTaskById(taskId) ?: return false
        val newPinned = !task.isPinned
        dao.updateTask(task.copy(isPinned = newPinned, updatedAtMillis = System.currentTimeMillis()))
        return newPinned
    }

    /**
     * 傻瓜救场「一键视觉清场」：仅顺延「本应早于明早 9:30、未置顶且不会撞穿今晚硬截止」的低优任务，
     * 杜绝把下周/下月任务误提前到明天，返回 (taskId -> 原提醒时间) 供 5 秒撤销
     */
    suspend fun deferTasksToNextMorning(taskIds: List<Long>, timezone: String): List<Pair<Long, Long>> {
        if (taskIds.isEmpty()) return emptyList()
        val nextMorning = TimeUtils.computeNextMorning930(timezone)
        val safeDueCutoff = nextMorning + 2 * 3_600_000L
        val snapshots = mutableListOf<Pair<Long, Long>>()
        database.withTransaction {
            val now = System.currentTimeMillis()
            for (id in taskIds) {
                val t = dao.getTaskById(id) ?: continue
                if (t.status != TaskStatus.TODO) continue
                // 安全边界：绝不提前远期任务，绝不顺延置顶项或今晚硬截止项
                if (t.isPinned || t.remindAtMillis >= nextMorning) continue
                val due = t.dueAtMillis
                if (due != null && due <= safeDueCutoff) continue
                snapshots.add(t.id to t.remindAtMillis)
                dao.updateTask(
                    t.copy(
                        remindAtMillis = nextMorning,
                        snoozeCount = t.snoozeCount + 1,
                        nagCount = 0,
                        updatedAtMillis = now
                    )
                )
            }
        }
        snapshots.forEach { (id, _) ->
            notificationHelper.cancelNotification(id)
            scheduler.scheduleTask(id, nextMorning)
        }
        return snapshots
    }

    /** 撤销「一键视觉清场」，仅恢复仍处于 TODO 的任务并安全错峰重排已过期闹钟 */
    suspend fun restoreDeferredTasks(originalTimes: List<Pair<Long, Long>>) {
        if (originalTimes.isEmpty()) return
        val restored = mutableListOf<Pair<Long, Long>>()
        database.withTransaction {
            val now = System.currentTimeMillis()
            for ((id, oldRemind) in originalTimes) {
                val t = dao.getTaskById(id) ?: continue
                if (t.status != TaskStatus.TODO) continue
                dao.updateTask(
                    t.copy(
                        remindAtMillis = oldRemind,
                        snoozeCount = (t.snoozeCount - 1).coerceAtLeast(0),
                        updatedAtMillis = now
                    )
                )
                restored.add(id to oldRemind)
            }
        }
        val now = System.currentTimeMillis()
        var overdueIdx = 0
        restored.forEach { (id, oldRemind) ->
            val target = if (oldRemind > now) {
                oldRemind
            } else {
                overdueIdx += 1
                now + overdueIdx * 3_000L
            }
            scheduler.scheduleTask(id, target)
        }
    }

    /**
     * 手把手引导模式「再拆小点」：把 AI 拆出的 2–3 个 30 秒微动作直接插入原任务 sub_steps（Room 单源同步）
     */
    suspend fun insertMicroStepsBefore(
        taskId: Long,
        anchorStepId: Long?,
        newSteps: List<String>
    ) {
        val cleaned = newSteps.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return

        database.withTransaction {
            val existing = dao.getSubStepsForTask(taskId)
            val insertIndex = if (anchorStepId != null) {
                existing.indexOfFirst { it.id == anchorStepId }.takeIf { it >= 0 } ?: 0
            } else {
                0
            }
            val merged = mutableListOf<SubStepEntity>()
            existing.take(insertIndex).forEach { merged.add(it) }
            cleaned.forEach { content ->
                merged.add(SubStepEntity(taskId = taskId, content = content, isDone = false, sortOrder = 0))
            }
            existing.drop(insertIndex).forEach { merged.add(it) }

            dao.deleteSubStepsForTask(taskId)
            dao.insertSubSteps(
                merged.mapIndexed { idx, s -> s.copy(id = 0L, sortOrder = idx) }
            )
            val task = dao.getTaskById(taskId)
            if (task != null) {
                dao.updateTask(task.copy(updatedAtMillis = System.currentTimeMillis()))
            }
        }
    }

    /**
     * 0ms 本地确定性打分器：瞬间选出「救火项（Firefight）」与「热身项（Warmup）」二选一及安全可推迟列表
     * - 救火项复用 TaskWeightEngine 平滑紧迫度 + 置顶/近死线加成，避免陈年低优杂事压过 1 小时后硬截止
     * - 热身项优先从今/逾期近期窗口内挑选易启动任务
     * - 可推迟列表严格限定：非保留、权重<90、非置顶、原提醒早于明早 9:30、且不撞穿硬截止
     */
    fun computeLocalRescuePlan(
        allTasks: List<TaskWithSubSteps>,
        timezone: String = TimeUtils.DEFAULT_TIMEZONE,
        nowMillis: Long = System.currentTimeMillis()
    ): LocalRescuePlan {
        val todos = allTasks.filter { it.task.status == TaskStatus.TODO }
        if (todos.isEmpty()) return LocalRescuePlan(null, null, emptyList())

        val nextMorning = TimeUtils.computeNextMorning930(timezone, nowMillis)
        val safeDueCutoff = nextMorning + 2 * 3_600_000L

        // 卡 A：救火项（融合双轴实时评分 + 硬截止平滑紧迫度 + 置顶）
        val firefight = todos.maxByOrNull { item ->
            val t = item.task
            val dynamicEval = TaskWeightEngine.evaluateTask(item, nowMillis, timezone)
            var score = maxOf(t.weight, dynamicEval) * 10L + dynamicEval * 4L
            if (t.remindAtMillis < nowMillis) {
                val overdueHours = ((nowMillis - t.remindAtMillis) / 3_600_000L).coerceAtMost(24)
                score += 140L + overdueHours * 6L
            }
            val due = t.dueAtMillis
            if (due != null) {
                val hoursToDue = (due - nowMillis) / 3_600_000L
                score += when {
                    hoursToDue <= 0L -> 380L
                    hoursToDue <= 6L -> 300L
                    hoursToDue <= 24L -> 180L
                    hoursToDue <= 48L -> 70L
                    else -> 0L
                }
            }
            if (t.isPinned) score += 120L
            score
        }

        // 卡 B：热身项（排除救火项，优先今日/近期窗口内子步骤少、标题短、易启动的事项）
        val warmupPool = todos
            .filter { it.task.id != firefight?.task?.id }
            .let { rest -> rest.filter { it.task.remindAtMillis < nextMorning }.ifEmpty { rest } }
        val warmup = warmupPool.maxByOrNull { item ->
            val t = item.task
            val undoneSteps = item.subSteps.count { !it.isDone }
            var ease = 500L
            ease -= undoneSteps * 80L
            ease -= (t.title.length + t.nextAction.length).coerceAtMost(80) * 3L
            if (t.weight in 50..88) ease += 120L
            if (t.remindAtMillis < nowMillis) ease += 40L
            ease
        }

        val keepIds = setOfNotNull(firefight?.task?.id, warmup?.task?.id)
        val deferrableIds = todos
            .filter { item ->
                val t = item.task
                t.id !in keepIds &&
                    t.weight < 90 &&
                    !t.isPinned &&
                    t.remindAtMillis < nextMorning &&
                    (t.dueAtMillis == null || t.dueAtMillis > safeDueCutoff)
            }
            .map { it.task.id }

        return LocalRescuePlan(firefight, warmup, deferrableIds)
    }

    suspend fun archiveOverdueLowPriority(): Int {
        val now = System.currentTimeMillis()
        var ids: List<Long> = emptyList()
        var count = 0
        database.withTransaction {
            ids = dao.getOverdueLowPriorityTodoIds(now)
            count = dao.archiveOverdueLowPriorityTasks(now)
        }
        ids.forEach { id ->
            scheduler.cancelTask(id)
            notificationHelper.cancelNotification(id)
        }
        return count
    }

    /** 从所有任务中移除指定标签（大小写不敏感，单事务内批量更新） */
    suspend fun removeTagFromAllTasks(tag: String): Int {
        val target = TaskEntity.sanitizeSingleTag(tag)
        if (target.isEmpty()) return 0
        var affected = 0
        database.withTransaction {
            val now = System.currentTimeMillis()
            val all = dao.getAllTasksWithSubSteps()
            for (item in all) {
                val list = item.task.tagList
                if (list.any { it.equals(target, ignoreCase = true) }) {
                    val updated = list.filterNot { it.equals(target, ignoreCase = true) }.joinToString(",")
                    dao.updateTask(item.task.copy(tags = updated, updatedAtMillis = now))
                    affected++
                }
            }
        }
        return affected
    }

    suspend fun countPendingSubSteps(taskId: Long): Int = dao.countPendingSubSteps(taskId)

    suspend fun toggleSubStep(step: SubStepEntity) {
        database.withTransaction {
            dao.updateSubStep(step.copy(isDone = !step.isDone))
            dao.touchTaskUpdatedAt(step.taskId, System.currentTimeMillis())
        }
    }

    suspend fun markSubStepDone(step: SubStepEntity) {
        if (!step.isDone) {
            database.withTransaction {
                dao.updateSubStep(step.copy(isDone = true))
                dao.touchTaskUpdatedAt(step.taskId, System.currentTimeMillis())
            }
        }
    }

    /** 仅更新任务权重分（不篡改提醒时间、硬截止时间与重复周期） */
    suspend fun updateTaskWeight(taskId: Long, weight: Int) {
        val existing = dao.getTaskById(taskId) ?: return
        val clamped = weight.coerceIn(0, 100)
        if (existing.weight == clamped) return
        dao.updateTask(existing.copy(weight = clamped, updatedAtMillis = System.currentTimeMillis()))
    }

    /** 替换任务全部子步骤（保留用户选择留存的已完成项，并刷新父任务更新时间） */
    suspend fun replaceSubStepsForTask(taskId: Long, steps: List<Pair<String, Boolean>>) {
        database.withTransaction {
            dao.deleteSubStepsForTask(taskId)
            val entities = steps
                .map { (content, isDone) -> content.trim() to isDone }
                .filter { (content, _) -> content.isNotEmpty() }
                .mapIndexed { idx, (content, isDone) ->
                    SubStepEntity(
                        taskId = taskId,
                        content = content,
                        isDone = isDone,
                        sortOrder = idx
                    )
                }
            if (entities.isNotEmpty()) {
                dao.insertSubSteps(entities)
            }
            dao.touchTaskUpdatedAt(taskId, System.currentTimeMillis())
        }
    }

    /**
     * 两段长按拖拽排序后的自动重算（遵循 B 规则：显式时间绝不覆盖）：
     * - 同组局部权重重平衡：当上下邻居同分或仅差 1 分时，在事务内微调相邻权重簇，彻底消除拖完弹回
     * - 弹性时间安全中点：仅在双邻居均为未来且单调递增时插值，严格避开免打扰与硬截止，杜绝 1 分钟后误响
     * - 返回 true 表示任务含显式时间或硬截止，仅重算权重分
     */
    suspend fun reorderTaskWithAutoRecalc(
        taskId: Long,
        aboveTask: TaskEntity?,
        belowTask: TaskEntity?,
        timezone: String = TimeUtils.DEFAULT_TIMEZONE,
        quietConfig: QuietHoursConfig = QuietHoursConfig(enabled = false)
    ): Boolean {
        val now = System.currentTimeMillis()
        var preserveExplicitTime = true
        var finalRemindToSchedule: Long? = null

        database.withTransaction {
            val existing = dao.getTaskById(taskId) ?: return@withTransaction
            preserveExplicitTime = existing.isExplicitTime || existing.dueAtMillis != null

            // 允许跨置顶边界自由拖拽：若目标位置明显跨过 isPinned 分界，则同步更新置顶状态，避免拖完弹回顶部
            val targetPinned = when {
                aboveTask != null && belowTask != null && aboveTask.isPinned == belowTask.isPinned ->
                    aboveTask.isPinned
                aboveTask == null && belowTask != null && belowTask.isPinned ->
                    true
                aboveTask != null && !aboveTask.isPinned ->
                    false
                else -> existing.isPinned
            }

            // 仅与目标置顶组邻居比对权重，避免跨 isPinned 边界平均导致掉位
            val sameGroupAbove = aboveTask?.takeIf { it.isPinned == targetPinned && it.id != existing.id }
            val sameGroupBelow = belowTask?.takeIf { it.isPinned == targetPinned && it.id != existing.id }

            var newWeight = when {
                sameGroupAbove != null && sameGroupBelow != null -> {
                    val hi = maxOf(sameGroupAbove.weight, sameGroupBelow.weight)
                    val lo = minOf(sameGroupAbove.weight, sameGroupBelow.weight)
                    if (hi - lo >= 2) (hi + lo) / 2 else lo
                }
                sameGroupAbove == null && sameGroupBelow != null -> (sameGroupBelow.weight + 4).coerceAtMost(100)
                sameGroupAbove != null && sameGroupBelow == null -> (sameGroupAbove.weight - 4).coerceAtLeast(1)
                else -> existing.weight
            }.coerceIn(1, 100)

            // 检测同分/差 1 分碰撞，若碰撞则在事务内对同组 TODO 做最小幅度局部重平衡
            val needRebalance = when {
                sameGroupAbove != null && sameGroupBelow != null ->
                    sameGroupAbove.weight - sameGroupBelow.weight <= 1
                sameGroupAbove == null && sameGroupBelow != null ->
                    newWeight <= sameGroupBelow.weight
                sameGroupAbove != null && sameGroupBelow == null ->
                    newWeight >= sameGroupAbove.weight
                else -> false
            }

            if (needRebalance) {
                val peers = dao.getAllTasksWithSubSteps()
                    .asSequence()
                    .map { it.task }
                    .filter { it.status == TaskStatus.TODO && it.isPinned == targetPinned && it.id != existing.id }
                    .sortedWith(compareByDescending<TaskEntity> { it.weight }.thenBy { it.remindAtMillis })
                    .toMutableList()

                val insertIdx = when {
                    sameGroupAbove != null -> {
                        val idx = peers.indexOfFirst { it.id == sameGroupAbove.id }
                        if (idx >= 0) idx + 1 else 0
                    }
                    sameGroupBelow != null -> {
                        val idx = peers.indexOfFirst { it.id == sameGroupBelow.id }
                        if (idx >= 0) idx else peers.size
                    }
                    else -> 0
                }.coerceIn(0, peers.size)

                // 以目标槽位为中心构造严格递减权重序列：优先微抬上方、微降下方，仅写回真正改动的条目
                val total = peers.size + 1
                val weights = IntArray(total)
                for (i in 0 until insertIdx) weights[i] = peers[i].weight.coerceIn(1, 100)
                val seedW = when {
                    insertIdx > 0 && insertIdx < peers.size ->
                        ((peers[insertIdx - 1].weight + peers[insertIdx].weight) / 2).coerceIn(1, 100)
                    insertIdx == 0 && peers.isNotEmpty() -> (peers[0].weight + 2).coerceAtMost(100)
                    insertIdx > 0 -> (peers[insertIdx - 1].weight - 2).coerceAtLeast(1)
                    else -> existing.weight.coerceIn(1, 100)
                }
                weights[insertIdx] = seedW
                for (i in insertIdx until peers.size) weights[i + 1] = peers[i].weight.coerceIn(1, 100)

                // 向上确保严格大于：weights[i] >= weights[i+1] + 1
                for (i in insertIdx - 1 downTo 0) {
                    if (weights[i] <= weights[i + 1]) {
                        weights[i] = (weights[i + 1] + 1).coerceAtMost(100)
                    }
                }
                // 向下确保严格小于：weights[i] <= weights[i-1] - 1
                for (i in 1 until total) {
                    if (weights[i] >= weights[i - 1]) {
                        weights[i] = (weights[i - 1] - 1).coerceAtLeast(1)
                    }
                }
                // 若底部触顶 1，反向从底部向上抬升确保插入项仍严保区分度
                for (i in total - 2 downTo 0) {
                    if (weights[i] <= weights[i + 1]) {
                        weights[i] = (weights[i + 1] + 1).coerceAtMost(100)
                    }
                }

                newWeight = weights[insertIdx]
                for (i in 0 until insertIdx) {
                    val p = peers[i]
                    if (p.weight != weights[i]) {
                        dao.updateTask(p.copy(weight = weights[i], updatedAtMillis = now))
                    }
                }
                for (i in insertIdx until peers.size) {
                    val p = peers[i]
                    val targetPeerW = weights[i + 1]
                    if (p.weight != targetPeerW) {
                        dao.updateTask(p.copy(weight = targetPeerW, updatedAtMillis = now))
                    }
                }
            }

            val minSafeFuture = now + 10 * 60_000L
            val newRemindMillis = if (preserveExplicitTime) {
                existing.remindAtMillis
            } else {
                val aboveFuture = sameGroupAbove?.remindAtMillis?.takeIf { it > now }
                val belowFuture = sameGroupBelow?.remindAtMillis?.takeIf { it > now }
                var candidate = when {
                    aboveFuture != null && belowFuture != null && aboveFuture < belowFuture ->
                        (aboveFuture + belowFuture) / 2L
                    sameGroupAbove == null && belowFuture != null ->
                        (belowFuture - 20 * 60_000L).coerceAtLeast(minSafeFuture)
                    sameGroupBelow == null && aboveFuture != null ->
                        aboveFuture + 30 * 60_000L
                    existing.remindAtMillis >= minSafeFuture ->
                        existing.remindAtMillis
                    aboveFuture != null ->
                        aboveFuture + 20 * 60_000L
                    belowFuture != null ->
                        (belowFuture - 20 * 60_000L).coerceAtLeast(minSafeFuture)
                    else -> existing.remindAtMillis
                }
                if (candidate != existing.remindAtMillis) {
                    if (candidate < minSafeFuture) candidate = minSafeFuture
                    if (quietConfig.enabled && TimeUtils.isInQuietHours(candidate, timezone, quietConfig)) {
                        candidate = TimeUtils.nextQuietEndMillis(candidate, timezone, quietConfig)
                    }
                    val due = existing.dueAtMillis
                    if (due != null && due > minSafeFuture && candidate >= due) {
                        candidate = (due - 30 * 60_000L).coerceAtLeast(minSafeFuture)
                    }
                }
                candidate
            }

            val remindChanged = !preserveExplicitTime && newRemindMillis != existing.remindAtMillis
            val updated = existing.copy(
                weight = newWeight,
                isPinned = targetPinned,
                remindAtMillis = newRemindMillis,
                nagCount = if (remindChanged) 0 else existing.nagCount,
                updatedAtMillis = now
            )
            dao.updateTask(updated)
            if (remindChanged && updated.status == TaskStatus.TODO) {
                finalRemindToSchedule = newRemindMillis
            }
        }

        finalRemindToSchedule?.let { target ->
            notificationHelper.cancelNotification(taskId)
            scheduler.scheduleTask(taskId, target)
        }
        return preserveExplicitTime
    }

    /** 一键 AI 智能重排单条落盘补丁 */
    data class AiReorderPatch(
        val taskId: Long,
        val newWeight: Int,
        val newRemindAtMillis: Long,
        val keepExplicitTime: Boolean
    )

    /** 一键 AI 智能重排撤销快照 */
    data class AiReorderUndoSnapshot(
        val taskId: Long,
        val oldWeight: Int,
        val oldRemindAtMillis: Long,
        val oldNagCount: Int,
        val oldIsExplicitTime: Boolean
    )

    /**
     * 事务化批量应用 AI 重排结果（自动更新权重、建议提醒时间与闹钟，返回完整撤销快照）
     */
    suspend fun applyAiReorderBatch(patches: List<AiReorderPatch>): List<AiReorderUndoSnapshot> {
        if (patches.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        val undoSnapshots = mutableListOf<AiReorderUndoSnapshot>()
        val toReschedule = mutableListOf<Pair<Long, Long>>()

        database.withTransaction {
            for (patch in patches) {
                val existing = dao.getTaskById(patch.taskId) ?: continue
                if (existing.status != TaskStatus.TODO) continue
                val clampedWeight = patch.newWeight.coerceIn(1, 100)
                val remindChanged = patch.newRemindAtMillis != existing.remindAtMillis
                if (clampedWeight == existing.weight && !remindChanged) continue

                undoSnapshots.add(
                    AiReorderUndoSnapshot(
                        taskId = existing.id,
                        oldWeight = existing.weight,
                        oldRemindAtMillis = existing.remindAtMillis,
                        oldNagCount = existing.nagCount,
                        oldIsExplicitTime = existing.isExplicitTime
                    )
                )
                val updated = existing.copy(
                    weight = clampedWeight,
                    remindAtMillis = patch.newRemindAtMillis,
                    nagCount = if (remindChanged) 0 else existing.nagCount,
                    isExplicitTime = if (remindChanged) patch.keepExplicitTime else existing.isExplicitTime,
                    updatedAtMillis = now
                )
                dao.updateTask(updated)
                if (remindChanged) {
                    toReschedule.add(existing.id to patch.newRemindAtMillis)
                }
            }
        }

        toReschedule.forEach { (id, targetMillis) ->
            notificationHelper.cancelNotification(id)
            scheduler.scheduleTask(id, targetMillis)
        }
        return undoSnapshots
    }

    /** 一键撤销 AI 重排：事务恢复所有旧权重、旧时间与旧催办次数并重建闹钟 */
    suspend fun restoreAiReorderSnapshots(
        snapshots: List<AiReorderUndoSnapshot>,
        settings: SettingsState
    ): Int {
        if (snapshots.isEmpty()) return 0
        val now = System.currentTimeMillis()
        var restoredCount = 0

        database.withTransaction {
            for (snap in snapshots) {
                val existing = dao.getTaskById(snap.taskId) ?: continue
                if (existing.status != TaskStatus.TODO) continue
                dao.updateTask(
                    existing.copy(
                        weight = snap.oldWeight,
                        remindAtMillis = snap.oldRemindAtMillis,
                        nagCount = snap.oldNagCount,
                        isExplicitTime = snap.oldIsExplicitTime,
                        updatedAtMillis = now
                    )
                )
                restoredCount++
            }
        }

        if (restoredCount > 0) {
            scheduler.rescheduleAllTodo(dao.getAllTodoTasks(), settings)
        }
        return restoredCount
    }

    /** 导出全量本地数据为 JSON 字符串（不含 API Key） */
    suspend fun exportBackupJson(): String {
        val all = dao.getAllTasksWithSubSteps()
        val payload = BackupPayload(
            version = 2,
            exportedAtMillis = System.currentTimeMillis(),
            tasks = all.map { item ->
                val t = item.task
                BackupTaskItem(
                    title = t.title,
                    nextAction = t.nextAction,
                    notes = t.notes,
                    weight = t.weight,
                    status = t.status,
                    remindAtMillis = t.remindAtMillis,
                    dueAtMillis = t.dueAtMillis,
                    isExplicitTime = t.isExplicitTime,
                    snoozeCount = t.snoozeCount,
                    nagCount = t.nagCount,
                    createdAtMillis = t.createdAtMillis,
                    updatedAtMillis = t.updatedAtMillis,
                    tags = t.tags,
                    recurrenceRule = t.recurrenceRule,
                    seriesId = t.seriesId,
                    occurrenceAtMillis = t.occurrenceAtMillis,
                    recurrenceAnchorDay = t.recurrenceAnchorDay,
                    completedAtMillis = t.completedAtMillis,
                    lifetimeNagCount = t.lifetimeNagCount,
                    isPinned = t.isPinned,
                    subSteps = item.orderedSubSteps.map { s ->
                        BackupSubStepItem(s.content, s.isDone, s.sortOrder)
                    }
                )
            }
        )
        return backupJson.encodeToString(payload)
    }

    /** 从 v1/v2 JSON 备份导入任务（事务提交后统一按当前设置安全错峰重排全部 TODO 闹钟） */
    suspend fun importBackupJson(rawJson: String, settings: SettingsState = SettingsState()): Int {
        val payload = backupJson.decodeFromString<BackupPayload>(rawJson)
        val validStatuses = setOf(TaskStatus.TODO, TaskStatus.DONE, TaskStatus.ARCHIVED)

        var count = 0
        database.withTransaction {
            payload.tasks.forEach { item ->
                val rule = RecurrenceRule.sanitize(item.recurrenceRule)
                val safeStatus = if (item.status in validStatuses) item.status else TaskStatus.TODO
                val id = dao.insertTask(
                    TaskEntity(
                        title = item.title,
                        nextAction = item.nextAction,
                        notes = item.notes,
                        weight = item.weight.coerceIn(0, 100),
                        status = safeStatus,
                        remindAtMillis = item.remindAtMillis,
                        dueAtMillis = item.dueAtMillis,
                        isExplicitTime = item.isExplicitTime,
                        snoozeCount = item.snoozeCount,
                        nagCount = item.nagCount,
                        createdAtMillis = item.createdAtMillis,
                        updatedAtMillis = item.updatedAtMillis,
                        tags = TaskEntity.normalizeTags(item.tags.split(",")),
                        recurrenceRule = rule,
                        seriesId = item.seriesId,
                        occurrenceAtMillis = item.occurrenceAtMillis,
                        recurrenceAnchorDay = item.recurrenceAnchorDay,
                        completedAtMillis = item.completedAtMillis,
                        lifetimeNagCount = item.lifetimeNagCount,
                        isPinned = item.isPinned
                    )
                )
                if (item.subSteps.isNotEmpty()) {
                    dao.insertSubSteps(
                        item.subSteps.mapIndexed { idx, s ->
                            SubStepEntity(taskId = id, content = s.content, isDone = s.isDone, sortOrder = idx)
                        }
                    )
                }
                count++
            }
        }
        // 事务成功后按当前时区、免打扰与专心窗口统一错峰重建全部 TODO 闹钟
        scheduler.rescheduleAllTodo(dao.getAllTodoTasks(), settings)
        return count
    }

    private fun mergeDraftPatch(base: AiTaskDraft, incoming: AiTaskDraft): AiTaskDraft = base.copy(
        title = incoming.title.ifBlank { base.title },
        weight = incoming.weight,
        remindTime = incoming.remindTime.ifBlank { base.remindTime },
        dueTime = incoming.dueTime.ifBlank { base.dueTime },
        isExplicitTime = incoming.isExplicitTime || base.isExplicitTime,
        nextAction = incoming.nextAction.ifBlank { base.nextAction },
        subSteps = (base.subSteps + incoming.subSteps).distinct(),
        notes = listOf(base.notes, incoming.notes).filter { it.isNotBlank() }.distinct().joinToString("\n"),
        tags = (base.tags + incoming.tags).distinct(),
        recurrence = if (RecurrenceRule.sanitize(incoming.recurrence) != RecurrenceRule.NONE) {
            incoming.recurrence
        } else base.recurrence
    )

    private fun normalizeForDup(title: String): String =
        title.lowercase().replace(Regex("[\\s\\p{Punct}，。！？、：；“”‘’（）【】]+"), "")

    private fun isLikelyDuplicate(a: String, b: String): Boolean {
        if (a.isBlank() || b.isBlank()) return false
        if (a == b) return true
        if (a.length >= 4 && b.length >= 4 && (a.contains(b) || b.contains(a))) return true
        val bigramsA = a.windowed(2).toSet()
        val bigramsB = b.windowed(2).toSet()
        if (bigramsA.isEmpty() || bigramsB.isEmpty()) return false
        val inter = bigramsA.intersect(bigramsB).size.toFloat()
        val union = bigramsA.union(bigramsB).size.toFloat()
        return (inter / union) >= 0.72f
    }

    /**
     * 批量新建任务端侧智能错峰排期：
     * - 显式时间（isExplicitTime == true）尊重原文，仅登记为已占用时间槽；
     * - 非显式时间任务按权重降序依次分配：若与已有任务时间间隔 < 30 分钟，按权重自动顺延错峰
     *   （死磕 +35m / 重点 +50m / 常规 +60m），并自动避开午休 12:00–13:30 与用户设定的夜间免打扰时段。
     */
    private fun staggerBatchDraftTimes(
        drafts: List<AiTaskDraft>,
        timezone: String,
        quietConfig: QuietHoursConfig
    ): List<AiTaskDraft> {
        if (drafts.size <= 1) return drafts

        val now = System.currentTimeMillis()
        val zone = TimeUtils.safeZoneId(timezone)
        val result = drafts.toMutableList()

        // 按权重降序处理，确保最高优先级任务优先拿到最早的黄金时间段
        val order = drafts.indices.sortedByDescending { drafts[it].weight }
        val occupiedSlots = mutableListOf<Long>()

        for (idx in order) {
            val draft = result[idx]
            val parsed = TimeUtils.parseDateTimeMillis(draft.remindTime, timezone)
                ?: computeFallbackRemindMillis(draft.weight, timezone, now)

            if (draft.isExplicitTime) {
                occupiedSlots.add(parsed)
                continue
            }

            val stepMinutes = when {
                draft.weight >= 90 -> 35L
                draft.weight >= 70 -> 50L
                else -> 60L
            }
            var candidate = alignToActiveWorkSlot(
                millis = parsed,
                zoneIdStr = timezone,
                zone = zone,
                quietConfig = quietConfig
            )

            // 若与同批任意已排定任务间隔小于 30 分钟，则向后顺延错峰
            var guard = 0
            while (occupiedSlots.any { kotlin.math.abs(it - candidate) < 30 * 60_000L } && guard < 24) {
                guard++
                candidate = alignToActiveWorkSlot(
                    millis = candidate + stepMinutes * 60_000L,
                    zoneIdStr = timezone,
                    zone = zone,
                    quietConfig = quietConfig
                )
            }

            occupiedSlots.add(candidate)
            result[idx] = draft.copy(remindTime = TimeUtils.formatDateTime(candidate, timezone))
        }
        return result
    }

    /** 自动避开午休（12:00–13:30）与用户设定的工作日/周末节假日免打扰时段 */
    private fun alignToActiveWorkSlot(
        millis: Long,
        zoneIdStr: String,
        zone: java.time.ZoneId,
        quietConfig: QuietHoursConfig
    ): Long {
        var cur = millis
        repeat(3) {
            if (TimeUtils.isInQuietHours(cur, zoneIdStr, quietConfig)) {
                cur = TimeUtils.nextQuietEndMillis(cur, zoneIdStr, quietConfig)
            }
            val zdt = java.time.Instant.ofEpochMilli(cur).atZone(zone)
            val minuteOfDay = zdt.hour * 60 + zdt.minute
            // 避开午休 12:00–13:30，平滑跳到 14:00
            if (minuteOfDay in (12 * 60) until (13 * 60 + 30)) {
                cur = java.time.ZonedDateTime.of(zdt.toLocalDate(), java.time.LocalTime.of(14, 0), zone)
                    .toInstant()
                    .toEpochMilli()
            }
        }
        return cur
    }

    private fun computeFallbackRemindMillis(weight: Int, timezone: String, now: Long): Long {
        return when {
            weight >= 90 -> now + 30 * 60_000L
            weight >= 70 -> now + 120 * 60_000L
            else -> TimeUtils.computeNextMorning930(timezone, now)
        }
    }
}
