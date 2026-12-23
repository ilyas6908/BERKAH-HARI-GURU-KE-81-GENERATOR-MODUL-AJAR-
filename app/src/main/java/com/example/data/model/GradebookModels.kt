package com.example.data.model

import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class KktpLevel(val label: String, val description: String) {
    BELUM_BERKEMBANG("Perlu Bimbingan", "Belum mencapai ketuntasan minimal, perlu remedial terbimbing."),
    LAYAK("Layak", "Sudah menunjukkan sebagian indikator kompetensi."),
    CAKAP("Cakap", "Tuntas memenuhi seluruh indikator KKTP."),
    MAHIR("Mahir", "Melampaui KKTP dan siap menjadi tutor sebaya / pengayaan.")
}

enum class GradeColumnKey(val label: String, val shortLabel: String) {
    FORMATIF("Formatif", "Form"),
    TP1("Sumatif TP 1", "TP1"),
    TP2("Sumatif TP 2", "TP2"),
    TUGAS("Tugas / PR", "Tugas"),
    PRAKTIK("Praktik / Unjuk Kerja", "Prak"),
    STS("Sumatif Tengah Semester", "STS"),
    SAS("Sumatif Akhir Semester", "SAS"),
    PROYEK("Proyek / Kokurikuler", "Proy")
}

enum class FormativeCategory(val label: String, val shortLabel: String) {
    KUIS("Kuis Harian", "Kuis"),
    TUGAS("Tugas / PR", "Tugas"),
    OBSERVASI("Observasi / Sikap", "Obs"),
    DISKUSI("Keaktifan / Diskusi", "Disk"),
    UH("Ulangan Harian", "UH"),
    PRAKTIK("Praktik Cepat", "Prak")
}

data class DailyFormativeRecord(
    val id: String,
    val title: String,
    val dateIso: String,
    val className: String = "Kelas 7A",
    val category: FormativeCategory = FormativeCategory.KUIS,
    val note: String = "",
    val scores: Map<String, Double> = emptyMap() // keyed by studentName (trimmed lowercase or exact name)
) {
    fun scoreFor(studentName: String): Double? {
        val exact = scores[studentName]
        if (exact != null) return exact
        return scores.entries.firstOrNull { it.key.equals(studentName.trim(), ignoreCase = true) }?.value
    }

    fun classAverage(): Double {
        if (scores.isEmpty()) return 0.0
        val avg = scores.values.average()
        return (avg * 10.0).roundToInt() / 10.0
    }
}

object DailyFormativeHelper {
    fun averageForStudent(records: List<DailyFormativeRecord>, studentName: String, className: String): Double? {
        val vals = records
            .filter { className.isBlank() || it.className.equals(className, ignoreCase = true) }
            .mapNotNull { it.scoreFor(studentName) }
        if (vals.isEmpty()) return null
        return ((vals.average() * 10.0).roundToInt() / 10.0).coerceIn(0.0, 100.0)
    }

    fun buildMarkdown(
        subject: String,
        className: String,
        records: List<DailyFormativeRecord>
    ): String = buildString {
        appendLine("# REKAP NILAI HARIAN & FORMATIF")
        appendLine("Asesmen Formatif Berkelanjutan — Kurikulum Merdeka")
        appendLine()
        appendLine("- **Mata Pelajaran**: ${subject.ifBlank { "-" }}")
        appendLine("- **Kelas**: ${className.ifBlank { "Semua Kelas" }}")
        appendLine("- **Jumlah Sesi Penilaian**: ${records.size}")
        appendLine()
        if (records.isEmpty()) {
            appendLine("- Belum ada sesi nilai harian/formatif.")
        } else {
            records.sortedByDescending { it.dateIso }.forEachIndexed { idx, r ->
                appendLine("## ${idx + 1}. [${r.category.label}] ${r.title} (${r.dateIso})")
                appendLine("- **Kelas**: ${r.className} • **Rata-rata**: ${GradebookReportBuilder.formatNum(r.classAverage())} • **Jumlah Nilai**: ${r.scores.size}")
                if (r.note.isNotBlank()) appendLine("- **Catatan**: ${r.note}")
                r.scores.entries.sortedBy { it.key }.forEach { (name, sc) ->
                    appendLine("  - $name: **${GradebookReportBuilder.formatNum(sc)}**")
                }
                appendLine()
            }
        }
    }
}

