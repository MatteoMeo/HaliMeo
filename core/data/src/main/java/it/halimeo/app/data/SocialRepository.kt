package it.halimeo.app.data

import android.content.Context
import it.halimeo.app.network.*
import it.halimeo.app.sync.SyncScheduler
import kotlinx.coroutines.flow.first
import java.util.UUID

/**
 * Owns social-feed, comments, reactions and album operations.
 * DiaryRepository keeps a compatibility facade for existing feature callers.
 */
internal class SocialRepository(
    context: Context,
    private val dao: DiaryDao,
    private val session: SessionStore
) {
    private val appContext = context.applicationContext

    suspend fun replayPendingActions(auth: String, accountId: String) {
        val api = ApiClient.api
    // Replay queued likes and comments only after their diary entry is confirmed on the server.
    dao.assignLegacySocialActions(accountId)
    val socialActions = dao.pendingSocialActions(accountId)
    for (action in socialActions) {
        val entry = dao.get(action.entryId)
        if (entry == null || entry.deletedAt != null || entry.syncState != "SYNCED") continue
        val sent = runCatching {
            when (action.type) {
                "LIKE" -> api.likeEntry(auth, action.entryId)
                "UNLIKE" -> api.unlikeEntry(auth, action.entryId)
                "COMMENT" -> api.addComment(auth, action.entryId, SocialCommentRequest(action.payload, action.id))
                "DELETE_COMMENT" -> api.deleteComment(auth, action.payload)
                else -> emptyMap<String, Any>()
            }
        }.isSuccess
        if (sent) dao.deleteSocialAction(action.id)
    }
    }

    private suspend fun authorizedHeader(): String {
        val token = session.token() ?: throw IllegalStateException("Accedi per usare le funzioni social.")
        return "Bearer $token"
    }

    /**
     * Fetches a single image only when its diary item is actually displayed.
     * The response is consumed in memory and is never written to the photo directory.
     */

    suspend fun loadSocialFeed(): SocialFeedResponse {
        val response = ApiClient.api.socialFeed(authorizedHeader())
        val actions = dao.pendingSocialActions(session.userId()).groupBy { it.entryId }
        val userId = session.userId()
        val authorName = session.name().ifBlank { "Tu" }
        return response.copy(entries = response.entries.map { entry ->
            val pending = actions[entry.id].orEmpty()
            val likeAction = pending.lastOrNull { it.type == "LIKE" || it.type == "UNLIKE" }
            val deletedCommentIds = pending.filter { it.type == "DELETE_COMMENT" }.map { it.payload }.toSet()
            val comments = pending.filter { it.type == "COMMENT" }.map { action ->
                SocialComment(action.id, action.payload, userId, authorName, action.createdAt, action.createdAt)
            }
            val uniquePendingComments = comments.filterNot { pendingComment -> entry.comments.any { it.id == pendingComment.id } }
            val visibleComments = entry.comments.filterNot { it.id in deletedCommentIds } + uniquePendingComments
            val visibleCommentCount = (entry.commentCount - deletedCommentIds.size + uniquePendingComments.size).coerceAtLeast(0)
            when (likeAction?.type) {
                "LIKE" -> entry.copy(likeCount = if (entry.likedByMe) entry.likeCount else entry.likeCount + 1, likedByMe = true, commentCount = visibleCommentCount, comments = visibleComments)
                "UNLIKE" -> entry.copy(likeCount = (entry.likeCount - if (entry.likedByMe) 1 else 0).coerceAtLeast(0), likedByMe = false, commentCount = visibleCommentCount, comments = visibleComments)
                else -> entry.copy(commentCount = visibleCommentCount, comments = visibleComments)
            }
        })
    }

    suspend fun setEntryLiked(entryId: String, liked: Boolean): Map<String, Any> {
        val auth = authorizedHeader()
        val accountId = session.userId()
        dao.clearPendingLikeActions(entryId, accountId)
        return runCatching {
            if (liked) ApiClient.api.likeEntry(auth, entryId) else ApiClient.api.unlikeEntry(auth, entryId)
        }.getOrElse {
            dao.upsertSocialAction(PendingSocialAction(UUID.randomUUID().toString(), entryId, if (liked) "LIKE" else "UNLIKE", createdAt = System.currentTimeMillis(), accountId = accountId))
            SyncScheduler.requestImmediate(appContext)
            mapOf("queued" to true)
        }
    }

    suspend fun addEntryComment(entryId: String, body: String): SocialCommentResponse {
        require(body.isNotBlank()) { "Scrivi un commento prima di inviarlo." }
        val auth = authorizedHeader()
        val cleanBody = body.trim()
        val clientId = UUID.randomUUID().toString()
        return runCatching {
            ApiClient.api.addComment(auth, entryId, SocialCommentRequest(cleanBody, clientId))
        }.getOrElse {
            val now = System.currentTimeMillis()
            dao.upsertSocialAction(PendingSocialAction(clientId, entryId, "COMMENT", cleanBody, now, session.userId()))
            SyncScheduler.requestImmediate(appContext)
            SocialCommentResponse(clientId, entryId, cleanBody, session.userId(), session.name().ifBlank { "Tu" }, now, now)
        }
    }

    suspend fun loadEntryComments(entryId: String): List<SocialComment> {
        val auth = authorizedHeader()
        val remote = runCatching { ApiClient.api.comments(auth, entryId)["comments"].orEmpty() }.getOrDefault(emptyList())
        val actions = dao.pendingSocialActions(session.userId()).filter { it.entryId == entryId }
        val deletedIds = actions.filter { it.type == "DELETE_COMMENT" }.map { it.payload }.toSet()
        val pending = actions.filter { it.type == "COMMENT" }.map { action ->
            SocialComment(action.id, action.payload, session.userId(), session.name().ifBlank { "Tu" }, action.createdAt, action.createdAt)
        }
        return remote.filterNot { it.id in deletedIds } + pending.filterNot { local -> remote.any { it.id == local.id } }
    }

    suspend fun loadLocalSocialFeed(): List<SocialFeedEntry> {
        val userId = session.userId()
        val authorName = session.name().ifBlank { "Tu" }
        val actions = dao.pendingSocialActions(userId).groupBy { it.entryId }
        return dao.observeAll().first().map { entry ->
            val pending = actions[entry.id].orEmpty()
            val likeAction = pending.lastOrNull { it.type == "LIKE" || it.type == "UNLIKE" }
            val comments = pending.filter { it.type == "COMMENT" }.map { action ->
                SocialComment(action.id, action.payload, userId, authorName, action.createdAt, action.createdAt)
            }
            val deletedCount = pending.count { it.type == "DELETE_COMMENT" }
            SocialFeedEntry(
                id = entry.id, title = entry.title, body = entry.body, category = entry.category,
                memoryDate = entry.memoryDate, createdAt = entry.createdAt, updatedAt = entry.updatedAt,
                authorId = userId, authorName = authorName,
                likeCount = if (likeAction?.type == "LIKE") 1 else 0,
                likedByMe = likeAction?.type == "LIKE",
                commentCount = (comments.size - deletedCount).coerceAtLeast(0),
                comments = comments
            )
        }
    }

    suspend fun deleteEntryComment(entryId: String, commentId: String): Map<String, Boolean> {
        val accountId = session.userId()
        val pending = dao.pendingComments(entryId, accountId).firstOrNull { it.id == commentId }
        if (pending != null) {
            dao.deleteSocialAction(commentId)
            return mapOf("deleted" to true)
        }
        return runCatching { ApiClient.api.deleteComment(authorizedHeader(), commentId) }.getOrElse {
            dao.upsertSocialAction(PendingSocialAction(UUID.randomUUID().toString(), entryId, "DELETE_COMMENT", commentId, System.currentTimeMillis(), accountId))
            SyncScheduler.requestImmediate(appContext)
            mapOf("deleted" to true)
        }
    }

    suspend fun currentUserId() = session.userId()

    suspend fun loadAlbums(): SocialAlbumsResponse = ApiClient.api.albums(authorizedHeader())

    suspend fun loadAlbum(albumId: String) = ApiClient.api.album(authorizedHeader(), albumId)

    suspend fun createAlbum(title: String, description: String = ""): SocialAlbum =
        ApiClient.api.createAlbum(authorizedHeader(), AlbumRequest(title, description))

    suspend fun addEntryToAlbum(albumId: String, entryId: String) =
        ApiClient.api.addAlbumEntry(authorizedHeader(), albumId, AlbumEntryRequest(entryId))

    suspend fun removeEntryFromAlbum(albumId: String, entryId: String) =
        ApiClient.api.removeAlbumEntry(authorizedHeader(), albumId, entryId)
}
