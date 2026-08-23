package com.treasuremy.app.export

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.treasuremy.app.model.BackupSource
import com.treasuremy.app.model.SectionExportOutput
import java.io.File

/**
 * Exporteur générique pour Photos / Vidéos / Musiques : copie brute des fichiers via
 * MediaStore + ContentResolver (aucun accès direct au système de fichiers requis).
 */
class MediaExporter(private val context: Context) {

    fun export(
        source: BackupSource,
        collection: Uri,
        outDir: File,
        maxSizeBytes: Long?
    ): SectionExportOutput {
        val resolver = context.contentResolver
        var totalBytes = 0L
        var itemCount = 0
        var skipped = 0

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE
        )

        resolver.query(collection, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)

            while (cursor.moveToNext()) {
                val size = cursor.getLong(sizeIdx)
                if (maxSizeBytes != null && totalBytes + size > maxSizeBytes) {
                    skipped++
                    continue
                }

                val id = cursor.getLong(idIdx)
                val name = cursor.getString(nameIdx) ?: "item_$id"
                val itemUri = Uri.withAppendedPath(collection, id.toString())
                val destFile = uniqueFile(outDir, name)

                try {
                    resolver.openInputStream(itemUri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    totalBytes += destFile.length()
                    itemCount++
                } catch (e: SecurityException) {
                    skipped++
                }
            }
        }

        return SectionExportOutput(source, itemCount, totalBytes, skipped)
    }

    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        var counter = 1
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        while (candidate.exists()) {
            candidate = File(dir, "${base}_$counter$ext")
            counter++
        }
        return candidate
    }
}
