package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.model.EnrichmentPlanEntry
import com.example.data.model.ExamAnalyticsReport
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.RemedialPlanEntry
import com.example.data.model.TeacherProfile

/**
 * Builds warm, polite Indonesian parent WhatsApp messages for remedial
 * and enrichment follow-ups and opens WhatsApp or share sheet.
 */
object ExamFollowUpWhatsApp {

    fun buildRemedialMessage(
        report: ExamAnalyticsReport,
        entry: RemedialPlanEntry,
        profile: TeacherProfile
    ): String = buildString {
        appendLine("Assalamu'alaikum / Salam hormat Bapak/Ibu Orang Tua dari *${entry.studentName}* (${report.className}),")
        appendLine()
        appendLine("Kami menyampaikan laporan hasil *${report.examTitle}* mata pelajaran *${report.subject}*:")
        appendLine("• Nilai Awal: *${GradebookReportBuilder.formatNum(entry.initialScore)}* (KKTP: ${GradebookReportBuilder.formatNum(entry.kktpThreshold)})")
        if (entry.remedialScore != null) {
            appendLine("• Nilai Remedial: *${GradebookReportBuilder.formatNum(entry.remedialScore)}*")
            appendLine("• Nilai Akhir Terbaik (MAX): *${GradebookReportBuilder.formatNum(entry.finalScore)}* (${entry.statusLabel})")
        } else {
            appendLine("• Status: *Perlu Program Remedial*")
        }
        if (entry.weakTopicOrTp.isNotBlank()) {
            appendLine("• Materi/TP yang perlu penguatan: ${entry.weakTopicOrTp}")
        }
        appendLine("• Bentuk Tindak Lanjut: ${entry.remedialMethod}")
        appendLine()
        appendLine("Mohon dukungan Bapak/Ibu untuk mendampingi ananda belajar di rumah. Terima kasih atas kerja samanya 🙏")
        appendLine("Hormat kami,")
        appendLine("*${profile.teacherName.ifBlank { "Guru Mata Pelajaran" }}*")
        if (profile.schoolName.isNotBlank()) append(profile.schoolName)
    }

    fun buildEnrichmentMessage(
        report: ExamAnalyticsReport,
        entry: EnrichmentPlanEntry,
        profile: TeacherProfile
    ): String = buildString {
        appendLine("Assalamu'alaikum / Salam hormat Bapak/Ibu Orang Tua dari *${entry.studentName}* (${report.className}),")
        appendLine()
        appendLine("Selamat! Ananda meraih hasil sangat baik pada *${report.examTitle}* mata pelajaran *${report.subject}*:")
        appendLine("• Nilai Asesmen: *${GradebookReportBuilder.formatNum(entry.examScore)}* (Tuntas • Pengayaan 🌟)")
        appendLine("• Kegiatan Pengayaan: ${entry.enrichmentActivity}")
        if (entry.productResult.isNotBlank()) {
            appendLine("• Target / Produk: ${entry.productResult}")
        }
        if (entry.teacherNote.isNotBlank()) {
            appendLine("• Apresiasi Guru: ${entry.teacherNote}")
        }
        appendLine()
        appendLine("Terima kasih atas dukungan dan pendampingan belajar Bapak/Ibu di rumah.")
        appendLine("Hormat kami,")
        appendLine("*${profile.teacherName.ifBlank { "Guru Mata Pelajaran" }}*")
        if (profile.schoolName.isNotBlank()) append(profile.schoolName)
    }

    fun sendOrShare(context: Context, message: String, rawPhone: String = "") {
        val digits = rawPhone.filter { it.isDigit() }
        val normalized = when {
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("62") -> digits
            digits.length >= 9 -> "62$digits"
            else -> ""
        }
        if (normalized.isNotBlank()) {
            val encoded = Uri.encode(message)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalized?text=$encoded"))
            runCatching { context.startActivity(intent) }.onFailure {
                sharePlainText(context, message)
            }
        } else {
            sharePlainText(context, message)
        }
    }

    private fun sharePlainText(context: Context, message: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        runCatching {
            context.startActivity(Intent.createChooser(send, "Kirim Laporan via WhatsApp"))
        }.onFailure {
            Toast.makeText(context, "Tidak dapat membuka aplikasi pesan.", Toast.LENGTH_SHORT).show()
        }
    }
}
