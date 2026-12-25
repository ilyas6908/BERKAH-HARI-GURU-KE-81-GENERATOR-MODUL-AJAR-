package com.example.data.model

import java.util.Locale
import java.util.UUID

enum class BellPeriodType(val label: String) {
    PELAJARAN("Pelajaran"),
    ISTIRAHAT("Istirahat"),
    UPACARA("Upacara / Pembiasaan");

    companion object {
        fun fromRaw(raw: String): BellPeriodType =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: PELAJARAN
    }
}

enum class BellPresetMode(val label: String) {
    NORMAL("Senin–Kamis"),
    JUMAT("Khusus Jumat"),
    SABTU("Khusus Sabtu"),
    RAMADAN("Mode Ramadan")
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
    val jpCount: Int = 1,
    val locked: Boolean = false
)

data class TeachingLoadItem(
    val id: String = "ld_${UUID.randomUUID().toString().take(8)}",
    val teacherName: String,
    val subject: String,
    val className: String,
    val totalJpPerWeek: Int = 2,
    val blockSize: Int = 2,
    val preferredRoom: String = ""
)

data class AutoSolveResult(
    val generatedEntries: List<MasterScheduleEntry>,
    val placedBlocks: Int,
    val totalBlocks: Int,
    val unplacedLoads: List<String>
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

enum class JtmLoadStatus(val label: String) {
    UNDER("Kurang"),
    IDEAL("Ideal"),
    OVER("Kelebihan")
}

data class TeacherJtmSummary(
    val teacherName: String,
    val totalJp: Int,
    val classes: List<String>,
    val subjects: List<String>,
    val phone: String = ""
)

data class FreeTeacherMatch(
    val teacherName: String,
    val phone: String,
    val subjectHint: String,
    val sameSubject: Boolean
)

data class TeacherUnavailability(
    val id: String = "ua_${UUID.randomUUID().toString().take(8)}",
    val teacherName: String,
    val day: DayOfWeekId,
    val periodNumber: Int = 0 // 0 = seluruh hari tidak tersedia
)

data class RoomUsageSummary(
    val roomName: String,
    val totalSessions: Int,
    val totalJp: Int,
    val clashCount: Int,
    val usedDays: List<String>
)

data class JtmRealizationSummary(
    val teacherName: String,
    val weeklyTargetJp: Int,
    val semesterTargetJp: Int,
    val realizedSessions: Int,
    val estimatedRealizedJp: Int,
    val percentAchieved: Int
)

data class WakaAcademicSnapshot(
    val bellStartHm: String = "07:00",
    val lessonMinutes: Int = 40,
    val fridayStartHm: String = "07:00",
    val fridayLessonMinutes: Int = 35,
    val fridayTotalPeriods: Int = 5,
    val fridayBreakAfter: Int = 2,
    val fridayBreakMinutes: Int = 15,
    val saturdayStartHm: String = "07:00",
    val saturdayLessonMinutes: Int = 35,
    val saturdayTotalPeriods: Int = 6,
    val saturdayBreakAfter: Int = 3,
    val saturdayBreakMinutes: Int = 15,
    val ramadanModeEnabled: Boolean = false,
    val ramadanStartHm: String = "07:30",
    val ramadanLessonMinutes: Int = 30,
    val ramadanBreakMinutes: Int = 15,
    val fiveDayWeek: Boolean = false,
    val totalPeriods: Int = 8,
    val break1After: Int = 4,
    val break1Minutes: Int = 15,
    val break2After: Int = 6,
    val break2Minutes: Int = 15,
    val includeMondayCeremony: Boolean = true,
    val bellPeriods: List<BellPeriodConfig> = WakaAcademicEngine.generateBellPeriods(),
    val classesList: List<String> = listOf("VII-A", "VII-B", "VIII-A", "VIII-B", "IX-A", "IX-B"),
    val entries: List<MasterScheduleEntry> = emptyList(),
    val teachingLoads: List<TeachingLoadItem> = emptyList(),
    val unavailabilities: List<TeacherUnavailability> = emptyList(),
    val minJtmWarning: Int = 24,
    val maxJtmWarning: Int = 40,
    val semesterWeeksTarget: Int = 16,
    val teachingAlarmEnabled: Boolean = false,
    val teachingAlarmMinutesBefore: Int = 10,
    val teachingAlarmTeacherName: String = "",
    val bellChangeAlarmEnabled: Boolean = false,
    val skNumber: String = "",
    val lastSyncedTeacherName: String = "",
    val lastSyncedAtMillis: Long = 0L,
    val lastCloudSyncAtMillis: Long = 0L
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

    fun activeDays(snapshot: WakaAcademicSnapshot): List<DayOfWeekId> =
        if (snapshot.fiveDayWeek) DayOfWeekId.entries.filter { it != DayOfWeekId.SABTU }
        else DayOfWeekId.entries

    fun generateBellPeriods(
        startHm: String = "07:00",
        lessonMinutes: Int = 40,
        totalPeriods: Int = 8,
        break1After: Int = 4,
        break1Minutes: Int = 15,
        break2After: Int = 6,
        break2Minutes: Int = 15,
        includeMondayCeremony: Boolean = true,
        ceremonyLabel: String = "Upacara / Pembiasaan Pagi"
    ): List<BellPeriodConfig> {
        val safeLesson = lessonMinutes.coerceIn(20, 60)
        val safeTotal = totalPeriods.coerceIn(3, 12)
        val list = mutableListOf<BellPeriodConfig>()
        var cursor = parseMinutes(startHm)

        if (includeMondayCeremony) {
            val end = cursor + 30
            list.add(
                BellPeriodConfig(
                    id = "bp_ceremony",
                    periodNumber = 0,
                    label = ceremonyLabel,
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

    fun bellPeriodsForPreset(snapshot: WakaAcademicSnapshot, mode: BellPresetMode): List<BellPeriodConfig> {
        return when (mode) {
            BellPresetMode.NORMAL -> snapshot.bellPeriods.ifEmpty {
                generateBellPeriods(
                    startHm = snapshot.bellStartHm,
                    lessonMinutes = snapshot.lessonMinutes,
                    totalPeriods = snapshot.totalPeriods,
                    break1After = snapshot.break1After,
                    break1Minutes = snapshot.break1Minutes,
                    break2After = snapshot.break2After,
                    break2Minutes = snapshot.break2Minutes,
                    includeMondayCeremony = snapshot.includeMondayCeremony
                )
            }
            BellPresetMode.JUMAT -> generateBellPeriods(
                startHm = snapshot.fridayStartHm,
                lessonMinutes = if (snapshot.ramadanModeEnabled) snapshot.ramadanLessonMinutes.coerceAtMost(snapshot.fridayLessonMinutes) else snapshot.fridayLessonMinutes,
                totalPeriods = snapshot.fridayTotalPeriods,
                break1After = snapshot.fridayBreakAfter,
                break1Minutes = if (snapshot.ramadanModeEnabled) snapshot.ramadanBreakMinutes else snapshot.fridayBreakMinutes,
                break2After = 0,
                break2Minutes = 0,
                includeMondayCeremony = false,
                ceremonyLabel = "Pembiasaan Jumat"
            )
            BellPresetMode.SABTU -> generateBellPeriods(
                startHm = snapshot.saturdayStartHm,
                lessonMinutes = if (snapshot.ramadanModeEnabled) snapshot.ramadanLessonMinutes.coerceAtMost(snapshot.saturdayLessonMinutes) else snapshot.saturdayLessonMinutes,
                totalPeriods = snapshot.saturdayTotalPeriods,
                break1After = snapshot.saturdayBreakAfter,
                break1Minutes = if (snapshot.ramadanModeEnabled) snapshot.ramadanBreakMinutes else snapshot.saturdayBreakMinutes,
                break2After = 0,
                break2Minutes = 0,
                includeMondayCeremony = false,
                ceremonyLabel = "Pembiasaan Sabtu"
            )
            BellPresetMode.RAMADAN -> generateBellPeriods(
                startHm = snapshot.ramadanStartHm,
                lessonMinutes = snapshot.ramadanLessonMinutes,
                totalPeriods = snapshot.totalPeriods,
                break1After = snapshot.break1After,
                break1Minutes = snapshot.ramadanBreakMinutes,
                break2After = snapshot.break2After,
                break2Minutes = 0,
                includeMondayCeremony = false
            )
        }
    }

    fun bellPeriodsForDay(day: DayOfWeekId, snapshot: WakaAcademicSnapshot): List<BellPeriodConfig> {
        if (day == DayOfWeekId.JUMAT) return bellPeriodsForPreset(snapshot, BellPresetMode.JUMAT)
        if (day == DayOfWeekId.SABTU) return bellPeriodsForPreset(snapshot, BellPresetMode.SABTU)
        if (snapshot.ramadanModeEnabled) return bellPeriodsForPreset(snapshot, BellPresetMode.RAMADAN)
        return bellPeriodsForPreset(snapshot, BellPresetMode.NORMAL)
    }

    fun maxPeriodsForDay(day: DayOfWeekId, snapshot: WakaAcademicSnapshot): Int = when (day) {
        DayOfWeekId.JUMAT -> snapshot.fridayTotalPeriods.coerceIn(3, 12)
        DayOfWeekId.SABTU -> snapshot.saturdayTotalPeriods.coerceIn(3, 12)
        else -> snapshot.totalPeriods.coerceIn(4, 12)
    }

    fun timeRangeForPeriod(bellPeriods: List<BellPeriodConfig>, periodNumber: Int): String =
        bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == periodNumber }?.timeRange
            ?: "Jam $periodNumber"

    fun timeRangeForEntry(entry: MasterScheduleEntry, snapshot: WakaAcademicSnapshot): String {
        val bells = bellPeriodsForDay(entry.day, snapshot)
        val endP = entry.periodNumber + entry.jpCount.coerceAtLeast(1) - 1
        val startHm = bells.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == entry.periodNumber }?.startHm
        val endHm = bells.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == endP }?.endHm
        return if (!startHm.isNullOrBlank() && !endHm.isNullOrBlank()) "$startHm–$endHm" else timeRangeForPeriod(bells, entry.periodNumber)
    }

    fun expandedPeriods(entry: MasterScheduleEntry): IntRange {
        val count = entry.jpCount.coerceIn(1, 6)
        return entry.periodNumber..(entry.periodNumber + count - 1)
    }

    fun jtmStatus(totalJp: Int, minJtm: Int = 24, maxJtm: Int = 40): JtmLoadStatus = when {
        totalJp < minJtm -> JtmLoadStatus.UNDER
        totalJp > maxJtm -> JtmLoadStatus.OVER
        else -> JtmLoadStatus.IDEAL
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
        val safeTotal = totalPeriods.coerceIn(3, 12)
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

    /**
     * Constraint-satisfaction timetable auto-solver.
     * Splits each teaching load into contiguous blocks (e.g. 4 JP -> 2+2 JP), sorts hardest blocks
     * first (highest teacher load + biggest block size), prefers spreading identical class+subject
     * across separate days, and balances teacher daily load with bounded swap-repair for unplaced items.
     */
    fun solveTimetable(
        loads: List<TeachingLoadItem>,
        snapshot: WakaAcademicSnapshot,
        keepExistingLocked: Boolean
    ): AutoSolveResult {
        val days = activeDays(snapshot)
        val placed = if (keepExistingLocked) snapshot.entries.filter { it.locked }.toMutableList() else mutableListOf()

        data class Block(val load: TeachingLoadItem, val jp: Int, val teacherTotal: Int)

        val teacherTotals = loads.groupBy { it.teacherName.trim().lowercase(Locale.ROOT) }
            .mapValues { (_, list) -> list.sumOf { it.totalJpPerWeek.coerceAtLeast(1) } }

        val blocks = mutableListOf<Block>()
        loads.filter { it.teacherName.isNotBlank() && it.className.isNotBlank() && it.subject.isNotBlank() }.forEach { l ->
            var remaining = l.totalJpPerWeek.coerceIn(1, 20)
            val bSize = l.blockSize.coerceIn(1, 4)
            val tTot = teacherTotals[l.teacherName.trim().lowercase(Locale.ROOT)] ?: remaining
            while (remaining > 0) {
                val chunk = minOf(bSize, remaining)
                blocks.add(Block(l, chunk, tTot))
                remaining -= chunk
            }
        }

        val orderedBlocks = blocks.sortedWith(
            compareByDescending<Block> { it.jp }
                .thenByDescending { it.teacherTotal }
                .thenBy { it.load.className }
        )

        fun isTeacherUnavailable(teacherName: String, day: DayOfWeekId, range: IntRange): Boolean {
            return snapshot.unavailabilities.any { ua ->
                ua.teacherName.trim().equals(teacherName.trim(), ignoreCase = true) &&
                    ua.day == day &&
                    (ua.periodNumber == 0 || ua.periodNumber in range)
            }
        }

        fun tryPlaceBlock(block: Block, currentPool: List<MasterScheduleEntry>): MasterScheduleEntry? {
            data class Candidate(val entry: MasterScheduleEntry, val score: Int)
            val candidates = mutableListOf<Candidate>()
            for (d in days) {
                val maxP = maxPeriodsForDay(d, snapshot)
                val sameSubjOnDay = currentPool.count {
                    it.day == d &&
                        it.className.equals(block.load.className, true) &&
                        it.subject.equals(block.load.subject, true)
                }
                val teacherJpOnDay = currentPool
                    .filter { it.day == d && it.teacherName.equals(block.load.teacherName, true) }
                    .sumOf { it.jpCount }
                val classJpOnDay = currentPool
                    .filter { it.day == d && it.className.equals(block.load.className, true) }
                    .sumOf { it.jpCount }

                for (p in 1..(maxP - block.jp + 1)) {
                    val range = p..(p + block.jp - 1)
                    if (isTeacherUnavailable(block.load.teacherName, d, range)) continue
                    val probe = MasterScheduleEntry(
                        id = "auto_${UUID.randomUUID().toString().take(8)}",
                        day = d,
                        periodNumber = p,
                        className = block.load.className.trim(),
                        subject = block.load.subject.trim(),
                        teacherName = block.load.teacherName.trim(),
                        room = block.load.preferredRoom.trim(),
                        jpCount = block.jp
                    )
                    if (conflictsForCandidate(probe, currentPool).isEmpty()) {
                        // Lower score = better fit (avoid duplicate subject same day, balance days, prefer morning)
                        val score = sameSubjOnDay * 100 + teacherJpOnDay * 8 + classJpOnDay * 4 + p
                        candidates.add(Candidate(probe, score))
                    }
                }
            }
            return candidates.minByOrNull { it.score }?.entry
        }

        val unplaced = mutableListOf<String>()
        var placedCount = 0

        for (b in orderedBlocks) {
            val slot = tryPlaceBlock(b, placed)
            if (slot != null) {
                placed.add(slot)
                placedCount++
            } else {
                // Bounded 1-step swap repair: relocate one non-locked blocking entry
                var repaired = false
                for (idx in placed.indices) {
                    val blocker = placed[idx]
                    if (blocker.locked) continue
                    val without = placed.filterIndexed { i, _ -> i != idx }
                    val candidateSlot = tryPlaceBlock(b, without) ?: continue
                    val movedBlocker = tryPlaceBlock(
                        Block(
                            TeachingLoadItem(
                                teacherName = blocker.teacherName,
                                subject = blocker.subject,
                                className = blocker.className,
                                totalJpPerWeek = blocker.jpCount,
                                blockSize = blocker.jpCount,
                                preferredRoom = blocker.room
                            ),
                            blocker.jpCount,
                            blocker.jpCount
                        ),
                        without + candidateSlot
                    )
                    if (movedBlocker != null) {
                        placed[idx] = movedBlocker.copy(id = blocker.id)
                        placed.add(candidateSlot)
                        placedCount++
                        repaired = true
                        break
                    }
                }
                if (!repaired) {
                    unplaced.add("${b.load.subject} (${b.load.className}, ${b.load.teacherName}, ${b.jp} JP)")
                }
            }
        }

        return AutoSolveResult(
            generatedEntries = placed.sortedWith(compareBy({ it.day.ordinal }, { it.periodNumber }, { it.className })),
            placedBlocks = placedCount,
            totalBlocks = orderedBlocks.size,
            unplacedLoads = unplaced
        )
    }

    fun findFreeTeachersForSlot(
        day: DayOfWeekId,
        periodRange: IntRange,
        excludeTeacher: String,
        targetSubject: String,
        staffList: List<SchoolStaffMember>,
        entries: List<MasterScheduleEntry>
    ): List<FreeTeacherMatch> {
        val busyNames = entries
            .filter { it.day == day && expandedPeriods(it).any { p -> p in periodRange } }
            .map { it.teacherName.trim().lowercase(Locale.ROOT) }
            .toSet()

        val roster = LinkedHashMap<String, Triple<String, String, String>>()
        staffList.filter { it.name.isNotBlank() }.forEach { s ->
            roster[s.name.trim().lowercase(Locale.ROOT)] = Triple(s.name.trim(), s.phone, s.subjectOrUnit)
        }
        entries.filter { it.teacherName.isNotBlank() }.forEach { e ->
            val key = e.teacherName.trim().lowercase(Locale.ROOT)
            if (!roster.containsKey(key)) {
                roster[key] = Triple(e.teacherName.trim(), "", e.subject)
            }
        }

        val exclKey = excludeTeacher.trim().lowercase(Locale.ROOT)
        val subjLower = targetSubject.trim().lowercase(Locale.ROOT)
        return roster.entries
            .filter { (key, _) -> key != exclKey && key !in busyNames }
            .map { (_, triple) ->
                val sameSubj = subjLower.isNotBlank() && triple.third.lowercase(Locale.ROOT).contains(subjLower)
                FreeTeacherMatch(
                    teacherName = triple.first,
                    phone = triple.second,
                    subjectHint = triple.third,
                    sameSubject = sameSubj
                )
            }
            .sortedWith(compareByDescending<FreeTeacherMatch> { it.sameSubject }.thenBy { it.teacherName })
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
        snapshot: WakaAcademicSnapshot,
        teacherName: String
    ): List<TeachingScheduleSlot> {
        val target = teacherName.trim()
        if (target.isEmpty()) return emptyList()
        return entries
            .filter { it.teacherName.trim().equals(target, ignoreCase = true) }
            .sortedWith(compareBy({ it.day.ordinal }, { it.periodNumber }))
            .map { e ->
                val endPeriod = (e.periodNumber + e.jpCount.coerceAtLeast(1) - 1)
                val range = timeRangeForEntry(e, snapshot)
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
        snapshot: WakaAcademicSnapshot
    ): String = buildString {
        val status = jtmStatus(summary.totalJp, snapshot.minJtmWarning, snapshot.maxJtmWarning)
        appendLine("*JADWAL MENGAJAR RESMI — $schoolName*")
        appendLine("Nama Guru: *${summary.teacherName}*")
        appendLine("Total Beban: *${summary.totalJp} JP / minggu* (${status.label})")
        if (snapshot.ramadanModeEnabled) appendLine("Mode Bel: *Ramadan (${snapshot.ramadanLessonMinutes} mnt/JP)*")
        appendLine("Kelas: ${summary.classes.joinToString(", ")}")
        appendLine()
        val myEntries = entries
            .filter { it.teacherName.trim().equals(summary.teacherName, ignoreCase = true) }
            .groupBy { it.day }
        activeDays(snapshot).forEach { d ->
            val dayRows = myEntries[d]?.sortedBy { it.periodNumber }.orEmpty()
            if (dayRows.isNotEmpty()) {
                appendLine("📅 *${d.label}*${if (d == DayOfWeekId.JUMAT) " (Preset Jumat)" else ""}")
                dayRows.forEach { r ->
                    val endP = r.periodNumber + r.jpCount.coerceAtLeast(1) - 1
                    val timeTxt = timeRangeForEntry(r, snapshot)
                    appendLine("  • Jam ${r.periodNumber}${if (r.jpCount > 1) "–$endP" else ""} ($timeTxt): ${r.subject} — ${r.className}${if (r.room.isNotBlank()) " [${r.room}]" else ""}")
                }
            }
        }
        appendLine()
        appendLine("_Diterbitkan otomatis melalui SIM Sekolah (Waka Akademik)._")
    }

    fun buildMasterTimetableMarkdown(
        schoolName: String,
        snapshot: WakaAcademicSnapshot,
        jtmSummaries: List<TeacherJtmSummary>,
        classFilter: String = ""
    ): String = buildString {
        val normalBells = bellPeriodsForPreset(snapshot, BellPresetMode.NORMAL)
        val fridayBells = bellPeriodsForPreset(snapshot, BellPresetMode.JUMAT)
        appendLine("# JADWAL PELAJARAN RESMI — $schoolName")
        if (classFilter.isNotBlank()) appendLine("**Filter Kelas:** $classFilter")
        if (snapshot.ramadanModeEnabled) appendLine("**Status:** Mode Ramadan Aktif (${snapshot.ramadanLessonMinutes} menit/JP)")
        appendLine()
        appendLine("## 1. Struktur Waktu / Jam Pelajaran (Normal)")
        appendLine("| Waktu | Kegiatan / Jam | Keterangan |")
        appendLine("| --- | --- | --- |")
        normalBells.forEach { b -> appendLine("| ${b.timeRange} | ${b.label} | ${b.type.label} |") }
        appendLine()
        appendLine("## 2. Struktur Waktu Khusus Hari Jumat")
        appendLine("| Waktu | Kegiatan / Jam | Keterangan |")
        appendLine("| --- | --- | --- |")
        fridayBells.forEach { b -> appendLine("| ${b.timeRange} | ${b.label} | ${b.type.label} |") }
        appendLine()
        appendLine("## 3. Distribusi Jadwal Pelajaran")
        val filtered = if (classFilter.isBlank()) snapshot.entries else snapshot.entries.filter { it.className.equals(classFilter, true) }
        appendLine("| Hari | Jam | Waktu | Kelas | Mata Pelajaran | Guru Pengampu | Ruang |")
        appendLine("| --- | --- | --- | --- | --- | --- | --- |")
        filtered.sortedWith(compareBy({ it.day.ordinal }, { it.periodNumber }, { it.className })).forEach { e ->
            val endP = e.periodNumber + e.jpCount.coerceAtLeast(1) - 1
            val tRange = timeRangeForEntry(e, snapshot)
            appendLine("| ${e.day.label} | ${e.periodNumber}${if (e.jpCount > 1) "–$endP" else ""} | $tRange | ${e.className} | ${e.subject} | ${e.teacherName} | ${e.room.ifBlank { "-" }} |")
        }
        if (classFilter.isBlank() && jtmSummaries.isNotEmpty()) {
            appendLine()
            appendLine("## 4. Rekap Beban Jam Mengajar (JTM) Guru")
            appendLine("| No | Nama Guru | Total JTM | Status (${snapshot.minJtmWarning}–${snapshot.maxJtmWarning} JP) | Kelas Diampu | Mapel |")
            appendLine("| --- | --- | --- | --- | --- | --- |")
            jtmSummaries.forEachIndexed { idx, s ->
                val st = jtmStatus(s.totalJp, snapshot.minJtmWarning, snapshot.maxJtmWarning)
                appendLine("| ${idx + 1} | ${s.teacherName} | ${s.totalJp} JP | ${st.label} | ${s.classes.joinToString(", ")} | ${s.subjects.joinToString(", ")} |")
            }
        }
    }

    fun buildSkPembagianTugasMarkdown(
        profile: TeacherProfile,
        snapshot: WakaAcademicSnapshot,
        jtmSummaries: List<TeacherJtmSummary>,
        skNumber: String,
        skDate: String
    ): String = buildString {
        val school = profile.schoolName.ifBlank { "Satuan Pendidikan" }
        val num = skNumber.ifBlank { "421.3/001/SK-JTM/${profile.academicYear.ifBlank { "2025-2026" }}" }
        val year = profile.academicYear.ifBlank { "2026/2027" }
        val sem = if ((java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1) >= 7) "Ganjil" else "Genap"

        appendLine("# KEPUTUSAN KEPALA $school")
        appendLine("**Nomor:** $num")
        appendLine("**Tentang:** Pembagian Tugas Guru dalam Kegiatan Belajar Mengajar Semester $sem Tahun Pelajaran $year")
        appendLine()
        appendLine("## MENIMBANG")
        appendLine("Bahwa dalam rangka memperlancar pelaksanaan proses pembelajaran dan tata kelola kurikulum di $school pada Semester $sem Tahun Pelajaran $year, perlu menetapkan Pembagian Tugas Mengajar Guru.")
        appendLine()
        appendLine("## MENGINGAT")
        appendLine("1. Undang-Undang Nomor 20 Tahun 2003 tentang Sistem Pendidikan Nasional.")
        appendLine("2. Permendikdasmen tentang Kurikulum dan Standar Proses Tahun 2025.")
        appendLine("3. Kalender Pendidikan dan Struktur Kurikulum $school Tahun Pelajaran $year.")
        appendLine()
        appendLine("## MEMUTUSKAN")
        appendLine("- **Pertama:** Menugaskan nama-nama Guru sebagaimana terlampir untuk melaksanakan kegiatan belajar mengajar sesuai mata pelajaran, rombongan belajar, dan jumlah Jam Tatap Muka (JTM).")
        appendLine("- **Kedua:** Segala ketentuan beban mengajar (${snapshot.minJtmWarning}–${snapshot.maxJtmWarning} JP/minggu standar) dilaksanakan penuh tanggung jawab sesuai jadwal resmi Waka Akademik.")
        appendLine("- **Ketiga:** Keputusan ini berlaku sejak tanggal ditetapkan dan akan diperbaiki seperlunya apabila terdapat kekeliruan.")
        appendLine()
        appendLine("Ditetapkan di: ${profile.schoolAddress.substringAfterLast(",").trim().ifBlank { profile.schoolName.ifBlank { "Tempat" } }}  ")
        appendLine("Pada tanggal: $skDate")
        appendLine()
        appendLine("## LAMPIRAN: REKAP PEMBAGIAN TUGAS MENGAJAR & JTM")
        appendLine("| No | Nama Guru | Mata Pelajaran | Kelas / Rombel | JTM/Mgg | Keterangan |")
        appendLine("| --- | --- | --- | --- | --- | --- |")
        jtmSummaries.forEachIndexed { idx, s ->
            val st = jtmStatus(s.totalJp, snapshot.minJtmWarning, snapshot.maxJtmWarning)
            appendLine("| ${idx + 1} | ${s.teacherName} | ${s.subjects.joinToString(", ")} | ${s.classes.joinToString(", ")} | ${s.totalJp} JP | ${st.label} |")
        }
        appendLine("| | **TOTAL KESELURUHAN** | | | **${jtmSummaries.sumOf { it.totalJp }} JP** | **${jtmSummaries.size} Guru** |")
    }

    fun buildRoomUsageSummaries(entries: List<MasterScheduleEntry>): List<RoomUsageSummary> {
        val roomConflicts = detectConflicts(entries).filter { it.type == ScheduleConflictType.ROOM_CLASH }
        return entries
            .filter { it.room.isNotBlank() }
            .groupBy { it.room.trim().lowercase(Locale.ROOT) }
            .values
            .map { logs ->
                val name = logs.first().room.trim()
                val clashes = roomConflicts.count { c ->
                    logs.any { it.id == c.entryAId || it.id == c.entryBId }
                }
                RoomUsageSummary(
                    roomName = name,
                    totalSessions = logs.size,
                    totalJp = logs.sumOf { it.jpCount },
                    clashCount = clashes,
                    usedDays = logs.map { it.day.shortLabel }.distinct()
                )
            }
            .sortedByDescending { it.totalJp }
    }

    fun buildJtmRealization(
        activeTeacherName: String,
        jtmSummaries: List<TeacherJtmSummary>,
        journals: List<TeachingJournalItem>,
        semesterWeeksTarget: Int
    ): List<JtmRealizationSummary> {
        val safeWeeks = semesterWeeksTarget.coerceIn(1, 24)
        val totalJournalJp = journals.sumOf { j ->
            val nums = Regex("\\d+").findAll(j.periodLabel).mapNotNull { it.value.toIntOrNull() }.toList()
            when {
                nums.size >= 2 && nums[1] >= nums[0] -> (nums[1] - nums[0] + 1).coerceIn(1, 6)
                else -> 2
            }
        }
        return jtmSummaries.map { s ->
            val isActive = s.teacherName.trim().equals(activeTeacherName.trim(), ignoreCase = true)
            val targetSem = s.totalJp * safeWeeks
            val sessions = if (isActive) journals.size else 0
            val realizedJp = if (isActive) totalJournalJp else 0
            val pct = if (targetSem > 0) ((realizedJp.toFloat() / targetSem.toFloat()) * 100f).toInt().coerceIn(0, 100) else 0
            JtmRealizationSummary(
                teacherName = s.teacherName,
                weeklyTargetJp = s.totalJp,
                semesterTargetJp = targetSem,
                realizedSessions = sessions,
                estimatedRealizedJp = realizedJp,
                percentAchieved = pct
            )
        }
    }
}
