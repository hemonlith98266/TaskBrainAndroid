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
 * 本地任务与子步骤数据访问接口
 */
@Dao
interface TaskDao {

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY weight DESC, remindAtMillis ASC")
    fun observeAllTasksWithSubSteps(): Flow<List<TaskWithSubSteps>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun observeTaskWithSubSteps(taskId: Long): Flow<TaskWithSubSteps?>

    @Transaction
    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksWithSubSteps(): List<TaskWithSubSteps>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE status = 'TODO' ORDER BY remindAtMillis ASC")
    suspend fun getAllTodoTasks(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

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
