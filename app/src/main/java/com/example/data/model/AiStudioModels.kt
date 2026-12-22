package com.example.data.model

enum class AiStudioTab(val title: String, val shortLabel: String) {
    LKPD_PRO("LKPD Pro+", "LKPD+"),
    ILLUSTRATION("Ilustrasi Materi", "Ilustrasi"),
    TEACHER_CHAT("Asisten Chat Guru", "Chat AI"),
    VOICE_DICTATION("Dikte & Transkrip", "Suara AI")
}

enum class AssistantRole(
    val title: String,
    val badge: String,
    val description: String,
    val systemPersona: String,
    val quickPrompts: List<String>
) {
    KURIKULUM_DEEP(
        title = "Konsultan Kurikulum & Deep Learning",
        badge = "Kemendikdasmen",
        description = "Membantu menyusun CP, TP, ATP, RPP+, dan 8 Dimensi Profil Lulusan.",
        systemPersona = "Anda adalah konsultan ahli Kurikulum Merdeka dan Pembelajaran Mendalam (Deep Learning) Kemendikdasmen RI. Berikan jawaban praktis, terstruktur, operasional, dan sesuai konteks sekolah Indonesia.",
        quickPrompts = listOf(
            "Buatkan apersepsi Mindful Learning 5 menit untuk topik Ekosistem SMP",
            "Bantu petakan 3 Tujuan Pembelajaran dari CP IPA Fase D",
            "Apa perbedaan tahap Memahami, Mengaplikasi, dan Merefleksi di kelas?"
        )
    ),
    PEMBUAT_SOAL(
        title = "Perancang Soal HOTS & KKTP",
        badge = "Asesmen SOLO",
        description = "Merancang soal HOTS, studi kasus literasi-numerasi, kunci jawaban, dan rubrik KKTP.",
        systemPersona = "Anda adalah pakar asesmen pendidikan dan taksonomi SOLO. Susun soal HOTS kontekstual, kunci jawaban, pedoman penskoran, serta rubrik KKTP 4 level yang objektif dan adil.",
        quickPrompts = listOf(
            "Buatkan 3 soal HOTS pilihan ganda + pembahasan tentang Perubahan Iklim",
            "Susun rubrik KKTP 4 level untuk presentasi proyek siswa SMP",
            "Contoh instrumen asesmen diagnostik awal yang menyenangkan"
        )
    ),
    STRATEGI_KELAS(
        title = "Mentor Diferensiasi & Ice Breaking",
        badge = "Joyful Class",
        description = "Ide diferensiasi kelas heterogen, pengelolaan kelompok, dan ice breaking bermakna.",
        systemPersona = "Anda adalah mentor pedagogi kreatif untuk guru SMP/SD/SMA. Fokus pada pembelajaran berdiferensiasi (konten, proses, produk), manajemen kelas positif, dan aktivitas menggembirakan (Joyful Learning).",
        quickPrompts = listOf(
            "3 ide ice breaking edukatif 5 menit terkait materi Matematika/IPA",
            "Cara mendiferensiasi tugas untuk siswa cepat dan siswa butuh bimbingan",
            "Strategi mengatasi siswa pasif saat diskusi kelompok"
        )
    ),
    RINGKASAN_MATERI(
        title = "Penyusun Bahan Ajar & Analogi",
        badge = "Materi Ringkas",
        description = "Menjelaskan konsep rumit dengan analogi kehidupan sehari-hari dan rangkuman siap ajar.",
        systemPersona = "Anda adalah penulis buku teks kreatif Indonesia. Jelaskan konsep materi pelajaran dengan analogi nyata yang dekat dengan keseharian siswa, bahasa Indonesia baku namun komunikatif.",
        quickPrompts = listOf(
            "Jelaskan konsep Hukum Newton dengan analogi kegiatan siswa di sekolah",
            "Buat rangkuman poin penting materi Fotosintesis untuk papan tulis",
            "Susun skenario roleplay 10 menit untuk materi Interaksi Sosial"
        )
    )
}

