package com.example.data.repository

import com.example.data.model.AcademicYearArchiveEntry
import com.example.data.model.AppPortalRole
import com.example.data.model.AuditLogEntry
import com.example.data.model.PortalAccessSnapshot
import com.example.data.model.PortalPinConfig
import com.example.data.model.SchoolAnnouncementItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class PortalAccessStore(private val filesDir: File) {
    private fun fileFor(userId: String): File {
        val safe = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        return File(filesDir, "portal_access_$safe.json")
    }

    suspend fun load(userId: String): PortalAccessSnapshot = withContext(Dispatchers.IO) {
        val file = fileFor(userId)
        if (!file.exists()) return@withContext PortalAccessSnapshot()
        runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val activeRole = runCatching {
                AppPortalRole.valueOf(root.optString("activeRole", AppPortalRole.GURU.name))
            }.getOrDefault(AppPortalRole.GURU)
            val showOnLaunch = root.optBoolean("showPortalOnLaunch", false)
            val requireFace = root.optBoolean("requireFaceForStudentPortal", true)
            val recSalt = root.optString("recoverySaltHex", "")
            val recHash = root.optString("recoveryCodeHashHex", "")
            val startHm = root.optString("schoolStartTimeHm", "07:00").ifBlank { "07:00" }
            val kioskPin = root.optBoolean("kioskPinEnabled", true)
            val autoLockMinutes = root.optInt("autoLockMinutes", 0).coerceIn(0, 120)

            val pinObj = root.optJSONObject("pinConfigs") ?: JSONObject()
            val pins = mutableMapOf<String, PortalPinConfig>()
            pinObj.keys().forEach { key ->
                val item = pinObj.optJSONObject(key) ?: return@forEach
                pins[key] = PortalPinConfig(
                    roleKey = key,
                    saltHex = item.optString("saltHex"),
                    pinHashHex = item.optString("pinHashHex"),
                    isEnabled = item.optBoolean("isEnabled", false)
                )
            }

            val audArr = root.optJSONArray("auditLogs") ?: JSONArray()
            val logs = (0 until audArr.length()).mapNotNull { i ->
                val o = audArr.optJSONObject(i) ?: return@mapNotNull null
                AuditLogEntry(
                    id = o.optString("id"),
                    timestampMillis = o.optLong("timestampMillis"),
                    actorRole = o.optString("actorRole"),
                    action = o.optString("action"),
                    detail = o.optString("detail")
                )
            }

            val arcArr = root.optJSONArray("yearArchives") ?: JSONArray()
            val archives = (0 until arcArr.length()).mapNotNull { i ->
                val o = arcArr.optJSONObject(i) ?: return@mapNotNull null
                AcademicYearArchiveEntry(
                    id = o.optString("id"),
                    academicYear = o.optString("academicYear"),
                    closedAtMillis = o.optLong("closedAtMillis"),
                    schoolName = o.optString("schoolName"),
                    verificationCode = o.optString("verificationCode"),
                    totalStaff = o.optInt("totalStaff"),
                    totalStudents = o.optInt("totalStudents"),
                    totalDocs = o.optInt("totalDocs"),
                    totalGrades = o.optInt("totalGrades"),
                    financeBalance = o.optLong("financeBalance")
                )
            }

            val annArr = root.optJSONArray("announcements") ?: JSONArray()
            val announcements = (0 until annArr.length()).mapNotNull { i ->
                val o = annArr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                SchoolAnnouncementItem(
                    id = id,
                    title = o.optString("title"),
                    body = o.optString("body"),
                    audience = o.optString("audience", "Semua Warga Sekolah"),
                    dateIso = o.optString("dateIso"),
                    authorRole = o.optString("authorRole", "Admin"),
                    pinned = o.optBoolean("pinned", false)
                )
            }

            PortalAccessSnapshot(
                activeRole = activeRole,
                pinConfigs = pins,
                auditLogs = logs,
                yearArchives = archives,
                showPortalOnLaunch = showOnLaunch,
                requireFaceForStudentPortal = requireFace,
                recoverySaltHex = recSalt,
                recoveryCodeHashHex = recHash,
                schoolStartTimeHm = startHm,
                kioskPinEnabled = kioskPin,
                autoLockMinutes = autoLockMinutes,
                announcements = announcements
            )
        }.getOrDefault(PortalAccessSnapshot())
    }

    suspend fun save(userId: String, snapshot: PortalAccessSnapshot) = withContext(Dispatchers.IO) {
        val root = JSONObject().apply {
            put("activeRole", snapshot.activeRole.name)
            put("showPortalOnLaunch", snapshot.showPortalOnLaunch)
            put("requireFaceForStudentPortal", snapshot.requireFaceForStudentPortal)
            put("recoverySaltHex", snapshot.recoverySaltHex)
            put("recoveryCodeHashHex", snapshot.recoveryCodeHashHex)
            put("schoolStartTimeHm", snapshot.schoolStartTimeHm)
            put("kioskPinEnabled", snapshot.kioskPinEnabled)
            put("autoLockMinutes", snapshot.autoLockMinutes)
            put("announcements", JSONArray().apply {
                snapshot.announcements.take(40).forEach { an ->
                    put(JSONObject().apply {
                        put("id", an.id)
                        put("title", an.title)
                        put("body", an.body)
                        put("audience", an.audience)
                        put("dateIso", an.dateIso)
                        put("authorRole", an.authorRole)
                        put("pinned", an.pinned)
                    })
                }
            })
            put("pinConfigs", JSONObject().apply {
                snapshot.pinConfigs.forEach { (k, v) ->
                    put(k, JSONObject().apply {
                        put("saltHex", v.saltHex)
                        put("pinHashHex", v.pinHashHex)
                        put("isEnabled", v.isEnabled)
                    })
                }
            })
            put("auditLogs", JSONArray().apply {
                snapshot.auditLogs.take(150).forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("timestampMillis", l.timestampMillis)
                        put("actorRole", l.actorRole)
                        put("action", l.action)
                        put("detail", l.detail)
                    })
                }
            })
            put("yearArchives", JSONArray().apply {
                snapshot.yearArchives.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("academicYear", a.academicYear)
                        put("closedAtMillis", a.closedAtMillis)
                        put("schoolName", a.schoolName)
                        put("verificationCode", a.verificationCode)
                        put("totalStaff", a.totalStaff)
                        put("totalStudents", a.totalStudents)
                        put("totalDocs", a.totalDocs)
                        put("totalGrades", a.totalGrades)
                        put("financeBalance", a.financeBalance)
                    })
                }
            })
        }
        val target = fileFor(userId)
        val tmp = File(filesDir, "${target.name}.tmp")
        tmp.writeText(root.toString(), Charsets.UTF_8)
        tmp.renameTo(target)
    }
}
