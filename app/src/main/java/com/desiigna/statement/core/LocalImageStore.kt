package com.desiigna.statement.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Imports picked images into app-owned files.
 *
 * Content URIs from the system picker carry temporary read grants that expire
 * across restarts. Re-encoding to PNG inside the app's files dir both makes
 * saved cards durable and strips EXIF/GPS metadata from user photos.
 */
class LocalImageStore(private val rootDir: File) {

    fun import(context: Context, uri: Uri): String? {
        val decoded = readBounded(context, uri)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        return decoded?.let { bitmap ->
            val scaled = scaleIfNeeded(bitmap)
            val dir = File(rootDir, "images").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.png")
            FileOutputStream(file).use { scaled.compress(Bitmap.CompressFormat.PNG, 100, it) }
            "images/${file.name}"
        }
    }

    fun resolve(relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.startsWith("/") || relativePath.contains("..")) return null
        val file = File(rootDir, relativePath)
        val root = rootDir.canonicalPath
        return file.takeIf { it.canonicalPath.startsWith("$root/") && it.isFile }
    }

    fun loadBitmap(context: Context, pathOrUri: String?): Bitmap? {
        if (pathOrUri.isNullOrBlank()) return null
        return resolve(pathOrUri)?.let { BitmapFactory.decodeFile(it.absolutePath) }
            ?: runCatching {
                context.contentResolver.openInputStream(Uri.parse(pathOrUri))?.use(BitmapFactory::decodeStream)
            }.getOrNull()
    }

    fun prune(keep: Set<String>) {
        File(rootDir, "images").listFiles()
            ?.filter { "images/${it.name}" !in keep }
            ?.forEach { it.delete() }
    }

    private fun readBounded(context: Context, uri: Uri): ByteArray? =
        context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_BYTES) return null
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }

    private fun scaleIfNeeded(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= MAX_DIMENSION) return bitmap
        val ratio = MAX_DIMENSION.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap,
            maxOf(1, (bitmap.width * ratio).toInt()),
            maxOf(1, (bitmap.height * ratio).toInt()),
            true,
        )
    }

    private companion object {
        const val MAX_BYTES = 10L * 1024 * 1024
        const val MAX_DIMENSION = 1400
    }
}
