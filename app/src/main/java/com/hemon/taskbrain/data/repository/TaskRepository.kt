package com.hemon.taskbrain.data.repository

import com.hemon.taskbrain.ai.AiTaskDraft
import com.hemon.taskbrain.ai.ExistingTaskBrief
import com.hemon.taskbrain.data.local.SubStepEntity
import com.hemon.taskbrain.data.local.TaskDao
import com.hemon.taskbrain.data.local.TaskEntity
import com.hemon.taskbrain.data.local.TaskStatus
import com.hemon.taskbrain.data.local.TaskWithSubSteps
import com.hemon.taskbrain.reminder.NotificationHelper
import com.hemon.taskbrain.reminder.ReminderScheduler
import com.hemon.taskbrain.util.TimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val tasks: List<BackupTaskItem> = emptyList()
)

@Serializable
data class BackupTaskItem(
    val title: String,
    val nextAction: String = "",
    val notes: String = "",
    val weight: Int = 70,
    val status: String = TaskStatus.TODO,
    val remindAtMillis: Long,
    val dueAtMillis: Long? = null,
    val isExplicitTime: Boolean = false,
    val snoozeCount: Int = 0,
    val nagCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val subSteps: List<BackupSubStepItem> = emptyList()
)

@Serializable
data class BackupSubStepItem(
    val content: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0
)

/**
 * 本地任务核心仓库：协调 Room 持久化、AlarmManager 闹钟与通知状态保持强一致
 */
