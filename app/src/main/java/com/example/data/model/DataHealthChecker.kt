package com.example.data.model

import java.util.Locale

enum class DataHealthSeverity(val label: String) {
    CRITICAL("Kritis"),
    WARNING("Perhatian")
}

data class DataHealthIssue(
    val severity: DataHealthSeverity,
    val category: String,
    val title: String,
    val detail: String
)

data class DataHealthReport(
    val totalRecordsChecked: Int,
    val issues: List<DataHealthIssue>,
    val healthPercent: Int
) {
    val criticalCount: Int get() = issues.count { it.severity == DataHealthSeverity.CRITICAL }
    val warningCount: Int get() = issues.count { it.severity == DataHealthSeverity.WARNING }

    fun toMarkdown(schoolName: String): String = buildString {
        appendLine("# LAPORAN KESEHATAN DATA & DETEKSI DUPLIKAT")
        appendLine("**Sekolah:** ${schoolName.ifBlank { "SIM Sekolah" }} • **Skor Kesehatan:** $healthPercent%")
        appendLine("**Total Entri Diperiksa:** $totalRecordsChecked • **Kritis:** $criticalCount • **Perhatian:** $warningCount")
        appendLine()
        if (issues.isEmpty()) {
            appendLine("✅ Seluruh data siswa, GTK, jadwal, dan buku nilai bersih tanpa duplikat atau kekurangan penting.")
        } else {
            appendLine("| Tingkat | Kategori | Temuan | Rincian |")
            appendLine("| --- | --- | --- | --- |")
            issues.forEach { i ->
                appendLine("| ${i.severity.label} | ${i.category} | ${i.title} | ${i.detail} |")
            }
        }
    }
}

object DataHealthChecker {

    fun analyze(
        students: List<StudentMasterRecord>,
        staff: List<SchoolStaffMember>,
        grades: List<GradebookEntry>,
        scheduleEntries: List<MasterScheduleEntry>
    ): DataHealthReport {
        val issues = mutableListOf<DataHealthIssue>()

        // 1. Duplicate NIS / NISN
        students.filter { it.nis.isNotBlank() }
            .groupBy { it.nis.trim().lowercase(Locale.ROOT) }
            .filter { it.value.size > 1 }
            .forEach { (nis, dupes) ->
                issues.add(
                    DataHealthIssue(
                        severity = DataHealthSeverity.CRITICAL,
                        category = "Siswa",
                        title = "NIS Ganda ($nis)",
                        detail = "${dupes.size} siswa: ${dupes.joinToString(", ") { it.name }}"
                    )
                )
            }

        students.filter { it.nisn.isNotBlank() }
            .groupBy { it.nisn.trim().lowercase(Locale.ROOT) }
            .filter { it.value.size > 1 }
            .forEach { (nisn, dupes) ->
                issues.add(
                    DataHealthIssue(
                        severity = DataHealthSeverity.CRITICAL,
                        category = "Siswa",
                        title = "NISN Ganda ($nisn)",
                        detail = "${dupes.size} siswa: ${dupes.joinToString(", ") { it.name }}"
                    )
                )
            }

        // 2. Missing student essentials
        val noClass = students.filter { it.className.isBlank() }
        if (noClass.isNotEmpty()) {
            issues.add(
                DataHealthIssue(
                    severity = DataHealthSeverity.CRITICAL,
                    category = "Siswa",
                    title = "${noClass.size} siswa tanpa kelas",
                    detail = noClass.take(4).joinToString(", ") { it.name }
                )
            )
        }
        val noDob = students.filter { it.birthDateIso.isBlank() }
        if (noDob.isNotEmpty()) {
            issues.add(
                DataHealthIssue(
                    severity = DataHealthSeverity.WARNING,
                    category = "Siswa",
                    title = "${noDob.size} siswa tanpa tanggal lahir",
                    detail = "Dibutuhkan untuk login Portal Siswa/Ortu."
                )
            )
        }
        val noParentPhone = students.filter { it.parentPhone.isBlank() }
        if (noParentPhone.isNotEmpty()) {
            issues.add(
                DataHealthIssue(
                    severity = DataHealthSeverity.WARNING,
                    category = "Siswa",
                    title = "${noParentPhone.size} siswa tanpa WA orang tua",
                    detail = "Lapor kehadiran/remedial WA tidak dapat langsung dikirim."
                )
            )
        }

        // 3. Staff checks
        val staffNoPhone = staff.filter { it.phone.isBlank() }
        if (staffNoPhone.isNotEmpty()) {
            issues.add(
                DataHealthIssue(
                    severity = DataHealthSeverity.WARNING,
                    category = "GTK",
                    title = "${staffNoPhone.size} GTK tanpa nomor WA",
                    detail = staffNoPhone.take(4).joinToString(", ") { it.name }
                )
            )
        }
        staff.filter { it.nipOrNuptk.isNotBlank() }
            .groupBy { it.nipOrNuptk.trim().lowercase(Locale.ROOT) }
            .filter { it.value.size > 1 }
            .forEach { (nip, dupes) ->
                issues.add(
                    DataHealthIssue(
                        severity = DataHealthSeverity.CRITICAL,
                        category = "GTK",
                        title = "NIP/NUPTK Ganda ($nip)",
                        detail = dupes.joinToString(", ") { it.name }
                    )
                )
            }

        // 4. Schedule checks
        val conflicts = WakaAcademicEngine.detectConflicts(scheduleEntries)
        if (conflicts.isNotEmpty()) {
            issues.add(
                DataHealthIssue(
                    severity = DataHealthSeverity.CRITICAL,
                    category = "Jadwal",
                    title = "${conflicts.size} bentrok jadwal terdeteksi",
                    detail = conflicts.first().message
                )
            )
        }
        val noRoom = scheduleEntries.filter { it.room.isBlank() }
        if (noRoom.isNotEmpty()) {
            issues.add(
                DataHealthIssue(
                    severity = DataHealthSeverity.WARNING,
                    category = "Jadwal",
                    title = "${noRoom.size} sesi jadwal tanpa ruang/lab",
                    detail = "Isi kolom Ruang agar cek kapasitas lab lebih akurat."
                )
            )
        }

        // 5. Gradebook checks
        val emptyGradeNames = grades.filter { it.studentName.isBlank() }
        if (emptyGradeNames.isNotEmpty()) {
            issues.add(
                DataHealthIssue(
                    severity = DataHealthSeverity.CRITICAL,
                    category = "Nilai",
                    title = "${emptyGradeNames.size} baris nilai tanpa nama siswa",
                    detail = "Periksa kembali impor Excel/CSV pada Buku Nilai."
                )
            )
        }

        val total = students.size + staff.size + grades.size + scheduleEntries.size
        val penalty = issues.sumOf { if (it.severity == DataHealthSeverity.CRITICAL) 15 else 6 }
        val score = (100 - penalty).coerceIn(10, 100)
        return DataHealthReport(
            totalRecordsChecked = total,
            issues = issues,
            healthPercent = if (total == 0) 100 else score
        )
    }
}
