package com.spiritualdisciplines.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DailyRecord::class,
        PrayerRequest::class,
        MemoryVerse::class,
        JournalEntry::class,
        CachedChapter::class,
        CachedVerse::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "spiritual_disciplines.db"
                )
                .addMigrations(MIGRATION_6_7, MIGRATION_7_8)
                .build()
                INSTANCE = instance
                instance
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_entries_new` (
                        `date` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `journal_entries_new` (`date`, `content`)
                    SELECT `date`, RTRIM(
                        CASE WHEN TRIM(`whatDidIRead`) <> ''
                            THEN 'Receive' || char(10) || `whatDidIRead` || char(10) || char(10)
                            ELSE '' END ||
                        CASE WHEN TRIM(`whatShouldIObey`) <> ''
                            THEN 'Respond' || char(10) || `whatShouldIObey` || char(10) || char(10)
                            ELSE '' END ||
                        CASE WHEN TRIM(`whatShouldIPrayAbout`) <> ''
                            THEN 'Pray' || char(10) || `whatShouldIPrayAbout` || char(10) || char(10)
                            ELSE '' END ||
                        CASE WHEN TRIM(`whatAmIThankfulFor`) <> ''
                            THEN 'Give thanks' || char(10) || `whatAmIThankfulFor`
                            ELSE '' END
                    )
                    FROM `journal_entries`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `journal_entries`")
                db.execSQL("ALTER TABLE `journal_entries_new` RENAME TO `journal_entries`")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `prayer_requests_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `lastPrayedDate` TEXT,
                        `isAnswered` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `prayer_requests_new` (
                        `id`, `title`, `content`, `category`, `lastPrayedDate`,
                        `isAnswered`, `isArchived`
                    )
                    SELECT
                        `id`, `title`, `title`, `category`, `lastPrayedDate`,
                        `isAnswered`, `isArchived`
                    FROM `prayer_requests`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `prayer_requests`")
                db.execSQL("ALTER TABLE `prayer_requests_new` RENAME TO `prayer_requests`")
                db.execSQL(
                    """
                    UPDATE `prayer_requests`
                    SET `title` = CASE
                        WHEN instr(trim(replace(`content`, char(13), '')), char(10)) > 0
                            THEN substr(
                                trim(replace(`content`, char(13), '')),
                                1,
                                instr(trim(replace(`content`, char(13), '')), char(10)) - 1
                            )
                        ELSE trim(replace(`content`, char(13), ''))
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE `prayer_requests`
                    SET `title` = rtrim(substr(`title`, 1, 77)) || '…'
                    WHERE length(`title`) > 80
                    """.trimIndent()
                )
                db.execSQL(
                    "UPDATE `prayer_requests` SET `title` = 'Prayer request' WHERE trim(`title`) = ''"
                )
            }
        }
    }
}
