package com.treasuremy.app.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Copie un fichier local vers le dossier public Téléchargements.
 * - API 29+ : MediaStore.Downloads, aucune permission requise.
 * - API 26-28 : écriture directe (nécessite WRITE_EXTERNAL_STORAGE, storage legacy).
 */
object DownloadsWriter {

    fun copyToDownloads(context: Context, source: File, displayName: String): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            copyViaMediaStore(context, source, displayName)
        } else {
            copyLegacy(source, displayName)
        }
    }

    private fun copyViaMediaStore(context: Context, source: File, displayName: String): String {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, displayName)
            put(MediaStore.Downloads.MIME_TYPE, "application/zip")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Impossible de créer l'entrée MediaStore pour $displayName")
        resolver.openOutputStream(itemUri)?.use { out ->
            source.inputStream().use { it.copyTo(out) }
        } ?: error("Impossible d'ouvrir le flux d'écriture pour $displayName")
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(itemUri, values, null, null)
        return "Téléchargements/$displayName"
    }

    private fun copyLegacy(source: File, displayName: String): String {
        @Suppress("DEPRECATION")
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) downloadsDir.mkdirs()
        val dest = File(downloadsDir, displayName)
        source.copyTo(dest, overwrite = true)
        return "Téléchargements/$displayName"
    }
}
