package com.rfksgn.myprayer.core.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns

/**
 * SRP: Single place for persisting read permissions on OpenDocument audio URIs and resolving display names,
 * eliminating duplicate ContentResolver code across SettingsScreen and RamadanScreen.
 */
object AudioDocumentHelper {

    fun persistAndResolveName(context: Context, uri: Uri, fallbackName: String): Pair<String, String> {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val name = resolveDisplayName(context, uri) ?: fallbackName
        return uri.toString() to name
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    cursor.getString(nameIndex)
                } else null
            }
        }.getOrNull()
    }
}
