package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseEntry(
    val versionName: String,
    val buildNumber: Int,
    val date: String,
    val summary: String
)

data class RemoteUpdateResult(
    val hasUpdate: Boolean,
    val remoteVersion: String,
    val remoteBuild: Int,
    val notes: String
)

object AppVersionTracker {
    private const val PREFS_NAME = "ajarmerdeka_version_prefs"
    private const val KEY_LAST_SEEN_CODE = "last_seen_version_code"
    private const val KEY_REMOTE_URL = "remote_version_json_url"

    val releaseHistory: List<AppReleaseEntry> = listOf(
        AppReleaseEntry(
            versionName = "2.11.0",
            buildNumber = 27,
            date = "2026-12-25",
            summary = "Aksi Edit & Hapus Menyeluruh + Waka Akademik Pro Web: Tombol Edit kini hadir di seluruh tabel Web & layar Android (Siswa, GTK, Surat TU/Disposisi, Kas BOS, Sarpras, Jadwal, Beban Auto-Solver, Bank Soal, BK, Jurnal, Tugas/Piket, LJK, Pengumuman, Agenda), Preset Bel Sabtu terpisah di Android & Web, serta Waka Akademik Pro Web lengkap (Auto-Solver 1-klik, Ekspor .xlsx 4-sheet offline, SK JTM PDF ber-QR, Validasi JTM 24-40 JP, Impor aSc & Guru Pengganti WA)."
        ),
        AppReleaseEntry(
            versionName = "2.10.0",
            buildNumber = 26,
            date = "2026-12-25",
            summary = "Finalisasi Lintas Platform: Seluruh 44 menu Portal Web kini fungsional & saling sinkron (RPP+/LKPD/KKA, Siswa & Kartu QR, Presensi Kiosk/Matriks 1-31, Nilai KKTP & Katrol 5 Metode, LJK & Remedial, Bank Soal CBT, 7 Kebiasaan & e-Rapor, Waka Anti-Bentrok, GTK/BOS/Surat, Spin Wheel, Kesehatan Data, Backup AES-256), plus Watermark Sekolah & QR pada Rapor/Kartu ID Massal, Sinkron Real-Time Poin BK & Jurnal Mengajar Cloud, dan Ekspor Paket Arsip Akhir Tahun 1-Klik (.ZIP)."
        ),
        AppReleaseEntry(
            versionName = "2.9.0",
            buildNumber = 25,
            date = "2026-12-24",
            summary = "Bilingual & Kualitas Data: Mode Multi-Bahasa (Bahasa Indonesia, English & العربية dengan dukungan tata letak RTL), Notifikasi Real-Time Pengumuman & Izin/Sakit Siswa lintas perangkat (Firestore), Sinkron Warna Tema Sekolah ke Kop PDF Resmi, Kartu Laporan PNG, Kartu Jadwal PNG & Kartu ID QR Batch, serta Dasbor Kesehatan Data & Deteksi Duplikat (NIS/NISN/NIP ganda, kontak kosong, bentrok jadwal) + Ekspor PDF & Unit Test."
        ),
        AppReleaseEntry(
            versionName = "2.8.0",
            buildNumber = 24,
            date = "2026-12-24",
            summary = "Personalisasi & Otomasi Lanjutan: Kustomisasi 6 Tema Warna Aksen Sekolah (Merdeka Teal, Biru Nusantara, Hijau Madrasah, Indigo Akademik, Emas Pramuka, Maroon Elegan), Auto-Sinkron Real-Time Jadwal Induk Cloud (Firestore snapshot listener tanpa tarik manual), Pengingat Backup Terenkripsi AES-256 Terjadwal (Mingguan/Bulanan + indikator jatuh tempo & kirim ke Drive/Email), serta Checklist Interaktif Rilis Signed APK / Play Store + Cetak PDF."
        ),
        AppReleaseEntry(
            versionName = "2.7.0",
            buildNumber = 23,
            date = "2026-12-24",
            summary = "Paket Keandalan & Tata Kelola Enterprise: Alarm jam mengajar pulih otomatis pasca-restart HP + tombol Masuk Kelas & Tunda 5 mnt + pengingat bel khusus Jumat/Ramadan, Antrean Sinkronisasi Offline jadwal induk Cloud, Widget Layar Utama countdown kelas berikutnya, Kontrol Akses RBAC & Audit Log Waka Akademik, Kunci Otomatis (Auto-Lock) portal idle & Pemberitahuan Privasi UU PDP, Laporan Bulanan Eksekutif Pimpinan PDF ber-QR, serta Panduan Cepat 5 Peran PDF + Unit Test mesin jadwal."
        ),
        AppReleaseEntry(
            versionName = "2.6.0",
            buildNumber = 22,
            date = "2026-12-24",
            summary = "Alarm Jam Mengajar (tabel pengaturan 5, 10, 15, atau isi sendiri menit sebelum jam tiba) + Pengingat Bel Otomatis, Sinkronisasi Cloud Jadwal Induk (Firestore lintas perangkat), Preferensi Hari/Jam Libur Guru (dihindari Auto-Solver), Kartu Jadwal Pribadi Visual PNG (1080×1350 per guru/kelas), Cek Keselarasan Ruang/Lab, dan Rekap Ketercapaian Tatap Muka per Semester + PDF Supervisi."
        ),
        AppReleaseEntry(
            versionName = "2.5.0",
            buildNumber = 21,
            date = "2026-12-24",
            summary = "Waka Akademik Pro: Generator Jadwal Otomatis (Auto-Solver) anti-bentrok & kunci slot, Preset Bel per Hari (Normal, Khusus Jumat, Mode Ramadan & sekolah 5/6 hari), Ekspor Matriks Jadwal Excel (.xlsx) 4-Sheet, Cetak PDF SK Pembagian Tugas Mengajar ber-QR, Validasi Beban JTM (24–40 JP), Impor Jadwal CSV/Excel (termasuk aSc Timetables), serta Deteksi Guru Izin otomatis ke Guru Pengganti + WA."
        ),
        AppReleaseEntry(
            versionName = "2.4.0",
            buildNumber = 20,
            date = "2026-12-24",
            summary = "Menu Khusus Waka Akademik: Pengaturan waktu/jam pelajaran & bel sekolah (istirahat 1/2, upacara, menit Jumat), penyusunan jadwal pelajaran anti-bentrok 3-arah (guru, kelas, ruang) dengan saran jam kosong otomatis, sinkronisasi langsung ke jadwal mengajar guru sesuai nama & rekap JTM/minggu, kirim jadwal WA per guru, dan cetak PDF jadwal induk ber-QR verifikasi."
        ),
        AppReleaseEntry(
            versionName = "2.3.0",
            buildNumber = 19,
            date = "2026-12-24",
            summary = "Suite Profesional Lembaga: Pencarian Global (Command Search), Widget Layar Utama Android (presensi hari ini, pengumuman & pintasan Scan QR), Modul E-Poin BK (prestasi/pelanggaran + Surat Panggilan Ortu PDF), E-Disposisi Surat Berjenjang & Generator Nomor Surat Otomatis, Otomasi Guru Pengganti & Rekap JTM, Dasbor Kesiapan Akreditasi 8 SNP + PDF, Backup Terenkripsi AES-256-GCM + Pengingat Jadwal Lokal, Ekspor Kartu Laporan Visual PNG (1080×1350), dan tata letak adaptif layar lebar/tablet."
        ),
        AppReleaseEntry(
            versionName = "2.2.0",
            buildNumber = 18,
            date = "2026-12-24",
            summary = "Mode Kiosk Gerbang Sekolah + Sapaan Suara TTS Bahasa Indonesia, deteksi keterlambatan otomatis (jam masuk sekolah) & kunci PIN keluar; Izin/Sakit Online dari Portal Orang Tua + antrean konfirmasi Guru; Matriks Absensi 1–31 siap cetak (Excel .xlsx & PDF) + WA semua siswa belum hadir; Papan Pengumuman Sekolah & Peta Analitik Pimpinan; Ekspor Kartu Ringkasan Web (.json) & Verifikasi Dokumen QR Publik (cek.html)."
        ),
        AppReleaseEntry(
            versionName = "2.1.0",
            buildNumber = 17,
            date = "2026-12-24",
            summary = "Absensi Siswa Wajah & QR Code (Nama + NIS) via CameraX & ML Kit, Gerbang Verifikasi Wajah di Portal Siswa, Lapor Kehadiran WA Orang Tua 1-Klik, QR Code Verifikasi PDF (Berita Acara & Laporan Ortu), Kode Pemulihan Darurat Admin, Sinkron Ringkasan Siswa ke Cloud Lembaga, Auto-Layar Portal saat dibuka, serta pembaruan Katalog Lengkap 26+ Menu di Portal Web GitHub Pages."
        ),
        AppReleaseEntry(
            versionName = "2.0.0",
            buildNumber = 16,
            date = "2026-12-23",
            summary = "Rilis Besar SIM Sekolah (GTK & TAS): Nama aplikasi dinamis mengikuti identitas sekolah (SIM [Nama Sekolah]), footer baru Developed by Ilyas Auliya Alqarany @tahun berjalan, Pusat Akses 5 Portal (Admin, Kepala Sekolah, TAS/TU, Guru, Siswa/Orang Tua) dengan PIN Pad SHA-256 & login Siswa/Ortu pakai NIS/NISN + Tanggal Lahir, Dasbor Eksekutif Kepsek, Audit Log, serta Tutup Tahun Pelajaran ber-Kode Verifikasi + PDF Berita Acara."
        ),
        AppReleaseEntry(
            versionName = "1.12.0",
            buildNumber = 15,
            date = "2026-12-23",
            summary = "Paket Lanjutan Analisis & Remedial: Sinkron 1-klik Nilai Akhir Terbaik (MAX) pasca remedial ke Buku Nilai Pro, Analisis Pengecoh (Distractor) per opsi A–E dengan peringatan opsi 0%, Grafik Batang Sebaran Nilai Kelas, Impor Langsung file Excel (.xlsx) / CSV analisis luar ke Program Remedial & Pengayaan, serta Kirim Laporan Remedial/Pengayaan 1-klik via WhatsApp Orang Tua."
        ),
        AppReleaseEntry(
            versionName = "1.11.0",
            buildNumber = 14,
            date = "2026-12-23",
            summary = "Analisis Butir Soal, Program Remedial & Pengayaan (Standar Kemendikdasmen Kurikulum Merdeka): Indeks Kesukaran (P), Daya Pembeda (D 27% atas/bawah), Remedial MAX(Awal, Remedial), Pengayaan (>= Batas), Ekspor Excel (.xlsx) 4-Sheet (1_IDENTITAS, 2_ANALISIS_SOAL, 3_PROGRAM_REMEDIAL, 4_PROGRAM_PENGAYAAN) untuk LJK & CBT (PG/PGK/B-R/B-S/Isian/Uraian), plus Scan Kunci AI dari foto, Batch Scan 1 Kelas, Tarik Kunci CBT ke LJK, dan PDF Mini Hasil Koreksi Individual Siswa."
        ),
        AppReleaseEntry(
            versionName = "1.10.0",
            buildNumber = 13,
            date = "2026-12-23",
            summary = "Koreksi LJK Pintar (Scan Foto AI & Manual): Preset standar ASAS/SAS (30 PG A–D, 5 PG Kompleks 1–4, 5 Matriks B/R–S/TR, Uraian), deteksi template otomatis dari foto LJK kosong via Gemini Vision, cetak PDF LJK kosong A4, pencocokan nama otomatis ke Daftar Siswa per kelas, analisis butir soal, dan sinkron 1-klik ke Daftar Nilai sesuai ujian (STS/SAS/TP/Formatif)."
        ),
        AppReleaseEntry(
            versionName = "1.9.0",
            buildNumber = 12,
            date = "2026-12-23",
            summary = "Pusat Operasi Sekolah & Kolaborasi Cloud: Buku Induk Siswa & Arsip PPDB/Mutasi PDF, Keuangan Sekolah & Kas BOS/Komite (BKU & Kuitansi Terbilang PDF), Presensi Harian GTK/TU, Cetak Batch Kartu Pegawai & Kartu Pelajar QR Code PDF (2×4 A4), serta Ruang Kolaborasi Multi-Akun Berbasis Peran di Cloud (Disposisi & Kode Sekolah)."
        ),
        AppReleaseEntry(
            versionName = "1.8.0",
            buildNumber = 11,
            date = "2026-12-23",
            summary = "Universal Satuan Pendidikan (Guru, Wali Kelas & TU): Impor data Guru, Wali Kelas & Tendik dari Excel (.xlsx) & CSV lengkap dengan Template Excel (.xlsx 2 sheet) & CSV, Mode Kerja Universal (Guru/Wali ↔ TU/Admin), Buku Agenda Surat Masuk/Keluar PDF, Inventaris Sarpras PDF, dan 1-klik terapkan profil GTK/Kepsek ke aplikasi."
        ),
        AppReleaseEntry(
            versionName = "1.7.0",
            buildNumber = 10,
            date = "2026-12-23",
            summary = "Paket Lengkap Produktivitas Guru: Laporan Orang Tua 1-Klik via WhatsApp & PDF mini, Dasbor Wali Kelas (Leger & Early Warning), Kalender Akademik & Minggu Efektif Otomatis (JP), Surat Menyurat Sekolah Otomatis (4 template PDF kop resmi), Alat Mengajar Interaktif (Spin Wheel, Bagi Kelompok, Timer Kelas), serta Impor CSV Nilai Harian & Arsip Semester."
        ),
        AppReleaseEntry(
            versionName = "1.6.2",
            buildNumber = 9,
            date = "2026-12-23",
            summary = "Tab baru Nilai Harian / Formatif Berkelanjutan (Kuis, Tugas, Observasi, Diskusi, UH, Praktik Cepat) dengan input cepat per kelas, sinkron otomatis rata-rata ke kolom Formatif Buku Nilai Pro, cetak PDF, dan sheet Excel khusus (.xlsx)."
        ),
        AppReleaseEntry(
            versionName = "1.6.1",
            buildNumber = 8,
            date = "2026-12-23",
            summary = "Pembaruan identitas resmi aplikasi menjadi SakuGuru dengan judul beranda dinamis mengikuti nama guru pada Profil Guru (mis. SakuGuru Pak Ilyas) serta sinkronisasi nama di ikon, PDF, Excel, dan Portal Ujian CBT."
        ),
        AppReleaseEntry(
            versionName = "1.6.0",
            buildNumber = 7,
            date = "2026-12-23",
            summary = "Buku Nilai Multi-Kolom (TP/STS/SAS/Remedial) & bobot kustom, Studio Katrol Nilai Transparan 5 metode + histogram + Berita Acara PDF, Administrasi Harian Guru (Jurnal + Foto, Anekdot/BK, Tugas/PR, Piket), dan Studio Ujian Online CBT modern (Token, Anti-Curang, Portal Web ujian.html, Analisis Butir, Koreksi Esai AI & Kirim Nilai 1-Klik)."
        ),
        AppReleaseEntry(
            versionName = "1.5.0",
            buildNumber = 6,
            date = "2026-12-23",
            summary = "Impor daftar siswa CSV/Excel (.xlsx) sekali pakai, draf deskripsi e-Rapor & catatan wali kelas AI, Bank Soal/Kisi-Kisi/Kartu Soal (+ CSV Quizizz), Jadwal Mengajar & Presensi Harian Excel, Slide Presentasi 16:9 PDF, Bundel Supervisi PDF, dan Studio Aktivitas KKA (Kepmendikdasmen 127/P/2025)."
        ),
        AppReleaseEntry(
            versionName = "1.4.0",
            buildNumber = 5,
            date = "2026-12-22",
            summary = "Bank CP offline BSKAP 046/2025 (Fase Fondasi–F & KKA), Jurnal 7 Kebiasaan Anak Indonesia Hebat, Rekap Nilai & KKTP ekspor Excel (.xlsx), sinkronisasi cloud multi-perangkat, dan berbagi perangkat MGMP/KKG."
        ),
        AppReleaseEntry(
            versionName = "1.3.0",
            buildNumber = 4,
            date = "2026-12-22",
            summary = "Beranda lebih fokus + onboarding 3 langkah, logo sekolah & tanda tangan digital PDF, 3 template kop surat, ekspor Word (.docx), duplikasi dokumen, cek update online, dan auto-info versi di WA Admin."
        ),
        AppReleaseEntry(
            versionName = "1.2.0",
            buildNumber = 3,
            date = "2026-12-22",
            summary = "Mode Multi-Sekolah dinamis, editor identitas & logo sekolah, serta notifikasi update dengan seri versi."
        ),
        AppReleaseEntry(
            versionName = "1.1.0",
            buildNumber = 2,
            date = "2026-12-22",
            summary = "Linear Magic Border, WA Admin 08315882350 bisa dipindah, foto profil guru, footer dinamis, dan instalasi multi-device."
        ),
        AppReleaseEntry(
            versionName = "1.0.0",
            buildNumber = 1,
            date = "2026-12-22",
            summary = "Rilis awal AjarMerdeka Studio dengan generator RPP+, LKPD Pro+, ekspor PDF A4, dan kalender agenda."
        )
    )

