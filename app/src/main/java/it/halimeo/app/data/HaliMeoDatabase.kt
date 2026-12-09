package it.halimeo.app.data

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities=[DiaryEntry::class, PendingSocialAction::class], version=8, exportSchema=true)
abstract class HaliMeoDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao
    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN photoUri TEXT")
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN photoUpdatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN photoDeletedAt INTEGER")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN photoSyncState TEXT NOT NULL DEFAULT 'SYNCED'")
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS pending_social_actions (id TEXT NOT NULL PRIMARY KEY, entryId TEXT NOT NULL, type TEXT NOT NULL, payload TEXT NOT NULL DEFAULT '', createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pending_social_actions_entryId ON pending_social_actions(entryId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pending_social_actions_createdAt ON pending_social_actions(createdAt)")
            }
        }
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN ownerId TEXT NOT NULL DEFAULT ''")
            }
        }
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pending_social_actions ADD COLUMN accountId TEXT NOT NULL DEFAULT ''")
            }
        }
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_diary_entries_deletedAt_memoryDate_updatedAt ON diary_entries(deletedAt, memoryDate, updatedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_diary_entries_syncState_updatedAt ON diary_entries(syncState, updatedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_diary_entries_photoSyncState_photoUpdatedAt ON diary_entries(photoSyncState, photoUpdatedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pending_social_actions_accountId_createdAt ON pending_social_actions(accountId, createdAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pending_social_actions_entryId_accountId_type_createdAt ON pending_social_actions(entryId, accountId, type, createdAt)")
            }
        }
        @Volatile private var instance: HaliMeoDatabase? = null
        fun get(context: android.content.Context) = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, HaliMeoDatabase::class.java, "halimeo.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                .build().also { instance=it }
        }
    }
}

