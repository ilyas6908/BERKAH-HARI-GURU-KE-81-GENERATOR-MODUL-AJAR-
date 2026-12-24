package com.example.data.model

import android.content.Context
import com.example.data.agenda.CalendarDateUtils
import com.example.ui.components.ExamFollowUpWhatsApp
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceLandmark
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Encodes/decodes student attendance QR payloads:
 * SIMSEKOLAH|NIS:<nis>|NAMA:<name>|KELAS:<class>|NPSN:<npsn>
 */
data class ParsedStudentQr(
    val nis: String,
    val name: String,
    val className: String = "",
    val npsn: String = "",
    val raw: String = ""
)

object StudentQrPayload {
    private const val PREFIX = "SIMSEKOLAH"

    fun encode(student: StudentMasterRecord, schoolNpsn: String = ""): String {
        val id = student.nis.trim().ifBlank { student.nisn.trim() }.ifBlank { student.id }
        val cleanName = student.name.replace("|", " ").trim()
        val cleanCls = student.className.replace("|", " ").trim()
        val cleanNpsn = schoolNpsn.replace("|", " ").trim()
        return "$PREFIX|NIS:$id|NAMA:$cleanName|KELAS:$cleanCls|NPSN:$cleanNpsn"
    }

    fun decode(raw: String): ParsedStudentQr? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("$PREFIX|", ignoreCase = true)) {
            val map = mutableMapOf<String, String>()
            trimmed.split("|").drop(1).forEach { part ->
                val idx = part.indexOf(':')
                if (idx > 0) {
                    map[part.substring(0, idx).uppercase(Locale.ROOT)] = part.substring(idx + 1).trim()
                }
            }
            val nis = map["NIS"].orEmpty()
            val name = map["NAMA"].orEmpty()
            if (nis.isNotBlank() || name.isNotBlank()) {
                return ParsedStudentQr(
                    nis = nis,
                    name = name,
                    className = map["KELAS"].orEmpty(),
                    npsn = map["NPSN"].orEmpty(),
                    raw = trimmed
                )
            }
        }
        // Fallback: JSON payload or bare NIS/NISN
        if (trimmed.startsWith("{")) {
            runCatching {
                val obj = JSONObject(trimmed)
                val nis = obj.optString("nis").ifBlank { obj.optString("nisn") }
                val name = obj.optString("name").ifBlank { obj.optString("nama") }
                if (nis.isNotBlank() || name.isNotBlank()) {
                    return ParsedStudentQr(
                        nis = nis,
                        name = name,
                        className = obj.optString("className").ifBlank { obj.optString("kelas") },
                        raw = trimmed
                    )
                }
            }
        }
        val clean = trimmed.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        return if (clean.length in 3..32) {
            ParsedStudentQr(nis = clean, name = "", raw = trimmed)
        } else null
    }

    fun matchStudent(
        qr: ParsedStudentQr,
        students: List<StudentMasterRecord>
    ): StudentMasterRecord? {
        val qId = qr.nis.trim().filter { it.isLetterOrDigit() }.lowercase(Locale.ROOT)
        if (qId.isNotEmpty()) {
            students.firstOrNull { st ->
                val sNis = st.nis.trim().filter { it.isLetterOrDigit() }.lowercase(Locale.ROOT)
                val sNisn = st.nisn.trim().filter { it.isLetterOrDigit() }.lowercase(Locale.ROOT)
                val sId = st.id.trim().filter { it.isLetterOrDigit() }.lowercase(Locale.ROOT)
                (sNis.isNotEmpty() && sNis == qId) ||
                    (sNisn.isNotEmpty() && sNisn == qId) ||
                    (sId.isNotEmpty() && sId == qId)
            }?.let { return it }
        }
        if (qr.name.isNotBlank()) {
            return students.firstOrNull {
                it.name.equals(qr.name, ignoreCase = true) &&
                    (qr.className.isBlank() || it.className.equals(qr.className, ignoreCase = true))
            }
        }
        return null
    }

    fun buildCloudLookupId(schoolCode: String, nisOrNisn: String, dobIso: String): String {
        val cleanCode = schoolCode.trim().uppercase(Locale.ROOT)
        val cleanId = nisOrNisn.trim().filter { it.isLetterOrDigit() }.lowercase(Locale.ROOT)
        val normDob = StudentPortalMatcher.normalizeDateIso(dobIso)
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest("$cleanCode:$cleanId:$normDob".toByteArray(Charsets.UTF_8))
        return "st_" + digest.joinToString("") { "%02x".format(it) }.take(28)
    }
}

