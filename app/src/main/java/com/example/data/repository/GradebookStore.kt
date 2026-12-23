package com.example.data.repository

import com.example.data.model.GradebookEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class GradebookSnapshot(
    val subject: String = "IPA",
    val className: String = "Kelas 7A",
    val kktpThreshold: Double = 75.0,
    val entries: List<GradebookEntry> = emptyList()
)

class GradebookStore(private val rootFilesDir: File) {

    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun userFile(userId: String): File {
        val dir = File(rootFilesDir, "gradebook_kktp")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeUid(userId)}.json")
    }

    suspend fun load(userId: String): GradebookSnapshot = withContext(Dispatchers.IO) {
        val file = userFile(userId)
        if (!file.exists()) return@withContext GradebookSnapshot()
        runCatching { decodeFromJson(file.readText(Charsets.UTF_8)) }.getOrDefault(GradebookSnapshot())
    }

    suspend fun save(userId: String, snapshot: GradebookSnapshot): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                userFile(userId).writeText(encodeToJson(snapshot), Charsets.UTF_8)
            }
        }

    companion object {
        fun encodeToJson(snapshot: GradebookSnapshot): String {
            val arr = JSONArray()
            snapshot.entries.forEach { e ->
                arr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("studentName", e.studentName)
                        put("nisn", e.nisn)
                        put("className", e.className)
                        put("subject", e.subject)
                        put("formativeScore", e.formativeScore)
                        put("summativeScore", e.summativeScore)
                        put("projectScore", e.projectScore)
                        put("note", e.note)
                    }
                )
            }
            return JSONObject().apply {
                put("subject", snapshot.subject)
                put("className", snapshot.className)
                put("kktpThreshold", snapshot.kktpThreshold)
                put("entries", arr)
            }.toString()
        }

        fun decodeFromJson(raw: String): GradebookSnapshot {
            if (raw.isBlank()) return GradebookSnapshot()
            val root = JSONObject(raw)
            val arr = root.optJSONArray("entries")
            val entries = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val name = obj.optString("studentName").takeIf { it.isNotBlank() } ?: continue
                        add(
                            GradebookEntry(
                                id = id,
                                studentName = name.take(80),
                                nisn = obj.optString("nisn").take(24),
                                className = obj.optString("className", "Kelas 7A").take(40),
                                subject = obj.optString("subject", "IPA").take(60),
                                formativeScore = obj.optDouble("formativeScore", 0.0).coerceIn(0.0, 100.0),
                                summativeScore = obj.optDouble("summativeScore", 0.0).coerceIn(0.0, 100.0),
                                projectScore = obj.optDouble("projectScore", 0.0).coerceIn(0.0, 100.0),
                                note = obj.optString("note").take(200)
                            )
                        )
                    }
                }
            }
            return GradebookSnapshot(
                subject = root.optString("subject", "IPA").take(60),
                className = root.optString("className", "Kelas 7A").take(40),
                kktpThreshold = root.optDouble("kktpThreshold", 75.0).coerceIn(50.0, 95.0),
                entries = entries
            )
        }
    }
}
