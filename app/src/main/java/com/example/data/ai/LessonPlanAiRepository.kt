package com.example.data.ai

import com.example.data.model.LessonActivityPhase
import com.example.data.model.LessonAssessments
import com.example.data.model.LessonObjectives
import com.example.data.model.LessonPlanTemplate
import com.example.data.model.RubricLevel
import com.example.data.model.StructuredLessonPlan
import com.example.data.model.TeacherProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import org.json.JSONArray
import org.json.JSONObject

data class StructuredLessonPlanRequest(
    val template: LessonPlanTemplate,
    val educationLevel: String,
    val phase: String,
    val grade: String,
    val subject: String,
    val topic: String,
    val duration: String,
    val principles: List<String>,
    val dimensions: List<String>,
    val differentiationNotes: String,
    val profile: TeacherProfile
)

class LessonPlanAiRepository {

    private val lessonPlanSchema by lazy {
        val activityPhaseSchema = Schema.obj(
            properties = mapOf(
                "phaseTitle" to Schema.string(description = "Nama tahap kegiatan, misal Kegiatan Awal, Inti 1: Memahami, Inti 2: Mengaplikasi, Inti 3: Merefleksi, Penutup"),
                "durationMinutes" to Schema.string(description = "Estimasi durasi menit, misal 15 Menit"),
                "deepLearningFocus" to Schema.string(description = "Prinsip Deep Learning yang ditekankan pada tahap ini"),
                "teacherSteps" to Schema.array(
                    items = Schema.string(),
                    description = "Daftar langkah fasilitasi guru"
                ),
                "studentActivities" to Schema.array(
                    items = Schema.string(),
                    description = "Daftar aktivitas aktif peserta didik"
                )
            )
        )

        val rubricItemSchema = Schema.obj(
            properties = mapOf(
                "level" to Schema.string(description = "Tingkat KKTP: Perlu Bimbingan, Cukup, Baik, atau Sangat Baik"),
                "criteria" to Schema.string(description = "Deskripsi indikator ketercapaian pada level tersebut")
            )
        )

        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Judul lengkap RPP+ / Modul Ajar"),
                "objectives" to Schema.obj(
                    properties = mapOf(
                        "capaianPembelajaran" to Schema.string(description = "Rumusan Capaian Pembelajaran (CP) resmi fase terkait"),
                        "tujuanPembelajaran" to Schema.array(
                            items = Schema.string(),
                            description = "3 sampai 4 Tujuan Pembelajaran (TP) operasional dan terukur"
                        ),
                        "pemahamanBermakna" to Schema.string(description = "Kalimat pemahaman bermakna bagi kehidupan peserta didik"),
                        "pertanyaanPemantik" to Schema.array(
                            items = Schema.string(),
                            description = "2 sampai 4 pertanyaan pemantik berbasis HOTS"
                        )
                    )
                ),
                "activities" to Schema.array(
                    items = activityPhaseSchema,
                    description = "5 tahapan pembelajaran terstruktur: Awal (Mindful), Memahami, Mengaplikasi, Merefleksi, Penutup"
                ),
                "assessments" to Schema.obj(
                    properties = mapOf(
                        "asesmenAwal" to Schema.string(description = "Strategi & instrumen asesmen diagnostik awal"),
                        "asesmenFormatif" to Schema.string(description = "Strategi observasi proses dan umpan balik formatif"),
                        "asesmenSumatif" to Schema.string(description = "Bentuk asesmen akhir / produk beserta kisi-kisi singkat"),
                        "rubrikKktp" to Schema.array(
                            items = rubricItemSchema,
                            description = "4 level rubrik KKTP: Perlu Bimbingan, Cukup, Baik, Sangat Baik"
                        ),
                        "pengayaanDanRemedial" to Schema.string(description = "Rencana pengayaan dan tindak lanjut remedial terdiferensiasi")
                    )
                )
            )
        )
    }

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = lessonPlanSchema
            }
        )
    }

    suspend fun generateStructuredLessonPlan(request: StructuredLessonPlanRequest): StructuredLessonPlan {
        val prompt = buildStructuredPrompt(request)
        val response = model.generateContent(prompt)
        val rawJson = response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Model AI tidak mengembalikan data RPP+ terstruktur.")
        return parseLessonPlanJson(rawJson, request)
    }

    private fun buildStructuredPrompt(req: StructuredLessonPlanRequest): String {
        val principlesText = req.principles.joinToString(", ")
        val dimensionsText = req.dimensions.joinToString(", ")
        return """
Anda adalah pakar kurikulum Kemendikdasmen RI. Susun Rencana Pelaksanaan Pembelajaran / Modul Ajar (RPP+) Kurikulum Merdeka berbasis Pendekatan Pembelajaran Mendalam (Deep Learning) sesuai **Permendikdasmen No. 10 Tahun 2025** (8 Dimensi Profil Lulusan), **Permendikdasmen No. 13 Tahun 2025** (Pembelajaran Mendalam), dan **Keputusan Kepala BSKAP No. 046/H/KR/2025** (Capaian Pembelajaran terbaru; serta **Kepmendikdasmen No. 127/P/2025** bila mapel Koding & Kecerdasan Artifisial). Gunakan bahasa Indonesia yang baku, praktis, dan siap diterapkan di kelas.

DATA SEKOLAH & PENYUSUN:
- Sekolah: ${req.profile.schoolName} (NPSN: ${req.profile.schoolNpsn})
- Alamat: ${req.profile.schoolAddress}
- Guru: ${req.profile.teacherName} (NIP. ${req.profile.nip})
- Template Dipilih: ${req.template.title} — ${req.template.subtitle}
- Model Pedagogis: ${req.template.pedagogicalModel}
- Jenjang & Fase: ${req.educationLevel} — ${req.phase}
- Kelas / Semester: ${req.grade}
- Mata Pelajaran: ${req.subject}
- Topik Materi: ${req.topic}
- Alokasi Waktu: ${req.duration}
- Prinsip Deep Learning: $principlesText
- Dimensi Profil Lulusan: $dimensionsText
- Catatan Diferensiasi / Konteks Murid: ${req.differentiationNotes.ifBlank { "Kelas reguler dengan keragaman gaya belajar visual, auditori, dan kinestetik." }}

KETENTUAN TEMPLATE JSON:
1. Komponen Objectives: sertakan CP yang selaras fase ${req.phase}, 3-4 Tujuan Pembelajaran (TP) operasional, Pemahaman Bermakna, dan 3 Pertanyaan Pemantik HOTS.
2. Komponen Activities: wajib tepat 5 tahap berurutan:
   - Tahap 1: Kegiatan Awal (Orientasi Berkesadaran / Mindful)
   - Tahap 2: Inti Tahap 1 — Memahami (Understand)
   - Tahap 3: Inti Tahap 2 — Mengaplikasi (Apply, menerapkan ${req.template.pedagogicalModel})
   - Tahap 4: Inti Tahap 3 — Merefleksi (Reflect)
   - Tahap 5: Kegiatan Penutup & Tindak Lanjut
   Setiap tahap harus mencantumkan durasi menit yang jumlahnya selaras dengan ${req.duration}, fokus prinsip Deep Learning, langkah guru, dan aktivitas peserta didik.
3. Komponen Assessments: wajib mencakup asesmen awal, formatif, sumatif, 4 level rubrik KKTP (Perlu Bimbingan, Cukup, Baik, Sangat Baik), serta pengayaan dan remedial terdiferensiasi.
        """.trimIndent()
    }

    companion object {
        fun parseLessonPlanJson(
            rawJson: String,
            request: StructuredLessonPlanRequest
        ): StructuredLessonPlan {
            val root = JSONObject(rawJson)
            val title = root.optString("title", "").ifBlank {
                "RPP+ ${request.subject}: ${request.topic}"
            }

            val objJson = root.getJSONObject("objectives")
            val objectives = LessonObjectives(
                capaianPembelajaran = objJson.optString("capaianPembelajaran", "").trim(),
                tujuanPembelajaran = objJson.optJSONArray("tujuanPembelajaran").toStringList(),
                pemahamanBermakna = objJson.optString("pemahamanBermakna", "").trim(),
                pertanyaanPemantik = objJson.optJSONArray("pertanyaanPemantik").toStringList()
            )

            val actsArray = root.getJSONArray("activities")
            val activities = (0 until actsArray.length()).map { idx ->
                val item = actsArray.getJSONObject(idx)
                LessonActivityPhase(
                    phaseTitle = item.optString("phaseTitle", "Tahap ${idx + 1}").trim(),
                    durationMinutes = item.optString("durationMinutes", "15 Menit").trim(),
                    deepLearningFocus = item.optString("deepLearningFocus", "Berkesadaran & Bermakna").trim(),
                    teacherSteps = item.optJSONArray("teacherSteps").toStringList(),
                    studentActivities = item.optJSONArray("studentActivities").toStringList()
                )
            }

            val assessJson = root.getJSONObject("assessments")
            val rubricArray = assessJson.optJSONArray("rubrikKktp")
            val rubrics = if (rubricArray != null) {
                (0 until rubricArray.length()).map { idx ->
                    val r = rubricArray.getJSONObject(idx)
                    RubricLevel(
                        level = r.optString("level", "Level ${idx + 1}").trim(),
                        criteria = r.optString("criteria", "").trim()
                    )
                }
            } else {
                emptyList()
            }

            val assessments = LessonAssessments(
                asesmenAwal = assessJson.optString("asesmenAwal", "").trim(),
                asesmenFormatif = assessJson.optString("asesmenFormatif", "").trim(),
                asesmenSumatif = assessJson.optString("asesmenSumatif", "").trim(),
                rubrikKktp = rubrics,
                pengayaanDanRemedial = assessJson.optString("pengayaanDanRemedial", "").trim()
            )

            return StructuredLessonPlan(
                template = request.template,
                title = title,
                educationLevel = request.educationLevel,
                phase = request.phase,
                grade = request.grade,
                subject = request.subject,
                topic = request.topic,
                duration = request.duration,
                principles = request.principles,
                dimensions = request.dimensions,
                objectives = objectives,
                activities = activities,
                assessments = assessments
            )
        }

        private fun JSONArray?.toStringList(): List<String> {
            if (this == null) return emptyList()
            return (0 until length()).mapNotNull { optString(it).trim().takeIf(String::isNotEmpty) }
        }
    }
}
