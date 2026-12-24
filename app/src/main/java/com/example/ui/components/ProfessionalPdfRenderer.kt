package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import com.example.data.model.StructuredLessonPlan
import com.example.data.model.StructuredLkpd
import com.example.data.model.TeacherProfile
import com.example.data.profile.PdfHeaderTemplate

import com.example.ui.theme.ActiveBrandPalette

/**
 * Pure Android PdfDocument renderer producing clean, multi-page A4 educational PDFs
 * with official school letterhead (Kop Surat), structured metadata cards, rubric tables,
 * ruled student answer areas, and Principal/Teacher signature blocks.
 */
object ProfessionalPdfRenderer {

    private val TEAL_PRIMARY: Int get() = ActiveBrandPalette.primary
    private val TEAL_SURFACE: Int get() = ActiveBrandPalette.surface
    private val TEAL_BORDER: Int get() = ActiveBrandPalette.border
    private val AMBER_ACCENT = Color.rgb(180, 83, 9)
    private val AMBER_SURFACE = Color.rgb(254, 247, 232)
    private val INK_DARK = Color.rgb(22, 32, 31)
    private val INK_MUTED = Color.rgb(74, 91, 89)
    private val ROW_ALT = Color.rgb(246, 249, 248)
    private val RULE_GRAY = Color.rgb(208, 219, 216)

    internal interface PdfCanvasTarget {
        fun startPage(widthPts: Int, heightPts: Int, pageNumber: Int): Canvas
        fun finishCurrentPage()
    }

    private class PdfDocumentTarget(private val pdfDoc: PdfDocument) : PdfCanvasTarget {
        private var currentPage: PdfDocument.Page? = null

        override fun startPage(widthPts: Int, heightPts: Int, pageNumber: Int): Canvas {
            val page = pdfDoc.startPage(
                PdfDocument.PageInfo.Builder(widthPts, heightPts, pageNumber).create()
            )
            currentPage = page
            return page.canvas
        }

        override fun finishCurrentPage() {
            currentPage?.let { pdfDoc.finishPage(it) }
            currentPage = null
        }
    }

    fun renderLessonPlanPdf(
        plan: StructuredLessonPlan,
        profile: TeacherProfile,
        schoolLogo: Bitmap?,
        pageWidthPts: Int = 595,
        pageHeightPts: Int = 842,
        headerTemplate: PdfHeaderTemplate = PdfHeaderTemplate.FORMAL_DINAS,
        teacherSignature: Bitmap? = null,
        principalSignature: Bitmap? = null
    ): PdfDocument {
        val pdfDoc = PdfDocument()
        try {
            renderLessonPlanToTarget(
                target = PdfDocumentTarget(pdfDoc),
                plan = plan,
                profile = profile,
                schoolLogo = schoolLogo,
                pageWidthPts = pageWidthPts,
                pageHeightPts = pageHeightPts,
                headerTemplate = headerTemplate,
                teacherSignature = teacherSignature,
                principalSignature = principalSignature
            )
        } catch (e: Exception) {
            pdfDoc.close()
            throw e
        }
        return pdfDoc
    }

