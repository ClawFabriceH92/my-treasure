package com.treasuremy.app.util

/**
 * Générateur minimal de vCard 3.0 fait main : android.vcard n'est pas une API publique du SDK,
 * ce n'est donc pas une base fiable pour l'export.
 */
object VCardWriter {

    fun escape(value: String): String =
        value.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\n", "\\n")

    fun contactCard(name: String, phones: List<String>, emails: List<String>): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCARD\r\n")
        sb.append("VERSION:3.0\r\n")
        sb.append("FN:").append(escape(name)).append("\r\n")
        sb.append("N:").append(escape(name)).append(";;;;\r\n")
        phones.forEach { sb.append("TEL;TYPE=CELL:").append(escape(it)).append("\r\n") }
        emails.forEach { sb.append("EMAIL:").append(escape(it)).append("\r\n") }
        sb.append("END:VCARD\r\n")
        return sb.toString()
    }

    fun callLogCard(name: String, number: String, note: String): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCARD\r\n")
        sb.append("VERSION:3.0\r\n")
        sb.append("FN:").append(escape(name)).append("\r\n")
        sb.append("N:").append(escape(name)).append(";;;;\r\n")
        sb.append("TEL;TYPE=CELL:").append(escape(number)).append("\r\n")
        sb.append("NOTE:").append(escape(note)).append("\r\n")
        sb.append("END:VCARD\r\n")
        return sb.toString()
    }
}
