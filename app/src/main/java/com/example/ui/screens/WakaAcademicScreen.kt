package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AppPortalRole
import com.example.data.model.BellPeriodType
import com.example.data.model.BellPresetMode
import com.example.data.model.DayOfWeekId
import com.example.data.model.JtmLoadStatus
import com.example.data.model.MasterScheduleEntry
import com.example.data.model.SchoolStaffMember
import com.example.data.model.SubstituteTeacherRecord
import com.example.data.model.TeacherProfile
import com.example.data.model.TeacherUnavailability
import com.example.data.model.TeachingJournalItem
import com.example.data.model.TeachingLoadItem
import com.example.data.model.TeachingScheduleSlot
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import com.example.data.model.WakaScheduleImporter
import com.example.data.repository.SchoolCloudSyncRepository
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExamFollowUpWhatsApp
import com.example.ui.components.ExcelXlsxExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.components.TimetableCardExporter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WakaAcademicScreen(
    snapshot: WakaAcademicSnapshot,
    staffList: List<SchoolStaffMember>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onUpdateSnapshot: (WakaAcademicSnapshot) -> Unit,
    onSyncToTeacherSchedule: (teacherName: String, slots: List<TeachingScheduleSlot>, totalJp: Int) -> Unit,
    onAddSubstitute: (SubstituteTeacherRecord) -> Unit = {},
    journals: List<TeachingJournalItem> = emptyList(),
    linkedSchoolCode: String = "",
    schoolCloudRepo: SchoolCloudSyncRepository? = null,
    userId: String = "",
    activePortalRole: AppPortalRole = AppPortalRole.GURU,
    realtimeSyncEnabled: Boolean = false,
    onToggleRealtimeSync: (Boolean) -> Unit = {},
    onAuditLog: (String, String) -> Unit = { _, _ -> },
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val isReadOnly = activePortalRole == AppPortalRole.SISWA_ORTU
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var previewPreset by remember { mutableStateOf(BellPresetMode.NORMAL) }
    var selectedDayFilter by remember { mutableStateOf(DayOfWeekId.SENIN) }
    var selectedClassFilter by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<MasterScheduleEntry?>(null) }
    var editingLoad by remember { mutableStateOf<TeachingLoadItem?>(null) }

    // Normal & per-day bell drafts
    var startHm by remember(snapshot.bellStartHm) { mutableStateOf(snapshot.bellStartHm) }
    var lessonMin by remember(snapshot.lessonMinutes) { mutableStateOf(snapshot.lessonMinutes.toString()) }
    var totalP by remember(snapshot.totalPeriods) { mutableStateOf(snapshot.totalPeriods.toString()) }
    var brk1After by remember(snapshot.break1After) { mutableStateOf(snapshot.break1After.toString()) }
    var brk1Min by remember(snapshot.break1Minutes) { mutableStateOf(snapshot.break1Minutes.toString()) }
    var brk2After by remember(snapshot.break2After) { mutableStateOf(snapshot.break2After.toString()) }
    var brk2Min by remember(snapshot.break2Minutes) { mutableStateOf(snapshot.break2Minutes.toString()) }
    var includeCeremony by remember(snapshot.includeMondayCeremony) { mutableStateOf(snapshot.includeMondayCeremony) }
    var fiveDayWeek by remember(snapshot.fiveDayWeek) { mutableStateOf(snapshot.fiveDayWeek) }

    // Friday preset
    var fridayStart by remember(snapshot.fridayStartHm) { mutableStateOf(snapshot.fridayStartHm) }
    var fridayMin by remember(snapshot.fridayLessonMinutes) { mutableStateOf(snapshot.fridayLessonMinutes.toString()) }
    var fridayTotalP by remember(snapshot.fridayTotalPeriods) { mutableStateOf(snapshot.fridayTotalPeriods.toString()) }
    var fridayBrkAfter by remember(snapshot.fridayBreakAfter) { mutableStateOf(snapshot.fridayBreakAfter.toString()) }
    var fridayBrkMin by remember(snapshot.fridayBreakMinutes) { mutableStateOf(snapshot.fridayBreakMinutes.toString()) }

    // Saturday preset
    var saturdayStart by remember(snapshot.saturdayStartHm) { mutableStateOf(snapshot.saturdayStartHm) }
    var saturdayMin by remember(snapshot.saturdayLessonMinutes) { mutableStateOf(snapshot.saturdayLessonMinutes.toString()) }
    var saturdayTotalP by remember(snapshot.saturdayTotalPeriods) { mutableStateOf(snapshot.saturdayTotalPeriods.toString()) }
    var saturdayBrkAfter by remember(snapshot.saturdayBreakAfter) { mutableStateOf(snapshot.saturdayBreakAfter.toString()) }
    var saturdayBrkMin by remember(snapshot.saturdayBreakMinutes) { mutableStateOf(snapshot.saturdayBreakMinutes.toString()) }

    // Ramadan preset
    var ramadanEnabled by remember(snapshot.ramadanModeEnabled) { mutableStateOf(snapshot.ramadanModeEnabled) }
    var ramadanStart by remember(snapshot.ramadanStartHm) { mutableStateOf(snapshot.ramadanStartHm) }
    var ramadanMin by remember(snapshot.ramadanLessonMinutes) { mutableStateOf(snapshot.ramadanLessonMinutes.toString()) }
    var ramadanBrkMin by remember(snapshot.ramadanBreakMinutes) { mutableStateOf(snapshot.ramadanBreakMinutes.toString()) }

    var classesInput by remember(snapshot.classesList) { mutableStateOf(snapshot.classesList.joinToString(", ")) }
    var minJtmInput by remember(snapshot.minJtmWarning) { mutableStateOf(snapshot.minJtmWarning.toString()) }
    var maxJtmInput by remember(snapshot.maxJtmWarning) { mutableStateOf(snapshot.maxJtmWarning.toString()) }
    var skNumberInput by remember(snapshot.skNumber) { mutableStateOf(snapshot.skNumber) }
    var skDateInput by remember { mutableStateOf(CalendarDateUtils.todayIso()) }

    val conflicts = remember(snapshot.entries) { WakaAcademicEngine.detectConflicts(snapshot.entries) }
    val jtmSummaries = remember(snapshot.entries, staffList) { WakaAcademicEngine.buildTeacherJtmSummaries(snapshot.entries, staffList) }
    val activeDays = remember(snapshot.fiveDayWeek) { WakaAcademicEngine.activeDays(snapshot) }
    val previewBells = remember(snapshot, previewPreset) { WakaAcademicEngine.bellPeriodsForPreset(snapshot, previewPreset) }

    val filteredEntries = remember(snapshot.entries, selectedDayFilter, selectedClassFilter) {
        snapshot.entries
            .filter { it.day == selectedDayFilter }
            .filter { selectedClassFilter.isBlank() || it.className.equals(selectedClassFilter, true) }
            .sortedWith(compareBy({ it.periodNumber }, { it.className }))
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            val name = uri.lastPathSegment.orEmpty()
            val res = WakaScheduleImporter.parseBytes(bytes, name)
            if (res.entries.isEmpty()) {
                Toast.makeText(context, res.warning.ifBlank { "Impor gagal." }, Toast.LENGTH_LONG).show()
            } else {
                val merged = snapshot.entries + res.entries
                val nextClasses = (snapshot.classesList + res.entries.map { it.className }).distinct().sorted()
                val nextSnap = snapshot.copy(entries = merged, classesList = nextClasses)
                onUpdateSnapshot(nextSnap)
                val clashCount = WakaAcademicEngine.detectConflicts(merged).size
                Toast.makeText(context, "Berhasil impor ${res.entries.size} sesi (${res.formatLabel}) • Dilewati: ${res.skippedCount} • Bentrok: $clashCount", Toast.LENGTH_LONG).show()
            }
        }.onFailure { err ->
            Toast.makeText(context, "Gagal membaca file: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    if (showAddDialog || editingEntry != null) {
        WakaScheduleEntryDialog(
            defaultDay = selectedDayFilter,
            snapshot = snapshot,
            staffList = staffList,
            defaultTeacherName = profile.teacherName,
            editingEntry = editingEntry,
            onSave = { saved ->
                val updated = snapshot.entries.filterNot { it.id == saved.id } + saved
                val nextClasses = (snapshot.classesList + saved.className).distinct().sorted()
                val nextSnap = snapshot.copy(entries = updated, classesList = nextClasses)
                onUpdateSnapshot(nextSnap)
                if (saved.teacherName.trim().equals(profile.teacherName.trim(), ignoreCase = true)) {
                    val synced = WakaAcademicEngine.syncToTeacherScheduleSlots(updated, nextSnap, profile.teacherName)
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

    editingLoad?.let { loadTarget ->
        var lTeacher by remember(loadTarget) { mutableStateOf(loadTarget.teacherName) }
        var lSubject by remember(loadTarget) { mutableStateOf(loadTarget.subject) }
        var lClass by remember(loadTarget) { mutableStateOf(loadTarget.className) }
        var lTotalJp by remember(loadTarget) { mutableStateOf(loadTarget.totalJpPerWeek.toString()) }
        var lBlock by remember(loadTarget) { mutableIntStateOf(loadTarget.blockSize) }
        var lRoom by remember(loadTarget) { mutableStateOf(loadTarget.preferredRoom) }
        AlertDialog(
            onDismissRequest = { editingLoad = null },
            title = { Text("Edit Beban Mengajar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(lTeacher, { lTeacher = it }, label = { Text("Nama Guru") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(lSubject, { lSubject = it }, label = { Text("Mapel") }, singleLine = true, modifier = Modifier.weight(1.2f))
                        OutlinedTextField(lClass, { lClass = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(lTotalJp, { lTotalJp = it.filter(Char::isDigit) }, label = { Text("JP/Mgg") }, singleLine = true, modifier = Modifier.weight(0.8f))
                        OutlinedTextField(lRoom, { lRoom = it }, label = { Text("Ruang/Lab") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Blok:", style = MaterialTheme.typography.labelMedium)
                        listOf(1, 2, 3).forEach { sz ->
                            FilterChip(selected = lBlock == sz, onClick = { lBlock = sz }, label = { Text("$sz JP") }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (lTeacher.isBlank() || lSubject.isBlank() || lClass.isBlank()) return@Button
                    val upd = loadTarget.copy(
                        teacherName = lTeacher.trim(),
                        subject = lSubject.trim(),
                        className = lClass.trim(),
                        totalJpPerWeek = (lTotalJp.toIntOrNull() ?: 2).coerceIn(1, 20),
                        blockSize = lBlock,
                        preferredRoom = lRoom.trim()
                    )
                    val nextLoads = snapshot.teachingLoads.map { if (it.id == upd.id) upd else it }
                    val nextClasses = (snapshot.classesList + upd.className).distinct().sorted()
                    onUpdateSnapshot(snapshot.copy(teachingLoads = nextLoads, classesList = nextClasses))
                    editingLoad = null
                    Toast.makeText(context, "Beban mengajar diperbarui.", Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editingLoad = null }) { Text("Batal") } }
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
                        Text("Preset Bel • Auto-Solver • Anti-Bentrok • Impor aSc • SK JTM PDF", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (isReadOnly) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("waka_readonly_banner")
                    ) {
                        Text(
                            "Mode Baca Saja (Portal Siswa/Ortu) — perubahan jadwal induk, Auto-Solver, & publikasi Cloud dibatasi untuk Admin/Waka/Guru.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
            item {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                    listOf("Atur Jam / Bel", "Jadwal Anti-Bentrok", "Auto-Solver", "Sinkron Guru & JTM", "Alarm & Cloud", "Ekspor & SK PDF").forEachIndexed { idx, label ->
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
                                    Text("Preset Bel Normal, Jumat & Ramadan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(startHm, { startHm = it }, label = { Text("Mulai Normal") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(lessonMin, { lessonMin = it.filter(Char::isDigit) }, label = { Text("Mnt/JP") }, singleLine = true, modifier = Modifier.weight(0.9f))
                                    OutlinedTextField(totalP, { totalP = it.filter(Char::isDigit) }, label = { Text("Total JP") }, singleLine = true, modifier = Modifier.weight(0.9f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(brk1After, { brk1After = it.filter(Char::isDigit) }, label = { Text("Ist.1 stlh JP") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(brk1Min, { brk1Min = it.filter(Char::isDigit) }, label = { Text("Durasi") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                    OutlinedTextField(brk2After, { brk2After = it.filter(Char::isDigit) }, label = { Text("Ist.2 stlh JP") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(brk2Min, { brk2Min = it.filter(Char::isDigit) }, label = { Text("Durasi") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                }
                                Text("Preset Khusus Hari Jumat", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(fridayStart, { fridayStart = it }, label = { Text("Mulai Jumat") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(fridayMin, { fridayMin = it.filter(Char::isDigit) }, label = { Text("Mnt/JP") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                    OutlinedTextField(fridayTotalP, { fridayTotalP = it.filter(Char::isDigit) }, label = { Text("JP") }, singleLine = true, modifier = Modifier.weight(0.7f))
                                    OutlinedTextField(fridayBrkAfter, { fridayBrkAfter = it.filter(Char::isDigit) }, label = { Text("Ist. JP") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                    OutlinedTextField(fridayBrkMin, { fridayBrkMin = it.filter(Char::isDigit) }, label = { Text("Mnt") }, singleLine = true, modifier = Modifier.weight(0.7f))
                                }
                                if (!fiveDayWeek) {
                                    Text("Preset Khusus Hari Sabtu", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(saturdayStart, { saturdayStart = it }, label = { Text("Mulai Sabtu") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(saturdayMin, { saturdayMin = it.filter(Char::isDigit) }, label = { Text("Mnt/JP") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                        OutlinedTextField(saturdayTotalP, { saturdayTotalP = it.filter(Char::isDigit) }, label = { Text("JP") }, singleLine = true, modifier = Modifier.weight(0.7f))
                                        OutlinedTextField(saturdayBrkAfter, { saturdayBrkAfter = it.filter(Char::isDigit) }, label = { Text("Ist. JP") }, singleLine = true, modifier = Modifier.weight(0.8f))
                                        OutlinedTextField(saturdayBrkMin, { saturdayBrkMin = it.filter(Char::isDigit) }, label = { Text("Mnt") }, singleLine = true, modifier = Modifier.weight(0.7f))
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Aktifkan Mode Ramadan (potong durasi JP)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(checked = ramadanEnabled, onCheckedChange = { ramadanEnabled = it })
                                }
                                if (ramadanEnabled) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(ramadanStart, { ramadanStart = it }, label = { Text("Mulai Ramadan") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(ramadanMin, { ramadanMin = it.filter(Char::isDigit) }, label = { Text("Mnt/JP") }, singleLine = true, modifier = Modifier.weight(1f))
                                        OutlinedTextField(ramadanBrkMin, { ramadanBrkMin = it.filter(Char::isDigit) }, label = { Text("Istirahat") }, singleLine = true, modifier = Modifier.weight(1f))
                                    }
                                }
                                OutlinedTextField(classesInput, { classesInput = it }, label = { Text("Daftar Kelas (pisahkan koma)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Upacara / Pembiasaan Pagi (30 mnt)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(checked = includeCeremony, onCheckedChange = { includeCeremony = it })
                                }
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sekolah 5 Hari (Senin–Jumat saja)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(checked = fiveDayWeek, onCheckedChange = { fiveDayWeek = it })
                                }
                                Button(
                                    onClick = {
                                        val sLesson = (lessonMin.toIntOrNull() ?: 40).coerceIn(20, 60)
                                        val sTotal = (totalP.toIntOrNull() ?: 8).coerceIn(4, 12)
                                        val b1a = brk1After.toIntOrNull() ?: 4
                                        val b1m = brk1Min.toIntOrNull() ?: 15
                                        val b2a = brk2After.toIntOrNull() ?: 6
                                        val b2m = brk2Min.toIntOrNull() ?: 15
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
                                            fridayStartHm = fridayStart.trim().ifBlank { "07:00" },
                                            fridayLessonMinutes = (fridayMin.toIntOrNull() ?: 35).coerceIn(20, 60),
                                            fridayTotalPeriods = (fridayTotalP.toIntOrNull() ?: 5).coerceIn(3, 12),
                                            fridayBreakAfter = fridayBrkAfter.toIntOrNull() ?: 2,
                                            fridayBreakMinutes = fridayBrkMin.toIntOrNull() ?: 15,
                                            saturdayStartHm = saturdayStart.trim().ifBlank { "07:00" },
                                            saturdayLessonMinutes = (saturdayMin.toIntOrNull() ?: 35).coerceIn(20, 60),
                                            saturdayTotalPeriods = (saturdayTotalP.toIntOrNull() ?: 6).coerceIn(3, 12),
                                            saturdayBreakAfter = saturdayBrkAfter.toIntOrNull() ?: 3,
                                            saturdayBreakMinutes = saturdayBrkMin.toIntOrNull() ?: 15,
                                            ramadanModeEnabled = ramadanEnabled,
                                            ramadanStartHm = ramadanStart.trim().ifBlank { "07:30" },
                                            ramadanLessonMinutes = (ramadanMin.toIntOrNull() ?: 30).coerceIn(20, 45),
                                            ramadanBreakMinutes = ramadanBrkMin.toIntOrNull() ?: 15,
                                            fiveDayWeek = fiveDayWeek,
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
                                        Toast.makeText(context, "Preset bel Normal, Jumat${if (ramadanEnabled) " & Ramadan" else ""} disimpan!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("waka_generate_bell_btn")
                                ) { Text("Simpan & Terapkan Preset Bel") }
                            }
                        }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BellPresetMode.entries.forEach { m ->
                                FilterChip(
                                    selected = previewPreset == m,
                                    onClick = { previewPreset = m },
                                    label = { Text(m.label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    items(previewBells, key = { "${previewPreset.name}_${it.id}" }) { b ->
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
                                    conflicts.take(2).forEach { c -> Text(c.message, style = MaterialTheme.typography.bodySmall) }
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
                            Text("Tambah Jadwal (Cek Bentrok Otomatis)")
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*")) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("waka_import_btn")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Impor aSc/CSV/XLSX", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { DocumentExporter.shareText(context, "Template_Jadwal_SIM_Sekolah.csv", WakaScheduleImporter.sampleCsvTemplate()) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Template") }
                        }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeDays.forEach { d ->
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
                                "Belum ada jadwal pada hari ${selectedDayFilter.label}. Ketuk Tambah, Impor CSV/XLSX, atau gunakan tab Auto-Solver.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(filteredEntries, key = { it.id }) { e ->
                            val endP = e.periodNumber + e.jpCount - 1
                            val timeTxt = WakaAcademicEngine.timeRangeForEntry(e, snapshot)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (e.locked) Icon(Icons.Filled.Lock, contentDescription = "Dikunci", tint = MaterialTheme.colorScheme.primary)
                                            Text("${e.className} • ${e.subject} (${e.jpCount} JP)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        }
                                        Text("Jam ${e.periodNumber}${if (e.jpCount > 1) "–$endP" else ""} ($timeTxt) • ${e.teacherName}${if (e.room.isNotBlank()) " • ${e.room}" else ""}", style = MaterialTheme.typography.bodySmall)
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
                    wakaAutoSolverItems(
                        snapshot = snapshot,
                        staffList = staffList,
                        onAuditLog = onAuditLog,
                        onEditLoad = { editingLoad = it },
                        onUpdateSnapshot = onUpdateSnapshot
                    )
                }

                3 -> {
                    item {
                        val underCount = jtmSummaries.count { WakaAcademicEngine.jtmStatus(it.totalJp, snapshot.minJtmWarning, snapshot.maxJtmWarning) == JtmLoadStatus.UNDER }
                        val idealCount = jtmSummaries.count { WakaAcademicEngine.jtmStatus(it.totalJp, snapshot.minJtmWarning, snapshot.maxJtmWarning) == JtmLoadStatus.IDEAL }
                        val overCount = jtmSummaries.count { WakaAcademicEngine.jtmStatus(it.totalJp, snapshot.minJtmWarning, snapshot.maxJtmWarning) == JtmLoadStatus.OVER }
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DocTypeBadge(text = "VALIDASI BEBAN JTM (${snapshot.minJtmWarning}–${snapshot.maxJtmWarning} JP)")
                                Text("Guru: ${jtmSummaries.size} • Total: ${snapshot.entries.sumOf { it.jpCount }} JP", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Kurang: $underCount • Ideal: $idealCount • Kelebihan: $overCount", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(minJtmInput, { minJtmInput = it.filter(Char::isDigit) }, label = { Text("Min JTM") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(maxJtmInput, { maxJtmInput = it.filter(Char::isDigit) }, label = { Text("Max JTM") }, singleLine = true, modifier = Modifier.weight(1f))
                                    Button(
                                        onClick = {
                                            val minV = (minJtmInput.toIntOrNull() ?: 24).coerceIn(1, 48)
                                            val maxV = (maxJtmInput.toIntOrNull() ?: 40).coerceAtLeast(minV)
                                            onUpdateSnapshot(snapshot.copy(minJtmWarning = minV, maxJtmWarning = maxV))
                                            onAuditLog("Ubah Ambang JTM", "Rentang validasi $minV–$maxV JP/minggu")
                                            Toast.makeText(context, "Ambang JTM diperbarui: $minV–$maxV JP", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Set") }
                                }
                            }
                        }
                    }
                    if (jtmSummaries.isEmpty()) {
                        item { Text("Tambahkan jadwal pelajaran terlebih dahulu untuk melihat rekap & validasi JTM.", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(jtmSummaries, key = { it.teacherName }) { sum ->
                            val st = WakaAcademicEngine.jtmStatus(sum.totalJp, snapshot.minJtmWarning, snapshot.maxJtmWarning)
                            val stBg = when (st) {
                                JtmLoadStatus.IDEAL -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                JtmLoadStatus.UNDER -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                                JtmLoadStatus.OVER -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            }
                            Surface(shape = RoundedCornerShape(14.dp), color = stBg, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(sum.teacherName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                        DocTypeBadge(text = "${sum.totalJp} JP • ${st.label.uppercase()}")
                                    }
                                    Text("Mapel: ${sum.subjects.joinToString(", ")} • Kelas: ${sum.classes.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                val synced = WakaAcademicEngine.syncToTeacherScheduleSlots(snapshot.entries, snapshot, sum.teacherName)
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
                                                    snapshot = snapshot
                                                )
                                                ExamFollowUpWhatsApp.sendOrShare(context, msg, sum.phone)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("WA")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val myEntries = snapshot.entries.filter { it.teacherName.equals(sum.teacherName, true) }
                                                TimetableCardExporter.shareCard(
                                                    context = context,
                                                    profile = profile,
                                                    snapshot = snapshot,
                                                    titleLabel = sum.teacherName,
                                                    subtitleLabel = "Total ${sum.totalJp} JP/mgg • ${sum.classes.joinToString(", ")}",
                                                    entries = myEntries
                                                )
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("PNG") }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        WakaSubstituteFinderCard(
                            snapshot = snapshot,
                            staffList = staffList,
                            jtmSummaries = jtmSummaries,
                            schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
                            onAddSubstitute = onAddSubstitute
                        )
                    }
                }

                4 -> {
                    wakaAlarmAndCloudItems(
                        snapshot = snapshot,
                        profile = profile,
                        staffList = staffList,
                        jtmSummaries = jtmSummaries,
                        journals = journals,
                        linkedSchoolCode = linkedSchoolCode,
                        schoolCloudRepo = schoolCloudRepo,
                        userId = userId,
                        activePortalRole = activePortalRole,
                        realtimeSyncEnabled = realtimeSyncEnabled,
                        onToggleRealtimeSync = onToggleRealtimeSync,
                        onAuditLog = onAuditLog,
                        onUpdateSnapshot = onUpdateSnapshot
                    )
                }

                else -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Ekspor Matriks Jadwal & SK Pembagian Tugas", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Button(
                                    onClick = {
                                        ExcelXlsxExporter.exportAndShareWakaTimetableXlsx(context, profile, snapshot, jtmSummaries)
                                            .onFailure { Toast.makeText(context, "Gagal ekspor Excel: ${it.localizedMessage}", Toast.LENGTH_LONG).show() }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("waka_export_xlsx_btn")
                                ) {
                                    Icon(Icons.Filled.TableChart, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ekspor Matriks Excel 4-Sheet (.xlsx)")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val md = WakaAcademicEngine.buildMasterTimetableMarkdown(
                                            schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
                                            snapshot = snapshot,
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
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(skNumberInput, { skNumberInput = it }, label = { Text("Nomor SK JTM") }, placeholder = { Text("421.3/001/SK-JTM/2026") }, singleLine = true, modifier = Modifier.weight(1.4f))
                                    OutlinedTextField(skDateInput, { skDateInput = it }, label = { Text("Tanggal SK") }, singleLine = true, modifier = Modifier.weight(0.9f))
                                }
                                Button(
                                    onClick = {
                                        onUpdateSnapshot(snapshot.copy(skNumber = skNumberInput.trim()))
                                        onAuditLog("Cetak SK JTM PDF", "No. ${skNumberInput.trim().ifBlank { "-" }} • ${jtmSummaries.size} guru")
                                        val skMd = WakaAcademicEngine.buildSkPembagianTugasMarkdown(
                                            profile = profile,
                                            snapshot = snapshot,
                                            jtmSummaries = jtmSummaries,
                                            skNumber = skNumberInput.trim(),
                                            skDate = skDateInput.trim().ifBlank { CalendarDateUtils.todayIso() }
                                        )
                                        DocumentExporter.printMarkdownDocumentPdf(
                                            context = context,
                                            title = "SK Pembagian Tugas Mengajar ${profile.schoolName}",
                                            docTypeLabel = "SK Kepala Sekolah",
                                            metadataRows = listOf("No. SK" to skNumberInput.ifBlank { "-" }, "TA" to profile.academicYear, "Total Guru" to "${jtmSummaries.size}"),
                                            markdown = skMd,
                                            profile = profile,
                                            qrVerificationPayload = "SIMSEKOLAH|ARSIP:SK_JTM|NO:${skNumberInput.trim()}|NPSN:${profile.schoolNpsn}",
                                            qrVerificationLabel = "Verifikasi SK JTM: ${profile.schoolName}"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("waka_export_sk_pdf_btn")
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Cetak PDF SK Pembagian Tugas Mengajar")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cls = selectedClassFilter.ifBlank { snapshot.classesList.firstOrNull().orEmpty() }
                                        val clsEntries = snapshot.entries.filter { it.className.equals(cls, true) }
                                        TimetableCardExporter.shareCard(
                                            context = context,
                                            profile = profile,
                                            snapshot = snapshot,
                                            titleLabel = "Jadwal Kelas $cls",
                                            subtitleLabel = "${clsEntries.sumOf { it.jpCount }} JP/mgg • ${if (snapshot.ramadanModeEnabled) "Mode Ramadan" else "Normal/Jumat"}",
                                            entries = clsEntries
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Bagikan Kartu Jadwal Kelas PNG (1080×1350)") }
                                OutlinedButton(
                                    onClick = {
                                        val md = WakaAcademicEngine.buildMasterTimetableMarkdown(
                                            schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
                                            snapshot = snapshot,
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
