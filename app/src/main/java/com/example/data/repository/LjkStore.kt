package com.example.data.repository

import com.example.data.model.EnrichmentOverride
import com.example.data.model.GradeColumnKey
import com.example.data.model.LjkAnswerKey
import com.example.data.model.LjkExamSession
import com.example.data.model.LjkMatrixLabelMode
import com.example.data.model.LjkPresets
import com.example.data.model.LjkScoringMode
import com.example.data.model.LjkSnapshot
import com.example.data.model.LjkStudentCorrection
import com.example.data.model.LjkTemplate
import com.example.data.model.RemedialOverride
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LjkStore(private val filesDir: File) {

    private fun fileFor(userId: String): File {
        val safe = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val dir = File(filesDir, "ljk_store")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$safe.json")
    }

    suspend fun load(userId: String): LjkSnapshot = withContext(Dispatchers.IO) {
        val f = fileFor(userId)
        if (!f.exists()) return@withContext LjkSnapshot()
        runCatching { decode(f.readText()) }.getOrElse { LjkSnapshot() }
    }

    suspend fun save(userId: String, snapshot: LjkSnapshot) = withContext(Dispatchers.IO) {
        runCatching { fileFor(userId).writeText(encode(snapshot)) }
    }

    private fun encode(snapshot: LjkSnapshot): String {
        val root = JSONObject()
        root.put("activeSessionId", snapshot.activeSessionId)
        val arr = JSONArray()
        snapshot.sessions.forEach { s ->
            arr.put(encodeSession(s))
        }
        root.put("sessions", arr)
        return root.toString()
    }

    private fun encodeSession(s: LjkExamSession): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("createdAtMillis", s.createdAtMillis)
        if (s.lastSyncedAtMillis != null) put("lastSyncedAtMillis", s.lastSyncedAtMillis)
        put("template", encodeTemplate(s.template))
        put("answerKey", encodeAnswerKey(s.answerKey))
        put("enrichmentThreshold", s.enrichmentThreshold)
        put("remedialOverrides", JSONObject().apply {
            s.remedialOverrides.forEach { (k, ov) ->
                put(k, JSONObject().apply {
                    put("weak", ov.weakTopicOrTp)
                    put("method", ov.remedialMethod)
                    if (ov.remedialScore != null) put("score", ov.remedialScore)
                })
            }
        })
        put("enrichmentOverrides", JSONObject().apply {
            s.enrichmentOverrides.forEach { (k, ov) ->
                put(k, JSONObject().apply {
                    put("activity", ov.enrichmentActivity)
                    put("product", ov.productResult)
                    put("note", ov.teacherNote)
                })
            }
        })
        val corrArr = JSONArray()
        s.corrections.forEach { corrArr.put(encodeCorrection(it)) }
        put("corrections", corrArr)
    }

    private fun encodeTemplate(t: LjkTemplate): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("examTitle", t.examTitle)
        put("academicYear", t.academicYear)
        put("subject", t.subject)
        put("className", t.className)
        put("targetColumn", t.targetColumn.name)
        put("pgCount", t.pgCount)
        put("pgOptionsCount", t.pgOptionsCount)
        put("pgWeightPoints", t.pgWeightPoints)
        put("complexCount", t.complexCount)
        put("complexOptionsCount", t.complexOptionsCount)
        put("complexWeightPoints", t.complexWeightPoints)
        put("complexScoringMode", t.complexScoringMode.name)
        put("matrixCount", t.matrixCount)
        put("matrixSubItems", t.matrixSubItems)
        put("matrixLabelMode", t.matrixLabelMode.name)
        put("matrixWeightPoints", t.matrixWeightPoints)
        put("matrixScoringMode", t.matrixScoringMode.name)
        put("essayCount", t.essayCount)
        put("essayWeightPoints", t.essayWeightPoints)
        put("headerNotes", t.headerNotes)
        val subs = JSONArray()
        t.subjectChoices.forEach { subs.put(it) }
        put("subjectChoices", subs)
    }

    private fun encodeAnswerKey(k: LjkAnswerKey): JSONObject = JSONObject().apply {
        put("pg", JSONObject().apply { k.pg.forEach { (q, v) -> put(q.toString(), v) } })
        put("complex", JSONObject().apply {
            k.complex.forEach { (q, set) ->
                put(q.toString(), JSONArray().apply { set.sorted().forEach { put(it) } })
            }
        })
        put("matrix", JSONObject().apply {
            k.matrix.forEach { (q, row) ->
                put(q.toString(), JSONObject().apply { row.forEach { (s, v) -> put(s.toString(), v) } })
            }
        })
        put("essayMax", JSONObject().apply {
            k.essayMaxPerQuestion.forEach { (q, v) -> put(q.toString(), v) }
        })
    }

    private fun encodeCorrection(c: LjkStudentCorrection): JSONObject = JSONObject().apply {
        put("id", c.id)
        put("studentName", c.studentName)
        put("nisn", c.nisn)
        put("className", c.className)
        put("participantNumber", c.participantNumber)
        put("detectedSubject", c.detectedSubject)
        put("pgAnswers", JSONObject().apply { c.pgAnswers.forEach { (q, v) -> put(q.toString(), v) } })
        put("complexAnswers", JSONObject().apply {
            c.complexAnswers.forEach { (q, set) ->
                put(q.toString(), JSONArray().apply { set.sorted().forEach { put(it) } })
            }
        })
        put("matrixAnswers", JSONObject().apply {
            c.matrixAnswers.forEach { (q, row) ->
                put(q.toString(), JSONObject().apply { row.forEach { (s, v) -> put(s.toString(), v) } })
            }
        })
        put("essayScores", JSONObject().apply { c.essayScores.forEach { (q, v) -> put(q.toString(), v) } })
        put("flaggedQuestions", JSONArray().apply { c.flaggedQuestions.forEach { put(it) } })
        put("scanSourceLabel", c.scanSourceLabel)
        put("verifiedByTeacher", c.verifiedByTeacher)
        put("note", c.note)
        put("updatedAtMillis", c.updatedAtMillis)
    }

    private fun decode(raw: String): LjkSnapshot {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("sessions") ?: JSONArray()
        val sessions = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(decodeSession(obj))
            }
        }
        if (sessions.isEmpty()) return LjkSnapshot()
        val activeId = root.optString("activeSessionId", sessions.first().id)
        return LjkSnapshot(sessions = sessions, activeSessionId = activeId)
    }

    private fun decodeSession(obj: JSONObject): LjkExamSession {
        val corrArr = obj.optJSONArray("corrections") ?: JSONArray()
        val corrections = buildList {
            for (i in 0 until corrArr.length()) {
                corrArr.optJSONObject(i)?.let { add(decodeCorrection(it)) }
            }
        }
        val synced = if (obj.has("lastSyncedAtMillis")) obj.optLong("lastSyncedAtMillis") else null
        val remOv = mutableMapOf<String, RemedialOverride>()
        obj.optJSONObject("remedialOverrides")?.let { ro ->
            ro.keys().forEach { k ->
                val item = ro.optJSONObject(k) ?: return@forEach
                val sc = if (item.has("score")) item.optDouble("score") else null
                remOv[k] = RemedialOverride(
                    weakTopicOrTp = item.optString("weak", ""),
                    remedialMethod = item.optString("method", "Bimbingan Individu & Latihan Ulang TP"),
                    remedialScore = sc
                )
            }
        }
        val enrOv = mutableMapOf<String, EnrichmentOverride>()
        obj.optJSONObject("enrichmentOverrides")?.let { eo ->
            eo.keys().forEach { k ->
                val item = eo.optJSONObject(k) ?: return@forEach
                enrOv[k] = EnrichmentOverride(
                    enrichmentActivity = item.optString("activity", "Proyek Mini / Soal HOTS / Tutor Sebaya"),
                    productResult = item.optString("product", ""),
                    teacherNote = item.optString("note", "")
                )
            }
        }
        return LjkExamSession(
            id = obj.optString("id", "ljk_${System.currentTimeMillis()}"),
            template = obj.optJSONObject("template")?.let(::decodeTemplate) ?: LjkPresets.standardAsasTemplate(),
            answerKey = obj.optJSONObject("answerKey")?.let(::decodeAnswerKey) ?: LjkAnswerKey(),
            corrections = corrections,
            enrichmentThreshold = obj.optDouble("enrichmentThreshold", 90.0),
            remedialOverrides = remOv,
            enrichmentOverrides = enrOv,
            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
            lastSyncedAtMillis = synced
        )
    }

    private fun decodeTemplate(o: JSONObject): LjkTemplate {
        val colName = o.optString("targetColumn", GradeColumnKey.SAS.name)
        val col = GradeColumnKey.entries.firstOrNull { it.name == colName } ?: GradeColumnKey.SAS
        val cMode = LjkScoringMode.entries.firstOrNull { it.name == o.optString("complexScoringMode") } ?: LjkScoringMode.PARTIAL
        val mMode = LjkScoringMode.entries.firstOrNull { it.name == o.optString("matrixScoringMode") } ?: LjkScoringMode.PARTIAL
        val lblMode = LjkMatrixLabelMode.entries.firstOrNull { it.name == o.optString("matrixLabelMode") } ?: LjkMatrixLabelMode.BR_STR
        val subsArr = o.optJSONArray("subjectChoices")
        val subs = if (subsArr != null && subsArr.length() > 0) {
            (0 until subsArr.length()).mapNotNull { subsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else LjkPresets.defaultSubjects
        return LjkTemplate(
            id = o.optString("id", "tpl_custom"),
            name = o.optString("name", "LJK Kustom"),
            examTitle = o.optString("examTitle", "ASESMEN SUMATIF AKHIR SEMESTER"),
            academicYear = o.optString("academicYear", "2026/2027"),
            subject = o.optString("subject", "IPA"),
            className = o.optString("className", "Kelas 7A"),
            targetColumn = col,
            pgCount = o.optInt("pgCount", 30).coerceIn(0, 60),
            pgOptionsCount = o.optInt("pgOptionsCount", 4).coerceIn(3, 5),
            pgWeightPoints = o.optDouble("pgWeightPoints", 30.0),
            complexCount = o.optInt("complexCount", 5).coerceIn(0, 20),
            complexOptionsCount = o.optInt("complexOptionsCount", 4).coerceIn(2, 6),
            complexWeightPoints = o.optDouble("complexWeightPoints", 20.0),
            complexScoringMode = cMode,
            matrixCount = o.optInt("matrixCount", 5).coerceIn(0, 20),
            matrixSubItems = o.optInt("matrixSubItems", 4).coerceIn(1, 6),
            matrixLabelMode = lblMode,
            matrixWeightPoints = o.optDouble("matrixWeightPoints", 20.0),
            matrixScoringMode = mMode,
            essayCount = o.optInt("essayCount", 5).coerceIn(0, 15),
            essayWeightPoints = o.optDouble("essayWeightPoints", 30.0),
            subjectChoices = subs,
            headerNotes = o.optString("headerNotes", "")
        )
    }

    private fun decodeAnswerKey(o: JSONObject): LjkAnswerKey {
        val pg = mutableMapOf<Int, String>()
        o.optJSONObject("pg")?.let { p ->
            p.keys().forEach { k -> k.toIntOrNull()?.let { q -> pg[q] = p.optString(k) } }
        }
        val complex = mutableMapOf<Int, Set<Int>>()
        o.optJSONObject("complex")?.let { c ->
            c.keys().forEach { k ->
                val q = k.toIntOrNull() ?: return@forEach
                val arr = c.optJSONArray(k) ?: return@forEach
                complex[q] = (0 until arr.length()).mapNotNull { arr.optInt(it).takeIf { n -> n > 0 } }.toSet()
            }
        }
        val matrix = mutableMapOf<Int, Map<Int, String>>()
        o.optJSONObject("matrix")?.let { m ->
            m.keys().forEach { k ->
                val q = k.toIntOrNull() ?: return@forEach
                val rowObj = m.optJSONObject(k) ?: return@forEach
                val row = mutableMapOf<Int, String>()
                rowObj.keys().forEach { sk -> sk.toIntOrNull()?.let { si -> row[si] = rowObj.optString(sk) } }
                matrix[q] = row
            }
        }
        val essayMax = mutableMapOf<Int, Double>()
        o.optJSONObject("essayMax")?.let { e ->
            e.keys().forEach { k -> k.toIntOrNull()?.let { q -> essayMax[q] = e.optDouble(k, 0.0) } }
        }
        return LjkAnswerKey(pg = pg, complex = complex, matrix = matrix, essayMaxPerQuestion = essayMax)
    }

    private fun decodeCorrection(o: JSONObject): LjkStudentCorrection {
        val pg = mutableMapOf<Int, String>()
        o.optJSONObject("pgAnswers")?.let { p ->
            p.keys().forEach { k -> k.toIntOrNull()?.let { q -> pg[q] = p.optString(k) } }
        }
        val complex = mutableMapOf<Int, Set<Int>>()
        o.optJSONObject("complexAnswers")?.let { c ->
            c.keys().forEach { k ->
                val q = k.toIntOrNull() ?: return@forEach
                val arr = c.optJSONArray(k) ?: return@forEach
                complex[q] = (0 until arr.length()).mapNotNull { arr.optInt(it).takeIf { n -> n > 0 } }.toSet()
            }
        }
        val matrix = mutableMapOf<Int, Map<Int, String>>()
        o.optJSONObject("matrixAnswers")?.let { m ->
            m.keys().forEach { k ->
                val q = k.toIntOrNull() ?: return@forEach
                val rowObj = m.optJSONObject(k) ?: return@forEach
                val row = mutableMapOf<Int, String>()
                rowObj.keys().forEach { sk -> sk.toIntOrNull()?.let { si -> row[si] = rowObj.optString(sk) } }
                matrix[q] = row
            }
        }
        val essay = mutableMapOf<Int, Double>()
        o.optJSONObject("essayScores")?.let { e ->
            e.keys().forEach { k -> k.toIntOrNull()?.let { q -> essay[q] = e.optDouble(k, 0.0) } }
        }
        val flagsArr = o.optJSONArray("flaggedQuestions") ?: JSONArray()
        val flags = (0 until flagsArr.length()).mapNotNull { flagsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        return LjkStudentCorrection(
            id = o.optString("id", "corr_${System.currentTimeMillis()}"),
            studentName = o.optString("studentName", "Siswa"),
            nisn = o.optString("nisn", ""),
            className = o.optString("className", ""),
            participantNumber = o.optString("participantNumber", ""),
            detectedSubject = o.optString("detectedSubject", ""),
            pgAnswers = pg,
            complexAnswers = complex,
            matrixAnswers = matrix,
            essayScores = essay,
            flaggedQuestions = flags,
            scanSourceLabel = o.optString("scanSourceLabel", "Manual"),
            verifiedByTeacher = o.optBoolean("verifiedByTeacher", false),
            note = o.optString("note", ""),
            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }
}