data class GradebookWeights(
    val formativePct: Int = 20,
    val summativePct: Int = 35,
    val examPct: Int = 25,
    val projectPct: Int = 20
) {
    val totalPct: Int get() = (formativePct + summativePct + examPct + projectPct).coerceAtLeast(1)

    fun normalizedFormative(): Double = formativePct.toDouble() / totalPct
    fun normalizedSummative(): Double = summativePct.toDouble() / totalPct
    fun normalizedExam(): Double = examPct.toDouble() / totalPct
    fun normalizedProject(): Double = projectPct.toDouble() / totalPct

    fun summaryLabel(): String =
        "Form ${formativePct}% • Sum/TP ${summativePct}% • STS/SAS ${examPct}% • Proy ${projectPct}%"
}

enum class ScoreCurveMethod(val label: String, val shortLabel: String, val description: String) {
    NONE(
        "Nilai Murni",
        "Murni",
        "Tidak ada penyesuaian. Menggunakan nilai asli/remedial apa adanya."
    ),
    KKTP_REMEDIAL(
        "Tuntas Batas KKTP (Remedial)",
        "KKTP",
        "Siswa di bawah KKTP yang sudah tuntas remedial naik otomatis ke batas KKTP."
    ),
    LINEAR_MIN_MAX(
        "Skala Rentang (Linear Min–Max)",
        "Linear",
        "Memetakan rentang nilai asli kelas secara proporsional ke rentang target tanpa mengubah peringkat."
    ),
    ADD_FIXED_CAP(
        "Tambah Poin Tetap + Plafon",
        "+Poin",
        "Menambah poin tetap secara merata untuk semua siswa dengan batas maksimal yang ditentukan."
    ),
    PARTICIPATION_BONUS(
        "Bonus Partisipasi (Presensi & 7K)",
        "Bonus",
        "Menambah bonus transparan dari persentase kehadiran & konsistensi 7 Kebiasaan Anak Indonesia Hebat."
    ),
    SQUARE_ROOT(
        "Kurva Akar Kuadrat",
        "Akar",
        "Menghitung 10 × √nilai. Mengangkat nilai rendah lebih signifikan sementara nilai tinggi tetap proporsional."
    )
}

data class ScoreCurveConfig(
    val method: ScoreCurveMethod = ScoreCurveMethod.NONE,
    val targetMin: Double = 72.0,
    val targetMax: Double = 95.0,
    val fixedAdd: Double = 5.0,
    val capMax: Double = 100.0,
    val attendanceBonusMax: Double = 3.0,
    val habitsBonusMax: Double = 2.0,
    val reason: String = "Penyesuaian hasil asesmen sesuai evaluasi tingkat kesukaran butir soal."
)

