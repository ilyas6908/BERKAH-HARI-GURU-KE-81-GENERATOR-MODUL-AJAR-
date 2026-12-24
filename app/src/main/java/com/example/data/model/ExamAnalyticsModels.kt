package com.example.data.model

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

enum class ItemDifficultyCategory(val label: String) {
    SUKAR("Sukar"),
    SEDANG("Sedang"),
    MUDAH("Mudah")
}

enum class ItemDiscriminationCategory(val label: String) {
    BAIK_SEKALI("Baik Sekali"),
    BAIK("Baik"),
    CUKUP("Cukup"),
    JELEK("Jelek / Revisi")
}

data class RemedialOverride(
    val weakTopicOrTp: String = "",
    val remedialMethod: String = "Bimbingan Individu & Latihan Ulang TP",
    val remedialScore: Double? = null
)

data class EnrichmentOverride(
    val enrichmentActivity: String = "Proyek Mini / Soal HOTS / Tutor Sebaya",
    val productResult: String = "",
    val teacherNote: String = ""
)

data class ExamItemStat(
    val itemCode: String, // e.g. "PG-1", "KPLX-1", "B/R-1a", "ESAI-1"
    val sectionLabel: String, // "PG", "PGK", "B/R-S/TR", "B/S", "Isian", "Uraian"
    val keyDisplay: String,
    val correctCount: Int,
    val wrongCount: Int,
    val totalStudents: Int,
    val difficultyP: Double, // P = B / JS (0.0 .. 1.0)
    val difficultyCategory: ItemDifficultyCategory,
    val discriminationD: Double, // D = BA/JA - BB/JB (-1.0 .. 1.0)
    val discriminationCategory: ItemDiscriminationCategory,
    val recommendation: String,
    val isManualOrEssay: Boolean = false,
    val optionCounts: Map<String, Int> = emptyMap()
) {
    val correctPct: Int get() = if (totalStudents <= 0) 0 else ((correctCount * 100.0) / totalStudents).roundToInt()

    fun distractorSummaryText(): String {
        if (optionCounts.isEmpty() || totalStudents <= 0) return ""
        return optionCounts.entries
            .sortedBy { it.key }
            .joinToString(" • ") { (opt, cnt) ->
                val pct = ((cnt * 100.0) / totalStudents).roundToInt()
                val tag = if (opt.equals(keyDisplay, ignoreCase = true)) "$opt*" else opt
                "$tag:$cnt ($pct%)"
            }
    }

    fun nonFunctioningDistractors(): List<String> {
        if (isManualOrEssay || totalStudents < 5 || optionCounts.isEmpty()) return emptyList()
        return optionCounts.entries
            .filter { (opt, cnt) -> !opt.equals(keyDisplay, ignoreCase = true) && opt != "-" && cnt == 0 }
            .map { it.key }
            .sorted()
    }
}

data class ScoreDistributionBucket(
    val label: String,
    val minScore: Double,
    val maxScore: Double,
    val count: Int,
    val isBelowKktp: Boolean,
    val isEnrichment: Boolean
)

data class ExamStudentMatrixRow(
    val studentName: String,
    val nisn: String,
    val className: String,
    val answersByCode: Map<String, String>,
    val correctByCode: Map<String, Boolean>,
    val correctCount: Int,
    val wrongCount: Int,
    val finalScore: Double,
    val statusKktp: String, // "TUNTAS" / "BELUM TUNTAS"
    val followUp: String // "PENGAYAAN" / "TUNTAS" / "REMEDIAL"
)

data class RemedialPlanEntry(
    val studentKey: String,
    val studentName: String,
    val nisn: String,
    val initialScore: Double,
    val weakTopicOrTp: String,
    val remedialMethod: String,
    val remedialScore: Double?,
    val kktpThreshold: Double
) {
    val finalScore: Double get() = remedialScore?.let { max(initialScore, it.coerceIn(0.0, 100.0)) } ?: initialScore
    val statusLabel: String
        get() = when {
            remedialScore == null -> "Menunggu Remedial"
            finalScore >= kktpThreshold -> "Tuntas Remedial"
            else -> "Perlu Lanjutan"
        }
}

