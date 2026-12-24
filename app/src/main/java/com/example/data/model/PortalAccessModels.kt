package com.example.data.model

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

enum class AppPortalRole(
    val shortLabel: String,
    val title: String,
    val subtitle: String,
    val requiresPinByDefault: Boolean
) {
    ADMIN(
        shortLabel = "Admin",
        title = "Portal Admin Lembaga",
        subtitle = "Kelola PIN portal, audit log, identitas sekolah & tutup tahun",
        requiresPinByDefault = true
    ),
    KEPALA_SEKOLAH(
        shortLabel = "Kepsek",
        title = "Portal Kepala Sekolah",
        subtitle = "Dasbor eksekutif GTK, siswa, kas BOS, supervisi & pengesahan",
        requiresPinByDefault = true
    ),
    TAS(
        shortLabel = "TAS / TU",
        title = "Portal TAS / Tata Usaha",
        subtitle = "Data GTK, buku induk, surat TU, sarpras, kas BOS & kartu QR",
        requiresPinByDefault = true
    ),
    GURU(
        shortLabel = "Guru",
        title = "Portal Guru & Wali Kelas",
        subtitle = "RPP+, LKPD, buku nilai, katrol, LJK, CBT & analisis remedial",
        requiresPinByDefault = false
    ),
    SISWA_ORTU(
        shortLabel = "Siswa / Ortu",
        title = "Portal Siswa & Orang Tua",
        subtitle = "Laporan nilai, kehadiran, 7 kebiasaan & kontrol belajar (NIS + Tgl Lahir)",
        requiresPinByDefault = false
    )
}

data class PortalPinConfig(
    val roleKey: String,
    val saltHex: String = "",
    val pinHashHex: String = "",
    val isEnabled: Boolean = false
) {
    val isConfigured: Boolean get() = saltHex.isNotBlank() && pinHashHex.isNotBlank()
}

data class AuditLogEntry(
    val id: String,
    val timestampMillis: Long,
    val actorRole: String,
    val action: String,
    val detail: String
)

data class AcademicYearArchiveEntry(
    val id: String,
    val academicYear: String,
    val closedAtMillis: Long,
    val schoolName: String,
    val verificationCode: String,
    val totalStaff: Int,
    val totalStudents: Int,
    val totalDocs: Int,
    val totalGrades: Int,
    val financeBalance: Long
)

data class SchoolAnnouncementItem(
    val id: String,
    val title: String,
    val body: String,
    val audience: String = "Semua Warga Sekolah",
    val dateIso: String,
    val authorRole: String = "Admin",
    val pinned: Boolean = false
)

