package com.desiigna.statement.core

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks GitHub Releases for a newer Pirax version.
 *
 * Uses the public GitHub Releases API (no auth). The caller must run this off
 * the main thread. Network failures are returned as [UpdateResult.Error] so the
 * UI can degrade gracefully when offline.
 */
object UpdateChecker {
    const val REPO_OWNER = "princessesnugglebunny-spec"
    const val REPO_NAME = "bank-statement-generator"
    const val RELEASES_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val RELEASES_PAGE =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

    data class ReleaseInfo(
        val tagName: String,
        val versionName: String,
        val htmlUrl: String,
        val downloadUrl: String,
        val body: String,
    )

    sealed class UpdateResult {
        data class UpToDate(val current: String) : UpdateResult()
        data class UpdateAvailable(val current: String, val latest: ReleaseInfo) : UpdateResult()
        data class Error(val message: String) : UpdateResult()
    }

    fun check(currentVersionName: String, currentVersionCode: Int): UpdateResult {
        return try {
            val conn = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Pirax-UpdateCheck/$currentVersionName")
            }
            conn.use { c ->
                val code = c.responseCode
                if (code != 200) {
                    return UpdateResult.Error("GitHub returned HTTP $code")
                }
                val body = c.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "")
                val latestName = normalizeVersion(tag)
                val htmlUrl = json.optString("html_url", RELEASES_PAGE)
                val notes = json.optString("body", "").take(500)
                val downloadUrl = pickApkUrl(json) ?: htmlUrl
                val latestCode = versionCodeFromTag(tag)
                val info = ReleaseInfo(
                    tagName = tag,
                    versionName = latestName,
                    htmlUrl = htmlUrl,
                    downloadUrl = downloadUrl,
                    body = notes,
                )
                val newer = isNewer(
                    latestName = latestName,
                    latestCode = latestCode,
                    currentName = currentVersionName,
                    currentCode = currentVersionCode,
                )
                if (newer) UpdateResult.UpdateAvailable(currentVersionName, info)
                else UpdateResult.UpToDate(currentVersionName)
            }
        } catch (e: Exception) {
            UpdateResult.Error(e.message ?: "Update check failed")
        }
    }

    /** Visible for tests: compares semantic version names then version code. */
    fun isNewer(latestName: String, latestCode: Int?, currentName: String, currentCode: Int): Boolean {
        val cmp = compareSemver(normalizeVersion(latestName), normalizeVersion(currentName))
        if (cmp != 0) return cmp > 0
        return (latestCode ?: -1) > currentCode
    }

    /** Visible for tests: semantic compare (major.minor.patch). */
    fun compareSemver(a: String, b: String): Int {
        val pa = parts(a)
        val pb = parts(b)
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val ai = pa.getOrElse(i) { 0 }
            val bi = pb.getOrElse(i) { 0 }
            if (ai != bi) return ai.compareTo(bi)
        }
        return 0
    }

    fun normalizeVersion(tag: String): String =
        tag.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')

    private fun parts(v: String): List<Int> =
        normalizeVersion(v).split('.').mapNotNull { it.toIntOrNull() }

    private fun versionCodeFromTag(tag: String): Int? {
        // Supports tags like v1.2.0+3 or v1.2.0-3
        val m = Regex("""[+-](\d+)$""").find(tag.trim())
        return m?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun pickApkUrl(json: JSONObject): String? {
        val assets = json.optJSONArray("assets") ?: return null
        return (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }
            .firstOrNull { it.optString("name", "").endsWith(".apk") && it.optString("browser_download_url", "").isNotBlank() }
            ?.optString("browser_download_url")
    }
}

private inline fun <T> HttpURLConnection.use(block: (HttpURLConnection) -> T): T {
    try {
        return block(this)
    } finally {
        try { disconnect() } catch (_: Exception) {}
    }
}