data class GradebookEntry(
    val id: String,
    val studentName: String,
    val nisn: String = "",
    val className: String = "Kelas 7A",
    val subject: String = "IPA",
    val formativeScore: Double = 0.0,
    val summativeScore: Double = 0.0,
    val projectScore: Double = 0.0,
    val tp1Score: Double = 0.0,
    val tp2Score: Double = 0.0,
    val tugasScore: Double = 0.0,
    val praktikScore: Double = 0.0,
    val stsScore: Double = 0.0,
    val sasScore: Double = 0.0,
    val remedialScore: Double = 0.0,
    val remedialDone: Boolean = false,
    val adjustedFinalScore: Double? = null,
    val adjustmentNote: String = "",
    val note: String = ""
) {
    /**
     * Legacy weighted raw score (used when custom multi-column fields are untouched).
     */
    private fun hasExtendedColumns(): Boolean =
        tp1Score > 0.0 || tp2Score > 0.0 || tugasScore > 0.0 ||
            praktikScore > 0.0 || stsScore > 0.0 || sasScore > 0.0

    fun formativeAverage(): Double {
        val parts = buildList {
            if (formativeScore > 0.0) add(formativeScore.coerceIn(0.0, 100.0))
            if (tugasScore > 0.0) add(tugasScore.coerceIn(0.0, 100.0))
            if (praktikScore > 0.0) add(praktikScore.coerceIn(0.0, 100.0))
        }
        return if (parts.isEmpty()) formativeScore.coerceIn(0.0, 100.0) else parts.average()
    }

    fun summativeAverage(): Double {
        val parts = buildList {
            if (summativeScore > 0.0) add(summativeScore.coerceIn(0.0, 100.0))
            if (tp1Score > 0.0) add(tp1Score.coerceIn(0.0, 100.0))
            if (tp2Score > 0.0) add(tp2Score.coerceIn(0.0, 100.0))
        }
        return if (parts.isEmpty()) summativeScore.coerceIn(0.0, 100.0) else parts.average()
    }

    fun examAverage(): Double {
        val parts = buildList {
            if (stsScore > 0.0) add(stsScore.coerceIn(0.0, 100.0))
            if (sasScore > 0.0) add(sasScore.coerceIn(0.0, 100.0))
        }
        return if (parts.isEmpty()) summativeAverage() else parts.average()
    }

    fun rawWeightedScore(weights: GradebookWeights = GradebookWeights()): Double {
        val raw = if (!hasExtendedColumns()) {
            formativeScore.coerceIn(0.0, 100.0) * 0.30 +
                summativeScore.coerceIn(0.0, 100.0) * 0.40 +
                projectScore.coerceIn(0.0, 100.0) * 0.30
        } else {
            formativeAverage() * weights.normalizedFormative() +
                summativeAverage() * weights.normalizedSummative() +
                examAverage() * weights.normalizedExam() +
                projectScore.coerceIn(0.0, 100.0) * weights.normalizedProject()
        }
        val rounded = (raw * 10.0).roundToInt() / 10.0
        return rounded.coerceIn(0.0, 100.0)
    }

    fun baseEffectiveScore(weights: GradebookWeights = GradebookWeights()): Double {
        val raw = rawWeightedScore(weights)
        return if (remedialDone && remedialScore > raw) {
            remedialScore.coerceIn(0.0, 100.0)
        } else {
            raw
        }
    }

    /**
     * Effective final score shown everywhere:
     * returns adjusted/curved score if applied, otherwise raw/remedial score.
     */
    fun finalScore(weights: GradebookWeights = GradebookWeights()): Double =
        (adjustedFinalScore ?: baseEffectiveScore(weights)).coerceIn(0.0, 100.0)

    fun isPassed(kktpThreshold: Double, weights: GradebookWeights = GradebookWeights()): Boolean =
        finalScore(weights) >= kktpThreshold

    fun kktpLevel(kktpThreshold: Double, weights: GradebookWeights = GradebookWeights()): KktpLevel {
        val score = finalScore(weights)
        return when {
            score >= (kktpThreshold + 15.0).coerceAtMost(92.0) -> KktpLevel.MAHIR
            score >= kktpThreshold -> KktpLevel.CAKAP
            score >= (kktpThreshold - 15.0).coerceAtLeast(50.0) -> KktpLevel.LAYAK
            else -> KktpLevel.BELUM_BERKEMBANG
        }
    }
}

data class CurvePreviewRow(
    val entryId: String,
    val studentName: String,
    val beforeScore: Double,
    val afterScore: Double,
    val bonusDetail: String
) {
    val delta: Double get() = ((afterScore - beforeScore) * 10.0).roundToInt() / 10.0
}

object ScoreCurveEngine {
    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0

