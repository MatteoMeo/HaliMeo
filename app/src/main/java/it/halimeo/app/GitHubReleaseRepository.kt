package it.halimeo.app

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

private const val UPDATE_REPOSITORY = "MatteoMeo/HaliMeo"

internal data class HaliMeoRelease(
    val name: String,
    val versionCode: Long,
    val versionName: String,
    val changelog: String,
    val apkUrl: String,
    val apkName: String,
    val sha256: String?
)

/** Fetches, filters and validates releases independently from the updater UI. */
internal suspend fun fetchLatestRelease(channel: String): HaliMeoRelease? {
    val endpoint = "https://api.github.com/repos/$UPDATE_REPOSITORY/releases?per_page=100"
    val json = withContext(Dispatchers.IO) {
        var response: String? = null
        var lastError: Exception? = null
        for (attempt in 1..2) {
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000; readTimeout = 18_000; instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "HaliMeo-Android-Updater")
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (connection.responseCode !in 200..299) error("GitHub ha risposto ${connection.responseCode}")
                response = connection.inputStream.bufferedReader().use { it.readText() }
                break
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                lastError = error
                if (attempt < 2) delay(600L)
            } finally {
                connection.disconnect()
            }
        }
        response ?: throw (lastError ?: java.io.IOException("Risposta GitHub non disponibile"))
    }
    val releases = JSONArray(json)
    val candidates = mutableListOf<HaliMeoRelease>()
    for (i in 0 until releases.length()) {
        val item = releases.getJSONObject(i)
        if (item.optBoolean("draft", false)) continue
        val pre = item.optBoolean("prerelease", false)
        val tag = item.optString("tag_name")
        // Accetta le versioni Alpha future e usa il tag come fallback per il build code.
        val alphaTagBuild = Regex("^alpha-v\\d+\\.\\d+\\.\\d+-build(\\d+)$").matchEntire(tag)
            ?.groupValues?.getOrNull(1)?.toLongOrNull()
        val legacyAlphaBuild = Regex("^alpha-build-(\\d+)$").matchEntire(tag)
            ?.groupValues?.getOrNull(1)?.toLongOrNull()
        val stableTagBuild = Regex("^stable-build-(\\d+)$").matchEntire(tag)
            ?.groupValues?.getOrNull(1)?.toLongOrNull()
        val tagBuild = if (channel == "alpha") alphaTagBuild ?: legacyAlphaBuild else stableTagBuild
        val matches = if (channel == "alpha") pre && tagBuild != null else !pre && tagBuild != null
        if (!matches) continue
        val assets = item.optJSONArray("assets") ?: continue
        for (j in 0 until assets.length()) {
            val asset = assets.getJSONObject(j)
            val name = asset.optString("name")
            if (!name.endsWith(".apk", true)) continue
            val build = Regex("build(\\d+)", RegexOption.IGNORE_CASE).find(name)
                ?.groupValues?.getOrNull(1)?.toLongOrNull() ?: tagBuild ?: continue
            val version = Regex("(\\d+\\.\\d+\\.\\d+(?:-[A-Za-z0-9.]+)?)").find(name)
                ?.groupValues?.getOrNull(1)
                ?: Regex("^alpha-v(\\d+\\.\\d+\\.\\d+)-").find(tag)?.groupValues?.getOrNull(1)
                ?: Regex("^stable-v(\\d+\\.\\d+\\.\\d+)-").find(tag)?.groupValues?.getOrNull(1)
                ?: item.optString("name", "HaliMeo")
            val digest = asset.optString("digest").removePrefix("sha256:")
                .takeIf { it.matches(Regex("[a-fA-F0-9]{64}")) } ?: continue
            val apkUrl = asset.optString("browser_download_url")
            if (!apkUrl.startsWith("https://github.com/")) continue
            val body = item.optString("body", "").replace(Regex("(?m)^#{1,6}\\s*"), "").replace("*", "").trim()
            candidates += HaliMeoRelease(item.optString("name", "HaliMeo $version"), build, version, body, apkUrl, name, digest)
        }
    }
    return candidates.maxByOrNull { it.versionCode }
}
