package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.LjkAnswerKey
import com.example.data.model.LjkMatrixLabelMode
import com.example.data.model.LjkPresets
import com.example.data.model.LjkScoringEngine
import com.example.data.model.LjkStudentCorrection
import com.example.data.model.LjkTemplate
import com.example.data.model.RosterStudent
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

data class LjkScanResult(
    val detectedName: String,
    val detectedParticipantNumber: String,
    val detectedClass: String,
    val detectedSubject: String,
    val matchedStudent: RosterStudent?,
    val correction: LjkStudentCorrection,
    val summaryNote: String
)

private const val LJK_TAG = "LjkAiScanner"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class LjkAiScannerRepository {

    private val templateSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "templateName" to Schema.string(description = "Nama ringkas template LJK"),
                "examTitle" to Schema.string(description = "Judul ujian pada kop LJK"),
                "academicYear" to Schema.string(description = "Tahun pelajaran jika terbaca"),
                "pgCount" to Schema.integer(description = "Jumlah soal Pilihan Ganda biasa (0 jika tidak ada)"),
                "pgOptionsCount" to Schema.integer(description = "Jumlah opsi PG per nomor, misalnya 4 (A-D) atau 5 (A-E)"),
                "complexCount" to Schema.integer(description = "Jumlah soal Pilihan Ganda Kompleks / kotak angka 1-4 (0 jika tidak ada)"),
                "complexOptionsCount" to Schema.integer(description = "Jumlah pilihan kotak pada bagian II (misal 4)"),
                "matrixCount" to Schema.integer(description = "Jumlah nomor pada bagian matriks B/R-S/TR atau B-S (0 jika tidak ada)"),
                "matrixSubItems" to Schema.integer(description = "Jumlah baris sub-pernyataan per nomor matriks (misal 4)"),
                "matrixLeftLabel" to Schema.string(description = "Label kolom kiri matriks, misal B/R atau B atau Y"),
                "matrixRightLabel" to Schema.string(description = "Label kolom kanan matriks, misal S/TR atau S atau T"),
                "hasEssaySection" to Schema.boolean(description = "True jika terdapat bagian garis Uraian/Esai"),
                "estimatedEssayCount" to Schema.integer(description = "Estimasi jumlah soal uraian (default 5 jika ada garis esai)"),
                "subjectChoices" to Schema.array(items = Schema.string(), description = "Daftar mata pelajaran pada LJK jika ada")
            )
        )
    }

    private val scanSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "detectedName" to Schema.string(description = "Nama peserta yang tertulis di LJK"),
                "detectedNumber" to Schema.string(description = "Nomor peserta dari kotak atau bulatan"),
                "detectedClass" to Schema.string(description = "Kelas yang tertulis"),
                "detectedSubject" to Schema.string(description = "Mata pelajaran yang dihitamkan/dicentang"),
                "pgAnswers" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "q" to Schema.integer(),
                            "ans" to Schema.string(description = "Huruf A-E yang paling hitam, kosong jika tidak dijawab, atau DOUBLE jika lebih dari satu")
                        )
                    )
                ),
                "complexAnswers" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "q" to Schema.integer(),
                            "nums" to Schema.array(items = Schema.integer(), description = "Angka 1..4 yang dihitamkan/disilang")
                        )
                    )
                ),
                "matrixAnswers" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "q" to Schema.integer(),
                            "subs" to Schema.array(
                                items = Schema.obj(
                                    properties = mapOf(
                                        "s" to Schema.integer(description = "Baris sub-item 1..N"),
                                        "choice" to Schema.string(description = "L untuk kolom kiri (B/R atau B), R untuk kolom kanan (S/TR atau S), kosong jika kosong, DOUBLE jika keduanya")
                                    )
                                )
                            )
                        )
                    )
                ),
                "flagged" to Schema.array(items = Schema.string(), description = "Daftar nomor/bagian yang meragukan, coretan ganda, atau buram"),
                "summaryNote" to Schema.string(description = "Ringkasan singkat kondisi pembacaan LJK")
            )
        )
    }

    private fun templateModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = templateSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun scanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scanSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryTemplateModel by lazy { templateModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackTemplateModel by lazy { templateModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }
    private val primaryScanModel by lazy { scanModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackScanModel by lazy { scanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.ROOT)
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(LJK_TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(LJK_TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun prepareBitmap(source: Bitmap, maxDim: Int = 1600): Bitmap {
        val w = source.width
        val h = source.height
        val largest = maxOf(w, h)
        if (largest <= maxDim) return source
        val scale = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (w * scale).toInt().coerceAtLeast(1),
            (h * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    suspend fun detectTemplateFromPhoto(
        photo: Bitmap,
        currentBase: LjkTemplate
    ): Result<LjkTemplate> = try {
        val safeBmp = prepareBitmap(photo)
        val prompt = content {
            image(safeBmp)
            text(
                "Analisis foto Lembar Jawaban Komputer (LJK) ini secara presisi. " +
                    "Deteksi judul ujian, tahun pelajaran, jumlah soal Bagian I Pilihan Ganda (pgCount) dan opsi (4=A-D atau 5=A-E), " +
                    "jumlah soal Bagian II PG Kompleks/kotak angka 1-4 (complexCount & complexOptionsCount), " +
                    "jumlah soal Bagian III matriks dua kolom seperti B/R vs S/TR atau Benar vs Salah (matrixCount & matrixSubItems per nomor), " +
                    "apakah ada bagian IV garis Uraian/Esai, serta daftar mata pelajaran pada LJK."
            )
        }
        val jsonStr = runWithFallback(primaryTemplateModel, fallbackTemplateModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val o = JSONObject(jsonStr)
        val pgC = o.optInt("pgCount", currentBase.pgCount).coerceIn(0, 60)
        val pgOpt = o.optInt("pgOptionsCount", 4).coerceIn(3, 5)
        val cxC = o.optInt("complexCount", 0).coerceIn(0, 20)
        val cxOpt = o.optInt("complexOptionsCount", 4).coerceIn(2, 6)
        val mxC = o.optInt("matrixCount", 0).coerceIn(0, 20)
        val mxSub = o.optInt("matrixSubItems", 4).coerceIn(1, 6)
        val leftLbl = o.optString("matrixLeftLabel", "B/R").uppercase(Locale.ROOT)
        val lblMode = when {
            leftLbl.contains("B/R") -> LjkMatrixLabelMode.BR_STR
            leftLbl.startsWith("Y") -> LjkMatrixLabelMode.YA_TIDAK
            else -> LjkMatrixLabelMode.BENAR_SALAH
        }
        val hasEssay = o.optBoolean("hasEssaySection", false)
        val essayC = if (hasEssay) o.optInt("estimatedEssayCount", 5).coerceIn(1, 15) else 0
        val subsArr = o.optJSONArray("subjectChoices")
        val subs = if (subsArr != null && subsArr.length() > 0) {
            (0 until subsArr.length()).mapNotNull { subsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else LjkPresets.defaultSubjects

        // Smart default proportional weights summing to 100
        val activeSections = listOf(pgC > 0, cxC > 0, mxC > 0, essayC > 0).count { it }.coerceAtLeast(1)
        val (pgW, cxW, mxW, esW) = if (pgC == 30 && cxC == 5 && mxC == 5 && essayC > 0) {
            listOf(30.0, 20.0, 20.0, 30.0)
        } else if (activeSections == 1 && pgC > 0) {
            listOf(100.0, 0.0, 0.0, 0.0)
        } else {
            val base = (100.0 / activeSections).toInt().toDouble()
            listOf(
                if (pgC > 0) base else 0.0,
                if (cxC > 0) base else 0.0,
                if (mxC > 0) base else 0.0,
                if (essayC > 0) 100.0 - (listOf(pgC > 0, cxC > 0, mxC > 0).count { it } * base) else 0.0
            )
        }

        Result.success(
            currentBase.copy(
                id = "tpl_scan_${System.currentTimeMillis()}",
                name = o.optString("templateName", "Template Hasil Scan Foto").ifBlank { "Template Hasil Scan Foto" },
                examTitle = o.optString("examTitle", currentBase.examTitle).ifBlank { currentBase.examTitle },
                academicYear = o.optString("academicYear", currentBase.academicYear).ifBlank { currentBase.academicYear },
                pgCount = pgC,
                pgOptionsCount = pgOpt,
                pgWeightPoints = pgW,
                complexCount = cxC,
                complexOptionsCount = cxOpt,
                complexWeightPoints = cxW,
                matrixCount = mxC,
                matrixSubItems = mxSub,
                matrixLabelMode = lblMode,
                matrixWeightPoints = mxW,
                essayCount = essayC,
                essayWeightPoints = esW,
                subjectChoices = subs
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(LJK_TAG, "Template detection failed", e)
        Result.failure(e)
    }

    suspend fun scanStudentLjk(
        photo: Bitmap,
        template: LjkTemplate,
        classStudents: List<RosterStudent>,
        preferredStudent: RosterStudent? = null
    ): Result<LjkScanResult> = try {
        val safeBmp = prepareBitmap(photo)
        val letters = template.optionLetters().joinToString(",")
        val prompt = content {
            image(safeBmp)
            text(
                "Baca jawaban siswa dari foto LJK ini sesuai template:\n" +
                    "- Bagian I Pilihan Ganda: ${template.pgCount} soal (opsi: $letters).\n" +
                    "- Bagian II PG Kompleks/kotak angka: ${template.complexCount} soal (kotak 1..${template.complexOptionsCount}).\n" +
                    "- Bagian III Matriks ${template.matrixLabelMode.leftLabel} (L) vs ${template.matrixLabelMode.rightLabel} (R): " +
                    "${template.matrixCount} nomor × ${template.matrixSubItems} baris sub-item.\n" +
                    "Baca pula Nama Peserta, Nomor Peserta, Kelas, dan Mata Pelajaran yang dihitamkan. " +
                    "Jika sebuah soal kosong isi \"\", jika lebih dari satu bulatan dihitamkan atau meragukan isi \"DOUBLE\" dan catat pada array flagged. " +
                    "Kembalikan semua nomor Bagian I (1..${template.pgCount}), Bagian II (1..${template.complexCount}), dan Bagian III (1..${template.matrixCount})."
            )
        }
        val jsonStr = runWithFallback(primaryScanModel, fallbackScanModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val o = JSONObject(jsonStr)
        val detName = o.optString("detectedName", "").trim()
        val detNum = o.optString("detectedNumber", "").trim()
        val detClass = o.optString("detectedClass", "").trim()
        val detSub = o.optString("detectedSubject", "").trim()

        val pgMap = mutableMapOf<Int, String>()
        o.optJSONArray("pgAnswers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val q = item.optInt("q", 0)
                if (q in 1..template.pgCount) {
                    pgMap[q] = item.optString("ans", "").trim().uppercase(Locale.ROOT)
                }
            }
        }
        val cxMap = mutableMapOf<Int, Set<Int>>()
        o.optJSONArray("complexAnswers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val q = item.optInt("q", 0)
                if (q !in 1..template.complexCount) continue
                val nArr = item.optJSONArray("nums") ?: continue
                cxMap[q] = (0 until nArr.length())
                    .mapNotNull { nArr.optInt(it).takeIf { n -> n in 1..template.complexOptionsCount } }
                    .toSet()
            }
        }
        val mxMap = mutableMapOf<Int, Map<Int, String>>()
        o.optJSONArray("matrixAnswers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val q = item.optInt("q", 0)
                if (q !in 1..template.matrixCount) continue
                val sArr = item.optJSONArray("subs") ?: continue
                val row = mutableMapOf<Int, String>()
                for (j in 0 until sArr.length()) {
                    val sub = sArr.optJSONObject(j) ?: continue
                    val si = sub.optInt("s", 0)
                    if (si in 1..template.matrixSubItems) {
                        row[si] = sub.optString("choice", "").trim().uppercase(Locale.ROOT)
                    }
                }
                mxMap[q] = row
            }
        }
        val flags = buildList {
            o.optJSONArray("flagged")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }
        val matched = preferredStudent ?: LjkScoringEngine.matchStudentFromRoster(detName, detNum, classStudents)
        val studentName = matched?.name ?: detName.ifBlank { "Siswa Belum Teridentifikasi" }
        val correction = LjkStudentCorrection(
            id = "ljk_c_${System.currentTimeMillis()}",
            studentName = studentName,
            nisn = matched?.nisn.orEmpty(),
            className = matched?.className?.ifBlank { template.className } ?: template.className,
            participantNumber = detNum,
            detectedSubject = detSub,
            pgAnswers = pgMap,
            complexAnswers = cxMap,
            matrixAnswers = mxMap,
            flaggedQuestions = flags,
            scanSourceLabel = "Scan AI",
            verifiedByTeacher = false,
            note = o.optString("summaryNote", "")
        )
        Result.success(
            LjkScanResult(
                detectedName = detName,
                detectedParticipantNumber = detNum,
                detectedClass = detClass,
                detectedSubject = detSub,
                matchedStudent = matched,
                correction = correction,
                summaryNote = o.optString("summaryNote", "Scan selesai.")
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(LJK_TAG, "Student LJK scan failed", e)
        Result.failure(e)
    }

    suspend fun scanAnswerKeyFromPhoto(
        photo: Bitmap,
        template: LjkTemplate
    ): Result<LjkAnswerKey> = scanStudentLjk(
        photo = photo,
        template = template,
        classStudents = emptyList()
    ).map { res ->
        val pgValid = res.correction.pgAnswers
            .filterValues { it in template.optionLetters() }
        val mxValid = res.correction.matrixAnswers.mapValues { (_, row) ->
            row.filterValues { it == "L" || it == "R" }
        }
        val defaultMax = if (template.essayCount > 0) template.essayWeightPoints / template.essayCount else 0.0
        LjkAnswerKey(
            pg = pgValid,
            complex = res.correction.complexAnswers,
            matrix = mxValid,
            essayMaxPerQuestion = (1..template.essayCount).associateWith { defaultMax }
        )
    }
}
