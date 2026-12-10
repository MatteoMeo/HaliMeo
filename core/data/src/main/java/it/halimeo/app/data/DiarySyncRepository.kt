package it.halimeo.app.data

import android.net.Uri
import it.halimeo.app.network.ApiClient
import it.halimeo.app.network.SyncRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

/**
 * Coordinates the offline-first synchronization transaction for diary text and photos.
 * Social outbox replay is delegated to SocialRepository after parent records are confirmed.
 */
internal class DiarySyncRepository(
    private val dao: DiaryDao,
    private val session: SessionStore,
    private val photoStorage: DiaryPhotoStorage,
    private val socialRepository: SocialRepository
) {
    suspend fun hasPendingChanges(): Boolean {
        val accountId = session.userId()
        dao.assignLegacySocialActions(accountId)
        return dao.pending().any { it.ownerId.isBlank() || it.ownerId == accountId } ||
            dao.pendingPhotos().any { it.ownerId.isBlank() || it.ownerId == accountId } ||
            dao.pendingSocialActions(accountId).isNotEmpty()
    }

    suspend fun syncNow() {
        val token = session.token() ?: return
        val accountId = session.userId()
        val auth = "Bearer $token"
        val api = ApiClient.api

        // Ensure every photo mutation has its parent entry on the server first.
        // A photo can remain pending after its text row was marked SYNCED (for example
        // after a transient upload failure or a server database reset).
        val pending = dao.pending().map { entry ->
            if (entry.ownerId.isBlank()) entry.copy(ownerId = accountId) else entry
        }.filter { it.ownerId == accountId }
        if (pending.isNotEmpty()) dao.upsertAll(pending)
        val pendingPhotoEntries = dao.pendingPhotos().map { entry ->
            if (entry.ownerId.isBlank()) entry.copy(ownerId = accountId) else entry
        }.filter { it.ownerId == accountId && it.deletedAt == null }
        if (pendingPhotoEntries.isNotEmpty()) dao.upsertAll(pendingPhotoEntries)
        val metadataToSync = (pending + pendingPhotoEntries).distinctBy { it.id }
        val response = api.sync(auth, SyncRequest(metadataToSync.map { it.toDto() }))
        val remoteById = response.changes.associateBy { it.id }
        for (dto in response.changes) {
            val local = dao.get(dto.id)
            val localTextIsNewer = local != null && local.ownerId == accountId &&
                dto.ownerId == accountId && local.updatedAt > dto.updatedAt
            val remotePhotoIsNewer = dto.photoUpdatedAt > (local?.photoUpdatedAt ?: 0L)
            val serverPhotoUri = if (dto.photoUpdatedAt > 0L && dto.photoDeletedAt == null) {
                remotePhotoUri(dto.id, dto.photoUpdatedAt)
            } else null

            // Previously downloaded server photos are migrated to a lightweight remote
            // reference. Pending local uploads are deliberately kept on-device until sent.
            if (localTextIsNewer && !remotePhotoIsNewer && local != null) {
                val hasPendingLocalDeletion = local.photoUri == null && local.photoDeletedAt != null
                val hasNoPendingLocalFile = local.photoUri.isNullOrBlank() ||
                    local.photoUri.startsWith(REMOTE_PHOTO_PREFIX)
                if (!hasPendingLocalDeletion &&
                    (local.photoSyncState == "SYNCED" || hasNoPendingLocalFile) &&
                    (local.photoUri != serverPhotoUri || local.photoSyncState != "SYNCED")
                ) {
                    photoStorage.deleteManagedPhoto(local.photoUri)
                    dao.upsert(local.copy(
                        ownerId = dto.ownerId,
                        photoUri = serverPhotoUri,
                        photoUpdatedAt = maxOf(dto.photoUpdatedAt, local.photoUpdatedAt),
                        photoDeletedAt = dto.photoDeletedAt ?: local.photoDeletedAt,
                        photoSyncState = "SYNCED"
                    ))
                }
                continue
            }

            val keepPendingLocalPhoto = local != null &&
                local.ownerId == accountId && dto.ownerId == accountId &&
                !remotePhotoIsNewer &&
                local.photoSyncState != "SYNCED" &&
                !local.photoUri.isNullOrBlank() &&
                !local.photoUri.startsWith(REMOTE_PHOTO_PREFIX)
            val merged = if (localTextIsNewer && local != null) local.copy(
                ownerId = dto.ownerId,
                photoUri = if (keepPendingLocalPhoto) local.photoUri else serverPhotoUri,
                photoUpdatedAt = maxOf(dto.photoUpdatedAt, local.photoUpdatedAt),
                photoDeletedAt = if (remotePhotoIsNewer) dto.photoDeletedAt else local.photoDeletedAt,
                photoSyncState = if (keepPendingLocalPhoto) local.photoSyncState else "SYNCED"
            ) else dto.toEntity().copy(
                photoUri = if (keepPendingLocalPhoto) local?.photoUri else serverPhotoUri,
                photoUpdatedAt = maxOf(dto.photoUpdatedAt, local?.photoUpdatedAt ?: 0L),
                photoDeletedAt = if (remotePhotoIsNewer) dto.photoDeletedAt else local?.photoDeletedAt,
                photoSyncState = if (keepPendingLocalPhoto) local?.photoSyncState ?: "PENDING" else "SYNCED"
            )
            if (!keepPendingLocalPhoto) photoStorage.deleteManagedPhoto(local?.photoUri)
            dao.upsert(merged)
        }
        pending.forEach { entry ->
            val remote = remoteById[entry.id]
            if (remote != null && remote.updatedAt >= entry.updatedAt) dao.markSynced(entry.id, entry.updatedAt)
        }

        // Upload or propagate a photo deletion only after the sync response confirms
        // that the parent entry is present remotely. Avoid opaque 404s from /photo.
        for (entry in dao.pendingPhotos().filter { it.ownerId == accountId }) {
            if (entry.deletedAt != null) continue
            if (!remoteById.containsKey(entry.id)) {
                throw IllegalStateException("Il ricordo non è stato confermato dal server: foto non caricata.")
            }
            if (entry.photoDeletedAt != null && (entry.photoUri == null || entry.photoUpdatedAt == entry.photoDeletedAt)) {
                val result = api.deletePhoto(auth, entry.id, entry.photoUpdatedAt)
                if (result["ignored"] == true) dao.markPhotoSynced(entry.id, entry.photoUpdatedAt)
                else {
                    val confirmed = (result["photoDeletedAt"] as? Number)?.toLong() ?: entry.photoUpdatedAt
                    dao.confirmPhotoRevision(entry.id, entry.photoUpdatedAt, confirmed, confirmed)
                }
                continue
            }
            val localUri = entry.photoUri ?: continue
            val file = File(Uri.parse(localUri).path ?: "")
            if (!file.isFile) continue // Keep pending; the next WorkManager retry can recover.
            val mime = when (file.extension.lowercase()) {
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "application/octet-stream"
            }
            val body = file.asRequestBody(mime.toMediaType())
            val part = MultipartBody.Part.createFormData("photo", file.name, body)
            val result = api.uploadPhoto(auth, entry.id, entry.photoUpdatedAt, part)
            if (result["ignored"] == true) {
                val confirmed = (result["photoUpdatedAt"] as? Number)?.toLong()
                if (confirmed != null && confirmed >= entry.photoUpdatedAt) {
                    dao.markPhotoUploaded(entry.id, entry.photoUpdatedAt, confirmed, remotePhotoUri(entry.id, confirmed))
                    photoStorage.deleteManagedPhoto(localUri)
                } else {
                    dao.markPhotoSynced(entry.id, entry.photoUpdatedAt)
                }
            } else {
                val confirmed = (result["photoUpdatedAt"] as? Number)?.toLong() ?: entry.photoUpdatedAt
                dao.markPhotoUploaded(entry.id, entry.photoUpdatedAt, confirmed, remotePhotoUri(entry.id, confirmed))
                photoStorage.deleteManagedPhoto(localUri)
            }
        }

        // Remote photos are not prefetched or persisted. Their image bytes are requested
        // only when a visible diary item needs them, and kept in the in-memory bitmap cache.
        for (dto in response.changes) {
            val local = dao.get(dto.id) ?: continue
            val deletedAt = dto.photoDeletedAt ?: continue
            if (deletedAt >= local.photoUpdatedAt) {
                photoStorage.deleteManagedPhoto(local.photoUri)
                dao.upsert(local.copy(photoUri = null, photoUpdatedAt = dto.photoUpdatedAt,
                    photoDeletedAt = deletedAt, photoSyncState = "SYNCED"))
            }
        }

        socialRepository.replayPendingActions(auth, accountId)
    }
}
