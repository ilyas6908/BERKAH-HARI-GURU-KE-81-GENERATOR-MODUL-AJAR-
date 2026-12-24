package com.example.data.repository

import androidx.annotation.Keep
import com.example.data.model.TeacherProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

@Keep
@IgnoreExtraProperties
data class SchoolWorkspaceRecord(
    @DocumentId val schoolCode: String = "",
    val adminUid: String = "",
    val schoolName: String = "",
    val schoolNpsn: String = "",
    val staffCount: Long = 0L,
    val studentCount: Long = 0L,
    val announcement: String = "",
    val lastActorName: String = "",
    val lastActorRole: String = "TU / Admin",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolDispositionRecord(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "TU / Admin",
    val title: String = "",
    val message: String = "",
    val status: String = "Menunggu Disposisi",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentCloudSummaryRecord(
    @DocumentId val id: String = "",
    val publisherUid: String = "",
    val studentName: String = "",
    val className: String = "",
    val schoolName: String = "",
    val avgGrade: Double = 0.0,
    val attendancePercent: Long = 100L,
    val hadirCount: Long = 0L,
    val sakitCount: Long = 0L,
    val izinCount: Long = 0L,
    val alpaCount: Long = 0L,
    val habitPercent: Long = 0L,
    val lastCheckInLabel: String = "",
    val gradesSummary: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudLeaveRequestRecord(
    @DocumentId val id: String = "",
    val submitterUid: String = "",
    val studentName: String = "",
    val nis: String = "",
    val className: String = "",
    val dateIso: String = "",
    val requestType: String = "IZIN",
    val reason: String = "",
    val status: String = "PENDING",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudTimetableRecord(
    @DocumentId val id: String = "current",
    val publisherUid: String = "",
    val publisherName: String = "",
    val schoolName: String = "",
    val academicYear: String = "",
    val entryCount: Long = 0L,
    val payloadJson: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBkPointRecord(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val studentName: String = "",
    val className: String = "",
    val type: String = "PRESTASI",
    val category: String = "",
    val points: Long = 0L,
    val description: String = "",
    val dateIso: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudTeachingJournalRecord(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val dateIso: String = "",
    val periodLabel: String = "",
    val className: String = "",
    val subject: String = "",
    val topic: String = "",
    val reflectionNote: String = "",
    val updatedAt: Timestamp? = null
)

/**
 * Multi-user institution collaboration backed by /school_workspaces/{schoolCode}.
 * Uses unguessable 10-char SecureRandom codes; collection listing is blocked in rules.
 */
class SchoolCloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val random = SecureRandom()

    private fun requireUid(): String = auth.currentUser?.uid
        ?: throw IllegalStateException("Masuk dengan Google terlebih dahulu untuk menggunakan Cloud Lembaga.")

    fun generateSchoolCode(): String = buildString(10) {
        repeat(10) { append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)]) }
    }

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")

    fun isValidCode(code: String): Boolean = CODE_REGEX.matches(code)

    suspend fun createOrPublishWorkspace(
        existingCode: String,
        profile: TeacherProfile,
        roleLabel: String,
        staffCount: Int,
        studentCount: Int,
        announcement: String
    ): Result<String> = try {
        val uid = requireUid()
        val norm = normalizeCode(existingCode)
        val code = if (isValidCode(norm)) norm else generateSchoolCode()
        val payload = mapOf(
            "adminUid" to uid,
            "schoolName" to profile.schoolName.trim().ifBlank { "Satuan Pendidikan" }.take(150),
            "schoolNpsn" to profile.schoolNpsn.trim().take(30),
            "staffCount" to staffCount.toLong().coerceIn(0L, 10000L),
            "studentCount" to studentCount.toLong().coerceIn(0L, 50000L),
            "announcement" to announcement.trim().take(500),
            "lastActorName" to profile.teacherName.trim().ifBlank { "Pengguna" }.take(120),
            "lastActorRole" to roleLabel.trim().ifBlank { "TU / Admin" }.take(40),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("school_workspaces").document(code).set(payload).await()
        Result.success(code)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchWorkspace(rawCode: String): Result<SchoolWorkspaceRecord> {
        val code = normalizeCode(rawCode)
        return try {
            requireUid()
            require(isValidCode(code)) { "Kode lembaga harus 8–12 huruf/angka." }
            val snap = db.collection("school_workspaces").document(code).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Kode lembaga $code tidak ditemukan."))
            }
            val rec = snap.toObject(SchoolWorkspaceRecord::class.java)
                ?: return Result.failure(IllegalStateException("Data lembaga tidak dapat dibaca."))
            Result.success(rec)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postDisposition(
        rawCode: String,
        authorName: String,
        authorRole: String,
        title: String,
        message: String,
        status: String
    ): Result<Unit> {
        val code = normalizeCode(rawCode)
        return try {
            val uid = requireUid()
            require(isValidCode(code)) { "Kode lembaga tidak valid." }
            val docId = "dsp_${System.currentTimeMillis()}"
            val payload = mapOf(
                "authorUid" to uid,
                "authorName" to authorName.trim().ifBlank { "Pengguna" }.take(120),
                "authorRole" to authorRole.trim().ifBlank { "TU / Admin" }.take(40),
                "title" to title.trim().ifBlank { "Catatan Lembaga" }.take(140),
                "message" to message.trim().take(600),
                "status" to status.trim().ifBlank { "Menunggu Disposisi" }.take(40),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("school_workspaces").document(code)
                .collection("dispositions").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchDispositions(rawCode: String): Result<List<SchoolDispositionRecord>> {
        val code = normalizeCode(rawCode)
        return try {
            requireUid()
            require(isValidCode(code)) { "Kode lembaga tidak valid." }
            val snap = db.collection("school_workspaces").document(code)
                .collection("dispositions").get().await()
            val list = snap.documents.mapNotNull { it.toObject(SchoolDispositionRecord::class.java) }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishStudentSummary(
        rawCode: String,
        lookupId: String,
        studentName: String,
        className: String,
        schoolName: String,
        avgGrade: Double,
        attendancePercent: Int,
        hadirCount: Int,
        sakitCount: Int,
        izinCount: Int,
        alpaCount: Int,
        habitPercent: Int,
        lastCheckInLabel: String,
        gradesSummary: String
    ): Result<Unit> {
        val code = normalizeCode(rawCode)
        return try {
            val uid = requireUid()
            require(isValidCode(code)) { "Kode lembaga harus 8–12 huruf/angka." }
            require(lookupId.matches(Regex("^[a-zA-Z0-9_\\-]{8,64}$"))) { "Kunci lookup siswa tidak valid." }
            val payload = mapOf(
                "publisherUid" to uid,
                "studentName" to studentName.trim().take(120),
                "className" to className.trim().take(40),
                "schoolName" to schoolName.trim().take(150),
                "avgGrade" to avgGrade.coerceIn(0.0, 100.0),
                "attendancePercent" to attendancePercent.toLong().coerceIn(0L, 100L),
                "hadirCount" to hadirCount.toLong().coerceIn(0L, 10000L),
                "sakitCount" to sakitCount.toLong().coerceIn(0L, 10000L),
                "izinCount" to izinCount.toLong().coerceIn(0L, 10000L),
                "alpaCount" to alpaCount.toLong().coerceIn(0L, 10000L),
                "habitPercent" to habitPercent.toLong().coerceIn(0L, 100L),
                "lastCheckInLabel" to lastCheckInLabel.trim().take(80),
                "gradesSummary" to gradesSummary.trim().take(800),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("school_workspaces").document(code)
                .collection("student_summaries").document(lookupId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchStudentSummary(
        rawCode: String,
        lookupId: String
    ): Result<StudentCloudSummaryRecord> {
        val code = normalizeCode(rawCode)
        return try {
            requireUid()
            require(isValidCode(code)) { "Kode lembaga harus 8–12 huruf/angka." }
            val snap = db.collection("school_workspaces").document(code)
                .collection("student_summaries").document(lookupId).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Data ringkasan siswa belum disinkronkan oleh sekolah."))
            }
            val rec = snap.toObject(StudentCloudSummaryRecord::class.java)
                ?: return Result.failure(IllegalStateException("Ringkasan siswa tidak dapat dibaca."))
            Result.success(rec)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitLeaveRequest(
        rawCode: String,
        reqId: String,
        studentName: String,
        nis: String,
        className: String,
        dateIso: String,
        requestType: String,
        reason: String
    ): Result<Unit> {
        val code = normalizeCode(rawCode)
        return try {
            val uid = requireUid()
            require(isValidCode(code)) { "Kode lembaga tidak valid." }
            val payload = mapOf(
                "submitterUid" to uid,
                "studentName" to studentName.trim().take(120),
                "nis" to nis.trim().take(24),
                "className" to className.trim().take(40),
                "dateIso" to dateIso.trim().take(16),
                "requestType" to if (requestType.equals("SAKIT", true)) "SAKIT" else "IZIN",
                "reason" to reason.trim().take(300),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("school_workspaces").document(code)
                .collection("leave_requests").document(reqId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLeaveRequests(rawCode: String): Result<List<CloudLeaveRequestRecord>> {
        val code = normalizeCode(rawCode)
        return try {
            requireUid()
            require(isValidCode(code)) { "Kode lembaga tidak valid." }
            val snap = db.collection("school_workspaces").document(code)
                .collection("leave_requests").get().await()
            val list = snap.documents.mapNotNull { it.toObject(CloudLeaveRequestRecord::class.java) }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishMasterTimetable(
        rawCode: String,
        publisherName: String,
        schoolName: String,
        academicYear: String,
        entryCount: Int,
        payloadJson: String
    ): Result<Unit> {
        val code = normalizeCode(rawCode)
        return try {
            val uid = requireUid()
            require(isValidCode(code)) { "Kode lembaga harus 8–12 huruf/angka." }
            require(payloadJson.length <= 450_000) { "Ukuran jadwal terlalu besar untuk sinkronisasi cloud." }
            val payload = mapOf(
                "publisherUid" to uid,
                "publisherName" to publisherName.trim().ifBlank { "Waka Akademik" }.take(120),
                "schoolName" to schoolName.trim().ifBlank { "Satuan Pendidikan" }.take(150),
                "academicYear" to academicYear.trim().take(40),
                "entryCount" to entryCount.toLong().coerceIn(0L, 5000L),
                "payloadJson" to payloadJson,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("school_workspaces").document(code)
                .collection("master_timetable").document("current")
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchMasterTimetable(rawCode: String): Result<CloudTimetableRecord> {
        val code = normalizeCode(rawCode)
        return try {
            requireUid()
            require(isValidCode(code)) { "Kode lembaga harus 8–12 huruf/angka." }
            val snap = db.collection("school_workspaces").document(code)
                .collection("master_timetable").document("current").get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Belum ada jadwal induk di cloud untuk kode $code."))
            }
            val rec = snap.toObject(CloudTimetableRecord::class.java)
                ?: return Result.failure(IllegalStateException("Format jadwal cloud tidak valid."))
            Result.success(rec)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Subscribes to real-time updates of the school's master timetable.
     * Caller must invoke remove() on the returned ListenerRegistration on dispose.
     */
    fun observeMasterTimetable(
        rawCode: String,
        onUpdate: (CloudTimetableRecord) -> Unit,
        onError: (String) -> Unit = {}
    ): ListenerRegistration? {
        val code = normalizeCode(rawCode)
        if (!isValidCode(code) || auth.currentUser == null) return null
        return db.collection("school_workspaces").document(code)
            .collection("master_timetable").document("current")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err.localizedMessage ?: "Gagal mendengar update cloud")
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) return@addSnapshotListener
                val rec = snap.toObject(CloudTimetableRecord::class.java) ?: return@addSnapshotListener
                if (rec.payloadJson.isNotBlank()) onUpdate(rec)
            }
    }

    /**
     * Subscribes to live leave/sick requests from parents for instant teacher notifications.
     */
    fun observeLeaveRequests(
        rawCode: String,
        onUpdate: (List<CloudLeaveRequestRecord>) -> Unit,
        onError: (String) -> Unit = {}
    ): ListenerRegistration? {
        val code = normalizeCode(rawCode)
        if (!isValidCode(code) || auth.currentUser == null) return null
        return db.collection("school_workspaces").document(code)
            .collection("leave_requests")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err.localizedMessage ?: "Gagal mendengar izin siswa")
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull { it.toObject(CloudLeaveRequestRecord::class.java) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                onUpdate(list)
            }
    }

    /**
     * Subscribes to live workspace announcements so Admin broadcasts appear immediately across devices.
     */
    fun observeWorkspace(
        rawCode: String,
        onUpdate: (SchoolWorkspaceRecord) -> Unit,
        onError: (String) -> Unit = {}
    ): ListenerRegistration? {
        val code = normalizeCode(rawCode)
        if (!isValidCode(code) || auth.currentUser == null) return null
        return db.collection("school_workspaces").document(code)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err.localizedMessage ?: "Gagal mendengar pengumuman")
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) return@addSnapshotListener
                val rec = snap.toObject(SchoolWorkspaceRecord::class.java) ?: return@addSnapshotListener
                onUpdate(rec)
            }
    }

    suspend fun publishBkPoint(
        rawCode: String,
        entryId: String,
        studentName: String,
        className: String,
        type: String,
        category: String,
        points: Int,
        description: String,
        dateIso: String
    ): Result<Unit> {
        val code = normalizeCode(rawCode)
        return try {
            val uid = requireUid()
            require(isValidCode(code)) { "Kode lembaga tidak valid." }
            val payload = mapOf(
                "authorUid" to uid,
                "studentName" to studentName.trim().take(120),
                "className" to className.trim().take(40),
                "type" to if (type.equals("PELANGGARAN", true)) "PELANGGARAN" else "PRESTASI",
                "category" to category.trim().take(60),
                "points" to points.toLong().coerceIn(0L, 500L),
                "description" to description.trim().take(300),
                "dateIso" to dateIso.trim().take(16),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("school_workspaces").document(code)
                .collection("bk_points").document(entryId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeBkPoints(
        rawCode: String,
        onUpdate: (List<CloudBkPointRecord>) -> Unit,
        onError: (String) -> Unit = {}
    ): ListenerRegistration? {
        val code = normalizeCode(rawCode)
        if (!isValidCode(code) || auth.currentUser == null) return null
        return db.collection("school_workspaces").document(code)
            .collection("bk_points")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err.localizedMessage ?: "Gagal mendengar poin BK")
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull { it.toObject(CloudBkPointRecord::class.java) }
                onUpdate(list)
            }
    }

    suspend fun publishTeachingJournal(
        rawCode: String,
        entryId: String,
        authorName: String,
        dateIso: String,
        periodLabel: String,
        className: String,
        subject: String,
        topic: String,
        reflectionNote: String
    ): Result<Unit> {
        val code = normalizeCode(rawCode)
        return try {
            val uid = requireUid()
            require(isValidCode(code)) { "Kode lembaga tidak valid." }
            val payload = mapOf(
                "authorUid" to uid,
                "authorName" to authorName.trim().take(120),
                "dateIso" to dateIso.trim().take(16),
                "periodLabel" to periodLabel.trim().take(40),
                "className" to className.trim().take(40),
                "subject" to subject.trim().take(100),
                "topic" to topic.trim().take(200),
                "reflectionNote" to reflectionNote.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("school_workspaces").document(code)
                .collection("teaching_journals").document(entryId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeTeachingJournals(
        rawCode: String,
        onUpdate: (List<CloudTeachingJournalRecord>) -> Unit,
        onError: (String) -> Unit = {}
    ): ListenerRegistration? {
        val code = normalizeCode(rawCode)
        if (!isValidCode(code) || auth.currentUser == null) return null
        return db.collection("school_workspaces").document(code)
            .collection("teaching_journals")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err.localizedMessage ?: "Gagal mendengar jurnal mengajar")
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull { it.toObject(CloudTeachingJournalRecord::class.java) }
                onUpdate(list)
            }
    }

    companion object {
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val CODE_REGEX = Regex("^[A-Z0-9]{8,12}$")
    }
}
