package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.ExamAnalyticsReport
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.TeacherProfile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates a genuine 4-sheet OpenXML (.xlsx) workbook following the
 * Kurikulum Merdeka / Kemendikdasmen Analisis Butir Soal, Remedial & Pengayaan format:
 *   1_IDENTITAS
 *   2_ANALISIS_SOAL (supports PG, PGK, Matriks B/R-S/TR, B/S, Isian, Uraian)
 *   3_PROGRAM_REMEDIAL
 *   4_PROGRAM_PENGAYAAN
 */
object ExamAnalyticsExcelExporter {
    private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    private val XML_INVALID = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]")

    fun exportAndShare(
        context: Context,
        report: ExamAnalyticsReport,
        profile: TeacherProfile
    ): Result<File> = runCatching {
        val bytes = buildWorkbookBytes(report, profile)
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val safeSubj = report.subject.replace(Regex("[^a-zA-Z0-9]+"), "_").take(20)
        val file = File(dir, "Analisis_Remedial_Pengayaan_${report.sourceLabel}_${safeSubj}.xlsx")
        FileOutputStream(file).use { it.write(bytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = XLSX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Analisis Butir Soal, Remedial & Pengayaan - ${report.subject}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Excel Analisis & Remedial (.xlsx)"))
        file
    }

    private fun buildWorkbookBytes(report: ExamAnalyticsReport, profile: TeacherProfile): ByteArray {
        val s1 = buildIdentitySheet(report, profile)
        val s2 = buildAnalysisSheet(report, profile)
        val s3 = buildRemedialSheet(report, profile)
        val s4 = buildEnrichmentSheet(report, profile)
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip ->
            entry(zip, "[Content_Types].xml", contentTypesXml())
            entry(zip, "_rels/.rels", rootRelsXml())
            entry(zip, "xl/workbook.xml", workbookXml())
            entry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            entry(zip, "xl/styles.xml", stylesXml())
            entry(zip, "xl/worksheets/sheet1.xml", s1)
            entry(zip, "xl/worksheets/sheet2.xml", s2)
            entry(zip, "xl/worksheets/sheet3.xml", s3)
            entry(zip, "xl/worksheets/sheet4.xml", s4)
        }
        return bos.toByteArray()
    }

    private fun buildIdentitySheet(report: ExamAnalyticsReport, profile: TeacherProfile): String = buildString {
        append(sheetStart())
        append(row(1, tCell("A1", "APLIKASI ANALISIS BUTIR SOAL, REMEDIAL & PENGAYAAN", 1)))
        append(row(2, tCell("A2", "KURIKULUM MERDEKA — PENDEKATAN PEMBELAJARAN MENDALAM (${report.academicYear})", 1)))
        append(row(4, tCell("A4", "A. IDENTITAS & PENGATURAN", 2), tCell("B4", "NILAI", 2), tCell("D4", "B. RINGKASAN HASIL KELAS (OTOMATIS)", 2), tCell("E4", "NILAI", 2)))
        val left = listOf(
            "Nama Satuan Pendidikan" to profile.schoolName.ifBlank { "-" },
            "Mata Pelajaran" to report.subject,
            "Kelas / Fase" to report.className,
            "Semester / Tahun Pelajaran" to report.academicYear,
            "Jenis Asesmen / Sumber" to "${report.examTitle} (${report.sourceLabel})",
            "Tanggal Pelaksanaan" to report.examDate,
            "Nama Guru Mata Pelajaran" to profile.teacherName.ifBlank { "-" },
            "NIP Guru" to profile.nip.ifBlank { "-" },
            "Nama Kepala Sekolah" to profile.principalName.ifBlank { "-" },
            "NIP Kepala Sekolah" to profile.principalNip.ifBlank { "-" },
            "KKTP (Batas Minimal Tuntas)" to GradebookReportBuilder.formatNum(report.kktpThreshold),
            "Batas Minimal Pengayaan" to GradebookReportBuilder.formatNum(report.enrichmentThreshold)
        )
        val right = listOf(
            "Jumlah Butir Soal Aktif" to report.itemStats.size.toString(),
            "Jumlah Peserta Didik" to report.totalStudents.toString(),
            "Rata-Rata Nilai Kelas" to GradebookReportBuilder.formatNum(report.averageScore),
            "Nilai Tertinggi" to GradebookReportBuilder.formatNum(report.highestScore),
            "Nilai Terendah" to GradebookReportBuilder.formatNum(report.lowestScore),
            "Jumlah Siswa TUNTAS" to report.tuntasCount.toString(),
            "Jumlah Siswa REMEDIAL" to report.remedialCount.toString(),
            "Jumlah Siswa PENGAYAAN" to report.pengayaanCount.toString(),
            "Persentase Ketuntasan Klasikal" to "${GradebookReportBuilder.formatNum(report.classicalMasteryPct)}%",
            "Ketuntasan Pasca Remedial" to "${report.postRemedialTuntasCount}/${report.totalStudents} (${GradebookReportBuilder.formatNum(report.postRemedialMasteryPct)}%)",
            "Sebaran Nilai" to report.scoreDistribution.joinToString(" | ") { "${it.label}:${it.count}" }
        )
        for (i in 0 until maxOf(left.size, right.size)) {
            val r = 5 + i
            val cells = mutableListOf<String>()
            left.getOrNull(i)?.let { (k, v) ->
                cells.add(tCell("A$r", k, 3))
                cells.add(tCell("B$r", v, 4))
            }
            right.getOrNull(i)?.let { (k, v) ->
                cells.add(tCell("D$r", k, 3))
                cells.add(tCell("E$r", v, 0))
            }
            append(row(r, *cells.toTypedArray()))
        }
        append(row(19, tCell("A19", TeacherProfile.footerAttribution(), 0)))
        append(sheetEnd())
    }

    private fun buildAnalysisSheet(report: ExamAnalyticsReport, profile: TeacherProfile): String = buildString {
        append(sheetStart())
        append(row(1, tCell("A1", "ANALISIS BUTIR SOAL & KETUNTASAN BELAJAR (${report.sourceLabel}) — KURIKULUM MERDEKA", 1)))
        append(row(2, tCell("A2", "Sekolah: ${profile.schoolName} | Mapel: ${report.subject} | Kelas: ${report.className} | KKTP: ${GradebookReportBuilder.formatNum(report.kktpThreshold)} | Pengayaan >= ${GradebookReportBuilder.formatNum(report.enrichmentThreshold)}", 0)))

        // Header row 4
        val hCells = mutableListOf(tCell("A4", "No", 2), tCell("B4", "Nama Peserta Didik", 2))
        var col = 3
        report.itemStats.forEach { st ->
            hCells.add(tCell("${colLetter(col)}4", st.itemCode, 2))
            col++
        }
        val cBenar = col++; val cSalah = col++; val cNilai = col++; val cStatus = col++; val cTl = col
        hCells.add(tCell("${colLetter(cBenar)}4", "Benar", 2))
        hCells.add(tCell("${colLetter(cSalah)}4", "Salah", 2))
        hCells.add(tCell("${colLetter(cNilai)}4", "Nilai", 2))
        hCells.add(tCell("${colLetter(cStatus)}4", "Status KKTP", 2))
        hCells.add(tCell("${colLetter(cTl)}4", "Tindak Lanjut", 2))
        append(row(4, *hCells.toTypedArray()))

        // Key row 5
        val kCells = mutableListOf(tCell("A5", "", 4), tCell("B5", "KUNCI JAWABAN", 4))
        col = 3
        report.itemStats.forEach { st ->
            kCells.add(tCell("${colLetter(col)}5", st.keyDisplay, 4))
            col++
        }
        kCells.add(tCell("${colLetter(cNilai)}5", "100", 4))
        kCells.add(tCell("${colLetter(cStatus)}5", "KKTP ${GradebookReportBuilder.formatNum(report.kktpThreshold)}", 4))
        kCells.add(tCell("${colLetter(cTl)}5", "Otomatis", 4))
        append(row(5, *kCells.toTypedArray()))

        // Student rows
        var rIdx = 6
        report.studentRows.forEachIndexed { idx, sr ->
            val sc = mutableListOf(
                nCell("A$rIdx", (idx + 1).toDouble(), 0),
                tCell("B$rIdx", sr.studentName, 0)
            )
            var c = 3
            report.itemStats.forEach { st ->
                val ans = sr.answersByCode[st.itemCode] ?: "-"
                sc.add(tCell("${colLetter(c)}$rIdx", ans, 0))
                c++
            }
            sc.add(nCell("${colLetter(cBenar)}$rIdx", sr.correctCount.toDouble(), 0))
            sc.add(nCell("${colLetter(cSalah)}$rIdx", sr.wrongCount.toDouble(), 0))
            sc.add(nCell("${colLetter(cNilai)}$rIdx", sr.finalScore, 0))
            sc.add(tCell("${colLetter(cStatus)}$rIdx", sr.statusKktp, 0))
            sc.add(tCell("${colLetter(cTl)}$rIdx", sr.followUp, 0))
            append(row(rIdx, *sc.toTypedArray()))
            rIdx++
        }

        // Bottom item statistics rows (matching PDF page 3)
        rIdx++
        val statRows = listOf<Pair<String, (Int) -> String>>(
            "Jumlah Siswa Menjawab Benar" to { i -> report.itemStats[i].correctCount.toString() },
            "Jumlah Siswa Menjawab Salah" to { i -> report.itemStats[i].wrongCount.toString() },
            "Indeks Kesukaran (P = B/JS)" to { i -> String.format(Locale.US, "%.2f", report.itemStats[i].difficultyP) },
            "Kategori Tingkat Kesukaran" to { i -> report.itemStats[i].difficultyCategory.label },
            "Daya Pembeda (D = BA/JA - BB/JB)" to { i -> String.format(Locale.US, "%.2f", report.itemStats[i].discriminationD) },
            "Persentase Benar (%)" to { i -> "${report.itemStats[i].correctPct}%" },
            "Distribusi Opsi / Pengecoh" to { i -> report.itemStats[i].distractorSummaryText().ifBlank { "-" } },
            "Rekomendasi Butir Soal" to { i -> report.itemStats[i].recommendation }
        )
        statRows.forEach { (label, fn) ->
            val cells = mutableListOf(tCell("B$rIdx", label, 3))
            var c = 3
            report.itemStats.indices.forEach { i ->
                cells.add(tCell("${colLetter(c)}$rIdx", fn(i), 0))
                c++
            }
            append(row(rIdx, *cells.toTypedArray()))
            rIdx++
        }
        append(sheetEnd())
    }

    private fun buildRemedialSheet(report: ExamAnalyticsReport, profile: TeacherProfile): String = buildString {
        append(sheetStart())
        append(row(1, tCell("A1", "PROGRAM & DAFTAR PELAKSANAAN REMEDIAL (OTOMATIS DARI ANALISIS SOAL)", 1)))
        append(row(2, tCell("A2", "Sekolah: ${profile.schoolName} | Mapel: ${report.subject} | Kelas: ${report.className} | KKTP: ${GradebookReportBuilder.formatNum(report.kktpThreshold)}", 0)))
        append(row(4,
            tCell("A4", "No", 2),
            tCell("B4", "Nama Peserta Didik (Otomatis)", 2),
            tCell("C4", "Nilai Awal", 2),
            tCell("D4", "TP / Materi Belum Dikuasai", 2),
            tCell("E4", "Bentuk Pembelajaran Remedial", 2),
            tCell("F4", "Nilai Remedial", 2),
            tCell("G4", "Nilai Akhir (MAX)", 2),
            tCell("H4", "Keterangan", 2)
        ))
        var rIdx = 5
        report.remedialList.forEachIndexed { idx, r ->
            append(row(rIdx,
                nCell("A$rIdx", (idx + 1).toDouble(), 0),
                tCell("B$rIdx", r.studentName, 0),
                nCell("C$rIdx", r.initialScore, 0),
                tCell("D$rIdx", r.weakTopicOrTp, 4),
                tCell("E$rIdx", r.remedialMethod, 4),
                if (r.remedialScore != null) nCell("F$rIdx", r.remedialScore, 4) else tCell("F$rIdx", "", 4),
                nCell("G$rIdx", r.finalScore, 0),
                tCell("H$rIdx", r.statusLabel, 0)
            ))
            rIdx++
        }
        rIdx += 2
        append(row(rIdx, tCell("B$rIdx", "*Nilai Akhir mengambil nilai terbaik MAX(Nilai Awal, Nilai Remedial).", 0)))
        rIdx += 2
        append(row(rIdx, tCell("B$rIdx", "Mengetahui, Kepala Sekolah", 0), tCell("F$rIdx", "Guru Mata Pelajaran", 0)))
        rIdx += 3
        append(row(rIdx, tCell("B$rIdx", profile.principalName.ifBlank { "........................" }, 3), tCell("F$rIdx", profile.teacherName.ifBlank { "........................" }, 3)))
        rIdx++
        append(row(rIdx, tCell("B$rIdx", "NIP. ${profile.principalNip.ifBlank { "-" }}", 0), tCell("F$rIdx", "NIP. ${profile.nip.ifBlank { "-" }}", 0)))
        append(sheetEnd())
    }

    private fun buildEnrichmentSheet(report: ExamAnalyticsReport, profile: TeacherProfile): String = buildString {
        append(sheetStart())
        append(row(1, tCell("A1", "PROGRAM & DAFTAR PELAKSANAAN PENGAYAAN (OTOMATIS DARI ANALISIS SOAL)", 1)))
        append(row(2, tCell("A2", "Sekolah: ${profile.schoolName} | Mapel: ${report.subject} | Kelas: ${report.className} | Batas Pengayaan >= ${GradebookReportBuilder.formatNum(report.enrichmentThreshold)}", 0)))
        append(row(4,
            tCell("A4", "No", 2),
            tCell("B4", "Nama Peserta Didik (Otomatis)", 2),
            tCell("C4", "Nilai Asesmen", 2),
            tCell("D4", "Bentuk Kegiatan Pengayaan (Proyek/HOTS/Tutor Sebaya)", 2),
            tCell("E4", "Produk / Hasil Pengayaan", 2),
            tCell("F4", "Catatan / Apresiasi Guru", 2)
        ))
        var rIdx = 5
        report.enrichmentList.forEachIndexed { idx, e ->
            append(row(rIdx,
                nCell("A$rIdx", (idx + 1).toDouble(), 0),
                tCell("B$rIdx", e.studentName, 0),
                nCell("C$rIdx", e.examScore, 0),
                tCell("D$rIdx", e.enrichmentActivity, 4),
                tCell("E$rIdx", e.productResult, 4),
                tCell("F$rIdx", e.teacherNote, 4)
            ))
            rIdx++
        }
        rIdx += 3
        append(row(rIdx, tCell("B$rIdx", "Mengetahui, Kepala Sekolah", 0), tCell("E$rIdx", "Guru Mata Pelajaran", 0)))
        rIdx += 3
        append(row(rIdx, tCell("B$rIdx", profile.principalName.ifBlank { "........................" }, 3), tCell("E$rIdx", profile.teacherName.ifBlank { "........................" }, 3)))
        rIdx++
        append(row(rIdx, tCell("B$rIdx", "NIP. ${profile.principalNip.ifBlank { "-" }}", 0), tCell("E$rIdx", "NIP. ${profile.nip.ifBlank { "-" }}", 0)))
        append(sheetEnd())
    }

    private fun colLetter(index1Based: Int): String {
        var n = index1Based
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A' + rem))
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun safe(raw: String): String {
        val cleaned = raw.replace(XML_INVALID, "")
        val guarded = if (cleaned.isNotEmpty() && cleaned[0] in listOf('=', '+', '-', '@', '\t', '\r')) "'$cleaned" else cleaned
        return guarded.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
    }

    private fun tCell(ref: String, v: String, s: Int) = """<c r="$ref" t="inlineStr" s="$s"><is><t>${safe(v)}</t></is></c>"""
    private fun nCell(ref: String, v: Double, s: Int) = """<c r="$ref" s="$s"><v>$v</v></c>"""
    private fun row(num: Int, vararg cells: String) = """<row r="$num">${cells.joinToString("")}</row>"""
    private fun sheetStart() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>"""
    private fun sheetEnd() = """</sheetData></worksheet>"""
    private fun entry(zip: ZipOutputStream, path: String, xml: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(xml.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypesXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet4.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private fun rootRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="1_IDENTITAS" sheetId="1" r:id="rId1"/>
    <sheet name="2_ANALISIS_SOAL" sheetId="2" r:id="rId2"/>
    <sheet name="3_PROGRAM_REMEDIAL" sheetId="3" r:id="rId3"/>
    <sheet name="4_PROGRAM_PENGAYAAN" sheetId="4" r:id="rId4"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet4.xml"/>
  <Relationship Id="rId5" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    // styles: 0=default, 1=title navy bold, 2=header navy white bold, 3=label bold tint, 4=editable yellow cell
    private fun stylesXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="10"/><name val="Calibri"/></font>
    <font><b/><sz val="12"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FF102A43"/><name val="Calibri"/></font>
  </fonts>
  <fills count="5">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF16325C"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE6EEF8"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFFFF9C4"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border><left style="thin"/><right style="thin"/><top style="thin"/><bottom style="thin"/><diagonal/></border>
  </borders>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="0" fillId="4" borderId="1" applyFill="1" applyBorder="1"/>
  </cellXfs>
</styleSheet>"""
}
