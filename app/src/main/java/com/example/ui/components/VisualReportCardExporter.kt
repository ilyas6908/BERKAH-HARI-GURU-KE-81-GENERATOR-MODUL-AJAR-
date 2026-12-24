package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.ui.theme.ActiveBrandPalette
import java.util.Calendar

object VisualReportCardExporter {

    fun buildSchoolSummaryBitmap(
        schoolName: String,
        subtitle: String,
        kpis: List<Pair<String, String>>,
        highlightTitle: String,
        highlightBody: String,
        customLogo: Bitmap? = null
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Rich teal-slate gradient backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(ActiveBrandPalette.primaryDark, ActiveBrandPalette.primary, ActiveBrandPalette.primaryMid),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Soft decorative circle glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 110, 211, 200)
        }
        canvas.drawCircle(w * 0.88f, h * 0.12f, 240f, glowPaint)
        canvas.drawCircle(w * 0.1f, h * 0.86f, 190f, glowPaint)

        // Inner card container
        val cardRect = RectF(64f, 64f, w - 64f, h - 64f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(242, 250, 252, 251)
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        // Top accent bar
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ActiveBrandPalette.primary
        }
        canvas.drawRoundRect(RectF(64f, 64f, w - 64f, 286f), 48f, 48f, barPaint)
        canvas.drawRect(64f, 210f, w - 64f, 286f, barPaint)

        // Optional school logo
        var titleLeft = 112f
        if (customLogo != null) {
            val logoRect = RectF(108f, 112f, 224f, 228f)
            val whiteBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(logoRect, 24f, 24f, whiteBg)
            canvas.drawBitmap(customLogo, null, RectF(118f, 122f, 214f, 218f), Paint(Paint.FILTER_BITMAP_FLAG))
            titleLeft = 250f
        }

        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ActiveBrandPalette.lightTint
            textSize = 26f
        }
        canvas.drawText(schoolName.ifBlank { "SIM Sekolah" }.take(28), titleLeft, 166f, headerTitlePaint)
        canvas.drawText(subtitle.take(46), titleLeft, 210f, headerSubPaint)

        // Badge label
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ActiveBrandPalette.primary
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("RINGKASAN VISUAL KINERJA & LAPORAN", 112f, 356f, sectionPaint)

        // KPI Grid (2 columns)
        val kpiBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ActiveBrandPalette.surface }
        val kpiBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ActiveBrandPalette.border
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val kpiValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ActiveBrandPalette.primary
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val kpiLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 25f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val visibleKpis = kpis.take(6)
        val colW = (w - 224f - 28f) / 2f
        val rowH = 168f
        var curY = 390f
        visibleKpis.chunked(2).forEach { pair ->
            pair.forEachIndexed { colIdx, (lbl, value) ->
                val x = 112f + colIdx * (colW + 28f)
                val rect = RectF(x, curY, x + colW, curY + rowH)
                canvas.drawRoundRect(rect, 28f, 28f, kpiBoxPaint)
                canvas.drawRoundRect(rect, 28f, 28f, kpiBorderPaint)
                canvas.drawText(value.take(12), x + 32f, curY + 86f, kpiValPaint)
                canvas.drawText(lbl.take(22), x + 32f, curY + 132f, kpiLblPaint)
            }
            curY += rowH + 24f
        }

        // Highlight box
        val hlRect = RectF(112f, curY + 16f, w - 112f, h - 186f)
        val hlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF8EB") }
        val hlBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5C36D")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(hlRect, 28f, 28f, hlPaint)
        canvas.drawRoundRect(hlRect, 28f, 28f, hlBorder)

        val hlTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#92400E")
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val hlBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 26f
        }
        canvas.drawText(highlightTitle.take(40), 144f, hlRect.top + 60f, hlTitlePaint)

        // Wrap body text manually across lines
        val words = highlightBody.split(" ")
        var line = ""
        var textY = hlRect.top + 112f
        val maxLineW = hlRect.width() - 64f
        words.forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (hlBodyPaint.measureText(candidate) > maxLineW && line.isNotEmpty()) {
                if (textY < hlRect.bottom - 24f) {
                    canvas.drawText(line, 144f, textY, hlBodyPaint)
                    textY += 38f
                }
                line = word
            } else {
                line = candidate
            }
        }
        if (line.isNotEmpty() && textY < hlRect.bottom - 24f) {
            canvas.drawText(line, 144f, textY, hlBodyPaint)
        }

        // Footer branding
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Developed by Ilyas Auliya Alqarany @$year • SIM Sekolah",
            w / 2f,
            h - 106f,
            footerPaint
        )
        return bmp
    }

    fun shareSummaryCard(
        context: Context,
        schoolName: String,
        subtitle: String,
        kpis: List<Pair<String, String>>,
        highlightTitle: String,
        highlightBody: String,
        customLogo: Bitmap? = null
    ) {
        val bmp = buildSchoolSummaryBitmap(schoolName, subtitle, kpis, highlightTitle, highlightBody, customLogo)
        DocumentExporter.shareBitmap(
            context = context,
            title = "Kartu Laporan $schoolName",
            bitmap = bmp,
            caption = "Ringkasan laporan resmi $schoolName — SIM Sekolah"
        )
    }
}
