package com.desiigna.statement.oz

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder

/** Stateless HTML fetch and DuckDuckGo result parsing helpers for Oz web tools. */
internal fun parseSearchHtml(html: String): List<Pair<String, String>> {
        val anchor = Regex("""<a[^>]+class="result__a"[^>]+href="([^"]+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
        val anchor2 = Regex("""<a[^>]+href="([^"]+)"[^>]+class="result__a"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
        val matches = (anchor.findAll(html).toList() + anchor2.findAll(html).toList()).take(6)
        return matches.mapNotNull { match ->
            val href = decodeRedirect(match.groupValues.getOrNull(1).orEmpty())
            val title = match.groupValues.getOrNull(2).orEmpty().replace(Regex("<[^>]+>"), "").trim()
            if (href.isBlank() || title.isBlank()) null else title to href
        }
    }

internal fun decodeRedirect(href: String): String {
        val marker = "uddg="
        val idx = href.indexOf(marker)
        if (idx < 0) return href
        val encoded = href.substring(idx + marker.length).substringBefore("&")
        return runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(href)
    }

internal fun getText(urlStr: String): String? {
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        conn.setRequestProperty("User-Agent", "PiraxOz/1.0")
        conn.setRequestProperty("Accept", "text/html, application/json")
        return try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else return null
            stream.bufferedReader()?.use { it.readText() }
        } catch (e: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
