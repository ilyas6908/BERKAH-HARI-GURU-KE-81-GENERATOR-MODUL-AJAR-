package com.example.data.repository

import com.example.data.model.DailyFormativeRecord
import com.example.data.model.EffectiveWeeksSnapshot
import com.example.data.model.FormativeCategory
import com.example.data.model.HolidayPeriod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class AcademicToolsStore(private val rootFilesDir: File) {
    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun file(userId: String): File {
        val dir = File(rootFilesDir, "academic_tools")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeUid(userId)}.json")
    }

    suspend fun loadEffectiveWeeks(userId: String): EffectiveWeeksSnapshot = withContext(Dispatchers.IO) {
        val f = file(userId)
        if (!f.exists()) return@withContext EffectiveWeeksSnapshot()
        runCatching {
            val root = JSONObject(f.readText(Charsets.UTF_8))
            val hArr = root.optJSONArray("holidays")
            val holidays = buildList {
                if (hArr != null) {
                    for (i in 0 until hArr.length()) {
                        val o = hArr.optJSONObject(i) ?: continue
                        add(HolidayPeriod(o.optString("id", "h$i"), o.optString("label"), o.optInt("weeks", 1).coerceIn(0, 12)))
                    }
                }
            }
            EffectiveWeeksSnapshot(
                semesterLabel = root.optString("semesterLabel", "Semester Ganjil 2026/2027"),
                totalCalendarWeeks = root.optInt("totalCalendarWeeks", 24).coerceIn(10, 32),
                jpPerWeek = root.optInt("jpPerWeek", 4).coerceIn(1, 20),
                holidays = holidays
            )
        }.getOrDefault(EffectiveWeeksSnapshot())
    }

    suspend fun saveEffectiveWeeks(userId: String, s: EffectiveWeeksSnapshot): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val arr = JSONArray().apply {
                    s.holidays.forEach { h ->
                        put(JSONObject().apply {
                            put("id", h.id)
                            put("label", h.label)
                            put("weeks", h.weeks)
                        })
                    }
                }
                val json = JSONObject().apply {
                    put("semesterLabel", s.semesterLabel)
                    put("totalCalendarWeeks", s.totalCalendarWeeks)
                    put("jpPerWeek", s.jpPerWeek)
                    put("holidays", arr)
                }.toString()
                file(userId).writeText(json, Charsets.UTF_8)
            }
        }
}

data class SemesterArchiveEntry(
    val id: String,
    val label: String,
    val savedAtMillis: Long,
    val entryCount: Int,
    val formativeCount: Int,
    val payloadJson: String
)

class SemesterArchiveStore(private val rootFilesDir: File) {
    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun dir(userId: String): File {
        val d = File(rootFilesDir, "semester_archives/${safeUid(userId)}")
        if (!d.exists()) d.mkdirs()
        return d
    }

    suspend fun listArchives(userId: String): List<SemesterArchiveEntry> = withContext(Dispatchers.IO) {
        val files = dir(userId).listFiles()?.filter { it.extension == "json" } ?: return@withContext emptyList()
        files.mapNotNull { f ->
            runCatching {
                val root = JSONObject(f.readText(Charsets.UTF_8))
                SemesterArchiveEntry(
                    id = root.optString("id", f.nameWithoutExtension),
                    label = root.optString("label", f.nameWithoutExtension),
                    savedAtMillis = root.optLong("savedAtMillis", f.lastModified()),
                    entryCount = root.optInt("entryCount", 0),
                    formativeCount = root.optInt("formativeCount", 0),
                    payloadJson = root.optString("payloadJson")
                )
            }.getOrNull()
        }.sortedByDescending { it.savedAtMillis }
    }

    suspend fun saveArchive(userId: String, label: String, snapshot: GradebookSnapshot): Result<SemesterArchiveEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val id = "arc_${System.currentTimeMillis()}"
                val payload = GradebookStore.encodeToJson(snapshot)
                val entry = SemesterArchiveEntry(
                    id = id,
                    label = label.trim().ifBlank { "Arsip ${snapshot.subject}" },
                    savedAtMillis = System.currentTimeMillis(),
                    entryCount = snapshot.entries.size,
                    formativeCount = snapshot.dailyFormatives.size,
                    payloadJson = payload
                )
                val wrapper = JSONObject().apply {
                    put("id", entry.id)
                    put("label", entry.label)
                    put("savedAtMillis", entry.savedAtMillis)
                    put("entryCount", entry.entryCount)
                    put("formativeCount", entry.formativeCount)
                    put("payloadJson", entry.payloadJson)
                }.toString()
                File(dir(userId), "$id.json").writeText(wrapper, Charsets.UTF_8)
                entry
            }
        }

    suspend fun deleteArchive(userId: String, archiveId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val safe = archiveId.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
            val f = File(dir(userId), "$safe.json")
            if (f.exists()) f.delete()
            Unit
        }
    }
}

object DailyFormativeCsvParser {
    /**
     * Parses simple CSV lines: Nama,Nilai (supports comma or semicolon delimiter, optional header).
     */
    fun parseToRecord(
        rawCsv: String,
        title: String,
        dateIso: String,
        className: String,
        category: FormativeCategory
    ): DailyFormativeRecord {
        val scores = mutableMapOf<String, Double>()
        rawCsv.lineSequence().forEach { line ->
            val trimmed = line.trim().removePrefix("\uFEFF")
            if (trimmed.isEmpty()) return@forEach
            val sep = if (trimmed.count { it == ';' } > trimmed.count { it == ',' }) ';' else ','
            val cols = trimmed.split(sep).map { it.trim().trim('"') }
            if (cols.size < 2) return@forEach
            val name = cols[0]
            val valNum = cols[1].replace(",", ".").toDoubleOrNull() ?: return@forEach
            if (name.equals("nama", ignoreCase = true) || name.equals("name", ignoreCase = true)) return@forEach
            if (name.isNotBlank()) scores[name.take(80)] = valNum.coerceIn(0.0, 100.0)
        }
        return DailyFormativeRecord(
            id = "frm_${System.currentTimeMillis()}",
            title = title.trim().ifBlank { "${category.label} (Impor)" },
            dateIso = dateIso,
            className = className,
            category = category,
            note = "Diimpor dari CSV (${scores.size} siswa)",
            scores = scores
        )
    }
}
