package com.example.data.repository

import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceEntry
import com.example.data.model.FinanceType
import com.example.data.model.SchoolOpsSnapshot
import com.example.data.model.StaffAttendanceRecord
import com.example.data.model.StaffAttendanceStatus
import com.example.data.model.StudentMasterRecord
import com.example.data.model.StudentMasterStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SchoolOpsStore(private val rootFilesDir: File) {
    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun file(userId: String): File {
        val dir = File(rootFilesDir, "school_ops")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeUid(userId)}.json")
    }

    suspend fun load(userId: String): SchoolOpsSnapshot = withContext(Dispatchers.IO) {
        val f = file(userId)
        if (!f.exists()) return@withContext SchoolOpsSnapshot()
        runCatching { decodeFromJson(f.readText(Charsets.UTF_8)) }.getOrDefault(SchoolOpsSnapshot())
    }

    suspend fun save(userId: String, s: SchoolOpsSnapshot): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { file(userId).writeText(encodeToJson(s), Charsets.UTF_8) }
    }

    companion object {
        fun encodeToJson(s: SchoolOpsSnapshot): String {
            val stArr = JSONArray().apply {
                s.masterStudents.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id); put("name", m.name); put("nis", m.nis); put("nisn", m.nisn)
                        put("gender", m.gender); put("className", m.className); put("entryYear", m.entryYear)
                        put("originSchool", m.originSchool); put("parentName", m.parentName); put("address", m.address)
                        put("status", m.status.name); put("mutationNote", m.mutationNote)
                        put("birthDateIso", m.birthDateIso)
                        put("parentPhone", m.parentPhone)
                        put("faceTemplateJson", m.faceTemplateJson)
                        put("faceEnrolledAtMillis", m.faceEnrolledAtMillis)
                        put("faceConsentAccepted", m.faceConsentAccepted)
                    })
                }
            }
            val finArr = JSONArray().apply {
                s.financeEntries.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id); put("type", f.type.name); put("category", f.category.name)
                        put("dateIso", f.dateIso); put("receiptNo", f.receiptNo); put("description", f.description)
                        put("partyName", f.partyName); put("amount", f.amount)
                    })
                }
            }
            val attArr = JSONArray().apply {
                s.staffAttendance.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id); put("dateIso", a.dateIso); put("staffId", a.staffId)
                        put("staffName", a.staffName); put("roleLabel", a.roleLabel); put("checkInTime", a.checkInTime)
                        put("status", a.status.name); put("note", a.note)
                    })
                }
            }
            return JSONObject().apply {
                put("masterStudents", stArr)
                put("financeEntries", finArr)
                put("staffAttendance", attArr)
                put("linkedSchoolCode", s.linkedSchoolCode)
                put("linkedSchoolRole", s.linkedSchoolRole)
            }.toString()
        }

        fun decodeFromJson(raw: String): SchoolOpsSnapshot {
            if (raw.isBlank()) return SchoolOpsSnapshot()
            val root = JSONObject(raw)
            val students = buildList {
                val arr = root.optJSONArray("masterStudents") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val st = StudentMasterStatus.entries.firstOrNull { it.name == o.optString("status") } ?: StudentMasterStatus.AKTIF
                    add(
                        StudentMasterRecord(
                            id = o.optString("id", "ms_$i"),
                            name = name.take(80),
                            nis = o.optString("nis").take(24),
                            nisn = o.optString("nisn").take(24),
                            gender = o.optString("gender", "L").take(4),
                            className = o.optString("className", "Kelas 7A").take(36),
                            entryYear = o.optString("entryYear", "2026").take(12),
                            originSchool = o.optString("originSchool").take(80),
                            parentName = o.optString("parentName").take(80),
                            address = o.optString("address").take(160),
                            status = st,
                            mutationNote = o.optString("mutationNote").take(160),
                            birthDateIso = o.optString("birthDateIso").take(20),
                            parentPhone = o.optString("parentPhone").take(24),
                            faceTemplateJson = o.optString("faceTemplateJson").take(2000),
                            faceEnrolledAtMillis = o.optLong("faceEnrolledAtMillis", 0L),
                            faceConsentAccepted = o.optBoolean("faceConsentAccepted", false)
                        )
                    )
                }
            }
            val finance = buildList {
                val arr = root.optJSONArray("financeEntries") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val tp = FinanceType.entries.firstOrNull { it.name == o.optString("type") } ?: FinanceType.PEMASUKAN
                    val cat = FinanceCategory.entries.firstOrNull { it.name == o.optString("category") } ?: FinanceCategory.BOS
                    add(
                        FinanceEntry(
                            id = o.optString("id", "fin_$i"),
                            type = tp,
                            category = cat,
                            dateIso = o.optString("dateIso").take(20),
                            receiptNo = o.optString("receiptNo").take(40),
                            description = o.optString("description").take(160),
                            partyName = o.optString("partyName").take(80),
                            amount = o.optLong("amount", 0L).coerceAtLeast(0L)
                        )
                    )
                }
            }
            val staffAtt = buildList {
                val arr = root.optJSONArray("staffAttendance") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val st = StaffAttendanceStatus.entries.firstOrNull { it.name == o.optString("status") } ?: StaffAttendanceStatus.HADIR
                    add(
                        StaffAttendanceRecord(
                            id = o.optString("id", "sa_$i"),
                            dateIso = o.optString("dateIso").take(20),
                            staffId = o.optString("staffId").take(40),
                            staffName = o.optString("staffName").take(90),
                            roleLabel = o.optString("roleLabel").take(40),
                            checkInTime = o.optString("checkInTime", "07:00").take(10),
                            status = st,
                            note = o.optString("note").take(120)
                        )
                    )
                }
            }
            return SchoolOpsSnapshot(
                masterStudents = students,
                financeEntries = finance,
                staffAttendance = staffAtt,
                linkedSchoolCode = root.optString("linkedSchoolCode").take(16),
                linkedSchoolRole = root.optString("linkedSchoolRole", "TU / Admin").take(36)
            )
        }
    }
}