data class EnrichmentPlanEntry(
    val studentKey: String,
    val studentName: String,
    val nisn: String,
    val examScore: Double,
    val enrichmentActivity: String,
    val productResult: String,
    val teacherNote: String
)

data class ExamAnalyticsReport(
    val sourceLabel: String, // "LJK" or "CBT"
    val examTitle: String,
    val subject: String,
    val className: String,
    val academicYear: String,
    val examDate: String,
    val kktpThreshold: Double,
    val enrichmentThreshold: Double,
    val itemStats: List<ExamItemStat>,
    val studentRows: List<ExamStudentMatrixRow>,
    val remedialList: List<RemedialPlanEntry>,
    val enrichmentList: List<EnrichmentPlanEntry>
) {
    val totalStudents: Int get() = studentRows.size
    val averageScore: Double get() = if (studentRows.isEmpty()) 0.0 else ((studentRows.map { it.finalScore }.average() * 10.0).roundToInt() / 10.0)
    val highestScore: Double get() = studentRows.maxOfOrNull { it.finalScore } ?: 0.0
    val lowestScore: Double get() = studentRows.minOfOrNull { it.finalScore } ?: 0.0
    val tuntasCount: Int get() = studentRows.count { it.finalScore >= kktpThreshold }
    val remedialCount: Int get() = studentRows.count { it.finalScore < kktpThreshold }
    val pengayaanCount: Int get() = studentRows.count { it.finalScore >= enrichmentThreshold }
    val classicalMasteryPct: Double
        get() = if (studentRows.isEmpty()) 0.0 else ((tuntasCount * 1000.0) / studentRows.size).roundToInt() / 10.0

    fun finalScoresByStudent(): Map<String, Pair<String, Double>> {
        val remMap = remedialList.associateBy { it.studentKey }
        return studentRows.associate { sr ->
            val key = sr.studentName.trim().lowercase(Locale.ROOT)
            val bestScore = remMap[key]?.finalScore ?: sr.finalScore
            sr.studentName to (sr.nisn to bestScore)
        }
    }

    val postRemedialAverage: Double
        get() {
            val scores = finalScoresByStudent().values.map { it.second }
            return if (scores.isEmpty()) 0.0 else ((scores.average() * 10.0).roundToInt() / 10.0)
        }

    val postRemedialTuntasCount: Int
        get() = finalScoresByStudent().values.count { it.second >= kktpThreshold }

    val postRemedialMasteryPct: Double
        get() = if (studentRows.isEmpty()) 0.0 else ((postRemedialTuntasCount * 1000.0) / studentRows.size).roundToInt() / 10.0

    val scoreDistribution: List<ScoreDistributionBucket>
        get() {
            val ranges = listOf(
                Triple("0–49", 0.0, 49.99),
                Triple("50–59", 50.0, 59.99),
                Triple("60–69", 60.0, 69.99),
                Triple("70–79", 70.0, 79.99),
                Triple("80–89", 80.0, 89.99),
                Triple("90–100", 90.0, 100.0)
            )
            return ranges.map { (lbl, mn, mx) ->
                ScoreDistributionBucket(
                    label = lbl,
                    minScore = mn,
                    maxScore = mx,
                    count = studentRows.count { it.finalScore in mn..mx },
                    isBelowKktp = mx < kktpThreshold,
                    isEnrichment = mn >= enrichmentThreshold
                )
            }
        }
}

object ExamAnalyticsEngine {
    val defaultRemedialMethods: List<String> = listOf(
        "Bimbingan Individu & Latihan Ulang TP",
        "Pembelajaran Ulang Kelompok Kecil",
        "Tutor Sebaya Terbimbing",
        "Penugasan Khusus Terstruktur"
    )

    val defaultEnrichmentActivities: List<String> = listOf(
        "Proyek Mini / Soal HOTS / Tutor Sebaya",
        "Pemecahan Masalah Kontekstual (HOTS)",
        "Pembuatan Produk / Poster / Infografis",
        "Pendampingan Tutor Sebaya"
    )

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    private fun difficultyCat(p: Double): ItemDifficultyCategory = when {
        p > 0.70 -> ItemDifficultyCategory.MUDAH
        p >= 0.30 -> ItemDifficultyCategory.SEDANG
        else -> ItemDifficultyCategory.SUKAR
    }

