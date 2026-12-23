package com.example.data.repository

import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.HabitKey
import com.example.data.model.StudentHabitEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SevenHabitsStore(private val rootFilesDir: File) {

    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun userFile(userId: String): File {
        val dir = File(rootFilesDir, "seven_habits")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeUid(userId)}.json")
    }

    suspend fun loadEntries(userId: String): List<StudentHabitEntry> = withContext(Dispatchers.IO) {
        val file = userFile(userId)
        if (!file.exists()) return@withContext emptyList()
        runCatching { decodeFromJson(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
    }

    suspend fun saveEntries(userId: String, entries: List<StudentHabitEntry>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                userFile(userId).writeText(encodeToJson(entries), Charsets.UTF_8)
            }
        }

    companion object {
        fun encodeToJson(entries: List<StudentHabitEntry>): String {
            val arr = JSONArray()
            entries.forEach { entry ->
                val habitsArr = JSONArray()
                entry.completedHabits.forEach { habitsArr.put(it.name) }
                val obj = JSONObject().apply {
                    put("id", entry.id)
                    put("studentName", entry.studentName)
                    put("nisn", entry.nisn)
                    put("className", entry.className)
                    put("dateIso", entry.dateIso)
                    put("completedHabits", habitsArr)
                    put("reflectionNote", entry.reflectionNote)
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        fun decodeFromJson(raw: String): List<StudentHabitEntry> {
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("studentName").takeIf { it.isNotBlank() } ?: continue
                    val habitsArr = obj.optJSONArray("completedHabits")
                    val habits = buildSet {
                        if (habitsArr != null) {
                            for (j in 0 until habitsArr.length()) {
                                HabitKey.fromRaw(habitsArr.optString(j))?.let(::add)
                            }
                        }
                    }
                    add(
                        StudentHabitEntry(
                            id = id,
                            studentName = name.take(80),
                            nisn = obj.optString("nisn").take(24),
                            className = obj.optString("className", "Kelas 7A").take(40),
                            dateIso = obj.optString("dateIso", CalendarDateUtils.todayIso()).take(16),
                            completedHabits = habits,
                            reflectionNote = obj.optString("reflectionNote").take(200)
                        )
                    )
                }
            }
        }
    }
}