    internal fun renderLessonPlanToTarget(
        target: PdfCanvasTarget,
        plan: StructuredLessonPlan,
        profile: TeacherProfile,
        schoolLogo: Bitmap?,
        pageWidthPts: Int = 595,
        pageHeightPts: Int = 842,
        headerTemplate: PdfHeaderTemplate = PdfHeaderTemplate.FORMAL_DINAS,
        teacherSignature: Bitmap? = null,
        principalSignature: Bitmap? = null
    ) {
        val ctx = PageCursor(
            target = target,
            pageWidthPts = pageWidthPts,
            pageHeightPts = pageHeightPts,
            runningHeaderTitle = plan.title.ifBlank { "RPP+ ${plan.subject}" },
            schoolName = profile.schoolName
        )

        ctx.drawSchoolKop(
                categoryKicker = "MODUL AJAR / RPP+ PEMBELAJARAN MENDALAM",
                profile = profile,
                schoolLogo = schoolLogo,
                headerTemplate = headerTemplate
            )

            // Document Title & Template Banner
            ctx.drawTitleBlock(
                title = plan.title.ifBlank { "MODUL AJAR / RPP+ ${plan.subject}" },
                subtitle = "${plan.template.title}  •  ${plan.template.pedagogicalModel}"
            )

            // 2-Column Metadata Identity Grid
            ctx.drawMetadataGrid(
                rows = listOf(
                    "Mata Pelajaran" to plan.subject.ifBlank { "-" },
                    "Jenjang / Fase" to "${plan.educationLevel} • ${plan.phase}",
                    "Kelas / Semester" to plan.grade.ifBlank { "-" },
                    "Alokasi Waktu" to plan.duration.ifBlank { "-" },
                    "Topik Materi" to plan.topic.ifBlank { "-" },
                    "Tahun Ajaran" to profile.academicYear
                ),
                highlights = listOf(
                    "Prinsip Deep Learning" to plan.principles.joinToString(" • ").ifBlank { "-" },
                    "Dimensi Lulusan" to plan.dimensions.joinToString(" • ").ifBlank { "-" }
                )
            )

            // Section A: Objectives
            ctx.drawSectionHeading("A. KOMPONEN TUJUAN PEMBELAJARAN (OBJECTIVES)")
            ctx.drawCalloutBox(
                label = "Capaian Pembelajaran (CP)",
                body = plan.objectives.capaianPembelajaran.ifBlank { "-" },
                fillColor = TEAL_SURFACE,
                accentColor = TEAL_PRIMARY
            )
            ctx.drawSubHeading("Tujuan Pembelajaran (TP)")
            if (plan.objectives.tujuanPembelajaran.isEmpty()) {
                ctx.drawBodyText("-")
            } else {
                plan.objectives.tujuanPembelajaran.forEachIndexed { idx, tp ->
                    ctx.drawListItem("${idx + 1}.", tp)
                }
            }
            ctx.drawCalloutBox(
                label = "Pemahaman Bermakna (Meaningful Learning)",
                body = plan.objectives.pemahamanBermakna.ifBlank { "-" },
                fillColor = AMBER_SURFACE,
                accentColor = AMBER_ACCENT
            )
            ctx.drawSubHeading("Pertanyaan Pemantik (HOTS)")
            if (plan.objectives.pertanyaanPemantik.isEmpty()) {
                ctx.drawBodyText("-")
            } else {
                plan.objectives.pertanyaanPemantik.forEach { q ->
                    ctx.drawListItem("•", q)
                }
            }

            // Section B: Learning Activities
            ctx.drawSectionHeading("B. KOMPONEN KEGIATAN PEMBELAJARAN (ACTIVITIES)")
            plan.activities.forEachIndexed { idx, phase ->
                ctx.ensureSpace(72f)
                ctx.drawPhaseHeader(
                    title = "${idx + 1}. ${phase.phaseTitle}",
                    badge = "${phase.durationMinutes}  |  ${phase.deepLearningFocus}"
                )
                if (phase.teacherSteps.isNotEmpty()) {
                    ctx.drawInlineLabel("Langkah Fasilitasi Guru:")
                    phase.teacherSteps.forEach { step ->
                        ctx.drawListItem("•", step, extraIndent = 6f)
                    }
                }
                if (phase.studentActivities.isNotEmpty()) {
                    ctx.drawInlineLabel("Aktivitas Peserta Didik:")
                    phase.studentActivities.forEach { act ->
                        ctx.drawListItem("•", act, extraIndent = 6f)
                    }
                }
                ctx.advance(6f)
            }

            // Section C: Assessments & KKTP Table
            ctx.drawSectionHeading("C. KOMPONEN ASESMEN & RUBRIK KKTP (ASSESSMENTS)")
            ctx.drawListItem("1.", "**Asesmen Awal (Diagnostik):** ${plan.assessments.asesmenAwal.ifBlank { "-" }}")
            ctx.drawListItem("2.", "**Asesmen Proses (Formatif):** ${plan.assessments.asesmenFormatif.ifBlank { "-" }}")
            ctx.drawListItem("3.", "**Asesmen Akhir (Sumatif):** ${plan.assessments.asesmenSumatif.ifBlank { "-" }}")

            if (plan.assessments.rubrikKktp.isNotEmpty()) {
                ctx.advance(4f)
                ctx.drawSubHeading("Rubrik Kriteria Ketercapaian Tujuan Pembelajaran (KKTP)")
                val tableRows = mutableListOf(listOf("Tingkat Ketercapaian", "Deskripsi Kriteria"))
                plan.assessments.rubrikKktp.forEach { r ->
                    tableRows.add(listOf(r.level, r.criteria))
                }
                ctx.drawTable(tableRows, columnWeights = listOf(0.28f, 0.72f))
            }

            ctx.drawCalloutBox(
                label = "Pengayaan & Remedial",
                body = plan.assessments.pengayaanDanRemedial.ifBlank { "-" },
                fillColor = TEAL_SURFACE,
                accentColor = TEAL_PRIMARY
            )

            ctx.drawSignatureBlock(profile, teacherSignature, principalSignature)
            ctx.finishCurrentPage()
    }

    fun renderLkpdPdf(
        lkpd: StructuredLkpd,
        illustration: Bitmap?,
        profile: TeacherProfile,
        schoolLogo: Bitmap?,
        pageWidthPts: Int = 595,
        pageHeightPts: Int = 842,
        headerTemplate: PdfHeaderTemplate = PdfHeaderTemplate.FORMAL_DINAS,
        teacherSignature: Bitmap? = null,
        principalSignature: Bitmap? = null
    ): PdfDocument {
        val pdfDoc = PdfDocument()
        try {
            renderLkpdToTarget(
                target = PdfDocumentTarget(pdfDoc),
                lkpd = lkpd,
                illustration = illustration,
                profile = profile,
                schoolLogo = schoolLogo,
                pageWidthPts = pageWidthPts,
                pageHeightPts = pageHeightPts,
                headerTemplate = headerTemplate,
                teacherSignature = teacherSignature,
                principalSignature = principalSignature
            )
        } catch (e: Exception) {
            pdfDoc.close()
            throw e
        }
        return pdfDoc
    }