    private fun discriminationCat(d: Double): ItemDiscriminationCategory = when {
        d >= 0.40 -> ItemDiscriminationCategory.BAIK_SEKALI
        d >= 0.30 -> ItemDiscriminationCategory.BAIK
        d >= 0.20 -> ItemDiscriminationCategory.CUKUP
        else -> ItemDiscriminationCategory.JELEK
    }

    private fun recommendItem(
        p: Double,
        d: Double,
        totalStudents: Int,
        isEssay: Boolean
    ): String {
        if (isEssay) return "Skor Manual (Rubrik)"
        if (totalStudents == 0) return "Belum ada data"
        return when {
            p > 0.80 -> "Revisi (Terlalu Mudah)"
            p < 0.25 -> "Revisi (Terlalu Sukar)"
            totalStudents >= 4 && d < 0.20 -> "Revisi (Daya Pembeda)"
            else -> "Dipakai (Layak)"
        }
    }

    private fun computeDiscrimination(
        sortedRows: List<ExamStudentMatrixRow>,
        itemCode: String
    ): Double {
        val n = sortedRows.size
        if (n < 4) return 0.0
        val groupSize = max(1, ceil(n * 0.27).toInt()).coerceAtMost(n / 2)
        val upper = sortedRows.take(groupSize)
        val lower = sortedRows.takeLast(groupSize)
        val ba = upper.count { it.correctByCode[itemCode] == true }.toDouble()
        val bb = lower.count { it.correctByCode[itemCode] == true }.toDouble()
        return round2((ba / groupSize) - (bb / groupSize))
    }

