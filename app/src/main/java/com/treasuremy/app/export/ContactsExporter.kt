package com.treasuremy.app.export

import android.content.Context
import android.provider.ContactsContract
import com.treasuremy.app.model.BackupSource
import com.treasuremy.app.model.OutputFormat
import com.treasuremy.app.model.SectionExportOutput
import com.treasuremy.app.util.VCardWriter
import java.io.File

class ContactsExporter(private val context: Context) {

    private data class Contact(
        val name: String,
        val phones: MutableList<String> = mutableListOf(),
        val emails: MutableList<String> = mutableListOf()
    )

    fun export(outDir: File, @Suppress("UNUSED_PARAMETER") format: OutputFormat): SectionExportOutput {
        val contactsById = LinkedHashMap<String, Contact>()
        val resolver = context.contentResolver

        resolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME),
            null, null, null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val id = cursor.getString(idIdx)
                val name = cursor.getString(nameIdx) ?: "Sans nom"
                contactsById[id] = Contact(name)
            }
        }

        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val numberIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val id = cursor.getString(idIdx)
                val number = cursor.getString(numberIdx) ?: continue
                contactsById[id]?.phones?.add(number)
            }
        }

        resolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Email.CONTACT_ID, ContactsContract.CommonDataKinds.Email.ADDRESS),
            null, null, null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
            val addressIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Email.ADDRESS)
            while (cursor.moveToNext()) {
                val id = cursor.getString(idIdx)
                val address = cursor.getString(addressIdx) ?: continue
                contactsById[id]?.emails?.add(address)
            }
        }

        val vcfFile = File(outDir, "contacts.vcf")
        vcfFile.bufferedWriter().use { w ->
            contactsById.values.forEach { c ->
                w.write(VCardWriter.contactCard(c.name, c.phones, c.emails))
            }
        }

        return SectionExportOutput(BackupSource.CONTACTS, contactsById.size, vcfFile.length())
    }
}
