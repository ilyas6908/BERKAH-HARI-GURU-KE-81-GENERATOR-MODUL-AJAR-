package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AttendanceMatrixRow
import com.example.data.model.AttendanceMonthlySummary
import com.example.data.model.BellPresetMode
import com.example.data.model.GradebookEntry
import com.example.data.model.HabitKey
import com.example.data.model.StudentHabitEntry
import com.example.data.model.TeacherJtmSummary
import com.example.data.model.TeacherProfile
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure Kotlin OpenXML (.xlsx) spreadsheet exporter requiring zero third-party libraries.
 * Produces genuine Microsoft Excel / Google Sheets / LibreOffice spreadsheets with
 * real dynamic formulas, styled headers, formula-injection neutralization, and footer attribution.
 */
object ExcelXlsxExporter {

    private const val XLSX_MIME =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    private val XML_INVALID_CHARS = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]")

    fun buildGradebookXlsxBytes(
        profile: TeacherProfile,
        subject: String,
        className: String,
        kktpThreshold: Double,
        entries: List<GradebookEntry>
    ): ByteArray {
        val sheet1 = gradebookSheetXml(profile, subject, className, kktpThreshold, entries)
        return packageWorkbook(listOf("Rekap Nilai KKTP" to sheet1))
    }

    fun buildHabitsXlsxBytes(
        profile: TeacherProfile,
        dateIso: String,
        className: String,
        entries: List<StudentHabitEntry>
    ): ByteArray {
        val sheet1 = habitsSheetXml(profile, dateIso, className, entries)
        return packageWorkbook(listOf("Jurnal 7 Kebiasaan" to sheet1))
    }

    fun buildAttendanceXlsxBytes(
        profile: TeacherProfile,
        monthLabel: String,
        className: String,
        summaries: List<AttendanceMonthlySummary>
    ): ByteArray {
        val sheet1 = attendanceSheetXml(profile, monthLabel, className, summaries)
        return packageWorkbook(listOf("Rekap Presensi" to sheet1))
    }

    fun exportAndShareGradebookXlsx(
        context: Context,
        profile: TeacherProfile,
        subject: String,
        className: String,
        kktpThreshold: Double,
        entries: List<GradebookEntry>
    ): Result<File> = runCatching {
        val bytes = buildGradebookXlsxBytes(profile, subject, className, kktpThreshold, entries)
        shareXlsxBytes(
            context = context,
            bytes = bytes,
            baseName = "Rekap_KKTP_${subject}_${className}",
            chooserTitle = "Ekspor & Bagikan Rekap Nilai Excel (.xlsx)"
        )
    }

    fun exportAndShareHabitsXlsx(
        context: Context,
        profile: TeacherProfile,
        dateIso: String,
        className: String,
        entries: List<StudentHabitEntry>
    ): Result<File> = runCatching {
        val bytes = buildHabitsXlsxBytes(profile, dateIso, className, entries)
        shareXlsxBytes(
            context = context,
            bytes = bytes,
            baseName = "Jurnal_7_Kebiasaan_${dateIso}",
            chooserTitle = "Ekspor & Bagikan Jurnal 7 Kebiasaan Excel (.xlsx)"
        )
    }

    fun exportAndShareAttendanceXlsx(
        context: Context,
        profile: TeacherProfile,
        monthLabel: String,
        className: String,
        summaries: List<AttendanceMonthlySummary>
    ): Result<File> = runCatching {
        val bytes = buildAttendanceXlsxBytes(profile, monthLabel, className, summaries)
        shareXlsxBytes(
            context = context,
            bytes = bytes,
            baseName = "Rekap_Presensi_${monthLabel}",
            chooserTitle = "Ekspor & Bagikan Rekap Presensi Excel (.xlsx)"
        )
    }

    fun exportAndShareAttendanceMatrixXlsx(
        context: Context,
        profile: TeacherProfile,
        monthLabel: String,
        className: String,
        rows: List<AttendanceMatrixRow>
    ): Result<File> = runCatching {
        val bytes = packageWorkbook(
            listOf("Matriks 1-31" to attendanceMatrixSheetXml(profile, monthLabel, className, rows))
        )
        shareXlsxBytes(
            context = context,
            bytes = bytes,
            baseName = "Matriks_Presensi_${monthLabel}",
            chooserTitle = "Ekspor Matriks Presensi 1-31 Excel (.xlsx)"
        )
    }

    fun exportAndShareWakaTimetableXlsx(
        context: Context,
        profile: TeacherProfile,
        snapshot: WakaAcademicSnapshot,
        jtmSummaries: List<TeacherJtmSummary>
    ): Result<File> = runCatching {
        val bytes = packageWorkbook(
            listOf(
                "1_BEL_SEKOLAH" to wakaBellSheetXml(profile, snapshot),
                "2_MATRIKS_KELAS" to wakaClassMatrixSheetXml(profile, snapshot),
                "3_MATRIKS_GURU" to wakaTeacherMatrixSheetXml(profile, snapshot, jtmSummaries),
                "4_REKAP_JTM" to wakaJtmSummarySheetXml(profile, snapshot, jtmSummaries)
            )
        )
        shareXlsxBytes(
            context = context,
            bytes = bytes,
            baseName = "Jadwal_Induk_${profile.schoolName.ifBlank { "Sekolah" }}",
            chooserTitle = "Ekspor & Bagikan Matriks Jadwal Excel (.xlsx)"
        )
    }

    private fun excelColName(indexOneBased: Int): String {
        var n = indexOneBased
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A' + rem))
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun attendanceMatrixSheetXml(
        profile: TeacherProfile,
        monthLabel: String,
        className: String,
        rows: List<AttendanceMatrixRow>
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="5" customWidth="1"/>
    <col min="2" max="2" width="26" customWidth="1"/>
    <col min="3" max="3" width="13" customWidth="1"/>
    <col min="4" max="34" width="3.8" customWidth="1"/>
    <col min="35" max="40" width="6.5" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">${textCell("A1", "MATRIKS PRESENSI BULANAN (TANGGAL 1-31) — ${profile.schoolName}", styleId = 2)}</row>
    <row r="2">${textCell("A2", "Bulan: $monthLabel | Kelas: ${className.ifBlank { "Semua Kelas" }} | Kode: H=Hadir, T=Terlambat, I=Izin, S=Sakit, A=Alpa", styleId = 0)}</row>
    <row r="4">
      ${textCell("A4", "No", styleId = 1)}
      ${textCell("B4", "Nama Siswa", styleId = 1)}
      ${textCell("C4", "NIS/NISN", styleId = 1)}""")
        for (d in 1..31) {
            sb.append(textCell("${excelColName(3 + d)}4", "$d", styleId = 1))
        }
        val totals = listOf("H", "T", "I", "S", "A", "%")
        totals.forEachIndexed { i, lbl ->
            sb.append(textCell("${excelColName(35 + i)}4", lbl, styleId = 1))
        }
        sb.append("</row>")
        rows.forEachIndexed { idx, row ->
            val r = 5 + idx
            sb.append("""<row r="$r">${intCell("A$r", idx + 1)}${textCell("B$r", row.studentName, styleId = 3)}${textCell("C$r", row.nis, styleId = 3)}""")
            for (d in 1..31) {
                sb.append(textCell("${excelColName(3 + d)}$r", row.dayCodes[d].orEmpty(), styleId = 3))
            }
            sb.append(intCell("${excelColName(35)}$r", row.hadir, styleId = 4))
            sb.append(intCell("${excelColName(36)}$r", row.terlambat, styleId = 4))
            sb.append(intCell("${excelColName(37)}$r", row.izin, styleId = 4))
            sb.append(intCell("${excelColName(38)}$r", row.sakit, styleId = 4))
            sb.append(intCell("${excelColName(39)}$r", row.alpa, styleId = 4))
            sb.append(textCell("${excelColName(40)}$r", "${row.hadirPercent}%", styleId = 4))
            sb.append("</row>")
        }
        val sigRow = 7 + rows.size
        sb.append("""
    <row r="$sigRow">${textCell("B$sigRow", "Mengetahui, Kepala Sekolah", styleId = 0)}${textCell("Z$sigRow", "Guru / Wali Kelas", styleId = 0)}</row>
    <row r="${sigRow + 4}">${textCell("B${sigRow + 4}", profile.principalName.ifBlank { "Kepala Sekolah" }, styleId = 4)}${textCell("Z${sigRow + 4}", profile.teacherName.ifBlank { "Guru / Wali Kelas" }, styleId = 4)}</row>
  </sheetData>
</worksheet>""")
        return sb.toString()
    }

    private fun shareXlsxBytes(
        context: Context,
        bytes: ByteArray,
        baseName: String,
        chooserTitle: String
    ): File {
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val safeName = baseName.replace(Regex("[^A-Za-z0-9_-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(42)
            .ifBlank { "rekap_ajarmerdeka" }
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.xlsx")
        FileOutputStream(file).use { it.write(bytes) }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = XLSX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, safeName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        return file
    }

    private fun packageWorkbook(sheets: List<Pair<String, String>>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml(sheets.size))
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", workbookXml(sheets.map { it.first }))
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml(sheets.size))
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            sheets.forEachIndexed { idx, (_, xml) ->
                writeZipEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", xml)
            }
        }
        return bos.toByteArray()
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    /**
     * Escapes XML characters and neutralizes spreadsheet formula injection on user text cells.
     */
    private fun safeText(raw: String): String {
        val cleaned = raw.replace(XML_INVALID_CHARS, "")
        val neutralized = if (cleaned.isNotEmpty() && cleaned[0] in listOf('=', '+', '-', '@', '\t', '\r')) {
            "'$cleaned"
        } else {
            cleaned
        }
        return neutralized
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun textCell(ref: String, value: String, styleId: Int = 0): String =
        """<c r="$ref" t="inlineStr" s="$styleId"><is><t>${safeText(value)}</t></is></c>"""

    private fun numberCell(ref: String, value: Double, styleId: Int = 3): String =
        """<c r="$ref" s="$styleId"><v>${String.format(Locale.US, "%.1f", value)}</v></c>"""

    private fun intCell(ref: String, value: Int, styleId: Int = 3): String =
        """<c r="$ref" s="$styleId"><v>$value</v></c>"""

    private fun formulaCell(ref: String, formula: String, styleId: Int = 3, isString: Boolean = false): String {
        val typeAttr = if (isString) """ t="str"""" else ""
        return """<c r="$ref"$typeAttr s="$styleId"><f>$formula</f></c>"""
    }

    private fun gradebookSheetXml(
        profile: TeacherProfile,
        subject: String,
        className: String,
        kktpThreshold: Double,
        entries: List<GradebookEntry>
    ): String {
        val sb = StringBuilder()
        val dataStartRow = 8
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="6" customWidth="1"/>
    <col min="2" max="2" width="28" customWidth="1"/>
    <col min="3" max="3" width="15" customWidth="1"/>
    <col min="4" max="4" width="13" customWidth="1"/>
    <col min="5" max="5" width="13" customWidth="1"/>
    <col min="6" max="6" width="15" customWidth="1"/>
    <col min="7" max="7" width="14" customWidth="1"/>
    <col min="8" max="8" width="18" customWidth="1"/>
    <col min="9" max="9" width="24" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">${textCell("A1", "REKAP NILAI & KETERCAPAIAN KKTP — ${profile.schoolName}", styleId = 2)}</row>
    <row r="2">${textCell("A2", "Mata Pelajaran: $subject | Kelas: $className | Guru: ${profile.teacherName}", styleId = 0)}</row>
    <row r="3">${textCell("A3", "Bobot: Formatif 30% • Sumatif 40% • Proyek/Kokurikuler 30%", styleId = 0)}</row>
    <row r="5">${textCell("A5", "Batas KKTP", styleId = 4)}${numberCell("B5", kktpThreshold, styleId = 4)}</row>
    <row r="7">
      ${textCell("A7", "No", styleId = 1)}
      ${textCell("B7", "Nama Peserta Didik", styleId = 1)}
      ${textCell("C7", "NISN", styleId = 1)}
      ${textCell("D7", "Formatif", styleId = 1)}
      ${textCell("E7", "Sumatif", styleId = 1)}
      ${textCell("F7", "Proyek", styleId = 1)}
      ${textCell("G7", "Nilai Akhir", styleId = 1)}
      ${textCell("H7", "Status KKTP", styleId = 1)}
      ${textCell("I7", "Catatan Guru", styleId = 1)}
    </row>""")

        entries.forEachIndexed { idx, e ->
            val r = dataStartRow + idx
            sb.append(
                """
    <row r="$r">
      ${intCell("A$r", idx + 1)}
      ${textCell("B$r", e.studentName, styleId = 3)}
      ${textCell("C$r", e.nisn, styleId = 3)}
      ${numberCell("D$r", e.formativeScore)}
      ${numberCell("E$r", e.summativeScore)}
      ${numberCell("F$r", e.projectScore)}
      ${formulaCell("G$r", "ROUND(D$r*0.3+E$r*0.4+F$r*0.3,1)")}
      ${formulaCell("H$r", "IF(G$r&gt;=\$B\$5,&quot;Tuntas&quot;,&quot;Perlu Bimbingan&quot;)", isString = true)}
      ${textCell("I$r", e.note, styleId = 3)}
    </row>"""
            )
        }

        val lastRow = (dataStartRow + entries.size - 1).coerceAtLeast(dataStartRow)
        val summaryRow = lastRow + 2
        if (entries.isNotEmpty()) {
            sb.append(
                """
    <row r="$summaryRow">
      ${textCell("B$summaryRow", "Rata-rata Kelas", styleId = 4)}
      ${formulaCell("D$summaryRow", "ROUND(AVERAGE(D$dataStartRow:D$lastRow),1)", styleId = 4)}
      ${formulaCell("E$summaryRow", "ROUND(AVERAGE(E$dataStartRow:E$lastRow),1)", styleId = 4)}
      ${formulaCell("F$summaryRow", "ROUND(AVERAGE(F$dataStartRow:F$lastRow),1)", styleId = 4)}
      ${formulaCell("G$summaryRow", "ROUND(AVERAGE(G$dataStartRow:G$lastRow),1)", styleId = 4)}
      ${formulaCell("H$summaryRow", "COUNTIF(H$dataStartRow:H$lastRow,&quot;Tuntas&quot;)&amp;&quot; / ${entries.size} Tuntas&quot;", styleId = 4, isString = true)}
    </row>"""
            )
        }
        val footerRow = summaryRow + 2
        sb.append(
            """
    <row r="$footerRow">${textCell("A$footerRow", "${TeacherProfile.footerAttribution()} • Permendikdasmen No. 10 & 13/2025", styleId = 0)}</row>
  </sheetData>
</worksheet>"""
        )
        return sb.toString()
    }

    fun exportAndShareGradebookProXlsx(
        context: Context,
        profile: TeacherProfile,
        subject: String,
        className: String,
        kktpThreshold: Double,
        weights: com.example.data.model.GradebookWeights,
        entries: List<GradebookEntry>,
        dailyFormatives: List<com.example.data.model.DailyFormativeRecord> = emptyList()
    ): Result<File> = runCatching {
        val sheet1 = gradebookProSheetXml(profile, subject, className, kktpThreshold, weights, entries)
        val sheets = buildList {
            add("Nilai Multi-Kolom" to sheet1)
            if (dailyFormatives.isNotEmpty()) {
                add(
                    "Nilai Harian Formatif" to dailyFormativeSheetXml(
                        profile, subject, className, entries, dailyFormatives
                    )
                )
            }
        }
        val bytes = packageWorkbook(sheets)
        shareXlsxBytes(
            context = context,
            bytes = bytes,
            baseName = "Buku_Nilai_Pro_${subject}_${className}",
            chooserTitle = "Ekspor Buku Nilai Siap e-Rapor (.xlsx)"
        )
    }

    private fun dailyFormativeSheetXml(
        profile: TeacherProfile,
        subject: String,
        className: String,
        entries: List<GradebookEntry>,
        dailyFormatives: List<com.example.data.model.DailyFormativeRecord>
    ): String {
        val sb = StringBuilder()
        val dataStartRow = 6
        val maxSessions = dailyFormatives.take(18) // Fits cleanly within columns C..T
        val names = (entries.map { it.studentName } + maxSessions.flatMap { it.scores.keys })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
    <row r="1">${textCell("A1", "LOG NILAI HARIAN / FORMATIF — ${profile.schoolName}", styleId = 2)}</row>
    <row r="2">${textCell("A2", "Mapel: $subject | Kelas: $className | Guru: ${profile.teacherName}", styleId = 0)}</row>
    <row r="4">
      ${textCell("A4", "No", styleId = 1)}
      ${textCell("B4", "Nama Siswa", styleId = 1)}
      ${maxSessions.mapIndexed { idx, s ->
            textCell("${('C' + idx)}4", "${s.category.shortLabel}: ${s.title.take(14)}", styleId = 1)
        }.joinToString("\n      ")}
      ${textCell("${('C' + maxSessions.size)}4", "Rata-rata", styleId = 1)}
    </row>""")

        val lastSessionCol = ('C' + (maxSessions.size - 1).coerceAtLeast(0))
        val avgCol = ('C' + maxSessions.size)

        names.forEachIndexed { rIdx, name ->
            val r = dataStartRow + rIdx
            val cells = maxSessions.mapIndexed { cIdx, s ->
                val v = s.scoreFor(name)
                if (v != null) numberCell("${('C' + cIdx)}$r", v)
                else textCell("${('C' + cIdx)}$r", "", styleId = 3)
            }.joinToString("\n      ")
            sb.append(
                """
    <row r="$r">
      ${intCell("A$r", rIdx + 1)}
      ${textCell("B$r", name, styleId = 3)}
      $cells
      ${formulaCell("$avgCol$r", "IFERROR(ROUND(AVERAGE(C$r:$lastSessionCol$r),1),0)", styleId = 4)}
    </row>"""
            )
        }
        val footerRow = dataStartRow + names.size + 1
        sb.append(
            """
    <row r="$footerRow">${textCell("A$footerRow", "${TeacherProfile.footerAttribution()} • Nilai Harian & Formatif Berkelanjutan", styleId = 0)}</row>
  </sheetData>
</worksheet>"""
        )
        return sb.toString()
    }

    private fun gradebookProSheetXml(
        profile: TeacherProfile,
        subject: String,
        className: String,
        kktpThreshold: Double,
        weights: com.example.data.model.GradebookWeights,
        entries: List<GradebookEntry>
    ): String {
        val sb = StringBuilder()
        val dataStartRow = 8
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="5" customWidth="1"/>
    <col min="2" max="2" width="26" customWidth="1"/>
    <col min="3" max="3" width="14" customWidth="1"/>
    <col min="4" max="12" width="10" customWidth="1"/>
    <col min="13" max="14" width="12" customWidth="1"/>
    <col min="15" max="16" width="18" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">${textCell("A1", "BUKU NILAI MULTI-KOLOM & SIAP e-RAPOR — ${profile.schoolName}", styleId = 2)}</row>
    <row r="2">${textCell("A2", "Mapel: $subject | Kelas: $className | Guru: ${profile.teacherName}", styleId = 0)}</row>
    <row r="3">${textCell("A3", "Bobot: ${weights.summaryLabel()}", styleId = 0)}</row>
    <row r="5">${textCell("A5", "Batas KKTP", styleId = 4)}${numberCell("B5", kktpThreshold, styleId = 4)}</row>
    <row r="7">
      ${textCell("A7", "No", styleId = 1)}
      ${textCell("B7", "Nama Peserta Didik", styleId = 1)}
      ${textCell("C7", "NISN", styleId = 1)}
      ${textCell("D7", "Form", styleId = 1)}
      ${textCell("E7", "Tugas", styleId = 1)}
      ${textCell("F7", "Prak", styleId = 1)}
      ${textCell("G7", "TP1", styleId = 1)}
      ${textCell("H7", "TP2", styleId = 1)}
      ${textCell("I7", "STS", styleId = 1)}
      ${textCell("J7", "SAS", styleId = 1)}
      ${textCell("K7", "Proyek", styleId = 1)}
      ${textCell("L7", "Remed", styleId = 1)}
      ${textCell("M7", "Asli", styleId = 1)}
      ${textCell("N7", "Akhir", styleId = 1)}
      ${textCell("O7", "Status KKTP", styleId = 1)}
      ${textCell("P7", "Katrol / Catatan", styleId = 1)}
    </row>""")

        entries.forEachIndexed { idx, e ->
            val r = dataStartRow + idx
            val rawScore = e.rawWeightedScore(weights)
            val finalScore = e.finalScore(weights)
            val statusText = listOf(e.adjustmentNote, e.note).filter { it.isNotBlank() }.joinToString(" • ")
            sb.append(
                """
    <row r="$r">
      ${intCell("A$r", idx + 1)}
      ${textCell("B$r", e.studentName, styleId = 3)}
      ${textCell("C$r", e.nisn, styleId = 3)}
      ${numberCell("D$r", e.formativeScore)}
      ${numberCell("E$r", e.tugasScore)}
      ${numberCell("F$r", e.praktikScore)}
      ${numberCell("G$r", e.tp1Score)}
      ${numberCell("H$r", e.tp2Score)}
      ${numberCell("I$r", e.stsScore)}
      ${numberCell("J$r", e.sasScore)}
      ${numberCell("K$r", e.projectScore)}
      ${numberCell("L$r", if (e.remedialDone) e.remedialScore else 0.0)}
      ${numberCell("M$r", rawScore)}
      ${numberCell("N$r", finalScore, styleId = 4)}
      ${formulaCell("O$r", "IF(N$r&gt;=\$B\$5,&quot;Tuntas&quot;,&quot;Perlu Bimbingan&quot;)", isString = true)}
      ${textCell("P$r", statusText, styleId = 3)}
    </row>"""
            )
        }

        val lastRow = (dataStartRow + entries.size - 1).coerceAtLeast(dataStartRow)
        val summaryRow = lastRow + 2
        if (entries.isNotEmpty()) {
            sb.append(
                """
    <row r="$summaryRow">
      ${textCell("B$summaryRow", "Rata-rata Kelas", styleId = 4)}
      ${formulaCell("M$summaryRow", "ROUND(AVERAGE(M$dataStartRow:M$lastRow),1)", styleId = 4)}
      ${formulaCell("N$summaryRow", "ROUND(AVERAGE(N$dataStartRow:N$lastRow),1)", styleId = 4)}
      ${formulaCell("O$summaryRow", "COUNTIF(O$dataStartRow:O$lastRow,&quot;Tuntas&quot;)&amp;&quot; / ${entries.size} Tuntas&quot;", styleId = 4, isString = true)}
    </row>"""
            )
        }
        val footerRow = summaryRow + 2
        sb.append(
            """
    <row r="$footerRow">${textCell("A$footerRow", "${TeacherProfile.footerAttribution()} • Nilai Asli & Akhir Tercatat Terpisah (Transparan)", styleId = 0)}</row>
  </sheetData>
</worksheet>"""
        )
        return sb.toString()
    }

    private fun habitsSheetXml(
        profile: TeacherProfile,
        dateIso: String,
        className: String,
        entries: List<StudentHabitEntry>
    ): String {
        val sb = StringBuilder()
        val dataStartRow = 6
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="6" customWidth="1"/>
    <col min="2" max="2" width="26" customWidth="1"/>
    <col min="3" max="3" width="13" customWidth="1"/>
    <col min="4" max="10" width="13" customWidth="1"/>
    <col min="11" max="11" width="12" customWidth="1"/>
    <col min="12" max="12" width="24" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">${textCell("A1", "JURNAL 7 KEBIASAAN ANAK INDONESIA HEBAT — ${profile.schoolName}", styleId = 2)}</row>
    <row r="2">${textCell("A2", "Tanggal: ${CalendarDateUtils.formatDisplayDate(dateIso)} | Kelas: ${className.ifBlank { "Semua Kelas" }} | Guru: ${profile.teacherName}", styleId = 0)}</row>
    <row r="4">
      ${textCell("A4", "No", styleId = 1)}
      ${textCell("B4", "Nama Siswa", styleId = 1)}
      ${textCell("C4", "Kelas", styleId = 1)}
      ${HabitKey.entries.mapIndexed { i, h -> textCell("${('D' + i)}4", h.shortLabel, styleId = 1) }.joinToString("\n      ")}
      ${textCell("K4", "Skor (/7)", styleId = 1)}
      ${textCell("L4", "Catatan Refleksi", styleId = 1)}
    </row>""")

        entries.forEachIndexed { idx, e ->
            val r = dataStartRow + idx
            val habitCells = HabitKey.entries.mapIndexed { hIdx, h ->
                intCell("${('D' + hIdx)}$r", if (h in e.completedHabits) 1 else 0)
            }.joinToString("\n      ")
            sb.append(
                """
    <row r="$r">
      ${intCell("A$r", idx + 1)}
      ${textCell("B$r", e.studentName, styleId = 3)}
      ${textCell("C$r", e.className, styleId = 3)}
      $habitCells
      ${formulaCell("K$r", "SUM(D$r:J$r)", styleId = 4)}
      ${textCell("L$r", e.reflectionNote, styleId = 3)}
    </row>"""
            )
        }

        val footerRow = (dataStartRow + entries.size + 1).coerceAtLeast(dataStartRow + 1)
        sb.append(
            """
    <row r="$footerRow">${textCell("A$footerRow", "${TeacherProfile.footerAttribution()} • Kokurikuler Lintas Disiplin (1 = Terlaksana, 0 = Belum)", styleId = 0)}</row>
  </sheetData>
</worksheet>"""
        )
        return sb.toString()
    }

    private fun attendanceSheetXml(
        profile: TeacherProfile,
        monthLabel: String,
        className: String,
        summaries: List<AttendanceMonthlySummary>
    ): String {
        val sb = StringBuilder()
        val dataStartRow = 6
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="6" customWidth="1"/>
    <col min="2" max="2" width="28" customWidth="1"/>
    <col min="3" max="3" width="14" customWidth="1"/>
    <col min="4" max="4" width="13" customWidth="1"/>
    <col min="5" max="8" width="10" customWidth="1"/>
    <col min="9" max="9" width="12" customWidth="1"/>
    <col min="10" max="10" width="14" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">${textCell("A1", "REKAP PRESENSI BULANAN — ${profile.schoolName}", styleId = 2)}</row>
    <row r="2">${textCell("A2", "Periode: $monthLabel | Kelas: ${className.ifBlank { "Semua Kelas" }} | Guru: ${profile.teacherName}", styleId = 0)}</row>
    <row r="4">
      ${textCell("A4", "No", styleId = 1)}
      ${textCell("B4", "Nama Siswa", styleId = 1)}
      ${textCell("C4", "NISN", styleId = 1)}
      ${textCell("D4", "Kelas", styleId = 1)}
      ${textCell("E4", "Hadir (H)", styleId = 1)}
      ${textCell("F4", "Izin (I)", styleId = 1)}
      ${textCell("G4", "Sakit (S)", styleId = 1)}
      ${textCell("H4", "Alpa (A)", styleId = 1)}
      ${textCell("I4", "Total", styleId = 1)}
      ${textCell("J4", "% Hadir", styleId = 1)}
    </row>""")

        summaries.forEachIndexed { idx, s ->
            val r = dataStartRow + idx
            sb.append(
                """
    <row r="$r">
      ${intCell("A$r", idx + 1)}
      ${textCell("B$r", s.studentName, styleId = 3)}
      ${textCell("C$r", s.nisn, styleId = 3)}
      ${textCell("D$r", s.className, styleId = 3)}
      ${intCell("E$r", s.hadir)}
      ${intCell("F$r", s.izin)}
      ${intCell("G$r", s.sakit)}
      ${intCell("H$r", s.alpa)}
      ${formulaCell("I$r", "SUM(E$r:H$r)", styleId = 4)}
      ${formulaCell("J$r", "IF(I$r&gt;0,ROUND(E$r/I$r*100,1),0)", styleId = 4)}
    </row>"""
            )
        }

        val footerRow = (dataStartRow + summaries.size + 1).coerceAtLeast(dataStartRow + 1)
        sb.append(
            """
    <row r="$footerRow">${textCell("A$footerRow", "${TeacherProfile.footerAttribution()} • Rekap Presensi Bulanan", styleId = 0)}</row>
  </sheetData>
</worksheet>"""
        )
        return sb.toString()
    }

    private fun wakaBellSheetXml(profile: TeacherProfile, snapshot: WakaAcademicSnapshot): String {
        val normal = WakaAcademicEngine.bellPeriodsForPreset(snapshot, BellPresetMode.NORMAL)
        val friday = WakaAcademicEngine.bellPeriodsForPreset(snapshot, BellPresetMode.JUMAT)
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="22" customWidth="1"/>
    <col min="2" max="2" width="16" customWidth="1"/>
    <col min="3" max="3" width="28" customWidth="1"/>
    <col min="4" max="4" width="18" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">${textCell("A1", "STRUKTUR JAM / BEL SEKOLAH — ${profile.schoolName}", styleId = 2)}</row>
    <row r="2">${textCell("A2", "Mode Ramadan: ${if (snapshot.ramadanModeEnabled) "Aktif (${snapshot.ramadanLessonMinutes} mnt/JP)" else "Nonaktif"} | Minggu: ${if (snapshot.fiveDayWeek) "5 Hari" else "6 Hari"}", styleId = 0)}</row>
    <row r="4">
      ${textCell("A4", "Preset", styleId = 1)}
      ${textCell("B4", "Waktu", styleId = 1)}
      ${textCell("C4", "Kegiatan / Jam", styleId = 1)}
      ${textCell("D4", "Jenis", styleId = 1)}
    </row>"""
        )
        var r = 5
        normal.forEach { b ->
            sb.append("""<row r="$r">${textCell("A$r", "Senin–Kamis", 3)}${textCell("B$r", b.timeRange, 3)}${textCell("C$r", b.label, 3)}${textCell("D$r", b.type.label, 3)}</row>""")
            r++
        }
        friday.forEach { b ->
            sb.append("""<row r="$r">${textCell("A$r", "Khusus Jumat", 3)}${textCell("B$r", b.timeRange, 3)}${textCell("C$r", b.label, 3)}${textCell("D$r", b.type.label, 3)}</row>""")
            r++
        }
        if (!snapshot.fiveDayWeek) {
            WakaAcademicEngine.bellPeriodsForPreset(snapshot, BellPresetMode.SABTU).forEach { b ->
                sb.append("""<row r="$r">${textCell("A$r", "Khusus Sabtu", 3)}${textCell("B$r", b.timeRange, 3)}${textCell("C$r", b.label, 3)}${textCell("D$r", b.type.label, 3)}</row>""")
                r++
            }
        }
        if (snapshot.ramadanModeEnabled) {
            WakaAcademicEngine.bellPeriodsForPreset(snapshot, BellPresetMode.RAMADAN).forEach { b ->
                sb.append("""<row r="$r">${textCell("A$r", "Mode Ramadan", 3)}${textCell("B$r", b.timeRange, 3)}${textCell("C$r", b.label, 3)}${textCell("D$r", b.type.label, 3)}</row>""")
                r++
            }
        }
        sb.append("""<row r="${r + 1}">${textCell("A${r + 1}", TeacherProfile.footerAttribution(), 0)}</row></sheetData></worksheet>""")
        return sb.toString()
    }

    private fun wakaClassMatrixSheetXml(profile: TeacherProfile, snapshot: WakaAcademicSnapshot): String {
        val classes = (snapshot.classesList + snapshot.entries.map { it.className }).filter { it.isNotBlank() }.distinct().sorted()
        val days = WakaAcademicEngine.activeDays(snapshot)
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="14" customWidth="1"/>
    <col min="2" max="2" width="10" customWidth="1"/>
    <col min="3" max="3" width="15" customWidth="1"/>"""
        )
        classes.indices.forEach { i -> sb.append("""<col min="${i + 4}" max="${i + 4}" width="24" customWidth="1"/>""") }
        sb.append(
            """
  </cols>
  <sheetData>
    <row r="1">${textCell("A1", "MATRIKS JADWAL PER KELAS — ${profile.schoolName}", styleId = 2)}</row>
    <row r="3">
      ${textCell("A3", "Hari", 1)}${textCell("B3", "Jam", 1)}${textCell("C3", "Waktu", 1)}"""
        )
        classes.forEachIndexed { idx, cls -> sb.append(textCell("${excelColName(idx + 4)}3", cls, 1)) }
        sb.append("</row>")
        var r = 4
        days.forEach { d ->
            val maxP = WakaAcademicEngine.maxPeriodsForDay(d, snapshot)
            val bells = WakaAcademicEngine.bellPeriodsForDay(d, snapshot)
            for (p in 1..maxP) {
                sb.append("""<row r="$r">${textCell("A$r", d.label, 3)}${intCell("B$r", p, 3)}${textCell("C$r", WakaAcademicEngine.timeRangeForPeriod(bells, p), 3)}""")
                classes.forEachIndexed { idx, cls ->
                    val hit = snapshot.entries.firstOrNull {
                        it.day == d && it.className.equals(cls, true) && p in WakaAcademicEngine.expandedPeriods(it)
                    }
                    val txt = hit?.let { "${it.subject} (${it.teacherName}${if (it.room.isNotBlank()) " • ${it.room}" else ""})" }.orEmpty()
                    sb.append(textCell("${excelColName(idx + 4)}$r", txt, 3))
                }
                sb.append("</row>")
                r++
            }
        }
        sb.append("""<row r="${r + 1}">${textCell("A${r + 1}", TeacherProfile.footerAttribution(), 0)}</row></sheetData></worksheet>""")
        return sb.toString()
    }

    private fun wakaTeacherMatrixSheetXml(
        profile: TeacherProfile,
        snapshot: WakaAcademicSnapshot,
        jtmSummaries: List<TeacherJtmSummary>
    ): String {
        val teachers = jtmSummaries.map { it.teacherName }
        val days = WakaAcademicEngine.activeDays(snapshot)
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="14" customWidth="1"/>
    <col min="2" max="2" width="10" customWidth="1"/>
    <col min="3" max="3" width="15" customWidth="1"/>"""
        )
        teachers.indices.forEach { i -> sb.append("""<col min="${i + 4}" max="${i + 4}" width="24" customWidth="1"/>""") }
        sb.append(
            """
  </cols>
  <sheetData>
    <row r="1">${textCell("A1", "MATRIKS JADWAL PER GURU — ${profile.schoolName}", styleId = 2)}</row>
    <row r="3">
      ${textCell("A3", "Hari", 1)}${textCell("B3", "Jam", 1)}${textCell("C3", "Waktu", 1)}"""
        )
        teachers.forEachIndexed { idx, t -> sb.append(textCell("${excelColName(idx + 4)}3", t, 1)) }
        sb.append("</row>")
        var r = 4
        days.forEach { d ->
            val maxP = WakaAcademicEngine.maxPeriodsForDay(d, snapshot)
            val bells = WakaAcademicEngine.bellPeriodsForDay(d, snapshot)
            for (p in 1..maxP) {
                sb.append("""<row r="$r">${textCell("A$r", d.label, 3)}${intCell("B$r", p, 3)}${textCell("C$r", WakaAcademicEngine.timeRangeForPeriod(bells, p), 3)}""")
                teachers.forEachIndexed { idx, t ->
                    val hit = snapshot.entries.firstOrNull {
                        it.day == d && it.teacherName.equals(t, true) && p in WakaAcademicEngine.expandedPeriods(it)
                    }
                    val txt = hit?.let { "${it.className} • ${it.subject}" }.orEmpty()
                    sb.append(textCell("${excelColName(idx + 4)}$r", txt, 3))
                }
                sb.append("</row>")
                r++
            }
        }
        sb.append("""<row r="${r + 1}">${textCell("A${r + 1}", TeacherProfile.footerAttribution(), 0)}</row></sheetData></worksheet>""")
        return sb.toString()
    }

    private fun wakaJtmSummarySheetXml(
        profile: TeacherProfile,
        snapshot: WakaAcademicSnapshot,
        jtmSummaries: List<TeacherJtmSummary>
    ): String {
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="6" customWidth="1"/>
    <col min="2" max="2" width="28" customWidth="1"/>
    <col min="3" max="3" width="14" customWidth="1"/>
    <col min="4" max="4" width="18" customWidth="1"/>
    <col min="5" max="5" width="26" customWidth="1"/>
    <col min="6" max="6" width="28" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">${textCell("A1", "REKAP BEBAN JAM MENGAJAR (JTM) — ${profile.schoolName}", styleId = 2)}</row>
    <row r="2">${textCell("A2", "Rentang Standar: ${snapshot.minJtmWarning}–${snapshot.maxJtmWarning} JP/minggu | SK: ${snapshot.skNumber.ifBlank { "-" }}", 0)}</row>
    <row r="4">
      ${textCell("A4", "No", 1)}${textCell("B4", "Nama Guru", 1)}${textCell("C4", "Total JTM", 1)}${textCell("D4", "Status", 1)}${textCell("E4", "Kelas Diampu", 1)}${textCell("F4", "Mata Pelajaran", 1)}
    </row>"""
        )
        val startRow = 5
        jtmSummaries.forEachIndexed { idx, s ->
            val r = startRow + idx
            val formula = """IF(C$r&lt;${snapshot.minJtmWarning},"Kurang",IF(C$r&gt;${snapshot.maxJtmWarning},"Kelebihan","Ideal"))"""
            sb.append(
                """<row r="$r">${intCell("A$r", idx + 1)}${textCell("B$r", s.teacherName, 3)}${intCell("C$r", s.totalJp, 4)}${formulaCell("D$r", formula, styleId = 3, isString = true)}${textCell("E$r", s.classes.joinToString(", "), 3)}${textCell("F$r", s.subjects.joinToString(", "), 3)}</row>"""
            )
        }
        val totalRow = startRow + jtmSummaries.size
        val endData = (totalRow - 1).coerceAtLeast(startRow)
        sb.append(
            """<row r="$totalRow">${textCell("B$totalRow", "TOTAL JTM SEKOLAH", 4)}${formulaCell("C$totalRow", if (jtmSummaries.isEmpty()) "0" else "SUM(C$startRow:C$endData)", styleId = 4)}</row>"""
        )
        sb.append("""<row r="${totalRow + 2}">${textCell("A${totalRow + 2}", TeacherProfile.footerAttribution(), 0)}</row></sheetData></worksheet>""")
        return sb.toString()
    }

    private fun contentTypesXml(sheetCount: Int): String {
        val sheetOverrides = (1..sheetCount).joinToString("\n  ") { i ->
            """<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  $sheetOverrides
</Types>"""
    }

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(sheetNames: List<String>): String {
        val sheetsXml = sheetNames.mapIndexed { idx, name ->
            """<sheet name="${safeText(name.take(31))}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
        }.joinToString("\n    ")
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    $sheetsXml
  </sheets>
</workbook>"""
    }

    private fun workbookRelsXml(sheetCount: Int): String {
        val sheetRels = (1..sheetCount).joinToString("\n  ") { i ->
            """<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  $sheetRels
  <Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
    }

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="4">
    <font><sz val="10"/><name val="Calibri"/><color rgb="FF16201F"/></font>
    <font><b/><sz val="10"/><name val="Calibri"/><color rgb="FFFFFFFF"/></font>
    <font><b/><sz val="13"/><name val="Calibri"/><color rgb="FF0D4F4B"/></font>
    <font><b/><sz val="10"/><name val="Calibri"/><color rgb="FF0D4F4B"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0D4F4B"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEBF5F4"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FF98C2BD"/></left>
      <right style="thin"><color rgb="FF98C2BD"/></right>
      <top style="thin"><color rgb="FF98C2BD"/></top>
      <bottom style="thin"><color rgb="FF98C2BD"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="3" fillId="3" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>
  </cellXfs>
</styleSheet>"""
}
