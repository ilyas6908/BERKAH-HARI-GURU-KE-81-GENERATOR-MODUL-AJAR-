package com.example.data.model

import com.example.data.agenda.CalendarDateUtils
import java.text.NumberFormat
import java.util.Locale

enum class StudentMasterStatus(val label: String) {
    AKTIF("Aktif"),
    BARU_PPDB("PPDB Baru"),
    PINDAH("Pindah / Mutasi"),
    LULUS("Lulus")
}

data class StudentMasterRecord(
    val id: String,
    val name: String,
    val nis: String = "",
    val nisn: String = "",
    val gender: String = "L",
    val className: String = "Kelas 7A",
    val entryYear: String = "2026",
    val originSchool: String = "",
    val parentName: String = "",
    val address: String = "",
    val status: StudentMasterStatus = StudentMasterStatus.AKTIF,
    val mutationNote: String = "",
    val birthDateIso: String = "",
    val parentPhone: String = "",
    val faceTemplateJson: String = "",
    val faceEnrolledAtMillis: Long = 0L,
    val faceConsentAccepted: Boolean = false
)

enum class FinanceType(val label: String) {
    PEMASUKAN("Pemasukan"),
    PENGELUARAN("Pengeluaran")
}

enum class FinanceCategory(val label: String) {
    BOS("Dana BOS"),
    KOMITE("Komite / Sumbangan"),
    HONOR_TENDIK("Honor / Tunjangan GTK"),
    OPERASIONAL("Operasional / ATK"),
    SARPRAS("Sarpras / Pemeliharaan"),
    KEGIATAN("Kegiatan Siswa"),
    LAINNYA("Lainnya")
}

data class FinanceEntry(
    val id: String,
    val type: FinanceType = FinanceType.PEMASUKAN,
    val category: FinanceCategory = FinanceCategory.BOS,
    val dateIso: String = CalendarDateUtils.todayIso(),
    val receiptNo: String = "",
    val description: String,
    val partyName: String = "",
    val amount: Long = 0L
)

enum class StaffAttendanceStatus(val code: String, val label: String) {
    HADIR("H", "Hadir"),
    DINAS_LUAR("DL", "Dinas Luar"),
    IZIN("I", "Izin"),
    SAKIT("S", "Sakit"),
    ALPA("A", "Alpa")
}

data class StaffAttendanceRecord(
    val id: String,
    val dateIso: String = CalendarDateUtils.todayIso(),
    val staffId: String,
    val staffName: String,
    val roleLabel: String = "",
    val checkInTime: String = "07:00",
    val status: StaffAttendanceStatus = StaffAttendanceStatus.HADIR,
    val note: String = ""
)

data class SchoolOpsSnapshot(
    val masterStudents: List<StudentMasterRecord> = emptyList(),
    val financeEntries: List<FinanceEntry> = emptyList(),
    val staffAttendance: List<StaffAttendanceRecord> = emptyList(),
    val linkedSchoolCode: String = "",
    val linkedSchoolRole: String = "TU / Admin"
)

object RupiahFormatter {
    private val idLocale = Locale.forLanguageTag("id-ID")
    fun format(amount: Long): String {
        val nf = NumberFormat.getNumberInstance(idLocale)
        return "Rp ${nf.format(amount)}"
    }

    private val units = arrayOf(
        "", "Satu", "Dua", "Tiga", "Empat", "Lima",
        "Enam", "Tujuh", "Delapan", "Sembilan", "Sepuluh", "Sebelas"
    )

