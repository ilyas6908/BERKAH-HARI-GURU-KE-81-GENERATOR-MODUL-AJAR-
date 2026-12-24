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
    val parentNotified: Boolean = false
)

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
            appendLine("| ${idx + 1} | ${e.studentName.replace("|", "/")} | ${e.className} | ${e.status.label} (${e.status.code}) | ${e.note.replace("|", "/")} |")
        }
    }
}
