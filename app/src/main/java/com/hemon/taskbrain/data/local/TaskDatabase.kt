package com.hemon.taskbrain.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * TaskBrain 本地 Room 数据库 (v2)
 * 提供 v1 -> v2 无损迁移，确保老用户覆盖安装后历史任务 100% 保留。
 */
@Database(
    entities = [TaskEntity::class, SubStepEntity::class],
    version = 2,
    exportSchema = false
)
abstract class TaskDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: TaskDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceRule TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN seriesId TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN occurrenceAtMillis INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceAnchorDay INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN prevOccurrenceId INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN completedAtMillis INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN lifetimeNagCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE tasks SET completedAtMillis = updatedAtMillis WHERE status = 'DONE'")
                db.execSQL("UPDATE tasks SET lifetimeNagCount = nagCount WHERE nagCount > 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_status_remindAtMillis ON tasks(status, remindAtMillis)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_status_dueAtMillis ON tasks(status, dueAtMillis)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_completedAtMillis ON tasks(completedAtMillis)")
            }
        }

        fun getInstance(context: Context): TaskDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TaskDatabase::class.java,
                    "taskbrain.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
