package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.data.agenda.AgendaEntryType
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceParentWhatsApp
import com.example.data.model.AttendanceReportBuilder
import com.example.data.model.AttendanceStatus
import com.example.data.model.DayOfWeekId
import com.example.data.model.LeaveRequestStatus
import com.example.data.model.RosterStudent
import com.example.data.model.StudentMasterRecord
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingScheduleSlot
import com.example.data.repository.ScheduleAttendanceSnapshot
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExcelXlsxExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleAttendanceScreen(
    snapshot: ScheduleAttendanceSnapshot,
    rosterStudents: List<RosterStudent>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onUpdateSnapshot: (ScheduleAttendanceSnapshot) -> Unit,
    onAddScheduleToAgenda: (dateIso: String, title: String, note: String, type: AgendaEntryType) -> Unit,
    masterStudents: List<StudentMasterRecord> = emptyList(),
    onOpenQrFaceAttendance: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Jadwal, 1 = Presensi
    var selectedDay by remember { mutableStateOf(DayOfWeekId.SENIN) }
    var selectedDateIso by remember { mutableStateOf(CalendarDateUtils.todayIso()) }
    var classFilter by remember { mutableStateOf("") }
    var showAddSlotDialog by remember { mutableStateOf(false) }
    var showAddAttStudentDialog by remember { mutableStateOf(false) }

    fun shiftDate(deltaDays: Int) {
        val parts = selectedDateIso.split("-")
        val cal = Calendar.getInstance()
        if (parts.size == 3) {
            cal.set(
                parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR),
                (parts[1].toIntOrNull() ?: 1) - 1,
                parts[2].toIntOrNull() ?: 1
            )
        }
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        selectedDateIso = CalendarDateUtils.formatIso(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    if (showAddSlotDialog) {
        var subject by remember { mutableStateOf(profile.defaultSubject.ifBlank { "IPA" }) }
        var cls by remember { mutableStateOf("Kelas 7A") }
        var period by remember { mutableStateOf("JP 1–2") }
        var timeRange by remember { mutableStateOf("07:00 – 08:20") }
        var room by remember { mutableStateOf("Ruang 7A") }
        var day by remember { mutableStateOf(selectedDay) }
        AlertDialog(
            onDismissRequest = { showAddSlotDialog = false },
            title = { Text("Tambah Jadwal Mengajar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DayOfWeekId.entries.forEach { d ->
                            FilterChip(selected = day == d, onClick = { day = d }, label = { Text(d.shortLabel) })
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Mata Pelajaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Ruang") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text("Jam Ke") }, singleLine = true, modifier = Modifier.weight(0.8f))
                        OutlinedTextField(value = timeRange, onValueChange = { timeRange = it }, label = { Text("Waktu") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.isNotBlank()) {
                            val newSlot = TeachingScheduleSlot(
                                id = "sch_${System.currentTimeMillis()}_${snapshot.slots.size}",
                                day = day,
                                periodLabel = period.trim().ifBlank { "JP 1" },
                                timeRange = timeRange.trim(),
                                subject = subject.trim(),
                                className = cls.trim().ifBlank { "Kelas 7A" },
                                room = room.trim()
                            )
                            onUpdateSnapshot(snapshot.copy(slots = snapshot.slots + newSlot))
                            selectedDay = day
                            showAddSlotDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddSlotDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddAttStudentDialog) {
        var studentName by remember { mutableStateOf("") }
        var cls by remember { mutableStateOf(classFilter.ifBlank { "Kelas 7A" }) }
        var nisn by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAttStudentDialog = false },
            title = { Text("Tambah Siswa Presensi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Nama Lengkap Siswa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = nisn, onValueChange = { nisn = it }, label = { Text("NISN (Ops.)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (studentName.isNotBlank()) {
                            val newEntry = AttendanceEntryItem(
                                id = "att_${System.currentTimeMillis()}_${snapshot.attendance.size}",
                                dateIso = selectedDateIso,
                                studentName = studentName.trim(),
                                nisn = nisn.trim(),
                                className = cls.trim().ifBlank { "Kelas 7A" },
                                status = AttendanceStatus.HADIR
                            )
                            onUpdateSnapshot(snapshot.copy(attendance = snapshot.attendance + newEntry))
                            showAddAttStudentDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Tambah") }
            },
            dismissButton = { TextButton(onClick = { showAddAttStudentDialog = false }) { Text("Batal") } }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jadwal & Presensi Harian",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Jadwal mengajar Sen–Sab, pengingat agenda & rekap absensi bulanan Excel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.schoolName} • ${snapshot.slots.size} jadwal • ${snapshot.attendance.size} catatan presensi",
                    customLogo = schoolLogo
                )
            }

            item {
                TabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Jadwal Mingguan") },
                        icon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
                        modifier = Modifier.testTag("tab_schedule")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Presensi Harian") },
                        icon = { Icon(Icons.Filled.EventAvailable, contentDescription = null) },
                        modifier = Modifier.testTag("tab_attendance")
                    )
                }
            }

            if (activeTab == 0) {
                item {
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                DayOfWeekId.entries.forEach { d ->
                                    FilterChip(
                                        selected = selectedDay == d,
                                        onClick = { selectedDay = d },
                                        label = { Text(d.label) }
                                    )
                                }
                            }
                            Button(
                                onClick = { showAddSlotDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_schedule_slot_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tambah Jadwal Hari ${selectedDay.label}")
                            }
                        }
                    }
                }

                val daySlots = snapshot.slots.filter { it.day == selectedDay }
                if (daySlots.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Belum ada jadwal pada hari ${selectedDay.label}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Ketuk tombol di atas untuk menambahkan jam pelajaran (JP).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    items(daySlots, key = { it.id }) { slot ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${slot.subject} • ${slot.className}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "${slot.periodLabel} (${slot.timeRange})${slot.room.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onAddScheduleToAgenda(
                                            CalendarDateUtils.todayIso(),
                                            "Mengajar ${slot.subject} (${slot.className})",
                                            "${slot.day.label} • ${slot.periodLabel} (${slot.timeRange}) ${slot.room}".trim(),
                                            AgendaEntryType.AGENDA
                                        )
                                        Toast.makeText(context, "Ditambahkan ke pengingat Kalender Agenda.", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = "Ingatkan di Kalender", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = { onUpdateSnapshot(snapshot.copy(slots = snapshot.slots.filterNot { it.id == slot.id })) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus jadwal", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            } else {
                val dayEntries = snapshot.attendance.filter {
                    it.dateIso == selectedDateIso &&
                        (classFilter.isBlank() || it.className.contains(classFilter, ignoreCase = true))
                }
                val monthPrefix = selectedDateIso.take(7)
                val hadirCount = dayEntries.count { it.status == AttendanceStatus.HADIR }
                val izinCount = dayEntries.count { it.status == AttendanceStatus.IZIN }
                val sakitCount = dayEntries.count { it.status == AttendanceStatus.SAKIT }
                val alpaCount = dayEntries.count { it.status == AttendanceStatus.ALPA }

                item {
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { shiftDate(-1) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Hari sebelumnya")
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = CalendarDateUtils.formatDisplayDate(selectedDateIso),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TextButton(onClick = { selectedDateIso = CalendarDateUtils.todayIso() }) {
                                        Text("Hari Ini", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                IconButton(onClick = { shiftDate(1) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.ChevronRight, contentDescription = "Hari berikutnya")
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AttKpi("Hadir", "$hadirCount", Modifier.weight(1f))
                                AttKpi("Izin", "$izinCount", Modifier.weight(1f))
                                AttKpi("Sakit", "$sakitCount", Modifier.weight(1f))
                                AttKpi("Alpa", "$alpaCount", Modifier.weight(1f))
                            }
                            OutlinedTextField(
                                value = classFilter,
                                onValueChange = { classFilter = it },
                                label = { Text("Filter Kelas (opsional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { showAddAttStudentDialog = true },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tambah Siswa")
                                }
                                if (rosterStudents.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            val existingKeys = snapshot.attendance
                                                .filter { it.dateIso == selectedDateIso }
                                                .map { "${it.studentName.lowercase()}|${it.className.lowercase()}" }
                                                .toSet()
                                            val toAdd = rosterStudents
                                                .filter { classFilter.isBlank() || it.className.contains(classFilter, ignoreCase = true) }
                                                .filter { "${it.name.lowercase()}|${it.className.lowercase()}" !in existingKeys }
                                                .mapIndexed { i, s ->
                                                    AttendanceEntryItem(
                                                        id = "att_${System.currentTimeMillis()}_$i",
                                                        dateIso = selectedDateIso,
                                                        studentName = s.name,
                                                        nisn = s.nisn,
                                                        className = s.className,
                                                        status = AttendanceStatus.HADIR
                                                    )
                                                }
                                            if (toAdd.isEmpty()) {
                                                Toast.makeText(context, "Semua siswa dari daftar bersama sudah tercatat hari ini.", Toast.LENGTH_SHORT).show()
                                            } else {
                                                onUpdateSnapshot(snapshot.copy(attendance = snapshot.attendance + toAdd))
                                                Toast.makeText(context, "${toAdd.size} siswa dimuat (default Hadir).", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Muat Daftar Siswa")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val summaries = AttendanceReportBuilder.monthlySummary(snapshot.attendance, monthPrefix, classFilter)
                                        ExcelXlsxExporter.exportAndShareAttendanceXlsx(
                                            context = context,
                                            profile = profile,
                                            monthLabel = monthPrefix,
                                            className = classFilter,
                                            summaries = summaries
                                        ).onFailure {
                                            Toast.makeText(context, it.localizedMessage ?: "Gagal ekspor Excel", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("attendance_export_xlsx_button")
                                ) {
                                    Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Excel Bulanan")
                                }
                                Button(
                                    onClick = onOpenQrFaceAttendance,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("attendance_open_qr_face_btn")
                                ) {
                                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Scan Wajah & QR")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val msg = AttendanceParentWhatsApp.buildBulkDailySummary(selectedDateIso, classFilter, dayEntries, profile)
                                        AttendanceParentWhatsApp.sendOrShare(context, msg)
                                    },
                                    enabled = dayEntries.isNotEmpty(),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Rekap WA Kelas")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val matrixRows = AttendanceReportBuilder.buildMonthlyMatrix(snapshot.attendance, monthPrefix, classFilter)
                                        ExcelXlsxExporter.exportAndShareAttendanceMatrixXlsx(
                                            context = context,
                                            profile = profile,
                                            monthLabel = monthPrefix,
                                            className = classFilter,
                                            rows = matrixRows
                                        ).onFailure {
                                            Toast.makeText(context, it.localizedMessage ?: "Gagal ekspor Matriks 1-31", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("attendance_export_matrix_xlsx_btn")
                                ) {
                                    Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Matriks 1–31")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val matrixRows = AttendanceReportBuilder.buildMonthlyMatrix(snapshot.attendance, monthPrefix, classFilter)
                                        val md = AttendanceReportBuilder.buildMatrixMarkdown(monthPrefix, classFilter, matrixRows)
                                        DocumentExporter.printMarkdownDocumentPdf(
                                            context = context,
                                            title = "Matriks Presensi $monthPrefix",
                                            docTypeLabel = "Matriks 1–31",
                                            metadataRows = listOf("Bulan" to monthPrefix, "Kelas" to classFilter.ifBlank { "Semua" }),
                                            markdown = md,
                                            profile = profile
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PDF 1–31")
                                }
                                val presentKeys = dayEntries.map { it.studentName.trim().lowercase() }.toSet()
                                val missingStudents = masterStudents.filter {
                                    (classFilter.isBlank() || it.className.contains(classFilter, ignoreCase = true)) &&
                                        it.name.trim().lowercase() !in presentKeys
                                }
                                if (missingStudents.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            val msg = AttendanceParentWhatsApp.buildMissingStudentsMessage(
                                                dateIso = selectedDateIso,
                                                schoolStartHm = "07:00",
                                                classFilter = classFilter,
                                                missingStudents = missingStudents,
                                                profile = profile
                                            )
                                            AttendanceParentWhatsApp.sendOrShare(context, msg)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("attendance_wa_missing_btn")
                                    ) {
                                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("WA Belum Hadir (${missingStudents.size})")
                                    }
                                }
                            }
                        }
                    }
                }

                val pendingLeaves = snapshot.leaveRequests.filter { it.status == LeaveRequestStatus.PENDING }
                if (pendingLeaves.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Pengajuan Izin / Sakit Orang Tua (${pendingLeaves.size} Menunggu)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                pendingLeaves.forEach { lr ->
                                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${lr.studentName} (${lr.className}) — ${lr.type.label}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                                Text("${lr.dateIso} • ${lr.reason.ifBlank { "Tanpa keterangan" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(
                                                onClick = {
                                                    val updatedLeaves = snapshot.leaveRequests.map {
                                                        if (it.id == lr.id) it.copy(status = LeaveRequestStatus.APPROVED) else it
                                                    }
                                                    val existingIdx = snapshot.attendance.indexOfFirst {
                                                        it.dateIso == lr.dateIso && it.studentName.equals(lr.studentName, ignoreCase = true)
                                                    }
                                                    val updatedAtt = if (existingIdx >= 0) {
                                                        snapshot.attendance.toMutableList().apply {
                                                            this[existingIdx] = this[existingIdx].copy(status = lr.type, note = lr.reason)
                                                        }
                                                    } else {
                                                        snapshot.attendance + AttendanceEntryItem(
                                                            id = "att_${System.currentTimeMillis()}_${snapshot.attendance.size}",
                                                            dateIso = lr.dateIso,
                                                            studentName = lr.studentName,
                                                            nis = lr.nis,
                                                            nisn = lr.nisn,
                                                            className = lr.className,
                                                            status = lr.type,
                                                            note = "Izin Ortu: ${lr.reason}",
                                                            verifyMethod = "PORTAL_ORTU"
                                                        )
                                                    }
                                                    onUpdateSnapshot(snapshot.copy(attendance = updatedAtt, leaveRequests = updatedLeaves))
                                                    Toast.makeText(context, "${lr.type.label} ${lr.studentName} disetujui.", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = "Setujui ${lr.studentName}", tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(
                                                onClick = {
                                                    val updatedLeaves = snapshot.leaveRequests.map {
                                                        if (it.id == lr.id) it.copy(status = LeaveRequestStatus.REJECTED) else it
                                                    }
                                                    onUpdateSnapshot(snapshot.copy(leaveRequests = updatedLeaves))
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Tolak ${lr.studentName}", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (dayEntries.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Belum ada presensi pada tanggal ini", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Ketuk \"Muat Daftar Siswa\" atau \"Tambah Siswa\" untuk mulai absensi H/I/S/A.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    items(dayEntries, key = { it.id }) { entry ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.studentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            buildString {
                                                append(entry.className)
                                                if (entry.checkInTime.isNotBlank()) append(" • ${entry.checkInTime} WIB")
                                                if (entry.verifyMethod.isNotBlank() && entry.verifyMethod != "MANUAL") append(" • ${entry.verifyMethod}")
                                                if (entry.parentNotified) append(" • WA ✓")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (entry.parentNotified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val matched = masterStudents.firstOrNull {
                                                (entry.nis.isNotBlank() && it.nis == entry.nis) ||
                                                    it.name.equals(entry.studentName, ignoreCase = true)
                                            }
                                            val msg = AttendanceParentWhatsApp.buildDailyReportMessage(
                                                studentName = entry.studentName,
                                                nis = entry.nis.ifBlank { matched?.nis.orEmpty().ifBlank { entry.nisn } },
                                                className = entry.className,
                                                dateIso = entry.dateIso,
                                                timeLabel = entry.checkInTime,
                                                status = entry.status,
                                                verifyMethod = entry.verifyMethod,
                                                profile = profile
                                            )
                                            AttendanceParentWhatsApp.sendOrShare(context, msg, matched?.parentPhone.orEmpty())
                                            val updated = snapshot.attendance.map {
                                                if (it.id == entry.id) it.copy(parentNotified = true) else it
                                            }
                                            onUpdateSnapshot(snapshot.copy(attendance = updated))
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Lapor WA ortu", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = { onUpdateSnapshot(snapshot.copy(attendance = snapshot.attendance.filterNot { it.id == entry.id })) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus presensi", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AttendanceStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = entry.status == st,
                                            onClick = {
                                                val updated = snapshot.attendance.map {
                                                    if (it.id == entry.id) it.copy(status = st) else it
                                                }
                                                onUpdateSnapshot(snapshot.copy(attendance = updated))
                                            },
                                            label = { Text("${st.code} • ${st.label}") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { PoweredByFooter() }
        }
    }
}

@Composable
private fun AttKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