    fun preview(
        entries: List<GradebookEntry>,
        kktpThreshold: Double,
        weights: GradebookWeights,
        config: ScoreCurveConfig,
        attendancePercentByStudent: Map<String, Double> = emptyMap(),
        habitsPercentByStudent: Map<String, Double> = emptyMap()
    ): List<CurvePreviewRow> {
        if (entries.isEmpty()) return emptyList()
        val bases = entries.map { it.baseEffectiveScore(weights) }
        val minBase = bases.minOrNull() ?: 0.0
        val maxBase = bases.maxOrNull() ?: 100.0
        val range = (maxBase - minBase).coerceAtLeast(1.0)

        return entries.mapIndexed { idx, e ->
            val base = bases[idx]
            val key = e.studentName.trim().lowercase(Locale.ROOT)
            val (afterRaw, detail) = when (config.method) {
                ScoreCurveMethod.NONE -> base to "Murni"
                ScoreCurveMethod.KKTP_REMEDIAL -> {
                    if (e.remedialDone && base < kktpThreshold) {
                        kktpThreshold to "Remedial tuntas → KKTP"
                    } else if (base < kktpThreshold) {
                        base to "Belum remedial"
                    } else {
                        base to "Sudah tuntas"
                    }
                }
                ScoreCurveMethod.LINEAR_MIN_MAX -> {
                    val tMin = config.targetMin.coerceIn(0.0, 99.0)
                    val tMax = config.targetMax.coerceIn(tMin + 1.0, 100.0)
                    val mapped = if (maxBase == minBase) {
                        base.coerceAtLeast(tMin)
                    } else {
                        tMin + ((base - minBase) / range) * (tMax - tMin)
                    }
                    mapped.coerceIn(0.0, 100.0) to "Skala ${round1(tMin)}–${round1(tMax)}"
                }
                ScoreCurveMethod.ADD_FIXED_CAP -> {
                    val cap = config.capMax.coerceIn(0.0, 100.0)
                    val boosted = (base + config.fixedAdd).coerceAtMost(cap).coerceAtLeast(base)
                    boosted to "+${round1(config.fixedAdd)} (plafon ${round1(cap)})"
                }
                ScoreCurveMethod.PARTICIPATION_BONUS -> {
                    val attPct = (attendancePercentByStudent[key] ?: 0.0).coerceIn(0.0, 100.0)
                    val habPct = (habitsPercentByStudent[key] ?: 0.0).coerceIn(0.0, 100.0)
                    val attBonus = (attPct / 100.0) * config.attendanceBonusMax
                    val habBonus = (habPct / 100.0) * config.habitsBonusMax
                    val total = (base + attBonus + habBonus).coerceIn(0.0, config.capMax.coerceIn(0.0, 100.0))
                    total to "Hadir +${round1(attBonus)}, 7K +${round1(habBonus)}"
                }
                ScoreCurveMethod.SQUARE_ROOT -> {
                    val curved = (sqrt(base.coerceIn(0.0, 100.0)) * 10.0)
                        .coerceAtMost(config.capMax.coerceIn(0.0, 100.0))
                        .coerceAtLeast(base)
                    curved to "10 × √nilai"
                }
            }
            CurvePreviewRow(
                entryId = e.id,
                studentName = e.studentName,
                beforeScore = round1(base),
                afterScore = round1(afterRaw.coerceIn(0.0, 100.0)),
                bonusDetail = detail
            )
        }
    }

    fun apply(
        entries: List<GradebookEntry>,
        rows: List<CurvePreviewRow>,
        config: ScoreCurveConfig
    ): List<GradebookEntry> {
        val byId = rows.associateBy { it.entryId }
        return entries.map { e ->
            val row = byId[e.id] ?: return@map e
            if (config.method == ScoreCurveMethod.NONE) {
                e.copy(adjustedFinalScore = null, adjustmentNote = "")
            } else {
                e.copy(
                    adjustedFinalScore = row.afterScore,
                    adjustmentNote = "${config.method.shortLabel}: ${row.beforeScore} → ${row.afterScore}"
                )
            }
        }
    }

    fun histogramBuckets(scores: List<Double>): List<Pair<String, Int>> {
        val labels = listOf("<60", "60-69", "70-79", "80-89", "90-100")
        val counts = IntArray(5)
        scores.forEach { s ->
            when {
                s < 60.0 -> counts[0]++
                s < 70.0 -> counts[1]++
                s < 80.0 -> counts[2]++
                s < 90.0 -> counts[3]++
                else -> counts[4]++
            }
        }
        return labels.mapIndexed { idx, lbl -> lbl to counts[idx] }
    }
}

