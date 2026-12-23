package com.example.data.model

import java.util.Locale

data class HolidayPeriod(
    val id: String,
    val label: String,
    val weeks: Int = 1
)

data class EffectiveWeeksSnapshot(
    val semesterLabel: String = "Semester Ganjil 2026/2027",
    val totalCalendarWeeks: Int = 24,
    val jpPerWeek: Int = 4,
    val holidays: List<HolidayPeriod> = listOf(
        HolidayPeriod("h1", "MPLS / Awal Tahun Ajaran", 1),
        HolidayPeriod("h2", "Sumatif Tengah Semester (STS)", 1),
        HolidayPeriod("h3", "Sumatif Akhir Semester (SAS)", 2),
        HolidayPeriod("h4", "Pengolahan Rapor & Libur Semester", 2)
    )
) {
    val nonEffectiveWeeks: Int get() = holidays.sumOf { it.weeks.coerceAtLeast(0) }
    val effectiveWeeks: Int get() = (totalCalendarWeeks - nonEffectiveWeeks).coerceAtLeast(0)
    val effectiveJp: Int get() = effectiveWeeks * jpPerWeek.coerceAtLeast(1)

    fun buildMarkdown(profile: TeacherProfile): String = buildString {
        appendLine("# RINCIAN PEKAN & JAM PELAJARAN EFEKTIF")
        appendLine("Lampiran Perencanaan Prota & Prosem — ${profile.schoolName}")
        appendLine()
        appendLine("- **Periode**: $semesterLabel")
        appendLine("- **Guru / Mapel**: ${profile.teacherName} (${profile.defaultSubject})")
        appendLine("- **Jumlah Pekan Kalender**: $totalCalendarWeeks pekan")
        appendLine("- **Jumlah Pekan Tidak Efektif**: $nonEffectiveWeeks pekan")
        appendLine("- **Jumlah Pekan Efektif**: **$effectiveWeeks pekan**")
        appendLine("- **Alokasi per Pekan**: $jpPerWeek JP → **Total JP Efektif: $effectiveJp JP**")
        appendLine()
        appendLine("## Rincian Pekan Tidak Efektif")
        if (holidays.isEmpty()) {
            appendLine("- Tidak ada catatan libur / kegiatan non-efektif.")
        } else {
            holidays.forEachIndexed { idx, h ->
                appendLine("${idx + 1}. **${h.label}** — ${h.weeks} pekan")
            }
        }
    }
}

enum class OfficialLetterType(val label: String, val shortLabel: String, val codePrefix: String) {
    PANGGILAN_ORTU("Surat Panggilan Orang Tua", "Panggilan Ortu", "421.3"),
    IZIN_KEGIATAN("Surat Izin Kegiatan / Studi Lapangan", "Izin Kegiatan", "421.5"),
    KETERANGAN_AKTIF("Surat Keterangan Siswa Aktif", "Ket. Aktif", "421.2"),
    SK_PANITIA("SK Pembina Ekskul / Panitia", "SK Tugas", "800")
}

