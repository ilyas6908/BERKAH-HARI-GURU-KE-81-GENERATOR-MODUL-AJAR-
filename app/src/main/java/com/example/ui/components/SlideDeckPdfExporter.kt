package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import java.io.File
import java.io.FileOutputStream

data class PresentationSlide(
    val title: String,
    val bullets: List<String>,
    val isCover: Boolean = false,
    val subtitle: String = ""
)

/**
 * Pure Android 16:9 landscape (842 x 474 pt) slide deck PDF renderer for classroom projectors.
 * Turns any TeachingDocument (RPP+, LKPD, Modul Ajar, dll.) into crisp, legible slides.
 */
object SlideDeckPdfExporter {

    private const val SLIDE_WIDTH = 842
    private const val SLIDE_HEIGHT = 474
    private val TEAL_DARK = Color.rgb(10, 62, 59)
    private val TEAL_PRIMARY = Color.rgb(13, 79, 75)
    private val TEAL_SURFACE = Color.rgb(235, 245, 244)
    private val AMBER_ACCENT = Color.rgb(217, 119, 6)
    private val INK_DARK = Color.rgb(22, 32, 31)
    private val INK_MUTED = Color.rgb(74, 91, 89)

    fun buildSlidesFromDocument(doc: TeachingDocument, profile: TeacherProfile): List<PresentationSlide> {
        val slides = mutableListOf<PresentationSlide>()
        slides.add(
            PresentationSlide(
                title = doc.title.ifBlank { doc.safeDocType().label },
                subtitle = "${doc.subject} • ${doc.grade} (${doc.phase}) • ${doc.duration}\n${profile.schoolName} (NPSN ${profile.schoolNpsn}) • ${profile.teacherName}",
                bullets = doc.deepLearningPrinciples.take(3),
                isCover = true
            )
        )

        val lines = doc.contentMarkdown.replace("\r\n", "\n").split("\n")
        var currentHeading = "Pokok Materi & Langkah Belajar"
        val currentBullets = mutableListOf<String>()

        fun flushSection() {
            if (currentBullets.isEmpty()) return
            currentBullets.chunked(6).forEachIndexed { idx, chunk ->
                val titleSuffix = if (currentBullets.size > 6) " (${idx + 1})" else ""
                slides.add(PresentationSlide(title = "$currentHeading$titleSuffix", bullets = chunk))
            }
            currentBullets.clear()
        }

        for (raw in lines) {
            val trimmed = raw.trim()
            when {
                trimmed.isEmpty() || trimmed == "---" -> continue
                trimmed.startsWith("# ") || trimmed.startsWith("## ") -> {
                    val heading = trimmed.removePrefix("## ").removePrefix("# ").replace("**", "").trim()
                    if (heading.contains("Lembar Pengesahan", ignoreCase = true)) break
                    flushSection()
                    currentHeading = heading.take(72)
                }
                trimmed.startsWith("### ") -> {
                    val sub = trimmed.removePrefix("### ").replace("**", "").trim()
                    currentBullets.add("▸ $sub")
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    currentBullets.add(trimmed.drop(2).replace("**", "").replace("`", "").trim().take(170))
                }
                trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    currentBullets.add(trimmed.replace("**", "").replace("`", "").trim().take(170))
                }
                trimmed.startsWith("|") -> {
                    if (!trimmed.replace("|", "").replace("-", "").replace(":", "").isBlank()) {
                        val row = trimmed.trim('|').split("|").joinToString(" • ") { it.trim().replace("**", "") }
                        if (row.isNotBlank()) currentBullets.add(row.take(170))
                    }
                }
                else -> {
                    val clean = trimmed.replace("**", "").replace("`", "").replace("> ", "")
                    if (clean.length > 4) currentBullets.add(clean.take(170))
                }
            }
            if (slides.size >= 24) break
        }
        flushSection()

