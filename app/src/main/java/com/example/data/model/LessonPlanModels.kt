package com.example.data.model

enum class LessonPlanTemplate(
    val title: String,
    val subtitle: String,
    val pedagogicalModel: String
) {
    KEMENDIKDASMEN_STANDARD(
        title = "RPP+ Standar Kemendikdasmen",
        subtitle = "Lengkap CP/TP, 3 Pengalaman Deep Learning & Rubrik KKTP",
        pedagogicalModel = "Project-Based Learning (PjBL)"
    ),
    INQUIRY_DEEP(
        title = "RPP+ Inkuiri Eksploratif",
        subtitle = "Berbasis pertanyaan pemantik HOTS & penemuan konsep",
        pedagogicalModel = "Inkuiri & Discovery Learning"
    ),
    DIFFERENTIATED_PBL(
        title = "RPP+ Berdiferensiasi PBL",
        subtitle = "Pemecahan masalah nyata dengan diferensiasi proses & produk",
        pedagogicalModel = "Pembelajaran Berdiferensiasi"
    )
}

data class LessonObjectives(
    val capaianPembelajaran: String = "",
    val tujuanPembelajaran: List<String> = emptyList(),
    val pemahamanBermakna: String = "",
    val pertanyaanPemantik: List<String> = emptyList()
)

data class LessonActivityPhase(
    val phaseTitle: String,
    val durationMinutes: String,
    val deepLearningFocus: String,
    val teacherSteps: List<String>,
    val studentActivities: List<String>
)

data class RubricLevel(
    val level: String,
    val criteria: String
)

data class LessonAssessments(
    val asesmenAwal: String = "",
    val asesmenFormatif: String = "",
    val asesmenSumatif: String = "",
    val rubrikKktp: List<RubricLevel> = emptyList(),
    val pengayaanDanRemedial: String = ""
)

data class StructuredLessonPlan(
    val template: LessonPlanTemplate = LessonPlanTemplate.KEMENDIKDASMEN_STANDARD,
    val title: String = "",
    val educationLevel: String = "SMP/MTs",
    val phase: String = "Fase D (Kelas 7-9)",
    val grade: String = "Kelas 7 / Semester 1",
    val subject: String = "IPA",
    val topic: String = "",
    val duration: String = "2 x 40 Menit (1 Pertemuan)",
    val principles: List<String> = DeepLearningCatalog.principles,
    val dimensions: List<String> = listOf("Penalaran Kritis", "Kreativitas", "Kolaborasi", "Komunikasi"),
    val objectives: LessonObjectives = LessonObjectives(),
    val activities: List<LessonActivityPhase> = emptyList(),
    val assessments: LessonAssessments = LessonAssessments()
)

