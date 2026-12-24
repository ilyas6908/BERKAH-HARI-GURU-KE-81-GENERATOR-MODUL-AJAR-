package com.example.data.model

import java.util.Locale

enum class BellPeriodType(val label: String) {
    PELAJARAN("Pelajaran"),
    ISTIRAHAT("Istirahat"),
    UPACARA("Upacara / Pembiasaan");

    companion object {
        fun fromRaw(raw: String): BellPeriodType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PELAJARAN
    }
}

data class BellPeriodConfig(
    val id: String,
    val periodNumber: Int, // 0 for non-JP rows (istirahat/upacara)
    val label: String,
    val startHm: String,
    val endHm: String,
    val type: BellPeriodType = BellPeriodType.PELAJARAN
) {
    val timeRange: String get() = "$startHm–$endHm"
}

data class MasterScheduleEntry(
    val id: String,
    val day: DayOfWeekId,
    val periodNumber: Int,
    val className: String,
    val subject: String,
    val teacherName: String,
    val room: String = "",
    val jpCount: Int = 1
)

enum class ScheduleConflictType(val label: String) {
    TEACHER_CLASH("Bentrok Guru"),
    CLASS_CLASH("Bentrok Kelas"),
    ROOM_CLASH("Bentrok Ruang/Lab")
}

data class ScheduleConflict(
    val id: String,
    val type: ScheduleConflictType,
    val day: DayOfWeekId,
    val periodNumber: Int,
    val message: String,
    val entryAId: String,
    val entryBId: String
)

data class TeacherJtmSummary(
    val teacherName: String,
    val totalJp: Int,
    val classes: List<String>,
    val subjects: List<String>,
    val phone: String = ""
)

data class WakaAcademicSnapshot(
    val bellStartHm: String = "07:00",
    val lessonMinutes: Int = 40,
    val fridayLessonMinutes: Int = 35,
    val totalPeriods: Int = 8,
    val break1After: Int = 4,
    val break1Minutes: Int = 15,
    val break2After: Int = 6,
    val break2Minutes: Int = 15,
    val includeMondayCeremony: Boolean = true,
    val bellPeriods: List<BellPeriodConfig> = WakaAcademicEngine.generateBellPeriods(),
    val classesList: List<String> = listOf("VII-A", "VII-B", "VIII-A", "VIII-B", "IX-A", "IX-B"),
    val entries: List<MasterScheduleEntry> = emptyList(),
    val lastSyncedTeacherName: String = "",
    val lastSyncedAtMillis: Long = 0L
)

object WakaAcademicEngine {

    private fun parseMinutes(hm: String): Int {
        val parts = hm.trim().replace(".", ":").split(":")
        val h = (parts.getOrNull(0)?.filter { it.isDigit() }?.toIntOrNull() ?: 7).coerceIn(0, 23)
        val m = (parts.getOrNull(1)?.filter { it.isDigit() }?.toIntOrNull() ?: 0).coerceIn(0, 59)
        return h * 60 + m
    }

    private fun formatMinutes(total: Int): String {
        val wrapped = ((total % 1440) + 1440) % 1440
        val h = wrapped / 60
        val m = wrapped % 60
        return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
    }

