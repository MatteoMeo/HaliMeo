package it.halimeo.app.data

import it.halimeo.core.model.DiaryEntryDto


const val REMOTE_PHOTO_PREFIX = "remote://"

fun remotePhotoUri(entryId: String, revision: Long): String =
    "$REMOTE_PHOTO_PREFIX$entryId#$revision"

fun DiaryEntry.toDto() = DiaryEntryDto(id,title,body,category,memoryDate,createdAt,updatedAt,deletedAt,photoUpdatedAt,photoDeletedAt,ownerId)
fun DiaryEntryDto.toEntity() = DiaryEntry(id,title,body,category,memoryDate,createdAt,updatedAt,deletedAt,"SYNCED",null,photoUpdatedAt,photoDeletedAt,"PENDING",ownerId=ownerId)