data class PortalAccessSnapshot(
    val activeRole: AppPortalRole = AppPortalRole.GURU,
    val pinConfigs: Map<String, PortalPinConfig> = emptyMap(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val yearArchives: List<AcademicYearArchiveEntry> = emptyList(),
    val showPortalOnLaunch: Boolean = false,
    val requireFaceForStudentPortal: Boolean = true,
    val recoverySaltHex: String = "",
    val recoveryCodeHashHex: String = "",
    val schoolStartTimeHm: String = "07:00",
    val kioskPinEnabled: Boolean = true,
    val autoLockMinutes: Int = 0, // 0 = nonaktif, 5/15/30 menit idle
    val announcements: List<SchoolAnnouncementItem> = emptyList()
) {
    val hasRecoveryCode: Boolean get() = recoverySaltHex.isNotBlank() && recoveryCodeHashHex.isNotBlank()
    fun pinConfigFor(role: AppPortalRole): PortalPinConfig =
        pinConfigs[role.name] ?: PortalPinConfig(roleKey = role.name, isEnabled = role.requiresPinByDefault)

    fun withAudit(actor: AppPortalRole, action: String, detail: String): PortalAccessSnapshot {
        val entry = AuditLogEntry(
            id = "aud_${System.currentTimeMillis()}_${auditLogs.size}",
            timestampMillis = System.currentTimeMillis(),
            actorRole = actor.shortLabel,
            action = action,
            detail = detail.take(180)
        )
        return copy(auditLogs = (listOf(entry) + auditLogs).take(150))
    }
}

object PortalPinSecurity {
    private val secureRandom = SecureRandom()

    fun newSaltHex(bytesLen: Int = 16): String {
        val buf = ByteArray(bytesLen)
        secureRandom.nextBytes(buf)
        return buf.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val payload = "$saltHex:$pin".toByteArray(Charsets.UTF_8)
        return md.digest(payload).joinToString("") { "%02x".format(it) }
    }

    fun createConfig(role: AppPortalRole, pin: String, enabled: Boolean = true): PortalPinConfig {
        val salt = newSaltHex()
        val hash = hashPin(pin.trim(), salt)
        return PortalPinConfig(
            roleKey = role.name,
            saltHex = salt,
            pinHashHex = hash,
            isEnabled = enabled
        )
    }

    fun verifyPin(inputPin: String, config: PortalPinConfig): Boolean {
        if (!config.isConfigured) return false
        val computed = hashPin(inputPin.trim(), config.saltHex)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            config.pinHashHex.toByteArray(Charsets.UTF_8)
        )
    }

    fun isValidPinFormat(pin: String): Boolean {
        val trimmed = pin.trim()
        return trimmed.length in 4..6 && trimmed.all { it.isDigit() }
    }

    fun generateVerificationCode(prefix: String = "SIM"): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val body = (1..8).map { chars[secureRandom.nextInt(chars.length)] }.joinToString("")
        return "$prefix-${body.take(4)}-${body.takeLast(4)}"
    }

    fun generateRecoveryCode(): String = generateVerificationCode("REC")

    fun hashRecoveryCode(rawCode: String, saltHex: String): String {
        val normalized = rawCode.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "")
        return hashPin(normalized, saltHex)
    }

    fun createRecoveryPair(): Pair<String, Pair<String, String>> {
        val code = generateRecoveryCode()
        val salt = newSaltHex()
        val hash = hashRecoveryCode(code, salt)
        return code to (salt to hash)
    }

    fun verifyRecoveryCode(inputCode: String, saltHex: String, expectedHashHex: String): Boolean {
        if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val computed = hashRecoveryCode(inputCode, saltHex)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHashHex.toByteArray(Charsets.UTF_8)
        )
    }
}

object StudentPortalMatcher {
    /**
     * Normalizes dates written as YYYY-MM-DD, DD-MM-YYYY, DD/MM/YYYY, or DDMMYYYY
     * into canonical YYYY-MM-DD format for reliable matching.
     */
    fun normalizeDateIso(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val digitsOnly = trimmed.filter { it.isDigit() }
        // YYYY-MM-DD
        Regex("""^(\d{4})[-/\.](\d{1,2})[-/\.](\d{1,2})$""").find(trimmed)?.let { m ->
            val (y, mo, d) = m.destructured
            return "${y}-${mo.padStart(2, '0')}-${d.padStart(2, '0')}"
        }
        // DD-MM-YYYY or DD/MM/YYYY
        Regex("""^(\d{1,2})[-/\.](\d{1,2})[-/\.](\d{4})$""").find(trimmed)?.let { m ->
            val (d, mo, y) = m.destructured
            return "${y}-${mo.padStart(2, '0')}-${d.padStart(2, '0')}"
        }
        // DDMMYYYY
        if (digitsOnly.length == 8) {
            val first4 = digitsOnly.take(4).toIntOrNull() ?: 0
            return if (first4 in 1990..2035) {
                "${digitsOnly.substring(0, 4)}-${digitsOnly.substring(4, 6)}-${digitsOnly.substring(6, 8)}"
            } else {
                "${digitsOnly.substring(4, 8)}-${digitsOnly.substring(2, 4)}-${digitsOnly.substring(0, 2)}"
            }
        }
        return trimmed
    }

    fun matchStudent(
        nisOrNisnInput: String,
        birthDateInput: String,
        masterStudents: List<StudentMasterRecord>
    ): StudentMasterRecord? {
        val cleanId = nisOrNisnInput.trim().filter { it.isLetterOrDigit() }.lowercase(Locale.ROOT)
        val normDob = normalizeDateIso(birthDateInput)
        if (cleanId.isEmpty() || normDob.isEmpty()) return null
        return masterStudents.firstOrNull { st ->
            val stNis = st.nis.trim().filter { it.isLetterOrDigit() }.lowercase(Locale.ROOT)
            val stNisn = st.nisn.trim().filter { it.isLetterOrDigit() }.lowercase(Locale.ROOT)
            val idMatch = (stNis.isNotEmpty() && stNis == cleanId) || (stNisn.isNotEmpty() && stNisn == cleanId)
            val stDob = normalizeDateIso(st.birthDateIso)
            idMatch && stDob.isNotEmpty() && stDob == normDob
        }
    }
}
