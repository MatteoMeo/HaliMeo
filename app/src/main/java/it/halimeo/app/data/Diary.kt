package it.halimeo.app.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "diary_entries",
    indices = [
        Index(value = ["deletedAt", "memoryDate", "updatedAt"]),
        Index(value = ["syncState", "updatedAt"]),
        Index(value = ["photoSyncState", "photoUpdatedAt"])
    ]
)
data class DiaryEntry(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val category: String = "Ricordo",
    val memoryDate: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val syncState: String = "PENDING",
    val photoUri: String? = null,
    @ColumnInfo(defaultValue = "0") val photoUpdatedAt: Long = 0L,
    val photoDeletedAt: Long? = null,
    @ColumnInfo(defaultValue = "'SYNCED'") val photoSyncState: String = "SYNCED",
    @ColumnInfo(defaultValue = "''") val ownerId: String = "",
    // Retained as a legacy Room column so existing databases upgrade without a destructive migration.
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false
)

const val REMOTE_PHOTO_PREFIX = "remote://"

fun remotePhotoUri(entryId: String, revision: Long): String =
    "$REMOTE_PHOTO_PREFIX$entryId#$revision"

data class DiaryEntryDto(
    val id: String, val title: String, val body: String, val category: String,
    val memoryDate: String, val createdAt: Long, val updatedAt: Long, val deletedAt: Long? = null,
    val photoUpdatedAt: Long = 0L, val photoDeletedAt: Long? = null,
    val ownerId: String = ""
)

fun DiaryEntry.toDto() = DiaryEntryDto(id,title,body,category,memoryDate,createdAt,updatedAt,deletedAt,photoUpdatedAt,photoDeletedAt,ownerId)
fun DiaryEntryDto.toEntity() = DiaryEntry(id,title,body,category,memoryDate,createdAt,updatedAt,deletedAt,"SYNCED",null,photoUpdatedAt,photoDeletedAt,"PENDING",ownerId=ownerId)

@Entity(
    tableName = "pending_social_actions",
    indices = [
        Index(value = ["entryId"]),
        Index(value = ["createdAt"]),
        Index(value = ["accountId", "createdAt"]),
        Index(value = ["entryId", "accountId", "type", "createdAt"])
    ]
)
data class PendingSocialAction(
    @PrimaryKey val id: String,
    val entryId: String,
    val type: String,
    @ColumnInfo(defaultValue = "''") val payload: String = "",
    val createdAt: Long,
    @ColumnInfo(defaultValue = "''") val accountId: String = ""
)

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries WHERE deletedAt IS NULL ORDER BY memoryDate DESC, updatedAt DESC")
    fun observeAll(): Flow<List<DiaryEntry>>
    @Query("SELECT * FROM diary_entries WHERE id=:id LIMIT 1")
    suspend fun get(id: String): DiaryEntry?
    @Query("SELECT * FROM diary_entries WHERE syncState != 'SYNCED' ORDER BY updatedAt")
    suspend fun pending(): List<DiaryEntry>
    @Query("SELECT * FROM diary_entries WHERE photoSyncState != 'SYNCED' ORDER BY photoUpdatedAt")
    suspend fun pendingPhotos(): List<DiaryEntry>
    @Query("UPDATE diary_entries SET photoSyncState='SYNCED' WHERE id=:id AND photoUpdatedAt=:photoUpdatedAt")
    suspend fun markPhotoSynced(id: String, photoUpdatedAt: Long)
    @Query("UPDATE diary_entries SET photoUpdatedAt=:revision, photoDeletedAt=:deletedAt, photoSyncState='SYNCED' WHERE id=:id AND photoUpdatedAt=:expectedRevision")
    suspend fun confirmPhotoRevision(id: String, expectedRevision: Long, revision: Long, deletedAt: Long?)
    @Query("UPDATE diary_entries SET photoUri=:remoteUri, photoUpdatedAt=:revision, photoDeletedAt=NULL, photoSyncState='SYNCED' WHERE id=:id AND photoUpdatedAt=:expectedRevision")
    suspend fun markPhotoUploaded(id: String, expectedRevision: Long, revision: Long, remoteUri: String)
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsert(entry: DiaryEntry)
    @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsertAll(entries: List<DiaryEntry>)
    @Query("UPDATE diary_entries SET syncState='SYNCED' WHERE id=:id AND updatedAt=:updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertSocialAction(action: PendingSocialAction)
    @Query("SELECT * FROM pending_social_actions WHERE accountId=:accountId ORDER BY createdAt ASC")
    suspend fun pendingSocialActions(accountId: String): List<PendingSocialAction>
    @Query("UPDATE pending_social_actions SET accountId=:accountId WHERE accountId=''")
    suspend fun assignLegacySocialActions(accountId: String)
    @Query("DELETE FROM pending_social_actions WHERE id=:id")
    suspend fun deleteSocialAction(id: String)
    @Query("DELETE FROM pending_social_actions WHERE entryId=:entryId AND accountId=:accountId AND type IN ('LIKE','UNLIKE')")
    suspend fun clearPendingLikeActions(entryId: String, accountId: String)
    @Query("SELECT * FROM pending_social_actions WHERE entryId=:entryId AND accountId=:accountId AND type='COMMENT' ORDER BY createdAt ASC")
    suspend fun pendingComments(entryId: String, accountId: String): List<PendingSocialAction>
    @Query("SELECT * FROM diary_entries ORDER BY updatedAt DESC")
    suspend fun allForBackup(): List<DiaryEntry>
}

@Database(entities=[DiaryEntry::class, PendingSocialAction::class], version=8, exportSchema=true)
abstract class HaliMeoDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao
    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE diary_entries ADD COLUMN photoUri TEXT")
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE diary_entries ADD COLUMN photoUpdatedAt INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE diary_entries ADD COLUMN photoDeletedAt INTEGER")
                database.execSQL("ALTER TABLE diary_entries ADD COLUMN photoSyncState TEXT NOT NULL DEFAULT 'SYNCED'")
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE diary_entries ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS pending_social_actions (id TEXT NOT NULL PRIMARY KEY, entryId TEXT NOT NULL, type TEXT NOT NULL, payload TEXT NOT NULL DEFAULT '', createdAt INTEGER NOT NULL)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_pending_social_actions_entryId ON pending_social_actions(entryId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_pending_social_actions_createdAt ON pending_social_actions(createdAt)")
            }
        }
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE diary_entries ADD COLUMN ownerId TEXT NOT NULL DEFAULT ''")
            }
        }
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE pending_social_actions ADD COLUMN accountId TEXT NOT NULL DEFAULT ''")
            }
        }
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE INDEX IF NOT EXISTS index_diary_entries_deletedAt_memoryDate_updatedAt ON diary_entries(deletedAt, memoryDate, updatedAt)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_diary_entries_syncState_updatedAt ON diary_entries(syncState, updatedAt)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_diary_entries_photoSyncState_photoUpdatedAt ON diary_entries(photoSyncState, photoUpdatedAt)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_pending_social_actions_accountId_createdAt ON pending_social_actions(accountId, createdAt)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_pending_social_actions_entryId_accountId_type_createdAt ON pending_social_actions(entryId, accountId, type, createdAt)")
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
