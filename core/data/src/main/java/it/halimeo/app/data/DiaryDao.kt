package it.halimeo.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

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