    fun fromLjkSession(
        session: LjkExamSession,
        kktpThreshold: Double,
        enrichmentThreshold: Double = 90.0,
        examDate: String = "Sesuai Jadwal"
    ): ExamAnalyticsReport {
        val t = session.template
        val k = session.answerKey
        val itemDefs = mutableListOf<Triple<String, String, String>>() // code, section, keyDisplay

        for (q in 1..t.pgCount) {
            itemDefs.add(Triple("PG-$q", "PG", k.pg[q].orEmpty().ifBlank { "-" }))
        }
        for (q in 1..t.complexCount) {
            val kd = k.complex[q]?.sorted()?.joinToString(",").orEmpty().ifBlank { "-" }
            itemDefs.add(Triple("PGK-$q", "PGK", kd))
        }
        for (q in 1..t.matrixCount) {
            val row = k.matrix[q].orEmpty()
            for (s in 1..t.matrixSubItems) {
                val lbl = when (row[s]?.uppercase(Locale.ROOT)) {
                    "L" -> t.matrixLabelMode.leftLabel
                    "R" -> t.matrixLabelMode.rightLabel
                    else -> "-"
                }
                itemDefs.add(Triple("M-${q}${'a' + (s - 1)}", "${t.matrixLabelMode.leftLabel}/${t.matrixLabelMode.rightLabel}", lbl))
            }
        }
        for (q in 1..t.essayCount) {
            val maxP = k.essayMaxPerQuestion[q] ?: if (t.essayCount > 0) t.essayWeightPoints / t.essayCount else 0.0
            itemDefs.add(Triple("U-$q", "Uraian", "Maks ${GradebookReportBuilder.formatNum(maxP)}"))
        }

        val rawRows = session.corrections.map { c ->
            val bd = LjkScoringEngine.scoreStudent(t, k, c)
            val ansMap = mutableMapOf<String, String>()
            val okMap = mutableMapOf<String, Boolean>()
            var okTotal = 0
            var badTotal = 0

            for (q in 1..t.pgCount) {
                val code = "PG-$q"
                val ans = c.pgAnswers[q].orEmpty().uppercase(Locale.ROOT)
                val exp = k.pg[q].orEmpty().uppercase(Locale.ROOT)
                ansMap[code] = ans.ifBlank { "-" }
                val isOk = exp.isNotBlank() && ans == exp
                okMap[code] = isOk
                if (exp.isNotBlank()) { if (isOk) okTotal++ else badTotal++ }
            }
            for (q in 1..t.complexCount) {
                val code = "PGK-$q"
                val ans = c.complexAnswers[q].orEmpty()
                val exp = k.complex[q].orEmpty()
                ansMap[code] = if (ans.isEmpty()) "-" else ans.sorted().joinToString(",")
                val isOk = exp.isNotEmpty() && ans == exp
                okMap[code] = isOk
                if (exp.isNotEmpty()) { if (isOk) okTotal++ else badTotal++ }
            }
            for (q in 1..t.matrixCount) {
                val aRow = c.matrixAnswers[q].orEmpty()
                val eRow = k.matrix[q].orEmpty()
                for (s in 1..t.matrixSubItems) {
                    val code = "M-${q}${'a' + (s - 1)}"
                    val av = aRow[s].orEmpty().uppercase(Locale.ROOT)
                    val ev = eRow[s].orEmpty().uppercase(Locale.ROOT)
                    ansMap[code] = when (av) {
                        "L" -> t.matrixLabelMode.leftLabel
                        "R" -> t.matrixLabelMode.rightLabel
                        "" -> "-"
                        else -> av
                    }
                    val isOk = ev.isNotBlank() && av == ev
                    okMap[code] = isOk
                    if (ev.isNotBlank()) { if (isOk) okTotal++ else badTotal++ }
                }
            }
            for (q in 1..t.essayCount) {
                val code = "U-$q"
                val sc = c.essayScores[q] ?: 0.0
                val maxP = k.essayMaxPerQuestion[q] ?: (t.essayWeightPoints / t.essayCount.coerceAtLeast(1))
                ansMap[code] = GradebookReportBuilder.formatNum(sc)
                okMap[code] = maxP > 0.0 && sc >= (maxP * (kktpThreshold / 100.0))
            }

            val final = bd.finalScore100
            ExamStudentMatrixRow(
                studentName = c.studentName,
                nisn = c.nisn.ifBlank { c.participantNumber },
                className = c.className.ifBlank { t.className },
                answersByCode = ansMap,
                correctByCode = okMap,
                correctCount = okTotal,
                wrongCount = badTotal,
                finalScore = final,
                statusKktp = if (final >= kktpThreshold) "TUNTAS" else "BELUM TUNTAS",
                followUp = when {
                    final >= enrichmentThreshold -> "PENGAYAAN"
                    final >= kktpThreshold -> "TUNTAS"
                    else -> "REMEDIAL"
                }
            )
        }

        return buildReport(
            sourceLabel = "LJK",
            examTitle = t.examTitle,
            subject = t.subject,
            className = t.className,
            academicYear = t.academicYear,
            examDate = examDate,
            kktpThreshold = kktpThreshold,
            enrichmentThreshold = enrichmentThreshold,
            itemDefs = itemDefs,
            studentRows = rawRows,
            remedialOverrides = session.remedialOverrides,
            enrichmentOverrides = session.enrichmentOverrides
        )
    }