/**
 * On-device geometric face signature extractor & matcher powered by ML Kit Face Detection.
 * Stores ONLY normalized landmark distance ratios (never raw photos) locally on the device.
 */
object FaceSignatureMatcher {
    const val DEFAULT_MATCH_THRESHOLD = 0.80f

    fun extractVector(face: Face): FloatArray? {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position ?: return null
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position ?: return null
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position ?: return null
        val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position ?: return null

        val eyeDist = hypot(rightEye.x - leftEye.x, rightEye.y - leftEye.y)
        if (eyeDist < 12f) return null

        val eyeMidX = (leftEye.x + rightEye.x) / 2f
        val eyeMidY = (leftEye.y + rightEye.y) / 2f
        val mouthMidX = (mouthLeft.x + mouthRight.x) / 2f
        val mouthMidY = (mouthLeft.y + mouthRight.y) / 2f
        val box = face.boundingBox

        fun dist(x1: Float, y1: Float, x2: Float, y2: Float) = hypot(x2 - x1, y2 - y1) / eyeDist

        val leftCheek = face.getLandmark(FaceLandmark.LEFT_CHEEK)?.position
        val rightCheek = face.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position
        val cheekWidth = if (leftCheek != null && rightCheek != null) {
            dist(leftCheek.x, leftCheek.y, rightCheek.x, rightCheek.y)
        } else {
            box.width().toFloat() / eyeDist * 0.78f
        }

        val yawNorm = (face.headEulerAngleY / 45f).coerceIn(-1f, 1f)
        val pitchNorm = (face.headEulerAngleX / 45f).coerceIn(-1f, 1f)

        return floatArrayOf(
            dist(eyeMidX, eyeMidY, nose.x, nose.y),
            dist(leftEye.x, leftEye.y, nose.x, nose.y),
            dist(rightEye.x, rightEye.y, nose.x, nose.y),
            dist(eyeMidX, eyeMidY, mouthMidX, mouthMidY),
            dist(nose.x, nose.y, mouthMidX, mouthMidY),
            dist(nose.x, nose.y, mouthBottom.x, mouthBottom.y),
            dist(mouthLeft.x, mouthLeft.y, mouthRight.x, mouthRight.y),
            dist(leftEye.x, leftEye.y, mouthLeft.x, mouthLeft.y),
            dist(rightEye.x, rightEye.y, mouthRight.x, mouthRight.y),
            cheekWidth,
            (box.height().toFloat() / box.width().coerceAtLeast(1).toFloat()),
            (box.width().toFloat() / eyeDist),
            abs(nose.y - eyeMidY) / (box.height().coerceAtLeast(1).toFloat()),
            abs(mouthBottom.y - eyeMidY) / (box.height().coerceAtLeast(1).toFloat()),
            // Damp pose sensitivity by keeping small weight
            yawNorm * 0.1f,
            pitchNorm * 0.1f
        )
    }

    fun isFaceCenteredAndLive(face: Face): Pair<Boolean, String> {
        if (abs(face.headEulerAngleY) > 22f || abs(face.headEulerAngleX) > 22f) {
            return false to "Hadapkan wajah lurus ke kamera."
        }
        val leftOpen = face.leftEyeOpenProbability
        val rightOpen = face.rightEyeOpenProbability
        if (leftOpen != null && rightOpen != null && leftOpen < 0.25f && rightOpen < 0.25f) {
            return false to "Buka kedua mata untuk verifikasi."
        }
        if (face.boundingBox.width() < 90 || face.boundingBox.height() < 90) {
            return false to "Dekatkan wajah ke bingkai kamera."
        }
        return true to "Wajah terdeteksi jelas & siap diverifikasi."
    }

    fun encodeTemplate(vector: FloatArray): String {
        val arr = JSONArray()
        vector.forEach { arr.put(it.toDouble()) }
        return JSONObject().apply {
            put("v", 1)
            put("vec", arr)
        }.toString()
    }

