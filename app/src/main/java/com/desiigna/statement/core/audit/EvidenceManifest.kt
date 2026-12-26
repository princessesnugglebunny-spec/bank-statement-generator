package com.desiigna.statement.core.audit

import com.desiigna.statement.oz.OzHash
import org.json.JSONObject

/**
 * Small evidence manifest for an export/check run: what was produced, when,
 * a content hash, and free-form detail lines. Stored as an Oz memory fact so
 * it is visible in the Memory sheet; deterministic for identical inputs.
 */
object EvidenceManifest {
    fun build(kind: String, content: String, details: List<String>, createdAtMs: Long = System.currentTimeMillis()): String {
        val contentHash = OzHash.sha256(content)
        val body = JSONObject().apply {
            put("kind", kind)
            put("createdAtMs", createdAtMs)
            put("contentHash", contentHash)
            put("contentLength", content.length)
            details.forEachIndexed { index, line -> put("detail$index", line) }
        }
        val manifestHash = OzHash.sha256(body.toString())
        return body.put("manifestHash", manifestHash).toString(2)
    }

    fun hashOf(manifestJson: String): String = OzHash.sha256(manifestJson)
}
