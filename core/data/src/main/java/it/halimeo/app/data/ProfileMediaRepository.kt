package it.halimeo.app.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import it.halimeo.app.network.ApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Handles profile-photo upload, normalized image preparation and bounded in-memory caching.
 */
internal class ProfileMediaRepository(
    context: Context,
    private val session: SessionStore
) {
    private val appContext = context.applicationContext
    private val profilePhotoCache = object : android.util.LruCache<String, ByteArray>(4 * 1024) {
        override fun sizeOf(key: String, value: ByteArray): Int = maxOf(1, value.size / 1024)
    }
    private val profilePhotoLoadMutexes = java.util.concurrent.ConcurrentHashMap<String, Mutex>()

    suspend fun uploadProfilePhoto(uri: String) {
        val token = session.token() ?: throw IllegalStateException("Accedi per aggiornare la foto profilo.")
        val parsed = Uri.parse(uri)
        val sourceBytes = appContext.contentResolver.openInputStream(parsed)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("Impossibile leggere la foto selezionata.")
        require(sourceBytes.isNotEmpty() && sourceBytes.size <= 20 * 1024 * 1024) {
            "La foto selezionata è troppo grande."
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "Il formato della foto profilo non è supportato."
        }
        var sampleSize = 1
        while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > 1024) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            sourceBytes, 0, sourceBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }
        ) ?: throw IllegalArgumentException("Impossibile decodificare la foto profilo.")
        val normalized = java.io.ByteArrayOutputStream().use { output ->
            try {
                check(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, output)) {
                    "Impossibile preparare la foto profilo."
                }
                output.toByteArray()
            } finally {
                bitmap.recycle()
            }
        }
        require(normalized.size <= 5 * 1024 * 1024) { "La foto profilo preparata supera 5 MB." }
        val part = MultipartBody.Part.createFormData(
            "photo", "profile-${System.currentTimeMillis()}.jpg",
            normalized.toRequestBody("image/jpeg".toMediaType())
        )
        ApiClient.api.uploadProfilePhoto("Bearer $token", part)
        profilePhotoCache.remove(session.userId())
    }

    suspend fun loadProfilePhotoBytes(userId: String): ByteArray? =
        profilePhotoLoadMutexes.computeIfAbsent(userId) { Mutex() }.withLock {
            profilePhotoCache[userId]?.let { return@withLock it }
            try {
                val token = session.token() ?: return@withLock null
                val bytes = ApiClient.api.downloadProfilePhoto("Bearer $token", userId).use { response ->
                    response.byteStream().use { it.readBytes() }
                }
                if (bytes.isNotEmpty()) profilePhotoCache.put(userId, bytes)
                bytes
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
}
