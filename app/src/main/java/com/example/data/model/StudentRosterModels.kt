package com.example.data.model

import android.content.Context
import android.net.Uri
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

data class RosterStudent(
    val id: String,
    val name: String,
    val nisn: String = "",
    val className: String = "Kelas 7A",
    val gender: String = ""
)

object StudentRosterParser {
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024 // 2 MB cap
    const val MAX_IMPORT_ROWS = 500
    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    fun sanitizeCell(raw: String, maxLen: Int = 80): String {
        val trimmed = raw.trim().replace("\uFEFF", "")
        val safe = if (trimmed.isNotEmpty() && trimmed[0] in FORMULA_PREFIXES && trimmed.length > 1 && trimmed[0] != '-') {
            trimmed.drop(1).trim()
        } else if (trimmed.startsWith("'") && trimmed.length > 1 && trimmed[1] in FORMULA_PREFIXES) {
            trimmed.drop(1).trim()
        } else {
            trimmed
        }
        return safe.replace(Regex("[\\u0000-\\u001F]"), " ").trim().take(maxLen)
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        defaultClassName: String = "Kelas 7A"
    ): Result<List<RosterStudent>> = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                readBoundedBytes(input, MAX_IMPORT_BYTES)
            } ?: throw IllegalStateException("Tidak dapat membuka berkas yang dipilih.")

            require(bytes.isNotEmpty()) { "Berkas kosong." }
            val isZipXlsx = bytes.size >= 4 &&
                bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
                (mime.contains("spreadsheet") || mime.contains("excel") || uri.toString().lowercase().contains(".xlsx") || true)

            val rawRows = if (isZipXlsx && (mime.contains("spreadsheet") || uri.toString().lowercase().contains(".xlsx") || hasXlsxEntries(bytes))) {
                parseXlsxRows(bytes)
            } else {
                val text = String(bytes, Charsets.UTF_8)
                parseCsvRows(text)
            }

            rowsToStudents(rawRows, defaultClassName)
        }
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val buf = ByteArray(4096)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            total += read
            require(total <= maxBytes) { "Ukuran berkas melebihi batas aman 2 MB." }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun hasXlsxEntries(bytes: ByteArray): Boolean = runCatching {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.startsWith("xl/worksheets/")) return true
                entry = zis.nextEntry
            }
        }
        false
    }.getOrDefault(false)

    fun parseCsvRows(text: String): List<List<String>> {
        val lines = text.replace("\uFEFF", "").replace("\r\n", "\n").replace("\r", "\n")
            .split("\n")
            .filter { it.isNotBlank() }
            .take(MAX_IMPORT_ROWS + 5)
        if (lines.isEmpty()) return emptyList()
        val sample = lines.first()
        val delimiter = when {
            sample.count { it == ';' } > sample.count { it == ',' } -> ';'
            sample.count { it == '\t' } > sample.count { it == ',' } -> '\t'
            else -> ','
        }
        return lines.map { splitCsvLine(it, delimiter) }
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == delimiter && !inQuotes -> {
                    result.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        result.add(sb.toString())
        return result
    }

    private fun parseXlsxRows(bytes: ByteArray): List<List<String>> {
        var sharedStringsXml: ByteArray? = null
        var firstSheetXml: ByteArray? = null
        var totalUnzipped = 0
        val maxUnzipped = 8 * 1024 * 1024

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when {
                    entry.name.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                        val content = readBoundedBytes(zis, maxUnzipped - totalUnzipped)
                        totalUnzipped += content.size
                        sharedStringsXml = content
                    }
                    entry.name.equals("xl/worksheets/sheet1.xml", ignoreCase = true) ||
                        (firstSheetXml == null && entry.name.startsWith("xl/worksheets/sheet") && entry.name.endsWith(".xml")) -> {
                        val content = readBoundedBytes(zis, maxUnzipped - totalUnzipped)
                        totalUnzipped += content.size
                        firstSheetXml = content
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sheetBytes = firstSheetXml ?: throw IllegalStateException("Lembar kerja (sheet1) tidak ditemukan dalam file Excel.")
        val sharedStrings = sharedStringsXml?.let(::parseSharedStrings) ?: emptyList()
        return parseWorksheetXml(sheetBytes, sharedStrings)
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var inSi = false
        var inT = false
        val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> { inSi = true; sb.clear() }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) sb.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> { inSi = false; list.add(sb.toString()) }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var currentRow = mutableMapOf<Int, String>()
        var currentColIdx = 0
        var currentType = ""
        var inValue = false
        var inInlineT = false
        val valueBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && rows.size < MAX_IMPORT_ROWS + 5) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableMapOf()
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r").orEmpty()
                        currentColIdx = columnIndexFromRef(ref).coerceAtLeast(currentRow.size)
                        currentType = parser.getAttributeValue(null, "t").orEmpty()
                        valueBuf.clear()
                    }
                    "v" -> inValue = true
                    "t" -> inInlineT = true
                }
                XmlPullParser.TEXT -> if (inValue || inInlineT) valueBuf.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inValue = false
                    "t" -> inInlineT = false
                    "c" -> {
                        val raw = valueBuf.toString()
                        val resolved = when (currentType) {
                            "s" -> sharedStrings.getOrNull(raw.trim().toIntOrNull() ?: -1).orEmpty()
                            else -> raw
                        }
                        currentRow[currentColIdx] = resolved
                        currentType = ""
                    }
                    "row" -> {
                        if (currentRow.isNotEmpty()) {
                            val maxCol = (currentRow.keys.maxOrNull() ?: 0).coerceAtMost(20)
                            rows.add((0..maxCol).map { currentRow[it].orEmpty() })
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndexFromRef(ref: String): Int {
        var idx = 0
        var found = false
        for (ch in ref) {
            if (ch in 'A'..'Z' || ch in 'a'..'z') {
                found = true
                idx = idx * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return if (found) idx - 1 else 0
    }

    fun rowsToStudents(
        rows: List<List<String>>,
        defaultClassName: String = "Kelas 7A"
    ): List<RosterStudent> {
        if (rows.isEmpty()) return emptyList()
        var nameCol = -1
        var nisnCol = -1
        var classCol = -1
        var genderCol = -1
        var startRow = 0

        val scanLimit = minOf(5, rows.size)
        for (r in 0 until scanLimit) {
            val lower = rows[r].map { it.trim().lowercase() }
            val nIdx = lower.indexOfFirst {
                it.contains("nama") || it.contains("peserta didik") || it.contains("siswa")
            }
            if (nIdx >= 0) {
                nameCol = nIdx
                nisnCol = lower.indexOfFirst { it.contains("nisn") || it.contains("nis") || it.contains("induk") }
                classCol = lower.indexOfFirst { it.contains("kelas") || it.contains("rombel") }
                genderCol = lower.indexOfFirst { it == "jk" || it == "l/p" || it.contains("kelamin") || it.contains("gender") }
                startRow = r + 1
                break
            }
        }

        // Fallback if file has no header row
        if (nameCol < 0) {
            val sample = rows.first()
            nameCol = if (sample.size >= 2 && sample[0].trim().all { it.isDigit() }) 1 else 0
            if (sample.size >= 3 && nisnCol < 0) nisnCol = nameCol + 1
            if (sample.size >= 4 && classCol < 0) classCol = nameCol + 2
        }

        val out = mutableListOf<RosterStudent>()
        for (r in startRow until rows.size) {
            if (out.size >= MAX_IMPORT_ROWS) break
            val row = rows[r]
            val name = sanitizeCell(row.getOrElse(nameCol) { "" }, 80)
            if (name.isBlank() || name.equals("nama", ignoreCase = true) || name.length < 2) continue
            val nisn = if (nisnCol >= 0) sanitizeCell(row.getOrElse(nisnCol) { "" }, 24) else ""
            val cls = if (classCol >= 0) sanitizeCell(row.getOrElse(classCol) { "" }, 40).ifBlank { defaultClassName } else defaultClassName
            val jkRaw = if (genderCol >= 0) sanitizeCell(row.getOrElse(genderCol) { "" }, 12).uppercase() else ""
            val jk = when {
                jkRaw.startsWith("L") -> "L"
                jkRaw.startsWith("P") -> "P"
                else -> jkRaw
            }
            out.add(
                RosterStudent(
                    id = "rst_${System.currentTimeMillis()}_${out.size}",
                    name = name,
                    nisn = nisn,
                    className = cls,
                    gender = jk
                )
            )
        }
        return out
    }

    fun buildTemplateCsv(): String = buildString {
        appendLine("No,Nama Peserta Didik,NISN,Kelas,L/P")
        appendLine("1,Budi Santoso,0091234501,Kelas 7A,L")
        appendLine("2,Siti Aminah,0091234502,Kelas 7A,P")
        appendLine("3,Andi Pratama,0091234503,Kelas 7A,L")
    }
}
