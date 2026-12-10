package it.halimeo.app

import it.halimeo.feature.update.BuildConfig as UpdateBuildConfig
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.app.NotificationChannel
import android.Manifest
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.security.MessageDigest
import androidx.compose.runtime.*

/**
 * Non-UI update orchestration and APK download support.
 * Kept independent from Compose so the updater's lifecycle and file checks
 * can be maintained without changing the presentation layer.
 */
private const val UPDATE_NOTIFICATION_CHANNEL = "halimeo_updates"
private const val UPDATE_NOTIFICATION_ID = 7301
internal const val PREF_DOWNLOAD_ID = "update_download_id"

internal object HaliMeoUpdateState {
    var release by mutableStateOf<HaliMeoRelease?>(null)
    var checkedAt by mutableLongStateOf(0L)
}

private fun ensureUpdateNotificationChannel(context: Context) {
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(
        NotificationChannel(UPDATE_NOTIFICATION_CHANNEL, "Aggiornamenti HaliMeo", NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = "Nuove versioni di HaliMeo" }
    )
}

@SuppressLint("MissingPermission")
internal fun notifyUpdateAvailable(context: Context, item: HaliMeoRelease?) {
    if (item == null || item.versionCode <= UpdateBuildConfig.APP_VERSION_CODE.toLong()) return
    // Keep the permission check in this method: Android Lint must see the
    // runtime guard at the notification call site on Android 13+.
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    if (item.sha256.isNullOrBlank() || !item.sha256.matches(Regex("[a-fA-F0-9]{64}"))) return
    if (!item.apkUrl.startsWith("https://github.com/") || !item.apkName.matches(Regex("HaliMeo-[A-Za-z0-9._-]+\\.apk", RegexOption.IGNORE_CASE))) return
    ensureUpdateNotificationChannel(context)
    val downloadIntent = Intent(context, UpdateNotificationReceiver::class.java).apply {
        action = UpdateNotificationReceiver.ACTION_DOWNLOAD
        putExtra(UpdateNotificationReceiver.EXTRA_VERSION_CODE, item.versionCode)
        putExtra(UpdateNotificationReceiver.EXTRA_VERSION_NAME, item.versionName)
        putExtra(UpdateNotificationReceiver.EXTRA_APK_URL, item.apkUrl)
        putExtra(UpdateNotificationReceiver.EXTRA_APK_NAME, item.apkName)
        putExtra(UpdateNotificationReceiver.EXTRA_SHA256, item.sha256)
    }
    val downloadPending = android.app.PendingIntent.getBroadcast(
        context, item.versionCode.toInt(), downloadIntent,
        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
    )
    val notification = NotificationCompat.Builder(context, UPDATE_NOTIFICATION_CHANNEL)
        .setSmallIcon(context.applicationInfo.icon)
        .setContentTitle("Aggiornamento HaliMeo disponibile")
        .setContentText("HaliMeo ${item.versionName} è pronta. Tocca qui per scaricarla.")
        .setAutoCancel(true)
        .setContentIntent(downloadPending)
        .addAction(context.applicationInfo.icon, "Scarica aggiornamento", downloadPending)
        .build()
    try {
        NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
    } catch (_: SecurityException) {
        // Permission can be revoked between the check and notify().
    }
}

suspend fun checkForUpdatesOnLaunch(context: Context) {
    HaliMeoUpdateState.release = null
    HaliMeoUpdateState.checkedAt = 0L
    val prefs = context.getSharedPreferences("halimeo_preferences", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("auto_check_updates", true)) return
    val channel = prefs.getString("update_channel", "alpha") ?: "alpha"
    try {
        val latest = fetchLatestRelease(channel)
        HaliMeoUpdateState.release = latest
        HaliMeoUpdateState.checkedAt = System.currentTimeMillis()
        notifyUpdateAvailable(context, latest)
    } catch (_: Exception) { }
}

internal fun updateApkFile(context: Context, name: String) =
    File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir, name)

/**
 * Remove only APKs downloaded by HaliMeo's own updater after their version is
 * already installed. Keep any newer pending update and leave unrelated files/cache
 * untouched. Android removes this app-specific directory on uninstall.
 */
fun cleanupInstalledUpdateApks(context: Context) {
    val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
    val releaseApk = Regex("""HaliMeo-.*-build(\d+)(?:-debug)?\.apk""", RegexOption.IGNORE_CASE)
    val installedCode = UpdateBuildConfig.APP_VERSION_CODE.toLong()
    runCatching {
        directory.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            val buildCode = releaseApk.matchEntire(file.name)
                ?.groupValues?.getOrNull(1)?.toLongOrNull()
            if (buildCode != null && buildCode <= installedCode) {
                file.delete()
            }
        }
    }
}

internal fun digestMatches(file: File, expected: String?): Boolean {
    if (!file.isFile || file.length() <= 0L) return false
    if (expected.isNullOrBlank()) return true
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) { val count = input.read(buffer); if (count < 0) break; digest.update(buffer, 0, count) }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }.equals(expected, true)
}

internal data class DownloadSnapshot(val status: Int, val downloaded: Long, val total: Long, val reason: Int)

internal fun queryDownload(manager: DownloadManager, id: Long): DownloadSnapshot? {
    val cursor = manager.query(DownloadManager.Query().setFilterById(id)) ?: return null
    cursor.use {
        if (!it.moveToFirst()) return null
        return DownloadSnapshot(
            it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),
            it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
            it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
            it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
        )
    }
}