    internal fun renderLkpdToTarget(
        target: PdfCanvasTarget,
        lkpd: StructuredLkpd,
        illustration: Bitmap?,
        profile: TeacherProfile,
        schoolLogo: Bitmap?,
        pageWidthPts: Int = 595,
        pageHeightPts: Int = 842,
        headerTemplate: PdfHeaderTemplate = PdfHeaderTemplate.FORMAL_DINAS,
        teacherSignature: Bitmap? = null,
        principalSignature: Bitmap? = null
    ) {
        val ctx = PageCursor(
            target = target,
            pageWidthPts = pageWidthPts,
            pageHeightPts = pageHeightPts,
            runningHeaderTitle = lkpd.title.ifBlank { "LKPD ${lkpd.subject}" },
            schoolName = profile.schoolName
        )

        ctx.drawSchoolKop(
                categoryKicker = "LEMBAR KERJA PESERTA DIDIK (LKPD) — KURIKULUM MERDEKA",
                profile = profile,
                schoolLogo = schoolLogo,
                headerTemplate = headerTemplate
            )

            ctx.drawTitleBlock(
                title = lkpd.title.ifBlank { "LKPD ${lkpd.subject}: ${lkpd.topic}" },
                subtitle = "${lkpd.subtitle}  •  ${lkpd.educationLevel} (${lkpd.phase})  •  Alokasi: ${lkpd.duration}"
            )

            // Student Identity Worksheet Card
            ctx.drawStudentIdentityBox(
                subject = lkpd.subject,
                grade = lkpd.grade,
                duration = lkpd.duration
            )

            // Embedded Theme Illustration
            if (illustration != null) {
                ctx.drawIllustrationFrame(
                    bitmap = illustration,
                    caption = "Ilustrasi Tema: ${lkpd.visualCaption}"
                )
            }

            ctx.drawSectionHeading("A. TUJUAN PEMBELAJARAN")
            lkpd.learningObjectives.forEachIndexed { idx, tp ->
                ctx.drawListItem("${idx + 1}.", tp)
            }

            ctx.drawCalloutBox(
                label = "B. Petunjuk Belajar Berkesadaran (Mindful Guide)",
                body = lkpd.mindfulGuide.joinToString("\n") { "• $it" }.ifBlank { "-" },
                fillColor = AMBER_SURFACE,
                accentColor = AMBER_ACCENT
            )

            ctx.drawSectionHeading("C. MISI AKTIVITAS PEMBELAJARAN MENDALAM")
            lkpd.activities.forEach { block ->
                ctx.ensureSpace(88f)
                ctx.drawPhaseHeader(
                    title = block.stageTitle,
                    badge = block.deepLearningBadge
                )
                ctx.drawBodyText(block.instructions, indent = 4f)
                block.tasks.forEachIndexed { idx, task ->
                    ctx.drawListItem("${idx + 1}.", task, extraIndent = 6f)
                }
                ctx.drawRuledAnswerBox(hint = block.studentResponseHint)
            }

            if (lkpd.selfAssessmentChecklist.isNotEmpty()) {
                ctx.drawSectionHeading("D. CEKLIS PENILAIAN DIRI PESERTA DIDIK")
                lkpd.selfAssessmentChecklist.forEach { check ->
                    ctx.drawCheckboxItem(check)
                }
            }

            ctx.drawSignatureBlock(profile, teacherSignature, principalSignature)
            ctx.finishCurrentPage()
    }

    fun renderMarkdownDocumentPdf(
        title: String,
        docTypeLabel: String,
        metadataRows: List<Pair<String, String>>,
        markdown: String,
        profile: TeacherProfile,
        schoolLogo: Bitmap?,
        pageWidthPts: Int = 595,
        pageHeightPts: Int = 842,
        headerTemplate: PdfHeaderTemplate = PdfHeaderTemplate.FORMAL_DINAS,
        teacherSignature: Bitmap? = null,
        principalSignature: Bitmap? = null,
        qrVerificationPayload: String = "",
        qrVerificationLabel: String = ""
    ): PdfDocument {
        val pdfDoc = PdfDocument()
        try {
            renderMarkdownToTarget(
                target = PdfDocumentTarget(pdfDoc),
                title = title,
                docTypeLabel = docTypeLabel,
                metadataRows = metadataRows,
                markdown = markdown,
                profile = profile,
                schoolLogo = schoolLogo,
                pageWidthPts = pageWidthPts,
                pageHeightPts = pageHeightPts,
                headerTemplate = headerTemplate,
                teacherSignature = teacherSignature,
                principalSignature = principalSignature,
                qrVerificationPayload = qrVerificationPayload,
                qrVerificationLabel = qrVerificationLabel
            )
        } catch (e: Exception) {
            pdfDoc.close()
            throw e
        }
        return pdfDoc
    }

