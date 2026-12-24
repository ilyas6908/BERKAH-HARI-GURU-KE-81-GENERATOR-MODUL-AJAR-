package com.example.data.repository

import com.example.data.model.BellPeriodConfig
import com.example.data.model.BellPeriodType
import com.example.data.model.DayOfWeekId
import com.example.data.model.MasterScheduleEntry
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class WakaAcademicStore(private val filesDir: File) {
    private fun fileFor(userId: String): File {
        val safe = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        val dir = File(filesDir, "waka_academic").apply { mkdirs() }
        return File(dir, "$safe.json")
    }

    suspend fun load(userId: String): WakaAcademicSnapshot = withContext(Dispatchers.IO) {
        val f = fileFor(userId)
        if (!f.exists()) return@withContext WakaAcademicSnapshot()
        runCatching {
            val root = JSONObject(f.readText(Charsets.UTF_8))
            val bellsArr = root.optJSONArray("bellPeriods")
            val bells = if (bellsArr != null && bellsArr.length() > 0) {
                buildList {
                    for (i in 0 until bellsArr.length()) {
                        val o = bellsArr.optJSONObject(i) ?: continue
                        add(
                            BellPeriodConfig(
                                id = o.optString("id", "bp_$i"),
                                periodNumber = o.optInt("periodNumber", 0),
                                label = o.optString("label"),
                                startHm = o.optString("startHm", "07:00"),
                                endHm = o.optString("endHm", "07:40"),
                                type = BellPeriodType.fromRaw(o.optString("type"))
                            )
                        )
                    }
                }
            } else WakaAcademicEngine.generateBellPeriods()

            val clsArr = root.optJSONArray("classesList")
            val classes = if (clsArr != null && clsArr.length() > 0) {
                buildList { for (i in 0 until clsArr.length()) clsArr.optString(i).takeIf { it.isNotBlank() }?.let(::add) }
            } else listOf("VII-A", "VII-B", "VIII-A", "VIII-B", "IX-A", "IX-B")

            val entArr = root.optJSONArray("entries") ?: JSONArray()
            val entries = buildList {
                for (i in 0 until entArr.length()) {
                    val o = entArr.optJSONObject(i) ?: continue
                    add(
                        MasterScheduleEntry(
                            id = o.optString("id", "ms_$i"),
                            day = DayOfWeekId.fromRaw(o.optString("day")),
                            periodNumber = o.optInt("periodNumber", 1).coerceAtLeast(1),
                            className = o.optString("className"),
                            subject = o.optString("subject"),
                            teacherName = o.optString("teacherName"),
                            room = o.optString("room"),
                            jpCount = o.optInt("jpCount", 1).coerceIn(1, 6)
                        )
                    )
                }
            }
            WakaAcademicSnapshot(
                bellStartHm = root.optString("bellStartHm", "07:00"),
                lessonMinutes = root.optInt("lessonMinutes", 40).coerceIn(25, 60),
                fridayLessonMinutes = root.optInt("fridayLessonMinutes", 35).coerceIn(25, 60),
                totalPeriods = root.optInt("totalPeriods", 8).coerceIn(4, 12),
                break1After = root.optInt("break1After", 4),
                break1Minutes = root.optInt("break1Minutes", 15),
                break2After = root.optInt("break2After", 6),
                break2Minutes = root.optInt("break2Minutes", 15),
                includeMondayCeremony = root.optBoolean("includeMondayCeremony", true),
                bellPeriods = bells,
                classesList = classes,
                entries = entries,
                lastSyncedTeacherName = root.optString("lastSyncedTeacherName"),
                lastSyncedAtMillis = root.optLong("lastSyncedAtMillis", 0L)
            )
        }.getOrElse { WakaAcademicSnapshot() }
    }

    suspend fun save(userId: String, snapshot: WakaAcademicSnapshot) = withContext(Dispatchers.IO) {
        val root = JSONObject().apply {
            put("bellStartHm", snapshot.bellStartHm)
            put("lessonMinutes", snapshot.lessonMinutes)
            put("fridayLessonMinutes", snapshot.fridayLessonMinutes)
            put("totalPeriods", snapshot.totalPeriods)
            put("break1After", snapshot.break1After)
            put("break1Minutes", snapshot.break1Minutes)
            put("break2After", snapshot.break2After)
            put("break2Minutes", snapshot.break2Minutes)
            put("includeMondayCeremony", snapshot.includeMondayCeremony)
            put("lastSyncedTeacherName", snapshot.lastSyncedTeacherName)
            put("lastSyncedAtMillis", snapshot.lastSyncedAtMillis)
            put("bellPeriods", JSONArray().apply {
                snapshot.bellPeriods.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("periodNumber", b.periodNumber)
                        put("label", b.label)
                        put("startHm", b.startHm)
                        put("endHm", b.endHm)
                        put("type", b.type.name)
                    })
                }
            })
            put("classesList", JSONArray().apply {
                snapshot.classesList.forEach { put(it) }
            })
            put("entries", JSONArray().apply {
                snapshot.entries.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("day", e.day.name)
                        put("periodNumber", e.periodNumber)
                        put("className", e.className)
                        put("subject", e.subject)
                        put("teacherName", e.teacherName)
                        put("room", e.room)
                        put("jpCount", e.jpCount)
                    })
                }
            })
        }
        fileFor(userId).writeText(root.toString(2), Charsets.UTF_8)
    }
}