    fun decodeTemplate(json: String): FloatArray? = runCatching {
        if (json.isBlank()) return@runCatching null
        val obj = JSONObject(json)
        val arr = obj.optJSONArray("vec") ?: return@runCatching null
        FloatArray(arr.length()) { i -> arr.optDouble(i, 0.0).toFloat() }
    }.getOrNull()

    /**
     * Averages multiple live face captures into a single stable reference template.
     */
    fun averageVectors(samples: List<FloatArray>): FloatArray? {
        if (samples.isEmpty()) return null
        val len = samples.first().size
        val avg = FloatArray(len)
        samples.forEach { s ->
            if (s.size == len) {
                for (i in 0 until len) avg[i] += s[i]
            }
        }
        for (i in 0 until len) avg[i] /= samples.size.toFloat()
        return avg
    }

    /**
     * Returns similarity score in 0..1 using combined weighted distance + cosine check.
     */
    fun similarity(a: FloatArray, b: FloatArray): Float {
        if (a.isEmpty() || a.size != b.size) return 0f
        var sqDiff = 0.0
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in a.indices) {
            val d = (a[i] - b[i]).toDouble()
            sqDiff += d * d
            dot += (a[i] * b[i]).toDouble()
            normA += (a[i] * a[i]).toDouble()
            normB += (b[i] * b[i]).toDouble()
        }
        val rmse = sqrt(sqDiff / a.size)
        val distScore = (1.0 - (rmse / 0.45)).coerceIn(0.0, 1.0)
        val denom = sqrt(normA * normB)
        val cosScore = if (denom > 1e-6) (dot / denom).coerceIn(0.0, 1.0) else 0.0
        return ((distScore * 0.72) + (cosScore * 0.28)).toFloat().coerceIn(0f, 1f)
    }

    fun findBestMatch(
        liveVector: FloatArray,
        students: List<StudentMasterRecord>,
        threshold: Float = DEFAULT_MATCH_THRESHOLD
    ): Pair<StudentMasterRecord, Float>? {
        var bestStudent: StudentMasterRecord? = null
        var bestScore = 0f
        students.forEach { st ->
            val tpl = decodeTemplate(st.faceTemplateJson) ?: return@forEach
            val sc = similarity(liveVector, tpl)
            if (sc > bestScore) {
                bestScore = sc
                bestStudent = st
            }
        }
        val found = bestStudent ?: return null
        return if (bestScore >= threshold) found to bestScore else null
    }
}

object AttendanceParentWhatsApp {
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID"))

    fun nowTimeLabel(): String = timeFmt.format(Date())

    fun buildDailyReportMessage(
        studentName: String,
        nis: String,
        className: String,
        dateIso: String,
        timeLabel: String,
        status: AttendanceStatus,
        verifyMethod: String,
        profile: TeacherProfile,
        lateMinutes: Int = 0
    ): String = buildString {
        val statusIcon = when {
            status == AttendanceStatus.HADIR && lateMinutes > 0 -> "HADIR (Terlambat $lateMinutes mnt) ⏰"
            status == AttendanceStatus.HADIR -> "HADIR ✅"
            status == AttendanceStatus.IZIN -> "IZIN 📝"
            status == AttendanceStatus.SAKIT -> "SAKIT 🏥"
            else -> "TIDAK HADIR / ALPA ⚠️"
        }
        val methodLabel = when (verifyMethod.uppercase(Locale.ROOT)) {
            "QR+WAJAH" -> "QR Code + Verifikasi Wajah"
            "QR" -> "Scan QR Code"
            "WAJAH" -> "Deteksi Wajah"
            else -> "Input Guru / Wali Kelas"
        }
        appendLine("Assalamu'alaikum / Salam hormat Bapak/Ibu Orang Tua/Wali,")
        appendLine()
        appendLine("Informasi kehadiran ananda dari *${profile.schoolName.ifBlank { "SIM Sekolah" }}*:")
        appendLine("• Nama: *$studentName*")
        if (nis.isNotBlank()) appendLine("• NIS: *$nis*")
        appendLine("• Kelas: $className")
        appendLine("• Tanggal: ${CalendarDateUtils.formatDisplayDate(dateIso)}")
        if (timeLabel.isNotBlank()) appendLine("• Waktu Tercatat: $timeLabel WIB")
        appendLine("• Status: *$statusIcon*")
        appendLine("• Metode Absen: $methodLabel")
        appendLine()
        if (status == AttendanceStatus.ALPA) {
            appendLine("Mohon konfirmasi bila ananda berhalangan hadir hari ini. Terima kasih 🙏")
        } else {
            appendLine("Terima kasih atas dukungan Bapak/Ibu dalam memantau kehadiran & semangat belajar ananda 🙏")
        }
        appendLine("Hormat kami, *${profile.teacherName.ifBlank { "Wali Kelas" }}*")
    }

