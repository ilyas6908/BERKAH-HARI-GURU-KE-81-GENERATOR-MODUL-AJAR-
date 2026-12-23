package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.model.AnecdotalCategory
import com.example.data.model.AnecdotalNoteItem
import com.example.data.model.AssignmentStatus
import com.example.data.model.AssignmentTrackerItem
import com.example.data.model.DailyAdminSnapshot
import com.example.data.model.DutyAgendaItem
import com.example.data.model.DutyAgendaType
import com.example.data.model.StudentSubmissionState
import com.example.data.model.TeachingJournalItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class DailyAdminStore(private val rootFilesDir: File) {

    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun userFile(userId: String): File {
        val dir = File(rootFilesDir, "daily_admin")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeUid(userId)}.json")
    }

    private fun photosDir(userId: String): File {
        val dir = File(rootFilesDir, "daily_admin_photos/${safeUid(userId)}")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun saveEvidencePhoto(context: Context, userId: String, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Tidak dapat membuka gambar.")
                val original = input.use { BitmapFactory.decodeStream(it) }
                    ?: throw IllegalStateException("Format gambar tidak didukung.")
                val maxSide = 960
                val scale = (maxSide.toFloat() / maxOf(original.width, original.height).coerceAtLeast(1)).coerceAtMost(1f)
                val w = (original.width * scale).toInt().coerceAtLeast(1)
                val h = (original.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale < 1f) Bitmap.createScaledBitmap(original, w, h, true) else original
                val outFile = File(photosDir(userId), "ev_${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 78, fos)
                }
                if (scaled !== original) scaled.recycle()
                original.recycle()
                outFile.absolutePath
            }
        }

    suspend fun load(userId: String): DailyAdminSnapshot = withContext(Dispatchers.IO) {
        val file = userFile(userId)
        if (!file.exists()) return@withContext DailyAdminSnapshot()
        runCatching { decodeFromJson(file.readText(Charsets.UTF_8)) }.getOrDefault(DailyAdminSnapshot())
    }

    suspend fun save(userId: String, snapshot: DailyAdminSnapshot): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                userFile(userId).writeText(encodeToJson(snapshot), Charsets.UTF_8)
            }
        }

    companion object {
        fun encodeToJson(s: DailyAdminSnapshot): String {
            val jArr = JSONArray().apply {
                s.journals.forEach { j ->
                    put(JSONObject().apply {
                        put("id", j.id)
                        put("dateIso", j.dateIso)
                        put("periodLabel", j.periodLabel)
                        put("className", j.className)
                        put("subject", j.subject)
                        put("topic", j.topic)
                        put("learningObjective", j.learningObjective)
                        put("absentSummary", j.absentSummary)
                        put("challengeNote", j.challengeNote)
                        put("reflectionNote", j.reflectionNote)
                        put("photoPath", j.photoPath)
                    })
                }
            }
            val aArr = JSONArray().apply {
                s.anecdotes.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("dateIso", a.dateIso)
                        put("studentName", a.studentName)
                        put("className", a.className)
                        put("category", a.category.name)
                        put("description", a.description)
                        put("followUp", a.followUp)
                    })
                }
            }
            val tArr = JSONArray().apply {
                s.assignments.forEach { t ->
                    val subs = JSONArray().apply {
                        t.submissions.forEach { sub ->
                            put(JSONObject().apply {
                                put("studentName", sub.studentName)
                                put("status", sub.status.name)
                            })
                        }
                    }
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("className", t.className)
                        put("dueDateIso", t.dueDateIso)
                        put("note", t.note)
                        put("submissions", subs)
                    })
                }
            }
            val dArr = JSONArray().apply {
                s.duties.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("dateIso", d.dateIso)
                        put("type", d.type.name)
                        put("title", d.title)
                        put("participantsOrClass", d.participantsOrClass)
                        put("summary", d.summary)
                        put("actionItems", d.actionItems)
                    })
                }
            }
            return JSONObject().apply {
                put("journals", jArr)
                put("anecdotes", aArr)
                put("assignments", tArr)
                put("duties", dArr)
            }.toString()
        }

        fun decodeFromJson(raw: String): DailyAdminSnapshot {
            if (raw.isBlank()) return DailyAdminSnapshot()
            val root = JSONObject(raw)
            val journals = buildList {
                val arr = root.optJSONArray("journals") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        TeachingJournalItem(
                            id = id,
                            dateIso = o.optString("dateIso"),
                            periodLabel = o.optString("periodLabel", "Jam ke 1–2"),
                            className = o.optString("className", "Kelas 7A"),
                            subject = o.optString("subject", "IPA"),
                            topic = o.optString("topic"),
                            learningObjective = o.optString("learningObjective"),
                            absentSummary = o.optString("absentSummary"),
                            challengeNote = o.optString("challengeNote"),
                            reflectionNote = o.optString("reflectionNote"),
                            photoPath = o.optString("photoPath")
                        )
                    )
                }
            }
            val anecdotes = buildList {
                val arr = root.optJSONArray("anecdotes") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val cat = AnecdotalCategory.entries.firstOrNull { it.name == o.optString("category") }
                        ?: AnecdotalCategory.KONSELING
                    add(
                        AnecdotalNoteItem(
                            id = id,
                            dateIso = o.optString("dateIso"),
                            studentName = o.optString("studentName"),
                            className = o.optString("className", "Kelas 7A"),
                            category = cat,
                            description = o.optString("description"),
                            followUp = o.optString("followUp")
                        )
                    )
                }
            }
            val assignments = buildList {
                val arr = root.optJSONArray("assignments") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val subs = buildList {
                        val sArr = o.optJSONArray("submissions") ?: return@buildList
                        for (j in 0 until sArr.length()) {
                            val so = sArr.optJSONObject(j) ?: continue
                            val st = AssignmentStatus.entries.firstOrNull { it.name == so.optString("status") }
                                ?: AssignmentStatus.BELUM
                            add(StudentSubmissionState(so.optString("studentName"), st))
                        }
                    }
                    add(
                        AssignmentTrackerItem(
                            id = id,
                            title = o.optString("title"),
                            className = o.optString("className", "Kelas 7A"),
                            dueDateIso = o.optString("dueDateIso"),
                            note = o.optString("note"),
                            submissions = subs
                        )
                    )
                }
            }
            val duties = buildList {
                val arr = root.optJSONArray("duties") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val type = DutyAgendaType.entries.firstOrNull { it.name == o.optString("type") }
                        ?: DutyAgendaType.PIKET
                    add(
                        DutyAgendaItem(
                            id = id,
                            dateIso = o.optString("dateIso"),
                            type = type,
                            title = o.optString("title"),
                            participantsOrClass = o.optString("participantsOrClass"),
                            summary = o.optString("summary"),
                            actionItems = o.optString("actionItems")
                        )
                    )
                }
            }
            return DailyAdminSnapshot(journals, anecdotes, assignments, duties)
        }
    }
}
