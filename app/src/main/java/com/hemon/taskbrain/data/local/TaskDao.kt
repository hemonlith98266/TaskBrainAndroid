package com.hemon.taskbrain.data.local

import androidx.room.Dao
import androidx.room.Delete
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

    @Query("SELECT * FROM tasks WHERE status = 'DONE' AND completedAtMillis >= :sinceMillis")
    suspend fun getRecentDoneTasks(sinceMillis: Long): List<TaskEntity>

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

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("SELECT * FROM sub_steps WHERE taskId = :taskId ORDER BY sortOrder ASC")
    suspend fun getSubStepsForTask(taskId: Long): List<SubStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubSteps(steps: List<SubStepEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubStep(step: SubStepEntity): Long

    @Update
    suspend fun updateSubStep(step: SubStepEntity)

    @Query("DELETE FROM sub_steps WHERE id = :stepId")
    suspend fun deleteSubStepById(stepId: Long)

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