enum class IllustrationStyle(
    val title: String,
    val promptDirective: String
) {
    ANIMATED_CARTOON(
        title = "Animasi Kartun Edukatif",
        promptDirective = "vibrant 2D animated cartoon educational illustration, expressive friendly characters, clean cel shading, colorful school-safe style, clear visual storytelling"
    ),
    THREE_D_ANIMATION(
        title = "Animasi 3D Ramah Siswa",
        promptDirective = "stylized 3D animated educational render, soft studio lighting, appealing friendly proportions, vivid colors, modern children textbook quality"
    ),
    SCIENTIFIC_DIAGRAM(
        title = "Diagram Konsep Bersih",
        promptDirective = "clean educational scientific diagram illustration on crisp bright background, clear visual arrows and distinct color-coded elements, uncluttered infographic composition"
    ),
    INFOGRAPHIC_POSTER(
        title = "Poster Infografis Kelas",
        promptDirective = "modern flat vector educational poster illustration, harmonious teal and amber palette, high visual clarity suitable for classroom display"
    ),
    NUSANTARA_STORY(
        title = "Ilustrasi Budaya Nusantara",
        promptDirective = "warm storybook digital illustration featuring Indonesian school setting and Nusantara natural scenery, joyful student atmosphere, clean detail"
    )
}

enum class IllustrationRatioPreset(
    val label: String,
    val useWide16x9: Boolean
) {
    SQUARE_1_1("Persegi 1:1", false),
    WIDE_16_9("Lanskap 16:9", true)
}

enum class VoiceTranscriptionMode(
    val label: String,
    val instruction: String
) {
    CLEAN_TRANSCRIPT(
        label = "Transkrip Rapi",
        instruction = "Transkrip rekaman suara guru/pembelajaran ini ke dalam bahasa Indonesia (atau sesuai bahasa ucapan) dengan ejaan PUEBI dan tanda baca yang rapi tanpa menambah informasi di luar audio."
    ),
    TEACHING_NOTES(
        label = "Transkrip + Poin Ajar",
        instruction = "Transkrip rekaman suara ini secara akurat, lalu di bagian bawahnya susun bagian 'Ringkasan Poin Mengajar' dalam bentuk poin-poin terstruktur yang siap dipakai untuk RPP atau LKPD."
    ),
    PROMPT_READY(
        label = "Ringkas Jadi Topik / Prompt",
        instruction = "Tangkap inti rekaman suara guru ini dan ubah menjadi 1-2 kalimat topik/instruksi pembelajaran Kurikulum Merdeka yang ringkas dan siap dipakai sebagai input generator LKPD atau ilustrasi."
    )
}

data class TeacherChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val roleBadge: String = "",
    val isStreaming: Boolean = false
)

enum class LkpdTemplateStyle(
    val title: String,
    val subtitle: String,
    val badge: String,
    val visualStyleHint: String
) {
    EKSPERIMEN_SAINS(
        title = "LKPD Eksperimen & Observasi",
        subtitle = "Langkah penemuan ilmiah, tabel pengamatan & analisis visual",
        badge = "INKUIRI",
        visualStyleHint = "vibrant 2D animated educational science illustration showing students or natural phenomenon in action"
    ),
    PROYEK_PJBL(
        title = "LKPD Tantangan Proyek (PjBL)",
        subtitle = "Studi kasus nyata, kolaborasi tim & perancangan produk solusi",
        badge = "PROYEK",
        visualStyleHint = "colorful 3D animated educational scene of Indonesian students collaborating on a real-world creative project"
    ),
    LITERASI_VISUAL(
        title = "LKPD Literasi Visual & Kasus",
        subtitle = "Amati gambar bertema, jawab pemantik HOTS & simpulkan konsep",
        badge = "VISUAL",
        visualStyleHint = "bright modern storybook cartoon illustration rich with observable clues and clear educational elements"
    ),
    GAMIFIKASI_MISI(
        title = "LKPD Misi Petualangan (Joyful)",
        subtitle = "Misi berlevel, tantangan kreatif & refleksi seru berkesadaran",
        badge = "MISI SERU",
        visualStyleHint = "playful 2D animated adventure cartoon illustration themed around learning discovery, bright cheerful colors"
    )
}

