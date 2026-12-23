package com.example.data.model

import java.util.Locale

enum class KktpLevel(val label: String, val description: String) {
    BELUM_BERKEMBANG("Perlu Bimbingan", "Belum mencapai ketuntasan minimal, perlu remedial terbimbing."),
    LAYAK("Layak", "Sudah menunjukkan sebagian indikator kompetensi."),
    CAKAP("Cakap", "Tuntas memenuhi seluruh indikator KKTP."),
    MAHIR("Mahir", "Melampaui KKTP dan siap menjadi tutor sebaya / pengayaan.")
}

data class GradebookEntry(
    val id: String,
    val studentName: String,
    val nisn: String = "",
    val className: String = "Kelas 7A",
    val subject: String = "IPA",
    val formativeScore: Double = 0.0,
    val summativeScore: Double = 0.0,
    val projectScore: Double = 0.0,
    val note: String = ""
) {
    /**
     * Final weighted score: 30% Formatif + 40% Sumatif + 30% Proyek / Kokurikuler.
     */
    fun finalScore(): Double {
        val raw = formativeScore.coerceIn(0.0, 100.0) * 0.30 +
            summativeScore.coerceIn(0.0, 100.0) * 0.40 +
            projectScore.coerceIn(0.0, 100.0) * 0.30
        return Math.round(raw * 10.0) / 10.0
    }

    fun isPassed(kktpThreshold: Double): Boolean = finalScore() >= kktpThreshold

    fun kktpLevel(kktpThreshold: Double): KktpLevel {
        val score = finalScore()
        return when {
            score >= (kktpThreshold + 15.0).coerceAtMost(92.0) -> KktpLevel.MAHIR
            score >= kktpThreshold -> KktpLevel.CAKAP
            score >= (kktpThreshold - 15.0).coerceAtLeast(50.0) -> KktpLevel.LAYAK
            else -> KktpLevel.BELUM_BERKEMBANG
        }
    }
}

object GradebookReportBuilder {
    fun buildMarkdown(
        subject: String,
        className: String,
        kktpThreshold: Double,
        entries: List<GradebookEntry>
    ): String = buildString {
        appendLine("# REKAP NILAI & KETERCAPAIAN KKTP")
        appendLine("Pembelajaran Mendalam (Deep Learning) — Permendikdasmen No. 10 & 13 Tahun 2025")
        appendLine()
        appendLine("- **Mata Pelajaran**: ${subject.ifBlank { "-" }}")
        appendLine("- **Kelas**: ${className.ifBlank { "-" }}")
        appendLine("- **Batas Ketuntasan (KKTP)**: ${formatNum(kktpThreshold)}")
        appendLine("- **Bobot Nilai**: Formatif 30% • Sumatif 40% • Proyek/Kokurikuler 30%")
        val avg = if (entries.isEmpty()) 0.0 else entries.map { it.finalScore() }.average()
        val passedCount = entries.count { it.isPassed(kktpThreshold) }
        val passPct = if (entries.isEmpty()) 0 else (passedCount * 100) / entries.size
        appendLine("- **Rata-rata Kelas**: ${formatNum(avg)}")
        appendLine("- **Ketuntasan**: $passedCount / ${entries.size} siswa ($passPct%)")
        appendLine()
        appendLine("## Daftar Nilai Peserta Didik")
        if (entries.isEmpty()) {
            appendLine("- Belum ada nilai siswa yang dimasukkan.")
        } else {
            entries.forEachIndexed { idx, e ->
                val finalVal = formatNum(e.finalScore())
                val status = if (e.isPassed(kktpThreshold)) "Tuntas (${e.kktpLevel(kktpThreshold).label})" else "Perlu Bimbingan"
                val noteSuffix = e.note.trim().takeIf { it.isNotEmpty() }?.let { " | $it" } ?: ""
                appendLine(
                    "${idx + 1}. **${e.studentName}** — F:${formatNum(e.formativeScore)} • S:${formatNum(e.summativeScore)} • P:${formatNum(e.projectScore)} → **Akhir: $finalVal** — $status$noteSuffix"
                )
            }
        }
    }

    fun formatNum(value: Double): String = String.format(Locale.US, "%.1f", value)
}
