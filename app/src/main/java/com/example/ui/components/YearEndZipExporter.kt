package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.FinanceEntry
import com.example.data.model.GradeWeightConfig
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.PortalAccessSnapshot
import com.example.data.model.PortalPinSecurity
import com.example.data.model.RupiahFormatter
import com.example.data.model.SchoolStaffMember
import com.example.data.model.StudentMasterRecord
import com.example.data.model.TeacherProfile
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Packages year-end institutional records (Berita Acara, Grades CSV, Attendance CSV,
 * GTK CSV, BOS Finance CSV, and JSON Snapshot) into a single shareable .zip archive.
 */
object YearEndZipExporter {

    fun exportAndShare(
        context: Context,
        profile: TeacherProfile,
        portalSnapshot: PortalAccessSnapshot,
        students: List<StudentMasterRecord>,
        staffList: List<SchoolStaffMember>,
        gradeEntries: List<GradebookEntry>,
        gradeWeights: GradeWeightConfig,
        kktpThreshold: Double,
        attendanceEntries: List<AttendanceEntryItem>,
        financeEntries: List<FinanceEntry>,
        docsCount: Int,
        fullBackupJson: String
    ): Result<File> = runCatching {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val verificationCode = portalSnapshot.yearArchives.firstOrNull()?.verificationCode
            ?: PortalPinSecurity.generateVerificationCode("ZIP")
        val schoolSafe = profile.schoolName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(28).ifBlank { "SIM_Sekolah" }
        val dir = File(context.cacheDir, "exported_zips").apply { mkdirs() }
        val outFile = File(dir, "Arsip_Tahun_${schoolSafe}_$stamp.zip")

        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            fun addUtf8Entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val beritaAcara = buildString {
                appendLine("# ARSIP AKHIR TAHUN PELAJARAN ${profile.academicYear}")
                appendLine("- **Sekolah**: ${profile.schoolName.ifBlank { "SIM Sekolah" }} (NPSN: ${profile.schoolNpsn.ifBlank { "-" }})")
                appendLine("- **Kepala Sekolah**: ${profile.principalName} (NIP: ${profile.principalNip.ifBlank { "-" }})")
                appendLine("- **Guru / Operator**: ${profile.teacherName} (NIP: ${profile.nip.ifBlank { "-" }})")
                appendLine("- **Kode Verifikasi QR**: `SIMSEKOLAH|ARSIP:$verificationCode|TA:${profile.academicYear}|NPSN:${profile.schoolNpsn}`")
                appendLine("- **Total Siswa**: ${students.size}")
                appendLine("- **Total GTK**: ${staffList.size}")
                appendLine("- **Total Perangkat Ajar**: $docsCount")
                appendLine("- **Total Entri Nilai**: ${gradeEntries.size}")
                appendLine("- **Total Catatan Kehadiran**: ${attendanceEntries.size}")
                appendLine("- **Total Transaksi Kas BOS**: ${financeEntries.size}")
                appendLine()
                appendLine("_${TeacherProfile.footerAttribution()}_")
            }
            addUtf8Entry("01_Berita_Acara_Tutup_Tahun.md", beritaAcara)

            val gradesCsv = buildString {
                append('\uFEFF')
                appendLine("NISN,Nama_Siswa,Kelas,Mapel,Formatif,STS,SAS,Proyek,Nilai_Akhir,Status_KKTP")
                gradeEntries.forEach { g ->
                    val fin = g.finalScore(gradeWeights)
                    val status = if (fin >= kktpThreshold) "Tuntas" else "Remedial"
                    appendLine(
                        listOf(
                            g.nisn, g.studentName, g.className, g.subject,
                            GradebookReportBuilder.formatNum(g.formativeScore),
                            GradebookReportBuilder.formatNum(g.stsScore),
                            GradebookReportBuilder.formatNum(g.sasScore),
                            GradebookReportBuilder.formatNum(g.projectScore),
                            GradebookReportBuilder.formatNum(fin),
                            status
                        ).joinToString(",") { csvCell(it) }
                    )
                }
            }
            addUtf8Entry("02_Rekap_Nilai_KKTP.csv", gradesCsv)

            val attCsv = buildString {
                append('\uFEFF')
                appendLine("Tanggal,NIS,Nama_Siswa,Kelas,Status,Jam_Masuk,Catatan")
                attendanceEntries.forEach { a ->
                    appendLine(
                        listOf(a.dateIso, a.nis.ifBlank { a.nisn }, a.studentName, a.className, a.status.label, a.checkInTime, a.note)
                            .joinToString(",") { csvCell(it) }
                    )
                }
            }
            addUtf8Entry("03_Rekap_Kehadiran_Siswa.csv", attCsv)

            val gtkCsv = buildString {
                append('\uFEFF')
                appendLine("Nama,NIP_NUPTK,Peran,Mapel_Unit,Wali_Kelas,No_WA")
                staffList.forEach { st ->
                    appendLine(
                        listOf(st.name, st.nipOrNuptk, st.role.label, st.subjectOrUnit, st.homeroomClass, st.phone)
                            .joinToString(",") { csvCell(it) }
                    )
                }
            }
            addUtf8Entry("04_Direktori_GTK.csv", gtkCsv)

            val finCsv = buildString {
                append('\uFEFF')
                appendLine("Tanggal,Jenis,Kategori,Uraian,Pihak,Nominal_Rp")
                financeEntries.forEach { f ->
                    appendLine(
                        listOf(f.dateIso, f.type.label, f.category.label, f.description, f.partyName, RupiahFormatter.format(f.amount))
                            .joinToString(",") { csvCell(it) }
                    )
                }
            }
            addUtf8Entry("05_Buku_Kas_BOS.csv", finCsv)

            if (fullBackupJson.isNotBlank()) {
                addUtf8Entry("06_Backup_Lengkap_SIM.json", fullBackupJson)
            }
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Paket Arsip Akhir Tahun ${profile.schoolName} (${profile.academicYear})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan / Simpan Paket Arsip (.zip)"))
        outFile
    }

    private fun csvCell(raw: String): String {
        val safe = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) "'$raw" else raw
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
