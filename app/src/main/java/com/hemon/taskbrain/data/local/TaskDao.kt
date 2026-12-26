package com.hemon.taskbrain.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 本地任务与子步骤数据访问接口 (v2)
 */
@Dao
interface TaskDao {

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY isPinned DESC, weight DESC, remindAtMillis ASC")
    fun observeAllTasksWithSubSteps(): Flow<List<TaskWithSubSteps>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun observeTaskWithSubSteps(taskId: Long): Flow<TaskWithSubSteps?>

    @Transaction
    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksWithSubSteps(): List<TaskWithSubSteps>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskWithSubStepsById(taskId: Long): TaskWithSubSteps?

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE prevOccurrenceId = :prevId LIMIT 1")
    suspend fun getNextOccurrenceByPrevId(prevId: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE status = 'TODO' ORDER BY isPinned DESC, remindAtMillis ASC")
    suspend fun getAllTodoTasks(): List<TaskEntity>

    @Query("SELECT id FROM tasks WHERE status = :status")
    suspend fun getTaskIdsByStatus(status: String): List<Long>

    @Query("DELETE FROM tasks WHERE status = :status")
    suspend fun deleteTasksByStatus(status: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    /** 幂等条件完成：仅当仍为 TODO 时置为 DONE 并写入 completedAtMillis，返回影响行数 */
    @Query(
        """
        UPDATE tasks
        SET status = 'DONE', completedAtMillis = :nowMillis, updatedAtMillis = :nowMillis
        WHERE id = :taskId AND status = 'TODO'
        """
    )
    suspend fun markDoneIfTodo(taskId: Long, nowMillis: Long): Int

    /** 原子递增催办次数：仅当任务仍为 TODO 且未被并发修改时才生效，防止广播覆盖用户刚做的完成/延后/编辑 */
    @Query(
        """
        UPDATE tasks
        SET nagCount = nagCount + 1, lifetimeNagCount = lifetimeNagCount + 1, updatedAtMillis = :nowMillis
        WHERE id = :taskId AND status = 'TODO' AND updatedAtMillis = :expectedUpdatedAt
        """
    )
    suspend fun incrementNagIfTodoUnchanged(taskId: Long, expectedUpdatedAt: Long, nowMillis: Long): Int

    @Query("UPDATE tasks SET updatedAtMillis = :nowMillis WHERE id = :taskId")
    suspend fun touchTaskUpdatedAt(taskId: Long, nowMillis: Long)

    @Query("SELECT COUNT(*) FROM sub_steps WHERE taskId = :taskId AND isDone = 0")
    suspend fun countPendingSubSteps(taskId: Long): Int

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("SELECT * FROM sub_steps WHERE taskId = :taskId ORDER BY sortOrder ASC")
    suspend fun getSubStepsForTask(taskId: Long): List<SubStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubSteps(steps: List<SubStepEntity>)

    @Update
    suspend fun updateSubStep(step: SubStepEntity)

    @Query("DELETE FROM sub_steps WHERE taskId = :taskId")
    suspend fun deleteSubStepsForTask(taskId: Long)

    /** 一键归档已过期且低优（weight < 70）的 TODO 任务 */
    @Query(
        """
        UPDATE tasks
        SET status = 'ARCHIVED', updatedAtMillis = :nowMillis
        WHERE status = 'TODO' AND weight < 70 AND remindAtMillis < :nowMillis
        """
    )
    suspend fun archiveOverdueLowPriorityTasks(nowMillis: Long): Int

    @Query("SELECT id FROM tasks WHERE status = 'TODO' AND weight < 70 AND remindAtMillis < :nowMillis")
    suspend fun getOverdueLowPriorityTodoIds(nowMillis: Long): List<Long>
}