class TaskRepository(
    private val dao: TaskDao,
    private val scheduler: ReminderScheduler,
    private val notificationHelper: NotificationHelper
) {

    private val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val allTasksFlow: Flow<List<TaskWithSubSteps>> = dao.observeAllTasksWithSubSteps()

    fun observeTask(taskId: Long): Flow<TaskWithSubSteps?> = dao.observeTaskWithSubSteps(taskId)

    /** 获取传给 AI 做语义查重的精简未完成任务列表 */
    suspend fun getExistingTodoBriefs(timezone: String): List<ExistingTaskBrief> {
        return dao.getAllTodoTasks().map { task ->
            ExistingTaskBrief(
                id = task.id,
                title = task.title,
                remindTime = TimeUtils.formatDateTime(task.remindAtMillis, timezone)
            )
        }
    }

    /**
     * 将 AI 解析草稿落库（自动区分 create 与 update 语义合并），并立即注册精准闹钟。
     * @return Pair(任务ID, 是否为合并更新)
     */
    suspend fun saveAiDraft(draft: AiTaskDraft, timezone: String): Pair<Long, Boolean> {
        val now = System.currentTimeMillis()
        val weight = draft.weight.coerceIn(0, 100)
        val parsedRemind = TimeUtils.parseDateTimeMillis(draft.remindTime, timezone)
            ?: computeFallbackRemindMillis(weight, timezone, now)
        val parsedDue = TimeUtils.parseDateTimeMillis(draft.dueTime, timezone)

        val targetId = draft.targetTaskId
        val isUpdate = draft.operation.equals("update", ignoreCase = true) && targetId != null
        val existing = if (isUpdate) dao.getTaskById(targetId!!) else null

        if (existing != null) {
            val merged = existing.copy(
                title = draft.title.trim().take(24).ifEmpty { existing.title },
                nextAction = draft.nextAction.trim().ifEmpty { existing.nextAction },
                notes = draft.notes.trim().ifEmpty { existing.notes },
                weight = weight,
                status = TaskStatus.TODO,
                remindAtMillis = parsedRemind,
                dueAtMillis = parsedDue ?: existing.dueAtMillis,
                isExplicitTime = draft.isExplicitTime,
                nagCount = 0,
                updatedAtMillis = now
            )
            dao.updateTask(merged)
            if (draft.subSteps.isNotEmpty()) {
                dao.deleteSubStepsForTask(existing.id)
                dao.insertSubSteps(
                    draft.subSteps.filter { it.isNotBlank() }.mapIndexed { idx, step ->
                        SubStepEntity(taskId = existing.id, content = step.trim(), sortOrder = idx)
                    }
                )
            }
            notificationHelper.cancelNotification(existing.id)
            scheduler.scheduleTask(existing.id, merged.remindAtMillis)
            return existing.id to true
        }

        val entity = TaskEntity(
            title = draft.title.trim().take(24),
            nextAction = draft.nextAction.trim(),
            notes = draft.notes.trim(),
            weight = weight,
            status = TaskStatus.TODO,
            remindAtMillis = parsedRemind,
            dueAtMillis = parsedDue,
            isExplicitTime = draft.isExplicitTime,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val newId = dao.insertTask(entity)
        val steps = draft.subSteps.filter { it.isNotBlank() }.mapIndexed { idx, step ->
            SubStepEntity(taskId = newId, content = step.trim(), sortOrder = idx)
        }
        if (steps.isNotEmpty()) {
            dao.insertSubSteps(steps)
        }
        scheduler.scheduleTask(newId, entity.remindAtMillis)
        return newId to false
    }

    /** 手动创建任务 */
    suspend fun createManualTask(
        title: String,
        nextAction: String,
        notes: String,
        weight: Int,
        remindAtMillis: Long,
        dueAtMillis: Long?,
        subSteps: List<String> = emptyList()
    ): Long {
        val now = System.currentTimeMillis()
        val task = TaskEntity(
            title = title.trim(),
            nextAction = nextAction.trim(),
            notes = notes.trim(),
            weight = weight.coerceIn(0, 100),
            status = TaskStatus.TODO,
            remindAtMillis = remindAtMillis,
            dueAtMillis = dueAtMillis,
            isExplicitTime = true,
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
        dueAtMillis: Long?
    ) {
        val existing = dao.getTaskById(taskId) ?: return
        val remindChanged = existing.remindAtMillis != remindAtMillis
        val updated = existing.copy(
            title = title.trim().ifEmpty { existing.title },
            nextAction = nextAction.trim(),
            notes = notes.trim(),
            weight = weight.coerceIn(0, 100),
            remindAtMillis = remindAtMillis,
            dueAtMillis = dueAtMillis,
            nagCount = if (remindChanged) 0 else existing.nagCount,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.updateTask(updated)
        if (updated.status == TaskStatus.TODO) {
            if (remindChanged) {
                notificationHelper.cancelNotification(taskId)
            }
            scheduler.scheduleTask(taskId, updated.remindAtMillis)
        }
    }

    /** 标记任务完成并取消闹钟与通知 */
    suspend fun markTaskDone(taskId: Long) {
        val task = dao.getTaskById(taskId) ?: return
        dao.updateTask(
            task.copy(
                status = TaskStatus.DONE,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        scheduler.cancelTask(taskId)
        notificationHelper.cancelNotification(taskId)
    }

    /** 将已完成或已归档任务重新激活为待办 */
    suspend fun reopenTask(taskId: Long) {
        val task = dao.getTaskById(taskId) ?: return
        val now = System.currentTimeMillis()
        val nextRemind = if (task.remindAtMillis > now) task.remindAtMillis else now + 30 * 60_000L
        dao.updateTask(
            task.copy(
                status = TaskStatus.TODO,
                remindAtMillis = nextRemind,
                nagCount = 0,
                updatedAtMillis = now
            )
        )
        scheduler.scheduleTask(taskId, nextRemind)
    }

    /** 归档任务 */
    suspend fun archiveTask(taskId: Long) {
        val task = dao.getTaskById(taskId) ?: return
        dao.updateTask(
            task.copy(
                status = TaskStatus.ARCHIVED,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        scheduler.cancelTask(taskId)
        notificationHelper.cancelNotification(taskId)
    }

    /** 永久删除任务 */
    suspend fun deleteTask(taskId: Long) {
        scheduler.cancelTask(taskId)
        notificationHelper.cancelNotification(taskId)
        dao.deleteTaskById(taskId)
    }

    /** 顺延指定分钟数（重置 nagCount = 0） */
    suspend fun snoozeTaskByMinutes(taskId: Long, minutes: Int) {
        val task = dao.getTaskById(taskId) ?: return
        val now = System.currentTimeMillis()
        val nextMillis = now + minutes * 60_000L
        dao.updateTask(
            task.copy(
                status = TaskStatus.TODO,
                remindAtMillis = nextMillis,
                snoozeCount = task.snoozeCount + 1,
                nagCount = 0,
                updatedAtMillis = now
            )
        )
        notificationHelper.cancelNotification(taskId)
        scheduler.scheduleTask(taskId, nextMillis)
    }

    /** 顺延至设定时区的下一个 09:30（重置 nagCount = 0） */
    suspend fun snoozeTaskToNextMorning930(taskId: Long, timezone: String) {
        val task = dao.getTaskById(taskId) ?: return
        val now = System.currentTimeMillis()
        val nextMillis = TimeUtils.computeNextMorning930(timezone, now)
        dao.updateTask(
            task.copy(
                status = TaskStatus.TODO,
                remindAtMillis = nextMillis,
                snoozeCount = task.snoozeCount + 1,
                nagCount = 0,
                updatedAtMillis = now
            )
        )
        notificationHelper.cancelNotification(taskId)
        scheduler.scheduleTask(taskId, nextMillis)
    }

    /** 一键归档所有已过期且低优（权重 < 70）的待办任务 */
    suspend fun archiveOverdueLowPriority(): Int {
        val now = System.currentTimeMillis()
        val ids = dao.getOverdueLowPriorityTodoIds(now)
        ids.forEach { id ->
            scheduler.cancelTask(id)
            notificationHelper.cancelNotification(id)
        }
        return dao.archiveOverdueLowPriorityTasks(now)
    }

    /** 切换子步骤勾选状态 */
    suspend fun toggleSubStep(step: SubStepEntity) {
        dao.updateSubStep(step.copy(isDone = !step.isDone))
    }

    /** 添加子步骤 */
    suspend fun addSubStep(taskId: Long, content: String, sortOrder: Int) {
        if (content.isBlank()) return
        dao.insertSubStep(SubStepEntity(taskId = taskId, content = content.trim(), sortOrder = sortOrder))
    }

    /** 删除子步骤 */
    suspend fun deleteSubStep(stepId: Long) {
        dao.deleteSubStepById(stepId)
    }

    /** 导出全量本地数据为 JSON 字符串 */
    suspend fun exportBackupJson(): String {
        val all = dao.getAllTasksWithSubSteps()
        val payload = BackupPayload(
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
                    subSteps = item.orderedSubSteps.map { s ->
                        BackupSubStepItem(s.content, s.isDone, s.sortOrder)
                    }
                )
            }
        )
        return backupJson.encodeToString(payload)
    }

    /** 从 JSON 备份导入任务（追加恢复并重建待办闹钟） */
    suspend fun importBackupJson(rawJson: String): Int {
        val payload = backupJson.decodeFromString<BackupPayload>(rawJson)
        var count = 0
        payload.tasks.forEach { item ->
            val id = dao.insertTask(
                TaskEntity(
                    title = item.title,
                    nextAction = item.nextAction,
                    notes = item.notes,
                    weight = item.weight.coerceIn(0, 100),
                    status = item.status,
                    remindAtMillis = item.remindAtMillis,
                    dueAtMillis = item.dueAtMillis,
                    isExplicitTime = item.isExplicitTime,
                    snoozeCount = item.snoozeCount,
                    nagCount = item.nagCount,
                    createdAtMillis = item.createdAtMillis,
                    updatedAtMillis = item.updatedAtMillis
                )
            )
            if (item.subSteps.isNotEmpty()) {
                dao.insertSubSteps(
                    item.subSteps.mapIndexed { idx, s ->
                        SubStepEntity(
                            taskId = id,
                            content = s.content,
                            isDone = s.isDone,
                            sortOrder = idx
                        )
                    }
                )
            }
            if (item.status == TaskStatus.TODO) {
                scheduler.scheduleTask(id, item.remindAtMillis)
            }
            count += 1
        }
        return count
    }

    /** 当 AI 未返回有效 remind_time 时的本地兜底排期 */
    private fun computeFallbackRemindMillis(weight: Int, timezone: String, now: Long): Long {
        return when {
            weight >= 90 -> now + 30 * 60_000L
            weight >= 70 -> now + 120 * 60_000L
            else -> TimeUtils.computeNextMorning930(timezone, now)
        }
    }
}