object GradebookReportBuilder {
    fun buildMarkdown(
        subject: String,
        className: String,
        kktpThreshold: Double,
        entries: List<GradebookEntry>,
        weights: GradebookWeights = GradebookWeights()
    ): String = buildString {
        appendLine("# REKAP NILAI & KETERCAPAIAN KKTP")
        appendLine("Pembelajaran Mendalam (Deep Learning) — Permendikdasmen No. 10 & 13 Tahun 2025")
        appendLine()
        appendLine("- **Mata Pelajaran**: ${subject.ifBlank { "-" }}")
        appendLine("- **Kelas**: ${className.ifBlank { "-" }}")
        appendLine("- **Batas Ketuntasan (KKTP)**: ${formatNum(kktpThreshold)}")
        appendLine("- **Bobot Nilai**: ${weights.summaryLabel()}")
        val avg = if (entries.isEmpty()) 0.0 else entries.map { it.finalScore(weights) }.average()
        val passedCount = entries.count { it.isPassed(kktpThreshold, weights) }
        val passPct = if (entries.isEmpty()) 0 else (passedCount * 100) / entries.size
        appendLine("- **Rata-rata Kelas**: ${formatNum(avg)}")
        appendLine("- **Ketuntasan**: $passedCount / ${entries.size} siswa ($passPct%)")
        appendLine()
        appendLine("## Daftar Nilai Peserta Didik")
        if (entries.isEmpty()) {
            appendLine("- Belum ada nilai siswa yang dimasukkan.")
        } else {
            entries.forEachIndexed { idx, e ->
                val rawVal = formatNum(e.rawWeightedScore(weights))
                val finalVal = formatNum(e.finalScore(weights))
                val status = if (e.isPassed(kktpThreshold, weights)) "Tuntas (${e.kktpLevel(kktpThreshold, weights).label})" else "Perlu Bimbingan"
                val curveTag = e.adjustmentNote.takeIf { it.isNotBlank() }?.let { " | $it" } ?: ""
                val noteSuffix = e.note.trim().takeIf { it.isNotEmpty() }?.let { " | $it" } ?: ""
                appendLine(
                    "${idx + 1}. **${e.studentName}** — Asli: $rawVal • TP1:${formatNum(e.tp1Score)} • TP2:${formatNum(e.tp2Score)} • STS:${formatNum(e.stsScore)} • SAS:${formatNum(e.sasScore)} → **Akhir: $finalVal** — $status$curveTag$noteSuffix"
                )
            }
        }
    }

    fun buildCurveMinutesMarkdown(
        subject: String,
        className: String,
        kktpThreshold: Double,
        config: ScoreCurveConfig,
        rows: List<CurvePreviewRow>
    ): String = buildString {
        val beforeAvg = if (rows.isEmpty()) 0.0 else rows.map { it.beforeScore }.average()
        val afterAvg = if (rows.isEmpty()) 0.0 else rows.map { it.afterScore }.average()
        val beforePass = rows.count { it.beforeScore >= kktpThreshold }
        val afterPass = rows.count { it.afterScore >= kktpThreshold }
        appendLine("# BERITA ACARA PENYESUAIAN (KATROL) NILAI")
        appendLine("Transparansi Asesmen & Tindak Lanjut Evaluasi — Kurikulum Merdeka")
        appendLine()
        appendLine("- **Mata Pelajaran**: ${subject.ifBlank { "-" }}")
        appendLine("- **Kelas**: ${className.ifBlank { "-" }}")
        appendLine("- **Metode Penyesuaian**: ${config.method.label}")
        appendLine("- **Alasan Pedagogis**: ${config.reason.ifBlank { "-" }}")
        appendLine("- **Batas KKTP**: ${formatNum(kktpThreshold)}")
        appendLine("- **Rata-rata Kelas**: ${formatNum(beforeAvg)} → **${formatNum(afterAvg)}**")
        appendLine("- **Siswa Tuntas**: $beforePass / ${rows.size} → **$afterPass / ${rows.size}**")
        appendLine()
        appendLine("## Rincian Perbandingan Sebelum & Sesudah")
        rows.forEachIndexed { idx, r ->
            val sign = if (r.delta >= 0) "+" else ""
            appendLine(
                "${idx + 1}. **${r.studentName}** — Asli: ${formatNum(r.beforeScore)} → Akhir: **${formatNum(r.afterScore)}** (${sign}${formatNum(r.delta)}) | ${r.bonusDetail}"
            )
        }
        appendLine()
        appendLine("*Nilai asli peserta didik tetap tersimpan sebagai arsip resmi dan tidak dihapus.*")
    }

    fun formatNum(value: Double): String = String.format(Locale.US, "%.1f", value)
}
