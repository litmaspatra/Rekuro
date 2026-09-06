package com.rekuro.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `monthly_payments` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `trackerId` INTEGER NOT NULL,
                `yearMonth` TEXT NOT NULL,
                `paid` INTEGER NOT NULL,
                `paidAt` INTEGER,
                FOREIGN KEY(`trackerId`) REFERENCES `trackers`(`id`) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_monthly_payments_trackerId_yearMonth` ON `monthly_payments` (`trackerId`, `yearMonth`)")
    }
}

object Migrations {
    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}