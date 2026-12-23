package com.example.data.model

enum class KkaMode(val label: String) {
    UNPLUGGED("Unplugged (Tanpa Komputer)"),
    PLUGGED("Plugged (Perangkat / AI)")
}

data class KkaActivityTemplate(
    val id: String,
    val title: String,
    val phase: String,
    val gradeSuggestion: String,
    val mode: KkaMode,
    val duration: String,
    val topicTag: String,
    val objectives: List<String>,
    val toolsNeeded: List<String>,
    val steps: List<String>,
    val ethicsFocus: String,
    val reflectionPrompt: String
) {
    fun buildMarkdown(profile: TeacherProfile): String = buildString {
        appendLine("# LKPD & AKTIVITAS KKA: $title")
        appendLine("**Dasar Regulasi:** Kepmendikdasmen No. 127/P/2025 (Koding & Kecerdasan Artifisial) • Permendikdasmen No. 10 & 13/2025")
        appendLine("**Satuan Pendidikan:** ${profile.schoolName} | **Fase / Kelas:** $phase ($gradeSuggestion) | **Mode:** ${mode.label} | **Durasi:** $duration")
        appendLine()
        appendLine("## 1. Tujuan Pembelajaran")
        objectives.forEachIndexed { i, o -> appendLine("${i + 1}. $o") }
        appendLine()
        appendLine("## 2. Alat & Bahan")
        toolsNeeded.forEach { t -> appendLine("- $t") }
        appendLine()
        appendLine("## 3. Langkah Aktivitas (Memahami → Mengaplikasi → Merefleksi)")
        steps.forEachIndexed { i, s -> appendLine("${i + 1}. $s") }
        appendLine()
        appendLine("## 4. Fokus Etika & Keamanan Kecerdasan Artifisial")
        appendLine(ethicsFocus)
        appendLine()
        appendLine("## 5. Rubrik Etika & Ketercapaian KKA")
        appendLine("| Aspek | Mulai Berkembang | Berkembang | Cakap | Sangat Cakap |")
        appendLine("| --- | --- | --- | --- | --- |")
        appendLine("| Berpikir Komputasional | Mengikuti arahan langkah dasar | Mengurai masalah sederhana | Menyusun algoritma logis & runtut | Mengoptimalkan solusi & menjelaskan alasan |")
        appendLine("| Kejujuran & Privasi Data | Perlu diingatkan aturan privasi | Menyebut data yang perlu dijaga | Tidak membagikan data pribadi ke AI | Memandu teman menjaga privasi & atribusi karya |")
        appendLine("| Verifikasi Fakta AI | Menerima jawaban AI apa adanya | Memeriksa 1 sumber pembanding | Memvalidasi fakta dengan sumber tepercaya | Mengkritisi bias/kekeliruan keluaran AI |")
        appendLine()
        appendLine("## 6. Pertanyaan Refleksi Siswa")
        appendLine("- $reflectionPrompt")
    }
}