    fun terbilang(n: Long): String {
        if (n < 0) return "Minus " + terbilang(-n)
        if (n == 0L) return "Nol"
        return when {
            n < 12 -> units[n.toInt()]
            n < 20 -> "${units[(n - 10).toInt()]} Belas"
            n < 100 -> "${units[(n / 10).toInt()]} Puluh ${terbilang(n % 10)}".trim()
            n < 200 -> "Seratus ${terbilang(n - 100)}".trim()
            n < 1000 -> "${units[(n / 100).toInt()]} Ratus ${terbilang(n % 100)}".trim()
            n < 2000 -> "Seribu ${terbilang(n - 1000)}".trim()
            n < 1_000_000 -> "${terbilang(n / 1000)} Ribu ${terbilang(n % 1000)}".trim()
            n < 1_000_000_000 -> "${terbilang(n / 1_000_000)} Juta ${terbilang(n % 1_000_000)}".trim()
            else -> "${terbilang(n / 1_000_000_000)} Miliar ${terbilang(n % 1_000_000_000)}".trim()
        }.replace(Regex("\\s+"), " ").replace(" Nol", "")
    }
}

object SchoolOpsReportBuilder {
    fun buildMasterStudentsMarkdown(profile: TeacherProfile, list: List<StudentMasterRecord>): String = buildString {
        appendLine("# BUKU INDUK SISWA & REKAP ROMBEL (PPDB / MUTASI)")
        appendLine("Satuan Pendidikan: ${profile.schoolName} (NPSN: ${profile.schoolNpsn.ifBlank { "-" }})")
        appendLine()
        appendLine("- **Total Data**: ${list.size} • **Aktif**: ${list.count { it.status == StudentMasterStatus.AKTIF }} • **PPDB Baru**: ${list.count { it.status == StudentMasterStatus.BARU_PPDB }} • **Mutasi/Pindah**: ${list.count { it.status == StudentMasterStatus.PINDAH }} • **Lulus**: ${list.count { it.status == StudentMasterStatus.LULUS }}")
        appendLine()
        appendLine("## Rekap per Rombel")
        list.filter { it.status == StudentMasterStatus.AKTIF || it.status == StudentMasterStatus.BARU_PPDB }
            .groupBy { it.className.ifBlank { "-" } }
            .toSortedMap()
            .forEach { (cls, rows) ->
                val l = rows.count { it.gender.startsWith("L", ignoreCase = true) }
                val p = rows.count { it.gender.startsWith("P", ignoreCase = true) }
                appendLine("- **$cls**: ${rows.size} siswa (L: $l, P: $p)")
            }
        appendLine()
        appendLine("## Daftar Buku Induk")
        list.forEachIndexed { idx, s ->
            appendLine("${idx + 1}. **${s.name}** (${s.className}) — NIS: ${s.nis.ifBlank { "-" }} | NISN: ${s.nisn.ifBlank { "-" }} | Status: **${s.status.label}** | Ortu: ${s.parentName.ifBlank { "-" }}")
        }
    }

    fun buildMutationLetterMarkdown(profile: TeacherProfile, s: StudentMasterRecord): String = buildString {
        appendLine("# SURAT KETERANGAN PINDAH / MUTASI SISWA")
        appendLine("**Satuan Pendidikan**: ${profile.schoolName} (NPSN: ${profile.schoolNpsn.ifBlank { "-" }})")
        appendLine("**Tanggal**: ${CalendarDateUtils.formatDisplayDate(CalendarDateUtils.todayIso())}")
        appendLine()
        appendLine("Yang bertanda tangan di bawah ini, Kepala **${profile.schoolName}**, menerangkan bahwa peserta didik berikut:")
        appendLine("- **Nama Lengkap**: **${s.name}**")
        appendLine("- **NIS / NISN**: ${s.nis.ifBlank { "-" }} / ${s.nisn.ifBlank { "-" }}")
        appendLine("- **Kelas / Rombel**: ${s.className}")
        appendLine("- **Nama Orang Tua / Wali**: ${s.parentName.ifBlank { "-" }}")
        appendLine("- **Alamat**: ${s.address.ifBlank { "-" }}")
        appendLine()
        appendLine("Telah mengajukan **${s.status.label}** dengan catatan: ${s.mutationNote.ifBlank { "Mengikuti kepindahan domisili orang tua / melanjutkan pendidikan." }}")
        appendLine()
        appendLine("Kepala Sekolah: **${profile.principalName.ifBlank { "Kepala Sekolah" }}** (NIP. ${profile.principalNip.ifBlank { "-" }})")
    }

