package com.desiigna.statement.oz

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Collaborator for Oz's file sandbox: listing, reading, writing, downloading,
 * note saving and undo. Keeps OzToolExecutor focused on tool dispatch.
 */
internal class OzSandboxTools(
    private val store: OzMemoryStore,
    private val sandboxRootProvider: () -> File?,
    private val onlineGate: () -> String?,
) {
    fun sandboxRoot(): File? = sandboxRootProvider()?.apply { mkdirs() }

    fun resolveSandbox(pathArg: String): File? = safeSandboxFile(sandboxRoot(), pathArg)

    fun fileList(args: JSONObject): String {
        val dir = resolveSandbox(args.optString("path", ""))
        val result = when {
            dir == null -> "File sandbox unavailable."
            !dir.exists() -> "No such folder: ${dir.name}"
            !dir.isDirectory -> "Not a folder: ${dir.name}"
            else -> {
                val items = dir.listFiles()?.sortedBy { it.name }?.take(100).orEmpty()
                if (items.isEmpty()) {
                    "Folder is empty."
                } else {
                    items.joinToString("\n") { (if (it.isDirectory) "[dir] " else "[file] ") + it.name + if (it.isFile) " (${it.length()} bytes)" else "" }
                }
            }
        }
        return result
    }

    fun fileRead(args: JSONObject): String {
        val file = resolveSandbox(args.optString("path"))
        return when {
            file == null -> "Invalid path."
            !file.exists() || !file.isFile -> "File not found."
            else -> runCatching {
                val text = file.readText()
                if (text.length > 6000) text.take(6000) + "\n…(truncated)" else text
            }.getOrElse { "Could not read file: ${it.message}" }
        }
    }

    fun fileWrite(args: JSONObject): String {
        val file = resolveSandbox(args.optString("path")) ?: return "Invalid path."
        val content = args.optString("content")
        val append = args.optString("append").equals("true", true)
        file.parentFile?.mkdirs()
        return runCatching {
            val root = sandboxRoot()
            if (root != null && file.exists()) {
                val bak = File(root, ".undo_last_write.bak")
                val meta = File(root, ".undo_last_write.path")
                bak.writeText(file.readText())
                meta.writeText(file.canonicalPath)
            }
            if (append) file.appendText(content) else file.writeText(content)
            store.appendLog("file_write", OzHash.sha256(content), "path=${file.name} bytes=${file.length()} append=$append")
            "Wrote ${file.name} (${file.length()} bytes)."
        }.getOrElse { "Could not write file: ${it.message}" }
    }

    fun fileDelete(args: JSONObject): String {
        val file = resolveSandbox(args.optString("path"))
        return when {
            file == null -> "Invalid path."
            !file.exists() -> "File not found."
            else -> runCatching {
                val root = sandboxRoot()
                if (root != null) {
                    val prev = File(root, ".undo_last_sandbox_prev.bin")
                    prev.writeBytes(file.readBytes())
                    File(root, ".undo_last_sandbox.json").writeText("""{"op":"delete","path":"${file.relativeTo(root).path}","hadPrev":true}""")
                }
                file.delete()
                store.appendLog("file_delete", OzHash.sha256(file.name), "path=${file.name}")
                "Deleted ${file.name}."
            }.getOrElse { "Could not delete ${file.name}: ${it.message}" }
        }
    }

    suspend fun fileDownload(args: JSONObject): String {
        val gate = onlineGate()
        val url = args.optString("url").trim()
        val file = if (gate == null) resolveSandbox(args.optString("path")) else null
        return when {
            gate != null -> gate
            !url.startsWith("https://") && !url.startsWith("http://") -> "URL must start with http:// or https://"
            file == null -> "Invalid path."
            else -> {
                file.parentFile?.mkdirs()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                            requestMethod = "GET"
                            connectTimeout = 10000
                            readTimeout = 20000
                            setRequestProperty("User-Agent", "Pirax/1.0")
                        }
                        val maxBytes = 10L * 1024L * 1024L
                        var total = 0L
                        val digest = java.security.MessageDigest.getInstance("SHA-256")
                        conn.inputStream.use { input ->
                            file.outputStream().use { out ->
                                val buf = ByteArray(8192)
                                while (true) {
                                    val n = input.read(buf)
                                    if (n <= 0) break
                                    total += n
                                    if (total > maxBytes) error("File too large (max 10 MB)")
                                    digest.update(buf, 0, n)
                                    out.write(buf, 0, n)
                                }
                            }
                        }
                        conn.disconnect()
                        val hash = digest.digest().joinToString("") { b -> "%02x".format(java.util.Locale.US, b) }.take(16)
                        store.appendLog("file_download", OzHash.sha256(url), "path=${file.name} bytes=$total sha256=$hash")
                        "Downloaded to ${file.name} ($total bytes, sha256:$hash)."
                    }.getOrElse {
                        runCatching { if (file.exists()) file.delete() }
                        "Download failed: ${it.message}"
                    }
                }
            }
        }
    }
    fun noteSave(args: JSONObject): String {
        val title = args.optString("title").trim().ifBlank { "note" }.replace(Regex("[^A-Za-z0-9._ -]"), "_")
        val content = args.optString("content")
        val file = resolveSandbox("notes/$title.txt") ?: return "Invalid path."
        file.parentFile?.mkdirs()
        return runCatching {
            file.writeText(content)
            store.appendLog("note_save", OzHash.sha256(content), "path=${file.name}")
            "Saved note ${file.name} (${file.length()} bytes)."
        }.getOrElse { "Could not save note: ${it.message}" }
    }

    fun undoLastWrite(): String {
        val root = sandboxRoot() ?: return "File sandbox unavailable."
        val bak = File(root, ".undo_last_write.bak")
        val meta = File(root, ".undo_last_write.path")
        val targetPath = runCatching { meta.readText().trim() }.getOrNull()
        val result = when {
            !bak.exists() || targetPath.isNullOrBlank() -> "No file write to undo."
            !targetPath.startsWith(root.canonicalPath + File.separator) -> "Undo target is outside sandbox."
            else -> {
                val target = File(targetPath)
                target.parentFile?.mkdirs()
                target.writeText(bak.readText())
                store.appendLog("undo_last_write", OzHash.sha256(targetPath), "path=${target.name}")
                bak.delete()
                meta.delete()
                "Restored ${target.name}."
            }
        }
        return result
    }

    @Suppress("ReturnCount")
    fun undoLastSandbox(): String {
        val root = sandboxRoot() ?: return "File sandbox unavailable."
        val marker = File(root, ".undo_last_sandbox.json")
        if (!marker.exists()) return "No sandbox import/delete to undo."
        val obj = runCatching { JSONObject(marker.readText()) }.getOrNull() ?: return "Undo marker unreadable."
        val op = obj.optString("op")
        val path = obj.optString("path")
        val target = resolveSandbox(path) ?: return "Invalid sandbox target."
        val prev = File(root, ".undo_last_sandbox_prev.bin")
        val result = when (op) {
            "import" -> {
                val hadPrev = obj.optBoolean("hadPrev", false)
                if (hadPrev && prev.exists()) {
                    target.writeBytes(prev.readBytes())
                    "Restored previous version of ${target.name}."
                } else {
                    if (target.exists()) target.delete()
                    "Removed imported ${target.name}."
                }
            }
            "delete" -> {
                if (prev.exists()) {
                    target.parentFile?.mkdirs()
                    target.writeBytes(prev.readBytes())
                    "Restored deleted ${target.name}."
                } else "No backup found for ${target.name}."
            }
            else -> "Unknown undo operation."
        }
        runCatching { marker.delete() }; runCatching { prev.delete() }
        store.appendLog("undo_last_sandbox", OzHash.sha256(path), "op=$op path=$path")
        return result
    }
}
