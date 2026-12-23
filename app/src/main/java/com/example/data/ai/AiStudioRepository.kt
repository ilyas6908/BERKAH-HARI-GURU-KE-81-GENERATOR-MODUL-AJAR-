package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.model.AssistantRole
import com.example.data.model.IllustrationRatioPreset
import com.example.data.model.IllustrationStyle
import com.example.data.model.LkpdActivityBlock
import com.example.data.model.LkpdTemplateStyle
import com.example.data.model.StructuredLkpd
import com.example.data.model.TeacherChatMessage
import com.example.data.model.TeacherProfile
import com.example.data.model.VoiceTranscriptionMode
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import org.json.JSONArray
import org.json.JSONObject

data class LkpdGenerationRequest(
    val templateStyle: LkpdTemplateStyle,
    val educationLevel: String,
    val phase: String,
    val grade: String,
    val subject: String,
    val topic: String,
    val duration: String,
    val dimensions: List<String>,
    val customVisualNote: String,
    val profile: TeacherProfile
)

class AiStudioRepository {

    private val generalModel by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
    }

    private val squareImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val wideImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private val lkpdSchema by lazy {
        val activityBlockSchema = Schema.obj(
            properties = mapOf(
                "stageTitle" to Schema.string(description = "Judul misi/tahap aktivitas LKPD"),
                "deepLearningBadge" to Schema.string(description = "Label tahap Deep Learning misal Understand • Mindful"),
                "instructions" to Schema.string(description = "Instruksi kerja ramah siswa"),
                "tasks" to Schema.array(
                    items = Schema.string(),
                    description = "2 sampai 4 pertanyaan/tugas HOTS untuk siswa"
                ),
                "studentResponseHint" to Schema.string(description = "Petunjuk pengisian kotak jawaban siswa")
            )
        )

        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Judul LKPD yang keren, menarik, dan profesional"),
                "subtitle" to Schema.string(description = "Subjudul singkat mencerminkan tema/misi"),
                "learningObjectives" to Schema.array(
                    items = Schema.string(),
                    description = "2 sampai 3 Tujuan Pembelajaran yang jelas untuk siswa"
                ),
                "mindfulGuide" to Schema.array(
                    items = Schema.string(),
                    description = "3 langkah petunjuk belajar berkesadaran (Mindful Guide)"
                ),
                "visualPromptEn" to Schema.string(
                    description = "Prompt bahasa Inggris deskriptif yang sangat visual untuk membuat ilustrasi kartun animasi edukatif sesuai tema/materi LKPD, bebas teks berantakan"
                ),
                "visualCaption" to Schema.string(
                    description = "Keterangan edukatif gambar dalam bahasa Indonesia agar siswa mengamati detail visualnya"
                ),
                "activities" to Schema.array(
                    items = activityBlockSchema,
                    description = "3 tahap aktivitas LKPD: Misi 1 Memahami, Misi 2 Mengaplikasi, Misi 3 Merefleksi"
                ),
                "selfAssessmentChecklist" to Schema.array(
                    items = Schema.string(),
                    description = "3 sampai 4 pernyataan ceklis penilaian diri siswa"
                ),
                "teacherNotesAndKey" to Schema.string(
                    description = "Kunci jawaban ringkas dan tips fasilitasi guru"
                )
            )
        )
    }

    private val lkpdModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = lkpdSchema
            }
        )
    }

    fun streamTeacherChat(
        role: AssistantRole,
        profile: TeacherProfile,
        historyMessages: List<TeacherChatMessage>,
        newMessage: String
    ): Flow<String> {
        val systemText = """
            ${role.systemPersona}
            Konteks Guru: ${profile.teacherName} (NIP. ${profile.nip}), mengajar di ${profile.schoolName} (NPSN: ${profile.schoolNpsn}), jenjang ${profile.educationLevel} ${profile.defaultPhase}, mata pelajaran utama ${profile.defaultSubject}.
            Acuan Regulasi: Permendikdasmen No. 10/2025 (8 Dimensi Profil Lulusan), Permendikdasmen No. 13/2025 (Pembelajaran Mendalam & Kokurikuler Lintas Disiplin), Keputusan Kepala BSKAP No. 046/H/KR/2025 (CP terbaru), serta Kepmendikdasmen No. 127/P/2025 (Koding & KA).
            Jawab dalam Bahasa Indonesia yang jelas, ramah, terstruktur rapi dengan poin/Markdown bila perlu.
        """.trimIndent()

        val chatModel = Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content { text(systemText) }
        )

        val sdkHistory = historyMessages
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(14)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val chat = chatModel.startChat(history = sdkHistory)
        return chat.sendMessageStream(newMessage).mapNotNull { chunk -> chunk.text }
    }

    suspend fun generateMaterialIllustration(
        subject: String,
        gradeLevel: String,
        topicPrompt: String,
        style: IllustrationStyle,
        ratioPreset: IllustrationRatioPreset
    ): Bitmap? {
        val composedPrompt = buildIllustrationPrompt(subject, gradeLevel, topicPrompt, style)
        val modelToUse = if (ratioPreset.useWide16x9) wideImageModel else squareImageModel
        val response = modelToUse.generateContent(composedPrompt)
        return extractFirstBitmap(response)
    }

    suspend fun editMaterialIllustration(
        baseBitmap: Bitmap,
        editInstruction: String,
        ratioPreset: IllustrationRatioPreset
    ): Bitmap? {
        val modelToUse = if (ratioPreset.useWide16x9) wideImageModel else squareImageModel
        val response = modelToUse.generateContent(
            content {
                image(baseBitmap)
                text(
                    "Edit this educational teaching illustration carefully following this instruction while keeping school-appropriate clarity: $editInstruction"
                )
            }
        )
        return extractFirstBitmap(response)
    }

    suspend fun transcribeAudio(
        audioBytes: ByteArray,
        mimeType: String,
        mode: VoiceTranscriptionMode
    ): String {
        val response = generalModel.generateContent(
            content {
                inlineData(audioBytes, mimeType)
                text(
                    "Konteks: Rekaman suara guru Indonesia untuk penyusunan perangkat ajar Kurikulum Merdeka.\n${mode.instruction}"
                )
            }
        )
        return response.text?.trim().orEmpty()
    }

    suspend fun generateStructuredLkpd(request: LkpdGenerationRequest): StructuredLkpd {
        val prompt = buildLkpdPrompt(request)
        val response = lkpdModel.generateContent(prompt)
        val rawJson = response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Model AI tidak mengembalikan struktur LKPD.")
        return parseLkpdJson(rawJson, request)
    }

    suspend fun generateLkpdThemeIllustration(visualPromptEn: String): Bitmap? {
        val prompt = """
            $visualPromptEn.
            Educational animated cartoon illustration style for a cool Indonesian Kurikulum Merdeka student worksheet (LKPD),
            vivid bright harmonious colors, friendly clear visual composition, zero garbled text or watermarks, crisp lines.
        """.trimIndent()
        val response = wideImageModel.generateContent(prompt)
        return extractFirstBitmap(response)
    }

    private fun extractFirstBitmap(response: com.google.firebase.ai.type.GenerateContentResponse): Bitmap? {
        return response.candidates.firstOrNull()
            ?.content?.parts
            ?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
            ?.image
    }

    private fun buildIllustrationPrompt(
        subject: String,
        gradeLevel: String,
        topicPrompt: String,
        style: IllustrationStyle
    ): String {
        return """
            Create a high-quality educational teaching illustration for Indonesian classroom subject "$subject" ($gradeLevel).
            Topic / Scene: $topicPrompt.
            Visual Style: ${style.promptDirective}.
            Requirements: Clear focal subject, friendly school-safe aesthetic, high contrast, uncluttered background, avoid gibberish text or watermarks.
        """.trimIndent()
    }

    private fun buildLkpdPrompt(req: LkpdGenerationRequest): String {
        val dimText = req.dimensions.joinToString(", ")
        return """
Anda adalah Desainer Kurikulum & Instruksional Kreatif Kemendikdasmen RI.
Buatkan **LEMBAR KERJA PESERTA DIDIK (LKPD) KURIKULUM MERDEKA BERBASIS PEMBELAJARAN MENDALAM** sesuai Permendikdasmen No. 10 & 13 Tahun 2025 serta CP terbaru BSKAP No. 046/H/KR/2025 yang keren, interaktif, ramah siswa, dan profesional.

DATA PENYUSUN & KONTEKS:
- Sekolah: ${req.profile.schoolName} (NPSN: ${req.profile.schoolNpsn})
- Guru: ${req.profile.teacherName}
- Gaya Template LKPD: ${req.templateStyle.title} — ${req.templateStyle.subtitle}
- Jenjang & Fase: ${req.educationLevel} (${req.phase})
- Kelas / Semester: ${req.grade}
- Mata Pelajaran: ${req.subject}
- Topik / Tema Materi: ${req.topic}
- Alokasi Waktu: ${req.duration}
- Dimensi Profil Lulusan: $dimText
- Catatan Tambahan Visual/Aktivitas: ${req.customVisualNote.ifBlank { "Buat skenario pengamatan yang mengaitkan ilustrasi animasi dengan fenomena nyata di Indonesia." }}

KETENTUAN KHUSUS JSON:
1. `visualPromptEn`: Tulis deskripsi adegan bahasa Inggris yang sangat konkret & menarik untuk menghasilkan gambar ilustrasi gaya animasi (${req.templateStyle.visualStyleHint}) sesuai topik "${req.topic}". Hindari permintaan teks panjang di dalam gambar.
2. `activities`: Wajib berisi tepat 3 blok tahapan Deep Learning:
   - Misi 1: Memahami (Mengamati gambar ilustrasi bertema dan menjawab pemantik konsep).
   - Misi 2: Mengaplikasi (Tantangan kolaboratif/proyek nyata berbasis ${req.templateStyle.title}).
   - Misi 3: Merefleksi (Refleksi bermakna & menyenangkan).
3. `teacherNotesAndKey`: Sertakan kunci jawaban ringkas setiap misi agar guru mudah memeriksa.
        """.trimIndent()
    }

    companion object {
        fun parseLkpdJson(
            rawJson: String,
            request: LkpdGenerationRequest
        ): StructuredLkpd {
            val root = JSONObject(rawJson)
            val title = root.optString("title", "").ifBlank {
                "LKPD Interaktif: ${request.topic}"
            }
            val subtitle = root.optString("subtitle", "").ifBlank {
                "${request.templateStyle.title} • ${request.subject}"
            }
            val objectives = root.optJSONArray("learningObjectives").toStringList()
            val mindfulGuide = root.optJSONArray("mindfulGuide").toStringList()
            val visualPromptEn = root.optString("visualPromptEn", "").ifBlank {
                "${request.templateStyle.visualStyleHint} illustrating ${request.topic} for ${request.subject}"
            }
            val visualCaption = root.optString("visualCaption", "").ifBlank {
                "Amati detail ilustrasi tema ${request.topic} untuk menyelesaikan misi."
            }

            val actsArray = root.optJSONArray("activities") ?: JSONArray()
            val activities = (0 until actsArray.length()).map { idx ->
                val obj = actsArray.getJSONObject(idx)
                LkpdActivityBlock(
                    stageTitle = obj.optString("stageTitle", "Misi ${idx + 1}").trim(),
                    deepLearningBadge = obj.optString("deepLearningBadge", "Deep Learning").trim(),
                    instructions = obj.optString("instructions", "").trim(),
                    tasks = obj.optJSONArray("tasks").toStringList(),
                    studentResponseHint = obj.optString("studentResponseHint", "Tuliskan jawabanmu di sini...").trim()
                )
            }

            val checklist = root.optJSONArray("selfAssessmentChecklist").toStringList()
            val teacherNotes = root.optString("teacherNotesAndKey", "").trim()

            return StructuredLkpd(
                templateStyle = request.templateStyle,
                title = title,
                subtitle = subtitle,
                educationLevel = request.educationLevel,
                phase = request.phase,
                grade = request.grade,
                subject = request.subject,
                topic = request.topic,
                duration = request.duration,
                dimensions = request.dimensions,
                learningObjectives = objectives,
                mindfulGuide = mindfulGuide,
                visualPromptEn = visualPromptEn,
                visualCaption = visualCaption,
                activities = activities,
                selfAssessmentChecklist = checklist,
                teacherNotesAndKey = teacherNotes
            )
        }

        private fun JSONArray?.toStringList(): List<String> {
            if (this == null) return emptyList()
            return (0 until length()).mapNotNull { optString(it).trim().takeIf(String::isNotEmpty) }
        }
    }
}
