package com.hemon.taskbrain.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 任务状态常量 */
object TaskStatus {
    const val TODO = "TODO"
    const val DONE = "DONE"
    const val ARCHIVED = "ARCHIVED"
}

/**
 * 本地任务主表实体
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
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
    val updatedAtMillis: Long = System.currentTimeMillis()
)
