package com.example.data.model

import com.example.data.agenda.CalendarDateUtils

enum class AnecdotalCategory(val label: String) {
    PRESTASI("Prestasi"),
    KEDISIPLINAN("Kedisiplinan"),
    KONSELING("Konseling"),
    ORTU("Tindak Lanjut Ortu")
}

enum class AssignmentStatus(val shortLabel: String, val label: String) {
    BELUM("B", "Belum"),
    TERLAMBAT("T", "Terlambat"),
    SUDAH("S", "Sudah"),
    DINILAI("N", "Dinilai")
}

enum class DutyAgendaType(val label: String) {
    PIKET("Guru Piket"),
    INVAL("Pengganti / In-Val"),
    RAPAT("Notulen Rapat"),
    KEJADIAN("Berita Acara Kelas")
}

data class TeachingJournalItem(
    val id: String,
    val dateIso: String = CalendarDateUtils.todayIso(),
    val periodLabel: String = "Jam ke 1–2",
    val className: String = "Kelas 7A",
    val subject: String = "IPA",
    val topic: String = "",
    val learningObjective: String = "",
    val absentSummary: String = "",
    val challengeNote: String = "",
    val reflectionNote: String = "",
    val photoPath: String = ""
)

data class AnecdotalNoteItem(
    val id: String,
    val dateIso: String = CalendarDateUtils.todayIso(),
    val studentName: String,
    val className: String = "Kelas 7A",
    val category: AnecdotalCategory = AnecdotalCategory.KONSELING,
    val description: String = "",
    val followUp: String = ""
)

data class StudentSubmissionState(
    val studentName: String,
    val status: AssignmentStatus = AssignmentStatus.BELUM
)

data class AssignmentTrackerItem(
    val id: String,
    val title: String,
    val className: String = "Kelas 7A",
    val dueDateIso: String = CalendarDateUtils.todayIso(),
    val note: String = "",
    val submissions: List<StudentSubmissionState> = emptyList()
)

data class DutyAgendaItem(
    val id: String,
    val dateIso: String = CalendarDateUtils.todayIso(),
    val type: DutyAgendaType = DutyAgendaType.PIKET,
    val title: String,
    val participantsOrClass: String = "",
    val summary: String = "",
    val actionItems: String = ""
)

data class DailyAdminSnapshot(
    val journals: List<TeachingJournalItem> = emptyList(),
    val anecdotes: List<AnecdotalNoteItem> = emptyList(),
    val assignments: List<AssignmentTrackerItem> = emptyList(),
    val duties: List<DutyAgendaItem> = emptyList()
)

object DailyAdminReportBuilder {
    fun buildJournalMarkdown(
        profile: TeacherProfile,
        journals: List<TeachingJournalItem>
    ): String = buildString {
        appendLine("# JURNAL MENGAJAR HARIAN & REFLEKSI GURU")
        appendLine("Dokumen Administrasi & Bukti Dukung Kinerja (SKP) — ${profile.schoolName}")
        appendLine()
        appendLine("- **Guru**: ${profile.teacherName} (NIP: ${profile.nip.ifBlank { "-" }})")
        appendLine("- **Total Catatan**: ${journals.size} sesi")
        appendLine()
        if (journals.isEmpty()) {
            appendLine("- Belum ada catatan jurnal mengajar.")
        } else {
            journals.sortedByDescending { it.dateIso }.forEachIndexed { idx, j ->
                appendLine("## ${idx + 1}. ${CalendarDateUtils.formatDisplayDate(j.dateIso)} — ${j.className} (${j.periodLabel})")
                appendLine("- **Mapel / Materi**: ${j.subject} — ${j.topic.ifBlank { "-" }}")
                if (j.learningObjective.isNotBlank()) appendLine("- **TP Dicapai**: ${j.learningObjective}")
                if (j.absentSummary.isNotBlank()) appendLine("- **Ketidakhadiran**: ${j.absentSummary}")
                if (j.challengeNote.isNotBlank()) appendLine("- **Kendala Kelas**: ${j.challengeNote}")
                if (j.reflectionNote.isNotBlank()) appendLine("- **Refleksi**: ${j.reflectionNote}")
                if (j.photoPath.isNotBlank()) appendLine("- **Bukti Foto**: Terlampir di aplikasi")
                appendLine()
            }
        }
    }

    fun buildDutyMarkdown(
        profile: TeacherProfile,
        items: List<DutyAgendaItem>
    ): String = buildString {
        appendLine("# ARSIP AGENDA PIKET, IN-VAL & BERITA ACARA")
        appendLine("Satuan Pendidikan: ${profile.schoolName}")
        appendLine()
        if (items.isEmpty()) {
            appendLine("- Belum ada agenda piket atau berita acara.")
        } else {
            items.sortedByDescending { it.dateIso }.forEachIndexed { idx, d ->
                appendLine("## ${idx + 1}. [${d.type.label}] ${d.title}")
                appendLine("- **Tanggal**: ${CalendarDateUtils.formatDisplayDate(d.dateIso)}")
                if (d.participantsOrClass.isNotBlank()) appendLine("- **Kelas / Peserta**: ${d.participantsOrClass}")
                if (d.summary.isNotBlank()) appendLine("- **Uraian**: ${d.summary}")
                if (d.actionItems.isNotBlank()) appendLine("- **Tindak Lanjut**: ${d.actionItems}")
                appendLine()
            }
        }
    }
}