    fun buildBkuMarkdown(profile: TeacherProfile, entries: List<FinanceEntry>): String = buildString {
        val totalIn = entries.filter { it.type == FinanceType.PEMASUKAN }.sumOf { it.amount }
        val totalOut = entries.filter { it.type == FinanceType.PENGELUARAN }.sumOf { it.amount }
        val saldo = totalIn - totalOut
        appendLine("# BUKU KAS UMUM (BKU) SEKOLAH")
        appendLine("Satuan Pendidikan: ${profile.schoolName}")
        appendLine()
        appendLine("- **Total Pemasukan**: ${RupiahFormatter.format(totalIn)}")
        appendLine("- **Total Pengeluaran**: ${RupiahFormatter.format(totalOut)}")
        appendLine("- **Saldo Akhir**: **${RupiahFormatter.format(saldo)}**")
        appendLine()
        appendLine("## Rincian Transaksi")
        if (entries.isEmpty()) {
            appendLine("- Belum ada transaksi kas.")
        } else {
            entries.sortedByDescending { it.dateIso }.forEachIndexed { idx, f ->
                val sign = if (f.type == FinanceType.PEMASUKAN) "+" else "-"
                appendLine("${idx + 1}. **${CalendarDateUtils.formatDisplayDate(f.dateIso)}** [${f.category.label}] ${f.description} — **$sign${RupiahFormatter.format(f.amount)}** (Bukti: ${f.receiptNo.ifBlank { "-" }} | ${f.partyName.ifBlank { "-" }})")
            }
        }
    }

    fun buildReceiptMarkdown(profile: TeacherProfile, f: FinanceEntry): String = buildString {
        val no = f.receiptNo.ifBlank { "KWT/${System.currentTimeMillis() % 10000}/2026" }
        appendLine("# KUITANSI ${f.type.label.uppercase(Locale.ROOT)}")
        appendLine("**Nomor**: $no")
        appendLine("**Tanggal**: ${CalendarDateUtils.formatDisplayDate(f.dateIso)}")
        appendLine()
        appendLine("- **Telah ${if (f.type == FinanceType.PEMASUKAN) "terima dari" else "bayarkan kepada"}**: **${f.partyName.ifBlank { "-" }}**")
        appendLine("- **Uang sejumlah**: **${RupiahFormatter.terbilang(f.amount)} Rupiah**")
        appendLine("- **Nominal**: **${RupiahFormatter.format(f.amount)}**")
        appendLine("- **Untuk keperluan**: ${f.description} (${f.category.label})")
        appendLine()
        appendLine("Mengetahui, Kepala Sekolah: **${profile.principalName.ifBlank { "-" }}**")
        appendLine("Bendahara / TU: **${profile.teacherName}**")
    }

    fun buildStaffAttendanceMarkdown(profile: TeacherProfile, logs: List<StaffAttendanceRecord>): String = buildString {
        appendLine("# REKAP PRESENSI & KEHADIRAN PEGAWAI (GTK & TU)")
        appendLine("Satuan Pendidikan: ${profile.schoolName}")
        appendLine()
        appendLine("- **Total Catatan**: ${logs.size}")
        appendLine()
        logs.groupBy { it.staffName }.forEach { (name, items) ->
            val h = items.count { it.status == StaffAttendanceStatus.HADIR }
            val dl = items.count { it.status == StaffAttendanceStatus.DINAS_LUAR }
            val i = items.count { it.status == StaffAttendanceStatus.IZIN }
            val s = items.count { it.status == StaffAttendanceStatus.SAKIT }
            val a = items.count { it.status == StaffAttendanceStatus.ALPA }
            appendLine("- **$name** (${items.firstOrNull()?.roleLabel ?: "GTK"}) — H:$h • DL:$dl • I:$i • S:$s • A:$a")
        }
    }
}
