package com.example.data.ai

import android.util.Log
import com.example.data.model.QuestionBankPackage
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionType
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

data class QuestionBankRequest(
    val subject: String,
    val grade: String,
    val phase: String,
    val topic: String,
    val count: Int,
    val difficultyLabel: String,
    val selectedTypes: List<QuestionType>,
    val profile: TeacherProfile
)

class QuestionBankAiRepository {
    private val itemSchema = Schema.obj(
        properties = mapOf(
            "number" to Schema.integer("Nomor urut soal"),
            "type" to Schema.enumeration(
                listOf("PG", "PG_KOMPLEKS", "MENJODOHKAN", "URAIAN"),
                "Jenis soal AKM/HOTS"
            ),
            "cognitiveLevel" to Schema.string("Level kognitif, mis. C4 Menganalisis / SOLO Relational"),
            "indicator" to Schema.string("Indikator soal terukur sesuai BSKAP 046/2025"),
            "stimulus" to Schema.string("Wacana/kasus/data kontekstual singkat (kosong jika tidak perlu)"),
            "questionText" to Schema.string("Pertanyaan jelas dan bebas ambigu"),
            "options" to Schema.array(
                items = Schema.string(),
                description = "Opsi A–D untuk PG/PG Kompleks, atau pasangan kiri untuk Menjodohkan, kosong untuk Uraian"
            ),
            "answerKey" to Schema.string("Kunci jawaban tepat atau poin jawaban ideal"),
            "scoringRubric" to Schema.string("Pedoman penskoran ringkas"),
            "maxPoints" to Schema.integer("Skor maksimal butir soal")
        )
    )

    private val packageSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Judul paket asesmen"),
            "items" to Schema.array(items = itemSchema, description = "Daftar butir soal")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = packageSchema
        maxOutputTokens = 8192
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

    suspend fun generatePackage(req: QuestionBankRequest): Result<QuestionBankPackage> {
        val typesLabel = req.selectedTypes.ifEmpty { listOf(QuestionType.PG, QuestionType.URAIAN) }
            .joinToString(", ") { "${it.name} (${it.label})" }
        val prompt = """
Anda adalah pakar penyusun asesmen HOTS & AKM Kurikulum Merdeka sesuai regulasi Kemendikdasmen terbaru (Permendikdasmen No. 10 & 13/2025, BSKAP No. 046/H/KR/2025).
Susun tepat ${req.count.coerceIn(3, 12)} butir soal berkualitas lengkap dengan kisi-kisi, stimulus kontekstual, kunci jawaban, dan pedoman penskoran.

SPESIFIKASI:
- Satuan Pendidikan: ${req.profile.schoolName}
- Mata Pelajaran: ${req.subject}
- Jenjang/Kelas/Fase: ${req.grade} (${req.phase})
- Topik / Materi: ${req.topic}
- Tingkat Kesulitan / HOTS: ${req.difficultyLabel}
- Proporsi Jenis Soal (gunakan variasi ini): $typesLabel

ATURAN:
- Untuk PG: berikan tepat 4 opsi berawalan "A. ", "B. ", "C. ", "D. " dan answerKey misalnya "B".
- Untuk PG_KOMPLEKS: berikan 4 opsi berawalan "A. " s.d. "D. " dan answerKey misalnya "A, C".
- Untuk MENJODOHKAN: tuliskan daftar pasangan kiri & kanan yang jelas di options dan pasangan benar di answerKey.
- Untuk URAIAN: options boleh kosong [], berikan stimulus pemecahan masalah nyata dan rubrik penskoran bertingkat.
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
            val root = JSONObject(jsonString)
            val title = root.optString("title").ifBlank { "Bank Soal ${req.subject}: ${req.topic}" }
            val arr = root.optJSONArray("items") ?: return Result.failure(IllegalStateException("Daftar soal tidak ditemukan."))
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val optsArr = obj.optJSONArray("options")
                    val opts = buildList {
                        if (optsArr != null) {
                            for (j in 0 until optsArr.length()) {
                                val text = optsArr.optString(j).trim()
                                if (text.isNotBlank()) add(text)
                            }
                        }
                    }
                    add(
                        QuestionItem(
                            number = obj.optInt("number", i + 1),
                            type = QuestionType.fromRaw(obj.optString("type")),
                            cognitiveLevel = obj.optString("cognitiveLevel", "C4 Menganalisis"),
                            indicator = obj.optString("indicator"),
                            stimulus = obj.optString("stimulus"),
                            questionText = obj.optString("questionText"),
                            options = opts,
                            answerKey = obj.optString("answerKey"),
                            scoringRubric = obj.optString("scoringRubric"),
                            maxPoints = obj.optInt("maxPoints", 10).coerceIn(1, 100)
                        )
                    )
                }
            }
            Result.success(
                QuestionBankPackage(
                    title = title,
                    subject = req.subject,
                    grade = req.grade,
                    phase = req.phase,
                    topic = req.topic,
                    difficultyLabel = req.difficultyLabel,
                    items = items
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Question bank generation timed out", e)
            Result.failure(IllegalStateException("Waktu pemrosesan habis. Coba kurangi jumlah soal atau ulangi."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Question bank generation failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "QuestionBankAiRepo"
    }
}
