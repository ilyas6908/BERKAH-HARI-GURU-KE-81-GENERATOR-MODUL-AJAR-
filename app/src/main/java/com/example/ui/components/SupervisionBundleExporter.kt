package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.DocType
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.StudentHabitEntry
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.example.data.profile.SchoolAssetStore
import com.example.data.repository.GradebookSnapshot
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * One-click academic supervision & Ruang GTK evidence bundle PDF generator.
 * Merges school cover/identity, table of contents, readiness checklist,
 * selected teaching docs, KPI summaries (KKTP/7 Kebiasaan/Presensi), and
 * principal observation sheet into a single print-ready A4 PDF.
 */
object SupervisionBundleExporter {

    fun buildBundleMarkdown(
        profile: TeacherProfile,
        selectedDocs: List<TeachingDocument>,
        gradebook: GradebookSnapshot,
        habitEntries: List<StudentHabitEntry>,
        attendanceEntries: List<AttendanceEntryItem>,
        includeObservationSheet: Boolean = true
    ): String = buildString {
        val dateLabel = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
        appendLine("# BUNDEL SUPERVISI AKADEMIK & BUKTI DUKUNG")
        appendLine("**Disusun Tanggal:** $dateLabel | **Tahun Ajaran:** ${profile.academicYear}")
        appendLine("**Dasar Regulasi:** Permendikdasmen No. 10 & 13/2025 • BSKAP No. 046/H/KR/2025 • Kepmendikdasmen No. 127/P/2025")
        appendLine()

        appendLine("## 1. Daftar Isi Bukti Dukung")
        appendLine("| No | Komponen Administrasi | Jumlah / Status |")
        appendLine("| --- | --- | --- |")
        DocType.entries.forEachIndexed { idx, type ->
            val count = selectedDocs.count { it.safeDocType() == type }
            val status = if (count > 0) "$count dokumen terlampir" else "Belum dilampirkan"
            appendLine("| ${idx + 1} | ${type.label} | $status |")
        }
        appendLine("| 8 | Rekap Nilai & KKTP | ${gradebook.entries.size} siswa |")
        appendLine("| 9 | Jurnal 7 Kebiasaan Anak Indonesia Hebat | ${habitEntries.size} catatan |")
        appendLine("| 10 | Rekap Presensi Harian | ${attendanceEntries.size} catatan |")
        appendLine()

        appendLine("## 2. Ceklis Kesiapan Administrasi Guru")
        val checklistItems = listOf(
            "Identitas sekolah (NPSN ${profile.schoolNpsn}) & pengesahan lengkap" to (profile.schoolName.isNotBlank() && profile.principalName.isNotBlank()),
            "Capaian Pembelajaran terbaru (BSKAP 046/H/KR/2025) / ATP tersedia" to selectedDocs.any { it.safeDocType() == DocType.CP_TP_ATP },
            "Modul Ajar / RPP+ Pembelajaran Mendalam tersedia" to selectedDocs.any { it.safeDocType() == DocType.MODUL_AJAR },
            "LKPD & Asesmen KKTP tersedia" to selectedDocs.any { it.safeDocType() == DocType.LKPD || it.safeDocType() == DocType.ASESMEN },
            "Perencanaan Kokurikuler Lintas Disiplin / 7 Kebiasaan tersedia" to (selectedDocs.any { it.safeDocType() == DocType.KOKURIKULER_P5 } || habitEntries.isNotEmpty()),
            "Jurnal Refleksi Guru & Siswa tersedia" to selectedDocs.any { it.safeDocType() == DocType.JURNAL_REFLEKSI }
        )
        checklistItems.forEach { (label, ok) ->
            appendLine("- [${if (ok) "✓" else " "}] $label")
        }
        appendLine()

        if (gradebook.entries.isNotEmpty()) {
            appendLine("## 3. Ringkasan Rekap Nilai & KKTP")
            appendLine(
                GradebookReportBuilder.buildMarkdown(
                    subject = gradebook.subject,
                    className = gradebook.className,
                    kktpThreshold = gradebook.kktpThreshold,
                    entries = gradebook.entries.take(35)
                )
            )
            appendLine()
        }

        selectedDocs.forEachIndexed { idx, doc ->
            appendLine("---")
            appendLine("## Lampiran ${idx + 1}: ${doc.title}")
            appendLine("**Jenis:** ${doc.safeDocType().label} | **Mapel:** ${doc.subject} | **Kelas/Fase:** ${doc.grade} (${doc.phase}) | **Alokasi:** ${doc.duration}")
            appendLine()
            val cleanedBody = doc.contentMarkdown
                .replace(Regex("(?i)##\\s*Lembar Pengesahan[\\s\\S]*"), "")
                .trim()
            appendLine(cleanedBody.take(12_000))
            appendLine()
        }

        if (includeObservationSheet) {
            appendLine("---")
            appendLine("## Lembar Observasi & Umpan Balik Supervisi Kepala Sekolah")
            appendLine("| Aspek Pengamatan | Kurang (1) | Cukup (2) | Baik (3) | Sangat Baik (4) | Catatan |")
            appendLine("| --- | --- | --- | --- | --- | --- |")
            listOf(
                "Kesesuaian TP dengan CP BSKAP 046/2025",
                "Integrasi 8 Dimensi Profil Lulusan",
                "Prinsip Deep Learning (Berkesadaran, Bermakna, Menggembirakan)",
                "Tahapan Memahami – Mengaplikasi – Merefleksi",
                "Kualitas LKPD & Asesmen KKTP",
                "Pemanfaatan Media Visual / Digital & Diferensiasi"
            ).forEach { aspect ->
                appendLine("| $aspect | [ ] | [ ] | [ ] | [ ] | ............... |")
            }
            appendLine()
            appendLine("**Rekomendasi Tindak Lanjut:** ................................................................")
            appendLine()
        }
    }

