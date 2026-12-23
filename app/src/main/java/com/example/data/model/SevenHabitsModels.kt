package com.example.data.model

import com.example.data.agenda.CalendarDateUtils

enum class HabitKey(
    val shortLabel: String,
    val fullLabel: String,
    val description: String
) {
    BANGUN_PAGI("Bangun Pagi", "Bangun Pagi", "Bangun tepat waktu & siap beraktivitas."),
    BERIBADAH("Beribadah", "Beribadah", "Menjalankan ibadah sesuai agama/kepercayaan."),
    BEROLAHRAGA("Berolahraga", "Berolahraga", "Aktivitas fisik atau senam minimal 15-30 menit."),
    MAKAN_SEHAT("Makan Sehat", "Makan Sehat & Bergizi", "Konsumsi makanan seimbang & air putih cukup."),
    GEMAR_BELAJAR("Gemar Belajar", "Gemar Belajar", "Membaca, berdiskusi, atau mengerjakan tugas."),
    BERMASYARAKAT("Bermasyarakat", "Bermasyarakat", "Membantu keluarga, teman, dan peduli lingkungan."),
    TIDUR_CEPAT("Tidur Cepat", "Tidur Cepat", "Istirahat malam cukup dan tepat waktu.");

    companion object {
        fun fromRaw(raw: String?): HabitKey? =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

data class StudentHabitEntry(
    val id: String,
    val studentName: String,
    val nisn: String = "",
    val className: String = "Kelas 7A",
    val dateIso: String = CalendarDateUtils.todayIso(),
    val completedHabits: Set<HabitKey> = emptySet(),
    val reflectionNote: String = ""
) {
    fun completionPercent(): Int =
        ((completedHabits.size * 100f) / HabitKey.entries.size).toInt()
}

object SevenHabitsReportBuilder {
    fun buildMarkdown(
        dateIso: String,
        className: String,
        entries: List<StudentHabitEntry>
    ): String = buildString {
        appendLine("# REKAP JURNAL 7 KEBIASAAN ANAK INDONESIA HEBAT")
        appendLine("Program Penguatan Karakter Kokurikuler — Permendikdasmen No. 13 Tahun 2025")
        appendLine()
        appendLine("- **Tanggal**: ${CalendarDateUtils.formatDisplayDate(dateIso)}")
        appendLine("- **Kelas**: ${className.ifBlank { "Semua Kelas" }}")
        appendLine("- **Jumlah Siswa**: ${entries.size}")
        val avg = if (entries.isEmpty()) 0 else entries.sumOf { it.completionPercent() } / entries.size
        appendLine("- **Rata-rata Ketercapaian Harian**: $avg%")
        appendLine()
        appendLine("## Capaian Per Kebiasaan")
        HabitKey.entries.forEach { habit ->
            val count = entries.count { habit in it.completedHabits }
            val pct = if (entries.isEmpty()) 0 else (count * 100) / entries.size
            appendLine("- **${habit.fullLabel}**: $count / ${entries.size} siswa ($pct%)")
        }
        appendLine()
        appendLine("## Rincian Ceklis Siswa")
        if (entries.isEmpty()) {
            appendLine("- Belum ada data siswa yang dicatat pada tanggal ini.")
        } else {
            entries.forEachIndexed { idx, entry ->
                val doneList = if (entry.completedHabits.isEmpty()) {
                    "Belum ada yang dicentang"
                } else {
                    entry.completedHabits.joinToString(", ") { it.shortLabel }
                }
                val notePart = entry.reflectionNote.trim().takeIf { it.isNotEmpty() }?.let { " | Catatan: $it" } ?: ""
                appendLine("${idx + 1}. **${entry.studentName}** (${entry.className}) — **${entry.completedHabits.size}/7 (${entry.completionPercent()}%)** — $doneList$notePart")
            }
        }
        appendLine()
        appendLine("## Tindak Lanjut & Refleksi Guru")
        appendLine("- Apresiasi peserta didik dengan konsistensi kebiasaan tinggi.")
        appendLine("- Kolaborasi dengan orang tua/wali untuk mendampingi kebiasaan yang masih perlu penguatan.")
    }
}
