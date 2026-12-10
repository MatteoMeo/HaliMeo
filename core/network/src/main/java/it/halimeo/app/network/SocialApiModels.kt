package it.halimeo.app.network

data class SocialComment(
    val id: String, val body: String, val userId: String, val authorName: String,
    val createdAt: Long, val updatedAt: Long
)
data class SocialFeedEntry(
    val id: String, val title: String, val body: String, val category: String,
    val memoryDate: String, val createdAt: Long, val updatedAt: Long,
    val authorId: String, val authorName: String, val likeCount: Int,
    val likedByMe: Boolean, val commentCount: Int = 0, val comments: List<SocialComment> = emptyList()
)
data class SocialFeedResponse(val entries: List<SocialFeedEntry>, val serverTime: Long)
data class SocialCommentRequest(val body: String, val clientId: String? = null)
data class SocialCommentResponse(
    val id: String, val entryId: String, val body: String, val userId: String,
    val authorName: String, val createdAt: Long, val updatedAt: Long
)
data class AlbumRequest(val title: String, val description: String = "")
data class AlbumEntryRequest(val entryId: String)
data class SocialAlbum(
    val id: String, val title: String, val description: String,
    val createdBy: String, val createdAt: Long, val updatedAt: Long, val entryCount: Int
)
data class SocialAlbumsResponse(val albums: List<SocialAlbum>)
data class SocialAlbumEntry(
    val id: String, val title: String, val body: String, val category: String,
    val memoryDate: String, val authorName: String
)
data class SocialAlbumDetail(
    val id: String, val title: String, val description: String,
    val createdBy: String, val entries: List<SocialAlbumEntry> = emptyList()
)
