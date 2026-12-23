package com.example.data.agenda

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale

enum class AgendaEntryType(val label: String) {
    AGENDA("Agenda"),
    PENGUMUMAN("Pengumuman");

    companion object {
        fun fromRaw(raw: String?): AgendaEntryType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AGENDA
    }
}

data class CalendarAgendaItem(
    val id: String,
    val dateIso: String, // yyyy-MM-dd
    val title: String,
    val note: String = "",
    val type: AgendaEntryType = AgendaEntryType.AGENDA,
    val createdAtMillis: Long = System.currentTimeMillis()
)

object CalendarDateUtils {
    val indonesianMonths = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    val indonesianShortDays = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return formatIso(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatIso(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)
    }

    fun formatDisplayDate(iso: String): String {
        val parts = iso.split("-")
        if (parts.size != 3) return iso
        val year = parts[0].toIntOrNull() ?: return iso
        val monthIdx = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12) - 1
        val day = parts[2].toIntOrNull() ?: return iso
        return "$day ${indonesianMonths[monthIdx]} $year"
    }

    fun extractInitials(fullName: String): String {
        val parts = fullName
            .split(Regex("[\\s,]+"))
            .map { token -> token.replace(Regex("[^A-Za-z0-9]"), "").trim() }
            .filter { it.isNotEmpty() }
        if (parts.isEmpty()) return "AM"
        if (parts.size == 1) return parts[0].take(2).uppercase(Locale.US)
        return "${parts[0][0]}${parts[1][0]}".uppercase(Locale.US)
    }

    /**
     * Returns 7-column padded cells (null for leading/trailing empty cells) for the given month.
     * Sunday = column 0 ("Min") through Saturday = column 6 ("Sab").
     */
    fun buildMonthCells(year: Int, monthZeroBased: Int): List<Int?> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Calendar.SUNDAY == 1
        val leadingEmpty = (firstDayOfWeek - Calendar.SUNDAY).coerceIn(0, 6)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        return buildList {
            repeat(leadingEmpty) { add(null) }
            for (d in 1..maxDay) add(d)
            while (size % 7 != 0) add(null)
        }
    }

    fun defaultSeedItems(todayIso: String = todayIso()): List<CalendarAgendaItem> = listOf(
        CalendarAgendaItem(
            id = "seed_agenda_1",
            dateIso = todayIso,
            title = "Penyusunan RPP+ Deep Learning",
            note = "Ruang Guru • 09.00 WIB",
            type = AgendaEntryType.AGENDA
        ),
        CalendarAgendaItem(
            id = "seed_pengumuman_1",
            dateIso = todayIso,
            title = "Batas Pengesahan Perangkat Ajar",
            note = "Mengetahui Kepala Sekolah • Sesuai profil sekolah aktif",
            type = AgendaEntryType.PENGUMUMAN
        )
    )
}

class LocalAgendaStore(private val rootFilesDir: File) {

    private fun userFile(userId: String): File {
        val safeUid = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }
        val dir = File(rootFilesDir, "ajarmerdeka_agenda")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$safeUid.json")
    }

    suspend fun loadItems(userId: String): List<CalendarAgendaItem> = withContext(Dispatchers.IO) {
        val file = userFile(userId)
        if (!file.exists()) {
            return@withContext CalendarDateUtils.defaultSeedItems()
        }
        try {
            val array = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val dateIso = obj.optString("dateIso").takeIf { it.isNotBlank() } ?: continue
                    val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                    add(
                        CalendarAgendaItem(
                            id = id,
                            dateIso = dateIso,
                            title = title,
                            note = obj.optString("note"),
                            type = AgendaEntryType.fromRaw(obj.optString("type")),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            CalendarDateUtils.defaultSeedItems()
        }
    }

    suspend fun saveItems(userId: String, items: List<CalendarAgendaItem>): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val array = JSONArray()
                items.forEach { item ->
                    val obj = JSONObject().apply {
                        put("id", item.id)
                        put("dateIso", item.dateIso)
                        put("title", item.title)
                        put("note", item.note)
                        put("type", item.type.name)
                        put("createdAtMillis", item.createdAtMillis)
                    }
                    array.put(obj)
                }
                userFile(userId).writeText(array.toString(), Charsets.UTF_8)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
