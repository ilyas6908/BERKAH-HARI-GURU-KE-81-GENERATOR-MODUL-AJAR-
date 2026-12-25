package com.example.data.repository

import com.example.data.model.BellPeriodConfig
import com.example.data.model.BellPeriodType
import com.example.data.model.DayOfWeekId
import com.example.data.model.MasterScheduleEntry
import com.example.data.model.TeacherUnavailability
import com.example.data.model.TeachingLoadItem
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
        fromJsonString(f.readText(Charsets.UTF_8))
    }

    suspend fun save(userId: String, snapshot: WakaAcademicSnapshot) = withContext(Dispatchers.IO) {
        fileFor(userId).writeText(toJsonString(snapshot), Charsets.UTF_8)
    }

    companion object {
        fun fromJsonString(raw: String): WakaAcademicSnapshot = runCatching {
            val root = JSONObject(raw)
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
                            jpCount = o.optInt("jpCount", 1).coerceIn(1, 6),
                            locked = o.optBoolean("locked", false)
                        )
                    )
                }
            }

            val loadsArr = root.optJSONArray("teachingLoads") ?: JSONArray()
            val loads = buildList {
                for (i in 0 until loadsArr.length()) {
                    val o = loadsArr.optJSONObject(i) ?: continue
                    add(
                        TeachingLoadItem(
                            id = o.optString("id", "ld_$i"),
                            teacherName = o.optString("teacherName"),
                            subject = o.optString("subject"),
                            className = o.optString("className"),
                            totalJpPerWeek = o.optInt("totalJpPerWeek", 2).coerceIn(1, 20),
                            blockSize = o.optInt("blockSize", 2).coerceIn(1, 4),
                            preferredRoom = o.optString("preferredRoom")
                        )
                    )
                }
            }

            val uaArr = root.optJSONArray("unavailabilities") ?: JSONArray()
            val unavailabilities = buildList {
                for (i in 0 until uaArr.length()) {
                    val o = uaArr.optJSONObject(i) ?: continue
                    add(
                        TeacherUnavailability(
                            id = o.optString("id", "ua_$i"),
                            teacherName = o.optString("teacherName"),
                            day = DayOfWeekId.fromRaw(o.optString("day")),
                            periodNumber = o.optInt("periodNumber", 0).coerceIn(0, 12)
                        )
                    )
                }
            }

            WakaAcademicSnapshot(
                bellStartHm = root.optString("bellStartHm", "07:00"),
                lessonMinutes = root.optInt("lessonMinutes", 40).coerceIn(20, 60),
                fridayStartHm = root.optString("fridayStartHm", "07:00"),
                fridayLessonMinutes = root.optInt("fridayLessonMinutes", 35).coerceIn(20, 60),
                fridayTotalPeriods = root.optInt("fridayTotalPeriods", 5).coerceIn(3, 12),
                fridayBreakAfter = root.optInt("fridayBreakAfter", 2),
                fridayBreakMinutes = root.optInt("fridayBreakMinutes", 15),
                saturdayStartHm = root.optString("saturdayStartHm", "07:00"),
                saturdayLessonMinutes = root.optInt("saturdayLessonMinutes", 35).coerceIn(20, 60),
                saturdayTotalPeriods = root.optInt("saturdayTotalPeriods", 6).coerceIn(3, 12),
                saturdayBreakAfter = root.optInt("saturdayBreakAfter", 3),
                saturdayBreakMinutes = root.optInt("saturdayBreakMinutes", 15),
                ramadanModeEnabled = root.optBoolean("ramadanModeEnabled", false),
                ramadanStartHm = root.optString("ramadanStartHm", "07:30"),
                ramadanLessonMinutes = root.optInt("ramadanLessonMinutes", 30).coerceIn(20, 45),
                ramadanBreakMinutes = root.optInt("ramadanBreakMinutes", 15),
                fiveDayWeek = root.optBoolean("fiveDayWeek", false),
                totalPeriods = root.optInt("totalPeriods", 8).coerceIn(4, 12),
                break1After = root.optInt("break1After", 4),
                break1Minutes = root.optInt("break1Minutes", 15),
                break2After = root.optInt("break2After", 6),
                break2Minutes = root.optInt("break2Minutes", 15),
                includeMondayCeremony = root.optBoolean("includeMondayCeremony", true),
                bellPeriods = bells,
                classesList = classes,
                entries = entries,
                teachingLoads = loads,
                unavailabilities = unavailabilities,
                minJtmWarning = root.optInt("minJtmWarning", 24).coerceIn(1, 48),
                maxJtmWarning = root.optInt("maxJtmWarning", 40).coerceIn(12, 60),
                semesterWeeksTarget = root.optInt("semesterWeeksTarget", 16).coerceIn(1, 24),
                teachingAlarmEnabled = root.optBoolean("teachingAlarmEnabled", false),
                teachingAlarmMinutesBefore = root.optInt("teachingAlarmMinutesBefore", 10).coerceIn(1, 60),
                teachingAlarmTeacherName = root.optString("teachingAlarmTeacherName"),
                bellChangeAlarmEnabled = root.optBoolean("bellChangeAlarmEnabled", false),
                skNumber = root.optString("skNumber"),
                lastSyncedTeacherName = root.optString("lastSyncedTeacherName"),
                lastSyncedAtMillis = root.optLong("lastSyncedAtMillis", 0L),
                lastCloudSyncAtMillis = root.optLong("lastCloudSyncAtMillis", 0L)
            )
        }.getOrElse { WakaAcademicSnapshot() }

        fun toJsonString(snapshot: WakaAcademicSnapshot): String {
            val root = JSONObject().apply {
                put("bellStartHm", snapshot.bellStartHm)
                put("lessonMinutes", snapshot.lessonMinutes)
                put("fridayStartHm", snapshot.fridayStartHm)
                put("fridayLessonMinutes", snapshot.fridayLessonMinutes)
                put("fridayTotalPeriods", snapshot.fridayTotalPeriods)
                put("fridayBreakAfter", snapshot.fridayBreakAfter)
                put("fridayBreakMinutes", snapshot.fridayBreakMinutes)
                put("saturdayStartHm", snapshot.saturdayStartHm)
                put("saturdayLessonMinutes", snapshot.saturdayLessonMinutes)
                put("saturdayTotalPeriods", snapshot.saturdayTotalPeriods)
                put("saturdayBreakAfter", snapshot.saturdayBreakAfter)
                put("saturdayBreakMinutes", snapshot.saturdayBreakMinutes)
                put("ramadanModeEnabled", snapshot.ramadanModeEnabled)
                put("ramadanStartHm", snapshot.ramadanStartHm)
                put("ramadanLessonMinutes", snapshot.ramadanLessonMinutes)
                put("ramadanBreakMinutes", snapshot.ramadanBreakMinutes)
                put("fiveDayWeek", snapshot.fiveDayWeek)
                put("totalPeriods", snapshot.totalPeriods)
                put("break1After", snapshot.break1After)
                put("break1Minutes", snapshot.break1Minutes)
                put("break2After", snapshot.break2After)
                put("break2Minutes", snapshot.break2Minutes)
                put("includeMondayCeremony", snapshot.includeMondayCeremony)
                put("minJtmWarning", snapshot.minJtmWarning)
                put("maxJtmWarning", snapshot.maxJtmWarning)
                put("semesterWeeksTarget", snapshot.semesterWeeksTarget)
                put("teachingAlarmEnabled", snapshot.teachingAlarmEnabled)
                put("teachingAlarmMinutesBefore", snapshot.teachingAlarmMinutesBefore)
                put("teachingAlarmTeacherName", snapshot.teachingAlarmTeacherName)
                put("bellChangeAlarmEnabled", snapshot.bellChangeAlarmEnabled)
                put("skNumber", snapshot.skNumber)
                put("lastSyncedTeacherName", snapshot.lastSyncedTeacherName)
                put("lastSyncedAtMillis", snapshot.lastSyncedAtMillis)
                put("lastCloudSyncAtMillis", snapshot.lastCloudSyncAtMillis)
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
                            put("locked", e.locked)
                        })
                    }
                })
                put("teachingLoads", JSONArray().apply {
                    snapshot.teachingLoads.forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("teacherName", l.teacherName)
                            put("subject", l.subject)
                            put("className", l.className)
                            put("totalJpPerWeek", l.totalJpPerWeek)
                            put("blockSize", l.blockSize)
                            put("preferredRoom", l.preferredRoom)
                        })
                    }
                })
                put("unavailabilities", JSONArray().apply {
                    snapshot.unavailabilities.forEach { u ->
                        put(JSONObject().apply {
                            put("id", u.id)
                            put("teacherName", u.teacherName)
                            put("day", u.day.name)
                            put("periodNumber", u.periodNumber)
                        })
                    }
                })
            }
            return root.toString(2)
        }
    }
}
