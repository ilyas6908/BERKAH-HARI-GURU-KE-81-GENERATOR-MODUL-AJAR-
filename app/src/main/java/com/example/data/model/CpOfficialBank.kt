package com.example.data.model

/**
 * Bank Capaian Pembelajaran (CP) luring (offline) yang diselaraskan dengan
 * Keputusan Kepala BSKAP No. 046/H/KR/2025 (Fase Fondasi sampai Fase F),
 * termasuk mata pelajaran Koding & Kecerdasan Artifisial (KKA) sesuai
 * Kepmendikdasmen No. 127/P/2025.
 */
data class CpOfficialEntry(
    val id: String,
    val level: String,
    val phase: String,
    val presetIndex: Int,
    val subject: String,
    val element: String,
    val cpText: String,
    val sampleTopic: String,
    val sourceRef: String = "BSKAP No. 046/H/KR/2025"
)

object CpOfficialBank {

    val phaseFilters: List<String> = listOf(
        "Semua Fase",
        "Fase Fondasi",
        "Fase A",
        "Fase B",
        "Fase C",
        "Fase D",
        "Fase E",
        "Fase F"
    )

    val entries: List<CpOfficialEntry> = listOf(
        // ==================== FASE FONDASI (PAUD) ====================
        CpOfficialEntry(
            id = "cp_fondasi_agama",
            level = "PAUD",
            phase = "Fase Fondasi",
            presetIndex = 0,
            subject = "Nilai Agama & Budi Pekerti",
            element = "Pengenalan Nilai Agama",
            cpText = "Anak mengenal Tuhan Yang Maha Esa, mempraktikkan nilai ibadah sederhana, bersyukur, menjaga kebersihan diri dan lingkungan, serta menunjukkan sikap kasih sayang kepada sesama makhluk ciptaan-Nya.",
            sampleTopic = "Mengenal Doa Harian & Kebersihan Diri"
        ),
        CpOfficialEntry(
            id = "cp_fondasi_jatidiri",
            level = "PAUD",
            phase = "Fase Fondasi",
            presetIndex = 0,
            subject = "Jati Diri",
            element = "Emosi & Kemandirian",
            cpText = "Anak mengenali, mengekspresikan, dan mengelola emosi diri serta membangun hubungan sosial secara sehat, memahami rutinitas harian termasuk 7 Kebiasaan Anak Indonesia Hebat, dan menggunakan gerak motorik untuk eksplorasi.",
            sampleTopic = "Rutinitas Sehat & Mengenal Emosi"
        ),
        CpOfficialEntry(
            id = "cp_fondasi_steam",
            level = "PAUD",
            phase = "Fase Fondasi",
            presetIndex = 0,
            subject = "Dasar Literasi, Matematika & STEAM",
            element = "Eksplorasi Lingkungan",
            cpText = "Anak menunjukkan minat dan kegemaran belajar melalui bermain, mengenali pola bilangan sederhana, bereksplorasi dengan benda sekitar, serta mengekspresikan gagasan melalui karya seni dan cerita lisan.",
            sampleTopic = "Bermain Pola Warna & Bentuk di Sekitar"
        ),

        // ==================== FASE A (SD/MI KELAS 1-2) ====================
        CpOfficialEntry(
            id = "cp_a_bindo",
            level = "SD/MI",
            phase = "Fase A",
            presetIndex = 1,
            subject = "Bahasa Indonesia",
            element = "Menyimak & Membaca Permulaan",
            cpText = "Peserta didik mampu bersikap menjadi pendengar yang penuh perhatian, memahami pesan lisan, membaca kata-kata sederhana yang sering ditemui sehari-hari, serta menceritakan kembali isi cerita pendek secara runtut.",
            sampleTopic = "Membaca Cerita Bergambar & Pesan Moral"
        ),
        CpOfficialEntry(
            id = "cp_a_mtk",
            level = "SD/MI",
            phase = "Fase A",
            presetIndex = 1,
            subject = "Matematika",
            element = "Bilangan",
            cpText = "Peserta didik menunjukkan pemahaman dan intuisi bilangan cacah sampai 100, melakukan penjumlahan dan pengurangan menggunakan benda konkret, serta mengenali pecahan setengah dan seperempat secara kontekstual.",
            sampleTopic = "Penjumlahan & Pengurangan Benda Konkret"
        ),
        CpOfficialEntry(
            id = "cp_a_pp",
            level = "SD/MI",
            phase = "Fase A",
            presetIndex = 1,
            subject = "Pendidikan Pancasila",
            element = "Pancasila & Bhinneka Tunggal Ika",
            cpText = "Peserta didik mengenal bendera negara, lagu kebangsaan, simbol serta sila-sila Pancasila, dan menghargai keberagaman identitas diri, keluarga, serta teman di lingkungan rumah dan sekolah.",
            sampleTopic = "Simbol Sila Pancasila & Hidup Rukun"
        ),

        // ==================== FASE B (SD/MI KELAS 3-4) ====================
        CpOfficialEntry(
            id = "cp_b_ipas",
            level = "SD/MI",
            phase = "Fase B",
            presetIndex = 2,
            subject = "IPAS",
            element = "Pemahaman IPAS",
            cpText = "Peserta didik menganalisis hubungan antara bentuk serta fungsi bagian tubuh pada manusia dan tumbuhan, siklus hidup makhluk hidup, perubahan wujud zat, serta ragam bentang alam dan keragaman budaya di daerahnya.",
            sampleTopic = "Bagian Tumbuhan & Perubahan Wujud Zat"
        ),
        CpOfficialEntry(
            id = "cp_b_mtk",
            level = "SD/MI",
            phase = "Fase B",
            presetIndex = 2,
            subject = "Matematika",
            element = "Bilangan & Geometri",
            cpText = "Peserta didik memahami bilangan cacah sampai 10.000, operasi hitung perkalian dan pembagian, pecahan senilai, serta mengidentifikasi ciri-ciri bangun datar dan pengukuran luas/keliling sederhana.",
            sampleTopic = "Pecahan Senilai & Keliling Bangun Datar"
        ),
        CpOfficialEntry(
            id = "cp_b_bindo",
            level = "SD/MI",
            phase = "Fase B",
            presetIndex = 2,
            subject = "Bahasa Indonesia",
            element = "Membaca & Menulis",
            cpText = "Peserta didik memahami ide pokok dan ide pendukung pada teks informatif maupun narasi, menulis teks sederhana dengan ejaan dan tanda baca yang tepat, serta berdiskusi santun menghargai pendapat teman.",
            sampleTopic = "Ide Pokok Teks Informatif & Diskusi Santun"
        ),

        // ==================== FASE C (SD/MI KELAS 5-6) ====================
        CpOfficialEntry(
            id = "cp_c_ipas",
            level = "SD/MI",
            phase = "Fase C",
            presetIndex = 3,
            subject = "IPAS",
            element = "Pemahaman IPAS & Keterampilan Proses",
            cpText = "Peserta didik memahami sistem organ tubuh manusia, hubungan antar komponen ekosistem dan jaring-jaring makanan, gelombang bunyi dan cahaya, energi terbarukan, serta perubahan kondisi alam dan perjuangan bangsa.",
            sampleTopic = "Rantai Makanan & Keseimbangan Ekosistem"
        ),
        CpOfficialEntry(
            id = "cp_c_mtk",
            level = "SD/MI",
            phase = "Fase C",
            presetIndex = 3,
            subject = "Matematika",
            element = "Bilangan & Analisis Data",
            cpText = "Peserta didik mampu membandingkan, mengurutkan, serta melakukan operasi hitung pecahan dan desimal, menentukan rasio sederhana, menghitung volume bangun ruang kubus dan balok, serta menyajikan data dalam tabel dan diagram.",
            sampleTopic = "Operasi Pecahan, Rasio & Diagram Data"
        ),
        CpOfficialEntry(
            id = "cp_c_kka",
            level = "SD/MI",
            phase = "Fase C",
            presetIndex = 3,
            subject = "Koding & Kecerdasan Artifisial (KKA)",
            element = "Berpikir Komputasional & Etika KA",
            cpText = "Peserta didik mengenal konsep berpikir komputasional melalui dekomposisi dan pola langkah logis (plugged/unplugged), memahami cara kerja sederhana teknologi kecerdasan artifisial di kehidupan sehari-hari, serta menerapkan etika dan keamanan digital dasar.",
            sampleTopic = "Algoritma Unplugged & Literasi Etika KA",
            sourceRef = "BSKAP No. 046/H/KR/2025 • Kepmendikdasmen 127/P/2025"
        ),

        // ==================== FASE D (SMP/MTs KELAS 7-9) ====================
        CpOfficialEntry(
            id = "cp_d_ipa",
            level = "SMP/MTs",
            phase = "Fase D",
            presetIndex = 4,
            subject = "IPA",
            element = "Pemahaman IPA & Keterampilan Proses",
            cpText = "Peserta didik memahami klasifikasi makhluk hidup, interaksi antar makhluk hidup dan lingkungannya, sistem organisasi kehidupan, zat dan perubahannya, energi dan gerak, getaran/gelombang, listrik dan magnet, serta tata surya dan mitigasi perubahan iklim.",
            sampleTopic = "Ekosistem, Interaksi Makhluk Hidup & Mitigasi Iklim"
        ),
        CpOfficialEntry(
            id = "cp_d_mtk",
            level = "SMP/MTs",
            phase = "Fase D",
            presetIndex = 4,
            subject = "Matematika",
            element = "Aljabar, Geometri & Data",
            cpText = "Peserta didik memahami bilangan bulat, rasional, dan berpangkat, menyelesaikan persamaan dan pertidaksamaan linear, teorema Pythagoras, transformasi geometri, bangun ruang sisi datar/lengkung, serta analisis data dan peluang sederhana.",
            sampleTopic = "Persamaan Linear, Pythagoras & Peluang"
        ),
        CpOfficialEntry(
            id = "cp_d_bindo",
            level = "SMP/MTs",
            phase = "Fase D",
            presetIndex = 4,
            subject = "Bahasa Indonesia",
            element = "Literasi Teks & Komunikasi",
            cpText = "Peserta didik menganalisis informasi dan struktur pada teks laporan hasil observasi, eksplanasi, persuasif, prosedur, dan karya sastra, serta mempresentasikan gagasan secara kritis, kreatif, dan beretika di berbagai media.",
            sampleTopic = "Teks Eksplanasi Fenomena Lingkungan"
        ),
        CpOfficialEntry(
            id = "cp_d_bing",
            level = "SMP/MTs",
            phase = "Fase D",
            presetIndex = 4,
            subject = "Bahasa Inggris",
            element = "Listening-Speaking & Reading-Viewing",
            cpText = "Peserta didik menggunakan bahasa Inggris untuk berinteraksi dan bertukar ide pada situasi sehari-hari, memahami serta memproduksi teks deskriptif, recount, procedure, dan narrative multimodal sesuai konteks kehidupan remaja.",
            sampleTopic = "Descriptive & Procedure Text in Daily Life"
        ),
        CpOfficialEntry(
            id = "cp_d_ips",
            level = "SMP/MTs",
            phase = "Fase D",
            presetIndex = 4,
            subject = "IPS",
            element = "Pemahaman Konsep & Keterampilan Proses",
            cpText = "Peserta didik memahami konektivitas antarruang dan waktu, dinamika interaksi sosial, aktivitas ekonomi dan literasi finansial dasar, perkembangan sejarah bangsa, serta upaya menjaga keberlanjutan lingkungan hidup.",
            sampleTopic = "Interaksi Sosial, Literasi Finansial & Ekonomi Kreatif"
        ),
        CpOfficialEntry(
            id = "cp_d_inf",
            level = "SMP/MTs",
            phase = "Fase D",
            presetIndex = 4,
            subject = "Informatika",
            element = "Berpikir Komputasional & Literasi Digital",
            cpText = "Peserta didik menerapkan berpikir komputasional untuk menyelesaikan persoalan diskrit, memahami sistem komputer dan jaringan internet, mengolah data menggunakan aplikasi perkantoran, serta menjaga etika dan keamanan bermedia digital.",
            sampleTopic = "Berpikir Komputasional, Data & Keamanan Digital"
        ),
        CpOfficialEntry(
            id = "cp_d_kka",
            level = "SMP/MTs",
            phase = "Fase D",
            presetIndex = 4,
            subject = "Koding & Kecerdasan Artifisial (KKA)",
            element = "Pemrograman Dasar & Pemanfaatan KA",
            cpText = "Peserta didik merancang algoritma dan program sederhana berbasis blok atau teks, memahami konsep data latih dan klasifikasi pada kecerdasan artifisial, mengevaluasi bias/halusinasi informasi digital, serta memanfaatkan KA secara bertanggung jawab untuk proyek kreatif.",
            sampleTopic = "Logika Pemrograman & Evaluasi Bias Informasi KA",
            sourceRef = "BSKAP No. 046/H/KR/2025 • Kepmendikdasmen 127/P/2025"
        ),
        CpOfficialEntry(
            id = "cp_d_pai",
            level = "SMP/MTs",
            phase = "Fase D",
            presetIndex = 4,
            subject = "Pendidikan Agama Islam",
            element = "Al-Qur'an, Akidah, Akhlak & Fikih",
            cpText = "Peserta didik memahami ayat-ayat Al-Qur'an dan hadis tentang toleransi dan peduli lingkungan, menguatkan keimanan dan akhlak mulia dalam kehidupan remaja, serta menerapkan ketentuan ibadah dan moderasi beragama.",
            sampleTopic = "Moderasi Beragama, Kejujuran & Peduli Sesama"
        ),

        // ==================== FASE E (SMA/MA/SMK KELAS 10) ====================
        CpOfficialEntry(
            id = "cp_e_ipa",
            level = "SMA/MA",
            phase = "Fase E",
            presetIndex = 5,
            subject = "IPA",
            element = "Fisika, Kimia & Biologi Terpadu",
            cpText = "Peserta didik menerapkan prinsip pengukuran ilmiah, hukum dasar kimia dan kimia hijau, energi terbarukan, keanekaragaman hayati, serta ekosistem dan pemanasan global melalui penyelidikan ilmiah berbasis bukti.",
            sampleTopic = "Kimia Hijau, Energi Terbarukan & Pemanasan Global"
        ),
        CpOfficialEntry(
            id = "cp_e_mtk",
            level = "SMA/MA",
            phase = "Fase E",
            presetIndex = 5,
            subject = "Matematika",
            element = "Bilangan, Aljabar & Peluang",
            cpText = "Peserta didik menggeneralisasi sifat eksponen dan logaritma, barisan dan deret, sistem persamaan/pertidaksamaan linear tiga variabel, fungsi kuadrat, perbandingan trigonometri, serta statistika dan peluang majemuk.",
            sampleTopic = "Eksponen, Fungsi Kuadrat & Statistika"
        ),
        CpOfficialEntry(
            id = "cp_e_kka",
            level = "SMA/MA",
            phase = "Fase E",
            presetIndex = 5,
            subject = "Koding & Kecerdasan Artifisial (KKA)",
            element = "Pemrograman Teks & Rekayasa Prompt",
            cpText = "Peserta didik membangun aplikasi sederhana dengan pemrograman terstruktur, memahami dasar pembelajaran mesin (supervised/unsupervised), merancang prompt yang efektif dan terverifikasi, serta mengkaji dampak sosial, privasi, dan etika KA.",
            sampleTopic = "Pemrograman Terstruktur & Etika Privasi KA",
            sourceRef = "BSKAP No. 046/H/KR/2025 • Kepmendikdasmen 127/P/2025"
        ),

        // ==================== FASE F (SMA/MA/SMK KELAS 11-12) ====================
        CpOfficialEntry(
            id = "cp_f_mtk",
            level = "SMA/MA",
            phase = "Fase F",
            presetIndex = 6,
            subject = "Matematika",
            element = "Kalkulus Dasar, Matriks & Kombinatorika",
            cpText = "Peserta didik memodelkan masalah nyata menggunakan matriks, fungsi komposisi dan invers, lingkaran, limit dan turunan fungsi aljabar, serta kaidah pencacahan dan distribusi peluang untuk pengambilan keputusan berbasis data.",
            sampleTopic = "Turunan Fungsi Aljabar & Pemodelan Optimasi"
        ),
        CpOfficialEntry(
            id = "cp_f_bindo",
            level = "SMA/MA",
            phase = "Fase F",
            presetIndex = 6,
            subject = "Bahasa Indonesia",
            element = "Teks Argumentasi & Karya Ilmiah",
            cpText = "Peserta didik mengevaluasi gagasan dan akurasi sumber dalam teks argumentasi, editorial, resensi, dan karya ilmiah, serta menyusun tulisan akademik dan presentasi persuasif yang logis, orisinal, dan menjunjung integritas akademik.",
            sampleTopic = "Menulis Karya Ilmiah & Integritas Akademik"
        ),
        CpOfficialEntry(
            id = "cp_f_kka",
            level = "SMK/MAK",
            phase = "Fase F",
            presetIndex = 7,
            subject = "Koding & Kecerdasan Artifisial (KKA)",
            element = "Pengembangan Proyek & Tata Kelola KA",
            cpText = "Peserta didik merancang dan menguji prototipe solusi berbasis koding dan integrasi model kecerdasan artifisial untuk kebutuhan masyarakat atau dunia kerja, lengkap dengan dokumentasi uji coba, mitigasi risiko keamanan data, dan prinsip human-centered AI.",
            sampleTopic = "Prototipe Solusi Berbasis KA & Audit Data",
            sourceRef = "BSKAP No. 046/H/KR/2025 • Kepmendikdasmen 127/P/2025"
        )
    )

    fun filter(
        phaseFilter: String,
        query: String
    ): List<CpOfficialEntry> {
        val cleanQuery = query.trim()
        return entries.filter { entry ->
            val matchPhase = phaseFilter == "Semua Fase" || entry.phase.equals(phaseFilter, ignoreCase = true)
            val matchQuery = cleanQuery.isEmpty() ||
                entry.subject.contains(cleanQuery, ignoreCase = true) ||
                entry.element.contains(cleanQuery, ignoreCase = true) ||
                entry.cpText.contains(cleanQuery, ignoreCase = true) ||
                entry.sampleTopic.contains(cleanQuery, ignoreCase = true) ||
                entry.phase.contains(cleanQuery, ignoreCase = true)
            matchPhase && matchQuery
        }
    }
}