    fun fromCbtSession(
        session: CbtSession,
        submissions: List<CbtSubmission>,
        kktpThreshold: Double,
        enrichmentThreshold: Double = 90.0,
        academicYear: String = "2026/2027",
        examDate: String = "Sesuai Jadwal"
    ): ExamAnalyticsReport {
        val itemDefs = session.questions.mapIndexed { idx, q ->
            Triple("${q.type.shortLabel}-${idx + 1}", q.type.shortLabel, q.correctKey.ifBlank { "Rubrik" })
        }
        val rows = submissions.map { sub ->
            val ansMap = mutableMapOf<String, String>()
            val okMap = mutableMapOf<String, Boolean>()
            var okTotal = 0
            var badTotal = 0
            session.questions.forEachIndexed { idx, q ->
                val code = "${q.type.shortLabel}-${idx + 1}"
                val raw = sub.answers[q.id].orEmpty().trim()
                ansMap[code] = raw.ifBlank { "-" }.take(10)
                val isOk = if (q.type == CbtQuestionType.URAIAN) {
                    sub.manualEssayBonus > 0.0
                } else {
                    CbtAnalyticsEngine.scoreQuestion(q, raw) > 0.0
                }
                okMap[code] = isOk
                if (q.type != CbtQuestionType.URAIAN) { if (isOk) okTotal++ else badTotal++ }
            }
            val final = CbtAnalyticsEngine.finalScore100(session, sub)
            ExamStudentMatrixRow(
                studentName = sub.studentName,
                nisn = sub.nisn,
                className = sub.className.ifBlank { session.className },
                answersByCode = ansMap,
                correctByCode = okMap,
                correctCount = okTotal,
                wrongCount = badTotal,
                finalScore = final,
                statusKktp = if (final >= kktpThreshold) "TUNTAS" else "BELUM TUNTAS",
                followUp = when {
                    final >= enrichmentThreshold -> "PENGAYAAN"
                    final >= kktpThreshold -> "TUNTAS"
                    else -> "REMEDIAL"
                }
            )
        }
        return buildReport(
            sourceLabel = "CBT",
            examTitle = session.title,
            subject = session.subject,
            className = session.className,
            academicYear = academicYear,
            examDate = examDate,
            kktpThreshold = kktpThreshold,
            enrichmentThreshold = enrichmentThreshold,
            itemDefs = itemDefs,
            studentRows = rows,
            remedialOverrides = emptyMap(),
            enrichmentOverrides = emptyMap()
        )
    }

    private fun buildReport(
        sourceLabel: String,
        examTitle: String,
        subject: String,
        className: String,
        academicYear: String,
        examDate: String,
        kktpThreshold: Double,
        enrichmentThreshold: Double,
        itemDefs: List<Triple<String, String, String>>,
        studentRows: List<ExamStudentMatrixRow>,
        remedialOverrides: Map<String, RemedialOverride>,
        enrichmentOverrides: Map<String, EnrichmentOverride>
    ): ExamAnalyticsReport {
        val sortedByScoreDesc = studentRows.sortedByDescending { it.finalScore }
        val total = studentRows.size
        val stats = itemDefs.map { (code, section, keyDisp) ->
            val isEssay = section.equals("Uraian", true)
            val hits = studentRows.count { it.correctByCode[code] == true }
            val wrong = (total - hits).coerceAtLeast(0)
            val p = if (total == 0) 0.0 else round2(hits.toDouble() / total)
            val d = if (isEssay) 0.0 else computeDiscrimination(sortedByScoreDesc, code)
            val optCounts = if (!isEssay && total > 0 && (section == "PG" || section == "B/S" || section.contains("/"))) {
                val counts = mutableMapOf<String, Int>()
                if (section == "PG") {
                    val maxOpt = if (keyDisp.equals("E", true) || studentRows.any { it.answersByCode[code].equals("E", true) }) 'E' else 'D'
                    for (ch in 'A'..maxOpt) counts[ch.toString()] = 0
                }
                studentRows.forEach { sr ->
                    val ans = sr.answersByCode[code].orEmpty().trim().uppercase(Locale.ROOT)
                    if (ans.isNotBlank() && ans != "-") {
                        counts[ans] = (counts[ans] ?: 0) + 1
                    }
                }
                counts
            } else {
                emptyMap()
            }
            ExamItemStat(
                itemCode = code,
                sectionLabel = section,
                keyDisplay = keyDisp,
                correctCount = hits,
                wrongCount = wrong,
                totalStudents = total,
                difficultyP = p,
                difficultyCategory = difficultyCat(p),
                discriminationD = d,
                discriminationCategory = discriminationCat(d),
                recommendation = recommendItem(p, d, total, isEssay),
                isManualOrEssay = isEssay,
                optionCounts = optCounts
            )
        }

        val sortedByName = studentRows.sortedBy { it.studentName.lowercase(Locale.ROOT) }
        val remedial = sortedByName.filter { it.finalScore < kktpThreshold }.map { r ->
            val key = r.studentName.trim().lowercase(Locale.ROOT)
            val ov = remedialOverrides[key]
            val autoWeak = stats.filter { !it.isManualOrEssay && r.correctByCode[it.itemCode] == false }
                .take(4).joinToString(", ") { it.itemCode }
            RemedialPlanEntry(
                studentKey = key,
                studentName = r.studentName,
                nisn = r.nisn,
                initialScore = r.finalScore,
                weakTopicOrTp = ov?.weakTopicOrTp?.ifBlank { autoWeak } ?: autoWeak,
                remedialMethod = ov?.remedialMethod?.ifBlank { defaultRemedialMethods.first() } ?: defaultRemedialMethods.first(),
                remedialScore = ov?.remedialScore,
                kktpThreshold = kktpThreshold
            )
        }

        val enrichment = sortedByName.filter { it.finalScore >= enrichmentThreshold }.map { r ->
            val key = r.studentName.trim().lowercase(Locale.ROOT)
            val ov = enrichmentOverrides[key]
            EnrichmentPlanEntry(
                studentKey = key,
                studentName = r.studentName,
                nisn = r.nisn,
                examScore = r.finalScore,
                enrichmentActivity = ov?.enrichmentActivity?.ifBlank { defaultEnrichmentActivities.first() } ?: defaultEnrichmentActivities.first(),
                productResult = ov?.productResult.orEmpty(),
                teacherNote = ov?.teacherNote.orEmpty()
            )
        }

        return ExamAnalyticsReport(
            sourceLabel = sourceLabel,
            examTitle = examTitle,
            subject = subject,
            className = className,
            academicYear = academicYear,
            examDate = examDate,
            kktpThreshold = kktpThreshold,
            enrichmentThreshold = enrichmentThreshold,
            itemStats = stats,
            studentRows = sortedByName,
            remedialList = remedial,
            enrichmentList = enrichment
        )
    }

