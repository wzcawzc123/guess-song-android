package com.xune.guesssong.data

import com.xune.guesssong.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
data class GithubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = "",
)

@Serializable
data class GithubRelease(
    @SerialName("tag_name") val tagName: String = "",
    val body: String = "",
    val html_url: String = "",
    val assets: List<GithubAsset> = emptyList(),
)

sealed interface UpdateCheckResult {
    data class Available(val tag: String, val notes: String, val downloadUrl: String) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

object UpdateChecker {
    private val pageClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .callTimeout(4, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()
    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .callTimeout(3, TimeUnit.SECONDS)
        .build()
    private val json = Json { ignoreUnknownKeys = true }

    private const val LATEST_URL = "https://api.github.com/repos/wzcawzc123/guess-song-android/releases/latest"
    private const val RELEASE_PAGE = "https://github.com/wzcawzc123/guess-song-android/releases/latest"
    private const val REPO_DL = "https://github.com/wzcawzc123/guess-song-android/releases/download"

    fun currentCleanVersion(): String = BuildConfig.VERSION_NAME.removeSuffix("-debug").trim()

    fun isNewer(tag: String, current: String = currentCleanVersion()): Boolean {
        val t = tag.removePrefix("v").trim().split('.').map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val c = current.removePrefix("v").split('.').map { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
        for (i in 0 until 3) {
            val tv = t.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (tv != cv) return tv > cv
        }
        return false
    }

    suspend fun check(): UpdateCheckResult = withContext(Dispatchers.IO) {
        // 主通道：读取 /releases/latest 的 302 Location（不受 GitHub API 匿名 60次/小时限流影响）
        var tag: String? = null
        try {
            val req = Request.Builder().url(RELEASE_PAGE).header("User-Agent", "XianYin-Android").build()
            pageClient.newCall(req).execute().use { resp ->
                val loc = resp.header("Location")
                if (!loc.isNullOrBlank() && "/releases/tag/" in loc) {
                    tag = loc.substringAfter("/releases/tag/").trim().removePrefix("v")
                }
            }
        } catch (_: Exception) {}

        // 兜底：API（可能因共享 IP 限流 403）
        var notes = ""
        var dlUrl: String? = null
        if (tag == null) {
            try {
                val req = Request.Builder().url(LATEST_URL).header("Accept", "application/vnd.github+json").header("User-Agent", "XianYin-Android").build()
                apiClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val rel = json.decodeFromString<GithubRelease>(resp.body.string())
                        if (rel.tagName.isNotBlank()) {
                            tag = rel.tagName.removePrefix("v")
                            notes = cleanNotes(rel.body)
                            dlUrl = rel.assets.firstOrNull { it.name.startsWith("XianYin-") && it.name.endsWith(".apk") }?.downloadUrl
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        val foundTag = tag ?: return@withContext UpdateCheckResult.Failed
        if (!isNewer(foundTag)) return@withContext UpdateCheckResult.UpToDate(currentCleanVersion())

        // 补充 release notes（失败用通用文案）
        if (notes.isBlank()) {
            try {
                val req = Request.Builder().url(LATEST_URL).header("Accept", "application/vnd.github+json").header("User-Agent", "XianYin-Android").build()
                apiClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) notes = cleanNotes(json.decodeFromString<GithubRelease>(resp.body.string()).body)
                }
            } catch (_: Exception) {}
        }
        val apkUrl = dlUrl ?: "$REPO_DL/v$foundTag/XianYin-v$foundTag.apk"
        UpdateCheckResult.Available(
            tag = foundTag,
            notes = notes.ifBlank { "发现新版本，点击「去下载」安装最新版弦音。" },
            downloadUrl = apkUrl,
        )
    }

    private fun cleanNotes(raw: String): String = raw.lineSequence()
        .filter { it.isNotBlank() }
        .take(6)
        .joinToString("\n")
        .take(400)
}