data class LkpdActivityBlock(
    val stageTitle: String,
    val deepLearningBadge: String,
    val instructions: String,
    val tasks: List<String>,
    val studentResponseHint: String
)

data class StructuredLkpd(
    val templateStyle: LkpdTemplateStyle,
    val title: String,
    val subtitle: String,
    val educationLevel: String,
    val phase: String,
    val grade: String,
    val subject: String,
    val topic: String,
    val duration: String,
    val dimensions: List<String>,
    val learningObjectives: List<String>,
    val mindfulGuide: List<String>,
    val visualPromptEn: String,
    val visualCaption: String,
    val activities: List<LkpdActivityBlock>,
    val selfAssessmentChecklist: List<String>,
    val teacherNotesAndKey: String
)

object LkpdTemplateDefaults {
    fun emptySkeleton(
        style: LkpdTemplateStyle = LkpdTemplateStyle.LITERASI_VISUAL,
        educationLevel: String = "SMP / MTs",
        phase: String = "Fase D",
        grade: String = "Kelas 7 / Semester 1",
        subject: String = "IPA",
        topic: String = "Siklus Air & Pelestarian Sumber Air Bersih",
        duration: String = "2 x 40 Menit",
        dimensions: List<String> = listOf("Penalaran Kritis", "Kreativitas", "Kolaborasi")
    ): StructuredLkpd {
        return StructuredLkpd(
            templateStyle = style,
            title = "LKPD Interaktif: $topic",
            subtitle = "${style.title} • $subject ($grade)",
            educationLevel = educationLevel,
            phase = phase,
            grade = grade,
            subject = subject,
            topic = topic,
            duration = duration,
            dimensions = dimensions,
            learningObjectives = listOf(
                "Peserta didik mampu mengidentifikasi konsep inti pada materi $topic melalui pengamatan ilustrasi dan diskusi.",
                "Peserta didik mampu mengaplikasikan pemahaman untuk menyelesaikan tantangan kontekstual secara kolaboratif."
            ),
            mindfulGuide = listOf(
                "Awali aktivitas dengan membaca doa dan menenangkan fokus pikiran selama 1 menit (Berkesadaran).",
                "Amati gambar ilustrasi bertema di bawah dengan saksama sebelum menjawab misi.",
                "Diskusikan setiap temuan bersama anggota kelompok dengan saling menghargai."
            ),
            visualPromptEn = "${style.visualStyleHint}, depicting the topic '$topic' for $subject ($educationLevel), bright cheerful colors, clear visual details for student observation, no messy text labels",
            visualCaption = "Ilustrasi Tematik: Amati detail proses dan hubungan antar unsur pada gambar untuk membantu menjawab Misi 1 dan Misi 2.",
            activities = listOf(
                LkpdActivityBlock(
                    stageTitle = "Misi 1 — Memahami & Mengamati Gambar",
                    deepLearningBadge = "Understand • Mindful",
                    instructions = "Perhatikan gambar ilustrasi tema \"$topic\" di atas, lalu catat hasil pengamatanmu.",
                    tasks = listOf(
                        "Sebutkan 3 fenomena atau unsur penting yang terlihat pada ilustrasi tema $topic!",
                        "Mengapa unsur-unsur tersebut saling bergantung satu sama lain?"
                    ),
                    studentResponseHint = "Tuliskan hasil pengamatan kelompokmu di kotak jawaban atau buku tugas..."
                ),
                LkpdActivityBlock(
                    stageTitle = "Misi 2 — Mengaplikasi & Tantangan Nyata",
                    deepLearningBadge = "Apply • Meaningful",
                    instructions = "Rancang solusi atau percobaan sederhana yang berkaitan dengan lingkungan sekitar sekolah.",
                    tasks = listOf(
                        "Identifikasi satu permasalahan nyata di sekitar sekolah/rumah terkait $topic.",
                        "Susun 3 langkah aksi nyata yang dapat dilakukan siswa untuk mengatasinya."
                    ),
                    studentResponseHint = "Gambarkan skema ide atau poin langkah aksi kelompok..."
                ),
                LkpdActivityBlock(
                    stageTitle = "Misi 3 — Merefleksi Diri",
                    deepLearningBadge = "Reflect • Joyful",
                    instructions = "Lakukan refleksi jujur mengenai pengalaman belajarmu hari ini.",
                    tasks = listOf(
                        "Hal baru paling menarik apa yang kamu pahami hari ini?",
                        "Komitmen kecil apa yang akan kamu praktikkan mulai minggu ini?"
                    ),
                    studentResponseHint = "Tuliskan refleksi singkat dari hatimu..."
                )
            ),
            selfAssessmentChecklist = listOf(
                "Saya mengamati gambar dan petunjuk belajar dengan penuh kesadaran.",
                "Saya aktif berdiskusi dan menyampaikan ide berbasis alasan logis.",
                "Saya mampu mengaitkan materi dengan manfaat nyata dalam kehidupan sehari-hari."
            ),
            teacherNotesAndKey = "Kunci fasilitasi: Dorong siswa menyebutkan komponen utama pada ilustrasi sebelum masuk ke analisis sebab-akibat. Berikan penguatan positif pada proses kolaborasi."
        )
    }
}