    fun buildWithOverrides(
        base: ExamAnalyticsReport,
        kktpThreshold: Double,
        enrichmentThreshold: Double,
        remedialOverrides: Map<String, RemedialOverride>,
        enrichmentOverrides: Map<String, EnrichmentOverride>
    ): ExamAnalyticsReport {
        val defs = base.itemStats.map { Triple(it.itemCode, it.sectionLabel, it.keyDisplay) }
        val updatedRows = base.studentRows.map { r ->
            r.copy(
                statusKktp = if (r.finalScore >= kktpThreshold) "TUNTAS" else "BELUM TUNTAS",
                followUp = when {
                    r.finalScore >= enrichmentThreshold -> "PENGAYAAN"
                    r.finalScore >= kktpThreshold -> "TUNTAS"
                    else -> "REMEDIAL"
                }
            )
        }
        return buildReport(
            sourceLabel = base.sourceLabel,
            examTitle = base.examTitle,
            subject = base.subject,
            className = base.className,
            academicYear = base.academicYear,
            examDate = base.examDate,
            kktpThreshold = kktpThreshold,
            enrichmentThreshold = enrichmentThreshold,
            itemDefs = defs,
            studentRows = updatedRows,
            remedialOverrides = remedialOverrides,
            enrichmentOverrides = enrichmentOverrides
        )
    }
}