    fun generateBellPeriods(
        startHm: String = "07:00",
        lessonMinutes: Int = 40,
        totalPeriods: Int = 8,
        break1After: Int = 4,
        break1Minutes: Int = 15,
        break2After: Int = 6,
        break2Minutes: Int = 15,
        includeMondayCeremony: Boolean = true
    ): List<BellPeriodConfig> {
        val safeLesson = lessonMinutes.coerceIn(25, 60)
        val safeTotal = totalPeriods.coerceIn(4, 12)
        val list = mutableListOf<BellPeriodConfig>()
        var cursor = parseMinutes(startHm)

        if (includeMondayCeremony) {
            val end = cursor + 30
            list.add(
                BellPeriodConfig(
                    id = "bp_ceremony",
                    periodNumber = 0,
                    label = "Upacara / Pembiasaan Pagi",
                    startHm = formatMinutes(cursor),
                    endHm = formatMinutes(end),
                    type = BellPeriodType.UPACARA
                )
            )
            cursor = end
        }

        for (p in 1..safeTotal) {
            val end = cursor + safeLesson
            list.add(
                BellPeriodConfig(
                    id = "bp_p$p",
                    periodNumber = p,
                    label = "Jam ke-$p",
                    startHm = formatMinutes(cursor),
                    endHm = formatMinutes(end),
                    type = BellPeriodType.PELAJARAN
                )
            )
            cursor = end
            if (break1Minutes > 0 && p == break1After && p < safeTotal) {
                val bEnd = cursor + break1Minutes.coerceIn(5, 45)
                list.add(
                    BellPeriodConfig(
                        id = "bp_brk1",
                        periodNumber = 0,
                        label = "Istirahat 1",
                        startHm = formatMinutes(cursor),
                        endHm = formatMinutes(bEnd),
                        type = BellPeriodType.ISTIRAHAT
                    )
                )
                cursor = bEnd
            }
            if (break2Minutes > 0 && p == break2After && p != break1After && p < safeTotal) {
                val bEnd = cursor + break2Minutes.coerceIn(5, 45)
                list.add(
                    BellPeriodConfig(
                        id = "bp_brk2",
                        periodNumber = 0,
                        label = "Istirahat 2 / Ishoma",
                        startHm = formatMinutes(cursor),
                        endHm = formatMinutes(bEnd),
                        type = BellPeriodType.ISTIRAHAT
                    )
                )
                cursor = bEnd
            }
        }
        return list
    }

