package com.example.data.ai

import android.util.Log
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

data class EssayGradeDraft(
    val suggestedScore: Double,
    val feedback: String,
    val justification: String
)

class CbtAiGradingRepository {
    private val schema = Schema.obj(
        properties = mapOf(
            "suggestedScore" to Schema.double("Draf skor numerik dari 0 sampai skor maksimal soal"),
            "feedback" to Schema.string("Umpan balik singkat dan konstruktif untuk peserta didik (maks 2 kalimat)"),
            "justification" to Schema.string("Alasan penilaian berdasarkan rubrik/kunci jawaban")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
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
            Log.w(TAG, "Primary essay grading model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary essay grading transient error; failing over", e)
        }
        return withTimeout(35_000L) { block(fallbackModel) }
    }

    suspend fun draftEssayGrade(
        questionPrompt: String,
        rubric: String,
        maxPoints: Double,
        studentAnswer: String
    ): Result<EssayGradeDraft> {
        val prompt = """
Anda adalah asisten koreksi soal uraian guru Kurikulum Merdeka.
Berikan draf skor objektif (0 hingga $maxPoints) dan catatan singkat untuk guru (keputusan akhir tetap oleh guru).

SOAL: $questionPrompt
RUBRIK / KUNCI: ${rubric.ifBlank { "Nilai ketepatan konsep, kelengkapan argumen, dan kejelasan bahasa." }}
JAWABAN SISWA: $studentAnswer
        """.trimIndent()

        return try {
            val jsonStr = runWithFallback { model ->
                val buf = StringBuilder()
                model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
                buf.toString()
            }
            if (jsonStr.isBlank()) return Result.failure(IllegalStateException("Respons AI kosong."))
            val json = JSONObject(jsonStr)
            Result.success(
                EssayGradeDraft(
                    suggestedScore = json.optDouble("suggestedScore", 0.0).coerceIn(0.0, maxPoints),
                    feedback = json.optString("feedback"),
                    justification = json.optString("justification")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Batas waktu koreksi AI habis. Coba lagi."))
        } catch (e: Exception) {
            Log.e(TAG, "Essay grading failed", e)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "CbtAiGradingRepo"
    }
}
