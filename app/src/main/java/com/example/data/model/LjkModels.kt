package com.example.data.model

import java.util.Locale
import kotlin.math.roundToInt

enum class LjkMatrixLabelMode(val leftLabel: String, val rightLabel: String, val title: String) {
    BR_STR("B/R", "S/TR", "B/R – S/TR (Sesuai Foto ASAS)"),
    BENAR_SALAH("B", "S", "Benar – Salah"),
    YA_TIDAK("Y", "T", "Ya – Tidak")
}

enum class LjkScoringMode(val label: String) {
    PARTIAL("Parsial (Proporsional)"),
    ALL_OR_NOTHING("Harus Benar Semua")
}

data class LjkTemplate(
    val id: String = "tpl_asas_standard",
    val name: String = "LJK ASAS/SAS Standar (Model Foto)",
    val examTitle: String = "ASESMEN SUMATIF AKHIR SEMESTER GANJIL",
    val academicYear: String = "2026/2027",
    val subject: String = "IPA",
    val className: String = "Kelas 7A",
    val targetColumn: GradeColumnKey = GradeColumnKey.SAS,
    val pgCount: Int = 30,
    val pgOptionsCount: Int = 4, // 4 = A..D, 5 = A..E
    val pgWeightPoints: Double = 30.0,
    val complexCount: Int = 5,
    val complexOptionsCount: Int = 4, // 1..4
    val complexWeightPoints: Double = 20.0,
    val complexScoringMode: LjkScoringMode = LjkScoringMode.PARTIAL,
    val matrixCount: Int = 5,
    val matrixSubItems: Int = 4,
    val matrixLabelMode: LjkMatrixLabelMode = LjkMatrixLabelMode.BR_STR,
    val matrixWeightPoints: Double = 20.0,
    val matrixScoringMode: LjkScoringMode = LjkScoringMode.PARTIAL,
    val essayCount: Int = 5,
    val essayWeightPoints: Double = 30.0,
    val subjectChoices: List<String> = LjkPresets.defaultSubjects,
    val headerNotes: String = "Isilah hanya dengan Pensil 2B. Hitamkan bulatan penuh."
) {
    fun optionLetters(): List<String> = listOf("A", "B", "C", "D", "E").take(pgOptionsCount.coerceIn(3, 5))

    fun totalMaxPoints(): Double {
        var total = 0.0
        if (pgCount > 0) total += pgWeightPoints.coerceAtLeast(0.0)
        if (complexCount > 0) total += complexWeightPoints.coerceAtLeast(0.0)
        if (matrixCount > 0 && matrixSubItems > 0) total += matrixWeightPoints.coerceAtLeast(0.0)
        if (essayCount > 0) total += essayWeightPoints.coerceAtLeast(0.0)
        return if (total <= 0.0) 100.0 else total
    }

    fun summaryBadge(): String = buildString {
        if (pgCount > 0) append("PG $pgCount (${optionLetters().first()}-${optionLetters().last()})")
        if (complexCount > 0) append(" • Kplx $complexCount")
        if (matrixCount > 0) append(" • ${matrixLabelMode.leftLabel}/${matrixLabelMode.rightLabel} $matrixCount×$matrixSubItems")
        if (essayCount > 0) append(" • Uraian $essayCount")
    }
}

/**
 * Answer key for one LJK exam session.
 * - pg: questionNo (1..N) -> "A".."E"
 * - complex: questionNo (1..N) -> sorted set of numbers e.g. setOf(1, 3)
 * - matrix: questionNo (1..N) -> subIndex (1..M) -> "L" (left: B/R, B, Y) or "R" (right: S/TR, S, T)
 * - essayMaxPerQuestion: questionNo (1..N) -> max points per essay question
 */
