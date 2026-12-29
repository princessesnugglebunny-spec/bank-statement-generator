package com.desiigna.statement

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.widget.Toast
import com.desiigna.statement.core.DocumentExporter

/** Small Activity/Context helpers kept out of MainActivity's composition root. */
internal fun Context.piraxToast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

internal fun Activity.piraxShare(
    exporter: DocumentExporter,
    uri: Uri?,
    mime: String,
    title: String,
    emptyMessage: String,
) {
    if (uri == null) {
        piraxToast(emptyMessage)
        return
    }
    if (!exporter.share(uri, mime, title)) piraxToast("No app available to share this file")
}

internal fun Context.installPiraxCrashHandler() {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        runCatching {
            val trace = android.util.Log.getStackTraceString(throwable)
            java.io.File(filesDir, "crash.txt").writeText(
                "thread=${thread.name}\n${throwable::class.java.name}: ${throwable.message}\n$trace"
            )
        }
        previous?.uncaughtException(thread, throwable)
    }
}
