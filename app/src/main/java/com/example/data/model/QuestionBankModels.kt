package com.example.data.model

enum class QuestionType(val label: String, val shortLabel: String) {
    PG("Pilihan Ganda", "PG"),
    PG_KOMPLEKS("Pilihan Ganda Kompleks", "PG Kompleks"),
    MENJODOHKAN("Menjodohkan", "Menjodohkan"),
    URAIAN("Uraian / Esai HOTS", "Uraian");

    companion object {
        fun fromRaw(raw: String): QuestionType = when (raw.trim().uppercase()) {
            "PG_KOMPLEKS", "PILIHAN GANDA KOMPLEKS" -> PG_KOMPLEKS
            "MENJODOHKAN" -> MENJODOHKAN
            "URAIAN", "ESAI" -> URAIAN
            else -> PG
        }
    }
}

data class QuestionItem(
    val number: Int,
    val type: QuestionType,
    val cognitiveLevel: String,
    val indicator: String,
    val stimulus: String,
    val questionText: String,
    val options: List<String>,
    val answerKey: String,
    val scoringRubric: String,
    val maxPoints: Int
)

data class QuestionBankPackage(
    val title: String,
    val subject: String,
    val grade: String,
    val phase: String,
    val topic: String,
    val difficultyLabel: String,
    val items: List<QuestionItem>
) {
    fun buildKisiKisiMarkdown(): String = buildString {
        appendLine("## Kisi-Kisi Asesmen — $title")
        appendLine("| No | Jenis | Level Kognitif | Indikator Pencapaian | Skor Maks |")
        appendLine("| --- | --- | --- | --- | --- |")
        items.forEach { q ->
            appendLine("| ${q.number} | ${q.type.shortLabel} | ${q.cognitiveLevel} | ${q.indicator.replace("|", "/")} | ${q.maxPoints} |")
        }
    }

    fun buildKartuSoalMarkdown(): String = buildString {
        appendLine("## Kartu Soal & Telaah Butir")
        items.forEach { q ->
            appendLine("### Kartu Soal No. ${q.number} (${q.type.label} • ${q.cognitiveLevel})")
            appendLine("- **Indikator Soal:** ${q.indicator}")
            if (q.stimulus.isNotBlank()) appendLine("- **Stimulus:** ${q.stimulus}")
            appendLine("- **Rumusan Soal:** ${q.questionText}")
            if (q.options.isNotEmpty()) {
                q.options.forEach { opt -> appendLine("  - $opt") }
            }
            appendLine("- **Kunci Jawaban:** ${q.answerKey}")
            appendLine("- **Pedoman Penskoran (${q.maxPoints} poin):** ${q.scoringRubric}")
            appendLine()
        }
    }

    fun buildNaskahSoalMarkdown(): String = buildString {
        appendLine("## Naskah Soal Peserta Didik — $title")
        appendLine("**Mapel:** $subject | **Kelas/Fase:** $grade ($phase) | **Topik:** $topic")
        appendLine()
        items.forEach { q ->
            appendLine("### ${q.number}. (${q.type.shortLabel})")
            if (q.stimulus.isNotBlank()) appendLine("> ${q.stimulus}")
            appendLine(q.questionText)
            q.options.forEach { opt -> appendLine("- $opt") }
            appendLine()
        }
    }

    fun buildKunciMarkdown(): String = buildString {
        appendLine("## Kunci Jawaban & Rubrik Penskoran")
        appendLine("| No | Jenis | Kunci / Jawaban Ideal | Skor | Rubrik |")
        appendLine("| --- | --- | --- | --- | --- |")
        items.forEach { q ->
            appendLine("| ${q.number} | ${q.type.shortLabel} | ${q.answerKey.replace("|", "/")} | ${q.maxPoints} | ${q.scoringRubric.replace("|", "/")} |")
        }
        appendLine()
        appendLine("**Total Skor Maksimal:** ${items.sumOf { it.maxPoints }} poin")
    }

    fun buildFullMarkdown(): String = buildString {
        appendLine("# $title")
        appendLine("Selaras Permendikdasmen No. 10 & 13/2025 • BSKAP No. 046/H/KR/2025 • Taksonomi SOLO / HOTS")
        appendLine()
        appendLine(buildKisiKisiMarkdown())
        appendLine()
        appendLine(buildNaskahSoalMarkdown())
        appendLine()
        appendLine(buildKartuSoalMarkdown())
        appendLine()
        appendLine(buildKunciMarkdown())
    }

    /**
     * Generates Quizizz / Google Form compatible CSV with formula-injection neutralization.
     */
    fun buildQuizizzCsv(): String = buildString {
        appendLine("Question Text,Question Type,Option 1,Option 2,Option 3,Option 4,Option 5,Correct Answer,Time in seconds")
        items.forEach { q ->
            val qType = when (q.type) {
                QuestionType.PG -> "Multiple Choice"
                QuestionType.PG_KOMPLEKS -> "Checkbox"
                QuestionType.MENJODOHKAN -> "Open-Ended"
                QuestionType.URAIAN -> "Open-Ended"
            }
            val promptText = if (q.stimulus.isNotBlank()) "${q.stimulus} — ${q.questionText}" else q.questionText
            val opts = (0..4).map { i -> csvCell(q.options.getOrElse(i) { "" }) }
            val cols = listOf(
                csvCell(promptText),
                csvCell(qType),
                opts[0], opts[1], opts[2], opts[3], opts[4],
                csvCell(q.answerKey),
                "60"
            )
            appendLine(cols.joinToString(","))
        }
    }

    private fun csvCell(raw: String): String {
        val cleaned = raw.replace("\r", " ").replace("\n", " ").trim()
        val safe = if (cleaned.isNotEmpty() && cleaned[0] in charArrayOf('=', '+', '-', '@', '\t')) {
            "'$cleaned"
        } else cleaned
        val escaped = safe.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