    fun buildAccessCardMessage(
        student: StudentMasterRecord,
        schoolCode: String,
        profile: TeacherProfile
    ): String = buildString {
        val dobDisplay = student.birthDateIso.ifBlank { "(hubungi admin/wali kelas)" }
        appendLine("Assalamu'alaikum / Salam hormat Bapak/Ibu Orang Tua dari *${student.name}* (${student.className}),")
        appendLine()
        appendLine("Berikut *Kartu Akses Portal Siswa & Orang Tua* di *${profile.brandedAppName()}*:")
        appendLine("• Nama Siswa: *${student.name}*")
        appendLine("• NIS / NISN: *${student.nis.ifBlank { student.nisn.ifBlank { "-" } }}*")
        appendLine("• Tanggal Lahir (Password): *$dobDisplay*")
        if (schoolCode.isNotBlank()) appendLine("• Kode Cloud Lembaga: *$schoolCode*")
        appendLine("• Verifikasi Wajah Siswa: ${if (student.faceTemplateJson.isNotBlank()) "Sudah terdaftar ✅" else "Belum terdaftar (hubungi wali kelas)"}")
        appendLine()
        appendLine("Cara masuk: Buka Portal Siswa / Orang Tua → masukkan NIS/NISN & Tanggal Lahir untuk memantau nilai, kehadiran, 7 Kebiasaan & catatan guru.")
    }

    fun buildBulkDailySummary(
        dateIso: String,
        classFilter: String,
        entries: List<AttendanceEntryItem>,
        profile: TeacherProfile
    ): String = buildString {
        appendLine("*Rekap Kehadiran — ${profile.schoolName.ifBlank { "SIM Sekolah" }}*")
        appendLine("Tanggal: ${CalendarDateUtils.formatDisplayDate(dateIso)}")
        appendLine("Kelas: ${classFilter.ifBlank { "Semua Kelas" }}")
        appendLine()
        val hadir = entries.count { it.status == AttendanceStatus.HADIR }
        val izin = entries.count { it.status == AttendanceStatus.IZIN }
        val sakit = entries.count { it.status == AttendanceStatus.SAKIT }
        val alpa = entries.count { it.status == AttendanceStatus.ALPA }
        appendLine("Ringkasan: Hadir $hadir • Izin $izin • Sakit $sakit • Alpa $alpa")
        val absents = entries.filter { it.status != AttendanceStatus.HADIR }
        if (absents.isNotEmpty()) {
            appendLine()
            appendLine("Catatan siswa tidak hadir:")
            absents.forEach { e ->
                appendLine("- ${e.studentName} (${e.className}): ${e.status.label}")
            }
        }
        appendLine()
        append("Wali Kelas / Guru: ${profile.teacherName}")
    }

    fun buildMissingStudentsMessage(
        dateIso: String,
        schoolStartHm: String,
        classFilter: String,
        missingStudents: List<StudentMasterRecord>,
        profile: TeacherProfile
    ): String = buildString {
        appendLine("*Pengingat Kehadiran — ${profile.schoolName.ifBlank { "SIM Sekolah" }}*")
        appendLine("Tanggal: ${CalendarDateUtils.formatDisplayDate(dateIso)} (Batas masuk: $schoolStartHm WIB)")
        appendLine("Kelas: ${classFilter.ifBlank { "Semua Kelas" }}")
        appendLine()
        appendLine("Berikut ananda yang *belum tercatat hadir* hari ini (${missingStudents.size} siswa):")
        missingStudents.forEachIndexed { idx, st ->
            appendLine("${idx + 1}. ${st.name} (${st.className})")
        }
        appendLine()
        append("Mohon konfirmasi bila berhalangan/izin/sakit melalui Portal Orang Tua atau balas pesan ini. Terima kasih 🙏")
    }

    fun sendOrShare(context: Context, message: String, rawPhone: String = "") {
        ExamFollowUpWhatsApp.sendOrShare(context, message, rawPhone)
    }
}
