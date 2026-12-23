package com.example.data.repository

import com.example.data.model.DailyFormativeRecord
import com.example.data.model.FormativeCategory
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookWeights
import com.example.data.model.ScoreCurveConfig
import com.example.data.model.ScoreCurveMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class GradebookSnapshot(
    val subject: String = "IPA",
    val className: String = "Kelas 7A",
    val kktpThreshold: Double = 75.0,
    val weights: GradebookWeights = GradebookWeights(),
    val lastCurveConfig: ScoreCurveConfig = ScoreCurveConfig(),
    val entries: List<GradebookEntry> = emptyList(),
    val dailyFormatives: List<DailyFormativeRecord> = emptyList()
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
                        put("tp1Score", e.tp1Score)
                        put("tp2Score", e.tp2Score)
                        put("tugasScore", e.tugasScore)
                        put("praktikScore", e.praktikScore)
                        put("stsScore", e.stsScore)
                        put("sasScore", e.sasScore)
                        put("remedialScore", e.remedialScore)
                        put("remedialDone", e.remedialDone)
                        if (e.adjustedFinalScore != null) {
                            put("adjustedFinalScore", e.adjustedFinalScore)
                        }
                        put("adjustmentNote", e.adjustmentNote)
                        put("note", e.note)
                    }
                )
            }
            val weightsObj = JSONObject().apply {
                put("formativePct", snapshot.weights.formativePct)
                put("summativePct", snapshot.weights.summativePct)
                put("examPct", snapshot.weights.examPct)
                put("projectPct", snapshot.weights.projectPct)
            }
            val curveObj = JSONObject().apply {
                put("method", snapshot.lastCurveConfig.method.name)
                put("targetMin", snapshot.lastCurveConfig.targetMin)
                put("targetMax", snapshot.lastCurveConfig.targetMax)
                put("fixedAdd", snapshot.lastCurveConfig.fixedAdd)
                put("capMax", snapshot.lastCurveConfig.capMax)
                put("attendanceBonusMax", snapshot.lastCurveConfig.attendanceBonusMax)
                put("habitsBonusMax", snapshot.lastCurveConfig.habitsBonusMax)
                put("reason", snapshot.lastCurveConfig.reason)
            }
            val dfArr = JSONArray()
            snapshot.dailyFormatives.forEach { d ->
                val scoresObj = JSONObject()
                d.scores.forEach { (k, v) -> scoresObj.put(k, v) }
                dfArr.put(
                    JSONObject().apply {
                        put("id", d.id)
                        put("title", d.title)
                        put("dateIso", d.dateIso)
                        put("className", d.className)
                        put("category", d.category.name)
                        put("note", d.note)
                        put("scores", scoresObj)
                    }
                )
            }
            return JSONObject().apply {
                put("subject", snapshot.subject)
                put("className", snapshot.className)
                put("kktpThreshold", snapshot.kktpThreshold)
                put("weights", weightsObj)
                put("lastCurveConfig", curveObj)
                put("entries", arr)
                put("dailyFormatives", dfArr)
            }.toString()
        }

        fun decodeFromJson(raw: String): GradebookSnapshot {
            if (raw.isBlank()) return GradebookSnapshot()
            val root = JSONObject(raw)
            val wObj = root.optJSONObject("weights")
            val weights = if (wObj != null) {
                GradebookWeights(
                    formativePct = wObj.optInt("formativePct", 20).coerceIn(0, 100),
                    summativePct = wObj.optInt("summativePct", 35).coerceIn(0, 100),
                    examPct = wObj.optInt("examPct", 25).coerceIn(0, 100),
                    projectPct = wObj.optInt("projectPct", 20).coerceIn(0, 100)
                )
            } else GradebookWeights()

            val cObj = root.optJSONObject("lastCurveConfig")
            val curveConfig = if (cObj != null) {
                val methodName = cObj.optString("method", ScoreCurveMethod.NONE.name)
                val method = ScoreCurveMethod.entries.firstOrNull { it.name == methodName } ?: ScoreCurveMethod.NONE
                ScoreCurveConfig(
                    method = method,
                    targetMin = cObj.optDouble("targetMin", 72.0).coerceIn(0.0, 99.0),
                    targetMax = cObj.optDouble("targetMax", 95.0).coerceIn(1.0, 100.0),
                    fixedAdd = cObj.optDouble("fixedAdd", 5.0).coerceIn(0.0, 40.0),
                    capMax = cObj.optDouble("capMax", 100.0).coerceIn(50.0, 100.0),
                    attendanceBonusMax = cObj.optDouble("attendanceBonusMax", 3.0).coerceIn(0.0, 15.0),
                    habitsBonusMax = cObj.optDouble("habitsBonusMax", 2.0).coerceIn(0.0, 15.0),
                    reason = cObj.optString("reason", "Penyesuaian hasil asesmen sesuai evaluasi tingkat kesukaran butir soal.").take(300)
                )
            } else ScoreCurveConfig()

            val arr = root.optJSONArray("entries")
            val entries = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val name = obj.optString("studentName").takeIf { it.isNotBlank() } ?: continue
                        val adjusted = if (obj.has("adjustedFinalScore") && !obj.isNull("adjustedFinalScore")) {
                            obj.optDouble("adjustedFinalScore", 0.0).coerceIn(0.0, 100.0)
                        } else null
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
                                tp1Score = obj.optDouble("tp1Score", 0.0).coerceIn(0.0, 100.0),
                                tp2Score = obj.optDouble("tp2Score", 0.0).coerceIn(0.0, 100.0),
                                tugasScore = obj.optDouble("tugasScore", 0.0).coerceIn(0.0, 100.0),
                                praktikScore = obj.optDouble("praktikScore", 0.0).coerceIn(0.0, 100.0),
                                stsScore = obj.optDouble("stsScore", 0.0).coerceIn(0.0, 100.0),
                                sasScore = obj.optDouble("sasScore", 0.0).coerceIn(0.0, 100.0),
                                remedialScore = obj.optDouble("remedialScore", 0.0).coerceIn(0.0, 100.0),
                                remedialDone = obj.optBoolean("remedialDone", false),
                                adjustedFinalScore = adjusted,
                                adjustmentNote = obj.optString("adjustmentNote").take(140),
                                note = obj.optString("note").take(200)
                            )
                        )
                    }
                }
            }
            val dailyFormatives = buildList {
                val dArr = root.optJSONArray("dailyFormatives") ?: return@buildList
                for (i in 0 until dArr.length()) {
                    val o = dArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val cat = FormativeCategory.entries.firstOrNull { it.name == o.optString("category") }
                        ?: FormativeCategory.KUIS
                    val sObj = o.optJSONObject("scores") ?: JSONObject()
                    val map = mutableMapOf<String, Double>()
                    val keys = sObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        map[k] = sObj.optDouble(k, 0.0).coerceIn(0.0, 100.0)
                    }
                    add(
                        DailyFormativeRecord(
                            id = id,
                            title = o.optString("title").take(80),
                            dateIso = o.optString("dateIso").take(20),
                            className = o.optString("className", "Kelas 7A").take(40),
                            category = cat,
                            note = o.optString("note").take(200),
                            scores = map
                        )
                    )
                }
            }
            return GradebookSnapshot(
                subject = root.optString("subject", "IPA").take(60),
                className = root.optString("className", "Kelas 7A").take(40),
                kktpThreshold = root.optDouble("kktpThreshold", 75.0).coerceIn(50.0, 95.0),
                weights = weights,
                lastCurveConfig = curveConfig,
                entries = entries,
                dailyFormatives = dailyFormatives
            )
        }
    }
}
