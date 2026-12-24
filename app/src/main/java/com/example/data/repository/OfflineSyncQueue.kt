package com.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class PendingSyncTask(
    val id: String = "sync_${UUID.randomUUID().toString().take(8)}",
    val type: String, // "TIMETABLE_PUBLISH"
    val schoolCode: String,
    val publisherName: String,
    val schoolName: String,
    val academicYear: String,
    val entryCount: Int,
    val payloadJson: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Lightweight offline-first sync queue storing cloud publish tasks locally when network
 * is unavailable so users can flush them cleanly with 1 tap once back online.
 */
class OfflineSyncQueue(private val filesDir: File) {
    private fun fileFor(userId: String): File {
        val safe = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        val dir = File(filesDir, "offline_queue").apply { mkdirs() }
        return File(dir, "$safe.json")
    }

    suspend fun list(userId: String): List<PendingSyncTask> = withContext(Dispatchers.IO) {
        val f = fileFor(userId)
        if (!f.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(f.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        PendingSyncTask(
                            id = o.optString("id"),
                            type = o.optString("type"),
                            schoolCode = o.optString("schoolCode"),
                            publisherName = o.optString("publisherName"),
                            schoolName = o.optString("schoolName"),
                            academicYear = o.optString("academicYear"),
                            entryCount = o.optInt("entryCount"),
                            payloadJson = o.optString("payloadJson"),
                            createdAtMillis = o.optLong("createdAtMillis")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun enqueue(userId: String, task: PendingSyncTask): Int = withContext(Dispatchers.IO) {
        // Deduplicate same type + schoolCode keeping the latest payload
        val next = (list(userId).filterNot { it.type == task.type && it.schoolCode == task.schoolCode } + task).takeLast(10)
        writeList(userId, next)
        next.size
    }

    suspend fun flush(userId: String, repo: SchoolCloudSyncRepository): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val current = list(userId)
        if (current.isEmpty()) return@withContext 0 to 0
        val remaining = mutableListOf<PendingSyncTask>()
        var sent = 0
        for (task in current) {
            if (task.type == "TIMETABLE_PUBLISH") {
                val res = repo.publishMasterTimetable(
                    rawCode = task.schoolCode,
                    publisherName = task.publisherName,
                    schoolName = task.schoolName,
                    academicYear = task.academicYear,
                    entryCount = task.entryCount,
                    payloadJson = task.payloadJson
                )
                if (res.isSuccess) sent++ else remaining.add(task)
            } else {
                sent++
            }
        }
        writeList(userId, remaining)
        sent to remaining.size
    }

    private fun writeList(userId: String, items: List<PendingSyncTask>) {
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("type", t.type)
                put("schoolCode", t.schoolCode)
                put("publisherName", t.publisherName)
                put("schoolName", t.schoolName)
                put("academicYear", t.academicYear)
                put("entryCount", t.entryCount)
                put("payloadJson", t.payloadJson)
                put("createdAtMillis", t.createdAtMillis)
            })
        }
        fileFor(userId).writeText(arr.toString(), Charsets.UTF_8)
    }
}
