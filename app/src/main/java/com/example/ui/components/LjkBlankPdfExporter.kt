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
import com.example.data.model.LjkTemplate
import com.example.data.model.TeacherProfile
import java.io.File
import java.io.FileOutputStream

object LjkBlankPdfExporter {
    private const val PAGE_W = 595 // A4 pt
    private const val PAGE_H = 842
    private const val M = 22f
    private val BRAND_BLUE = Color.rgb(18, 128, 184)
    private val BRAND_DARK = Color.rgb(12, 86, 128)
    private val TEXT_DARK = Color.rgb(20, 42, 56)

    fun exportAndShare(
        context: Context,
        template: LjkTemplate,
        profile: TeacherProfile,
        schoolLogo: Bitmap?
    ): Result<File> = runCatching {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
        drawBlankSheet(page.canvas, template, profile, schoolLogo)
        doc.finishPage(page)

        val dir = File(context.cacheDir, "shared_docs").apply { mkdirs() }
        val safeName = template.subject.replace(Regex("[^a-zA-Z0-9]+"), "_").take(24)
        val outFile = File(dir, "LJK_${safeName}_${template.pgCount}PG.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Lembar Jawaban (LJK) ${template.subject}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan / Cetak LJK Kosong PDF"))
        outFile
    }

    private fun drawBlankSheet(
        c: Canvas,
        template: LjkTemplate,
        profile: TeacherProfile,
        logo: Bitmap?
    ) {
        c.drawColor(Color.WHITE)
        val strokeBlue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_BLUE
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val fillBlue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_BLUE
            style = Paint.Style.FILL
        }
        val fillDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_DARK
            style = Paint.Style.FILL
        }
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_DARK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val smallBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_DARK
            textSize = 6.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tinyP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_BLUE
            textSize = 6.0f
        }
        val optP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_DARK
            textSize = 6.0f
            textAlign = Paint.Align.CENTER
        }

        // Top accent bar + corner timing marks
        c.drawRect(M, 14f, PAGE_W - M, 24f, fillBlue)
        val innerW = PAGE_W - 2 * M
        val headerTop = 26f
        val leftHeaderW = innerW * 0.56f
        val headerH = 112f

        // Left kop box
        c.drawRect(M, headerTop, M + leftHeaderW, headerTop + 62f, strokeBlue)
        if (logo != null) {
            c.drawBitmap(logo, null, RectF(M + 6f, headerTop + 7f, M + 48f, headerTop + 53f), null)
        } else {
            val logoBox = RectF(M + 8f, headerTop + 10f, M + 44f, headerTop + 50f)
            c.drawRect(logoBox, strokeBlue)
            optP.textSize = 6f
            c.drawText("LOGO", logoBox.centerX(), logoBox.centerY() + 2f, optP)
        }
        val kopCx = M + 52f + (leftHeaderW - 56f) / 2f
        titleP.textSize = 8.8f
        c.drawText(profile.schoolName.ifBlank { "SATUAN PENDIDIKAN" }.uppercase(), kopCx, headerTop + 18f, titleP)
        titleP.textSize = 7.8f
        c.drawText(template.examTitle.take(44).uppercase(), kopCx, headerTop + 31f, titleP)
        c.drawText("TAHUN PELAJARAN ${template.academicYear}", kopCx, headerTop + 44f, titleP)
        tinyP.textAlign = Paint.Align.CENTER
        c.drawText(profile.schoolHeaderLine().take(48), kopCx, headerTop + 55f, tinyP)
        tinyP.textAlign = Paint.Align.LEFT

        // "LEMBAR JAWABAN" banner
        c.drawRect(M, headerTop + 65f, M + leftHeaderW, headerTop + 80f, fillBlue)
        val ljBannerP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText("LEMBAR JAWABAN", M + leftHeaderW / 2f, headerTop + 76f, ljBannerP)

        // Contoh cara menghitamkan
        c.drawRect(M, headerTop + 82f, M + leftHeaderW, headerTop + headerH, strokeBlue)
        smallBold.textAlign = Paint.Align.CENTER
        c.drawText("CONTOH CARA MENGHITAMKAN", M + leftHeaderW / 2f, headerTop + 91f, smallBold)
        smallBold.textAlign = Paint.Align.LEFT
        drawExampleRow(c, M + 18f, headerTop + 102f, "BENAR", true, false, strokeBlue, fillDark, optP, tinyP)
        drawExampleRow(c, M + leftHeaderW * 0.52f, headerTop + 102f, "Salah", false, true, strokeBlue, fillDark, optP, tinyP)

        // Right Petunjuk box
        val rightX = M + leftHeaderW + 6f
        val rightW = innerW - leftHeaderW - 6f
        c.drawRect(rightX, headerTop, rightX + rightW, headerTop + headerH, strokeBlue)
        c.drawRect(rightX, headerTop, rightX + rightW, headerTop + 16f, fillBlue)
        ljBannerP.textSize = 7.4f
        c.drawText("PETUNJUK PENGISIAN", rightX + rightW / 2f, headerTop + 11f, ljBannerP)
        val tips = listOf(
            "1. Isilah hanya dengan Pensil 2B",
            "2. Hitamkan jawaban yang dianggap benar",
            "3. Tulis Nama, Kelas & Nama Sekolah",
            "4. Tulis Nomor Peserta & Tanggal Ujian",
            "5. Hitamkan bulatan Mata Pelajaran",
            "6. Bubuhkan Tanda Tangan pada kotak",
            "7. Hapus sebersih mungkin jika salah",
            "8. Lembar ini jangan kotor/sobek/basah"
        )
        var ty = headerTop + 28f
        tips.forEach {
            c.drawText(it, rightX + 6f, ty, tinyP)
            ty += 10.2f
        }

        // IDENTITY SECTION
        val idTop = headerTop + headerH + 6f
        val idH = 152f
        val col1W = 98f
        val col2W = 192f
        val col3W = 96f
        val col4W = innerW - col1W - col2W - col3W - 12f

        // Col 1: Nomor Peserta (5 digits)
        drawDigitBubbleBlock(c, M, idTop, col1W, idH, "NOMOR PESERTA", 5, strokeBlue, fillBlue, optP)

        // Col 2: Nama, Kelas, TTD, Nama Sekolah
        val c2X = M + col1W + 4f
        drawLabeledLineBox(c, c2X, idTop, col2W, 56f, "NAMA PESERTA", strokeBlue, smallBold)
        drawLabeledLineBox(c, c2X, idTop + 60f, col2W * 0.48f, 44f, "KELAS", strokeBlue, smallBold)
        drawLabeledLineBox(c, c2X + col2W * 0.50f, idTop + 60f, col2W * 0.50f, 44f, "TANDA TANGAN", strokeBlue, smallBold)
        drawLabeledLineBox(c, c2X, idTop + 108f, col2W, 44f, "NAMA SEKOLAH", strokeBlue, smallBold)

        // Col 3: Tanggal Ujian (6 digits)
        val c3X = c2X + col2W + 4f
        drawDigitBubbleBlock(c, c3X, idTop, col3W, idH, "TANGGAL UJIAN", 6, strokeBlue, fillBlue, optP)

        // Col 4: Mata Pelajaran bubbles
        val c4X = c3X + col3W + 4f
        c.drawRect(c4X, idTop, c4X + col4W, idTop + idH, strokeBlue)
        c.drawLine(c4X, idTop + 14f, c4X + col4W, idTop + 14f, strokeBlue)
        smallBold.textAlign = Paint.Align.CENTER
        c.drawText("MATA PELAJARAN", c4X + col4W / 2f, idTop + 10f, smallBold)
        smallBold.textAlign = Paint.Align.LEFT
        val subs = template.subjectChoices.take(12)
        var sy = idTop + 23f
        val stepY = (idH - 24f) / subs.size.coerceAtLeast(1)
        subs.forEach { subj ->
            val selected = subj.equals(template.subject, ignoreCase = true)
            if (selected) {
                c.drawCircle(c4X + 10f, sy - 2f, 4.2f, fillDark)
            } else {
                c.drawCircle(c4X + 10f, sy - 2f, 4.2f, strokeBlue)
            }
            c.drawText(subj.take(18), c4X + 18f, sy + 0.5f, tinyP)
            sy += stepY
        }

        // JAWABAN SECTION
        val ansTop = idTop + idH + 8f
        val ansTitleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_DARK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("JAWABAN", M + 150f, ansTop + 10f, ansTitleP)
        c.drawText("(Hitamkan salah satu jawaban yang paling benar)", M + 206f, ansTop + 10f, tinyP)

        val ansBoxTop = ansTop + 14f
        val ansBoxH = 162f
        c.drawRect(M, ansBoxTop, PAGE_W - M, ansBoxTop + ansBoxH, strokeBlue)

        // I. PG Section
        val pgX = M + 8f
        ansTitleP.textSize = 8.5f
        c.drawText("I.", pgX, ansBoxTop + 18f, ansTitleP)
        val letters = template.optionLetters()
        val pgCols = if (template.pgCount <= 10) 1 else if (template.pgCount <= 20) 2 else 3
        val rowsPerCol = ((template.pgCount + pgCols - 1) / pgCols).coerceAtLeast(1)
        val colStep = (44f + letters.size * 14f).coerceAtMost(84f)
        for (q in 1..template.pgCount) {
            val col = (q - 1) / rowsPerCol
            val row = (q - 1) % rowsPerCol
            val qx = pgX + 14f + col * colStep
            val qy = ansBoxTop + 18f + row * ((ansBoxH - 24f) / rowsPerCol).coerceAtMost(13.8f)
            tinyP.color = TEXT_DARK
            c.drawText(q.toString(), qx, qy + 2f, tinyP)
            letters.forEachIndexed { oi, l ->
                val bx = qx + 17f + oi * 14f
                c.drawCircle(bx, qy, 4.9f, strokeBlue)
                c.drawText(l, bx, qy + 2f, optP)
            }
        }
        tinyP.color = BRAND_BLUE

        // II. PG Kompleks (1-4)
        val cxX = M + 266f
        if (template.complexCount > 0) {
            c.drawText("II.", cxX, ansBoxTop + 18f, ansTitleP)
            val maxRows = template.complexCount.coerceAtMost(10)
            for (q in 1..maxRows) {
                val qy = ansBoxTop + 18f + (q - 1) * 14.5f
                c.drawText(q.toString(), cxX + 14f, qy + 2f, tinyP)
                for (opt in 1..template.complexOptionsCount.coerceAtMost(4)) {
                    val rx = cxX + 24f + (opt - 1) * 14f
                    val r = RectF(rx, qy - 5f, rx + 10.5f, qy + 5f)
                    c.drawRect(r, strokeBlue)
                    c.drawText(opt.toString(), r.centerX(), qy + 2f, optP)
                }
            }
        }

        // III. Matriks B/R vs S/TR
        val mxX = M + 360f
        if (template.matrixCount > 0) {
            c.drawText("III.", mxX, ansBoxTop + 18f, ansTitleP)
            val perRow = 3
            val cellW = 58f
            val subCount = template.matrixSubItems.coerceAtMost(4)
            for (q in 1..template.matrixCount.coerceAtMost(6)) {
                val rIdx = (q - 1) / perRow
                val cIdx = (q - 1) % perRow
                val bx = mxX + 18f + cIdx * cellW
                val by = ansBoxTop + 14f + rIdx * 74f
                c.drawText(template.matrixLabelMode.leftLabel, bx + 11f, by + 2f, optP)
                c.drawText(template.matrixLabelMode.rightLabel, bx + 33f, by + 2f, optP)
                c.drawText(q.toString(), bx - 4f, by + 15f, tinyP)
                for (s in 0 until subCount) {
                    val sy2 = by + 6f + s * 13.5f
                    c.drawRect(bx + 5f, sy2, bx + 17f, sy2 + 10f, strokeBlue)
                    c.drawRect(bx + 27f, sy2, bx + 39f, sy2 + 10f, strokeBlue)
                }
            }
        }

        // IV. Uraian lines
        val esTop = ansBoxTop + ansBoxH + 14f
        if (template.essayCount > 0) {
            c.drawText("IV. URAIAN", M, esTop, ansTitleP)
            var ly = esTop + 16f
            while (ly < PAGE_H - 36f) {
                c.drawLine(M, ly, PAGE_W - M, ly, strokeBlue)
                ly += 20f
            }
        }

        // Footer
        tinyP.textAlign = Paint.Align.CENTER
        tinyP.textSize = 6.5f
        c.drawText(
            "${TeacherProfile.footerAttribution()} • Format Standar LJK • ${template.name}",
            PAGE_W / 2f,
            PAGE_H - 14f,
            tinyP
        )
    }

    private fun drawExampleRow(
        c: Canvas,
        x: Float,
        y: Float,
        label: String,
        filled: Boolean,
        crossed: Boolean,
        stroke: Paint,
        fill: Paint,
        optP: Paint,
        tinyP: Paint
    ) {
        val letters = listOf("A", "B", "C", "D")
        letters.forEachIndexed { idx, l ->
            val bx = x + idx * 14f
            if (idx == 1 && filled) {
                c.drawCircle(bx, y, 4.8f, fill)
            } else {
                c.drawCircle(bx, y, 4.8f, stroke)
                c.drawText(l, bx, y + 2f, optP)
                if (idx == 2 && crossed) {
                    c.drawLine(bx - 5f, y - 5f, bx + 5f, y + 5f, fill)
                    c.drawLine(bx + 5f, y - 5f, bx - 5f, y + 5f, fill)
                }
            }
        }
        c.drawText(label, x + 60f, y + 2f, tinyP)
    }

    private fun drawDigitBubbleBlock(
        c: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        title: String,
        cols: Int,
        stroke: Paint,
        fill: Paint,
        optP: Paint
    ) {
        c.drawRect(x, y, x + w, y + h, stroke)
        val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_DARK
            textSize = 6.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(title, x + w / 2f, y + 10f, hp)
        val boxW = (w - 14f) / cols
        for (col in 0 until cols) {
            val bx = x + 7f + col * boxW
            c.drawRect(bx + 1f, y + 15f, bx + boxW - 1f, y + 29f, stroke)
            val cx = bx + boxW / 2f
            for (d in 0..9) {
                val dy = y + 39f + d * 11.2f
                c.drawCircle(cx, dy, 4.2f, stroke)
                c.drawText(d.toString(), cx, dy + 2f, optP)
            }
        }
    }

    private fun drawLabeledLineBox(
        c: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        title: String,
        stroke: Paint,
        smallBold: Paint
    ) {
        c.drawRect(x, y, x + w, y + h, stroke)
        c.drawLine(x, y + 13f, x + w, y + 13f, stroke)
        smallBold.textAlign = Paint.Align.CENTER
        c.drawText(title, x + w / 2f, y + 9.5f, smallBold)
        smallBold.textAlign = Paint.Align.LEFT
    }
}
