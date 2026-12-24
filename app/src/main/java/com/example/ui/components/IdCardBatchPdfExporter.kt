package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.TeacherProfile
import com.example.ui.theme.ActiveBrandPalette
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class PrintableIdCard(
    val fullName: String,
    val idLabel: String,
    val idValue: String,
    val roleOrClass: String,
    val extraLine: String,
    val isStaff: Boolean
)

/**
 * Pure Android PdfDocument generator producing printable A4 sheets of
 * 2x4 ID Cards (Kartu Pelajar / Kartu Pegawai) with school branding and a
 * crisp deterministic identity matrix code (zero external libraries).
 */
object IdCardBatchPdfExporter {
    fun exportAndShare(
        context: Context,
        profile: TeacherProfile,
        schoolLogo: Bitmap?,
        cards: List<PrintableIdCard>,
        title: String
    ): Result<File> = runCatching {
        require(cards.isNotEmpty()) { "Belum ada data kartu untuk dicetak." }
        val pageW = 595 // A4 points (72 dpi)
        val pageH = 842
        val marginX = 24f
        val marginY = 30f
        val cols = 2
        val rows = 4
        val gapX = 12f
        val gapY = 14f
        val cardW = (pageW - marginX * 2 - gapX) / cols
        val cardH = (pageH - marginY * 2 - gapY * (rows - 1)) / rows

        val pdf = PdfDocument()
        val perPage = cols * rows
        val chunks = cards.chunked(perPage)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val headerStudent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ActiveBrandPalette.primary }
        val headerStaff = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E3A8A") }
        val textWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textSize = 8.2f
        }
        val textWhiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0"); textSize = 6.2f
        }
        val textName = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A"); typeface = Typeface.DEFAULT_BOLD; textSize = 9.5f
        }
        val textBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155"); textSize = 7.4f
        }
        val textFoot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B"); textSize = 6.0f
        }
        val photoBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        val darkPaint = Paint().apply { color = Color.parseColor("#0F172A") }
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ActiveBrandPalette.primary
            alpha = 18
            typeface = Typeface.DEFAULT_BOLD
            textSize = 18f
            textAlign = Paint.Align.CENTER
        }

        chunks.forEachIndexed { pageIdx, group ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageIdx + 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            group.forEachIndexed { i, card ->
                val c = i % cols
                val r = i / cols
                val left = marginX + c * (cardW + gapX)
                val top = marginY + r * (cardH + gapY)
                val rect = RectF(left, top, left + cardW, top + cardH)

                canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
                canvas.save()
                val clipPath = android.graphics.Path().apply { addRoundRect(rect, 10f, 10f, android.graphics.Path.Direction.CW) }
                canvas.clipPath(clipPath)

                // Header band
                canvas.drawRect(left, top, left + cardW, top + 36f, if (card.isStaff) headerStaff else headerStudent)
                if (schoolLogo != null) {
                    canvas.drawBitmap(schoolLogo, null, Rect((left + 8).toInt(), (top + 7).toInt(), (left + 30).toInt(), (top + 29).toInt()), null)
                }
                val textStart = if (schoolLogo != null) left + 36f else left + 10f
                canvas.drawText(if (card.isStaff) "KARTU PEGAWAI / GTK" else "KARTU PELAJAR", textStart, top + 16f, textWhite)
                canvas.drawText(profile.schoolName.take(36), textStart, top + 27f, textWhiteSub)

                // Photo placeholder
                val phRect = RectF(left + 10f, top + 46f, left + 56f, top + 104f)
                canvas.drawRoundRect(phRect, 4f, 4f, photoBg)
                canvas.drawRoundRect(phRect, 4f, 4f, borderPaint)
                canvas.drawText("3x4", left + 27f, top + 78f, textFoot)

                // Identity text
                val infoX = left + 64f
                canvas.drawText(card.fullName.take(24), infoX, top + 58f, textName)
                canvas.drawText("${card.idLabel}: ${card.idValue.ifBlank { "-" }}", infoX, top + 73f, textBody)
                canvas.drawText(card.roleOrClass.take(28), infoX, top + 86f, textBody)
                canvas.drawText(card.extraLine.take(30), infoX, top + 99f, textFoot)

                // Real scannable QR code (bottom-right)
                val qrSeed = if (card.isStaff) {
                    "SIMSEKOLAH|GTK:${card.idValue.ifBlank { "-" }}|NAMA:${card.fullName}|UNIT:${card.roleOrClass}|NPSN:${profile.schoolNpsn}"
                } else {
                    "SIMSEKOLAH|NIS:${card.idValue.ifBlank { "-" }}|NAMA:${card.fullName}|KELAS:${card.roleOrClass}|NPSN:${profile.schoolNpsn}"
                }
                val qrBmp = QrCodeGenerator.encodeToBitmap(qrSeed, sizePx = 192)
                if (qrBmp != null) {
                    canvas.drawBitmap(
                        qrBmp,
                        null,
                        RectF(left + cardW - 58f, top + cardH - 58f, left + cardW - 10f, top + cardH - 10f),
                        Paint(Paint.FILTER_BITMAP_FLAG)
                    )
                } else {
                    drawIdentityMatrix(canvas, qrSeed, left + cardW - 58f, top + cardH - 58f, 46f, darkPaint)
                }

                // Footer strip
                canvas.drawText("Berlaku TA ${profile.academicYear}", left + 10f, top + cardH - 22f, textFoot)
                canvas.drawText("Kepala Sekolah: ${profile.principalName.take(26)}", left + 10f, top + cardH - 12f, textFoot)

                // Diagonal school watermark inside card
                val wmLabel = profile.schoolName.ifBlank { "SIM SEKOLAH" }.take(28).uppercase()
                canvas.save()
                canvas.rotate(-22f, left + cardW / 2f, top + cardH / 2f + 12f)
                canvas.drawText(wmLabel, left + cardW / 2f, top + cardH / 2f + 14f, watermarkPaint)
                canvas.restore()

                canvas.restore()
                canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
            }
            canvas.drawText(
                "${TeacherProfile.footerAttribution()} • Kartu Resmi Ber-QR & Watermark (cek.html) • Hal. ${pageIdx + 1}",
                marginX,
                pageH - 12f,
                textFoot
            )
            pdf.finishPage(page)
        }

        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val safe = title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(36).ifBlank { "kartu_id" }
        val outFile = File(dir, "${safe}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Cetak / Bagikan $title"))
        outFile
    }

    private fun drawIdentityMatrix(
        canvas: Canvas,
        seed: String,
        x: Float,
        y: Float,
        size: Float,
        paint: Paint
    ) {
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        val cells = 11
        val step = size / cells
        fun isFinder(r: Int, c: Int): Boolean {
            val tl = r < 3 && c < 3
            val tr = r < 3 && c >= cells - 3
            val bl = r >= cells - 3 && c < 3
            return tl || tr || bl
        }
        for (r in 0 until cells) {
            for (c in 0 until cells) {
                val filled = if (isFinder(r, c)) {
                    val lr = if (r >= cells - 3) r - (cells - 3) else r
                    val lc = if (c >= cells - 3) c - (cells - 3) else c
                    lr == 0 || lr == 2 || lc == 0 || lc == 2 || (lr == 1 && lc == 1)
                } else {
                    val bitIdx = (r * cells + c) % (digest.size * 8)
                    val b = digest[bitIdx / 8].toInt() and 0xFF
                    ((b shr (bitIdx % 8)) and 1) == 1
                }
                if (filled) {
                    canvas.drawRect(x + c * step, y + r * step, x + (c + 1) * step, y + (r + 1) * step, paint)
                }
            }
        }
    }
}
