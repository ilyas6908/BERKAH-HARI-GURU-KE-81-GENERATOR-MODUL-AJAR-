package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AutoSolveResult
import com.example.data.model.DayOfWeekId
import com.example.data.model.SchoolStaffMember
import com.example.data.model.SubstituteTeacherRecord
import com.example.data.model.TeacherJtmSummary
import com.example.data.model.TeacherUnavailability
import com.example.data.model.TeachingLoadItem
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.ExamFollowUpWhatsApp
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.wakaAutoSolverItems(
    snapshot: WakaAcademicSnapshot,
    staffList: List<SchoolStaffMember>,
    onAuditLog: (String, String) -> Unit = { _, _ -> },
    onEditLoad: (TeachingLoadItem) -> Unit = {},
    onUpdateSnapshot: (WakaAcademicSnapshot) -> Unit
) {
    item {
        WakaAutoSolverHeaderCard(
            snapshot = snapshot,
            staffList = staffList,
            onAuditLog = onAuditLog,
            onUpdateSnapshot = onUpdateSnapshot
        )
    }
    if (snapshot.teachingLoads.isEmpty()) {
        item {
            Text(
                "Belum ada daftar beban mengajar. Tambah beban guru–kelas–mapel di atas atau tarik otomatis dari jadwal yang sudah ada.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        items(snapshot.teachingLoads, key = { it.id }) { load ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${load.className} • ${load.subject} (${load.totalJpPerWeek} JP/mgg)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "${load.teacherName} • Blok ${load.blockSize} JP${if (load.preferredRoom.isNotBlank()) " • Ruang ${load.preferredRoom}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onEditLoad(load) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit beban ajar")
                    }
                    IconButton(onClick = {
                        onUpdateSnapshot(snapshot.copy(teachingLoads = snapshot.teachingLoads.filterNot { it.id == load.id }))
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus beban ajar")
                    }
                }
            }
        }
    }
    item {
        WakaTeacherUnavailabilityCard(
            snapshot = snapshot,
            staffList = staffList,
            onUpdateSnapshot = onUpdateSnapshot
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WakaTeacherUnavailabilityCard(
    snapshot: WakaAcademicSnapshot,
    staffList: List<SchoolStaffMember>,
    onUpdateSnapshot: (WakaAcademicSnapshot) -> Unit
) {
    val context = LocalContext.current
    var uaTeacher by remember { mutableStateOf(staffList.firstOrNull()?.name.orEmpty()) }
    var uaDay by remember { mutableStateOf(DayOfWeekId.JUMAT) }
    var uaPeriod by remember { mutableStateOf("0") } // 0 = seharian

    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().testTag("waka_unavailability_card")) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DocTypeBadge(text = "PREFERENSI KETERSEDIAAN GURU")
            Text("Hari / Jam Tidak Tersedia (Dihindari Auto-Solver)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            OutlinedTextField(uaTeacher, { uaTeacher = it }, label = { Text("Nama Guru") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WakaAcademicEngine.activeDays(snapshot).forEach { d ->
                    FilterChip(selected = uaDay == d, onClick = { uaDay = d }, label = { Text(d.shortLabel) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(uaPeriod, { uaPeriod = it.filter(Char::isDigit).take(2) }, label = { Text("Jam (0 = Seharian)") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        if (uaTeacher.isBlank()) {
                            Toast.makeText(context, "Isi nama guru.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val rec = TeacherUnavailability(
                            teacherName = uaTeacher.trim(),
                            day = uaDay,
                            periodNumber = (uaPeriod.toIntOrNull() ?: 0).coerceIn(0, 12)
                        )
                        onUpdateSnapshot(snapshot.copy(unavailabilities = snapshot.unavailabilities + rec))
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Tambah") }
            }
            snapshot.unavailabilities.forEach { u ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${u.teacherName} • ${u.day.label} (${if (u.periodNumber == 0) "Seharian" else "Jam ke-${u.periodNumber}"})",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        onUpdateSnapshot(snapshot.copy(unavailabilities = snapshot.unavailabilities.filterNot { it.id == u.id }))
                    }) { Icon(Icons.Filled.Delete, contentDescription = "Hapus batasan") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WakaAutoSolverHeaderCard(
    snapshot: WakaAcademicSnapshot,
    staffList: List<SchoolStaffMember>,
    onAuditLog: (String, String) -> Unit,
    onUpdateSnapshot: (WakaAcademicSnapshot) -> Unit
) {
    val context = LocalContext.current
    var teacher by remember { mutableStateOf(staffList.firstOrNull()?.name.orEmpty()) }
    var subject by remember { mutableStateOf("") }
    var className by remember { mutableStateOf(snapshot.classesList.firstOrNull().orEmpty()) }
    var totalJp by remember { mutableStateOf("4") }
    var blockSize by remember { mutableStateOf(2) }
    var room by remember { mutableStateOf("") }
    var keepLocked by remember { mutableStateOf(true) }
    var lastResult by remember { mutableStateOf<AutoSolveResult?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Generator Jadwal Otomatis (Auto-Solver)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text(
                    "Masukkan beban mengajar per minggu (mis. 4 JP, blok 2 JP). Solver akan menyusun jadwal anti-bentrok otomatis dan menyebar mapel ke hari berbeda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(teacher, { teacher = it }, label = { Text("Nama Guru") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (staffList.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        staffList.take(8).forEach { s ->
                            FilterChip(
                                selected = teacher.equals(s.name, true),
                                onClick = {
                                    teacher = s.name
                                    if (subject.isBlank() && s.subjectOrUnit.isNotBlank()) subject = s.subjectOrUnit
                                },
                                label = { Text(s.name.substringBefore(" "), maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("Mapel") }, singleLine = true, modifier = Modifier.weight(1.3f))
                    OutlinedTextField(className, { className = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(0.9f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(totalJp, { totalJp = it.filter(Char::isDigit) }, label = { Text("JP/Mgg") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(room, { room = it }, label = { Text("Ruang/Lab (opsional)") }, singleLine = true, modifier = Modifier.weight(1.2f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ukuran Blok:", style = MaterialTheme.typography.labelMedium)
                    listOf(1, 2, 3).forEach { sz ->
                        FilterChip(
                            selected = blockSize == sz,
                            onClick = { blockSize = sz },
                            label = { Text("$sz JP") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (teacher.isBlank() || subject.isBlank() || className.isBlank()) {
                                Toast.makeText(context, "Lengkapi Guru, Mapel & Kelas.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val item = TeachingLoadItem(
                                teacherName = teacher.trim(),
                                subject = subject.trim(),
                                className = className.trim(),
                                totalJpPerWeek = (totalJp.toIntOrNull() ?: 2).coerceIn(1, 20),
                                blockSize = blockSize,
                                preferredRoom = room.trim()
                            )
                            val nextClasses = (snapshot.classesList + item.className).distinct().sorted()
                            onUpdateSnapshot(snapshot.copy(teachingLoads = snapshot.teachingLoads + item, classesList = nextClasses))
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("waka_add_load_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Tambah Beban", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            if (snapshot.entries.isEmpty()) {
                                Toast.makeText(context, "Belum ada jadwal untuk ditarik.", Toast.LENGTH_SHORT).show()
                                return@OutlinedButton
                            }
                            val pulled = snapshot.entries
                                .groupBy { "${it.teacherName.lowercase()}|${it.subject.lowercase()}|${it.className.lowercase()}" }
                                .values
                                .map { grp ->
                                    val f = grp.first()
                                    TeachingLoadItem(
                                        teacherName = f.teacherName,
                                        subject = f.subject,
                                        className = f.className,
                                        totalJpPerWeek = grp.sumOf { it.jpCount },
                                        blockSize = f.jpCount.coerceIn(1, 3),
                                        preferredRoom = f.room
                                    )
                                }
                            onUpdateSnapshot(snapshot.copy(teachingLoads = pulled))
                            Toast.makeText(context, "${pulled.size} beban ajar ditarik dari jadwal.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Tarik Jadwal", maxLines = 1) }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Total Beban: ${snapshot.teachingLoads.size} paket • ${snapshot.teachingLoads.sumOf { it.totalJpPerWeek }} JP", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Pertahankan jadwal yang dikunci (lock)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = keepLocked, onCheckedChange = { keepLocked = it })
                }
                Button(
                    onClick = {
                        if (snapshot.teachingLoads.isEmpty()) {
                            Toast.makeText(context, "Tambahkan beban mengajar terlebih dahulu.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val res = WakaAcademicEngine.solveTimetable(snapshot.teachingLoads, snapshot, keepLocked)
                        lastResult = res
                        onUpdateSnapshot(snapshot.copy(entries = res.generatedEntries))
                        onAuditLog("Jalankan Auto-Solver", "${res.placedBlocks}/${res.totalBlocks} blok ditempatkan (kunci=$keepLocked)")
                        Toast.makeText(context, "Auto-Solver selesai: ${res.placedBlocks}/${res.totalBlocks} blok ditempatkan!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("waka_run_solver_btn")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Generate Jadwal Anti-Bentrok")
                }
                lastResult?.let { res ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (res.unplacedLoads.isEmpty()) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    if (res.unplacedLoads.isEmpty()) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (res.unplacedLoads.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                Text("${res.placedBlocks}/${res.totalBlocks} blok sukses • 0 bentrok", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                            if (res.unplacedLoads.isNotEmpty()) {
                                Text("Belum muat (tambah JP/hari atau kecilkan blok):", style = MaterialTheme.typography.labelSmall)
                                res.unplacedLoads.take(4).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WakaSubstituteFinderCard(
    snapshot: WakaAcademicSnapshot,
    staffList: List<SchoolStaffMember>,
    jtmSummaries: List<TeacherJtmSummary>,
    schoolName: String,
    onAddSubstitute: (SubstituteTeacherRecord) -> Unit
) {
    val context = LocalContext.current
    var selectedDay by remember { mutableStateOf(DayOfWeekId.SENIN) }
    var absentTeacher by remember(jtmSummaries) { mutableStateOf(jtmSummaries.firstOrNull()?.teacherName.orEmpty()) }
    var reason by remember { mutableStateOf("Izin / Dinas Luar") }

    val affectedEntries = remember(snapshot.entries, selectedDay, absentTeacher) {
        if (absentTeacher.isBlank()) emptyList()
        else snapshot.entries
            .filter { it.day == selectedDay && it.teacherName.equals(absentTeacher, true) }
            .sortedBy { it.periodNumber }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("waka_substitute_finder_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.PersonOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column(modifier = Modifier.weight(1f)) {
                    DocTypeBadge(text = "DETEKSI GURU IZIN")
                    Text("Cari Guru Kosong & Tugaskan Pengganti", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WakaAcademicEngine.activeDays(snapshot).forEach { d ->
                    FilterChip(
                        selected = selectedDay == d,
                        onClick = { selectedDay = d },
                        label = { Text(d.shortLabel) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            if (jtmSummaries.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    jtmSummaries.take(8).forEach { s ->
                        FilterChip(
                            selected = absentTeacher.equals(s.teacherName, true),
                            onClick = { absentTeacher = s.teacherName },
                            label = { Text(s.teacherName.substringBefore(" "), maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            OutlinedTextField(reason, { reason = it }, label = { Text("Alasan Izin / Cuti") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            if (affectedEntries.isEmpty()) {
                Text(
                    if (absentTeacher.isBlank()) "Pilih guru yang berhalangan hadir."
                    else "$absentTeacher tidak memiliki jam mengajar pada hari ${selectedDay.label}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                affectedEntries.forEach { e ->
                    val range = WakaAcademicEngine.expandedPeriods(e)
                    val endP = e.periodNumber + e.jpCount - 1
                    val pLabel = if (e.jpCount > 1) "Jam ${e.periodNumber}–$endP" else "Jam ${e.periodNumber}"
                    val timeRange = WakaAcademicEngine.timeRangeForEntry(e, snapshot)
                    val freeTeachers = remember(e, snapshot.entries, staffList) {
                        WakaAcademicEngine.findFreeTeachersForSlot(
                            day = e.day,
                            periodRange = range,
                            excludeTeacher = e.teacherName,
                            targetSubject = e.subject,
                            staffList = staffList,
                            entries = snapshot.entries
                        )
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${e.className} • ${e.subject} ($pLabel, $timeRange)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            if (freeTeachers.isEmpty()) {
                                Text("Semua guru sedang mengajar di jam ini.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("Guru Kosong Tersedia:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    freeTeachers.take(4).forEach { ft ->
                                        OutlinedButton(
                                            onClick = {
                                                val rec = SubstituteTeacherRecord(
                                                    id = "sub_${UUID.randomUUID().toString().take(8)}",
                                                    dateIso = CalendarDateUtils.todayIso(),
                                                    absentTeacher = absentTeacher,
                                                    reason = reason.ifBlank { "Izin" },
                                                    dayLabel = e.day.label,
                                                    periodLabel = "$pLabel ($timeRange)",
                                                    subject = e.subject,
                                                    className = e.className,
                                                    substituteTeacher = ft.teacherName,
                                                    jpCount = e.jpCount,
                                                    notifiedWa = ft.phone.isNotBlank()
                                                )
                                                onAddSubstitute(rec)
                                                Toast.makeText(context, "${ft.teacherName} ditugaskan ke ${e.className}!", Toast.LENGTH_SHORT).show()
                                                val msg = "*PENUGASAN GURU PENGGANTI — $schoolName*\n" +
                                                    "Yth. ${ft.teacherName}, mohon kesediaannya menggantikan *${absentTeacher}* (${reason}).\n" +
                                                    "• Hari/Jam: ${e.day.label}, $pLabel ($timeRange)\n" +
                                                    "• Kelas/Mapel: ${e.className} — ${e.subject} (${e.jpCount} JP)\nTerima kasih."
                                                ExamFollowUpWhatsApp.sendOrShare(context, msg, ft.phone)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (ft.sameSubject) "★ ${ft.teacherName.substringBefore(" ")}" else ft.teacherName.substringBefore(" "), maxLines = 1)
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "WA")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
