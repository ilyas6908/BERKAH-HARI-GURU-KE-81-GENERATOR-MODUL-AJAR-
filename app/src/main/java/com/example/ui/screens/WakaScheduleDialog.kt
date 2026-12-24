package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BellPeriodConfig
import com.example.data.model.DayOfWeekId
import com.example.data.model.MasterScheduleEntry
import com.example.data.model.SchoolStaffMember
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WakaScheduleEntryDialog(
    defaultDay: DayOfWeekId,
    snapshot: WakaAcademicSnapshot,
    staffList: List<SchoolStaffMember>,
    defaultTeacherName: String,
    editingEntry: MasterScheduleEntry? = null,
    onSave: (MasterScheduleEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val classesList = snapshot.classesList
    val existingEntries = snapshot.entries
    var day by remember(editingEntry) { mutableStateOf(editingEntry?.day ?: defaultDay) }
    var periodStart by remember(editingEntry) { mutableIntStateOf(editingEntry?.periodNumber ?: 1) }
    var jpCount by remember(editingEntry) { mutableIntStateOf(editingEntry?.jpCount ?: 2) }
    var className by remember(editingEntry) { mutableStateOf(editingEntry?.className ?: classesList.firstOrNull().orEmpty().ifBlank { "VII-A" }) }
    var subject by remember(editingEntry) { mutableStateOf(editingEntry?.subject ?: "") }
    var teacherName by remember(editingEntry) { mutableStateOf(editingEntry?.teacherName ?: defaultTeacherName) }
    var room by remember(editingEntry) { mutableStateOf(editingEntry?.room ?: "") }
    var locked by remember(editingEntry) { mutableStateOf(editingEntry?.locked ?: false) }

    val totalPeriods = WakaAcademicEngine.maxPeriodsForDay(day, snapshot)
    val bellPeriods = WakaAcademicEngine.bellPeriodsForDay(day, snapshot)

    val probeId = editingEntry?.id ?: "__new__"
    val candidate = remember(probeId, day, periodStart, jpCount, className, subject, teacherName, room, locked) {
        MasterScheduleEntry(
            id = probeId,
            day = day,
            periodNumber = periodStart.coerceIn(1, totalPeriods),
            className = className.trim(),
            subject = subject.trim().ifBlank { "Mata Pelajaran" },
            teacherName = teacherName.trim(),
            room = room.trim(),
            jpCount = jpCount,
            locked = locked
        )
    }
    val liveConflicts = remember(candidate, existingEntries) {
        WakaAcademicEngine.conflictsForCandidate(candidate, existingEntries)
    }
    val freeSuggestions = remember(day, className, teacherName, room, jpCount, totalPeriods, existingEntries) {
        if (liveConflicts.isEmpty()) emptyList()
        else WakaAcademicEngine.suggestFreePeriods(
            day = day,
            className = className,
            teacherName = teacherName,
            room = room,
            jpCount = jpCount,
            totalPeriods = totalPeriods,
            existing = existingEntries.filterNot { it.id == probeId }
        )
    }
    val teachingStaff = remember(staffList) {
        staffList.map { it.name }.filter { it.isNotBlank() }.distinct().take(10)
    }
    val endPeriod = (periodStart + jpCount - 1).coerceAtMost(totalPeriods)
    val startTimeRange = WakaAcademicEngine.timeRangeForPeriod(bellPeriods, periodStart)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (editingEntry == null) "Tambah Jadwal Anti-Bentrok" else "Edit Jadwal") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Hari:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeekId.entries.forEach { d ->
                        FilterChip(
                            selected = day == d,
                            onClick = { day = d },
                            label = { Text(d.shortLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text("Mulai Jam ke- ($startTimeRange) & Durasi JP:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..totalPeriods.coerceAtLeast(4)).forEach { p ->
                        FilterChip(
                            selected = periodStart == p,
                            onClick = { periodStart = p },
                            label = { Text("$p") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 4).forEach { j ->
                        FilterChip(
                            selected = jpCount == j,
                            onClick = { jpCount = j },
                            label = { Text("$j JP") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                if (classesList.isNotEmpty()) {
                    Text("Pilih Kelas:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        classesList.take(8).forEach { cls ->
                            FilterChip(
                                selected = className.equals(cls, true),
                                onClick = { className = cls },
                                label = { Text(cls) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(className, { className = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(subject, { subject = it }, label = { Text("Mata Pelajaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (teachingStaff.isNotEmpty()) {
                    Text("Pilih Guru (Direktori GTK):", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        teachingStaff.forEach { nm ->
                            FilterChip(
                                selected = teacherName.equals(nm, true),
                                onClick = {
                                    teacherName = nm
                                    val found = staffList.firstOrNull { it.name.equals(nm, true) }
                                    if (found != null && subject.isBlank() && found.subjectOrUnit.isNotBlank()) {
                                        subject = found.subjectOrUnit
                                    }
                                },
                                label = { Text(nm.substringBefore(",")) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(teacherName, { teacherName = it }, label = { Text("Nama Guru Pengampu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(room, { room = it }, label = { Text("Ruang / Lab (opsional, dicek bentrok)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Kunci slot (tidak diubah Auto-Solver)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = locked, onCheckedChange = { locked = it })
                }

                val isSafe = liveConflicts.isEmpty()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSafe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, if (isSafe) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (isSafe) "✓ Bebas Bentrok (${day.label}, Jam $periodStart–$endPeriod)"
                            else "⚠ Terdeteksi ${liveConflicts.size} Bentrok:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        liveConflicts.forEach { c ->
                            Text("• ${c.message}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (freeSuggestions.isNotEmpty()) {
                            Text("Saran jam kosong hari ${day.label}:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                freeSuggestions.take(5).forEach { sp ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { periodStart = sp },
                                        label = { Text("Jam $sp") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = candidate.copy(id = editingEntry?.id ?: "ms_${System.currentTimeMillis()}")
                    onSave(saved)
                },
                enabled = liveConflicts.isEmpty() && className.isNotBlank() && teacherName.isNotBlank() && subject.isNotBlank(),
                modifier = Modifier.testTag("waka_save_schedule_btn")
            ) { Text("Simpan Jadwal") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