    fun timeRangeForPeriod(bellPeriods: List<BellPeriodConfig>, periodNumber: Int): String {
        return bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == periodNumber }?.timeRange
            ?: "Jam $periodNumber"
    }

    fun expandedPeriods(entry: MasterScheduleEntry): IntRange {
        val count = entry.jpCount.coerceIn(1, 6)
        return entry.periodNumber..(entry.periodNumber + count - 1)
    }

    fun detectConflicts(entries: List<MasterScheduleEntry>): List<ScheduleConflict> {
        val conflicts = mutableListOf<ScheduleConflict>()
        val seenKeys = mutableSetOf<String>()

        for (i in entries.indices) {
            val a = entries[i]
            val rangeA = expandedPeriods(a)
            for (j in i + 1 until entries.size) {
                val b = entries[j]
                if (a.day != b.day) continue
                val rangeB = expandedPeriods(b)
                val overlap = rangeA.firstOrNull { it in rangeB } ?: continue

                val sameTeacher = a.teacherName.isNotBlank() &&
                    a.teacherName.trim().equals(b.teacherName.trim(), ignoreCase = true)
                val sameClass = a.className.isNotBlank() &&
                    a.className.trim().equals(b.className.trim(), ignoreCase = true)
                val sameRoom = a.room.isNotBlank() &&
                    a.room.trim().equals(b.room.trim(), ignoreCase = true)

                if (sameTeacher) {
                    val key = "T|${a.day}|$overlap|${a.id}|${b.id}"
                    if (seenKeys.add(key)) {
                        conflicts.add(
                            ScheduleConflict(
                                id = key,
                                type = ScheduleConflictType.TEACHER_CLASH,
                                day = a.day,
                                periodNumber = overlap,
                                message = "${a.teacherName} bentrok ${a.day.label} Jam ke-$overlap (${a.className} vs ${b.className})",
                                entryAId = a.id,
                                entryBId = b.id
                            )
                        )
                    }
                }
                if (sameClass) {
                    val key = "C|${a.day}|$overlap|${a.id}|${b.id}"
                    if (seenKeys.add(key)) {
                        conflicts.add(
                            ScheduleConflict(
                                id = key,
                                type = ScheduleConflictType.CLASS_CLASH,
                                day = a.day,
                                periodNumber = overlap,
                                message = "Kelas ${a.className} bentrok ${a.day.label} Jam ke-$overlap (${a.subject} vs ${b.subject})",
                                entryAId = a.id,
                                entryBId = b.id
                            )
                        )
                    }
                }
                if (sameRoom) {
                    val key = "R|${a.day}|$overlap|${a.id}|${b.id}"
                    if (seenKeys.add(key)) {
                        conflicts.add(
                            ScheduleConflict(
                                id = key,
                                type = ScheduleConflictType.ROOM_CLASH,
                                day = a.day,
                                periodNumber = overlap,
                                message = "Ruang ${a.room} dipakai ganda ${a.day.label} Jam ke-$overlap (${a.className} vs ${b.className})",
                                entryAId = a.id,
                                entryBId = b.id
                            )
                        )
                    }
                }
            }
        }
        return conflicts
    }

    fun conflictsForCandidate(
        candidate: MasterScheduleEntry,
        existing: List<MasterScheduleEntry>
    ): List<ScheduleConflict> {
        val pool = existing.filterNot { it.id == candidate.id } + candidate
        return detectConflicts(pool).filter { it.entryAId == candidate.id || it.entryBId == candidate.id }
    }

    fun suggestFreePeriods(
        day: DayOfWeekId,
        className: String,
        teacherName: String,
        room: String,
        jpCount: Int,
        totalPeriods: Int,
        existing: List<MasterScheduleEntry>
    ): List<Int> {
        val safeTotal = totalPeriods.coerceIn(4, 12)
        val safeJp = jpCount.coerceIn(1, 6)
        return (1..(safeTotal - safeJp + 1)).filter { startP ->
            val probe = MasterScheduleEntry(
                id = "__probe__",
                day = day,
                periodNumber = startP,
                className = className,
                subject = "Cek",
                teacherName = teacherName,
                room = room,
                jpCount = safeJp
            )
            conflictsForCandidate(probe, existing).isEmpty()
        }
    }

    fun buildTeacherJtmSummaries(
        entries: List<MasterScheduleEntry>,
        staffList: List<SchoolStaffMember>
    ): List<TeacherJtmSummary> {
        val phoneMap = staffList.associate { it.name.trim().lowercase(Locale.ROOT) to it.phone }
        return entries
            .filter { it.teacherName.isNotBlank() }
            .groupBy { it.teacherName.trim().lowercase(Locale.ROOT) }
            .values
            .map { logs ->
                val name = logs.first().teacherName.trim()
                TeacherJtmSummary(
                    teacherName = name,
                    totalJp = logs.sumOf { it.jpCount.coerceAtLeast(1) },
                    classes = logs.map { it.className }.distinct().sorted(),
                    subjects = logs.map { it.subject }.distinct().sorted(),
                    phone = phoneMap[name.lowercase(Locale.ROOT)].orEmpty()
                )
            }
            .sortedByDescending { it.totalJp }
    }

    fun syncToTeacherScheduleSlots(
        entries: List<MasterScheduleEntry>,
        bellPeriods: List<BellPeriodConfig>,
        teacherName: String
    ): List<TeachingScheduleSlot> {
        val target = teacherName.trim()
        if (target.isEmpty()) return emptyList()
        return entries
            .filter { it.teacherName.trim().equals(target, ignoreCase = true) }
            .sortedWith(compareBy({ it.day.ordinal }, { it.periodNumber }))
            .map { e ->
                val endPeriod = (e.periodNumber + e.jpCount.coerceAtLeast(1) - 1)
                val startTime = bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == e.periodNumber }?.startHm
                val endTime = bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == endPeriod }?.endHm
                val range = if (!startTime.isNullOrBlank() && !endTime.isNullOrBlank()) "$startTime–$endTime" else timeRangeForPeriod(bellPeriods, e.periodNumber)
                val pLabel = if (e.jpCount > 1) "Jam ${e.periodNumber}–$endPeriod (${e.jpCount} JP)" else "Jam ${e.periodNumber} (1 JP)"
                TeachingScheduleSlot(
                    id = "waka_sync_${e.id}",
                    day = e.day,
                    periodLabel = pLabel,
                    timeRange = range,
                    subject = e.subject,
                    className = e.className,
                    room = e.room,
                    note = "Sinkron Waka Akademik • $target"
                )
            }
    }

    fun buildTeacherWhatsAppMessage(
        schoolName: String,
        summary: TeacherJtmSummary,
        entries: List<MasterScheduleEntry>,
        bellPeriods: List<BellPeriodConfig>
    ): String = buildString {
        appendLine("*JADWAL MENGAJAR RESMI — $schoolName*")
        appendLine("Nama Guru: *${summary.teacherName}*")
        appendLine("Total Beban: *${summary.totalJp} JP / minggu*")
        appendLine("Kelas: ${summary.classes.joinToString(", ")}")
        appendLine()
        val myEntries = entries
            .filter { it.teacherName.trim().equals(summary.teacherName, ignoreCase = true) }
            .groupBy { it.day }
        DayOfWeekId.entries.forEach { d ->
            val dayRows = myEntries[d]?.sortedBy { it.periodNumber }.orEmpty()
            if (dayRows.isNotEmpty()) {
                appendLine("📅 *${d.label}*")
                dayRows.forEach { r ->
                    val endP = r.periodNumber + r.jpCount.coerceAtLeast(1) - 1
                    val sT = bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == r.periodNumber }?.startHm
                    val eT = bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == endP }?.endHm
                    val timeTxt = if (sT != null && eT != null) "$sT–$eT" else "Jam ${r.periodNumber}"
                    appendLine("  • Jam ${r.periodNumber}${if (r.jpCount > 1) "–$endP" else ""} ($timeTxt): ${r.subject} — ${r.className}${if (r.room.isNotBlank()) " [${r.room}]" else ""}")
                }
            }
        }
        appendLine()
        appendLine("_Diterbitkan otomatis melalui SIM Sekolah (Waka Akademik)._")
    }

    fun buildMasterTimetableMarkdown(
        schoolName: String,
        bellPeriods: List<BellPeriodConfig>,
        entries: List<MasterScheduleEntry>,
        jtmSummaries: List<TeacherJtmSummary>,
        classFilter: String = ""
    ): String = buildString {
        appendLine("# JADWAL PELAJARAN RESMI — $schoolName")
        if (classFilter.isNotBlank()) appendLine("**Filter Kelas:** $classFilter")
        appendLine()
        appendLine("## 1. Struktur Waktu / Jam Pelajaran")
        appendLine("| Waktu | Kegiatan / Jam | Keterangan |")
        appendLine("| --- | --- | --- |")
        bellPeriods.forEach { b ->
            appendLine("| ${b.timeRange} | ${b.label} | ${b.type.label} |")
        }
        appendLine()
        appendLine("## 2. Distribusi Jadwal Pelajaran")
        val filtered = if (classFilter.isBlank()) entries else entries.filter { it.className.equals(classFilter, true) }
        appendLine("| Hari | Jam | Waktu | Kelas | Mata Pelajaran | Guru Pengampu | Ruang |")
        appendLine("| --- | --- | --- | --- | --- | --- | --- |")
        filtered.sortedWith(compareBy({ it.day.ordinal }, { it.periodNumber }, { it.className })).forEach { e ->
            val endP = e.periodNumber + e.jpCount.coerceAtLeast(1) - 1
            val sT = bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == e.periodNumber }?.startHm
            val eT = bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == endP }?.endHm
            val tRange = if (sT != null && eT != null) "$sT–$eT" else "-"
            appendLine("| ${e.day.label} | ${e.periodNumber}${if (e.jpCount > 1) "–$endP" else ""} | $tRange | ${e.className} | ${e.subject} | ${e.teacherName} | ${e.room.ifBlank { "-" }} |")
        }
        if (classFilter.isBlank() && jtmSummaries.isNotEmpty()) {
            appendLine()
            appendLine("## 3. Rekap Beban Jam Mengajar (JTM) Guru")
            appendLine("| No | Nama Guru | Total JTM | Kelas Diampu | Mapel |")
            appendLine("| --- | --- | --- | --- | --- |")
            jtmSummaries.forEachIndexed { idx, s ->
                appendLine("| ${idx + 1} | ${s.teacherName} | ${s.totalJp} JP | ${s.classes.joinToString(", ")} | ${s.subjects.joinToString(", ")} |")
            }
        }
    }
}
