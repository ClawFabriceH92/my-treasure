package com.treasuremy.app.export

import android.content.Context
import android.provider.CallLog
import com.treasuremy.app.model.BackupSource
import com.treasuremy.app.model.OutputFormat
import com.treasuremy.app.model.SectionExportOutput
import com.treasuremy.app.util.VCardWriter
import com.treasuremy.app.util.csvEscape
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.put
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallLogExporter(private val context: Context) {

    private data class CallRecord(
        val number: String?,
        val cachedName: String?,
        val type: Int,
        val date: Long,
        val durationSec: Long
    )

    private fun typeLabel(type: Int): String = when (type) {
        CallLog.Calls.INCOMING_TYPE -> "entrant"
        CallLog.Calls.OUTGOING_TYPE -> "sortant"
        CallLog.Calls.MISSED_TYPE -> "manqué"
        CallLog.Calls.VOICEMAIL_TYPE -> "messagerie"
        CallLog.Calls.REJECTED_TYPE -> "rejeté"
        CallLog.Calls.BLOCKED_TYPE -> "bloqué"
        else -> "inconnu"
    }

    fun export(outDir: File, format: OutputFormat): SectionExportOutput {
        val records = mutableListOf<CallRecord>()
        val projection = arrayOf(
            CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION
        )
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI, projection, null, null, "${CallLog.Calls.DATE} ASC"
        )?.use { cursor ->
            val numberIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
            val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
            val durationIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
            while (cursor.moveToNext()) {
                records.add(
                    CallRecord(
                        number = cursor.getString(numberIdx),
                        cachedName = cursor.getString(nameIdx),
                        type = cursor.getInt(typeIdx),
                        date = cursor.getLong(dateIdx),
                        durationSec = cursor.getLong(durationIdx)
                    )
                )
            }
        }

        var bytesWritten = 0L
        if (format != OutputFormat.CSV) {
            val jsonFile = File(outDir, "call_log.json")
            val array: JsonArray = buildJsonArray {
                records.forEach { r ->
                    addJsonObject {
                        put("number", r.number)
                        put("cachedName", r.cachedName)
                        put("type", typeLabel(r.type))
                        put("date", r.date)
                        put("durationSec", r.durationSec)
                    }
                }
            }
            jsonFile.writeText(array.toString())
            bytesWritten += jsonFile.length()
        }
        if (format != OutputFormat.JSON) {
            val csvFile = File(outDir, "call_log.csv")
            csvFile.bufferedWriter().use { w ->
                w.write("number,cachedName,type,date,durationSec\n")
                records.forEach { r ->
                    w.write(
                        "${csvEscape(r.number)},${csvEscape(r.cachedName)}," +
                            "${typeLabel(r.type)},${r.date},${r.durationSec}\n"
                    )
                }
            }
            bytesWritten += csvFile.length()
        }

        // vCard : un pseudo-contact par appel (nom + numéro + métadonnées de l'appel en note),
        // faute d'API publique de journal d'appels au format vCard standard.
        val vcfFile = File(outDir, "call_log.vcf")
        val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
        vcfFile.bufferedWriter().use { w ->
            records.forEach { r ->
                val name = r.cachedName ?: r.number ?: "Numéro inconnu"
                val note = "Appel ${typeLabel(r.type)} le ${dateFormat.format(Date(r.date))} " +
                    "- durée ${r.durationSec}s"
                w.write(VCardWriter.callLogCard(name, r.number ?: "", note))
            }
        }
        bytesWritten += vcfFile.length()

        return SectionExportOutput(BackupSource.CALL_LOG, records.size, bytesWritten)
    }
}