object LkpdMarkdownFormatter {
    fun toMarkdown(lkpd: StructuredLkpd, profile: TeacherProfile): String {
        val sb = StringBuilder()
        sb.appendLine("# ${lkpd.title}")
        sb.appendLine("**${lkpd.subtitle}**")
        sb.appendLine()
        sb.appendLine("## Identitas Lembar Kerja")
        sb.appendLine("- **Satuan Pendidikan:** ${profile.schoolName} (NPSN: ${profile.schoolNpsn})")
        sb.appendLine("- **Alamat Sekolah:** ${profile.schoolAddress}")
        sb.appendLine("- **Penyusun / Guru:** ${profile.teacherName} (NIP. ${profile.nip})")
        sb.appendLine("- **Mata Pelajaran:** ${lkpd.subject} | **Jenjang/Fase:** ${lkpd.educationLevel} (${lkpd.phase})")
        sb.appendLine("- **Kelas / Alokasi:** ${lkpd.grade} • ${lkpd.duration}")
        sb.appendLine("- **Dimensi Profil Lulusan:** ${lkpd.dimensions.joinToString(", ")}")
        sb.appendLine("- **Identitas Siswa/Kelompok:** Nama: ______________________ | Kelas: ______ | Kelompok: ____")
        sb.appendLine()
        sb.appendLine("## Tujuan Pembelajaran")
        lkpd.learningObjectives.forEachIndexed { i, tp ->
            sb.appendLine("${i + 1}. $tp")
        }
        sb.appendLine()
        sb.appendLine("## Petunjuk Belajar Berkesadaran (Mindful Guide)")
        lkpd.mindfulGuide.forEach { guide ->
            sb.appendLine("- $guide")
        }
        sb.appendLine()
        sb.appendLine("## Ilustrasi Visual Tema")
        sb.appendLine("> *${lkpd.visualCaption}*")
        sb.appendLine()
        lkpd.activities.forEach { block ->
            sb.appendLine("## ${block.stageTitle} (${block.deepLearningBadge})")
            sb.appendLine(block.instructions)
            block.tasks.forEachIndexed { idx, task ->
                sb.appendLine("${idx + 1}. $task")
            }
            sb.appendLine("- *Area Jawaban:* ${block.studentResponseHint}")
            sb.appendLine()
        }
        sb.appendLine("## Ceklis Penilaian Diri Siswa")
        lkpd.selfAssessmentChecklist.forEach { item ->
            sb.appendLine("- [ ] $item")
        }
        sb.appendLine()
        sb.appendLine("## Catatan & Kunci Fasilitasi Guru")
        sb.appendLine(lkpd.teacherNotesAndKey)
        sb.appendLine()
        sb.appendLine("## Lembar Pengesahan")
        sb.appendLine("- **Mengetahui, Kepala Sekolah:** ${profile.principalName} (NIP. ${profile.principalNip})")
        sb.appendLine("- **Guru Mata Pelajaran:** ${profile.teacherName} (NIP. ${profile.nip})")
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine("*${TeacherProfile.POWERED_BY_ATTRIBUTION}*")
        return sb.toString().trim()
    }
}