object OfficialLetterBuilder {
    fun buildMarkdown(
        type: OfficialLetterType,
        letterNumber: String,
        dateLabel: String,
        studentOrRecipient: String,
        nisnOrId: String,
        className: String,
        activityOrReason: String,
        eventDate: String,
        eventPlace: String,
        profile: TeacherProfile
    ): String = buildString {
        val number = letterNumber.ifBlank { "${type.codePrefix}/042/${profile.schoolNpsn.ifBlank { "SEK" }}/2026" }
        appendLine("# ${type.label.uppercase(Locale.ROOT)}")
        appendLine("**Nomor**: $number")
        appendLine("**Tanggal**: $dateLabel")
        appendLine()
        when (type) {
            OfficialLetterType.PANGGILAN_ORTU -> {
                appendLine("Kepada Yth. **Orang Tua / Wali Peserta Didik**")
                appendLine("dari **${studentOrRecipient.ifBlank { "[Nama Siswa]" }}** (${className.ifBlank { "-" }})")
                appendLine("di Tempat")
                appendLine()
                appendLine("Dengan hormat,")
                appendLine("Sehubungan dengan perkembangan akademik dan pembinaan karakter peserta didik tersebut di **${profile.schoolName}**, kami mengundang Bapak/Ibu untuk hadir pada:")
                appendLine("- **Hari / Tanggal**: ${eventDate.ifBlank { "[Tanggal Pertemuan]" }}")
                appendLine("- **Tempat**: ${eventPlace.ifBlank { "Ruang BK / Guru ${profile.schoolName}" }}")
                appendLine("- **Keperluan**: ${activityOrReason.ifBlank { "Koordinasi dan tindak lanjut pembinaan belajar siswa" }}")
                appendLine()
                appendLine("Atas perhatian dan kehadiran Bapak/Ibu tepat waktu, kami ucapkan terima kasih.")
            }
            OfficialLetterType.IZIN_KEGIATAN -> {
                appendLine("Kepada Yth. **Orang Tua / Wali Peserta Didik**")
                appendLine("Kelas: **${className.ifBlank { "-" }}**")
                appendLine()
                appendLine("Dengan hormat, dalam rangka mendukung pembelajaran mendalam dan penguatan karakter peserta didik, **${profile.schoolName}** akan menyelenggarakan kegiatan:")
                appendLine("- **Nama Kegiatan**: ${activityOrReason.ifBlank { "Kegiatan Pembelajaran Luar Kelas / Studi Lapangan" }}")
                appendLine("- **Hari / Tanggal**: ${eventDate.ifBlank { "[Tanggal Kegiatan]" }}")
                appendLine("- **Lokasi**: ${eventPlace.ifBlank { "[Lokasi Kegiatan]" }}")
                appendLine()
                appendLine("Mohon kesediaan Bapak/Ibu memberikan izin kepada **${studentOrRecipient.ifBlank { "[Nama Siswa]" }}** untuk mengikuti kegiatan dimaksud.")
                appendLine()
                appendLine("*(Bagian Persetujuan Orang Tua: [ ] Mengizinkan   [ ] Tidak Mengizinkan — Tanda Tangan: ____________)*")
            }
            OfficialLetterType.KETERANGAN_AKTIF -> {
                appendLine("Yang bertanda tangan di bawah ini, Kepala **${profile.schoolName}** (NPSN: ${profile.schoolNpsn.ifBlank { "-" }}), menerangkan dengan sesungguhnya bahwa:")
                appendLine("- **Nama Lengkap**: **${studentOrRecipient.ifBlank { "[Nama Siswa]" }}**")
                appendLine("- **NISN**: ${nisnOrId.ifBlank { "-" }}")
                appendLine("- **Kelas**: ${className.ifBlank { "-" }}")
                appendLine("- **Tahun Ajaran**: ${profile.academicYear}")
                appendLine()
                appendLine("adalah benar peserta didik aktif terdaftar pada **${profile.schoolName}**. Surat keterangan ini diterbitkan untuk keperluan: **${activityOrReason.ifBlank { "Administrasi Pendidikan" }}**.")
            }
            OfficialLetterType.SK_PANITIA -> {
                appendLine("KEPALA **${profile.schoolName.uppercase(Locale.ROOT)}** MENETAPKAN:")
                appendLine()
                appendLine("- **Menimbang**: Perlunya kelancaran pelaksanaan tugas ${activityOrReason.ifBlank { "pembinaan kegiatan sekolah" }}.")
                appendLine("- **Menugaskan kepada**: **${studentOrRecipient.ifBlank { profile.teacherName }}** (NIP/ID: ${nisnOrId.ifBlank { profile.nip.ifBlank { "-" } }})")
                appendLine("- **Unit / Tugas**: ${className.ifBlank { "Koordinator / Pembina" }}")
                appendLine("- **Masa Tugas / Pelaksanaan**: ${eventDate.ifBlank { profile.academicYear }} di ${eventPlace.ifBlank { profile.schoolName }}")
                appendLine()
                appendLine("Surat Keputusan ini berlaku sejak tanggal ditetapkan dan agar dilaksanakan dengan penuh tanggung jawab.")
            }
        }
        appendLine()
        appendLine("Mengetahui, Kepala Sekolah: **${profile.principalName.ifBlank { "Kepala Sekolah" }}** (NIP. ${profile.principalNip.ifBlank { "-" }})")
        appendLine("Guru / Pengirim: **${profile.teacherName}** (NIP. ${profile.nip.ifBlank { "-" }})")
    }
}

object ParentProgressBuilder {
    fun buildSummaryText(
        profile: TeacherProfile,
        studentName: String,
        className: String,
        subject: String,
        gradeEntry: GradebookEntry?,
        weights: GradebookWeights,
        kktpThreshold: Double,
        attendanceSummary: AttendanceMonthlySummary?,
        habitsAvgPct: Int?,
        latestAnecdote: String
    ): String = buildString {
        appendLine("Yth. Orang Tua/Wali dari *$studentName* ($className)")
        appendLine("Assalamu'alaikum / Salam sejahtera, berikut ringkasan perkembangan belajar dari *${profile.schoolName}*:")
        appendLine()
        if (gradeEntry != null) {
            val fin = gradeEntry.finalScore(weights)
            val status = if (fin >= kktpThreshold) "Tuntas (${gradeEntry.kktpLevel(kktpThreshold, weights).label})" else "Perlu Pendampingan"
            appendLine("📚 *Nilai $subject*: *${GradebookReportBuilder.formatNum(fin)}* — $status")
            appendLine("   (Form: ${GradebookReportBuilder.formatNum(gradeEntry.formativeScore)}, STS: ${GradebookReportBuilder.formatNum(gradeEntry.stsScore)}, SAS: ${GradebookReportBuilder.formatNum(gradeEntry.sasScore)}, Proy: ${GradebookReportBuilder.formatNum(gradeEntry.projectScore)})")
        } else {
            appendLine("📚 *Nilai $subject*: Belum tercatat")
        }
        if (attendanceSummary != null) {
            val total = (attendanceSummary.hadir + attendanceSummary.izin + attendanceSummary.sakit + attendanceSummary.alpa).coerceAtLeast(1)
            val pct = (attendanceSummary.hadir * 100) / total
            appendLine("🗓️ *Presensi*: Hadir ${attendanceSummary.hadir} ($pct%) | I:${attendanceSummary.izin} S:${attendanceSummary.sakit} A:${attendanceSummary.alpa}")
        }
        if (habitsAvgPct != null) {
            appendLine("🌟 *7 Kebiasaan Anak Indonesia Hebat*: Rata-rata $habitsAvgPct%")
        }
        if (latestAnecdote.isNotBlank()) {
            appendLine("📝 *Catatan Guru*: $latestAnecdote")
        }
        appendLine()
        appendLine("Terima kasih atas kerja sama mendampingi belajar di rumah.")
        appendLine("Salam hangat, *${profile.teacherName}* — ${profile.brandedAppName()}")
    }
}
