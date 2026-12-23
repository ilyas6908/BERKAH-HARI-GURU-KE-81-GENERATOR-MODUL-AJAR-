package com.example.data.repository

import com.example.data.model.RosterStudent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class StudentRosterStore(private val rootFilesDir: File) {

    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun userFile(userId: String): File {
        val dir = File(rootFilesDir, "student_roster")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeUid(userId)}.json")
    }

    suspend fun loadStudents(userId: String): List<RosterStudent> = withContext(Dispatchers.IO) {
        val file = userFile(userId)
        if (!file.exists()) return@withContext emptyList()
        runCatching { decodeFromJson(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
    }

    suspend fun saveStudents(userId: String, students: List<RosterStudent>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                userFile(userId).writeText(encodeToJson(students), Charsets.UTF_8)
            }
        }

    companion object {
        fun encodeToJson(students: List<RosterStudent>): String {
            val arr = JSONArray()
            students.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("nisn", s.nisn)
                        put("className", s.className)
                        put("gender", s.gender)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeFromJson(raw: String): List<RosterStudent> {
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    add(
                        RosterStudent(
                            id = id,
                            name = name.take(80),
                            nisn = obj.optString("nisn").take(24),
                            className = obj.optString("className", "Kelas 7A").take(40),
                            gender = obj.optString("gender").take(12)
                        )
                    )
                }
            }
        }
    }
}
