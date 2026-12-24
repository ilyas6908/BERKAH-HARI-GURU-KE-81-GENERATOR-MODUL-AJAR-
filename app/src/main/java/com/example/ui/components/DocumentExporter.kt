package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.StructuredLessonPlan
import com.example.data.model.StructuredLkpd
import com.example.data.model.TeacherProfile
import com.example.data.profile.SchoolAssetStore
import java.io.File
import java.io.FileOutputStream

object DocumentExporter {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, title: String, content: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Perangkat Mengajar"))
    }

    fun shareBitmap(context: Context, title: String, bitmap: Bitmap, caption: String = "") {
        val sharedDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        val safeName = sanitizeFilename(title, "ilustrasi")
        val file = File(sharedDir, "${safeName}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            if (caption.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, caption)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Ilustrasi Materi"))
    }

    fun saveBitmapToGallery(context: Context, title: String, bitmap: Bitmap): Result<String> {
        return runCatching {
            val safeName = sanitizeFilename(title, "ilustrasi_ajarmerdeka")
            val filename = "${safeName}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AjarMerdeka")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Tidak dapat membuat berkas gambar di Galeri.")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: throw IllegalStateException("Gagal menulis data gambar.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Disimpan ke Galeri (Pictures/AjarMerdeka/$filename)"
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                    "AjarMerdeka"
                ).apply { mkdirs() }
                val file = File(dir, filename)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                "Disimpan ke ${file.absolutePath}"
            }
        }
    }

    fun printIllustrationPdf(
        context: Context,
        title: String,
        caption: String,
        bitmap: Bitmap,
        profile: TeacherProfile
    ) {
        val jobName = title.ifBlank { "Ilustrasi_AjarMerdeka" }.take(60)
        launchPrintJob(context, jobName) { widthPts, heightPts ->
            val pdfDoc = PdfDocument()
            val margin = 40f
            val contentWidth = (widthPts - margin * 2).toInt().coerceAtLeast(200)
            val page = pdfDoc.startPage(PdfDocument.PageInfo.Builder(widthPts, heightPts, 1).create())
            val canvas = page.canvas

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                color = android.graphics.Color.rgb(13, 79, 75)
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 9.5f
                color = android.graphics.Color.DKGRAY
            }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                color = android.graphics.Color.rgb(13, 79, 75)
            }

            canvas.drawText("${profile.schoolName} (NPSN: ${profile.schoolNpsn})", margin, 36f, headerPaint)
            canvas.drawText("Media Visual Pembelajaran • ${profile.teacherName}", margin, 50f, subPaint)
            canvas.drawLine(margin, 58f, widthPts - margin, 58f, subPaint)

            var y = 74f
            val titleLayout = StaticLayout.Builder
                .obtain(title, 0, title.length, titlePaint, contentWidth)
                .build()
            canvas.save()
            canvas.translate(margin, y)
            titleLayout.draw(canvas)
            canvas.restore()
            y += titleLayout.height + 14f

            val maxImgHeight = (heightPts - y - 140f).coerceAtLeast(180f)
            val scale = minOf(
                contentWidth.toFloat() / bitmap.width.coerceAtLeast(1),
                maxImgHeight / bitmap.height.coerceAtLeast(1)
            )
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            val left = margin + (contentWidth - drawW) / 2f
            val rect = RectF(left, y, left + drawW, y + drawH)
            canvas.drawBitmap(bitmap, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
            val borderPaint = Paint().apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                color = android.graphics.Color.rgb(13, 79, 75)
            }
            canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
            y += drawH + 14f

            if (caption.isNotBlank()) {
                val capLayout = StaticLayout.Builder
                    .obtain(caption, 0, caption.length, subPaint, contentWidth)
                    .setLineSpacing(2f, 1.15f)
                    .build()
                canvas.save()
                canvas.translate(margin, y)
                capLayout.draw(canvas)
                canvas.restore()
            }

            canvas.drawLine(margin, heightPts - 34f, widthPts - margin, heightPts - 34f, subPaint)
            canvas.drawText(
                "${TeacherProfile.footerAttribution()} — Poster Media Ajar",
                margin,
                heightPts - 20f,
                subPaint
            )
            pdfDoc.finishPage(page)
            pdfDoc
        }
    }

    // ==================== LESSON PLAN (RPP+) PDF EXPORT ====================

    fun printLessonPlanPdf(
        context: Context,
        plan: StructuredLessonPlan,
        profile: TeacherProfile
    ) {
        val assets = SchoolAssetStore.loadActiveAssetsSync(context, profile.userId)
        val schoolLogo = assets.logo ?: decodeSchoolLogo(context)
        val jobName = plan.title.ifBlank { "RPP_Plus_${plan.subject}" }.take(60)
        launchPrintJob(context, jobName) { widthPts, heightPts ->
            ProfessionalPdfRenderer.renderLessonPlanPdf(
                plan = plan,
                profile = profile,
                schoolLogo = schoolLogo,
                pageWidthPts = widthPts,
                pageHeightPts = heightPts,
                headerTemplate = assets.headerTemplate,
                teacherSignature = assets.teacherSignature,
                principalSignature = assets.principalSignature
            )
        }
    }

    fun buildLessonPlanPdfFile(
        context: Context,
        plan: StructuredLessonPlan,
        profile: TeacherProfile
    ): Result<File> = writePdfToCacheFile(
        context = context,
        baseName = plan.title.ifBlank { "RPP_Plus_${plan.subject}" }
    ) {
        val assets = SchoolAssetStore.loadActiveAssetsSync(context, profile.userId)
        ProfessionalPdfRenderer.renderLessonPlanPdf(
            plan = plan,
            profile = profile,
            schoolLogo = assets.logo ?: decodeSchoolLogo(context),
            headerTemplate = assets.headerTemplate,
            teacherSignature = assets.teacherSignature,
            principalSignature = assets.principalSignature
        )
    }

    fun shareLessonPlanPdf(
        context: Context,
        plan: StructuredLessonPlan,
        profile: TeacherProfile
    ): Result<Unit> = buildLessonPlanPdfFile(context, plan, profile).map { file ->
        sharePdfFile(context, file, plan.title.ifBlank { "RPP+ ${plan.subject}" })
    }

    // ==================== LKPD PDF EXPORT ====================

    fun printLkpdPdf(
        context: Context,
        lkpd: StructuredLkpd,
        illustration: Bitmap?,
        profile: TeacherProfile
    ) {
        val assets = SchoolAssetStore.loadActiveAssetsSync(context, profile.userId)
        val schoolLogo = assets.logo ?: decodeSchoolLogo(context)
        val jobName = lkpd.title.ifBlank { "LKPD_AjarMerdeka" }.take(60)
        launchPrintJob(context, jobName) { widthPts, heightPts ->
            ProfessionalPdfRenderer.renderLkpdPdf(
                lkpd = lkpd,
                illustration = illustration,
                profile = profile,
                schoolLogo = schoolLogo,
                pageWidthPts = widthPts,
                pageHeightPts = heightPts,
                headerTemplate = assets.headerTemplate,
                teacherSignature = assets.teacherSignature,
                principalSignature = assets.principalSignature
            )
        }
    }

    fun buildLkpdPdfFile(
        context: Context,
        lkpd: StructuredLkpd,
        illustration: Bitmap?,
        profile: TeacherProfile
    ): Result<File> = writePdfToCacheFile(
        context = context,
        baseName = lkpd.title.ifBlank { "LKPD_${lkpd.subject}" }
    ) {
        val assets = SchoolAssetStore.loadActiveAssetsSync(context, profile.userId)
        ProfessionalPdfRenderer.renderLkpdPdf(
            lkpd = lkpd,
            illustration = illustration,
            profile = profile,
            schoolLogo = assets.logo ?: decodeSchoolLogo(context),
            headerTemplate = assets.headerTemplate,
            teacherSignature = assets.teacherSignature,
            principalSignature = assets.principalSignature
        )
    }

    fun shareLkpdPdf(
        context: Context,
        lkpd: StructuredLkpd,
        illustration: Bitmap?,
        profile: TeacherProfile
    ): Result<Unit> = buildLkpdPdfFile(context, lkpd, illustration, profile).map { file ->
        sharePdfFile(context, file, lkpd.title.ifBlank { "LKPD ${lkpd.subject}" })
    }

    // ==================== GENERATED MARKDOWN & COLLECTION DOCS PDF / DOCX EXPORT ====================

    fun printMarkdownDocumentPdf(
        context: Context,
        title: String,
        docTypeLabel: String,
        metadataRows: List<Pair<String, String>>,
        markdown: String,
        profile: TeacherProfile,
        qrVerificationPayload: String = "",
        qrVerificationLabel: String = ""
    ) {
        val assets = SchoolAssetStore.loadActiveAssetsSync(context, profile.userId)
        val schoolLogo = assets.logo ?: decodeSchoolLogo(context)
        val jobName = title.ifBlank { "Perangkat_Mengajar_AjarMerdeka" }.take(60)
        launchPrintJob(context, jobName) { widthPts, heightPts ->
            ProfessionalPdfRenderer.renderMarkdownDocumentPdf(
                title = title,
                docTypeLabel = docTypeLabel,
                metadataRows = metadataRows,
                markdown = markdown,
                profile = profile,
                schoolLogo = schoolLogo,
                pageWidthPts = widthPts,
                pageHeightPts = heightPts,
                headerTemplate = assets.headerTemplate,
                teacherSignature = assets.teacherSignature,
                principalSignature = assets.principalSignature,
                qrVerificationPayload = qrVerificationPayload,
                qrVerificationLabel = qrVerificationLabel
            )
        }
    }

    fun buildMarkdownPdfFile(
        context: Context,
        title: String,
        docTypeLabel: String,
        metadataRows: List<Pair<String, String>>,
        markdown: String,
        profile: TeacherProfile
    ): Result<File> = writePdfToCacheFile(
        context = context,
        baseName = title.ifBlank { docTypeLabel }
    ) {
        val assets = SchoolAssetStore.loadActiveAssetsSync(context, profile.userId)
        ProfessionalPdfRenderer.renderMarkdownDocumentPdf(
            title = title,
            docTypeLabel = docTypeLabel,
            metadataRows = metadataRows,
            markdown = markdown,
            profile = profile,
            schoolLogo = assets.logo ?: decodeSchoolLogo(context),
            headerTemplate = assets.headerTemplate,
            teacherSignature = assets.teacherSignature,
            principalSignature = assets.principalSignature
        )
    }

    fun shareMarkdownDocumentPdf(
        context: Context,
        title: String,
        docTypeLabel: String,
        metadataRows: List<Pair<String, String>>,
        markdown: String,
        profile: TeacherProfile
    ): Result<Unit> = buildMarkdownPdfFile(
        context = context,
        title = title,
        docTypeLabel = docTypeLabel,
        metadataRows = metadataRows,
        markdown = markdown,
        profile = profile
    ).map { file ->
        sharePdfFile(context, file, title)
    }

    fun exportMarkdownDocx(
        context: Context,
        title: String,
        docTypeLabel: String,
        metadataRows: List<Pair<String, String>>,
        markdown: String,
        profile: TeacherProfile
    ): Result<File> = WordDocxExporter.exportAndShareMarkdownDocx(
        context = context,
        title = title,
        docTypeLabel = docTypeLabel,
        metadataRows = metadataRows,
        markdown = markdown,
        profile = profile
    )

    fun printOrSavePdf(
        context: Context,
        title: String,
        content: String,
        profile: TeacherProfile = TeacherProfile.sampleDefault()
    ) {
        printMarkdownDocumentPdf(
            context = context,
            title = title,
            docTypeLabel = "Perangkat Mengajar",
            metadataRows = listOf(
                "Penyusun" to "${profile.teacherName} (NIP. ${profile.nip})",
                "Tahun Ajaran" to profile.academicYear
            ),
            markdown = content,
            profile = profile
        )
    }

    // ==================== INTERNAL HELPERS ====================

    private fun decodeSchoolLogo(context: Context): Bitmap? = runCatching {
        BitmapFactory.decodeResource(context.resources, R.drawable.img_smpn1_gondang_logo)
    }.getOrNull()

    private fun sanitizeFilename(raw: String, fallback: String): String =
        raw.replace(Regex("[^A-Za-z0-9_-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(42)
            .ifBlank { fallback }

    private fun writePdfToCacheFile(
        context: Context,
        baseName: String,
        render: () -> PdfDocument
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val safeName = sanitizeFilename(baseName, "perangkat_ajar")
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.pdf")
        val pdfDoc = render()
        try {
            FileOutputStream(file).use { out ->
                pdfDoc.writeTo(out)
            }
        } finally {
            pdfDoc.close()
        }
        file
    }

    private fun sharePdfFile(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Ekspor & Bagikan File PDF"))
    }

    private fun launchPrintJob(
        context: Context,
        jobName: String,
        render: (pageWidthPts: Int, pageHeightPts: Int) -> PdfDocument
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                private var pageHeightPts = 842
                private var pageWidthPts = 595

                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val mediaSize = newAttributes.mediaSize ?: PrintAttributes.MediaSize.ISO_A4
                    pageWidthPts = (mediaSize.widthMils * 72f / 1000f).toInt().coerceAtLeast(400)
                    pageHeightPts = (mediaSize.heightMils * 72f / 1000f).toInt().coerceAtLeast(550)
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    var pdfDoc: PdfDocument? = null
                    try {
                        if (cancellationSignal?.isCanceled == true) {
                            callback.onWriteCancelled()
                            return
                        }
                        pdfDoc = render(pageWidthPts, pageHeightPts)
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            pdfDoc.writeTo(out)
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.localizedMessage)
                    } finally {
                        pdfDoc?.close()
                    }
                }
            },
            null
        )
    }
}
