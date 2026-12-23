package com.example.data.repository

import androidx.annotation.Keep
import com.example.data.model.DocType
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

@Keep
@IgnoreExtraProperties
data class SharedTemplateRecord(
    @DocumentId val shareCode: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val schoolName: String = "",
    val groupName: String = "",
    val docType: String = DocType.MODUL_AJAR.name,
    val title: String = "",
    val educationLevel: String = "SMP/MTs",
    val phase: String = "Fase D (Kelas 7-9)",
    val grade: String = "",
    val subject: String = "",
    val topic: String = "",
    val duration: String = "",
    val pedagogicalModel: String = "",
    val deepLearningPrinciples: List<String> = emptyList(),
    val graduateDimensions: List<String> = emptyList(),
    val contentMarkdown: String = "",
    val createdAt: Timestamp? = null
) {
    fun toTeachingDocument(targetUserId: String): TeachingDocument = TeachingDocument(
        userId = targetUserId,
        docType = DocType.fromRaw(docType).name,
        title = title.ifBlank { "Template MGMP" }.take(200),
        educationLevel = educationLevel.ifBlank { "SMP/MTs" }.take(50),
        phase = phase.ifBlank { "Fase D (Kelas 7-9)" }.take(50),
        grade = grade.take(40),
        subject = subject.ifBlank { "Umum" }.take(100),
        topic = topic.ifBlank { title.ifBlank { "Materi MGMP" } }.take(200),
        duration = duration.take(60),
        pedagogicalModel = pedagogicalModel.take(80),
        deepLearningPrinciples = deepLearningPrinciples.take(5),
        graduateDimensions = graduateDimensions.take(8),
        contentMarkdown = contentMarkdown.ifBlank { "-" }.take(100_000),
        starred = false
    )

    fun safeDocType(): DocType = DocType.fromRaw(docType)
}

/**
 * MGMP / KKG template sharing repository backed by /shared_templates/{shareCode}.
 * Uses unguessable 10-character SecureRandom invite codes; collection listing is blocked in rules
 * so only teachers who have the exact invite code/link can retrieve a shared template.
 */
class MgmpShareRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val random = SecureRandom()

    private fun requireSignedInUid(): String = auth.currentUser?.uid
        ?: throw IllegalStateException("Masuk dengan Google terlebih dahulu untuk berbagi perangkat MGMP/KKG.")

    fun generateShareCode(): String = buildString(10) {
        repeat(10) {
            append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
        }
    }

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")

    fun isValidCode(code: String): Boolean = CODE_REGEX.matches(code)

    suspend fun publishTemplate(
        doc: TeachingDocument,
        profile: TeacherProfile,
        groupName: String
    ): Result<String> {
        var path = "shared_templates"
        return try {
            val uid = requireSignedInUid()
            val code = generateShareCode()
            path = "shared_templates/$code"
            val docType = DocType.fromRaw(doc.docType).name
            val payload = mapOf(
                "ownerUid" to uid,
                "ownerName" to profile.teacherName.trim().ifBlank { "Guru AjarMerdeka" }.take(120),
                "schoolName" to profile.schoolName.trim().take(150),
                "groupName" to groupName.trim().ifBlank { "Komunitas MGMP/KKG" }.take(100),
                "docType" to docType,
                "title" to doc.title.trim().ifBlank { "Perangkat Ajar MGMP" }.take(200),
                "educationLevel" to doc.educationLevel.trim().ifBlank { "SMP/MTs" }.take(50),
                "phase" to doc.phase.trim().ifBlank { "Fase D (Kelas 7-9)" }.take(50),
                "grade" to doc.grade.trim().take(40),
                "subject" to doc.subject.trim().ifBlank { "Umum" }.take(100),
                "topic" to doc.topic.trim().ifBlank { doc.title.ifBlank { "Materi" } }.take(200),
                "duration" to doc.duration.trim().take(60),
                "pedagogicalModel" to doc.pedagogicalModel.trim().take(80),
                "deepLearningPrinciples" to doc.deepLearningPrinciples.map { it.trim() }.filter { it.isNotEmpty() }.take(5),
                "graduateDimensions" to doc.graduateDimensions.map { it.trim() }.filter { it.isNotEmpty() }.take(8),
                "contentMarkdown" to doc.contentMarkdown.trim().ifBlank { "-" }.take(100_000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("shared_templates").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchTemplate(rawCode: String): Result<SharedTemplateRecord> {
        val code = normalizeCode(rawCode)
        val path = "shared_templates/$code"
        return try {
            requireSignedInUid()
            require(isValidCode(code)) { "Kode undangan MGMP/KKG harus 8–12 huruf/angka." }
            val snap = db.collection("shared_templates").document(code).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Kode undangan $code tidak ditemukan atau sudah dihapus."))
            }
            val record = snap.toObject(SharedTemplateRecord::class.java)
                ?: return Result.failure(IllegalStateException("Format template tidak dapat dibaca."))
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun buildShareMessage(code: String, docTitle: String, groupName: String, schoolName: String): String {
        val grp = groupName.ifBlank { "MGMP/KKG" }
        val fromSchool = schoolName.ifBlank { "AjarMerdeka" }
        return buildString {
            appendLine("Berbagi Perangkat Ajar ($grp)")
            appendLine("Judul: $docTitle")
            appendLine("Dari: $fromSchool")
            appendLine()
            appendLine("Kode Undangan AjarMerdeka: $code")
            appendLine("Tautan: ajarmerdeka://mgmp/$code")
            appendLine()
            append("Buka AjarMerdeka → Koleksi → Impor MGMP → masukkan kode $code untuk menyimpan salinan ke perangkat Anda.")
        }
    }

    companion object {
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val CODE_REGEX = Regex("^[A-Z0-9]{8,12}$")
    }
}
