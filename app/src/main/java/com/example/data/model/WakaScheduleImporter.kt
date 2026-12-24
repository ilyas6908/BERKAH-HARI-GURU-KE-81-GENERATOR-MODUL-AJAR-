package com.example.data.model

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

data class WakaImportResult(
    val entries: List<MasterScheduleEntry>,
    val skippedCount: Int,
    val formatLabel: String,
    val warning: String = ""
)

/**
 * Imports timetable CSV or Excel (.xlsx) files (including aSc Timetables CSV exports
 * or SIM Sekolah template sheets) into MasterScheduleEntry items.
 */
object WakaScheduleImporter {

    private const val MAX_UNZIPPED = 6 * 1024 * 1024
    private const val MAX_ROWS = 1500

    fun sampleCsvTemplate(): String = buildString {
        appendLine("Hari,Jam,JP,Kelas,Mapel,Guru,Ruang")
        appendLine("Senin,1,2,VII-A,Matematika,Budi Santoso,R.101")
        appendLine("Senin,3,2,VII-A,Bahasa Indonesia,Siti Aminah,R.101")
        appendLine("Selasa,1,2,VII-B,IPA,Rina Wijaya,Lab IPA")
        appendLine("Jumat,1,2,VIII-A,Informatika,Ilyas Auliya,Lab Komputer")
    }

    fun parseBytes(bytes: ByteArray, fileName: String): WakaImportResult {
        val isZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
        return if (isZip || fileName.endsWith(".xlsx", ignoreCase = true)) {
            val rows = readFirstXlsxSheet(bytes)
            parseRows(rows, "Excel (.xlsx)")
        } else {
            val rows = StudentRosterParser.parseCsvRows(String(bytes, Charsets.UTF_8))
            parseRows(rows, "CSV / Teks")
        }
    }

    private fun parseRows(rows: List<List<String>>, formatLabel: String): WakaImportResult {
        if (rows.isEmpty()) return WakaImportResult(emptyList(), 0, formatLabel, "File kosong.")
        val headerIdx = rows.indexOfFirst { row ->
            val joined = row.joinToString(" ").lowercase(Locale.ROOT)
            (joined.contains("hari") || joined.contains("day")) &&
                (joined.contains("kelas") || joined.contains("class") || joined.contains("mapel") || joined.contains("subject"))
        }
        val headers = if (headerIdx >= 0) rows[headerIdx].map { it.trim().lowercase(Locale.ROOT) } else emptyList()
        val dataRows = if (headerIdx >= 0) rows.drop(headerIdx + 1) else rows

        fun idxOf(vararg tokens: String, fallback: Int): Int {
            if (headers.isEmpty()) return fallback
            val found = headers.indexOfFirst { h -> tokens.any { t -> h.contains(t) } }
            return if (found >= 0) found else fallback
        }

        val cDay = idxOf("hari", "day", fallback = 0)
        val cPeriod = idxOf("jam", "period", "ke", "slot", fallback = 1)
        val cJp = idxOf("jp", "durasi", "duration", "jumlah", fallback = -1)
        val cClass = idxOf("kelas", "class", "rombel", fallback = if (cJp >= 0) 3 else 2)
        val cSubj = idxOf("mapel", "mata pelajaran", "subject", "pelajaran", fallback = if (cJp >= 0) 4 else 3)
        val cTeacher = idxOf("guru", "teacher", "pengampu", "nama", fallback = if (cJp >= 0) 5 else 4)
        val cRoom = idxOf("ruang", "room", "lab", "lokasi", fallback = if (cJp >= 0) 6 else 5)

        val entries = mutableListOf<MasterScheduleEntry>()
        var skipped = 0
        for (row in dataRows) {
            if (row.all { it.isBlank() }) continue
            val dayRaw = row.getOrNull(cDay).orEmpty().trim()
            val day = parseDay(dayRaw)
            val periodRaw = row.getOrNull(cPeriod).orEmpty().trim()
            val (periodStart, inferredJp) = parsePeriodAndJp(periodRaw)
            val explicitJp = if (cJp >= 0) row.getOrNull(cJp)?.trim()?.toIntOrNull() else null
            val jp = (explicitJp ?: inferredJp).coerceIn(1, 6)
            val cls = row.getOrNull(cClass).orEmpty().trim()
            val subj = row.getOrNull(cSubj).orEmpty().trim()
            val teacher = row.getOrNull(cTeacher).orEmpty().trim()
            val room = row.getOrNull(cRoom).orEmpty().trim()

            if (day == null || cls.isBlank() || subj.isBlank() || teacher.isBlank()) {
                skipped++
                continue
            }
            entries.add(
                MasterScheduleEntry(
                    id = "imp_${UUID.randomUUID().toString().take(8)}",
                    day = day,
                    periodNumber = periodStart.coerceIn(1, 12),
                    className = cls,
                    subject = subj,
                    teacherName = teacher,
                    room = room,
                    jpCount = jp
                )
            )
        }

        val warn = if (entries.isEmpty()) "Tidak ada baris jadwal valid. Pastikan header berisi Hari, Jam, Kelas, Mapel, Guru." else ""
        return WakaImportResult(entries, skipped, formatLabel, warn)
    }