object LessonPlanTemplateDefaults {
    fun emptySkeleton(
        template: LessonPlanTemplate = LessonPlanTemplate.KEMENDIKDASMEN_STANDARD,
        educationLevel: String = "SMP/MTs",
        phase: String = "Fase D (Kelas 7-9)",
        grade: String = "Kelas 7 / Semester 1",
        subject: String = "IPA",
        topic: String = "Ekosistem, Interaksi Makhluk Hidup, dan Pelestarian Lingkungan",
        duration: String = "2 x 40 Menit (1 Pertemuan)",
        principles: List<String> = DeepLearningCatalog.principles,
        dimensions: List<String> = listOf("Penalaran Kritis", "Kreativitas", "Kolaborasi", "Komunikasi")
    ): StructuredLessonPlan = StructuredLessonPlan(
        template = template,
        title = "RPP+ ${subject.ifBlank { "Pembelajaran" }}: ${topic.ifBlank { "Topik Baru" }}",
        educationLevel = educationLevel,
        phase = phase,
        grade = grade,
        subject = subject,
        topic = topic,
        duration = duration,
        principles = principles,
        dimensions = dimensions,
        objectives = LessonObjectives(
            capaianPembelajaran = "Peserta didik mampu memahami dan menerapkan konsep inti pada topik ${topic.ifBlank { "materi ini" }} sesuai fase $phase.",
            tujuanPembelajaran = listOf(
                "Menjelaskan konsep esensial ${topic.ifBlank { "materi pembelajaran" }} secara kritis dan bermakna.",
                "Menerapkan pemahaman konsep untuk memecahkan persoalan kontekstual secara kolaboratif."
            ),
            pemahamanBermakna = "Pemahaman mendalam tentang ${topic.ifBlank { "topik ini" }} membantu peserta didik mengambil keputusan bijak dalam kehidupan nyata.",
            pertanyaanPemantik = listOf(
                "Mengapa fenomena ${topic.ifBlank { "ini" }} penting dipahami dalam kehidupan sehari-hari kita?",
                "Bagaimana kita dapat merancang solusi nyata berbasis konsep yang kita pelajari hari ini?"
            )
        ),
        activities = listOf(
            LessonActivityPhase(
                phaseTitle = "Kegiatan Awal (Orientasi Berkesadaran)",
                durationMinutes = "10 Menit",
                deepLearningFocus = "Berkesadaran (Mindful)",
                teacherSteps = listOf(
                    "Menyambut murid dengan salam hangat, doa bersama, dan latihan pernapasan sadar singkat.",
                    "Mengajukan pertanyaan pemantik dan asesmen diagnostik awal secara interaktif."
                ),
                studentActivities = listOf(
                    "Memfokuskan perhatian penuh dan membagikan pengalaman awal terkait topik.",
                    "Merespons pertanyaan pemantik bersama teman sebangku."
                )
            ),
            LessonActivityPhase(
                phaseTitle = "Inti Tahap 1: Memahami (Understand)",
                durationMinutes = "20 Menit",
                deepLearningFocus = "Berkesadaran & Bermakna",
                teacherSteps = listOf(
                    "Memfasilitasi eksplorasi konsep esensial menggunakan sumber belajar multimodal.",
                    "Membimbing murid menghubungkan konsep baru dengan pengetahuan awal mereka."
                ),
                studentActivities = listOf(
                    "Mengamati fenomena atau studi kasus kontekstual yang disajikan guru.",
                    "Mencatat ide pokok dan merumuskan pertanyaan investigasi kelompok."
                )
            ),
            LessonActivityPhase(
                phaseTitle = "Inti Tahap 2: Mengaplikasi (Apply)",
                durationMinutes = "30 Menit",
                deepLearningFocus = "Bermakna & Menggembirakan",
                teacherSteps = listOf(
                    "Mengarahkan aktivitas kolaboratif berbasis ${template.pedagogicalModel} dengan pendampingan terdiferensiasi.",
                    "Melakukan observasi formatif dan memberikan umpan balik konstruktif selama proses kerja."
                ),
                studentActivities = listOf(
                    "Bekerja dalam kelompok untuk memecahkan masalah nyata atau membuat produk karya.",
                    "Mempresentasikan temuan dan saling memberi apresiasi antar kelompok."
                )
            ),
            LessonActivityPhase(
                phaseTitle = "Inti Tahap 3: Merefleksi (Reflect)",
                durationMinutes = "10 Menit",
                deepLearningFocus = "Berkesadaran & Regulasi Diri",
                teacherSteps = listOf(
                    "Memandu refleksi metakognitif mengenai pemahaman, strategi belajar, dan perubahan cara pandang murid."
                ),
                studentActivities = listOf(
                    "Menuliskan refleksi pribadi: apa yang dipahami, tantangan yang dihadapi, dan langkah perbaikan."
                )
            ),
            LessonActivityPhase(
                phaseTitle = "Kegiatan Penutup & Tindak Lanjut",
                durationMinutes = "10 Menit",
                deepLearningFocus = "Menggembirakan (Joyful)",
                teacherSteps = listOf(
                    "Menyimpulkan inti pembelajaran bersama peserta didik dan menginformasikan rencana pertemuan berikutnya."
                ),
                studentActivities = listOf(
                    "Menyampaikan kesimpulan singkat dan menutup pembelajaran dengan apresiasi bersama."
                )
            )
        ),
        assessments = LessonAssessments(
            asesmenAwal = "Pertanyaan pemantik lisan/tertulis untuk memetakan pengetahuan awal dan kesiapan belajar peserta didik.",
            asesmenFormatif = "Observasi keterlibatan diskusi, ketepatan argumentasi saat tahap Mengaplikasi, dan catatan umpan balik guru.",
            asesmenSumatif = "Penilaian produk/presentasi pemecahan masalah dan tes pemahaman konseptual berbasis HOTS.",
            rubrikKktp = listOf(
                RubricLevel("Perlu Bimbingan", "Belum mampu menjelaskan konsep dasar secara mandiri dan membutuhkan arahan langkah demi langkah."),
                RubricLevel("Cukup", "Mampu menjelaskan konsep dasar namun masih memerlukan bimbingan dalam mengaitkan dengan konteks nyata."),
                RubricLevel("Baik", "Mampu menganalisis konsep secara tepat dan menerapkannya pada studi kasus kontekstual secara kolaboratif."),
                RubricLevel("Sangat Baik", "Mampu menyintesis konsep lintas konteks, merancang solusi kreatif, dan merefleksikan proses belajarnya secara mendalam.")
            ),
            pengayaanDanRemedial = "Pengayaan: proyek eksplorasi lanjutan berbasis konteks lingkungan sekitar. Remedial: pendampingan kelompok kecil dengan media visual bertahap."
        )
    )
}

