package com.example

import com.example.data.model.BellPeriodType
import com.example.data.model.DayOfWeekId
import com.example.data.model.JtmLoadStatus
import com.example.data.model.MasterScheduleEntry
import com.example.data.model.ScheduleConflictType
import com.example.data.model.SchoolStaffMember
import com.example.data.model.StaffRole
import com.example.data.model.TeacherUnavailability
import com.example.data.model.TeachingLoadItem
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakaAcademicEngineTest {

    @Test
    fun detectConflicts_findsTeacherClassAndRoomClashes() {
        val entries = listOf(
            MasterScheduleEntry("1", DayOfWeekId.SENIN, 1, "X-A", "Matematika", "Budi", "Lab 1", jpCount = 2),
            MasterScheduleEntry("2", DayOfWeekId.SENIN, 2, "X-B", "Fisika", "Budi", "Lab 2", jpCount = 1), // teacher clash
            MasterScheduleEntry("3", DayOfWeekId.SENIN, 1, "X-A", "Bahasa", "Sari", "R-1", jpCount = 1),    // class clash
            MasterScheduleEntry("4", DayOfWeekId.SENIN, 2, "X-C", "TIK", "Rudi", "Lab 1", jpCount = 1)       // room clash
        )
        val conflicts = WakaAcademicEngine.detectConflicts(entries)
        val types = conflicts.map { it.type }.toSet()
        assertTrue(ScheduleConflictType.TEACHER_CLASH in types)
        assertTrue(ScheduleConflictType.CLASS_CLASH in types)
        assertTrue(ScheduleConflictType.ROOM_CLASH in types)
    }

    @Test
    fun bellPeriodsForDay_respectsFridayAndRamadanPresets() {
        val snap = WakaAcademicSnapshot(
            bellStartHm = "07:00",
            lessonMinutes = 45,
            totalPeriods = 8,
            fridayStartHm = "07:00",
            fridayLessonMinutes = 35,
            fridayTotalPeriods = 5,
            ramadanModeEnabled = true,
            ramadanStartHm = "08:00",
            ramadanLessonMinutes = 30
        )
        val fridayLessons = WakaAcademicEngine.bellPeriodsForDay(DayOfWeekId.JUMAT, snap)
            .filter { it.type == BellPeriodType.PELAJARAN }
        assertEquals(5, fridayLessons.size)
        assertEquals("07:00", fridayLessons.first().startHm)

        val mondayRamadan = WakaAcademicEngine.bellPeriodsForDay(DayOfWeekId.SENIN, snap)
            .filter { it.type == BellPeriodType.PELAJARAN }
        assertEquals("08:00", mondayRamadan.first().startHm)
        assertEquals("08:30", mondayRamadan.first().endHm)
    }

    @Test
    fun solveTimetable_producesZeroClashesAndAvoidsUnavailability() {
        val snap = WakaAcademicSnapshot(
            fiveDayWeek = true,
            totalPeriods = 8,
            fridayTotalPeriods = 5,
            classesList = listOf("X-A", "X-B"),
            unavailabilities = listOf(
                TeacherUnavailability(teacherName = "Budi", day = DayOfWeekId.JUMAT, periodNumber = 0)
            )
        )
        val loads = listOf(
            TeachingLoadItem(teacherName = "Budi", subject = "Matematika", className = "X-A", totalJpPerWeek = 4, blockSize = 2),
            TeachingLoadItem(teacherName = "Budi", subject = "Matematika", className = "X-B", totalJpPerWeek = 4, blockSize = 2),
            TeachingLoadItem(teacherName = "Sari", subject = "Bahasa", className = "X-A", totalJpPerWeek = 4, blockSize = 2),
            TeachingLoadItem(teacherName = "Sari", subject = "Bahasa", className = "X-B", totalJpPerWeek = 4, blockSize = 2)
        )
        val result = WakaAcademicEngine.solveTimetable(loads, snap, keepExistingLocked = false)
        assertEquals(result.totalBlocks, result.placedBlocks)
        assertTrue(result.unplacedLoads.isEmpty())
        assertTrue(WakaAcademicEngine.detectConflicts(result.generatedEntries).isEmpty())
        assertFalse(result.generatedEntries.any { it.teacherName == "Budi" && it.day == DayOfWeekId.JUMAT })
    }

    @Test
    fun jtmStatus_classifiesUnderIdealAndOver() {
        assertEquals(JtmLoadStatus.UNDER, WakaAcademicEngine.jtmStatus(18, 24, 40))
        assertEquals(JtmLoadStatus.IDEAL, WakaAcademicEngine.jtmStatus(24, 24, 40))
        assertEquals(JtmLoadStatus.IDEAL, WakaAcademicEngine.jtmStatus(36, 24, 40))
        assertEquals(JtmLoadStatus.OVER, WakaAcademicEngine.jtmStatus(42, 24, 40))
    }

    @Test
    fun findFreeTeachersForSlot_excludesBusyAndAbsentTeacher() {
        val staff = listOf(
            SchoolStaffMember(id = "s1", name = "Budi", role = StaffRole.GURU_MAPEL, subjectOrUnit = "Matematika", phone = "0811"),
            SchoolStaffMember(id = "s2", name = "Sari", role = StaffRole.GURU_MAPEL, subjectOrUnit = "Matematika", phone = "0812"),
            SchoolStaffMember(id = "s3", name = "Rudi", role = StaffRole.GURU_MAPEL, subjectOrUnit = "TIK", phone = "0813")
        )
        val entries = listOf(
            MasterScheduleEntry("e1", DayOfWeekId.SELASA, 1, "X-A", "Matematika", "Budi", jpCount = 2),
            MasterScheduleEntry("e2", DayOfWeekId.SELASA, 1, "X-B", "TIK", "Rudi", jpCount = 2)
        )
        val matches = WakaAcademicEngine.findFreeTeachersForSlot(
            day = DayOfWeekId.SELASA,
            periodRange = 1..2,
            excludeTeacher = "Budi",
            targetSubject = "Matematika",
            staffList = staff,
            entries = entries
        )
        assertEquals(1, matches.size)
        assertEquals("Sari", matches.first().teacherName)
        assertTrue(matches.first().sameSubject)
    }
}
