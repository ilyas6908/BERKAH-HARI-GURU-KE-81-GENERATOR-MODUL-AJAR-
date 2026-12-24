package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BellPeriodType
import com.example.data.model.DayOfWeekId
import com.example.data.model.MasterScheduleEntry
import com.example.data.model.SchoolStaffMember
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingScheduleSlot
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExamFollowUpWhatsApp
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WakaAcademicScreen(
    snapshot: WakaAcademicSnapshot,
    staffList: List<SchoolStaffMember>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onUpdateSnapshot: (WakaAcademicSnapshot) -> Unit,
    onSyncToTeacherSchedule: (teacherName: String, slots: List<TeachingScheduleSlot>, totalJp: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDayFilter by remember { mutableStateOf(DayOfWeekId.SENIN) }
    var selectedClassFilter by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<MasterScheduleEntry?>(null) }

    // Bell settings drafts
    var startHm by remember(snapshot.bellStartHm) { mutableStateOf(snapshot.bellStartHm) }
    var lessonMin by remember(snapshot.lessonMinutes) { mutableStateOf(snapshot.lessonMinutes.toString()) }
    var totalP by remember(snapshot.totalPeriods) { mutableStateOf(snapshot.totalPeriods.toString()) }
    var brk1After by remember(snapshot.break1After) { mutableStateOf(snapshot.break1After.toString()) }
    var brk1Min by remember(snapshot.break1Minutes) { mutableStateOf(snapshot.break1Minutes.toString()) }
    var brk2After by remember(snapshot.break2After) { mutableStateOf(snapshot.break2After.toString()) }
    var brk2Min by remember(snapshot.break2Minutes) { mutableStateOf(snapshot.break2Minutes.toString()) }
    var fridayMin by remember(snapshot.fridayLessonMinutes) { mutableStateOf(snapshot.fridayLessonMinutes.toString()) }
    var includeCeremony by remember(snapshot.includeMondayCeremony) { mutableStateOf(snapshot.includeMondayCeremony) }
    var classesInput by remember(snapshot.classesList) { mutableStateOf(snapshot.classesList.joinToString(", ")) }

    val conflicts = remember(snapshot.entries) { WakaAcademicEngine.detectConflicts(snapshot.entries) }
    val jtmSummaries = remember(snapshot.entries, staffList) { WakaAcademicEngine.buildTeacherJtmSummaries(snapshot.entries, staffList) }

    val filteredEntries = remember(snapshot.entries, selectedDayFilter, selectedClassFilter) {
        snapshot.entries
            .filter { it.day == selectedDayFilter }
            .filter { selectedClassFilter.isBlank() || it.className.equals(selectedClassFilter, true) }
            .sortedWith(compareBy({ it.periodNumber }, { it.className }))
    }

    if (showAddDialog || editingEntry != null) {
        WakaScheduleEntryDialog(
            defaultDay = selectedDayFilter,
            totalPeriods = snapshot.totalPeriods,
            bellPeriods = snapshot.bellPeriods,
            classesList = snapshot.classesList,
            staffList = staffList,
            existingEntries = snapshot.entries,
            defaultTeacherName = profile.teacherName,
            editingEntry = editingEntry,
            onSave = { saved ->
                val updated = snapshot.entries.filterNot { it.id == saved.id } + saved
                val nextClasses = (snapshot.classesList + saved.className).distinct().sorted()
                val nextSnap = snapshot.copy(entries = updated, classesList = nextClasses)
                onUpdateSnapshot(nextSnap)
                // Auto-sync immediately if this entry belongs to active teacher profile!
                if (saved.teacherName.trim().equals(profile.teacherName.trim(), ignoreCase = true)) {
                    val synced = WakaAcademicEngine.syncToTeacherScheduleSlots(updated, nextSnap.bellPeriods, profile.teacherName)
                    val totalJp = updated.filter { it.teacherName.trim().equals(profile.teacherName.trim(), true) }.sumOf { it.jpCount }
                    onSyncToTeacherSchedule(profile.teacherName, synced, totalJp)
                }
                showAddDialog = false
                editingEntry = null
                Toast.makeText(context, "Jadwal disimpan (bebas bentrok)!", Toast.LENGTH_SHORT).show()
            },
            onDismiss = {
                showAddDialog = false
                editingEntry = null
            }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWide = maxWidth >= 820.dp
        LazyColumn(
            modifier = Modifier.widthIn(max = if (isWide) 1140.dp else 900.dp).fillMaxSize().testTag("waka_academic_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PoweredByHeaderBanner(
                    subtitle = "Waka Akademik & Kurikulum • ${profile.brandedAppName()}",
                    customLogo = schoolLogo
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("waka_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Waka Akademik", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text("Jam/Bel Sekolah • Jadwal Anti-Bentrok • Sinkron JTM Guru", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                    listOf("Atur Jam / Bel", "Jadwal Anti-Bentrok", "Sinkron Guru & JTM", "Ekspor & Cetak").forEachIndexed { idx, label ->
                        Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label, maxLines = 1) })
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Pengaturan Waktu / Jam Pelajaran", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(startHm, { startHm = it }, label = { Text("Mulai (JJ:MM)") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(lessonMin, { lessonMin = it.filter(Char::isDigit) }, label = { Text("Menit/JP") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(totalP, { totalP = it.filter(Char::isDigit) }, label = { Text("Total JP") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(brk1After, { brk1After = it.filter(Char::isDigit) }, label = { Text("Istirahat 1 stlh JP") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(brk1Min, { brk1Min = it.filter(Char::isDigit) }, label = { Text("Durasi (mnt)") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(brk2After, { brk2After = it.filter(Char::isDigit) }, label = { Text("Istirahat 2 stlh JP") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(brk2Min, { brk2Min = it.filter(Char::isDigit) }, label = { Text("Durasi (mnt)") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(fridayMin, { fridayMin = it.filter(Char::isDigit) }, label = { Text("Menit/JP Jumat") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(classesInput, { classesInput = it }, label = { Text("Daftar Kelas (koma)") }, singleLine = true, modifier = Modifier.weight(1.6f))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sertakan Upacara / Pembiasaan (30 mnt)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(checked = includeCeremony, onCheckedChange = { includeCeremony = it })
                                }
                                Button(
                                    onClick = {
                                        val sLesson = (lessonMin.toIntOrNull() ?: 40).coerceIn(25, 60)
                                        val sTotal = (totalP.toIntOrNull() ?: 8).coerceIn(4, 12)
                                        val b1a = brk1After.toIntOrNull() ?: 4
                                        val b1m = brk1Min.toIntOrNull() ?: 15
                                        val b2a = brk2After.toIntOrNull() ?: 6
                                        val b2m = brk2Min.toIntOrNull() ?: 15
                                        val fMin = (fridayMin.toIntOrNull() ?: 35).coerceIn(25, 60)
                                        val generated = WakaAcademicEngine.generateBellPeriods(
                                            startHm = startHm.trim().ifBlank { "07:00" },
                                            lessonMinutes = sLesson,
                                            totalPeriods = sTotal,
                                            break1After = b1a,
                                            break1Minutes = b1m,
                                            break2After = b2a,
                                            break2Minutes = b2m,
                                            includeMondayCeremony = includeCeremony
                                        )
                                        val clsList = classesInput.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
                                            .ifEmpty { listOf("VII-A", "VII-B", "VIII-A") }
                                        val next = snapshot.copy(
                                            bellStartHm = startHm.trim().ifBlank { "07:00" },
                                            lessonMinutes = sLesson,
                                            fridayLessonMinutes = fMin,
                                            totalPeriods = sTotal,
                                            break1After = b1a,
                                            break1Minutes = b1m,
                                            break2After = b2a,
                                            break2Minutes = b2m,
                                            includeMondayCeremony = includeCeremony,
                                            bellPeriods = generated,
                                            classesList = clsList
                                        )
                                        onUpdateSnapshot(next)
                                        Toast.makeText(context, "Jam pelajaran diperbarui (${generated.size} slot)!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("waka_generate_bell_btn")
                                ) { Text("Generate & Simpan Jam Pelajaran") }
                            }
                        }
                    }
                    items(snapshot.bellPeriods, key = { it.id }) { b ->
                        val bg = when (b.type) {
                            BellPeriodType.PELAJARAN -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            BellPeriodType.ISTIRAHAT -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                            BellPeriodType.UPACARA -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = bg, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(b.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                DocTypeBadge(text = b.timeRange)
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (conflicts.isEmpty()) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth().testTag("waka_conflict_banner")
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (conflicts.isEmpty()) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (conflicts.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (conflicts.isEmpty()) "Jadwal Aman — 0 Bentrok (${snapshot.entries.size} sesi)"
                                        else "Perhatian: ${conflicts.size} bentrok terdeteksi!",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    conflicts.take(2).forEach { c ->
                                        Text(c.message, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("waka_add_schedule_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Tambah Jadwal Pelajaran (Cek Bentrok Otomatis)")
                        }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DayOfWeekId.entries.forEach { d ->
                                FilterChip(
                                    selected = selectedDayFilter == d,
                                    onClick = { selectedDayFilter = d },
                                    label = { Text(d.shortLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedClassFilter.isBlank(),
                                onClick = { selectedClassFilter = "" },
                                label = { Text("Semua Kelas") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            snapshot.classesList.forEach { cls ->
                                FilterChip(
                                    selected = selectedClassFilter.equals(cls, true),
                                    onClick = { selectedClassFilter = cls },
                                    label = { Text(cls) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    if (filteredEntries.isEmpty()) {
                        item {
                            Text(
                                "Belum ada jadwal pada hari ${selectedDayFilter.label}. Ketuk tombol Tambah Jadwal di atas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(filteredEntries, key = { it.id }) { e ->
                            val endP = e.periodNumber + e.jpCount - 1
                            val tStart = snapshot.bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == e.periodNumber }?.startHm
                            val tEnd = snapshot.bellPeriods.firstOrNull { it.type == BellPeriodType.PELAJARAN && it.periodNumber == endP }?.endHm
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${e.className} • ${e.subject} (${e.jpCount} JP)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("Jam ${e.periodNumber}${if (e.jpCount > 1) "–$endP" else ""} (${tStart ?: "?"}–${tEnd ?: "?"}) • ${e.teacherName}${if (e.room.isNotBlank()) " • ${e.room}" else ""}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { editingEntry = e }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit jadwal")
                                    }
                                    IconButton(onClick = {
                                        onUpdateSnapshot(snapshot.copy(entries = snapshot.entries.filterNot { it.id == e.id }))
                                    }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus jadwal")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DocTypeBadge(text = "SINKRON OTOMATIS JADWAL GURU")
                                Text("Total Guru Terjadwal: ${jtmSummaries.size} • Total JP: ${snapshot.entries.sumOf { it.jpCount }} JP", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Ketuk 'Sinkron' pada guru yang sesuai untuk langsung mengisi menu Jadwal & Presensi Harian lengkap dengan jam belajar dan JTM.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (jtmSummaries.isEmpty()) {
                        item { Text("Tambahkan jadwal pelajaran terlebih dahulu untuk melihat rekap JTM guru.", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(jtmSummaries, key = { it.teacherName }) { sum ->
                            Surface(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(sum.teacherName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                        DocTypeBadge(text = "${sum.totalJp} JP / MGG")
                                    }
                                    Text("Mapel: ${sum.subjects.joinToString(", ")} • Kelas: ${sum.classes.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                val synced = WakaAcademicEngine.syncToTeacherScheduleSlots(snapshot.entries, snapshot.bellPeriods, sum.teacherName)
                                                onSyncToTeacherSchedule(sum.teacherName, synced, sum.totalJp)
                                                onUpdateSnapshot(snapshot.copy(lastSyncedTeacherName = sum.teacherName, lastSyncedAtMillis = System.currentTimeMillis()))
                                                Toast.makeText(context, "${sum.totalJp} JP (${synced.size} sesi) disinkron ke Jadwal Guru!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("waka_sync_teacher_btn")
                                        ) {
                                            Icon(Icons.Filled.Sync, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Sinkron Jadwal", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val msg = WakaAcademicEngine.buildTeacherWhatsAppMessage(
                                                    schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
                                                    summary = sum,
                                                    entries = snapshot.entries,
                                                    bellPeriods = snapshot.bellPeriods
                                                )
                                                ExamFollowUpWhatsApp.sendOrShare(context, msg, sum.phone)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("WA")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Cetak & Bagikan Jadwal Induk Sekolah", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Button(
                                    onClick = {
                                        val md = WakaAcademicEngine.buildMasterTimetableMarkdown(
                                            schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
                                            bellPeriods = snapshot.bellPeriods,
                                            entries = snapshot.entries,
                                            jtmSummaries = jtmSummaries
                                        )
                                        DocumentExporter.printMarkdownDocumentPdf(
                                            context = context,
                                            title = "Jadwal Pelajaran Resmi ${profile.schoolName}",
                                            docTypeLabel = "Waka Akademik",
                                            metadataRows = listOf("Sekolah" to profile.schoolName, "Total Sesi" to "${snapshot.entries.size}", "Bentrok" to "${conflicts.size}"),
                                            markdown = md,
                                            profile = profile,
                                            qrVerificationPayload = "SIMSEKOLAH|ARSIP:JADWAL|TA:${profile.academicYear}|NPSN:${profile.schoolNpsn}",
                                            qrVerificationLabel = "Verifikasi Jadwal Resmi: ${profile.schoolName}"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("waka_export_pdf_btn")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Cetak PDF Jadwal & Rekap JTM")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val md = WakaAcademicEngine.buildMasterTimetableMarkdown(
                                            schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
                                            bellPeriods = snapshot.bellPeriods,
                                            entries = snapshot.entries,
                                            jtmSummaries = jtmSummaries
                                        )
                                        DocumentExporter.shareText(context, "Jadwal Pelajaran ${profile.schoolName}", md)
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Bagikan Teks Jadwal") }
                            }
                        }
                    }
                }
            }

            item { PoweredByFooter() }
        }
    }
}
