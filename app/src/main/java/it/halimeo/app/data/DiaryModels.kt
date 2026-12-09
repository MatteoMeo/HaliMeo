package it.halimeo.app.data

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
