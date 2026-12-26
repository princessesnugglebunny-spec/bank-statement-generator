package com.desiigna.statement.data

import android.content.Context
import java.io.File

data class ImportedGuide(val id: String, val title: String, val fileName: String, val body: String)

/** User-imported .txt/.md guides stored in app-local storage. */
class GuideLibrary(private val dir: File) {
    constructor(context: Context) : this(File(context.filesDir, "guides").apply { mkdirs() })

    fun list(): List<ImportedGuide> {
        return dir.listFiles()?.filter { it.isFile && (it.name.endsWith(".md", true) || it.name.endsWith(".txt", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                val text = runCatching { file.readText() }.getOrDefault("")
                ImportedGuide(
                    id = file.name,
                    title = file.nameWithoutExtension.replace('-', ' ').replace('_', ' ').trim().ifBlank { file.name },
                    fileName = file.name,
                    body = text,
                )
            }.orEmpty()
    }

    fun import(sourceName: String, content: String): ImportedGuide {
        val safe = sourceName.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifBlank { "guide.txt" }
        val name = if (safe.endsWith(".md", true) || safe.endsWith(".txt", true)) safe else "$safe.md"
        val file = File(dir, name)
        file.writeText(content)
        return ImportedGuide(file.name, file.nameWithoutExtension.replace('-', ' ').replace('_', ' '), file.name, content)
    }

    fun delete(id: String) {
        File(dir, id).takeIf { it.exists() && it.parentFile == dir }?.delete()
    }
}
