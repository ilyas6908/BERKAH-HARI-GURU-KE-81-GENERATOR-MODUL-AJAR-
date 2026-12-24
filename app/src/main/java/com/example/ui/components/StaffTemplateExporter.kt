package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.SchoolStaffMember
import com.example.data.model.StaffRole
import com.example.data.model.StaffRosterParser
import com.example.data.model.TeacherProfile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates and shares genuine OpenXML (.xlsx) and CSV templates/exports
 * for Guru, Wali Kelas, Kepala Sekolah, and Tenaga Administrasi / TU.
 */
object StaffTemplateExporter {
    private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    private const val CSV_MIME = "text/csv"
    private val XML_INVALID = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]")

    private val sampleRows: List<SchoolStaffMember> = listOf(
        SchoolStaffMember("s1", "Dr. Hendra Wijaya, M.Pd.", "197504122000031002", StaffRole.KEPALA_SEKOLAH, "Manajemen Sekolah", "-", "081234567801", "kepsek@sekolah.sch.id", "PNS"),
        SchoolStaffMember("s2", "Ilyas Auliya Alqarany, S.Pd.", "199305102022211005", StaffRole.WALI_KELAS, "IPA", "Kelas 7A", "08315882350", "ilyas@sekolah.sch.id", "PPPK"),
        SchoolStaffMember("s3", "Siti Rahmawati, S.Pd.", "198811202015042001", StaffRole.GURU_MAPEL, "Bahasa Indonesia", "-", "081234567803", "siti@sekolah.sch.id", "PNS"),
        SchoolStaffMember("s4", "Agus Saputra, S.E.", "199002152019031004", StaffRole.TU_ADMIN, "Tata Usaha & Surat", "-", "081234567804", "tu@sekolah.sch.id", "PPPK"),
        SchoolStaffMember("s5", "Rina Kartika, S.Kom.", "-", StaffRole.OPERATOR, "Dapodik & CBT", "-", "081234567805", "operator@sekolah.sch.id", "PTT")
    )

    fun shareTemplateCsv(context: Context): Result<File> = runCatching {
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val file = File(dir, "Template_Impor_Guru_Wali_TU_SIM_Sekolah.csv")
        file.writeText("\uFEFF" + StaffRosterParser.buildTemplateCsv(), Charsets.UTF_8)
        shareFile(context, file, CSV_MIME, "Bagikan Template CSV Guru & Wali Kelas")
    }

    fun shareTemplateXlsx(context: Context, profile: TeacherProfile): Result<File> = runCatching {
        val bytes = buildStaffXlsxBytes(profile, sampleRows, isTemplate = true)
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val file = File(dir, "Template_Impor_Guru_Wali_TU_SIM_Sekolah.xlsx")
        FileOutputStream(file).use { it.write(bytes) }
        shareFile(context, file, XLSX_MIME, "Bagikan Template Excel (.xlsx) Guru & Wali Kelas")
    }

    fun shareStaffExportXlsx(
        context: Context,
        profile: TeacherProfile,
        staffList: List<SchoolStaffMember>
    ): Result<File> = runCatching {
        val rows = if (staffList.isEmpty()) sampleRows else staffList
        val bytes = buildStaffXlsxBytes(profile, rows, isTemplate = false)
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val file = File(dir, "Direktori_GTK_TU_${System.currentTimeMillis()}.xlsx")
        FileOutputStream(file).use { it.write(bytes) }
        shareFile(context, file, XLSX_MIME, "Ekspor Data Guru, Wali Kelas & TU (.xlsx)")
    }

    private fun shareFile(context: Context, file: File, mime: String, chooserTitle: String): File {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
        return file
    }

    private fun buildStaffXlsxBytes(
        profile: TeacherProfile,
        rows: List<SchoolStaffMember>,
        isTemplate: Boolean
    ): ByteArray {
        val sheet1 = staffSheetXml(profile, rows, isTemplate)
        val sheet2 = guideSheetXml()
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip ->
            entry(zip, "[Content_Types].xml", contentTypesXml())
            entry(zip, "_rels/.rels", rootRelsXml())
            entry(zip, "xl/workbook.xml", workbookXml())
            entry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            entry(zip, "xl/styles.xml", stylesXml())
            entry(zip, "xl/worksheets/sheet1.xml", sheet1)
            entry(zip, "xl/worksheets/sheet2.xml", sheet2)
        }
        return bos.toByteArray()
    }

    private fun entry(zip: ZipOutputStream, path: String, xml: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(xml.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun safe(raw: String): String {
        val cleaned = raw.replace(XML_INVALID, "")
        val safeVal = if (cleaned.isNotEmpty() && cleaned[0] in listOf('=', '+', '-', '@', '\t', '\r')) "'$cleaned" else cleaned
        return safeVal
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun tCell(ref: String, value: String, s: Int = 0): String =
        """<c r="$ref" t="inlineStr" s="$s"><is><t>${safe(value)}</t></is></c>"""

    private fun nCell(ref: String, value: Int, s: Int = 3): String =
        """<c r="$ref" s="$s"><v>$value</v></c>"""

    private fun staffSheetXml(
        profile: TeacherProfile,
        rows: List<SchoolStaffMember>,
        isTemplate: Boolean
    ): String {
        val sb = StringBuilder()
        val title = if (isTemplate) {
            "TEMPLATE IMPOR DATA GURU, WALI KELAS & TENAGA ADMINISTRASI (TU)"
        } else {
            "DIREKTORI GTK, WALI KELAS & TENAGA ADMINISTRASI — ${profile.schoolName}"
        }
        val subtitle = if (isTemplate) {
            "Hapus contoh baris di bawah lalu isi data satuan pendidikan Anda. Jangan ubah baris header (baris 5)."
        } else {
            "NPSN: ${profile.schoolNpsn.ifBlank { "-" }} • Tahun Ajaran: ${profile.academicYear} • ${profile.brandedAppName()}"
        }
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="6" customWidth="1"/>
    <col min="2" max="2" width="28" customWidth="1"/>
    <col min="3" max="3" width="22" customWidth="1"/>
    <col min="4" max="4" width="20" customWidth="1"/>
    <col min="5" max="5" width="22" customWidth="1"/>
    <col min="6" max="6" width="14" customWidth="1"/>
    <col min="7" max="7" width="17" customWidth="1"/>
    <col min="8" max="8" width="24" customWidth="1"/>
    <col min="9" max="9" width="18" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">${tCell("A1", title, 2)}</row>
    <row r="2">${tCell("A2", subtitle, 0)}</row>
    <row r="3">${tCell("A3", "Total GTK / Tendik:", 4)}<c r="B3" s="4"><f>COUNTA(B6:B${(5 + rows.size).coerceAtLeast(6)})</f></c></row>
    <row r="5">
      ${tCell("A5", "No", 1)}
      ${tCell("B5", "Nama Lengkap", 1)}
      ${tCell("C5", "NIP/NUPTK", 1)}
      ${tCell("D5", "Jabatan", 1)}
      ${tCell("E5", "Mapel/Unit", 1)}
      ${tCell("F5", "Wali Kelas", 1)}
      ${tCell("G5", "No HP/WA", 1)}
      ${tCell("H5", "Email", 1)}
      ${tCell("I5", "Status Kepegawaian", 1)}
    </row>"""
        )
        rows.forEachIndexed { idx, m ->
            val r = 6 + idx
            sb.append(
                """
    <row r="$r">
      ${nCell("A$r", idx + 1, 3)}
      ${tCell("B$r", m.name, 3)}
      ${tCell("C$r", m.nipOrNuptk, 3)}
      ${tCell("D$r", m.role.label, 3)}
      ${tCell("E$r", m.subjectOrUnit, 3)}
      ${tCell("F$r", m.homeroomClass.ifBlank { "-" }, 3)}
      ${tCell("G$r", m.phone, 3)}
      ${tCell("H$r", m.email, 3)}
      ${tCell("I$r", m.employmentStatus, 3)}
    </row>"""
            )
        }
        val footRow = 7 + rows.size
        sb.append(
            """
    <row r="$footRow">${tCell("A$footRow", TeacherProfile.footerAttribution(), 0)}</row>
  </sheetData>
</worksheet>"""
        )
        return sb.toString()
    }

    private fun guideSheetXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cols>
    <col min="1" max="1" width="24" customWidth="1"/>
    <col min="2" max="2" width="58" customWidth="1"/>
  </cols>
  <sheetData>
    <row r="1">${tCell("A1", "PETUNJUK PENGISIAN TEMPLATE GTK & TU", 2)}</row>
    <row r="3">${tCell("A3", "Kolom", 1)}${tCell("B3", "Keterangan / Contoh Nilai", 1)}</row>
    <row r="4">${tCell("A4", "Nama Lengkap", 3)}${tCell("B4", "Nama lengkap beserta gelar (wajib diisi)", 3)}</row>
    <row r="5">${tCell("A5", "NIP/NUPTK", 3)}${tCell("B5", "Isi NIP / NUPTK / NIK atau tanda '-' jika belum ada", 3)}</row>
    <row r="6">${tCell("A6", "Jabatan", 3)}${tCell("B6", "Kepala Sekolah, Wakasek, Wali Kelas, Guru Mapel, Guru BK, TU / Admin, Operator, Pustakawan, Laboran, Keuangan", 3)}</row>
    <row r="7">${tCell("A7", "Mapel/Unit", 3)}${tCell("B7", "Mata pelajaran yang diampu atau unit kerja TU (mis. IPA, Tata Usaha & Surat)", 3)}</row>
    <row r="8">${tCell("A8", "Wali Kelas", 3)}${tCell("B8", "Isi rombel jika menjadi wali kelas (mis. Kelas 7A), kosongkan atau '-' jika tidak", 3)}</row>
    <row r="9">${tCell("A9", "Status Kepegawaian", 3)}${tCell("B9", "PNS, PPPK, GTT, GTY, PTT, atau Honorer", 3)}</row>
  </sheetData>
</worksheet>"""

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Data GTK &amp; TU" sheetId="1" r:id="rId1"/>
    <sheet name="Petunjuk" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="10"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="12"/><color rgb="FF0D4F4B"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0D4F4B"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE6F4F2"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellXfs count="5">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>
  </cellXfs>
</styleSheet>"""
}
