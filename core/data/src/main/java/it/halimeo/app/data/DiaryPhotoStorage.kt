package it.halimeo.app.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import it.halimeo.app.network.ApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Owns local diary-photo files and on-demand remote photo retrieval.
 * File cleanup is restricted to this app's managed photo directory.
 */
internal class DiaryPhotoStorage(
    context: Context,
    private val session: SessionStore
) {
    private val appContext = context.applicationContext
    private val photoDir = File(appContext.filesDir, "diary_photos").apply { mkdirs() }

    fun importPhoto(uri: String, id: String): String {
        val source = Uri.parse(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(source).use { input ->
            requireNotNull(input) { "Impossibile leggere la foto selezionata" }
            BitmapFactory.decodeStream(input, null, bounds)
        }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "Il formato della foto non è supportato"
        }

        // Normalize every selected image to a reasonably sized JPEG before upload.
        // Full-resolution phone photos can exceed the server's upload limit.
        var sampleSize = 1
        while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > 2560) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
        }
        val bitmap = appContext.contentResolver.openInputStream(source).use { input ->
            requireNotNull(input) { "Impossibile leggere la foto selezionata" }
            BitmapFactory.decodeStream(input, null, options)
        } ?: throw IllegalArgumentException("Impossibile decodificare la foto selezionata")

        val destination = File(photoDir, "$id-${System.currentTimeMillis()}.jpg")
        try {
            destination.outputStream().use { output ->
                check(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, output)) {
                    "Impossibile preparare la foto per la sincronizzazione"
                }
            }
        } finally {
            bitmap.recycle()
        }
        return Uri.fromFile(destination).toString()
    }

    suspend fun deleteManagedPhoto(uri: String?) {
        withContext(Dispatchers.IO) {
            if (uri.isNullOrBlank()) return@withContext
            try {
                val parsed = Uri.parse(uri)
                val path = parsed.path ?: return@withContext
                val file = File(path)
                if (parsed.scheme == "file" && file.parentFile?.canonicalFile == photoDir.canonicalFile) {
                    file.delete()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                // Cleanup is best-effort; never fail a successful diary save or sync.
            } catch (_: SecurityException) {
                // Cleanup is best-effort; never fail a successful diary save or sync.
            }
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

    suspend fun loadRemotePhotoBytes(entryId: String, maxDimension: Int): ByteArray? = try {
        ApiClient.api.downloadPhoto(authorizedHeader(), entryId, maxDimension).use { response ->
            response.byteStream().use { input -> input.readBytes() }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}