object ExamAnalyticsReportBuilder {
    fun buildFullMarkdown(report: ExamAnalyticsReport): String = buildString {
        appendLine("# ANALISIS HASIL UJIAN, BUTIR SOAL, REMEDIAL & PENGAYAAN")
        appendLine("Kurikulum Merdeka — Pendekatan Pembelajaran Mendalam (Kemendikdasmen)")
        appendLine()
        appendLine("## 1. Identitas & Ringkasan Hasil Kelas")
        appendLine("- **Sumber Data**: ${report.sourceLabel} • **Jenis Asesmen**: ${report.examTitle}")
        appendLine("- **Mata Pelajaran**: ${report.subject} • **Kelas**: ${report.className}")
        appendLine("- **Tahun Pelajaran**: ${report.academicYear} • **Tanggal**: ${report.examDate}")
        appendLine("- **KKTP**: ${GradebookReportBuilder.formatNum(report.kktpThreshold)} • **Batas Pengayaan**: ≥ ${GradebookReportBuilder.formatNum(report.enrichmentThreshold)}")
        appendLine("- **Jumlah Peserta**: ${report.totalStudents} • **Jumlah Butir Soal**: ${report.itemStats.size}")
        appendLine("- **Rata-rata**: ${GradebookReportBuilder.formatNum(report.averageScore)} • **Tertinggi**: ${GradebookReportBuilder.formatNum(report.highestScore)} • **Terendah**: ${GradebookReportBuilder.formatNum(report.lowestScore)}")
        appendLine("- **Tuntas**: ${report.tuntasCount} • **Remedial**: ${report.remedialCount} • **Pengayaan**: ${report.pengayaanCount} • **Ketuntasan Klasikal**: ${GradebookReportBuilder.formatNum(report.classicalMasteryPct)}%")
        if (report.remedialList.any { it.remedialScore != null }) {
            appendLine("- **Pasca Remedial**: Rata-rata ${GradebookReportBuilder.formatNum(report.postRemedialAverage)} • Tuntas ${report.postRemedialTuntasCount}/${report.totalStudents} (${GradebookReportBuilder.formatNum(report.postRemedialMasteryPct)}%)")
        }
        appendLine()
        appendLine("## 1b. Distribusi Sebaran Nilai Kelas")
        appendLine(report.scoreDistribution.joinToString(" | ") { "${it.label}: ${it.count} siswa" })
        appendLine()
        appendLine("## 2. Analisis Butir Soal (Standar Kemendikdasmen)")
        if (report.itemStats.isEmpty()) {
            appendLine("- Belum ada butir soal untuk dianalisis.")
        } else {
            report.itemStats.forEach { st ->
                val distTxt = st.distractorSummaryText().let { if (it.isNotBlank()) " • Pengecoh: $it" else "" }
                val dead = st.nonFunctioningDistractors().let {
                    if (it.isNotEmpty()) " [Pengecoh 0%: ${it.joinToString(",")}]" else ""
                }
                appendLine(
                    "- **${st.itemCode}** [${st.sectionLabel}, K:${st.keyDisplay}] — Benar: ${st.correctCount}/${st.totalStudents} (${st.correctPct}%) • " +
                        "P=${String.format(Locale.US, "%.2f", st.difficultyP)} (${st.difficultyCategory.label}) • " +
                        "D=${String.format(Locale.US, "%.2f", st.discriminationD)} (${st.discriminationCategory.label}) → **${st.recommendation}**$distTxt$dead"
                )
            }
        }
        appendLine()
        appendLine("## 3. Program & Daftar Pelaksanaan Remedial")
        if (report.remedialList.isEmpty()) {
            appendLine("- Seluruh peserta didik telah mencapai KKTP. Tidak ada peserta remedial.")
        } else {
            report.remedialList.forEachIndexed { idx, r ->
                val remTxt = r.remedialScore?.let { GradebookReportBuilder.formatNum(it) } ?: "-"
                appendLine(
                    "${idx + 1}. **${r.studentName}** — Awal: ${GradebookReportBuilder.formatNum(r.initialScore)} • Remedial: $remTxt • Akhir: **${GradebookReportBuilder.formatNum(r.finalScore)}** • " +
                        "TP/Soal Belum Dikuasai: ${r.weakTopicOrTp.ifBlank { "-" }} • Bentuk: ${r.remedialMethod} (${r.statusLabel})"
                )
            }
            appendLine("*Catatan: Nilai Akhir mengambil nilai terbaik MAX(Nilai Awal, Nilai Remedial).*")
        }
        appendLine()
        appendLine("## 4. Program & Daftar Pelaksanaan Pengayaan")
        if (report.enrichmentList.isEmpty()) {
            appendLine("- Belum ada peserta didik yang mencapai batas pengayaan (≥ ${GradebookReportBuilder.formatNum(report.enrichmentThreshold)}).")
        } else {
            report.enrichmentList.forEachIndexed { idx, e ->
                appendLine(
                    "${idx + 1}. **${e.studentName}** — Nilai: **${GradebookReportBuilder.formatNum(e.examScore)}** • Kegiatan: ${e.enrichmentActivity} • " +
                        "Produk: ${e.productResult.ifBlank { "-" }} ${if (e.teacherNote.isNotBlank()) "• Catatan: ${e.teacherNote}" else ""}"
                )
            }
        }
    }
}
