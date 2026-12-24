package com.example.ui.components

import android.content.Context
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.LjkAnswerKey
import com.example.data.model.LjkScoringEngine
import com.example.data.model.LjkStudentCorrection
import com.example.data.model.LjkTemplate
import com.example.data.model.TeacherProfile

/**
 * Generates an individual mini PDF report for one student's LJK result,
 * showing student answer vs answer key comparison and KKTP status for parents/students.
 */
object LjkIndividualPdfExporter {

    fun printIndividualReport(
        context: Context,
        template: LjkTemplate,
        answerKey: LjkAnswerKey,
        correction: LjkStudentCorrection,
        kktpThreshold: Double,
        enrichmentThreshold: Double,
        profile: TeacherProfile
    ) {
        val bd = LjkScoringEngine.scoreStudent(template, answerKey, correction)
        val status = when {
            bd.finalScore100 >= enrichmentThreshold -> "TUNTAS — PENGAYAAN"
            bd.finalScore100 >= kktpThreshold -> "TUNTAS"
            else -> "BELUM TUNTAS — REMEDIAL"
        }

        val md = buildString {
            appendLine("# HASIL KOREKSI LJK INDIVIDUAL")
            appendLine("${template.examTitle} — Tahun Pelajaran ${template.academicYear}")
            appendLine()
            appendLine("- **Nama Peserta Didik**: ${correction.studentName}")
            appendLine("- **NISN / No. Peserta**: ${correction.nisn.ifBlank { correction.participantNumber.ifBlank { "-" } }}")
            appendLine("- **Kelas**: ${correction.className.ifBlank { template.className }}")
            appendLine("- **Mata Pelajaran**: ${template.subject}")
            appendLine("- **Nilai Akhir**: **${GradebookReportBuilder.formatNum(bd.finalScore100)} / 100** ($status)")
            appendLine("- **Rincian Poin**: PG ${bd.pgCorrect}/${bd.pgTotal} (${GradebookReportBuilder.formatNum(bd.pgPoints)}) • Kplx ${GradebookReportBuilder.formatNum(bd.complexPoints)} • ${template.matrixLabelMode.leftLabel}/${template.matrixLabelMode.rightLabel} ${GradebookReportBuilder.formatNum(bd.matrixPoints)} • Uraian ${GradebookReportBuilder.formatNum(bd.essayPoints)}")
            if (correction.note.isNotBlank()) appendLine("- **Catatan Guru**: ${correction.note}")
            appendLine()
            if (template.pgCount > 0) {
                appendLine("## Perbandingan Jawaban I. Pilihan Ganda")
                (1..template.pgCount).chunked(5).forEach { chunk ->
                    val line = chunk.joinToString("  |  ") { q ->
                        val ans = correction.pgAnswers[q].orEmpty().ifBlank { "-" }
                        val key = answerKey.pg[q].orEmpty().ifBlank { "-" }
                        val mark = if (key != "-" && ans.equals(key, true)) "✓" else if (key == "-") "•" else "✗"
                        "#$q: $ans/$key $mark"
                    }
                    appendLine("- $line")
                }
            }
            if (template.complexCount > 0) {
                appendLine()
                appendLine("## Perbandingan II. PG Kompleks")
                (1..template.complexCount).forEach { q ->
                    val ans = correction.complexAnswers[q]?.sorted()?.joinToString(",").orEmpty().ifBlank { "-" }
                    val key = answerKey.complex[q]?.sorted()?.joinToString(",").orEmpty().ifBlank { "-" }
                    appendLine("- No.$q: Jawaban **$ans** | Kunci **$key**")
                }
            }
            if (template.matrixCount > 0) {
                appendLine()
                appendLine("## Perbandingan III. Matriks ${template.matrixLabelMode.leftLabel} / ${template.matrixLabelMode.rightLabel}")
                (1..template.matrixCount).forEach { q ->
                    val aRow = correction.matrixAnswers[q].orEmpty()
                    val kRow = answerKey.matrix[q].orEmpty()
                    val detail = (1..template.matrixSubItems).joinToString(", ") { s ->
                        val av = when (aRow[s]) { "L" -> template.matrixLabelMode.leftLabel; "R" -> template.matrixLabelMode.rightLabel; else -> "-" }
                        val kv = when (kRow[s]) { "L" -> template.matrixLabelMode.leftLabel; "R" -> template.matrixLabelMode.rightLabel; else -> "-" }
                        "${'a' + (s - 1)}:$av/$kv"
                    }
                    appendLine("- No.$q: $detail")
                }
            }
            if (template.essayCount > 0) {
                appendLine()
                appendLine("## Skor IV. Uraian")
                (1..template.essayCount).forEach { q ->
                    val maxP = answerKey.essayMaxPerQuestion[q] ?: (template.essayWeightPoints / template.essayCount)
                    val got = correction.essayScores[q] ?: 0.0
                    appendLine("- No.$q: **${GradebookReportBuilder.formatNum(got)} / ${GradebookReportBuilder.formatNum(maxP)}**")
                }
            }
            appendLine()
            appendLine("*Mengetahui Orang Tua / Wali: ________________________*")
        }

        DocumentExporter.printMarkdownDocumentPdf(
            context = context,
            title = "Hasil LJK - ${correction.studentName}",
            docTypeLabel = "Hasil Koreksi LJK Individual",
            metadataRows = listOf(
                "Siswa" to correction.studentName,
                "Kelas" to correction.className.ifBlank { template.className },
                "Mapel" to template.subject,
                "Nilai" to GradebookReportBuilder.formatNum(bd.finalScore100)
            ),
            markdown = md,
            profile = profile
        )
    }
}