    fun currentSeriesLabel(
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE
    ): String = "v$versionName • Build $versionCode"

    fun latestNotes(): String = releaseHistory.firstOrNull()?.summary
        ?: "Pembaruan performa dan fitur terbaru SIM Sekolah."

    fun getSavedRemoteUrl(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_REMOTE_URL, "") ?: ""

    fun saveRemoteUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REMOTE_URL, url.trim())
            .apply()
    }

    private const val MAX_REMOTE_JSON_BYTES = 64 * 1024

    /**
     * Checks a remote HTTPS version.json endpoint published alongside the PWA/APK release.
     * Enforces HTTPS, blocks local/private hosts, disables redirects, and caps payload size.
     */
    suspend fun checkRemoteUpdate(
        rawUrl: String,
        currentVersionName: String = BuildConfig.VERSION_NAME,
        currentBuild: Int = BuildConfig.VERSION_CODE
    ): Result<RemoteUpdateResult> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = rawUrl.trim()
            require(clean.startsWith("https://", ignoreCase = true)) {
                "Demi keamanan, tautan version.json wajib diawali https://"
            }
            val parsed = URL(clean)
            val host = parsed.host.orEmpty().lowercase()
            require(host.isNotBlank() && !isDisallowedHost(host)) {
                "Alamat server pembaruan tidak diizinkan."
            }
            val targetUrl = URL(
                if (clean.contains("?")) "$clean&t=${System.currentTimeMillis()}"
                else "$clean?t=${System.currentTimeMillis()}"
            )
            val conn = (targetUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                useCaches = false
                instanceFollowRedirects = false
                requestMethod = "GET"
            }
            try {
                val code = conn.responseCode
                check(code in 200..299) { "Server mengembalikan kode HTTP $code (tautan langsung diperlukan)." }
                val rawBytes = conn.inputStream.use { input ->
                    val buffer = ByteArray(4096)
                    val out = java.io.ByteArrayOutputStream()
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        check(total <= MAX_REMOTE_JSON_BYTES) { "Ukuran berkas version.json melebihi batas aman 64 KB." }
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                }
                val json = JSONObject(String(rawBytes, Charsets.UTF_8))
                val remoteVer = json.optString("version", currentVersionName).ifBlank { currentVersionName }
                val remoteBuild = json.optInt("build", currentBuild)
                val notes = json.optString("notes", "Pembaruan aplikasi tersedia.").take(400)
                val newer = remoteBuild > currentBuild || isVersionNewer(remoteVer, currentVersionName)
                RemoteUpdateResult(
                    hasUpdate = newer,
                    remoteVersion = remoteVer.take(32),
                    remoteBuild = remoteBuild.coerceAtLeast(0),
                    notes = notes
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    internal fun isDisallowedHost(host: String): Boolean {
        val h = host.trim('[', ']').lowercase()
        if (h == "localhost" || h.endsWith(".localhost") || h.endsWith(".local")) return true
        if (h == "::1" || h == "0.0.0.0") return true
        val ipv4 = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").matchEntire(h)
        if (ipv4 != null) {
            val o1 = ipv4.groupValues[1].toIntOrNull() ?: return true
            val o2 = ipv4.groupValues[2].toIntOrNull() ?: return true
            if (o1 == 127 || o1 == 10 || o1 == 0) return true
            if (o1 == 169 && o2 == 254) return true
            if (o1 == 172 && o2 in 16..31) return true
            if (o1 == 192 && o2 == 168) return true
        }
        return false
    }

    internal fun isVersionNewer(remote: String, current: String): Boolean {
        val a = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val b = current.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av > bv
        }
        return false
    }

    fun consumeUpdateToastMessage(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSeen = prefs.getInt(KEY_LAST_SEEN_CODE, -1)
        val current = BuildConfig.VERSION_CODE
        if (lastSeen < current) {
            prefs.edit().putInt(KEY_LAST_SEEN_CODE, current).apply()
            return if (lastSeen == -1) {
                "Selamat datang di AjarMerdeka ${currentSeriesLabel()}."
            } else {
                "Aplikasi diperbarui ke ${currentSeriesLabel()}: ${latestNotes()}"
            }
        }
        return null
    }
}

