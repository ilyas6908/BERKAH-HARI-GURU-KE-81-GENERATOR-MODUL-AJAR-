package com.example.data.backup

import android.util.Base64
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class DecryptedBackupSummary(
    val plainJson: String,
    val sha256Hex: String,
    val createdAtIso: String,
    val schoolName: String
)

object EncryptedSchoolBackupCrypto {
    private const val FORMAT = "sim_sekolah_enc_v1"
    private const val ITERATIONS = 100_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }

    private fun sha256Hex(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    fun encryptEnvelope(
        plainJson: String,
        password: String,
        schoolName: String,
        createdAtIso: String
    ): Result<String> = runCatching {
        require(password.length >= 6) { "Kata sandi backup minimal 6 karakter." }
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plainBytes = plainJson.toByteArray(Charsets.UTF_8)
        val cipherBytes = cipher.doFinal(plainBytes)
        JSONObject().apply {
            put("format", FORMAT)
            put("schoolName", schoolName)
            put("createdAt", createdAtIso)
            put("iter", ITERATIONS)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("checksum", sha256Hex(plainBytes))
            put("payload", Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
        }.toString(2)
    }

    fun decryptEnvelope(envelopeJson: String, password: String): Result<DecryptedBackupSummary> = runCatching {
        require(password.isNotBlank()) { "Masukkan kata sandi backup." }
        val obj = JSONObject(envelopeJson.trim())
        require(obj.optString("format") == FORMAT) { "Format file backup terenkripsi tidak dikenali." }
        val salt = Base64.decode(obj.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(obj.getString("iv"), Base64.NO_WRAP)
        val cipherBytes = Base64.decode(obj.getString("payload"), Base64.NO_WRAP)
        val expectedChecksum = obj.optString("checksum")
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plainBytes = cipher.doFinal(cipherBytes)
        val actualChecksum = sha256Hex(plainBytes)
        if (expectedChecksum.isNotBlank() && !expectedChecksum.equals(actualChecksum, ignoreCase = true)) {
            error("Checksum integritas tidak cocok. File mungkin rusak.")
        }
        DecryptedBackupSummary(
            plainJson = String(plainBytes, Charsets.UTF_8),
            sha256Hex = actualChecksum,
            createdAtIso = obj.optString("createdAt"),
            schoolName = obj.optString("schoolName", "SIM Sekolah")
        )
    }
}
