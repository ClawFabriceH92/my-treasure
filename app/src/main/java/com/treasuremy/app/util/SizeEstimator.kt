package com.treasuremy.app.util

import android.content.Context
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Telephony
import com.treasuremy.app.model.BackupSource
import com.treasuremy.app.model.SourceConfig

/** Estimation de la taille avant export : exacte pour les médias, approximative pour les données structurées. */
object SizeEstimator {

    private const val AVG_SMS_BYTES = 220L
    private const val AVG_CALL_BYTES = 180L
    private const val AVG_CONTACT_BYTES = 320L

    fun estimate(context: Context, sourceConfig: SourceConfig): Long {
        val maxBytes = sourceConfig.maxSizeMb?.let { it.toLong() * 1024 * 1024 }
        val raw = when (sourceConfig.source) {
            BackupSource.SMS -> countRows(context, Telephony.Sms.CONTENT_URI) * AVG_SMS_BYTES
            BackupSource.CALL_LOG -> countRows(context, CallLog.Calls.CONTENT_URI) * AVG_CALL_BYTES
            BackupSource.CONTACTS -> countRows(context, ContactsContract.Contacts.CONTENT_URI) * AVG_CONTACT_BYTES
            BackupSource.PHOTOS -> sumMediaSize(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            BackupSource.VIDEOS -> sumMediaSize(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            BackupSource.MUSIC -> sumMediaSize(context, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        }
        return if (maxBytes != null) minOf(raw, maxBytes) else raw
    }

    private fun countRows(context: Context, uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf("_id"), null, null, null)?.use { it.count.toLong() } ?: 0L
    }.getOrDefault(0L)

    private fun sumMediaSize(context: Context, uri: Uri): Long = runCatching {
        var total = 0L
        context.contentResolver.query(
            uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null
        )?.use { cursor ->
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            while (cursor.moveToNext()) total += cursor.getLong(sizeIdx)
        }
        total
    }.getOrDefault(0L)
}