    private fun parseDay(raw: String): DayOfWeekId? {
        val d = raw.lowercase(Locale.ROOT).replace("'", "")
        return when {
            d.startsWith("sen") || d.startsWith("mon") -> DayOfWeekId.SENIN
            d.startsWith("sel") || d.startsWith("tue") -> DayOfWeekId.SELASA
            d.startsWith("rab") || d.startsWith("wed") -> DayOfWeekId.RABU
            d.startsWith("kam") || d.startsWith("thu") -> DayOfWeekId.KAMIS
            d.startsWith("jum") || d.startsWith("fri") -> DayOfWeekId.JUMAT
            d.startsWith("sab") || d.startsWith("sat") -> DayOfWeekId.SABTU
            else -> null
        }
    }

    private fun parsePeriodAndJp(raw: String): Pair<Int, Int> {
        val nums = Regex("\\d+").findAll(raw).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.isEmpty()) return 1 to 1
        if (nums.size >= 2 && nums[1] >= nums[0]) {
            return nums[0] to (nums[1] - nums[0] + 1).coerceIn(1, 6)
        }
        return nums[0] to 1
    }

    private fun readFirstXlsxSheet(bytes: ByteArray): List<List<String>> {
        var sharedXml: ByteArray? = null
        val sheetXmls = mutableListOf<Pair<String, ByteArray>>()
        var total = 0
        runCatching {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var e = zis.nextEntry
                while (e != null && total < MAX_UNZIPPED) {
                    when {
                        e.name.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                            val b = readBounded(zis, MAX_UNZIPPED - total)
                            total += b.size
                            sharedXml = b
                        }
                        e.name.startsWith("xl/worksheets/sheet") && e.name.endsWith(".xml") -> {
                            val b = readBounded(zis, MAX_UNZIPPED - total)
                            total += b.size
                            sheetXmls.add(e.name to b)
                        }
                    }
                    zis.closeEntry()
                    e = zis.nextEntry
                }
            }
        }
        val firstSheet = sheetXmls.minByOrNull { it.first }?.second ?: return emptyList()
        val sharedStrings = sharedXml?.let(::parseSharedStrings).orEmpty()
        return parseWorksheet(firstSheet, sharedStrings)
    }

    private fun readBounded(stream: ZipInputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var rem = maxBytes.coerceAtLeast(0)
        while (rem > 0) {
            val read = stream.read(buf, 0, minOf(buf.size, rem))
            if (read <= 0) break
            out.write(buf, 0, read)
            rem -= read
        }
        return out.toByteArray()
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var inSi = false
        var inT = false
        val sb = StringBuilder()
        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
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
            ev = parser.next()
        }
        return list
    }

    private fun parseWorksheet(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var currentRow = mutableMapOf<Int, String>()
        var colIdx = 0
        var cellType = ""
        var inV = false
        var inT = false
        val buf = StringBuilder()
        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT && rows.size < MAX_ROWS) {
            when (ev) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableMapOf()
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r").orEmpty()
                        colIdx = colIdxFromRef(ref).coerceAtLeast(currentRow.size)
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        buf.clear()
                    }
                    "v" -> inV = true
                    "t" -> inT = true
                }
                XmlPullParser.TEXT -> if (inV || inT) buf.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inV = false
                    "t" -> inT = false
                    "c" -> {
                        val raw = buf.toString()
                        currentRow[colIdx] = if (cellType == "s") {
                            sharedStrings.getOrNull(raw.trim().toIntOrNull() ?: -1).orEmpty()
                        } else raw
                        cellType = ""
                    }
                    "row" -> if (currentRow.isNotEmpty()) {
                        val maxCol = (currentRow.keys.maxOrNull() ?: 0).coerceAtMost(30)
                        rows.add((0..maxCol).map { currentRow[it].orEmpty() })
                    }
                }
            }
            ev = parser.next()
        }
        return rows
    }

    private fun colIdxFromRef(ref: String): Int {
        var idx = 0
        var found = false
        for (ch in ref) {
            if (ch in 'A'..'Z' || ch in 'a'..'z') {
                found = true
                idx = idx * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else break
        }
        return if (found) idx - 1 else 0
    }
}
