package it.halimeo.app.data

import android.content.Context
import android.net.Uri
import android.graphics.BitmapFactory
import it.halimeo.app.network.ApiClient
import it.halimeo.app.sync.SyncScheduler
import it.halimeo.app.network.SyncRequest
import it.halimeo.app.network.SocialFeedResponse
import it.halimeo.app.network.SocialComment
import it.halimeo.app.network.SocialFeedEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import it.halimeo.app.network.SocialCommentRequest
import it.halimeo.app.network.SocialCommentResponse
import it.halimeo.app.network.SocialAlbum
import it.halimeo.app.network.SocialAlbumsResponse
import it.halimeo.app.network.AlbumRequest
import it.halimeo.app.network.AlbumEntryRequest
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.util.UUID

class DiaryRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = HaliMeoDatabase.get(appContext).diaryDao()
    private val session = SessionStore(appContext)
    private val socialRepository = SocialRepository(appContext, dao, session)
    private val profileMediaRepository = ProfileMediaRepository(appContext, session)
    private val photoStorage = DiaryPhotoStorage(appContext, session)
    private val syncRepository = DiarySyncRepository(dao, session, photoStorage, socialRepository)
    val entries: Flow<List<DiaryEntry>> = dao.observeAll()





    suspend fun save(title:String, body:String, category:String, date:String, id:String?=null, photoUri:String?=null) {
        val now = System.currentTimeMillis()
        val accountId = session.userId()
        val old = id?.let { dao.get(it) }
        if (old != null && (old.ownerId.isBlank() || old.ownerId != accountId)) {
            throw IllegalStateException("Solo il creatore di questo ricordo può modificarlo.")
        }
        val entryId = old?.id ?: UUID.randomUUID().toString()
        val photoChanged = photoUri != null && photoUri != old?.photoUri
        val removedPhoto = photoUri == "" && old?.photoUri != null
        val storedPhoto = when {
            photoUri == "" -> null
            photoChanged -> withContext(Dispatchers.IO) { photoStorage.importPhoto(photoUri, entryId) }
            else -> old?.photoUri
        }
        dao.upsert(DiaryEntry(
            id=entryId, title=title.trim(), body=body.trim(),
            category=category.trim().ifBlank { "Ricordo" }, memoryDate=date,
            createdAt=old?.createdAt ?: now, updatedAt=now, deletedAt=null,
            syncState="PENDING", photoUri=storedPhoto,
            ownerId=old?.ownerId?.takeIf { it.isNotBlank() } ?: accountId,
            photoUpdatedAt=if (photoChanged || removedPhoto) now else old?.photoUpdatedAt ?: 0L,
            photoDeletedAt=if (removedPhoto) now else if (photoChanged) null else old?.photoDeletedAt,
            photoSyncState=if (photoChanged || removedPhoto) "PENDING" else old?.photoSyncState ?: "SYNCED"
        ))
        // Content-provider reads, bitmap decoding/compression and managed-file cleanup
        // must never execute on the caller (often the main) thread.
        if (photoChanged || removedPhoto) {
            photoStorage.deleteManagedPhoto(old?.photoUri)
        }
    }

    suspend fun delete(id:String) {
        val old=dao.get(id) ?: return
        val accountId = session.userId()
        if (old.ownerId.isBlank() || old.ownerId != accountId) {
            throw IllegalStateException("Solo il creatore di questo ricordo può eliminarlo.")
        }
        val now=System.currentTimeMillis()
        dao.upsert(old.copy(updatedAt=now,deletedAt=now,syncState="PENDING"))
    }

    suspend fun hasPendingChanges(): Boolean = syncRepository.hasPendingChanges()

    suspend fun syncNow() = syncRepository.syncNow()


    suspend fun loadRemotePhotoBytes(entryId: String, maxDimension: Int): ByteArray? = photoStorage.loadRemotePhotoBytes(entryId, maxDimension)

    suspend fun loadSocialFeed(): SocialFeedResponse = socialRepository.loadSocialFeed()

    suspend fun setEntryLiked(entryId: String, liked: Boolean): Map<String, Any> = socialRepository.setEntryLiked(entryId, liked)

    suspend fun addEntryComment(entryId: String, body: String): SocialCommentResponse = socialRepository.addEntryComment(entryId, body)

    suspend fun loadEntryComments(entryId: String): List<SocialComment> = socialRepository.loadEntryComments(entryId)

    suspend fun loadLocalSocialFeed(): List<SocialFeedEntry> = socialRepository.loadLocalSocialFeed()

    suspend fun deleteEntryComment(entryId: String, commentId: String): Map<String, Boolean> = socialRepository.deleteEntryComment(entryId, commentId)

    suspend fun uploadProfilePhoto(uri: String) = profileMediaRepository.uploadProfilePhoto(uri)

    suspend fun loadProfilePhotoBytes(userId: String): ByteArray? = profileMediaRepository.loadProfilePhotoBytes(userId)

    suspend fun currentUserId() = socialRepository.currentUserId()

    suspend fun loadAlbums(): SocialAlbumsResponse = socialRepository.loadAlbums()

    suspend fun loadAlbum(albumId: String) = socialRepository.loadAlbum(albumId)

    suspend fun createAlbum(title: String, description: String = ""): SocialAlbum = socialRepository.createAlbum(title, description)

    suspend fun addEntryToAlbum(albumId: String, entryId: String) = socialRepository.addEntryToAlbum(albumId, entryId)

    suspend fun removeEntryFromAlbum(albumId: String, entryId: String) = socialRepository.removeEntryFromAlbum(albumId, entryId)

    suspend fun allForBackup()=dao.allForBackup()
}
