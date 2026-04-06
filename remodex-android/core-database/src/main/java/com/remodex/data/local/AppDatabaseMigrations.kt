package com.remodex.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object AppDatabaseMigrations {
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `change_sets` (
                    `id` TEXT NOT NULL,
                    `thread_id` TEXT NOT NULL,
                    `turn_id` TEXT NOT NULL,
                    `assistant_message_id` TEXT,
                    `repo_root` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `finalized_at` INTEGER,
                    `status` TEXT NOT NULL,
                    `source` TEXT NOT NULL,
                    `forward_patch` TEXT NOT NULL,
                    `inverse_patch` TEXT,
                    `patch_hash` TEXT NOT NULL,
                    `file_changes_json` TEXT,
                    `unsupported_reasons_json` TEXT,
                    `reverted_at` INTEGER,
                    `revert_attempted_at` INTEGER,
                    `last_revert_error` TEXT,
                    `fallback_patch_count` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`thread_id`) REFERENCES `threads`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_change_sets_thread_id_created_at` ON `change_sets` (`thread_id`, `created_at`)"
            )
            database.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_change_sets_turn_id` ON `change_sets` (`turn_id`)"
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_change_sets_assistant_message_id` ON `change_sets` (`assistant_message_id`)"
            )
        }
    }
}
