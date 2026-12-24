package com.hemon.taskbrain.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Embedded
import androidx.room.Relation

/**
 * 任务与其关联子步骤的聚合视图
 */
@Immutable
data class TaskWithSubSteps(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val subSteps: List<SubStepEntity> = emptyList()
) {
    /** 按 sortOrder 排序后的子步骤 */
    val orderedSubSteps: List<SubStepEntity>
        get() = subSteps.sortedBy { it.sortOrder }
}
