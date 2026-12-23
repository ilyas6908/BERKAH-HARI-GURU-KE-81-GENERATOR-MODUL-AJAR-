package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.agenda.AgendaEntryType
import com.example.data.agenda.CalendarAgendaItem
import com.example.data.model.StudentHabitEntry
import com.example.data.profile.PdfHeaderTemplate
import com.example.data.profile.SchoolAssetStore
import com.example.data.profile.SchoolPrintAssets
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class WorkspaceSyncPayload(
    val headerTemplate: PdfHeaderTemplate,
    val agendaItems: List<CalendarAgendaItem>,
    val habitEntries: List<StudentHabitEntry>,
    val gradebook: GradebookSnapshot,
    val logo: Bitmap?,
    val teacherSignature: Bitmap?,
    val principalSignature: Bitmap?,
    val updatedAtMillis: Long?
)

/**
 * Multi-device cloud sync repository backed by /users/{uid}/workspace_sync/default.
 * Syncs school print assets (downscaled PNG/JPEG base64), header template, agenda calendar,
 * 7 Kebiasaan journal entries, and gradebook/KKTP records strictly scoped to the signed-in owner.
 */
class WorkspaceSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireVerifiedUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
        check(uid == expectedUserId) { "Sesi pengguna berubah; sinkronisasi dibatalkan." }
        return uid
    }

    suspend fun pushWorkspace(
        userId: String,
        schoolAssets: SchoolPrintAssets,
        agendaItems: List<CalendarAgendaItem>,
        habitEntries: List<StudentHabitEntry>,
        gradebook: GradebookSnapshot
    ): Result<Unit> {
        val docPath = "users/$userId/workspace_sync/default"
        return try {
            val uid = requireVerifiedUserId(userId)
            val agendaJson = encodeAgendaJson(agendaItems)
            val habitsJson = SevenHabitsStore.encodeToJson(habitEntries)
            val gradebookJson = GradebookStore.encodeToJson(gradebook)

            require(agendaJson.length <= MAX_JSON_CHARS) { "Data agenda melebihi batas sinkronisasi cloud." }
            require(habitsJson.length <= MAX_JSON_CHARS) { "Data jurnal 7 kebiasaan melebihi batas sinkronisasi cloud." }
            require(gradebookJson.length <= MAX_JSON_CHARS) { "Data rekap nilai melebihi batas sinkronisasi cloud." }

            val logoB64 = withContext(Dispatchers.Default) {
                encodeBitmapBounded(schoolAssets.logo, maxDim = 220, maxBase64Chars = MAX_LOGO_B64)
            }
            val tSigB64 = withContext(Dispatchers.Default) {
                encodeBitmapBounded(schoolAssets.teacherSignature, maxDim = 320, maxBase64Chars = MAX_SIG_B64)
            }
            val pSigB64 = withContext(Dispatchers.Default) {
                encodeBitmapBounded(schoolAssets.principalSignature, maxDim = 320, maxBase64Chars = MAX_SIG_B64)
            }

            val payload = mapOf(
                "userId" to uid,
                "headerTemplate" to schoolAssets.headerTemplate.name,
                "agendaJson" to agendaJson,
                "habitsJson" to habitsJson,
                "gradebookJson" to gradebookJson,
                "logoBase64" to logoB64,
                "teacherSigBase64" to tSigB64,
                "principalSigBase64" to pSigB64,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(uid)
                .collection("workspace_sync")
                .document("default")
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pullWorkspace(
        context: Context,
        userId: String
    ): Result<WorkspaceSyncPayload?> {
        val docPath = "users/$userId/workspace_sync/default"
        return try {
            val uid = requireVerifiedUserId(userId)
            val snap = db.collection("users")
                .document(uid)
                .collection("workspace_sync")
                .document("default")
                .get()
                .await()
            if (!snap.exists()) return Result.success(null)

            val headerTemplate = PdfHeaderTemplate.fromRaw(snap.getString("headerTemplate"))
            val agendaItems = runCatching { decodeAgendaJson(snap.getString("agendaJson").orEmpty()) }
                .getOrDefault(emptyList())
            val habitEntries = runCatching { SevenHabitsStore.decodeFromJson(snap.getString("habitsJson").orEmpty()) }
                .getOrDefault(emptyList())
            val gradebook = runCatching { GradebookStore.decodeFromJson(snap.getString("gradebookJson").orEmpty()) }
                .getOrDefault(GradebookSnapshot())

            val logo = decodeBitmapSafe(snap.getString("logoBase64").orEmpty(), MAX_LOGO_B64)
            val tSig = decodeBitmapSafe(snap.getString("teacherSigBase64").orEmpty(), MAX_SIG_B64)
            val pSig = decodeBitmapSafe(snap.getString("principalSigBase64").orEmpty(), MAX_SIG_B64)

            // Persist pulled assets locally so PDF renderer picks them up immediately
            withContext(Dispatchers.IO) {
                SchoolAssetStore.saveHeaderTemplate(context, uid, headerTemplate)
                persistSyncedAsset(context.filesDir, uid, SchoolAssetStore.AssetKind.SCHOOL_LOGO, logo)
                persistSyncedAsset(context.filesDir, uid, SchoolAssetStore.AssetKind.TEACHER_SIGNATURE, tSig)
                persistSyncedAsset(context.filesDir, uid, SchoolAssetStore.AssetKind.PRINCIPAL_SIGNATURE, pSig)
            }

            val updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()
                ?.time

            Result.success(
                WorkspaceSyncPayload(
                    headerTemplate = headerTemplate,
                    agendaItems = agendaItems,
                    habitEntries = habitEntries,
                    gradebook = gradebook,
                    logo = logo,
                    teacherSignature = tSig,
                    principalSignature = pSig,
                    updatedAtMillis = updatedAt
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    private fun persistSyncedAsset(
        filesDir: File,
        userId: String,
        kind: SchoolAssetStore.AssetKind,
        bitmap: Bitmap?
    ) {
        val safeUid = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }
        val dir = File(filesDir, "school_assets").apply { if (!exists()) mkdirs() }
        val file = File(dir, "${kind.prefix}_${safeUid}.png")
        if (bitmap == null) {
            if (file.exists()) file.delete()
            return
        }
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun encodeBitmapBounded(bitmap: Bitmap?, maxDim: Int, maxBase64Chars: Int): String {
        if (bitmap == null) return ""
        var currentDim = maxDim
        while (currentDim >= 96) {
            val scaled = SchoolAssetStore.scaleFit(bitmap, currentDim)
            val bos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 90, bos)
            var b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= maxBase64Chars) {
                if (scaled !== bitmap) scaled.recycle()
                return b64
            }
            // Fallback to compact JPEG for large photographs/scans
            bos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, bos)
            b64 = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
            if (scaled !== bitmap) scaled.recycle()
            if (b64.length <= maxBase64Chars) return b64
            currentDim = (currentDim * 0.75f).toInt()
        }
        return ""
    }

    private fun decodeBitmapSafe(rawBase64: String, maxChars: Int): Bitmap? {
        if (rawBase64.isBlank() || rawBase64.length > maxChars) return null
        return runCatching {
            val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
            SchoolAssetStore.decodeDownsampled(bytes, 420)
        }.getOrNull()
    }

    private fun encodeAgendaJson(items: List<CalendarAgendaItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("dateIso", item.dateIso)
                    put("title", item.title)
                    put("note", item.note)
                    put("type", item.type.name)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeAgendaJson(raw: String): List<CalendarAgendaItem> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val dateIso = obj.optString("dateIso").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                add(
                    CalendarAgendaItem(
                        id = id,
                        dateIso = dateIso,
                        title = title,
                        note = obj.optString("note"),
                        type = AgendaEntryType.fromRaw(obj.optString("type")),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    companion object {
        const val MAX_JSON_CHARS = 180_000
        const val MAX_LOGO_B64 = 160_000
        const val MAX_SIG_B64 = 120_000
    }
}
