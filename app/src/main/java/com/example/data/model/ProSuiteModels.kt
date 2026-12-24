package com.example.data.model

import com.example.data.agenda.CalendarDateUtils
import java.util.Locale

enum class StudentPointType(val label: String, val isPositive: Boolean) {
    PRESTASI("Prestasi / Positif", true),
    PELANGGARAN("Pelanggaran / Disiplin", false);

    companion object {
        fun fromRaw(raw: String): StudentPointType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PRESTASI
    }
}

data class StudentPointEntry(
    val id: String,
    val studentName: String,
    val nis: String = "",
    val className: String = "",
    val dateIso: String = CalendarDateUtils.todayIso(),
    val type: StudentPointType = StudentPointType.PRESTASI,
    val category: String = "Akademik",
    val points: Int = 10,
    val description: String = "",
    val handlerNote: String = "",
    val parentContacted: Boolean = false
)

data class StudentBkSummary(
    val studentName: String,
    val nis: String,
    val className: String,
    val meritPoints: Int,
    val demeritPoints: Int
) {
    val netScore: Int get() = meritPoints - demeritPoints
    val warningLevel: String
        get() = when {
            demeritPoints >= 100 -> "Konferensi Kasus"
            demeritPoints >= 75 -> "Panggilan Orang Tua"
            demeritPoints >= 50 -> "Peringatan SP-1"
            demeritPoints >= 25 -> "Pembinaan Wali"
            else -> "Baik / Aman"
        }
}

enum class DispositionStatus(val label: String) {
    BARU("Baru"),
    DIDISPOSISI("Didisposisi"),
    TINDAK_LANJUT("Ditindaklanjuti"),
    SELESAI("Selesai");

    fun next(): DispositionStatus = when (this) {
        BARU -> DIDISPOSISI
        DIDISPOSISI -> TINDAK_LANJUT
        TINDAK_LANJUT -> SELESAI
        SELESAI -> SELESAI
    }

    companion object {
        fun fromRaw(raw: String): DispositionStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: BARU
    }
}

