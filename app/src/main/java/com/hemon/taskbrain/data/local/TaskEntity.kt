package com.hemon.taskbrain.data.local

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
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
@Immutable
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

    // Room 构建实体在后台线程执行，在此一次性解析标签，避免筛选/重组时反复 split 分配字符串
    @field:Ignore
    private val parsedTagList: List<String> = run {
        if (tags.isBlank()) {
            emptyList()
        } else {
            tags.split(",").mapNotNull { raw ->
                val clean = raw.trim().removePrefix("#")
                if (clean.isNotEmpty()) clean else null
            }
        }
    }

    @field:Ignore
    private val parsedLowercaseTagSet: Set<String> = parsedTagList.mapTo(HashSet()) { it.lowercase() }

    /** 解析逗号分隔的标签列表（实例内缓存） */
    val tagList: List<String>
        get() = parsedTagList

    /** 小写标签集合：供大小写不敏感的 O(1) 标签筛选直接 contains */
    val lowercaseTagSet: Set<String>
        get() = parsedLowercaseTagSet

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

        private val TAG_INVALID_CHARS_REGEX = Regex("[:|,，、;；\\s]+")

        /** 统一清洗单个标签名（与 SettingsRepository 保持一致，杜绝 : / | 分隔符破坏配色持久化） */
        fun sanitizeSingleTag(raw: String): String =
            raw.trim()
                .removePrefix("#")
                .replace(TAG_INVALID_CHARS_REGEX, "")
                .take(12)

        /** 清洗并规范化标签列表（最多 3 个，单标签 <= 12 字） */
        fun normalizeTags(rawTags: List<String>): String {
            val seen = LinkedHashSet<String>()
            val result = mutableListOf<String>()
            for (tag in rawTags) {
                val cleaned = sanitizeSingleTag(tag)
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
