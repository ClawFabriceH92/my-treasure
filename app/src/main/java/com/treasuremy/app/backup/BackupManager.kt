package com.treasuremy.app.backup

import android.content.Context
import android.provider.MediaStore
import com.treasuremy.app.export.CallLogExporter
import com.treasuremy.app.export.ContactsExporter
import com.treasuremy.app.export.ExportProgress
import com.treasuremy.app.export.MediaExporter
import com.treasuremy.app.export.SmsExporter
import com.treasuremy.app.model.BackupSource
import com.treasuremy.app.model.ExportConfig
import com.treasuremy.app.model.ExportManifest
import com.treasuremy.app.model.ExportResult
import com.treasuremy.app.model.SectionExportOutput
import com.treasuremy.app.model.SectionReport
import com.treasuremy.app.util.DownloadsWriter
import com.treasuremy.app.util.Sha256
import com.treasuremy.app.zip.ZipBuilder
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class BackupManager(private val context: Context) {

    fun export(config: ExportConfig): Flow<ExportProgress> = flow {
        val enabledSources = config.enabledSources
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).apply {
            timeZone = TimeZone.getDefault()
        }.format(System.currentTimeMillis())
        val zipName = "treasuremy_$timestamp.zip"

        val stagingRoot = File(context.cacheDir, "export_$timestamp")
        stagingRoot.mkdirs()

        val sectionOutputs = mutableListOf<SectionExportOutput>()
        var itemsProcessedSoFar = 0

        try {
            for (sourceConfig in enabledSources) {
                if (!currentCoroutineContext().isActive) {
                    emit(ExportProgress.Cancelled)
                    stagingRoot.deleteRecursively()
                    return@flow
                }

                emit(
                    ExportProgress.Running(
                        stage = "Traitement",
                        currentSource = sourceConfig.source.label,
                        itemsProcessed = itemsProcessedSoFar,
                        currentSizeBytes = stagingRoot.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                    )
                )

                val sectionDir = File(stagingRoot, sourceConfig.source.name.lowercase())
                sectionDir.mkdirs()
                val maxBytes = sourceConfig.maxSizeMb?.let { it.toLong() * 1024 * 1024 }

                val output = when (sourceConfig.source) {
                    BackupSource.SMS -> SmsExporter(context).export(sectionDir, config.outputFormat)
                    BackupSource.CALL_LOG -> CallLogExporter(context).export(sectionDir, config.outputFormat)
                    BackupSource.CONTACTS -> ContactsExporter(context).export(sectionDir, config.outputFormat)
                    BackupSource.PHOTOS -> MediaExporter(context).export(
                        BackupSource.PHOTOS, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, sectionDir, maxBytes
                    )
                    BackupSource.VIDEOS -> MediaExporter(context).export(
                        BackupSource.VIDEOS, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, sectionDir, maxBytes
                    )
                    BackupSource.MUSIC -> MediaExporter(context).export(
                        BackupSource.MUSIC, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, sectionDir, maxBytes
                    )
                }

                sectionOutputs.add(output)
                itemsProcessedSoFar += output.itemCount
            }

            emit(
                ExportProgress.Running(
                    stage = "Compression",
                    currentSource = null,
                    itemsProcessed = itemsProcessedSoFar,
                    currentSizeBytes = stagingRoot.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                )
            )

            val exportedDir = context.getExternalFilesDir(null) ?: context.filesDir
            val finalZip = File(exportedDir, zipName)
            ZipBuilder.build(stagingRoot, finalZip, if (config.encrypt) config.password else null)

            val sha256 = Sha256.of(finalZip)
            val manifest = ExportManifest(
                createdAtEpochMs = System.currentTimeMillis(),
                appVersion = "1.0.0",
                encrypted = config.encrypt,
                sections = sectionOutputs.map {
                    SectionReport(it.source.label, it.itemCount, it.sizeBytes, it.skippedForSizeLimit)
                },
                totalSizeBytes = finalZip.length()
            )
            val manifestFile = File(exportedDir, "$zipName.manifest.json")
            manifestFile.writeText(Json { prettyPrint = true }.encodeToString(ExportManifest.serializer(), manifest))

            runCatching { DownloadsWriter.copyToDownloads(context, finalZip, zipName) }

            stagingRoot.deleteRecursively()

            emit(ExportProgress.Done(ExportResult(finalZip, sha256, manifest)))
        } catch (e: Exception) {
            stagingRoot.deleteRecursively()
            emit(ExportProgress.Failed(e.message ?: "Erreur inconnue pendant l'export"))
        }
    }
}