data class LjkAnswerKey(
    val pg: Map<Int, String> = emptyMap(),
    val complex: Map<Int, Set<Int>> = emptyMap(),
    val matrix: Map<Int, Map<Int, String>> = emptyMap(),
    val essayMaxPerQuestion: Map<Int, Double> = emptyMap()
) {
    fun configuredKeyCount(template: LjkTemplate): Int {
        val pgSet = (1..template.pgCount).count { !pg[it].isNullOrBlank() }
        val cSet = (1..template.complexCount).count { !complex[it].isNullOrEmpty() }
        val mSet = (1..template.matrixCount).count { q ->
            val row = matrix[q].orEmpty()
            (1..template.matrixSubItems).any { !row[it].isNullOrBlank() }
        }
        return pgSet + cSet + mSet
    }
}

data class LjkStudentCorrection(
    val id: String,
    val studentName: String,
    val nisn: String = "",
    val className: String = "Kelas 7A",
    val participantNumber: String = "",
    val detectedSubject: String = "",
    val pgAnswers: Map<Int, String> = emptyMap(), // "A".."E", "" blank, "DOUBLE" ambiguous
    val complexAnswers: Map<Int, Set<Int>> = emptyMap(),
    val matrixAnswers: Map<Int, Map<Int, String>> = emptyMap(), // "L" / "R" / "DOUBLE"
    val essayScores: Map<Int, Double> = emptyMap(),
    val flaggedQuestions: List<String> = emptyList(),
    val scanSourceLabel: String = "Manual",
    val verifiedByTeacher: Boolean = false,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class LjkScoreBreakdown(
    val pgCorrect: Int,
    val pgTotal: Int,
    val pgPoints: Double,
    val complexPoints: Double,
    val matrixPoints: Double,
    val essayPoints: Double,
    val rawPoints: Double,
    val maxPoints: Double,
    val finalScore100: Double
)

data class LjkExamSession(
    val id: String,
    val template: LjkTemplate,
    val answerKey: LjkAnswerKey = LjkAnswerKey(),
    val corrections: List<LjkStudentCorrection> = emptyList(),
    val enrichmentThreshold: Double = 90.0,
    val remedialOverrides: Map<String, RemedialOverride> = emptyMap(),
    val enrichmentOverrides: Map<String, EnrichmentOverride> = emptyMap(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastSyncedAtMillis: Long? = null
)

data class LjkSnapshot(
    val sessions: List<LjkExamSession> = listOf(LjkPresets.defaultSession()),
    val activeSessionId: String = "ljk_sess_asas_default"
) {
    fun activeSession(): LjkExamSession =
        sessions.firstOrNull { it.id == activeSessionId }
            ?: sessions.firstOrNull()
            ?: LjkPresets.defaultSession()
}

data class LjkItemAnalysisRow(
    val label: String,
    val correctCount: Int,
    val totalStudents: Int,
    val correctPct: Int
)

object LjkPresets {
    val defaultSubjects: List<String> = listOf(
        "BAHASA INDONESIA",
        "PAIBP",
        "MATEMATIKA",
        "SENI BUDAYA",
        "IPA",
        "PEND. PANCASILA",
        "IPS",
        "BAHASA JAWA",
        "BAHASA INGGRIS",
        "INFORMATIKA",
        "PJOK",
        "PRAKARYA"
    )

    fun standardAsasTemplate(
        subject: String = "IPA",
        className: String = "Kelas 7A"
    ): LjkTemplate = LjkTemplate(
        id = "tpl_asas_standard",
        name = "LJK ASAS/SAS Standar (Model Foto)",
        examTitle = "ASESMEN SUMATIF AKHIR SEMESTER GANJIL",
        academicYear = "2026/2027",
        subject = subject,
        className = className,
        targetColumn = GradeColumnKey.SAS,
        pgCount = 30,
        pgOptionsCount = 4,
        pgWeightPoints = 30.0,
        complexCount = 5,
        complexOptionsCount = 4,
        complexWeightPoints = 20.0,
        complexScoringMode = LjkScoringMode.PARTIAL,
        matrixCount = 5,
        matrixSubItems = 4,
        matrixLabelMode = LjkMatrixLabelMode.BR_STR,
        matrixWeightPoints = 20.0,
        matrixScoringMode = LjkScoringMode.PARTIAL,
        essayCount = 5,
        essayWeightPoints = 30.0,
        subjectChoices = defaultSubjects
    )

    fun pg40Template(
        subject: String = "Matematika",
        className: String = "Kelas 7A"
    ): LjkTemplate = LjkTemplate(
        id = "tpl_pg_40",
        name = "LJK PG Standar 40 Soal (A–D)",
        examTitle = "PENILAIAN HARIAN / STS",
        academicYear = "2026/2027",
        subject = subject,
        className = className,
        targetColumn = GradeColumnKey.STS,
        pgCount = 40,
        pgOptionsCount = 4,
        pgWeightPoints = 100.0,
        complexCount = 0,
        complexWeightPoints = 0.0,
        matrixCount = 0,
        matrixWeightPoints = 0.0,
        essayCount = 0,
        essayWeightPoints = 0.0
    )

    fun sma35EssayTemplate(
        subject: String = "Informatika",
        className: String = "Kelas 10A"
    ): LjkTemplate = LjkTemplate(
        id = "tpl_sma_35_5",
        name = "LJK SMA/SMK 35 PG (A–E) + 5 Uraian",
        examTitle = "SUMATIF AKHIR SEMESTER",
        academicYear = "2026/2027",
        subject = subject,
        className = className,
        targetColumn = GradeColumnKey.SAS,
        pgCount = 35,
        pgOptionsCount = 5,
        pgWeightPoints = 70.0,
        complexCount = 0,
        complexWeightPoints = 0.0,
        matrixCount = 0,
        matrixWeightPoints = 0.0,
        essayCount = 5,
        essayWeightPoints = 30.0
    )

    fun defaultSession(): LjkExamSession = LjkExamSession(
        id = "ljk_sess_asas_default",
        template = standardAsasTemplate(),
        answerKey = LjkAnswerKey(
            essayMaxPerQuestion = (1..5).associateWith { 6.0 }
        ),
        corrections = emptyList()
    )
}

object LjkScoringEngine {
    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0

    fun scoreStudent(
        template: LjkTemplate,
        key: LjkAnswerKey,
        correction: LjkStudentCorrection
    ): LjkScoreBreakdown {
        // I. PG
        var pgCorrect = 0
        if (template.pgCount > 0) {
            for (q in 1..template.pgCount) {
                val expected = key.pg[q]?.trim()?.uppercase(Locale.ROOT).orEmpty()
                val actual = correction.pgAnswers[q]?.trim()?.uppercase(Locale.ROOT).orEmpty()
                if (expected.isNotEmpty() && actual == expected) pgCorrect++
            }
        }
        val pgPoints = if (template.pgCount > 0) {
            (pgCorrect.toDouble() / template.pgCount) * template.pgWeightPoints
        } else 0.0

        // II. PG Kompleks / Pilihan 1..4
        var complexEarnedRatio = 0.0
        if (template.complexCount > 0) {
            for (q in 1..template.complexCount) {
                val expected = key.complex[q].orEmpty()
                val actual = correction.complexAnswers[q].orEmpty()
                if (expected.isEmpty()) continue
                complexEarnedRatio += when (template.complexScoringMode) {
                    LjkScoringMode.ALL_OR_NOTHING -> if (actual == expected) 1.0 else 0.0
                    LjkScoringMode.PARTIAL -> {
                        val right = actual.count { it in expected }
                        val wrong = actual.count { it !in expected }
                        ((right - wrong).toDouble() / expected.size).coerceIn(0.0, 1.0)
                    }
                }
            }
        }
        val complexPoints = if (template.complexCount > 0) {
            (complexEarnedRatio / template.complexCount) * template.complexWeightPoints
        } else 0.0

        // III. Matriks B/R vs S/TR
        var matrixEarnedRatio = 0.0
        if (template.matrixCount > 0 && template.matrixSubItems > 0) {
            for (q in 1..template.matrixCount) {
                val expRow = key.matrix[q].orEmpty()
                val actRow = correction.matrixAnswers[q].orEmpty()
                val validSubs = (1..template.matrixSubItems).filter { !expRow[it].isNullOrBlank() }
                if (validSubs.isEmpty()) continue
                val subHits = validSubs.count { sub ->
                    actRow[sub]?.uppercase(Locale.ROOT) == expRow[sub]?.uppercase(Locale.ROOT)
                }
                matrixEarnedRatio += when (template.matrixScoringMode) {
                    LjkScoringMode.ALL_OR_NOTHING -> if (subHits == validSubs.size) 1.0 else 0.0
                    LjkScoringMode.PARTIAL -> subHits.toDouble() / validSubs.size
                }
            }
        }
        val matrixPoints = if (template.matrixCount > 0 && template.matrixSubItems > 0) {
            (matrixEarnedRatio / template.matrixCount) * template.matrixWeightPoints
        } else 0.0

        // IV. Uraian
        val essayPoints = if (template.essayCount > 0) {
            val defaultMax = if (template.essayCount > 0) template.essayWeightPoints / template.essayCount else 0.0
            val rawEssayMaxTotal = (1..template.essayCount).sumOf { q ->
                key.essayMaxPerQuestion[q]?.takeIf { it > 0.0 } ?: defaultMax
            }.coerceAtLeast(1.0)
            val earnedEssay = (1..template.essayCount).sumOf { q ->
                val cap = key.essayMaxPerQuestion[q]?.takeIf { it > 0.0 } ?: defaultMax
                (correction.essayScores[q] ?: 0.0).coerceIn(0.0, cap)
            }
            (earnedEssay / rawEssayMaxTotal) * template.essayWeightPoints
        } else 0.0

        val rawPoints = pgPoints + complexPoints + matrixPoints + essayPoints
        val maxPoints = template.totalMaxPoints()
        val final100 = ((rawPoints / maxPoints) * 100.0).coerceIn(0.0, 100.0)

        return LjkScoreBreakdown(
            pgCorrect = pgCorrect,
            pgTotal = template.pgCount,
            pgPoints = round1(pgPoints),
            complexPoints = round1(complexPoints),
            matrixPoints = round1(matrixPoints),
            essayPoints = round1(essayPoints),
            rawPoints = round1(rawPoints),
            maxPoints = round1(maxPoints),
            finalScore100 = round1(final100)
        )
    }

    fun analyzePgItems(
        template: LjkTemplate,
        key: LjkAnswerKey,
        corrections: List<LjkStudentCorrection>
    ): List<LjkItemAnalysisRow> {
        if (corrections.isEmpty() || template.pgCount <= 0) return emptyList()
        return (1..template.pgCount).mapNotNull { q ->
            val expected = key.pg[q]?.trim()?.uppercase(Locale.ROOT).orEmpty()
            if (expected.isEmpty()) return@mapNotNull null
            val hits = corrections.count {
                it.pgAnswers[q]?.trim()?.uppercase(Locale.ROOT) == expected
            }
            val pct = (hits * 100) / corrections.size
            LjkItemAnalysisRow(
                label = "PG #$q ($expected)",
                correctCount = hits,
                totalStudents = corrections.size,
                correctPct = pct
            )
        }
    }

    fun matchStudentFromRoster(
        detectedName: String,
        detectedNumber: String,
        classStudents: List<RosterStudent>
    ): RosterStudent? {
        if (classStudents.isEmpty()) return null
        val cleanNum = detectedNumber.replace(Regex("[^0-9]"), "")
        if (cleanNum.length >= 4) {
            classStudents.firstOrNull {
                val nisn = it.nisn.replace(Regex("[^0-9]"), "")
                nisn.isNotEmpty() && (nisn.endsWith(cleanNum) || cleanNum.endsWith(nisn))
            }?.let { return it }
        }
        val cleanName = detectedName.trim().lowercase(Locale.ROOT)
        if (cleanName.length < 3) return null
        classStudents.firstOrNull { it.name.trim().lowercase(Locale.ROOT) == cleanName }?.let { return it }
        val tokens = cleanName.split(Regex("\\s+")).filter { it.length >= 3 }.toSet()
        if (tokens.isEmpty()) return null
        return classStudents
            .map { s ->
                val sTokens = s.name.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.length >= 3 }.toSet()
                val overlap = tokens.intersect(sTokens).size
                val containsBonus = if (s.name.lowercase(Locale.ROOT).contains(cleanName) || cleanName.contains(s.name.lowercase(Locale.ROOT))) 2 else 0
                s to (overlap + containsBonus)
            }
            .filter { it.second >= 1 }
            .maxByOrNull { it.second }
            ?.first
    }

    fun parseQuickPgKeyString(raw: String, template: LjkTemplate): Map<Int, String> {
        val allowed = template.optionLetters().toSet()
        val result = mutableMapOf<Int, String>()
        // Support formats like "1.A 2.B" or "ABCDCBA..." or "A,B,C,D"
        val numberedMatches = Regex("""(\d+)\s*[.):=\-]\s*([A-Ea-e])""").findAll(raw).toList()
        if (numberedMatches.isNotEmpty()) {
            numberedMatches.forEach { m ->
                val q = m.groupValues[1].toIntOrNull() ?: return@forEach
                val ch = m.groupValues[2].uppercase(Locale.ROOT)
                if (q in 1..template.pgCount && ch in allowed) result[q] = ch
            }
            return result
        }
        val lettersOnly = raw.uppercase(Locale.ROOT).filter { it.toString() in allowed }
        lettersOnly.forEachIndexed { idx, ch ->
            val q = idx + 1
            if (q <= template.pgCount) result[q] = ch.toString()
        }
        return result
    }

    fun importKeyFromCbtSession(cbt: CbtSession, template: LjkTemplate): LjkAnswerKey {
        val pgMap = mutableMapOf<Int, String>()
        val cxMap = mutableMapOf<Int, Set<Int>>()
        val mxMap = mutableMapOf<Int, Map<Int, String>>()
        val essayMax = mutableMapOf<Int, Double>()

        var pgIdx = 1
        var cxIdx = 1
        var mxIdx = 1
        var esIdx = 1

        cbt.questions.forEach { q ->
            when (q.type) {
                CbtQuestionType.PG -> {
                    if (pgIdx <= template.pgCount) {
                        val letter = q.correctKey.trim().uppercase(Locale.ROOT).take(1)
                        if (letter in template.optionLetters()) pgMap[pgIdx] = letter
                    }
                    pgIdx++
                }
                CbtQuestionType.PG_KOMPLEKS -> {
                    if (cxIdx <= template.complexCount) {
                        val nums = q.correctKey.split(",", ";")
                            .mapNotNull { token ->
                                val clean = token.trim().uppercase(Locale.ROOT)
                                clean.toIntOrNull() ?: when (clean) {
                                    "A" -> 1; "B" -> 2; "C" -> 3; "D" -> 4; "E" -> 5; "F" -> 6; else -> null
                                }
                            }
                            .filter { it in 1..template.complexOptionsCount }
                            .toSet()
                        if (nums.isNotEmpty()) cxMap[cxIdx] = nums
                    }
                    cxIdx++
                }
                CbtQuestionType.BENAR_SALAH -> {
                    if (mxIdx <= template.matrixCount) {
                        val k = q.correctKey.trim().uppercase(Locale.ROOT)
                        val side = if (k.startsWith("B") || k.startsWith("Y")) "L" else "R"
                        mxMap[mxIdx] = mapOf(1 to side)
                    }
                    mxIdx++
                }
                CbtQuestionType.URAIAN -> {
                    if (esIdx <= template.essayCount) {
                        essayMax[esIdx] = q.points.coerceAtLeast(1.0)
                    }
                    esIdx++
                }
                CbtQuestionType.ISIAN -> Unit
            }
        }
        return LjkAnswerKey(pg = pgMap, complex = cxMap, matrix = mxMap, essayMaxPerQuestion = essayMax)
    }
}

object LjkReportBuilder {
    fun buildCorrectionRecapMarkdown(
        session: LjkExamSession,
        kktpThreshold: Double = 75.0
    ): String = buildString {
        val t = session.template
        val rows = session.corrections.map { c ->
            c to LjkScoringEngine.scoreStudent(t, session.answerKey, c)
        }
        val avg = if (rows.isEmpty()) 0.0 else rows.map { it.second.finalScore100 }.average()
        val passed = rows.count { it.second.finalScore100 >= kktpThreshold }
        appendLine("# REKAP HASIL KOREKSI LJK")
        appendLine("${t.examTitle} — Tahun Pelajaran ${t.academicYear}")
        appendLine()
        appendLine("- **Template LJK**: ${t.name}")
        appendLine("- **Mata Pelajaran**: ${t.subject}")
        appendLine("- **Kelas**: ${t.className}")
        appendLine("- **Target Kolom Nilai**: ${t.targetColumn.label}")
        appendLine("- **Struktur Soal**: ${t.summaryBadge()}")
        appendLine("- **Jumlah Siswa Dikoreksi**: ${rows.size}")
        appendLine("- **Rata-rata Nilai**: ${GradebookReportBuilder.formatNum(avg)}")
        appendLine("- **Ketuntasan (≥ ${GradebookReportBuilder.formatNum(kktpThreshold)})**: $passed / ${rows.size} siswa")
        appendLine()
        appendLine("## Daftar Skor Peserta Didik")
        if (rows.isEmpty()) {
            appendLine("- Belum ada lembar jawaban siswa yang dikoreksi.")
        } else {
            rows.sortedBy { it.first.studentName.lowercase(Locale.ROOT) }.forEachIndexed { idx, (c, b) ->
                val flagTxt = if (c.flaggedQuestions.isNotEmpty()) " [Cek: ${c.flaggedQuestions.take(3).joinToString(",")}]" else ""
                appendLine(
                    "${idx + 1}. **${c.studentName}** (${c.nisn.ifBlank { c.participantNumber.ifBlank { "-" } }}) — " +
                        "PG:${b.pgCorrect}/${b.pgTotal} • Kplx:${GradebookReportBuilder.formatNum(b.complexPoints)} • " +
                        "${t.matrixLabelMode.leftLabel}/${t.matrixLabelMode.rightLabel}:${GradebookReportBuilder.formatNum(b.matrixPoints)} • " +
                        "Uraian:${GradebookReportBuilder.formatNum(b.essayPoints)} → **Nilai: ${GradebookReportBuilder.formatNum(b.finalScore100)}**" +
                        " (${c.scanSourceLabel})$flagTxt"
                )
            }
        }
        val analysis = LjkScoringEngine.analyzePgItems(t, session.answerKey, session.corrections)
        if (analysis.isNotEmpty()) {
            appendLine()
            appendLine("## Analisis Butir Soal PG (Termudah → Tersulit)")
            analysis.sortedBy { it.correctPct }.take(10).forEach { a ->
                val tag = if (a.correctPct < 50) "Perlu Penguatan" else "Baik"
                appendLine("- **${a.label}**: ${a.correctCount}/${a.totalStudents} benar (**${a.correctPct}%**) — $tag")
            }
        }
    }
}