object LessonPlanMarkdownFormatter {
    fun toMarkdown(plan: StructuredLessonPlan, profile: TeacherProfile): String = buildString {
        appendLine("# ${plan.title.ifBlank { "MODUL AJAR / RPP+ DEEP LEARNING" }}")
        appendLine()
        appendLine("## 1. Identitas Satuan Pendidikan & Template")
        appendLine("- **Satuan Pendidikan**: ${profile.schoolName} (NPSN: ${profile.schoolNpsn})")
        if (profile.schoolAddress.isNotBlank()) {
            appendLine("- **Alamat Sekolah**: ${profile.schoolAddress}")
        }
        appendLine("- **Penyusun / Guru**: ${profile.teacherName} (NIP. ${profile.nip})")
        appendLine("- **Kepala Sekolah**: ${profile.principalName} (NIP. ${profile.principalNip})")
        appendLine("- **Tahun Ajaran**: ${profile.academicYear}")
        appendLine("- **Template RPP+**: ${plan.template.title} (${plan.template.pedagogicalModel})")
        appendLine("- **Jenjang / Fase / Kelas**: ${plan.educationLevel} • ${plan.phase} • ${plan.grade}")
        appendLine("- **Mata Pelajaran**: ${plan.subject}")
        appendLine("- **Topik Materi**: ${plan.topic}")
        appendLine("- **Alokasi Waktu**: ${plan.duration}")
        appendLine("- **Prinsip Deep Learning**: ${plan.principles.joinToString(", ")}")
        appendLine("- **Dimensi Profil Lulusan**: ${plan.dimensions.joinToString(", ")}")
        appendLine()

        appendLine("## 2. Komponen Tujuan Pembelajaran (Objectives)")
        appendLine("### Capaian Pembelajaran (CP)")
        appendLine(plan.objectives.capaianPembelajaran.ifBlank { "-" })
        appendLine()
        appendLine("### Tujuan Pembelajaran (TP)")
        plan.objectives.tujuanPembelajaran.forEachIndexed { idx, tp ->
            appendLine("${idx + 1}. $tp")
        }
        appendLine()
        appendLine("### Pemahaman Bermakna")
        appendLine(plan.objectives.pemahamanBermakna.ifBlank { "-" })
        appendLine()
        appendLine("### Pertanyaan Pemantik (HOTS)")
        plan.objectives.pertanyaanPemantik.forEach { q ->
            appendLine("- $q")
        }
        appendLine()

        appendLine("## 3. Komponen Kegiatan Pembelajaran Deep Learning (Activities)")
        plan.activities.forEach { phase ->
            appendLine("### ${phase.phaseTitle} (${phase.durationMinutes}) — Fokus: ${phase.deepLearningFocus}")
            appendLine("**Peran Guru:**")
            phase.teacherSteps.forEach { step -> appendLine("- $step") }
            appendLine("**Aktivitas Peserta Didik:**")
            phase.studentActivities.forEach { act -> appendLine("- $act") }
            appendLine()
        }

        appendLine("## 4. Komponen Asesmen & Rubrik KKTP (Assessments)")
        appendLine("- **Asesmen Awal (Diagnostik)**: ${plan.assessments.asesmenAwal}")
        appendLine("- **Asesmen Proses (Formatif)**: ${plan.assessments.asesmenFormatif}")
        appendLine("- **Asesmen Akhir (Sumatif)**: ${plan.assessments.asesmenSumatif}")
        appendLine()
        appendLine("### Rubrik Ketercapaian Tujuan Pembelajaran (KKTP)")
        plan.assessments.rubrikKktp.forEach { r ->
            appendLine("- **${r.level}**: ${r.criteria}")
        }
        appendLine()
        appendLine("### Pengayaan & Remedial")
        appendLine(plan.assessments.pengayaanDanRemedial.ifBlank { "-" })
        appendLine()
        appendLine("## 5. Lembar Pengesahan")
        appendLine("- **Mengetahui, Kepala Sekolah**: ${profile.principalName} (NIP. ${profile.principalNip})")
        appendLine("- **Guru Mata Pelajaran**: ${profile.teacherName} (NIP. ${profile.nip})")
        appendLine()
        appendLine("---")
        appendLine("*${TeacherProfile.POWERED_BY_ATTRIBUTION}*")
    }
}
