package com.example.data.repository

import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceStatus
import com.example.data.model.DayOfWeekId
import com.example.data.model.TeachingScheduleSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ScheduleAttendanceSnapshot(
    val slots: List<TeachingScheduleSlot> = emptyList(),
    val attendance: List<AttendanceEntryItem> = emptyList()
)

class ScheduleAttendanceStore(private val rootFilesDir: File) {

    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun userFile(userId: String): File {
        val dir = File(rootFilesDir, "schedule_attendance")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeUid(userId)}.json")
    }

    suspend fun load(userId: String): ScheduleAttendanceSnapshot = withContext(Dispatchers.IO) {
        val file = userFile(userId)
        if (!file.exists()) return@withContext ScheduleAttendanceSnapshot()
        runCatching { decodeFromJson(file.readText(Charsets.UTF_8)) }.getOrDefault(ScheduleAttendanceSnapshot())
    }

    suspend fun save(userId: String, snapshot: ScheduleAttendanceSnapshot): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                userFile(userId).writeText(encodeToJson(snapshot), Charsets.UTF_8)
            }
        }

    companion object {
        fun encodeToJson(snapshot: ScheduleAttendanceSnapshot): String {
            val slotsArr = JSONArray()
            snapshot.slots.forEach { s ->
                slotsArr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("day", s.day.name)
                        put("periodLabel", s.periodLabel)
                        put("timeRange", s.timeRange)
                        put("subject", s.subject)
                        put("className", s.className)
                        put("room", s.room)
                        put("note", s.note)
                    }
                )
            }
            val attArr = JSONArray()
            snapshot.attendance.forEach { a ->
                attArr.put(
                    JSONObject().apply {
                        put("id", a.id)
                        put("dateIso", a.dateIso)
                        put("studentName", a.studentName)
                        put("nisn", a.nisn)
                        put("className", a.className)
                        put("status", a.status.name)
                        put("note", a.note)
                        put("nis", a.nis)
                        put("checkInTime", a.checkInTime)
                        put("verifyMethod", a.verifyMethod)
                        put("parentNotified", a.parentNotified)
                    }
                )
            }
            return JSONObject().apply {
                put("slots", slotsArr)
                put("attendance", attArr)
            }.toString()
        }

        fun decodeFromJson(raw: String): ScheduleAttendanceSnapshot {
            if (raw.isBlank()) return ScheduleAttendanceSnapshot()
            val root = JSONObject(raw)
            val slotsArr = root.optJSONArray("slots")
            val slots = buildList {
                if (slotsArr != null) {
                    for (i in 0 until slotsArr.length()) {
                        val o = slotsArr.optJSONObject(i) ?: continue
                        val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val subject = o.optString("subject").takeIf { it.isNotBlank() } ?: continue
                        add(
                            TeachingScheduleSlot(
                                id = id,
                                day = DayOfWeekId.fromRaw(o.optString("day")),
                                periodLabel = o.optString("periodLabel", "JP 1-2").take(30),
                                timeRange = o.optString("timeRange", "07:00 - 08:20").take(30),
                                subject = subject.take(60),
                                className = o.optString("className", "Kelas 7A").take(40),
                                room = o.optString("room").take(30),
                                note = o.optString("note").take(140)
                            )
                        )
                    }
                }
            }
            val attArr = root.optJSONArray("attendance")
            val att = buildList {
                if (attArr != null) {
                    for (i in 0 until attArr.length()) {
                        val o = attArr.optJSONObject(i) ?: continue
                        val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val name = o.optString("studentName").takeIf { it.isNotBlank() } ?: continue
                        add(
                            AttendanceEntryItem(
                                id = id,
                                dateIso = o.optString("dateIso", CalendarDateUtils.todayIso()).take(16),
                                studentName = name.take(80),
                                nisn = o.optString("nisn").take(24),
                                className = o.optString("className", "Kelas 7A").take(40),
                                status = AttendanceStatus.fromRaw(o.optString("status")),
                                note = o.optString("note").take(140),
                                nis = o.optString("nis").take(24),
                                checkInTime = o.optString("checkInTime").take(16),
                                verifyMethod = o.optString("verifyMethod", "MANUAL").take(20),
                                parentNotified = o.optBoolean("parentNotified", false)
                            )
                        )
                    }
                }
            }
            return ScheduleAttendanceSnapshot(slots = slots, attendance = att)
        }
    }
}
