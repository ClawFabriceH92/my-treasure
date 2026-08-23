package com.treasuremy.app.export

import android.content.Context
import android.provider.Telephony
import com.treasuremy.app.model.BackupSource
import com.treasuremy.app.model.OutputFormat
import com.treasuremy.app.model.SectionExportOutput
import com.treasuremy.app.util.csvEscape
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.put
import java.io.File

class SmsExporter(private val context: Context) {

    private data class SmsRecord(val address: String?, val date: Long, val type: Int, val body: String?)

    fun export(outDir: File, format: OutputFormat): SectionExportOutput {
        val records = mutableListOf<SmsRecord>()
        val projection = arrayOf(
            Telephony.Sms.ADDRESS, Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.BODY
        )
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI, projection, null, null, "${Telephony.Sms.DATE} ASC"
        )?.use { cursor ->
            val addressIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
            val typeIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
            val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
            while (cursor.moveToNext()) {
                records.add(
                    SmsRecord(
                        address = cursor.getString(addressIdx),
                        date = cursor.getLong(dateIdx),
                        type = cursor.getInt(typeIdx),
                        body = cursor.getString(bodyIdx)
                    )
                )
            }
        }

        var bytesWritten = 0L
        if (format != OutputFormat.CSV) {
            val jsonFile = File(outDir, "sms.json")
            val array: JsonArray = buildJsonArray {
                records.forEach { r ->
                    addJsonObject {
                        put("address", r.address)
                        put("date", r.date)
                        put("type", r.type)
                        put("body", r.body)
                    }
                }
            }
            jsonFile.writeText(array.toString())
            bytesWritten += jsonFile.length()
        }
        if (format != OutputFormat.JSON) {
            val csvFile = File(outDir, "sms.csv")
            csvFile.bufferedWriter().use { w ->
                w.write("address,date,type,body\n")
                records.forEach { r ->
                    w.write("${csvEscape(r.address)},${r.date},${r.type},${csvEscape(r.body)}\n")
                }
            }
            bytesWritten += csvFile.length()
        }

        return SectionExportOutput(BackupSource.SMS, records.size, bytesWritten)
    }
}
