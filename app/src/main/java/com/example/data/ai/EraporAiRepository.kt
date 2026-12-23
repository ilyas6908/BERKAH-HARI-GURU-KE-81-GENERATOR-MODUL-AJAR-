package com.example.data.ai

import android.util.Log
import com.example.data.model.TeacherProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class EraporRequest(
    val studentName: String,
    val className: String,
    val subject: String,
    val topicFocus: String,
    val formativeScore: Double,
    val summativeScore: Double,
    val projectScore: Double,
    val finalScore: Double,
    val kktpThreshold: Double,
    val habitsSummary: String,
    val teacherNote: String,
    val toneLabel: String,
    val profile: TeacherProfile
)

data class EraporNarrativeResult(
    val achievementDescription: String,
    val improvementDescription: String,
    val combinedEraporParagraph: String,
    val homeroomNote: String
)

class EraporAiRepository {
    private val schema = Schema.obj(
        properties = mapOf(
            "achievementDescription" to Schema.string("Deskripsi capaian kompetensi tertinggi siswa (1 kalimat baku e-Rapor)"),
            "improvementDescription" to Schema.string("Deskripsi kompetensi yang perlu ditingkatkan/bimbingan (1 kalimat konstruktif)"),
            "combinedEraporParagraph" to Schema.string("Gabungan paragraf deskripsi e-Rapor siap salin (maks 300 karakter)"),
            "homeroomNote" to Schema.string("Catatan wali kelas yang memotivasi dan selaras karakter 7 Kebiasaan Anak Indonesia Hebat")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "resource_exhausted", "deadline exceeded").any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(25_000L) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(35_000L) { block(fallbackModel) }
    }

    suspend fun generateNarrative(req: EraporRequest): Result<EraporNarrativeResult> {
        val statusText = if (req.finalScore >= req.kktpThreshold) "Tuntas (Mencapai KKTP)" else "Perlu Bimbingan"
        val prompt = """
Anda adalah asisten penulisan deskripsi e-Rapor Kurikulum Merdeka resmi Kemendikdasmen (Permendikdasmen No. 10 & 13/2025).
Gunakan bahasa Indonesia baku, empatik, objektif, dan tidak melabeli negatif peserta didik.

DATA PESERTA DIDIK:
- Satuan Pendidikan: ${req.profile.schoolName}
- Nama Siswa: ${req.studentName}
- Kelas: ${req.className}
- Mata Pelajaran: ${req.subject}
- Lingkup Materi / Tujuan Pembelajaran Fokus: ${req.topicFocus.ifBlank { "Kompetensi esensial semester ini" }}
- Nilai Formatif: ${"%.1f".format(req.formativeScore)}
- Nilai Sumatif: ${"%.1f".format(req.summativeScore)}
- Nilai Proyek/Kokurikuler: ${"%.1f".format(req.projectScore)}
- Nilai Akhir: ${"%.1f".format(req.finalScore)} (Batas KKTP: ${req.kktpThreshold.toInt()} -> $statusText)
- Ringkasan Jurnal 7 Kebiasaan Anak Indonesia Hebat: ${req.habitsSummary.ifBlank { "Belum ada catatan kebiasaan spesifik" }}
- Catatan Tambahan Guru: ${req.teacherNote.ifBlank { "-" }}
- Gaya Bahasa: ${req.toneLabel}

Susun deskripsi capaian tertinggi, area penguatan/bimbingan, paragraf e-Rapor siap salin (maks 300 karakter), dan catatan wali kelas yang memotivasi.
        """.trimIndent()

        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Respons AI kosong."))
            }
            val json = JSONObject(jsonString)
            Result.success(
                EraporNarrativeResult(
                    achievementDescription = json.optString("achievementDescription").trim(),
                    improvementDescription = json.optString("improvementDescription").trim(),
                    combinedEraporParagraph = json.optString("combinedEraporParagraph").trim(),
                    homeroomNote = json.optString("homeroomNote").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "e-Rapor narrative generation timed out", e)
            Result.failure(IllegalStateException("Waktu pemrosesan habis. Silakan coba lagi."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "e-Rapor narrative generation failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "EraporAiRepository"
    }
}
