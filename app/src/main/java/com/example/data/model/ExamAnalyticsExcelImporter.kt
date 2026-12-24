package com.example.data.model

import android.content.Context
import android.net.Uri
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt

/**
 * Imports exam analysis data directly from an external Excel (.xlsx) or CSV file
 * into an ExamAnalyticsReport. Supports:
 * 1) SakuGuru / Kemendikdasmen 4-sheet format (2_ANALISIS_SOAL / 2_ANALISIS_PG with KUNCI JAWABAN row)
 * 2) Simple score table CSV/XLSX (Nama, NISN, Nilai, optional Nilai Remedial / TP)
 */
object ExamAnalyticsExcelImporter {
    private const val MAX_BYTES = 2 * 1024 * 1024
    private const val MAX_UNZIPPED = 8 * 1024 * 1024
    private const val MAX_ROWS = 400
    private const val MAX_COLS = 65

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        defaultSubject: String,
        defaultClassName: String,
        academicYear: String,
        examDate: String,
        kktpThreshold: Double,
        enrichmentThreshold: Double
    ): Result<ExamAnalyticsReport> = withContext(Dispatchers.IO) {
        runCatching {
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
            val uriStr = uri.toString().lowercase(Locale.ROOT)
            val bytes = context.contentResolver.openInputStream(uri)?.use { readBounded(it, MAX_BYTES) }
                ?: throw IllegalStateException("Tidak dapat membuka berkas yang dipilih.")
            require(bytes.isNotEmpty()) { "Berkas kosong." }

            val isZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
            val sheets = if (isZip && (mime.contains("spreadsheet") || mime.contains("excel") || uriStr.contains(".xlsx") || hasXlsxWorksheets(bytes))) {
                readXlsxSheets(bytes)
            } else {
                val text = String(bytes, Charsets.UTF_8)
                listOf("CSV" to StudentRosterParser.parseCsvRows(text))
            }

            require(sheets.isNotEmpty()) { "Tidak ada lembar kerja yang terbaca." }

            // Try to pick the analysis sheet (sheet2 or sheet containing "KUNCI JAWABAN")
            val analysisSheet = sheets.firstOrNull { (_, rows) ->
                rows.any { row -> row.any { it.contains("KUNCI", ignoreCase = true) && it.contains("JAWABAN", ignoreCase = true) } }
            } ?: sheets.getOrNull(1)?.takeIf { it.second.size >= 4 } ?: sheets.first()

            val identitySheet = sheets.firstOrNull { (name, rows) ->
                name.contains("sheet1", ignoreCase = true) ||
                    rows.any { row -> row.any { it.contains("Satuan Pendidikan", ignoreCase = true) || it.contains("Mata Pelajaran", ignoreCase = true) } }
            }

            val parsedSubject = extractMetaValue(identitySheet?.second, "Mata Pelajaran").ifBlank { defaultSubject }
            val parsedClass = extractMetaValue(identitySheet?.second, "Kelas").ifBlank { defaultClassName }
            val parsedTitle = extractMetaValue(identitySheet?.second, "Jenis Asesmen").ifBlank { "Impor Excel Analisis" }

            val rows = analysisSheet.second
            val keyRowIdx = rows.indexOfFirst { row ->
                row.any { it.contains("KUNCI", ignoreCase = true) && it.contains("JAWABAN", ignoreCase = true) }
            }

            if (keyRowIdx >= 1) {
                parseItemAnalysisMatrix(
                    rows = rows,
                    keyRowIdx = keyRowIdx,
                    subject = parsedSubject,
                    className = parsedClass,
                    examTitle = parsedTitle,
                    academicYear = academicYear,
                    examDate = examDate,
                    kktpThreshold = kktpThreshold,
                    enrichmentThreshold = enrichmentThreshold
                )
            } else {
                parseSimpleScoreTable(
                    rows = rows,
                    subject = parsedSubject,
                    className = parsedClass,
                    examTitle = parsedTitle,
                    academicYear = academicYear,
                    examDate = examDate,
                    kktpThreshold = kktpThreshold,
                    enrichmentThreshold = enrichmentThreshold
                )
            }
        }
    }

    private fun parseItemAnalysisMatrix(
        rows: List<List<String>>,
        keyRowIdx: Int,
        subject: String,
        className: String,
        examTitle: String,
        academicYear: String,
        examDate: String,
        kktpThreshold: Double,
        enrichmentThreshold: Double
    ): ExamAnalyticsReport {
        val headerRow = rows[keyRowIdx - 1]
        val keyRow = rows[keyRowIdx]

        val nameCol = headerRow.indexOfFirst {
            it.contains("Nama", ignoreCase = true)
        }.takeIf { it >= 0 } ?: 1

        val stopCol = headerRow.indexOfFirst {
            val l = it.trim().lowercase(Locale.ROOT)
            l == "benar" || l == "salah" || l == "nilai" || l == "skor" || l.startsWith("status")
        }.takeIf { it > nameCol + 1 } ?: keyRow.size

        val itemCols = mutableListOf<Triple<Int, String, String>>() // colIdx, itemCode, keyDisplay
        for (c in (nameCol + 1) until stopCol) {
            val keyVal = keyRow.getOrNull(c).orEmpty().trim().uppercase(Locale.ROOT)
            if (keyVal.isBlank() || keyVal == "-" || keyVal.contains("KKTP") || keyVal.contains("OTOMATIS")) continue
            val hdr = headerRow.getOrNull(c).orEmpty().trim()
            val code = when {
                hdr.isBlank() -> "PG-${itemCols.size + 1}"
                hdr.all { it.isDigit() } -> "PG-$hdr"
                else -> StudentRosterParser.sanitizeCell(hdr, 14)
            }
            itemCols.add(Triple(c, code, keyVal.take(10)))
        }

        require(itemCols.isNotEmpty()) { "Kolom kunci jawaban tidak ditemukan pada baris KUNCI JAWABAN." }

        val studentRows = mutableListOf<ExamStudentMatrixRow>()
        for (rIdx in (keyRowIdx + 1) until rows.size) {
            val r = rows[rIdx]
            val rawName = StudentRosterParser.sanitizeCell(r.getOrNull(nameCol).orEmpty(), 60)
            if (rawName.isBlank()) continue
            val lower = rawName.lowercase(Locale.ROOT)
            if (lower.startsWith("jumlah siswa") || lower.startsWith("indeks") || lower.startsWith("kategori") ||
                lower.startsWith("daya pembeda") || lower.startsWith("persentase") || lower.startsWith("rekomendasi") ||
                lower.startsWith("rata-rata") || lower.startsWith("nilai tertinggi") || lower.startsWith("nilai terendah") ||
                lower.startsWith("siswa tuntas") || lower.startsWith("siswa remedial") || lower.startsWith("ketuntasan") ||
                lower.startsWith("distribusi")
            ) {
                break
            }

            val ansMap = mutableMapOf<String, String>()
            val okMap = mutableMapOf<String, Boolean>()
            var okCnt = 0
            var badCnt = 0
            itemCols.forEach { (c, code, keyVal) ->
                val ans = r.getOrNull(c).orEmpty().trim().uppercase(Locale.ROOT)
                ansMap[code] = ans.ifBlank { "-" }
                val isOk = ans.isNotBlank() && ans == keyVal
                okMap[code] = isOk
                if (isOk) okCnt++ else badCnt++
            }
            val score = if (itemCols.isEmpty()) 0.0 else ((okCnt * 1000.0) / itemCols.size).roundToInt() / 10.0
            studentRows.add(
                ExamStudentMatrixRow(
                    studentName = rawName,
                    nisn = "",
                    className = className,
                    answersByCode = ansMap,
                    correctByCode = okMap,
                    correctCount = okCnt,
                    wrongCount = badCnt,
                    finalScore = score,
                    statusKktp = if (score >= kktpThreshold) "TUNTAS" else "BELUM TUNTAS",
                    followUp = when {
                        score >= enrichmentThreshold -> "PENGAYAAN"
                        score >= kktpThreshold -> "TUNTAS"
                        else -> "REMEDIAL"
                    }
                )
            )
        }

        require(studentRows.isNotEmpty()) { "Belum ada baris siswa dengan jawaban pada file Excel." }

        val baseStats = itemCols.map { (_, code, keyVal) ->
            val section = when {
                code.startsWith("PGK", true) -> "PGK"
                code.startsWith("B/R", true) || code.startsWith("M-", true) -> "B/R-S/TR"
                code.startsWith("B/S", true) -> "B/S"
                code.startsWith("U-", true) || code.startsWith("ESAI", true) -> "Uraian"
                else -> "PG"
            }
            ExamItemStat(
                itemCode = code,
                sectionLabel = section,
                keyDisplay = keyVal,
                correctCount = 0,
                wrongCount = 0,
                totalStudents = studentRows.size,
                difficultyP = 0.0,
                difficultyCategory = ItemDifficultyCategory.SEDANG,
                discriminationD = 0.0,
                discriminationCategory = ItemDiscriminationCategory.CUKUP,
                recommendation = "Dipakai (Layak)"
            )
        }

        val draft = ExamAnalyticsReport(
            sourceLabel = "IMPOR",
            examTitle = examTitle,
            subject = subject,
            className = className,
            academicYear = academicYear,
            examDate = examDate,
            kktpThreshold = kktpThreshold,
            enrichmentThreshold = enrichmentThreshold,
            itemStats = baseStats,
            studentRows = studentRows,
            remedialList = emptyList(),
            enrichmentList = emptyList()
        )
        return ExamAnalyticsEngine.buildWithOverrides(
            base = draft,
            kktpThreshold = kktpThreshold,
            enrichmentThreshold = enrichmentThreshold,
            remedialOverrides = emptyMap(),
            enrichmentOverrides = emptyMap()
        )
    }

    private fun parseSimpleScoreTable(
        rows: List<List<String>>,
        subject: String,
        className: String,
        examTitle: String,
        academicYear: String,
        examDate: String,
        kktpThreshold: Double,
        enrichmentThreshold: Double
    ): ExamAnalyticsReport {
        var hdrIdx = -1
        var nameCol = -1
        var nisnCol = -1
        var scoreCol = -1
        var remCol = -1
        var tpCol = -1

        rows.take(15).forEachIndexed { idx, row ->
            val lowered = row.map { it.trim().lowercase(Locale.ROOT) }
            val n = lowered.indexOfFirst { it.contains("nama") }
            val s = lowered.indexOfFirst { it.contains("nilai awal") || it == "nilai" || it.contains("skor") || it.contains("hasil") }
            if (n >= 0 && s >= 0 && hdrIdx < 0) {
                hdrIdx = idx
                nameCol = n
                scoreCol = s
                nisnCol = lowered.indexOfFirst { it.contains("nisn") || it.contains("nis") }
                remCol = lowered.indexOfFirst { it.contains("remedial") }
                tpCol = lowered.indexOfFirst { it.contains("tp") || it.contains("materi") }
            }
        }

        require(hdrIdx >= 0 && nameCol >= 0 && scoreCol >= 0) {
            "Format Excel/CSV belum dikenali. Gunakan sheet 2_ANALISIS_SOAL (dengan baris KUNCI JAWABAN) atau kolom Nama & Nilai."
        }

        val studentRows = mutableListOf<ExamStudentMatrixRow>()
        val remOverrides = mutableMapOf<String, RemedialOverride>()

        for (i in (hdrIdx + 1) until rows.size) {
            val r = rows[i]
            val name = StudentRosterParser.sanitizeCell(r.getOrNull(nameCol).orEmpty(), 60)
            val scoreVal = r.getOrNull(scoreCol).orEmpty().replace(',', '.').toDoubleOrNull() ?: continue
            if (name.isBlank()) continue
            val score = scoreVal.coerceIn(0.0, 100.0)
            val nisn = if (nisnCol >= 0) StudentRosterParser.sanitizeCell(r.getOrNull(nisnCol).orEmpty(), 20) else ""
            val remScore = if (remCol >= 0) r.getOrNull(remCol)?.replace(',', '.')?.toDoubleOrNull()?.coerceIn(0.0, 100.0) else null
            val tpText = if (tpCol >= 0) StudentRosterParser.sanitizeCell(r.getOrNull(tpCol).orEmpty(), 60) else ""

            if (remScore != null || tpText.isNotBlank()) {
                remOverrides[name.lowercase(Locale.ROOT)] = RemedialOverride(
                    weakTopicOrTp = tpText,
                    remedialScore = remScore
                )
            }

            studentRows.add(
                ExamStudentMatrixRow(
                    studentName = name,
                    nisn = nisn,
                    className = className,
                    answersByCode = emptyMap(),
                    correctByCode = emptyMap(),
                    correctCount = 0,
                    wrongCount = 0,
                    finalScore = score,
                    statusKktp = if (score >= kktpThreshold) "TUNTAS" else "BELUM TUNTAS",
                    followUp = when {
                        score >= enrichmentThreshold -> "PENGAYAAN"
                        score >= kktpThreshold -> "TUNTAS"
                        else -> "REMEDIAL"
                    }
                )
            )
        }

        require(studentRows.isNotEmpty()) { "Tidak ada baris data nilai siswa yang valid di file tersebut." }

        val draft = ExamAnalyticsReport(
            sourceLabel = "IMPOR",
            examTitle = examTitle,
            subject = subject,
            className = className,
            academicYear = academicYear,
            examDate = examDate,
            kktpThreshold = kktpThreshold,
            enrichmentThreshold = enrichmentThreshold,
            itemStats = emptyList(),
            studentRows = studentRows,
            remedialList = emptyList(),
            enrichmentList = emptyList()
        )
        return ExamAnalyticsEngine.buildWithOverrides(
            base = draft,
            kktpThreshold = kktpThreshold,
            enrichmentThreshold = enrichmentThreshold,
            remedialOverrides = remOverrides,
            enrichmentOverrides = emptyMap()
        )
    }

    private fun extractMetaValue(rows: List<List<String>>?, keySubstring: String): String {
        if (rows == null) return ""
        val match = rows.firstOrNull { r -> r.getOrNull(0).orEmpty().contains(keySubstring, ignoreCase = true) }
        return StudentRosterParser.sanitizeCell(match?.getOrNull(1).orEmpty(), 60)
    }

    private fun readBounded(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val buf = ByteArray(4096)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n == -1) break
            total += n
            require(total <= maxBytes) { "Ukuran file melebihi batas aman 2 MB." }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun hasXlsxWorksheets(bytes: ByteArray): Boolean = runCatching {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                if (e.name.startsWith("xl/worksheets/")) return true
                e = zis.nextEntry
            }
        }
        false
    }.getOrDefault(false)

    private fun readXlsxSheets(bytes: ByteArray): List<Pair<String, List<List<String>>>> {
        var sharedXml: ByteArray? = null
        val sheetXmls = mutableListOf<Pair<String, ByteArray>>()
        var totalUnzipped = 0

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                when {
                    e.name.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                        val content = readBounded(zis, MAX_UNZIPPED - totalUnzipped)
                        totalUnzipped += content.size
                        sharedXml = content
                    }
                    e.name.startsWith("xl/worksheets/sheet") && e.name.endsWith(".xml") -> {
                        val content = readBounded(zis, MAX_UNZIPPED - totalUnzipped)
                        totalUnzipped += content.size
                        sheetXmls.add(e.name to content)
                    }
                }
                zis.closeEntry()
                e = zis.nextEntry
            }
        }

        val sharedStrings = sharedXml?.let(::parseSharedStrings) ?: emptyList()
        return sheetXmls.sortedBy { it.first }.map { (name, xml) ->
            name to parseWorksheet(xml, sharedStrings)
        }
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
                        val resolved = if (cellType == "s") {
                            sharedStrings.getOrNull(raw.trim().toIntOrNull() ?: -1).orEmpty()
                        } else raw
                        currentRow[colIdx] = resolved
                        cellType = ""
                    }
                    "row" -> if (currentRow.isNotEmpty()) {
                        val maxCol = (currentRow.keys.maxOrNull() ?: 0).coerceAtMost(MAX_COLS)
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
