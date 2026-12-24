package com.example.data.repository

import com.example.data.model.DispositionStatus
import com.example.data.model.MailDispositionEntry
import com.example.data.model.ProSuiteSnapshot
import com.example.data.model.StudentPointEntry
import com.example.data.model.StudentPointType
import com.example.data.model.SubstituteTeacherRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ProSuiteStore(private val filesDir: File) {
    private fun fileFor(userId: String): File {
        val safe = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        val dir = File(filesDir, "pro_suite").apply { mkdirs() }
        return File(dir, "$safe.json")
    }

    suspend fun load(userId: String): ProSuiteSnapshot = withContext(Dispatchers.IO) {
        val f = fileFor(userId)
        if (!f.exists()) return@withContext ProSuiteSnapshot()
        runCatching {
            val root = JSONObject(f.readText(Charsets.UTF_8))
            val bkArr = root.optJSONArray("bkPoints") ?: JSONArray()
            val bkList = buildList {
                for (i in 0 until bkArr.length()) {
                    val o = bkArr.optJSONObject(i) ?: continue
                    add(
                        StudentPointEntry(
                            id = o.optString("id", "bk_$i"),
                            studentName = o.optString("studentName"),
                            nis = o.optString("nis"),
                            className = o.optString("className"),
                            dateIso = o.optString("dateIso"),
                            type = StudentPointType.fromRaw(o.optString("type")),
                            category = o.optString("category", "Umum"),
                            points = o.optInt("points", 10),
                            description = o.optString("description"),
                            handlerNote = o.optString("handlerNote"),
                            parentContacted = o.optBoolean("parentContacted", false)
                        )
                    )
                }
            }
            val dispArr = root.optJSONArray("dispositions") ?: JSONArray()
            val dispList = buildList {
                for (i in 0 until dispArr.length()) {
                    val o = dispArr.optJSONObject(i) ?: continue
                    add(
                        MailDispositionEntry(
                            id = o.optString("id", "dsp_$i"),
                            mailNumber = o.optString("mailNumber"),
                            sender = o.optString("sender"),
                            subject = o.optString("subject"),
                            receivedDateIso = o.optString("receivedDateIso"),
                            targetRole = o.optString("targetRole", "Waka Kurikulum"),
                            instruction = o.optString("instruction"),
                            status = DispositionStatus.fromRaw(o.optString("status")),
                            notes = o.optString("notes"),
                            updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                        )
                    )
                }
            }
            val subArr = root.optJSONArray("substitutes") ?: JSONArray()
            val subList = buildList {
                for (i in 0 until subArr.length()) {
                    val o = subArr.optJSONObject(i) ?: continue
                    add(
                        SubstituteTeacherRecord(
                            id = o.optString("id", "sub_$i"),
                            dateIso = o.optString("dateIso"),
                            absentTeacher = o.optString("absentTeacher"),
                            reason = o.optString("reason"),
                            dayLabel = o.optString("dayLabel", "Senin"),
                            periodLabel = o.optString("periodLabel", "Jam 1–2"),
                            subject = o.optString("subject"),
                            className = o.optString("className"),
                            substituteTeacher = o.optString("substituteTeacher"),
                            jpCount = o.optInt("jpCount", 2),
                            notifiedWa = o.optBoolean("notifiedWa", false)
                        )
                    )
                }
            }
            ProSuiteSnapshot(
                bkPoints = bkList,
                dispositions = dispList,
                outgoingMailSeq = root.optInt("outgoingMailSeq", 1).coerceAtLeast(1),
                outgoingMailPrefix = root.optString("outgoingMailPrefix", "421.3"),
                substitutes = subList,
                dailyReminderEnabled = root.optBoolean("dailyReminderEnabled", false),
                dailyReminderHm = root.optString("dailyReminderHm", "14:00"),
                fridayRecapEnabled = root.optBoolean("fridayRecapEnabled", false),
                lastEncryptedBackupAt = root.optLong("lastEncryptedBackupAt", 0L),
                backupReminderIntervalDays = root.optInt("backupReminderIntervalDays", 0).coerceIn(0, 90)
            )
        }.getOrElse { ProSuiteSnapshot() }
    }

    suspend fun save(userId: String, snapshot: ProSuiteSnapshot) = withContext(Dispatchers.IO) {
        val root = JSONObject().apply {
            put("outgoingMailSeq", snapshot.outgoingMailSeq)
            put("outgoingMailPrefix", snapshot.outgoingMailPrefix)
            put("dailyReminderEnabled", snapshot.dailyReminderEnabled)
            put("dailyReminderHm", snapshot.dailyReminderHm)
            put("fridayRecapEnabled", snapshot.fridayRecapEnabled)
            put("lastEncryptedBackupAt", snapshot.lastEncryptedBackupAt)
            put("backupReminderIntervalDays", snapshot.backupReminderIntervalDays)
            put("bkPoints", JSONArray().apply {
                snapshot.bkPoints.take(300).forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("studentName", e.studentName)
                        put("nis", e.nis)
                        put("className", e.className)
                        put("dateIso", e.dateIso)
                        put("type", e.type.name)
                        put("category", e.category)
                        put("points", e.points)
                        put("description", e.description)
                        put("handlerNote", e.handlerNote)
                        put("parentContacted", e.parentContacted)
                    })
                }
            })
            put("dispositions", JSONArray().apply {
                snapshot.dispositions.take(200).forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("mailNumber", d.mailNumber)
                        put("sender", d.sender)
                        put("subject", d.subject)
                        put("receivedDateIso", d.receivedDateIso)
                        put("targetRole", d.targetRole)
                        put("instruction", d.instruction)
                        put("status", d.status.name)
                        put("notes", d.notes)
                        put("updatedAtMillis", d.updatedAtMillis)
                    })
                }
            })
            put("substitutes", JSONArray().apply {
                snapshot.substitutes.take(200).forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("dateIso", s.dateIso)
                        put("absentTeacher", s.absentTeacher)
                        put("reason", s.reason)
                        put("dayLabel", s.dayLabel)
                        put("periodLabel", s.periodLabel)
                        put("subject", s.subject)
                        put("className", s.className)
                        put("substituteTeacher", s.substituteTeacher)
                        put("jpCount", s.jpCount)
                        put("notifiedWa", s.notifiedWa)
                    })
                }
            })
        }
        fileFor(userId).writeText(root.toString(2), Charsets.UTF_8)
    }
}