    fun exportAndShareBundlePdf(
        context: Context,
        profile: TeacherProfile,
        selectedDocs: List<TeachingDocument>,
        gradebook: GradebookSnapshot,
        habitEntries: List<StudentHabitEntry>,
        attendanceEntries: List<AttendanceEntryItem>,
        schoolLogo: Bitmap?
    ): Result<File> = runCatching {
        val assets = SchoolAssetStore.loadActiveAssetsSync(context, profile.userId)
        val md = buildBundleMarkdown(
            profile = profile,
            selectedDocs = selectedDocs,
            gradebook = gradebook,
            habitEntries = habitEntries,
            attendanceEntries = attendanceEntries,
            includeObservationSheet = true
        )
        val pdfDoc = ProfessionalPdfRenderer.renderMarkdownDocumentPdf(
            title = "Bundel Supervisi Akademik — ${profile.schoolName}",
            docTypeLabel = "Bundel Supervisi Akademik",
            metadataRows = listOf(
                "Guru Penyusun" to "${profile.teacherName} (NIP. ${profile.nip})",
                "Kepala Sekolah" to "${profile.principalName} (NIP. ${profile.principalNip})",
                "Total Lampiran" to "${selectedDocs.size} perangkat ajar",
                "Tahun Ajaran" to profile.academicYear
            ),
            markdown = md,
            profile = profile,
            schoolLogo = schoolLogo ?: assets.logo,
            headerTemplate = assets.headerTemplate,
            teacherSignature = assets.teacherSignature,
            principalSignature = assets.principalSignature
        )
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val file = File(dir, "Bundel_Supervisi_${System.currentTimeMillis()}.pdf")
        try {
            FileOutputStream(file).use { pdfDoc.writeTo(it) }
        } finally {
            pdfDoc.close()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Bundel Supervisi Akademik ${profile.schoolName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Bagikan / Cetak Bundel Supervisi PDF"))
        file
    }
}
