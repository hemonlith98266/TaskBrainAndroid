package com.hemon.taskbrain.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 任务状态常量 */
object TaskStatus {
    const val TODO = "TODO"
    const val DONE = "DONE"
    const val ARCHIVED = "ARCHIVED"
}

/** 周期重复规则常量 */
object RecurrenceRule {
    const val NONE = "NONE"
    const val DAILY = "DAILY"
    const val WEEKDAYS = "WEEKDAYS"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"

    fun displayLabel(rule: String): String = when (rule.uppercase()) {
        DAILY -> "每天"
        WEEKDAYS -> "工作日"
        WEEKLY -> "每周"
        MONTHLY -> "每月"
        else -> ""
    }

    fun sanitize(raw: String?): String = when (raw?.trim()?.uppercase()) {
        DAILY -> DAILY
        WEEKDAYS -> WEEKDAYS
        WEEKLY -> WEEKLY
        MONTHLY -> MONTHLY
        else -> NONE
    }
}

/**
 * 本地任务主表实体 (v2)
 * 新增：tags、recurrenceRule、seriesId、occurrenceAtMillis、recurrenceAnchorDay、
 * prevOccurrenceId、completedAtMillis、lifetimeNagCount、isPinned
 */
@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["status", "remindAtMillis"]),
        Index(value = ["status", "dueAtMillis"]),
        Index(value = ["completedAtMillis"])
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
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
    @ColumnInfo(defaultValue = "''")
    val tags: String = "",
    @ColumnInfo(defaultValue = "'NONE'")
    val recurrenceRule: String = RecurrenceRule.NONE,
    val seriesId: String? = null,
    val occurrenceAtMillis: Long? = null,
    val recurrenceAnchorDay: Int? = null,
    val prevOccurrenceId: Long? = null,
    val completedAtMillis: Long? = null,
    @ColumnInfo(defaultValue = "0")
    val lifetimeNagCount: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val isPinned: Boolean = false
) {
    /** 将 0–100 权重映射为 1–5 离散分值，供 Gemini 磁吸滑块与救场打分使用 */
    val priorityScore: Int
        get() = weightToScore(weight)

    /** 解析逗号分隔的标签列表 */
    val tagList: List<String>
        get() = tags.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }

    companion object {
        fun weightToScore(weight: Int): Int = when {
            weight >= 90 -> 5
            weight >= 80 -> 4
            weight >= 68 -> 3
            weight >= 48 -> 2
            else -> 1
        }

        fun scoreToWeight(score: Int): Int = when (score.coerceIn(1, 5)) {
            5 -> 95
            4 -> 85
            3 -> 75
            2 -> 55
            else -> 35
        }

        /** 清洗并规范化标签列表（最多 3 个，单标签 <= 12 字） */
        fun normalizeTags(rawTags: List<String>): String {
            val seen = LinkedHashSet<String>()
            val result = mutableListOf<String>()
            for (tag in rawTags) {
                val cleaned = tag
                    .trim()
                    .removePrefix("#")
                    .replace(Regex("[,，、;；\\s]+"), "")
                    .take(12)
                if (cleaned.isNotEmpty()) {
                    val key = cleaned.lowercase()
                    if (seen.add(key)) {
                        result.add(cleaned)
                        if (result.size >= 3) break
                    }
                }
            }
            return result.joinToString(",")
        }
    }
}
