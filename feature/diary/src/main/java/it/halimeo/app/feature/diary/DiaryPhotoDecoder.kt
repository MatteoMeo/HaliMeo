package it.halimeo.app.feature.diary

import android.content.Context
import android.graphics.Bitmap
import it.halimeo.app.data.DiaryRepository
import it.halimeo.app.data.REMOTE_PHOTO_PREFIX
import it.halimeo.app.decodeMemoryPhoto
import it.halimeo.app.decodeRemoteScaledBitmap

/** Routes local and remote diary images through the shared, size-aware bitmap cache. */
internal suspend fun decodeDiaryPhoto(
    context: Context,
    entryId: String,
    uri: String?,
    maxDimension: Int,
    repo: DiaryRepository
): Bitmap? {
    if (uri.isNullOrBlank()) return null
    return if (uri.startsWith(REMOTE_PHOTO_PREFIX)) {
        decodeRemoteScaledBitmap(uri, maxDimension) { repo.loadRemotePhotoBytes(entryId, maxDimension) }
    } else {
        decodeMemoryPhoto(context, uri, maxDimension)
    }
}
