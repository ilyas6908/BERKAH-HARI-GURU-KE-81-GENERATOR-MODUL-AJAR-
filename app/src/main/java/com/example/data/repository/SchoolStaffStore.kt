package com.example.data.repository

import com.example.data.model.AppWorkMode
import com.example.data.model.CorrespondenceType
import com.example.data.model.InventoryCondition
import com.example.data.model.SchoolCorrespondenceItem
import com.example.data.model.SchoolInventoryItem
import com.example.data.model.SchoolStaffMember
import com.example.data.model.SchoolStaffSnapshot
import com.example.data.model.StaffRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SchoolStaffStore(private val rootFilesDir: File) {
    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun file(userId: String): File {
        val dir = File(rootFilesDir, "school_staff_tu")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeUid(userId)}.json")
    }

    suspend fun load(userId: String): SchoolStaffSnapshot = withContext(Dispatchers.IO) {
        val f = file(userId)
        if (!f.exists()) return@withContext SchoolStaffSnapshot()
        runCatching { decodeFromJson(f.readText(Charsets.UTF_8)) }.getOrDefault(SchoolStaffSnapshot())
    }

    suspend fun save(userId: String, snapshot: SchoolStaffSnapshot): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                file(userId).writeText(encodeToJson(snapshot), Charsets.UTF_8)
            }
        }

    companion object {
        fun encodeToJson(s: SchoolStaffSnapshot): String {
            val staffArr = JSONArray().apply {
                s.staffList.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("nipOrNuptk", m.nipOrNuptk)
                        put("role", m.role.name)
                        put("subjectOrUnit", m.subjectOrUnit)
                        put("homeroomClass", m.homeroomClass)
                        put("phone", m.phone)
                        put("email", m.email)
                        put("employmentStatus", m.employmentStatus)
                    })
                }
            }
            val corrArr = JSONArray().apply {
                s.correspondences.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("type", c.type.name)
                        put("letterNumber", c.letterNumber)
                        put("dateIso", c.dateIso)
                        put("senderOrTarget", c.senderOrTarget)
                        put("subject", c.subject)
                        put("dispositionOrNote", c.dispositionOrNote)
                        put("status", c.status)
                    })
                }
            }
            val invArr = JSONArray().apply {
                s.inventories.forEach { i ->
                    put(JSONObject().apply {
                        put("id", i.id)
                        put("code", i.code)
                        put("name", i.name)
                        put("location", i.location)
                        put("quantity", i.quantity)
                        put("condition", i.condition.name)
                        put("note", i.note)
                    })
                }
            }
            return JSONObject().apply {
                put("workMode", s.workMode.name)
                put("staffList", staffArr)
                put("correspondences", corrArr)
                put("inventories", invArr)
            }.toString()
        }

        fun decodeFromJson(raw: String): SchoolStaffSnapshot {
            if (raw.isBlank()) return SchoolStaffSnapshot()
            val root = JSONObject(raw)
            val mode = AppWorkMode.entries.firstOrNull { it.name == root.optString("workMode") } ?: AppWorkMode.GURU
            val staff = buildList {
                val arr = root.optJSONArray("staffList") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val role = StaffRole.entries.firstOrNull { it.name == o.optString("role") } ?: StaffRole.GURU_MAPEL
                    add(
                        SchoolStaffMember(
                            id = o.optString("id", "stf_$i"),
                            name = name.take(90),
                            nipOrNuptk = o.optString("nipOrNuptk").take(36),
                            role = role,
                            subjectOrUnit = o.optString("subjectOrUnit").take(60),
                            homeroomClass = o.optString("homeroomClass").take(36),
                            phone = o.optString("phone").take(24),
                            email = o.optString("email").take(64),
                            employmentStatus = o.optString("employmentStatus", "PNS").take(24)
                        )
                    )
                }
            }
            val correspondences = buildList {
                val arr = root.optJSONArray("correspondences") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val type = CorrespondenceType.entries.firstOrNull { it.name == o.optString("type") } ?: CorrespondenceType.MASUK
                    add(
                        SchoolCorrespondenceItem(
                            id = o.optString("id", "cor_$i"),
                            type = type,
                            letterNumber = o.optString("letterNumber").take(64),
                            dateIso = o.optString("dateIso").take(20),
                            senderOrTarget = o.optString("senderOrTarget").take(80),
                            subject = o.optString("subject").take(140),
                            dispositionOrNote = o.optString("dispositionOrNote").take(200),
                            status = o.optString("status", "Diproses").take(32)
                        )
                    )
                }
            }
            val inventories = buildList {
                val arr = root.optJSONArray("inventories") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val cond = InventoryCondition.entries.firstOrNull { it.name == o.optString("condition") } ?: InventoryCondition.BAIK
                    add(
                        SchoolInventoryItem(
                            id = o.optString("id", "inv_$i"),
                            code = o.optString("code").take(36),
                            name = o.optString("name").take(80),
                            location = o.optString("location", "Ruang Kelas").take(60),
                            quantity = o.optInt("quantity", 1).coerceIn(0, 100000),
                            condition = cond,
                            note = o.optString("note").take(180)
                        )
                    )
                }
            }
            return SchoolStaffSnapshot(
                workMode = mode,
                staffList = staff,
                correspondences = correspondences,
                inventories = inventories
            )
        }
    }
}
