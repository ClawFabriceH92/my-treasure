package com.treasuremy.app.model

import kotlinx.serialization.Serializable
import java.io.File

enum class BackupSource(val label: String, val permission: String?) {
    SMS("SMS", android.Manifest.permission.READ_SMS),
    CALL_LOG("Journal d'appels", android.Manifest.permission.READ_CALL_LOG),
    PHOTOS("Photos", android.Manifest.permission.READ_MEDIA_IMAGES),
    VIDEOS("Vidéos", android.Manifest.permission.READ_MEDIA_VIDEO),
    MUSIC("Musiques", android.Manifest.permission.READ_MEDIA_AUDIO),
    CONTACTS("Contacts", android.Manifest.permission.READ_CONTACTS)
}

enum class OutputFormat { JSON, CSV, BOTH }

data class SourceConfig(
    val source: BackupSource,
    val enabled: Boolean = false,
    val maxSizeMb: Int? = null
)

data class ExportConfig(
    val sources: List<SourceConfig>,
    val outputFormat: OutputFormat = OutputFormat.BOTH,
    val encrypt: Boolean = false,
    val password: String? = null
) {
    val enabledSources: List<SourceConfig> get() = sources.filter { it.enabled }
}

@Serializable
data class SectionReport(
    val source: String,
    val itemCount: Int,
    val sizeBytes: Long,
    val skippedForSizeLimit: Int = 0
)

@Serializable
data class ExportManifest(
    val createdAtEpochMs: Long,
    val appVersion: String,
    val encrypted: Boolean,
    val sections: List<SectionReport>,
    val totalSizeBytes: Long
)

data class ExportResult(
    val zipFile: File,
    val sha256: String,
    val manifest: ExportManifest
)

data class SectionExportOutput(
    val source: BackupSource,
    val itemCount: Int,
    val sizeBytes: Long,
    val skippedForSizeLimit: Int = 0
)
