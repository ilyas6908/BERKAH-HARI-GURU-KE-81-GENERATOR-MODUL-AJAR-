package com.example.data.repository

import com.example.data.model.CbtQuestion
import com.example.data.model.CbtQuestionType
import com.example.data.model.CbtSession
import com.example.data.model.CbtSubmission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CbtExamSnapshot(
    val sessions: List<CbtSession> = emptyList(),
    val submissions: List<CbtSubmission> = emptyList()
)

class CbtExamStore(private val rootFilesDir: File) {

    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun userFile(userId: String): File {
        val dir = File(rootFilesDir, "cbt_exams")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeUid(userId)}.json")
    }

    suspend fun load(userId: String): CbtExamSnapshot = withContext(Dispatchers.IO) {
        val f = userFile(userId)
        if (!f.exists()) return@withContext CbtExamSnapshot()
        runCatching { decodeFromJson(f.readText(Charsets.UTF_8)) }.getOrDefault(CbtExamSnapshot())
    }

    suspend fun save(userId: String, snapshot: CbtExamSnapshot): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                userFile(userId).writeText(encodeToJson(snapshot), Charsets.UTF_8)
            }
        }

    companion object {
        fun encodeToJson(s: CbtExamSnapshot): String {
            val sesArr = JSONArray().apply {
                s.sessions.forEach { ses ->
                    val qArr = JSONArray().apply {
                        ses.questions.forEach { q ->
                            put(JSONObject().apply {
                                put("id", q.id)
                                put("type", q.type.name)
                                put("prompt", q.prompt)
                                put("options", JSONArray(q.options))
                                put("correctKey", q.correctKey)
                                put("rubricOrExplanation", q.rubricOrExplanation)
                                put("points", q.points)
                            })
                        }
                    }
                    put(JSONObject().apply {
                        put("id", ses.id)
                        put("title", ses.title)
                        put("subject", ses.subject)
                        put("className", ses.className)
                        put("token", ses.token)
                        put("durationMinutes", ses.durationMinutes)
                        put("maxViolations", ses.maxViolations)
                        put("shuffleQuestions", ses.shuffleQuestions)
                        put("shuffleOptions", ses.shuffleOptions)
                        put("isActive", ses.isActive)
                        put("scheduleText", ses.scheduleText)
                        put("teacherWhatsApp", ses.teacherWhatsApp)
                        put("questions", qArr)
                    })
                }
            }
            val subArr = JSONArray().apply {
                s.submissions.forEach { sub ->
                    put(JSONObject().apply {
                        put("id", sub.id)
                        put("sessionId", sub.sessionId)
                        put("studentName", sub.studentName)
                        put("nisn", sub.nisn)
                        put("className", sub.className)
                        put("answers", JSONObject(sub.answers))
                        put("violationCount", sub.violationCount)
                        put("violationLog", sub.violationLog)
                        put("durationSeconds", sub.durationSeconds)
                        put("submittedAtIso", sub.submittedAtIso)
                        put("manualEssayBonus", sub.manualEssayBonus)
                    })
                }
            }
            return JSONObject().apply {
                put("sessions", sesArr)
                put("submissions", subArr)
            }.toString()
        }

        fun decodeFromJson(raw: String): CbtExamSnapshot {
            if (raw.isBlank()) return CbtExamSnapshot()
            val root = JSONObject(raw)
            val sessions = buildList {
                val arr = root.optJSONArray("sessions") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val qs = buildList {
                        val qa = o.optJSONArray("questions") ?: return@buildList
                        for (j in 0 until qa.length()) {
                            val qo = qa.optJSONObject(j) ?: continue
                            val qid = qo.optString("id").takeIf { it.isNotBlank() } ?: continue
                            val type = CbtQuestionType.entries.firstOrNull { it.name == qo.optString("type") }
                                ?: CbtQuestionType.PG
                            val opts = buildList {
                                val oa = qo.optJSONArray("options") ?: return@buildList
                                for (k in 0 until oa.length()) add(oa.optString(k))
                            }
                            add(
                                CbtQuestion(
                                    id = qid,
                                    type = type,
                                    prompt = qo.optString("prompt"),
                                    options = opts,
                                    correctKey = qo.optString("correctKey"),
                                    rubricOrExplanation = qo.optString("rubricOrExplanation"),
                                    points = qo.optDouble("points", 10.0).coerceAtLeast(1.0)
                                )
                            )
                        }
                    }
                    add(
                        CbtSession(
                            id = id,
                            title = o.optString("title"),
                            subject = o.optString("subject", "IPA"),
                            className = o.optString("className", "Kelas 7A"),
                            token = o.optString("token"),
                            durationMinutes = o.optInt("durationMinutes", 60).coerceIn(5, 240),
                            maxViolations = o.optInt("maxViolations", 3).coerceIn(1, 10),
                            shuffleQuestions = o.optBoolean("shuffleQuestions", true),
                            shuffleOptions = o.optBoolean("shuffleOptions", true),
                            isActive = o.optBoolean("isActive", true),
                            scheduleText = o.optString("scheduleText", "Sesuai Jadwal Sekolah"),
                            teacherWhatsApp = o.optString("teacherWhatsApp", "628315882350"),
                            questions = qs
                        )
                    )
                }
            }
            val subs = buildList {
                val arr = root.optJSONArray("submissions") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val ansObj = o.optJSONObject("answers") ?: JSONObject()
                    val ans = mutableMapOf<String, String>()
                    val keys = ansObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        ans[k] = ansObj.optString(k)
                    }
                    add(
                        CbtSubmission(
                            id = id,
                            sessionId = o.optString("sessionId"),
                            studentName = o.optString("studentName"),
                            nisn = o.optString("nisn"),
                            className = o.optString("className"),
                            answers = ans,
                            violationCount = o.optInt("violationCount", 0),
                            violationLog = o.optString("violationLog"),
                            durationSeconds = o.optInt("durationSeconds", 0),
                            submittedAtIso = o.optString("submittedAtIso"),
                            manualEssayBonus = o.optDouble("manualEssayBonus", 0.0)
                        )
                    )
                }
            }
            return CbtExamSnapshot(sessions, subs)
        }
    }
}
