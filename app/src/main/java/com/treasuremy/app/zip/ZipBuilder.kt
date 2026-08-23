package com.treasuremy.app.zip

import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionLevel
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Construit l'archive finale à partir d'un dossier de staging.
 * - Sans mot de passe : ZIP standard (java.util.zip), rapide.
 * - Avec mot de passe : ZIP chiffré AES-256 via zip4j (commons-compress ne supporte pas
 *   fiablement l'écriture de ZIP AES).
 */
object ZipBuilder {

    fun build(stagingDir: File, outputZip: File, password: String?) {
        if (password.isNullOrEmpty()) {
            buildStandardZip(stagingDir, outputZip)
        } else {
            buildEncryptedZip(stagingDir, outputZip, password)
        }
    }

    private fun buildStandardZip(stagingDir: File, outputZip: File) {
        ZipOutputStream(outputZip.outputStream().buffered()).use { zos ->
            stagingDir.walkTopDown().filter { it.isFile }.forEach { file ->
                val entryName = file.relativeTo(stagingDir).path.replace(File.separatorChar, '/')
                zos.putNextEntry(ZipEntry(entryName))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }

    private fun buildEncryptedZip(stagingDir: File, outputZip: File, password: String) {
        if (outputZip.exists()) outputZip.delete()
        val zipFile = ZipFile(outputZip, password.toCharArray())
        val params = ZipParameters().apply {
            isEncryptFiles = true
            encryptionMethod = EncryptionMethod.AES
            aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
            compressionLevel = CompressionLevel.NORMAL
        }
        stagingDir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                zipFile.addFolder(child, params)
            } else {
                zipFile.addFile(child, params)
            }
        }
    }
}
