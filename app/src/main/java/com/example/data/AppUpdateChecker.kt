package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object AppUpdateChecker {
    const val GITHUB_VERSION_JSON_URL =
        "https://ctechnumeriquevision-hub.github.io/JCB_Jeunesse-Consciente-Ce-Bondoukou/version.json"

    const val GITHUB_RELEASES_API_URL =
        "https://api.github.com/repos/ctechnumeriquevision-hub/JCB_Jeunesse-Consciente-Ce-Bondoukou/releases/latest"

    const val DEFAULT_APK_URL =
        "https://github.com/ctechnumeriquevision-hub/JCB_Jeunesse-Consciente-Ce-Bondoukou/releases/latest/download/JCB-Bondoukou.apk"

    /**
     * Fetches the live version.json hosted on GitHub Pages (with cache-busting query)
     * and falls back to GitHub Releases API if needed.
     */
    suspend fun fetchRemoteUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        fetchFromVersionJson() ?: fetchFromGitHubReleaseApi()
    }

    private fun fetchFromVersionJson(): AppUpdateInfo? = runCatching {
        val url = URL("$GITHUB_VERSION_JSON_URL?t=${System.currentTimeMillis()}")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val code = json.optLong("versionCode", 0L)
            val name = json.optString("versionName", "").trim()
            val apkUrl = json.optString("apkUrl", DEFAULT_APK_URL).trim()
            val notes = json.optString("releaseNotes", "").trim().ifBlank { null }
            val mandatory = json.optBoolean("mandatory", false)
            if (code > 0L && name.isNotBlank() && apkUrl.startsWith("https://")) {
                AppUpdateInfo(
                    id = "github_version_json",
                    versionCode = code,
                    versionName = name,
                    apkUrl = apkUrl,
                    releaseNotes = notes,
                    mandatory = mandatory,
                    updatedBy = "GitHub Pages"
                )
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun fetchFromGitHubReleaseApi(): AppUpdateInfo? = runCatching {
        val url = URL(GITHUB_RELEASES_API_URL)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").trim() // e.g. v1.2.0-b3
            val buildMatch = Regex("-b(\\d+)$").find(tag)
            val code = buildMatch?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
            val name = tag.removePrefix("v").substringBefore("-b").ifBlank { tag }
            val notes = json.optString("body", "").trim().ifBlank { null }
            var apkUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val dl = asset.optString("browser_download_url", "")
                    if (dl.endsWith(".apk") && dl.startsWith("https://")) {
                        apkUrl = dl
                        break
                    }
                }
            }
            if (code > 0L && apkUrl.isNotBlank()) {
                AppUpdateInfo(
                    id = "github_release",
                    versionCode = code,
                    versionName = name,
                    apkUrl = apkUrl,
                    releaseNotes = notes,
                    mandatory = false,
                    updatedBy = "GitHub Releases"
                )
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    fun selectNewestUpdate(
        installedVersionCode: Long,
        firestoreUpdate: AppUpdateInfo?,
        githubUpdate: AppUpdateInfo?
    ): AppUpdateInfo? {
        val candidates = listOfNotNull(firestoreUpdate, githubUpdate)
            .filter { it.isValidHttpsApk && it.versionCode > installedVersionCode }
        return candidates.maxByOrNull { it.versionCode }
    }

    fun openApkDownload(context: Context, apkUrl: String): Boolean {
        val clean = apkUrl.trim()
        if (!clean.startsWith("https://")) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