data class MailDispositionEntry(
    val id: String,
    val mailNumber: String,
    val sender: String,
    val subject: String,
    val receivedDateIso: String = CalendarDateUtils.todayIso(),
    val targetRole: String = "Waka Kurikulum",
    val instruction: String = "",
    val status: DispositionStatus = DispositionStatus.BARU,
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class SubstituteTeacherRecord(
    val id: String,
    val dateIso: String = CalendarDateUtils.todayIso(),
    val absentTeacher: String,
    val reason: String = "Izin / Dinas Luar",
    val dayLabel: String = "Senin",
    val periodLabel: String = "Jam 1–2",
    val subject: String = "",
    val className: String = "",
    val substituteTeacher: String,
    val jpCount: Int = 2,
    val notifiedWa: Boolean = false
)

data class AccreditationStandardItem(
    val code: String,
    val name: String,
    val evidenceSummary: String,
    val readyCount: Int,
    val targetCount: Int
) {
    val readinessPercent: Int
        get() = if (targetCount <= 0) 0 else ((readyCount.toFloat() / targetCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
}

data class ProSuiteSnapshot(
    val bkPoints: List<StudentPointEntry> = emptyList(),
    val dispositions: List<MailDispositionEntry> = emptyList(),
    val outgoingMailSeq: Int = 1,
    val outgoingMailPrefix: String = "421.3",
    val substitutes: List<SubstituteTeacherRecord> = emptyList(),
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHm: String = "14:00",
    val fridayRecapEnabled: Boolean = false,
    val lastEncryptedBackupAt: Long = 0L,
    val backupReminderIntervalDays: Int = 0 // 0 = nonaktif, 7 = mingguan, 30 = bulanan
)

object ProSuiteHelpers {
    fun summarizeBkByStudent(entries: List<StudentPointEntry>): List<StudentBkSummary> {
        return entries
            .groupBy { "${it.studentName.trim().lowercase(Locale.ROOT)}|${it.className.trim().lowercase(Locale.ROOT)}" }
            .values
            .map { list ->
                val sample = list.first()
                StudentBkSummary(
                    studentName = sample.studentName,
                    nis = sample.nis,
                    className = sample.className,
                    meritPoints = list.filter { it.type == StudentPointType.PRESTASI }.sumOf { it.points },
                    demeritPoints = list.filter { it.type == StudentPointType.PELANGGARAN }.sumOf { it.points }
                )
            }
            .sortedByDescending { it.demeritPoints * 10 - it.meritPoints }
    }

    fun generateOutgoingMailNumber(
        prefix: String,
        sequence: Int,
        schoolCode: String,
        dateIso: String = CalendarDateUtils.todayIso()
    ): String {
        val parts = dateIso.split("-")
        val year = parts.getOrNull(0) ?: "2026"
        val monthIdx = (parts.getOrNull(1)?.toIntOrNull() ?: 1).coerceIn(1, 12)
        val romans = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")
        val seqPad = sequence.coerceAtLeast(1).toString().padStart(3, '0')
        val cleanCode = schoolCode.trim().uppercase(Locale.ROOT).ifBlank { "SEKOLAH" }
        val cleanPrefix = prefix.trim().ifBlank { "421.3" }
        return "$seqPad/$cleanPrefix/$cleanCode/${romans[monthIdx - 1]}/$year"
    }

    fun buildParentSummonsMarkdown(
        summary: StudentBkSummary,
        incidents: List<StudentPointEntry>,
        schoolName: String,
        meetingDateLabel: String
    ): String = buildString {
        appendLine("# SURAT PANGGILAN ORANG TUA / WALI MURID")
        appendLine("**Satuan Pendidikan:** $schoolName")
        appendLine("**Perihal:** Undangan Pembinaan Peserta Didik (${summary.warningLevel})")
        appendLine()
        appendLine("Dengan hormat, kami mengundang Bapak/Ibu Orang Tua / Wali dari peserta didik berikut:")
        appendLine("- **Nama Siswa**: ${summary.studentName}")
        appendLine("- **NIS / Kelas**: ${summary.nis.ifBlank { "-" }} / ${summary.className.ifBlank { "-" }}")
        appendLine("- **Akumulasi Poin Pelanggaran**: ${summary.demeritPoints} poin (Prestasi: +${summary.meritPoints} poin)")
        appendLine("- **Status Pembinaan**: ${summary.warningLevel}")
        appendLine("- **Waktu Pertemuan**: $meetingDateLabel")
        appendLine()
        appendLine("## Ringkasan Catatan Kedisiplinan")
        if (incidents.isEmpty()) {
            appendLine("- Konsultasi perkembangan belajar dan karakter peserta didik.")
        } else {
            incidents.forEach {
                appendLine("- **${it.dateIso}** (${it.category}, -${it.points} poin): ${it.description}")
            }
        }
        appendLine()
        appendLine("Kehadiran Bapak/Ibu sangat kami harapkan demi sinergi pembinaan terbaik bagi ananda.")
    }

    fun buildAccreditationStandards(
        docsCount: Int,
        gradeCount: Int,
        attendanceCount: Int,
        staffCount: Int,
        studentCount: Int,
        financeCount: Int,
        archiveCount: Int,
        dispositionCount: Int,
        announcementCount: Int,
        bkCount: Int
    ): List<AccreditationStandardItem> = listOf(
        AccreditationStandardItem(
            code = "SNP-1",
            name = "Standar Isi",
            evidenceSummary = "Dokumen CP/ATP, RPP+, Prosem & KKA",
            readyCount = docsCount.coerceAtMost(12),
            targetCount = 12
        ),
        AccreditationStandardItem(
            code = "SNP-2",
            name = "Standar Proses",
            evidenceSummary = "Perangkat ajar aktif, jadwal & guru pengganti",
            readyCount = (docsCount.coerceAtMost(6) + if (attendanceCount > 0) 4 else 0),
            targetCount = 10
        ),
        AccreditationStandardItem(
            code = "SNP-3",
            name = "Standar Kompetensi Lulusan",
            evidenceSummary = "Jurnal karakter, 7 Kebiasaan & catatan BK/prestasi",
            readyCount = (bkCount.coerceAtMost(5) + if (studentCount > 0) 5 else 0),
            targetCount = 10
        ),
        AccreditationStandardItem(
            code = "SNP-4",
            name = "Standar Penilaian",
            evidenceSummary = "Buku nilai KKTP, LJK & analisis butir/remedial",
            readyCount = gradeCount.coerceAtMost(20),
            targetCount = 20
        ),
        AccreditationStandardItem(
            code = "SNP-5",
            name = "Standar GTK / Tendik",
            evidenceSummary = "Direktori guru/TU, pembagian tugas & presensi",
            readyCount = staffCount.coerceAtMost(10),
            targetCount = 10
        ),
        AccreditationStandardItem(
            code = "SNP-6",
            name = "Standar Sarpras",
            evidenceSummary = "Buku induk siswa, kartu QR & dokumentasi arsip",
            readyCount = (studentCount.coerceAtMost(6) + archiveCount.coerceAtMost(4)),
            targetCount = 10
        ),
        AccreditationStandardItem(
            code = "SNP-7",
            name = "Standar Pengelolaan",
            evidenceSummary = "Disposisi surat, pengumuman & arsip tutup tahun",
            readyCount = (dispositionCount.coerceAtMost(4) + announcementCount.coerceAtMost(3) + archiveCount.coerceAtMost(3)),
            targetCount = 10
        ),
        AccreditationStandardItem(
            code = "SNP-8",
            name = "Standar Pembiayaan",
            evidenceSummary = "BKU Kas BOS/Komite & transaksi tercatat",
            readyCount = financeCount.coerceAtMost(10),
            targetCount = 10
        )
    )
}
