package com.example

import com.example.data.model.DataHealthChecker
import com.example.data.model.DataHealthSeverity
import com.example.data.model.DayOfWeekId
import com.example.data.model.GradebookEntry
import com.example.data.model.MasterScheduleEntry
import com.example.data.model.SchoolStaffMember
import com.example.data.model.StaffRole
import com.example.data.model.StudentMasterRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DataHealthCheckerTest {

    @Test
    fun analyze_cleanDataReturns100Percent() {
        val students = listOf(
            StudentMasterRecord("1", "Andi", nis = "101", nisn = "001", className = "X-A", birthDateIso = "2010-01-01", parentPhone = "08111"),
            StudentMasterRecord("2", "Bela", nis = "102", nisn = "002", className = "X-A", birthDateIso = "2010-02-02", parentPhone = "08112")
        )
        val staff = listOf(
            SchoolStaffMember("s1", "Budi", nipOrNuptk = "1980", role = StaffRole.GURU_MAPEL, phone = "08123")
        )
        val grades = listOf(
            GradebookEntry("g1", "Andi", className = "X-A", subject = "Matematika", formativeScore = 85.0)
        )
        val sched = listOf(
            MasterScheduleEntry("e1", DayOfWeekId.SENIN, 1, "X-A", "Matematika", "Budi", room = "R-1", jpCount = 2)
        )
        val report = DataHealthChecker.analyze(students, staff, grades, sched)
        assertEquals(100, report.healthPercent)
        assertTrue(report.issues.isEmpty())
    }

    @Test
    fun analyze_detectsDuplicatesAndMissingContacts() {
        val students = listOf(
            StudentMasterRecord("1", "Andi", nis = "101", nisn = "001", className = "", birthDateIso = "", parentPhone = ""),
            StudentMasterRecord("2", "Bela", nis = "101", nisn = "002", className = "X-A", birthDateIso = "2010-02-02", parentPhone = "08112")
        )
        val staff = listOf(
            SchoolStaffMember("s1", "Budi", nipOrNuptk = "1980", role = StaffRole.GURU_MAPEL, phone = ""),
            SchoolStaffMember("s2", "Sari", nipOrNuptk = "1980", role = StaffRole.GURU_MAPEL, phone = "08124")
        )
        val report = DataHealthChecker.analyze(students, staff, emptyList(), emptyList())
        assertTrue(report.criticalCount >= 3) // dup NIS, missing class, dup NIP
        assertTrue(report.issues.any { it.title.contains("NIS Ganda") && it.severity == DataHealthSeverity.CRITICAL })
        assertTrue(report.issues.any { it.title.contains("NIP/NUPTK Ganda") })
        assertTrue(report.healthPercent < 70)
    }
}