@Composable
fun AppVersionInfoDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var remoteUrl by remember { mutableStateOf(AppVersionTracker.getSavedRemoteUrl(context)) }
    var checking by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.NewReleases,
                contentDescription = "Informasi Versi Aplikasi",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Seri Versi ${AppVersionTracker.currentSeriesLabel()}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Cek Pembaruan Online (opsional — tempel URL version.json situs sekolah/GitHub Pages Anda):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = remoteUrl,
                    onValueChange = { remoteUrl = it },
                    label = { Text("URL version.json") },
                    placeholder = { Text("https://.../version.json") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("remote_version_url_input")
                )
                Button(
                    onClick = {
                        if (remoteUrl.isBlank()) {
                            statusText = "Isi URL version.json terlebih dahulu."
                            return@Button
                        }
                        AppVersionTracker.saveRemoteUrl(context, remoteUrl)
                        checking = true
                        statusText = null
                        scope.launch {
                            AppVersionTracker.checkRemoteUpdate(remoteUrl)
                                .onSuccess { res ->
                                    statusText = if (res.hasUpdate) {
                                        "Update tersedia: v${res.remoteVersion} (Build ${res.remoteBuild}) — ${res.notes}"
                                    } else {
                                        "Anda sudah menggunakan versi terbaru (${AppVersionTracker.currentSeriesLabel()})."
                                    }
                                }
                                .onFailure { err ->
                                    statusText = "Gagal cek update: ${err.localizedMessage ?: "jaringan tidak tersedia"}"
                                }
                            checking = false
                        }
                    },
                    enabled = !checking,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_remote_update_button")
                ) {
                    if (checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (checking) "Memeriksa..." else "Cek Update Online")
                }

                if (statusText != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                HorizontalDivider()

                AppVersionTracker.releaseHistory.forEach { entry ->
                    val isCurrent = entry.buildNumber == BuildConfig.VERSION_CODE
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "v${entry.versionName} • Build ${entry.buildNumber}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isCurrent) "Terbaru" else entry.date,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_version_dialog_button")
            ) {
                Text("Tutup")
            }
        }
    )
}