        slides.add(
            PresentationSlide(
                title = "Terima Kasih & Refleksi Belajar",
                subtitle = "${profile.schoolName} • Tahun Ajaran ${profile.academicYear}\nPenyusun: ${profile.teacherName} (NIP. ${profile.nip})",
                bullets = listOf(
                    "Apa hal paling bermakna yang kamu pelajari hari ini?",
                    "Bagaimana kamu dapat menerapkannya dalam kehidupan nyata?",
                    "Satu pertanyaan yang masih ingin kamu eksplorasi lebih jauh?"
                ),
                isCover = true
            )
        )
        return slides
    }

    fun exportAndShareSlidesPdf(
        context: Context,
        doc: TeachingDocument,
        profile: TeacherProfile,
        schoolLogo: Bitmap?
    ): Result<File> = runCatching {
        val slides = buildSlidesFromDocument(doc, profile)
        val pdfDoc = PdfDocument()
        try {
            slides.forEachIndexed { idx, slide ->
                val page = pdfDoc.startPage(PdfDocument.PageInfo.Builder(SLIDE_WIDTH, SLIDE_HEIGHT, idx + 1).create())
                drawSlide(page.canvas, slide, idx + 1, slides.size, profile, schoolLogo)
                pdfDoc.finishPage(page)
            }
            val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
            val safe = doc.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(38).ifBlank { "slide_kelas" }
            val file = File(dir, "Slide16x9_${safe}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { pdfDoc.writeTo(it) }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Slide Presentasi: ${doc.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, "Bagikan / Presentasikan Slide 16:9 (PDF)"))
            file
        } finally {
            pdfDoc.close()
        }
    }

    private fun drawSlide(
        canvas: Canvas,
        slide: PresentationSlide,
        slideNumber: Int,
        totalSlides: Int,
        profile: TeacherProfile,
        schoolLogo: Bitmap?
    ) {
        val w = SLIDE_WIDTH.toFloat()
        val h = SLIDE_HEIGHT.toFloat()
        val bgPaint = Paint()
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        if (slide.isCover) {
            bgPaint.color = TEAL_DARK
            canvas.drawRect(0f, 0f, w, h, bgPaint)
            accentPaint.color = AMBER_ACCENT
            canvas.drawRect(0f, 0f, 14f, h, accentPaint)
            canvas.drawRect(0f, h - 8f, w, h, accentPaint)

            if (schoolLogo != null) {
                val logoBox = RectF(w - 110f, 34f, w - 42f, 102f)
                val whiteBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                canvas.drawRoundRect(logoBox, 10f, 10f, whiteBg)
                val inner = RectF(logoBox.left + 5f, logoBox.top + 5f, logoBox.right - 5f, logoBox.bottom - 5f)
                canvas.drawBitmap(schoolLogo, null, inner, Paint(Paint.FILTER_BITMAP_FLAG))
            }

            val kickerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                color = Color.rgb(253, 224, 155)
            }
            canvas.drawText(profile.schoolName.uppercase(), 56f, 68f, kickerPaint)

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                color = Color.WHITE
            }
            val tLayout = StaticLayout.Builder.obtain(slide.title, 0, slide.title.length, titlePaint, (w - 180f).toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.1f)
                .build()
            canvas.save()
            canvas.translate(56f, 128f)
            tLayout.draw(canvas)
            canvas.restore()

            var nextY = 128f + tLayout.height + 18f
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 14.5f
                color = Color.argb(230, 235, 245, 244)
            }
            val sLayout = StaticLayout.Builder.obtain(slide.subtitle, 0, slide.subtitle.length, subPaint, (w - 140f).toInt())
                .setLineSpacing(4f, 1.2f)
                .build()
            canvas.save()
            canvas.translate(56f, nextY)
            sLayout.draw(canvas)
            canvas.restore()
            nextY += sLayout.height + 22f

            val bulletPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 14f
                color = Color.rgb(253, 224, 155)
            }
            slide.bullets.forEach { b ->
                if (nextY < h - 55f) {
                    canvas.drawText("• $b", 56f, nextY, bulletPaint)
                    nextY += 22f
                }
            }

            val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 10.5f
                color = Color.argb(180, 255, 255, 255)
            }
            canvas.drawText(TeacherProfile.footerAttribution(), 56f, h - 22f, footPaint)
            canvas.drawText("$slideNumber / $totalSlides", w - 82f, h - 22f, footPaint)
        } else {
            bgPaint.color = Color.WHITE
            canvas.drawRect(0f, 0f, w, h, bgPaint)
            accentPaint.color = TEAL_PRIMARY
            canvas.drawRect(0f, 0f, w, 64f, accentPaint)
            accentPaint.color = AMBER_ACCENT
            canvas.drawRect(0f, 64f, w, 69f, accentPaint)

            val headerTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 21f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                color = Color.WHITE
            }
            canvas.drawText(slide.title.take(56), 44f, 41f, headerTitle)

            val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL_SURFACE }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 15.5f
                color = INK_DARK
            }
            var curY = 96f
            val contentW = (w - 116f).toInt()
            slide.bullets.forEach { bullet ->
                if (curY > h - 68f) return@forEach
                val layout = StaticLayout.Builder.obtain(bullet, 0, bullet.length, bodyPaint, contentW)
                    .setLineSpacing(2f, 1.15f)
                    .build()
                val boxH = layout.height + 16f
                if (curY + boxH <= h - 42f) {
                    canvas.drawRoundRect(RectF(40f, curY, w - 40f, curY + boxH), 8f, 8f, cardBg)
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL_PRIMARY }
                    canvas.drawCircle(56f, curY + 18f, 4.5f, dotPaint)
                    canvas.save()
                    canvas.translate(70f, curY + 8f)
                    layout.draw(canvas)
                    canvas.restore()
                }
                curY += boxH + 10f
            }

            val footRule = Paint().apply { strokeWidth = 1f; color = Color.rgb(208, 219, 216) }
            canvas.drawLine(40f, h - 34f, w - 40f, h - 34f, footRule)
            val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 10f
                color = INK_MUTED
            }
            canvas.drawText("${profile.schoolName}  •  ${TeacherProfile.footerAttribution()}", 40f, h - 16f, footPaint)
            canvas.drawText("Slide $slideNumber / $totalSlides", w - 108f, h - 16f, footPaint)
        }
    }
}
