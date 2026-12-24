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
import com.example.data.model.MasterScheduleEntry
import com.example.data.model.TeacherProfile
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import com.example.ui.theme.ActiveBrandPalette

/**
 * Generates a high-resolution 1080x1350 visual PNG timetable card per teacher or per class
 * ready to share to WhatsApp groups or save as a phone wallpaper.
 */
object TimetableCardExporter {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    fun renderCard(
        profile: TeacherProfile,
        snapshot: WakaAcademicSnapshot,
        titleLabel: String,
        subtitleLabel: String,
        entries: List<MasterScheduleEntry>
    ): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(ActiveBrandPalette.primary, ActiveBrandPalette.primaryMid, ActiveBrandPalette.primaryDark),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(242, 255, 255, 255) }
        canvas.drawRoundRect(RectF(40f, 44f, WIDTH - 40f, HEIGHT - 44f), 36f, 36f, cardBg)

        // Header band
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ActiveBrandPalette.primary }
        canvas.drawRoundRect(RectF(40f, 44f, WIDTH - 40f, 224f), 36f, 36f, headPaint)
        canvas.drawRect(40f, 160f, WIDTH - 40f, 224f, headPaint)

        val schoolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ActiveBrandPalette.lightTint
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText((profile.schoolName.ifBlank { "SIM SEKOLAH" }).uppercase(), 76f, 96f, schoolPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(titleLabel.take(30), 76f, 152f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3F6F4")
            textSize = 24f
        }
        canvas.drawText(subtitleLabel.take(56), 76f, 194f, subPaint)

        // Day cards
        val days = WakaAcademicEngine.activeDays(snapshot)
        val grouped = entries.groupBy { it.day }
        val dayColors = listOf(
            ActiveBrandPalette.primaryHex, "#1E5F74", "#2B7A78", "#3A6351", "#8C4A27", "#4A4E69"
        )
        val startY = 250f
        val availH = HEIGHT - startY - 110f
        val rowH = (availH / days.size.coerceAtLeast(1)).coerceAtMost(166f)

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ActiveBrandPalette.surface }
        val dayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val itemBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#142826")
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val itemMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4D6663")
            textSize = 19f
        }

        days.forEachIndexed { idx, d ->
            val top = startY + idx * rowH
            val bottom = top + rowH - 14f
            canvas.drawRoundRect(RectF(66f, top, WIDTH - 66f, bottom), 20f, 20f, boxPaint)

            pillPaint.color = Color.parseColor(dayColors[idx % dayColors.size])
            canvas.drawRoundRect(RectF(66f, top, 210f, bottom), 20f, 20f, pillPaint)
            canvas.drawText(d.label.uppercase(), 86f, (top + bottom) / 2f + 8f, dayTextPaint)

            val dayRows = grouped[d]?.sortedBy { it.periodNumber }.orEmpty()
            if (dayRows.isEmpty()) {
                canvas.drawText("Tidak ada jadwal mengajar", 236f, (top + bottom) / 2f + 8f, itemMuted)
            } else {
                var lineY = top + 34f
                dayRows.take(4).forEach { e ->
                    val timeTxt = WakaAcademicEngine.timeRangeForEntry(e, snapshot)
                    val endP = e.periodNumber + e.jpCount - 1
                    val periodTag = if (e.jpCount > 1) "J${e.periodNumber}-${endP}" else "J${e.periodNumber}"
                    val line = "$periodTag ($timeTxt)  ${e.subject} — ${e.className}"
                    canvas.drawText(line.take(48), 232f, lineY, itemBold)
                    lineY += 29f
                }
                if (dayRows.size > 4) {
                    canvas.drawText("+${dayRows.size - 4} sesi lainnya...", 232f, lineY, itemMuted)
                }
            }
        }

        // Footer attribution
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#355956")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${TeacherProfile.footerAttribution()} • Waka Akademik SIM Sekolah",
            WIDTH / 2f,
            HEIGHT - 68f,
            footPaint
        )
        return bmp
    }

    fun shareCard(
        context: Context,
        profile: TeacherProfile,
        snapshot: WakaAcademicSnapshot,
        titleLabel: String,
        subtitleLabel: String,
        entries: List<MasterScheduleEntry>
    ) {
        val bmp = renderCard(profile, snapshot, titleLabel, subtitleLabel, entries)
        DocumentExporter.shareBitmap(
            context = context,
            title = "Kartu_Jadwal_${titleLabel.replace(Regex("[^a-zA-Z0-9_-]"), "_")}",
            bitmap = bmp,
            caption = "$titleLabel — $subtitleLabel"
        )
    }
}