    internal fun renderMarkdownToTarget(
        target: PdfCanvasTarget,
        title: String,
        docTypeLabel: String,
        metadataRows: List<Pair<String, String>>,
        markdown: String,
        profile: TeacherProfile,
        schoolLogo: Bitmap?,
        pageWidthPts: Int = 595,
        pageHeightPts: Int = 842,
        headerTemplate: PdfHeaderTemplate = PdfHeaderTemplate.FORMAL_DINAS,
        teacherSignature: Bitmap? = null,
        principalSignature: Bitmap? = null,
        qrVerificationPayload: String = "",
        qrVerificationLabel: String = ""
    ) {
        val ctx = PageCursor(
            target = target,
            pageWidthPts = pageWidthPts,
            pageHeightPts = pageHeightPts,
            runningHeaderTitle = title.ifBlank { docTypeLabel },
            schoolName = profile.schoolName
        )

        ctx.drawSchoolKop(
                categoryKicker = "${docTypeLabel.uppercase()} — KURIKULUM MERDEKA & DEEP LEARNING",
                profile = profile,
                schoolLogo = schoolLogo,
                headerTemplate = headerTemplate
            )

            ctx.drawTitleBlock(
                title = title.ifBlank { docTypeLabel },
                subtitle = "Disusun oleh ${profile.teacherName} • ${profile.schoolName}"
            )

            if (metadataRows.isNotEmpty()) {
                ctx.drawMetadataGrid(rows = metadataRows, highlights = emptyList())
            }

            val lines = markdown.replace("\r\n", "\n").split("\n")
            var index = 0
            while (index < lines.size) {
                val raw = lines[index]
                val trimmed = raw.trim()

                when {
                    trimmed.isEmpty() -> {
                        ctx.advance(4f)
                        index++
                    }

                    trimmed == "---" || trimmed == "***" -> {
                        ctx.drawHorizontalRule()
                        index++
                    }

                    trimmed.startsWith("|") && index + 1 < lines.size && lines[index + 1].trim().startsWith("|") -> {
                        val tableBlock = mutableListOf<List<String>>()
                        var j = index
                        while (j < lines.size && lines[j].trim().startsWith("|")) {
                            val rowText = lines[j].trim()
                            val isSeparator = rowText.replace("|", "").replace("-", "").replace(":", "").isBlank()
                            if (!isSeparator) {
                                val cells = rowText.trim('|').split("|").map { it.trim() }
                                if (cells.isNotEmpty()) tableBlock.add(cells)
                            }
                            j++
                        }
                        if (tableBlock.isNotEmpty()) {
                            ctx.drawTable(tableBlock)
                        }
                        index = j
                    }

                    trimmed.startsWith("# ") -> {
                        val heading = trimmed.removePrefix("# ").trim()
                        if (!heading.equals(title.trim(), ignoreCase = true)) {
                            ctx.drawSectionHeading(heading)
                        }
                        index++
                    }

                    trimmed.startsWith("## ") -> {
                        ctx.drawSectionHeading(trimmed.removePrefix("## ").trim())
                        index++
                    }

                    trimmed.startsWith("### ") -> {
                        ctx.drawSubHeading(trimmed.removePrefix("### ").trim())
                        index++
                    }

                    trimmed.startsWith("> ") -> {
                        ctx.drawCalloutBox(
                            label = "Catatan",
                            body = trimmed.removePrefix("> ").trim(),
                            fillColor = AMBER_SURFACE,
                            accentColor = AMBER_ACCENT
                        )
                        index++
                    }

                    trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                        ctx.drawListItem("•", trimmed.drop(2).trim())
                        index++
                    }

                    trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                        val dotIdx = trimmed.indexOf('.')
                        val marker = trimmed.substring(0, dotIdx + 1)
                        val body = trimmed.substring(dotIdx + 1).trim()
                        ctx.drawListItem(marker, body)
                        index++
                    }

                    else -> {
                        ctx.drawBodyText(trimmed)
                        index++
                    }
                }
            }

            if (!markdown.contains("Lembar Pengesahan", ignoreCase = true)) {
                ctx.drawSignatureBlock(profile, teacherSignature, principalSignature)
            }
            if (qrVerificationPayload.isNotBlank()) {
                ctx.drawVerificationQrBlock(
                    payload = qrVerificationPayload,
                    label = qrVerificationLabel.ifBlank { "Kode Verifikasi Keaslian Dokumen" }
                )
            }
            ctx.finishCurrentPage()
    }

    private class PageCursor(
        private val target: PdfCanvasTarget,
        private val pageWidthPts: Int,
        private val pageHeightPts: Int,
        private val runningHeaderTitle: String,
        private val schoolName: String
    ) {
        private val margin = 38f
        private val contentWidth = (pageWidthPts - margin * 2).toInt().coerceAtLeast(220)
        private val footerLineY = pageHeightPts - 34f

        private val kopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = TEAL_PRIMARY
        }
        private val kopSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.4f
            color = INK_MUTED
        }
        private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 14.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = INK_DARK
        }
        private val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            color = INK_MUTED
        }
        private val sectionHeadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = TEAL_PRIMARY
        }
        private val subHeadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = INK_DARK
        }
        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.6f
            color = INK_DARK
        }
        private val labelBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = TEAL_PRIMARY
        }
        private val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            color = INK_MUTED
        }
        private val tableHeaderTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.WHITE
        }
        private val accentRulePaint = Paint().apply {
            strokeWidth = 2.2f
            color = TEAL_PRIMARY
        }
        private val amberRulePaint = Paint().apply {
            strokeWidth = 0.9f
            color = AMBER_ACCENT
        }
        private val borderPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = TEAL_BORDER
        }
        private val fillPaint = Paint().apply {
            style = Paint.Style.FILL
            color = TEAL_SURFACE
        }

        private var pageNum = 1
        private var canvas: Canvas = target.startPage(pageWidthPts, pageHeightPts, pageNum).also {
            drawPageWatermark(it)
        }
        private var y = 28f

        private fun drawPageWatermark(targetCanvas: Canvas) {
            val wm = schoolName.trim().ifBlank { return }.take(34).uppercase()
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TEAL_PRIMARY
                alpha = 13
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 36f
                textAlign = Paint.Align.CENTER
            }
            targetCanvas.save()
            targetCanvas.rotate(-30f, pageWidthPts / 2f, pageHeightPts / 2f)
            targetCanvas.drawText(wm, pageWidthPts / 2f, pageHeightPts / 2f, wmPaint)
            targetCanvas.restore()
        }

        fun advance(pts: Float) {
            y += pts
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > footerLineY - 10f) {
                startNewPage()
            }
        }

        private fun startNewPage() {
            drawPageFooter()
            target.finishCurrentPage()
            pageNum += 1
            canvas = target.startPage(pageWidthPts, pageHeightPts, pageNum)
            drawPageWatermark(canvas)
            canvas.drawText(
                "${runningHeaderTitle.take(48)}  |  $schoolName",
                margin,
                25f,
                kopSubPaint
            )
            canvas.drawLine(margin, 31f, pageWidthPts - margin, 31f, amberRulePaint)
            y = 44f
        }

        private fun drawPageFooter() {
            val rule = Paint().apply {
                strokeWidth = 0.7f
                color = RULE_GRAY
            }
            canvas.drawLine(margin, footerLineY, pageWidthPts - margin, footerLineY, rule)
            canvas.drawText(
                "${TeacherProfile.footerAttribution()} — Hal. $pageNum",
                margin,
                pageHeightPts - 18f,
                kopSubPaint
            )
        }

        fun finishCurrentPage() {
            drawPageFooter()
            target.finishCurrentPage()
        }

        fun drawSchoolKop(
            categoryKicker: String,
            profile: TeacherProfile,
            schoolLogo: Bitmap?,
            headerTemplate: PdfHeaderTemplate = PdfHeaderTemplate.FORMAL_DINAS
        ) {
            val npsnPart = profile.schoolNpsn.trim().takeIf { it.isNotEmpty() }?.let { " (NPSN: $it)" } ?: ""
            val schoolTitle = "${profile.schoolName}$npsnPart"
            when (headerTemplate) {
                PdfHeaderTemplate.FORMAL_DINAS -> {
                    if (schoolLogo != null) {
                        val logoRect = RectF(margin, y, margin + 46f, y + 46f)
                        canvas.drawBitmap(schoolLogo, null, logoRect, Paint(Paint.FILTER_BITMAP_FLAG))
                    }
                    val textX = if (schoolLogo != null) margin + 56f else margin
                    canvas.drawText(categoryKicker, textX, y + 12f, kopSubPaint)
                    canvas.drawText(schoolTitle, textX, y + 26f, kopPaint)
                    canvas.drawText(profile.schoolAddress, textX, y + 39f, kopSubPaint)
                    y += 52f
                    canvas.drawLine(margin, y, pageWidthPts - margin, y, accentRulePaint)
                    canvas.drawLine(margin, y + 3f, pageWidthPts - margin, y + 3f, amberRulePaint)
                    y += 14f
                }

                PdfHeaderTemplate.MINIMALIS_MODERN -> {
                    val logoSize = 38f
                    if (schoolLogo != null) {
                        val logoRect = RectF(margin, y + 2f, margin + logoSize, y + 2f + logoSize)
                        canvas.drawBitmap(schoolLogo, null, logoRect, Paint(Paint.FILTER_BITMAP_FLAG))
                    }
                    val textX = if (schoolLogo != null) margin + logoSize + 12f else margin
                    val minimalTitlePaint = Paint(kopPaint).apply { color = INK_DARK; textSize = 11.8f }
                    canvas.drawText(categoryKicker, textX, y + 11f, kopSubPaint)
                    canvas.drawText(schoolTitle, textX, y + 25f, minimalTitlePaint)
                    canvas.drawText(profile.schoolAddress, textX, y + 37f, kopSubPaint)
                    y += 47f
                    val thinRule = Paint().apply { strokeWidth = 0.8f; color = RULE_GRAY }
                    canvas.drawLine(margin, y, pageWidthPts - margin, y, thinRule)
                    y += 13f
                }

                PdfHeaderTemplate.BERWARNA_AKSEN -> {
                    val bannerRect = RectF(margin, y, pageWidthPts - margin, y + 60f)
                    val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL_PRIMARY }
                    canvas.drawRoundRect(bannerRect, 8f, 8f, bannerPaint)
                    if (schoolLogo != null) {
                        val tileRect = RectF(margin + 10f, y + 8f, margin + 54f, y + 52f)
                        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                        canvas.drawRoundRect(tileRect, 6f, 6f, whitePaint)
                        val innerRect = RectF(tileRect.left + 3f, tileRect.top + 3f, tileRect.right - 3f, tileRect.bottom - 3f)
                        canvas.drawBitmap(schoolLogo, null, innerRect, Paint(Paint.FILTER_BITMAP_FLAG))
                    }
                    val textX = if (schoolLogo != null) margin + 64f else margin + 14f
                    val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 11.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        color = Color.WHITE
                    }
                    val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 8.2f
                        color = Color.argb(225, 255, 255, 255)
                    }
                    val kickerAmber = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 7.6f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        color = Color.rgb(253, 224, 155)
                    }
                    canvas.drawText(categoryKicker, textX, y + 18f, kickerAmber)
                    canvas.drawText(schoolTitle, textX, y + 34f, whiteTitle)
                    canvas.drawText(profile.schoolAddress, textX, y + 48f, whiteSub)
                    y += 72f
                }
            }
        }

        fun drawTitleBlock(title: String, subtitle: String) {
            val titleSpan = parseInlineBold(title)
            val tLayout = buildStaticLayout(titleSpan, titlePaint, contentWidth)
            ensureSpace(tLayout.height + 24f)
            canvas.save()
            canvas.translate(margin, y)
            tLayout.draw(canvas)
            canvas.restore()
            y += tLayout.height + 3f

            if (subtitle.isNotBlank()) {
                val sLayout = buildStaticLayout(subtitle, subtitlePaint, contentWidth)
                canvas.save()
                canvas.translate(margin, y)
                sLayout.draw(canvas)
                canvas.restore()
                y += sLayout.height + 10f
            } else {
                y += 6f
            }
        }

        fun drawMetadataGrid(
            rows: List<Pair<String, String>>,
            highlights: List<Pair<String, String>>
        ) {
            val halfW = ((contentWidth - 20f) / 2f).toInt().coerceAtLeast(100)
            val pairRows = rows.chunked(2)

            val measuredHeights = pairRows.map { pair ->
                val leftText = parseInlineBold("**${pair[0].first}:** ${pair[0].second}")
                val leftH = buildStaticLayout(leftText, bodyPaint, halfW).height
                val rightH = if (pair.size > 1) {
                    val rightText = parseInlineBold("**${pair[1].first}:** ${pair[1].second}")
                    buildStaticLayout(rightText, bodyPaint, halfW).height
                } else 0
                maxOf(leftH, rightH) + 5f
            }

            val highlightLayouts = highlights.map { (k, v) ->
                buildStaticLayout(parseInlineBold("**$k:** $v"), bodyPaint, contentWidth - 18)
            }

            val totalHeight = 16f + measuredHeights.sum() + highlightLayouts.sumOf { it.height + 4 }
            ensureSpace(totalHeight + 8f)

            val boxRect = RectF(margin, y, pageWidthPts - margin, y + totalHeight)
            fillPaint.color = TEAL_SURFACE
            canvas.drawRoundRect(boxRect, 6f, 6f, fillPaint)
            canvas.drawRoundRect(boxRect, 6f, 6f, borderPaint)

            var curY = y + 9f
            pairRows.forEachIndexed { idx, pair ->
                val leftText = parseInlineBold("**${pair[0].first}:** ${pair[0].second}")
                val leftLayout = buildStaticLayout(leftText, bodyPaint, halfW)
                canvas.save()
                canvas.translate(margin + 9f, curY)
                leftLayout.draw(canvas)
                canvas.restore()

                if (pair.size > 1) {
                    val rightText = parseInlineBold("**${pair[1].first}:** ${pair[1].second}")
                    val rightLayout = buildStaticLayout(rightText, bodyPaint, halfW)
                    canvas.save()
                    canvas.translate(margin + 14f + halfW, curY)
                    rightLayout.draw(canvas)
                    canvas.restore()
                }
                curY += measuredHeights[idx]
            }

            highlightLayouts.forEach { layout ->
                canvas.save()
                canvas.translate(margin + 9f, curY)
                layout.draw(canvas)
                canvas.restore()
                curY += layout.height + 4f
            }

            y += totalHeight + 10f
        }

        fun drawStudentIdentityBox(subject: String, grade: String, duration: String) {
            ensureSpace(50f)
            val rect = RectF(margin, y, pageWidthPts - margin, y + 44f)
            fillPaint.color = TEAL_SURFACE
            canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
            canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
            canvas.drawText(
                "Nama Siswa / Kelompok : ___________________________________    Nilai : ______",
                margin + 10f,
                y + 17f,
                bodyPaint
            )
            canvas.drawText(
                "Kelas : $grade   |   Mapel : $subject   |   Waktu : $duration   |   Tgl : _________",
                margin + 10f,
                y + 33f,
                kopSubPaint
            )
            y += 54f
        }

        fun drawIllustrationFrame(bitmap: Bitmap, caption: String) {
            val maxImgW = contentWidth.toFloat() - 16f
            val maxImgH = 190f
            val scale = minOf(
                maxImgW / bitmap.width.coerceAtLeast(1),
                maxImgH / bitmap.height.coerceAtLeast(1)
            )
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            val capLayout = buildStaticLayout(caption, captionPaint, contentWidth)
            ensureSpace(drawH + capLayout.height + 16f)

            val imgLeft = margin + (contentWidth - drawW) / 2f
            val imgRect = RectF(imgLeft, y, imgLeft + drawW, y + drawH)
            canvas.drawBitmap(bitmap, null, imgRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.drawRoundRect(imgRect, 8f, 8f, borderPaint)
            y += drawH + 6f

            canvas.save()
            canvas.translate(margin, y)
            capLayout.draw(canvas)
            canvas.restore()
            y += capLayout.height + 10f
        }

        fun drawSectionHeading(text: String) {
            val clean = parseInlineBold(text)
            val layout = buildStaticLayout(clean, sectionHeadingPaint, contentWidth - 12)
            ensureSpace(layout.height + 18f)
            y += 6f
            // Left vertical accent bar
            val barPaint = Paint().apply { color = TEAL_PRIMARY }
            canvas.drawRoundRect(
                RectF(margin, y, margin + 4f, y + layout.height + 2f),
                2f,
                2f,
                barPaint
            )
            canvas.save()
            canvas.translate(margin + 10f, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 4f
            canvas.drawLine(margin, y, pageWidthPts - margin, y, borderPaint)
            y += 7f
        }

        fun drawSubHeading(text: String) {
            val clean = parseInlineBold(text)
            val layout = buildStaticLayout(clean, subHeadingPaint, contentWidth)
            ensureSpace(layout.height + 8f)
            canvas.save()
            canvas.translate(margin, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 4f
        }

        fun drawInlineLabel(text: String) {
            val layout = buildStaticLayout(text, labelBoldPaint, contentWidth - 8)
            ensureSpace(layout.height + 4f)
            canvas.save()
            canvas.translate(margin + 4f, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 2f
        }

        fun drawPhaseHeader(title: String, badge: String) {
            val headerText = parseInlineBold("**$title**  ($badge)")
            val layout = buildStaticLayout(headerText, subHeadingPaint, contentWidth - 14)
            val boxH = layout.height + 10f
            ensureSpace(boxH + 6f)
            val rect = RectF(margin, y, pageWidthPts - margin, y + boxH)
            fillPaint.color = TEAL_SURFACE
            canvas.drawRoundRect(rect, 5f, 5f, fillPaint)
            canvas.drawRoundRect(rect, 5f, 5f, borderPaint)
            canvas.save()
            canvas.translate(margin + 7f, y + 5f)
            layout.draw(canvas)
            canvas.restore()
            y += boxH + 5f
        }

        fun drawBodyText(text: String, indent: Float = 0f) {
            if (text.isBlank()) return
            val spanned = parseInlineBold(text)
            val width = (contentWidth - indent.toInt()).coerceAtLeast(100)
            val layout = buildStaticLayout(spanned, bodyPaint, width)
            ensureSpace(layout.height + 4f)
            canvas.save()
            canvas.translate(margin + indent, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 4f
        }

        fun drawListItem(marker: String, text: String, extraIndent: Float = 0f) {
            val markerWidth = 18f
            val textIndent = extraIndent + markerWidth + 4f
            val width = (contentWidth - textIndent.toInt()).coerceAtLeast(100)
            val spanned = parseInlineBold(text)
            val layout = buildStaticLayout(spanned, bodyPaint, width)
            ensureSpace(layout.height + 4f)

            canvas.drawText(marker, margin + extraIndent + 4f, y + 10f, labelBoldPaint)
            canvas.save()
            canvas.translate(margin + textIndent, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 4f
        }

        fun drawCheckboxItem(text: String) {
            val width = (contentWidth - 24).coerceAtLeast(100)
            val layout = buildStaticLayout(parseInlineBold(text), bodyPaint, width)
            ensureSpace(maxOf(layout.height.toFloat(), 14f) + 5f)
            val box = RectF(margin + 4f, y + 2f, margin + 14f, y + 12f)
            canvas.drawRect(box, borderPaint)
            canvas.save()
            canvas.translate(margin + 22f, y)
            layout.draw(canvas)
            canvas.restore()
            y += maxOf(layout.height.toFloat(), 14f) + 5f
        }

        fun drawRuledAnswerBox(hint: String) {
            val boxH = 54f
            ensureSpace(boxH + 8f)
            val rect = RectF(margin + 4f, y, pageWidthPts - margin, y + boxH)
            val bg = Paint().apply { color = Color.WHITE }
            canvas.drawRoundRect(rect, 5f, 5f, bg)
            canvas.drawRoundRect(rect, 5f, 5f, borderPaint)
            canvas.drawText(
                "Jawaban Siswa (${hint.take(58)}):",
                margin + 10f,
                y + 13f,
                captionPaint
            )
            val linePaint = Paint().apply {
                strokeWidth = 0.6f
                color = RULE_GRAY
            }
            canvas.drawLine(margin + 10f, y + 29f, pageWidthPts - margin - 10f, y + 29f, linePaint)
            canvas.drawLine(margin + 10f, y + 44f, pageWidthPts - margin - 10f, y + 44f, linePaint)
            y += boxH + 8f
        }

        fun drawCalloutBox(
            label: String,
            body: String,
            fillColor: Int,
            accentColor: Int
        ) {
            val width = (contentWidth - 22).coerceAtLeast(100)
            val labelLayout = buildStaticLayout(label, labelBoldPaint, width)
            val bodyLayout = buildStaticLayout(parseInlineBold(body), bodyPaint, width)
            val totalH = labelLayout.height + bodyLayout.height + 16f
            ensureSpace(totalH + 6f)

            val rect = RectF(margin, y, pageWidthPts - margin, y + totalH)
            fillPaint.color = fillColor
            canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
            val stripePaint = Paint().apply { color = accentColor }
            canvas.drawRoundRect(RectF(margin, y, margin + 4f, y + totalH), 2f, 2f, stripePaint)

            canvas.save()
            canvas.translate(margin + 12f, y + 6f)
            labelLayout.draw(canvas)
            canvas.translate(0f, labelLayout.height + 3f)
            bodyLayout.draw(canvas)
            canvas.restore()
            y += totalH + 7f
        }

        fun drawTable(
            rows: List<List<String>>,
            columnWeights: List<Float>? = null
        ) {
            if (rows.isEmpty()) return
            val colCount = rows.maxOf { it.size }.coerceAtLeast(1)
            val weights = if (columnWeights != null && columnWeights.size == colCount) {
                columnWeights
            } else {
                List(colCount) { 1f / colCount.toFloat() }
            }
            val colWidths = weights.map { (contentWidth * it).coerceAtLeast(48f) }

            rows.forEachIndexed { rowIndex, row ->
                val isHeader = rowIndex == 0
                val paint = if (isHeader) tableHeaderTextPaint else bodyPaint
                val cellLayouts = List(colCount) { colIdx ->
                    val cellText = row.getOrElse(colIdx) { "" }
                    val availW = (colWidths[colIdx] - 10f).toInt().coerceAtLeast(30)
                    buildStaticLayout(parseInlineBold(cellText), paint, availW)
                }
                val rowH = (cellLayouts.maxOfOrNull { it.height } ?: 14) + 10f
                ensureSpace(rowH + 2f)

                var curX = margin
                cellLayouts.forEachIndexed { colIdx, layout ->
                    val cellW = colWidths[colIdx]
                    val cellRect = RectF(curX, y, curX + cellW, y + rowH)
                    fillPaint.color = when {
                        isHeader -> TEAL_PRIMARY
                        rowIndex % 2 == 0 -> ROW_ALT
                        else -> Color.WHITE
                    }
                    canvas.drawRect(cellRect, fillPaint)
                    canvas.drawRect(cellRect, borderPaint)

                    canvas.save()
                    canvas.translate(curX + 5f, y + 5f)
                    layout.draw(canvas)
                    canvas.restore()
                    curX += cellW
                }
                y += rowH
            }
            y += 8f
        }

        fun drawHorizontalRule() {
            ensureSpace(12f)
            y += 4f
            canvas.drawLine(margin, y, pageWidthPts - margin, y, borderPaint)
            y += 6f
        }

        fun drawSignatureBlock(
            profile: TeacherProfile,
            teacherSignature: Bitmap? = null,
            principalSignature: Bitmap? = null
        ) {
            val hasSig = teacherSignature != null || principalSignature != null
            val sigSpace = if (hasSig) 42f else 32f
            ensureSpace(sigSpace + 60f)
            y += 6f
            canvas.drawLine(margin, y, pageWidthPts - margin, y, amberRulePaint)
            y += 14f
            val rightColX = pageWidthPts / 2f + 16f
            canvas.drawText("Mengetahui,", margin, y, bodyPaint)
            canvas.drawText("${profile.signatureCity()}, ________________________", rightColX, y, bodyPaint)
            y += 13f
            canvas.drawText("Kepala ${profile.schoolName}", margin, y, bodyPaint)
            canvas.drawText("Guru Mata Pelajaran / Penyusun", rightColX, y, bodyPaint)
            val sigTop = y + 4f
            if (principalSignature != null) {
                drawSignatureFit(principalSignature, margin, sigTop, 108f, sigSpace - 8f)
            }
            if (teacherSignature != null) {
                drawSignatureFit(teacherSignature, rightColX, sigTop, 108f, sigSpace - 8f)
            }
            y += sigSpace
            canvas.drawText(profile.principalName, margin, y, kopPaint)
            canvas.drawText(profile.teacherName, rightColX, y, kopPaint)
            y += 12f
            canvas.drawText("NIP. ${profile.principalNip}", margin, y, kopSubPaint)
            canvas.drawText("NIP. ${profile.nip}", rightColX, y, kopSubPaint)
            y += 12f
        }

        fun drawVerificationQrBlock(payload: String, label: String) {
            val qrBmp = QrCodeGenerator.encodeToBitmap(payload, sizePx = 200) ?: return
            ensureSpace(84f)
            val boxH = 68f
            val boxRect = RectF(margin, y, pageWidthPts - margin, y + boxH)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL_SURFACE }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = TEAL_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            canvas.drawRoundRect(boxRect, 6f, 6f, bgPaint)
            canvas.drawRoundRect(boxRect, 6f, 6f, borderPaint)
            val qrSize = 56f
            val qrLeft = pageWidthPts - margin - qrSize - 6f
            canvas.drawBitmap(
                qrBmp,
                null,
                RectF(qrLeft, y + 6f, qrLeft + qrSize, y + 6f + qrSize),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            canvas.drawText("QR VERIFIKASI DOKUMEN RESMI", margin + 10f, y + 20f, kopPaint)
            canvas.drawText(label.take(64), margin + 10f, y + 35f, kopSubPaint)
            canvas.drawText(payload.take(72), margin + 10f, y + 50f, kopSubPaint)
            y += boxH + 10f
        }

        private fun drawSignatureFit(bitmap: Bitmap, left: Float, top: Float, maxW: Float, maxH: Float) {
            val bw = bitmap.width.coerceAtLeast(1).toFloat()
            val bh = bitmap.height.coerceAtLeast(1).toFloat()
            val ratio = minOf(maxW / bw, maxH / bh)
            val drawW = bw * ratio
            val drawH = bh * ratio
            val dst = RectF(left, top + (maxH - drawH) / 2f, left + drawW, top + (maxH + drawH) / 2f)
            canvas.drawBitmap(bitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        private fun buildStaticLayout(text: CharSequence, paint: TextPaint, width: Int): StaticLayout {
            return StaticLayout.Builder
                .obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.14f)
                .build()
        }

        private fun parseInlineBold(raw: String): CharSequence {
            val cleaned = raw.replace("`", "")
            val builder = SpannableStringBuilder()
            var idx = 0
            while (idx < cleaned.length) {
                val startBold = cleaned.indexOf("**", idx)
                if (startBold == -1) {
                    builder.append(cleaned.substring(idx))
                    break
                }
                val endBold = cleaned.indexOf("**", startBold + 2)
                if (endBold == -1) {
                    builder.append(cleaned.substring(idx))
                    break
                }
                builder.append(cleaned.substring(idx, startBold))
                val spanStart = builder.length
                builder.append(cleaned.substring(startBold + 2, endBold))
                val spanEnd = builder.length
                if (spanEnd > spanStart) {
                    builder.setSpan(
                        StyleSpan(Typeface.BOLD),
                        spanStart,
                        spanEnd,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
                idx = endBold + 2
            }
            return builder
        }
    }
}
