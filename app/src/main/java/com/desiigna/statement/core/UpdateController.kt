package com.desiigna.statement.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Android-facing side of the GitHub update check; no auto-install, no auto-launch. */
class UpdateController(private val context: Context) {
    suspend fun check(currentVersionName: String, currentVersionCode: Int): UpdateChecker.UpdateResult =
        withContext(Dispatchers.IO) { UpdateChecker.check(currentVersionName, currentVersionCode) }

    /** Opens the chosen URL only after explicit user confirmation. Returns false if no handler exists. */
    fun openRelease(result: UpdateChecker.UpdateResult.UpdateAvailable, directApk: Boolean = false): Boolean = try {
        val target = if (directApk) result.latest.downloadUrl else result.latest.htmlUrl
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}
