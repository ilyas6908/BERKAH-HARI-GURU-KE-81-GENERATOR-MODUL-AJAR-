package com.example.data.model

import com.example.data.agenda.CalendarDateUtils

enum class DayOfWeekId(val label: String, val shortLabel: String) {
    SENIN("Senin", "Sen"),
    SELASA("Selasa", "Sel"),
    RABU("Rabu", "Rab"),
    KAMIS("Kamis", "Kam"),
    JUMAT("Jumat", "Jum"),
    SABTU("Sabtu", "Sab");

    companion object {
        fun fromRaw(raw: String): DayOfWeekId =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: SENIN
    }
}

data class TeachingScheduleSlot(
    val id: String,
    val day: DayOfWeekId,
    val periodLabel: String,
    val timeRange: String,
    val subject: String,
    val className: String,
    val room: String = "",
    val note: String = ""
)

enum class AttendanceStatus(val code: String, val label: String) {
    HADIR("H", "Hadir"),
    IZIN("I", "Izin"),
    SAKIT("S", "Sakit"),
    ALPA("A", "Alpa");

    companion object {
        fun fromRaw(raw: String): AttendanceStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) || it.code.equals(raw.trim(), ignoreCase = true) } ?: HADIR
    }
}

data class AttendanceEntryItem(
    val id: String,
    val dateIso: String,
    val studentName: String,
    val nisn: String = "",
    val className: String = "Kelas 7A",
    val status: AttendanceStatus = AttendanceStatus.HADIR,
    val note: String = "",
    val nis: String = "",
    val checkInTime: String = "",
    val verifyMethod: String = "MANUAL",
    val parentNotified: Boolean = false,
    val lateMinutes: Int = 0
)

enum class LeaveRequestStatus(val label: String) {
    PENDING("Menunggu Konfirmasi"),
    APPROVED("Disetujui"),
    REJECTED("Ditolak");

    companion object {
        fun fromRaw(raw: String): LeaveRequestStatus =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PENDING
    }
}

data class LeaveRequestItem(
    val id: String,
    val studentName: String,
    val nis: String = "",
    val nisn: String = "",
    val className: String = "",
    val dateIso: String,
    val type: AttendanceStatus = AttendanceStatus.IZIN, // IZIN or SAKIT
    val reason: String = "",
    val status: LeaveRequestStatus = LeaveRequestStatus.PENDING,
    val parentPhone: String = "",
    val submittedAtMillis: Long = System.currentTimeMillis()
)

data class AttendanceMatrixRow(
    val studentName: String,
    val nis: String,
    val className: String,
    val dayCodes: Map<Int, String>, // 1..31 -> H/I/S/A/T
    val hadir: Int,
    val terlambat: Int,
    val izin: Int,
    val sakit: Int,
    val alpa: Int
) {
    val totalDays: Int get() = hadir + izin + sakit + alpa
    val hadirPercent: Int get() = if (totalDays == 0) 0 else (hadir * 100) / totalDays
}

data class AttendanceMonthlySummary(
    val studentName: String,
    val className: String,
    val nisn: String,
    val hadir: Int,
    val izin: Int,
    val sakit: Int,
    val alpa: Int
) {
    val totalDays: Int get() = hadir + izin + sakit + alpa
    val hadirPercent: Int get() = if (totalDays == 0) 0 else (hadir * 100) / totalDays
}

object AttendanceReportBuilder {
    fun monthlySummary(entries: List<AttendanceEntryItem>, yearMonthPrefix: String, classFilter: String): List<AttendanceMonthlySummary> {
        val filtered = entries.filter {
            it.dateIso.startsWith(yearMonthPrefix) &&
                (classFilter.isBlank() || it.className.contains(classFilter, ignoreCase = true))
        }
        return filtered
            .groupBy { "${it.studentName.trim().lowercase()}|${it.className.trim().lowercase()}" }
            .values
            .map { logs ->
                val sample = logs.first()
                AttendanceMonthlySummary(
                    studentName = sample.studentName,
                    className = sample.className,
                    nisn = sample.nisn,
                    hadir = logs.count { it.status == AttendanceStatus.HADIR },
                    izin = logs.count { it.status == AttendanceStatus.IZIN },
                    sakit = logs.count { it.status == AttendanceStatus.SAKIT },
                    alpa = logs.count { it.status == AttendanceStatus.ALPA }
                )
            }
            .sortedBy { it.studentName.lowercase() }
    }