object KkaActivityCatalog {
    val templates: List<KkaActivityTemplate> = listOf(
        KkaActivityTemplate(
            id = "kka_c_unplugged_robot",
            title = "Robot Teman: Algoritma Panah di Lantai Kelas",
            phase = "Fase C",
            gradeSuggestion = "Kelas 5–6 SD",
            mode = KkaMode.UNPLUGGED,
            duration = "2 JP (70 menit)",
            topicTag = "Berpikir Komputasional",
            objectives = listOf(
                "Menyusun urutan instruksi (algoritma) yang tepat untuk memandu teman mencapai titik tujuan.",
                "Menemukan dan memperbaiki kesalahan langkah (debugging) secara kolaboratif."
            ),
            toolsNeeded = listOf("Kartu panah (Maju, Belok Kiri, Belok Kanan, Ambil)", "Lakban kotak grid 5x5 di lantai", "Penanda rintangan (botol/buku)"),
            steps = listOf(
                "Memahami: Diskusikan bagaimana mesin hanya menjalankan perintah persis sesuai urutan tanpa menebak.",
                "Mengaplikasi: Satu siswa berperan sebagai Robot dan satu lagi sebagai Programmer yang menyusun kartu panah.",
                "Jika Robot menabrak rintangan, hentikan lalu lakukan debugging pada kartu panah.",
                "Merefleksi: Tukar peran dan bandingkan siapa yang menyusun jalur paling efisien."
            ),
            ethicsFocus = "Mengajarkan bahwa manusia bertanggung jawab penuh merancang instruksi yang aman bagi sistem otomatis.",
            reflectionPrompt = "Kesalahan langkah apa yang paling sering terjadi saat memberi perintah, dan bagaimana cara kalian memperbaikinya?"
        ),
        KkaActivityTemplate(
            id = "kka_c_plugged_prompt",
            title = "Detektif Fakta: Membandingkan Jawaban AI & Buku Paket",
            phase = "Fase C",
            gradeSuggestion = "Kelas 5–6 SD",
            mode = KkaMode.PLUGGED,
            duration = "2 JP (70 menit)",
            topicTag = "Literasi & Etika AI",
            objectives = listOf(
                "Menuliskan pertanyaan (prompt) yang jelas dan sopan.",
                "Membandingkan jawaban AI dengan sumber buku resmi untuk mengenali potensi kekeliruan."
            ),
            toolsNeeded = listOf("1 laptop/tablet guru terhubung proyektor (atau perangkat kelompok)", "Buku paket IPA/IPS", "Lembar ceklis fakta"),
            steps = listOf(
                "Memahami: Guru menampilkan cara kerja AI generatif yang memprediksi kata, bukan 'mengetahui segalanya'.",
                "Mengaplikasi: Kelompok membuat 2 pertanyaan materi pelajaran dan menguji jawabannya bersama guru.",
                "Cek silang setiap fakta kunci (angka, tanggal, istilah) dengan buku paket.",
                "Merefleksi: Beri tanda centang hijau (terverifikasi) atau kuning (perlu koreksi)."
            ),
            ethicsFocus = "Larangan menyalin mentah keluaran AI sebagai tugas sendiri serta larangan memasukkan nama lengkap/alamat/foto pribadi ke chatbot.",
            reflectionPrompt = "Mengapa kita tetap harus mengecek ulang jawaban dari AI menggunakan buku atau bimbingan guru?"
        ),
        KkaActivityTemplate(
            id = "kka_d_unplugged_sort",
            title = "Dekomposisi & Pola: Klasifikasi Sampah Cerdas (Machine Learning Unplugged)",
            phase = "Fase D",
            gradeSuggestion = "Kelas 7–9 SMP",
            mode = KkaMode.UNPLUGGED,
            duration = "2 JP (80 menit)",
            topicTag = "Literasi Data & ML",
            objectives = listOf(
                "Menjelaskan konsep data latih (training data) dan label melalui simulasi kartu benda.",
                "Mengidentifikasi bias data apabila contoh yang diberikan tidak seimbang."
            ),
            toolsNeeded = listOf("24 kartu gambar sampah organik, anorganik, & B3", "3 kotak label kategori", "Spidol dan kertas plano"),
            steps = listOf(
                "Memahami: Kenalkan bagaimana komputer belajar membedakan objek dari banyak contoh berlabel.",
                "Mengaplikasi: Tahap 1 latih 'model manusia' hanya dengan 4 kartu; uji dengan 6 kartu baru yang menantang.",
                "Tahap 2 perbanyak data latih yang beragam (termasuk bungkus kertas berlapis plastik), lalu uji ulang akurasi.",
                "Merefleksi: Hitung persentase ketepatan dan bahas penyebab bias klasifikasi."
            ),
            ethicsFocus = "Menekankan keadilan data: jika data latih tidak mewakili keragaman nyata, keputusan AI dapat tidak adil.",
            reflectionPrompt = "Apa dampaknya jika sebuah sistem AI hanya dilatih dengan data dari satu kelompok atau lingkungan saja?"
        ),
        KkaActivityTemplate(
            id = "kka_d_plugged_scratch",
            title = "Simulasi Hemat Energi dengan Koding Blok & Logika Percabangan",
            phase = "Fase D",
            gradeSuggestion = "Kelas 7–9 SMP",
            mode = KkaMode.PLUGGED,
            duration = "3 JP (120 menit)",
            topicTag = "Koding & Algoritma",
            objectives = listOf(
                "Menerapkan percabangan (IF–ELSE) dan perulangan dalam aplikasi koding visual (Scratch/Blockly).",
                "Mendesain simulasi kampanye hemat listrik sekolah."
            ),
            toolsNeeded = listOf("Komputer/tablet dengan Scratch atau editor koding blok offline", "Sketsa flowchart di kertas"),
            steps = listOf(
                "Memahami: Identifikasi kebiasaan boros energi di kelas dan ubah menjadi aturan logika IF–ELSE.",
                "Mengaplikasi: Rancang karakter interaktif yang menyalakan/mematikan lampu sesuai kondisi cahaya ruangan.",
                "Uji coba antar kelompok dan catat saran peningkatan antarmuka.",
                "Merefleksi: Presentasikan alur logika program dalam 2 menit."
            ),
            ethicsFocus = "Mencantumkan atribusi jika menggunakan aset gambar/suara bebas lisensi.",
            reflectionPrompt = "Bagian logika mana yang paling membantu menyelesaikan masalah nyata di lingkungan sekolahmu?"
        ),
        KkaActivityTemplate(
            id = "kka_ef_unplugged_ethics",
            title = "Sidang Etika AI: Privasi, Deepfake & Hak Cipta Karya",
            phase = "Fase E–F",
            gradeSuggestion = "Kelas 10–12 SMA/SMK",
            mode = KkaMode.UNPLUGGED,
            duration = "2 JP (90 menit)",
            topicTag = "Etika & Regulasi AI",
            objectives = listOf(
                "Menganalisis dilema etika penggunaan AI di sekolah, media sosial, dan dunia kerja.",
                "Merumuskan Piagam Penggunaan AI Bertanggung Jawab di kelas."
            ),
            toolsNeeded = listOf("Kartu studi kasus dilema AI", "Kertas poster A3", "Rubrik argumentasi kritis"),
            steps = listOf(
                "Memahami: Pelajari 4 prinsip etika AI: transparansi, akuntabilitas, privasi data, dan keadilan.",
                "Mengaplikasi: Setiap kelompok memerankan pemangku kepentingan (siswa, guru, pengembang, orang tua) dalam simulasi sidang kasus.",
                "Susun kesepakatan bersama berisi 5 poin aturan penggunaan AI yang jujur di kelas.",
                "Merefleksi: Tandatangani Piagam Kelas dan tempel di papan informasi."
            ),
            ethicsFocus = "Inti modul ini adalah perlindungan data pribadi (UU PDP) dan pencegahan plagiarisme digital.",
            reflectionPrompt = "Bagaimana cara kita tetap memanfaatkan AI untuk belajar lebih dalam tanpa kehilangan kejujuran dan daya pikir kritis?"
        ),
        KkaActivityTemplate(
            id = "kka_ef_plugged_data",
            title = "Analisis Data Sekolah & Prompt Engineering Terstruktur",
            phase = "Fase E–F",
            gradeSuggestion = "Kelas 10–12 SMA/SMK",
            mode = KkaMode.PLUGGED,
            duration = "3 JP (135 menit)",
            topicTag = "Prompt Engineering & Data",
            objectives = listOf(
                "Menyusun prompt berbasis konteks, peran, batasan, dan format keluaran (RTF/CRISP).",
                "Menganalisis dataset anonim sekolah untuk menghasilkan rekomendasi kebijakan berbasis bukti."
            ),
            toolsNeeded = listOf("Spreadsheet (Excel/Sheets)", "Dataset survei minat baca anonim (tanpa nama/NISN)", "Perangkat terhubung internet"),
            steps = listOf(
                "Memahami: Anonimkan data terlebih dahulu — pastikan tidak ada identitas pribadi yang diproses.",
                "Mengaplikasi: Hitung statistik dasar di spreadsheet lalu gunakan prompt terstruktur untuk mengeksplorasi alternatif program literasi.",
                "Bandingkan saran AI dengan fakta lapangan dan revisi menjadi proposal ringkas.",
                "Merefleksi: Dokumentasikan riwayat prompt & alasan memilih atau menolak setiap saran AI."
            ),
            ethicsFocus = "Wajib anonimisasi data sebelum pemrosesan digital dan transparansi pencantuman bantuan AI dalam laporan.",
            reflectionPrompt = "Perbedaan apa yang kamu rasakan antara prompt singkat yang umum dengan prompt terstruktur yang menyertakan batasan etis?"
        )
    )
}