    fun buildMarkdown(dateIso: String, classFilter: String, entries: List<AttendanceEntryItem>): String = buildString {
        appendLine("## Rekap Presensi Harian — ${CalendarDateUtils.formatDisplayDate(dateIso)}")
        appendLine("**Kelas:** ${classFilter.ifBlank { "Semua Kelas" }}")
        appendLine()
        appendLine("| No | Nama Siswa | Kelas | Status | Keterangan |")
        appendLine("| --- | --- | --- | --- | --- |")
        entries.forEachIndexed { idx, e ->
            val lateTxt = if (e.lateMinutes > 0) " (Terlambat ${e.lateMinutes} mnt)" else ""
            appendLine("| ${idx + 1} | ${e.studentName.replace("|", "/")} | ${e.className} | ${e.status.label} (${e.status.code})$lateTxt | ${e.note.replace("|", "/")} |")
        }
    }

    /**
     * Computes how many minutes checkInHm ("HH:mm") is past schoolStartHm ("HH:mm").
     */
    fun computeLateMinutes(checkInHm: String, schoolStartHm: String): Int {
        fun toMinutes(raw: String): Int? {
            val parts = raw.trim().replace(".", ":").split(":")
            if (parts.size < 2) return null
            val h = parts[0].filter { it.isDigit() }.toIntOrNull() ?: return null
            val m = parts[1].filter { it.isDigit() }.toIntOrNull() ?: return null
            if (h !in 0..23 || m !in 0..59) return null
            return h * 60 + m
        }
        val ci = toMinutes(checkInHm) ?: return 0
        val st = toMinutes(schoolStartHm) ?: return 0
        return (ci - st).coerceAtLeast(0)
    }

    fun buildMonthlyMatrix(
        entries: List<AttendanceEntryItem>,
        yearMonthPrefix: String,
        classFilter: String
    ): List<AttendanceMatrixRow> {
        val filtered = entries.filter {
            it.dateIso.startsWith(yearMonthPrefix) &&
                (classFilter.isBlank() || it.className.contains(classFilter, ignoreCase = true))
        }
        return filtered
            .groupBy { "${it.studentName.trim().lowercase()}|${it.className.trim().lowercase()}" }
            .values
            .map { logs ->
                val sample = logs.first()
                val dayCodes = mutableMapOf<Int, String>()
                logs.forEach { e ->
                    val day = e.dateIso.substringAfterLast("-").toIntOrNull()
                    if (day != null && day in 1..31) {
                        dayCodes[day] = when {
                            e.status == AttendanceStatus.HADIR && e.lateMinutes > 0 -> "T"
                            else -> e.status.code
                        }
                    }
                }
                AttendanceMatrixRow(
                    studentName = sample.studentName,
                    nis = sample.nis.ifBlank { sample.nisn },
                    className = sample.className,
                    dayCodes = dayCodes,
                    hadir = logs.count { it.status == AttendanceStatus.HADIR },
                    terlambat = logs.count { it.status == AttendanceStatus.HADIR && it.lateMinutes > 0 },
                    izin = logs.count { it.status == AttendanceStatus.IZIN },
                    sakit = logs.count { it.status == AttendanceStatus.SAKIT },
                    alpa = logs.count { it.status == AttendanceStatus.ALPA }
                )
            }
            .sortedBy { it.studentName.lowercase() }
    }

    fun buildMatrixMarkdown(
        yearMonthPrefix: String,
        classFilter: String,
        rows: List<AttendanceMatrixRow>
    ): String = buildString {
        appendLine("## Matriks Presensi Bulanan (Tanggal 1–31) — $yearMonthPrefix")
        appendLine("**Kelas:** ${classFilter.ifBlank { "Semua Kelas" }} • Kode: **H**=Hadir, **T**=Hadir Terlambat, **I**=Izin, **S**=Sakit, **A**=Alpa")
        appendLine()
        appendLine("| No | Nama Siswa | Kelas | H | T | I | S | A | % Hadir | Tanggal Tercatat |")
        appendLine("| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |")
        rows.forEachIndexed { idx, r ->
            val recorded = (1..31).filter { r.dayCodes.containsKey(it) }.joinToString(" ") { "$it:${r.dayCodes[it]}" }
            appendLine("| ${idx + 1} | ${r.studentName.replace("|", "/")} | ${r.className} | ${r.hadir} | ${r.terlambat} | ${r.izin} | ${r.sakit} | ${r.alpa} | ${r.hadirPercent}% | $recorded |")
        }
    }
}
