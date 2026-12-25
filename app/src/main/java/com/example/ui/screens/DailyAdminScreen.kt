package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AnecdotalCategory
import com.example.data.model.AnecdotalNoteItem
import com.example.data.model.AssignmentStatus
import com.example.data.model.AssignmentTrackerItem
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyAdminReportBuilder
import com.example.data.model.DailyAdminSnapshot
import com.example.data.model.DutyAgendaItem
import com.example.data.model.DutyAgendaType
import com.example.data.model.RosterStudent
import com.example.data.model.StudentSubmissionState
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingJournalItem
import com.example.data.repository.DailyAdminStore
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyAdminScreen(
    snapshot: DailyAdminSnapshot,
    rosterStudents: List<RosterStudent>,
    attendanceEntries: List<AttendanceEntryItem>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    currentUserId: String,
    dailyAdminStore: DailyAdminStore,
    onUpdateSnapshot: (DailyAdminSnapshot) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showJournalDialog by remember { mutableStateOf(false) }
    var editingJournal by remember { mutableStateOf<TeachingJournalItem?>(null) }
    var showAnecdoteDialog by remember { mutableStateOf(false) }
    var editingAnecdote by remember { mutableStateOf<AnecdotalNoteItem?>(null) }
    var showAssignmentDialog by remember { mutableStateOf(false) }
    var editingAssignment by remember { mutableStateOf<AssignmentTrackerItem?>(null) }
    var showDutyDialog by remember { mutableStateOf(false) }
    var editingDuty by remember { mutableStateOf<DutyAgendaItem?>(null) }
    var pendingPhotoPath by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                dailyAdminStore.saveEvidencePhoto(context, currentUserId, uri)
                    .onSuccess { path ->
                        pendingPhotoPath = path
                        Toast.makeText(context, "Foto bukti kegiatan dilampirkan.", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure {
                        Toast.makeText(context, "Gagal melampirkan foto.", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    val todayAbsentText = remember(attendanceEntries) {
        val today = CalendarDateUtils.todayIso()
        val absents = attendanceEntries.filter { it.dateIso == today && it.status != AttendanceStatus.HADIR }
        if (absents.isEmpty()) "Nihil (semua hadir)"
        else absents.joinToString(", ") { "${it.studentName} (${it.status.code})" }
    }

    if (showJournalDialog || editingJournal != null) {
        val target = editingJournal
        var period by remember(target) { mutableStateOf(target?.periodLabel ?: "Jam ke 1–2") }
        var cls by remember(target) { mutableStateOf(target?.className ?: (rosterStudents.firstOrNull()?.className ?: "Kelas 7A")) }
        var subject by remember(target) { mutableStateOf(target?.subject ?: profile.defaultSubject.ifBlank { "IPA" }) }
        var topic by remember(target) { mutableStateOf(target?.topic ?: "") }
        var tp by remember(target) { mutableStateOf(target?.learningObjective ?: "") }
        var absent by remember(target) { mutableStateOf(target?.absentSummary ?: todayAbsentText) }
        var challenge by remember(target) { mutableStateOf(target?.challengeNote ?: "") }
        var reflection by remember(target) { mutableStateOf(target?.reflectionNote ?: "") }

        AlertDialog(
            onDismissRequest = { showJournalDialog = false; editingJournal = null; pendingPhotoPath = "" },
            title = { Text(if (target == null) "Catat Jurnal Mengajar" else "Edit Jurnal Mengajar") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(period, { period = it }, label = { Text("Jam") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(cls, { cls = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(subject, { subject = it }, label = { Text("Mata Pelajaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(topic, { topic = it }, label = { Text("Materi yang Diajarkan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tp, { tp = it }, label = { Text("TP / Indikator Tercapai") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(absent, { absent = it }, label = { Text("Siswa Tidak Hadir (Otomatis dari Presensi)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(challenge, { challenge = it }, label = { Text("Kendala Kelas (Opsional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(reflection, { reflection = it }, label = { Text("Refleksi Singkat") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pendingPhotoPath.ifBlank { target?.photoPath.orEmpty() }.isBlank()) "Lampirkan Foto Bukti Kegiatan" else "Foto Terlampir ✓ (Ganti)")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (topic.isNotBlank()) {
                            val item = TeachingJournalItem(
                                id = target?.id ?: "jrn_${System.currentTimeMillis()}",
                                dateIso = target?.dateIso ?: CalendarDateUtils.todayIso(),
                                periodLabel = period.trim(),
                                className = cls.trim(),
                                subject = subject.trim(),
                                topic = topic.trim(),
                                learningObjective = tp.trim(),
                                absentSummary = absent.trim(),
                                challengeNote = challenge.trim(),
                                reflectionNote = reflection.trim(),
                                photoPath = pendingPhotoPath.ifBlank { target?.photoPath.orEmpty() }
                            )
                            val updated = if (target == null) listOf(item) + snapshot.journals
                            else snapshot.journals.map { if (it.id == target.id) item else it }
                            onUpdateSnapshot(snapshot.copy(journals = updated))
                            pendingPhotoPath = ""
                            showJournalDialog = false
                            editingJournal = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showJournalDialog = false; editingJournal = null; pendingPhotoPath = "" }) { Text("Batal") } }
        )
    }

    if (showAnecdoteDialog || editingAnecdote != null) {
        val target = editingAnecdote
        var student by remember(target) { mutableStateOf(target?.studentName ?: (rosterStudents.firstOrNull()?.name ?: "")) }
        var cls by remember(target) { mutableStateOf(target?.className ?: (rosterStudents.firstOrNull()?.className ?: "Kelas 7A")) }
        var category by remember(target) { mutableStateOf(target?.category ?: AnecdotalCategory.PRESTASI) }
        var desc by remember(target) { mutableStateOf(target?.description ?: "") }
        var followUp by remember(target) { mutableStateOf(target?.followUp ?: "") }

        AlertDialog(
            onDismissRequest = { showAnecdoteDialog = false; editingAnecdote = null },
            title = { Text(if (target == null) "Catatan Anekdot / Bimbingan" else "Edit Catatan Anekdot") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(student, { student = it }, label = { Text("Nama Siswa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(cls, { cls = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnecdotalCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(desc, { desc = it }, label = { Text("Uraian Kejadian / Sikap") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(followUp, { followUp = it }, label = { Text("Tindak Lanjut / Pembinaan") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (student.isNotBlank() && desc.isNotBlank()) {
                            val item = AnecdotalNoteItem(
                                id = target?.id ?: "anc_${System.currentTimeMillis()}",
                                dateIso = target?.dateIso ?: CalendarDateUtils.todayIso(),
                                studentName = student.trim(),
                                className = cls.trim(),
                                category = category,
                                description = desc.trim(),
                                followUp = followUp.trim()
                            )
                            val updated = if (target == null) listOf(item) + snapshot.anecdotes
                            else snapshot.anecdotes.map { if (it.id == target.id) item else it }
                            onUpdateSnapshot(snapshot.copy(anecdotes = updated))
                            showAnecdoteDialog = false
                            editingAnecdote = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAnecdoteDialog = false; editingAnecdote = null }) { Text("Batal") } }
        )
    }

    if (showAssignmentDialog || editingAssignment != null) {
        val target = editingAssignment
        var title by remember(target) { mutableStateOf(target?.title ?: "") }
        var cls by remember(target) { mutableStateOf(target?.className ?: (rosterStudents.firstOrNull()?.className ?: "Kelas 7A")) }
        var due by remember(target) { mutableStateOf(target?.dueDateIso ?: CalendarDateUtils.todayIso()) }
        var note by remember(target) { mutableStateOf(target?.note ?: "") }

        AlertDialog(
            onDismissRequest = { showAssignmentDialog = false; editingAssignment = null },
            title = { Text(if (target == null) "Buat Tracker Tugas / PR" else "Edit Tracker Tugas / PR") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Judul Tugas / PR") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(cls, { cls = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(due, { due = it }, label = { Text("Tenggat (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("Keterangan") }, modifier = Modifier.fillMaxWidth())
                    if (target == null) {
                        Text(
                            text = if (rosterStudents.isEmpty()) "Tip: impor Daftar Siswa agar daftar cek otomatis terisi."
                            else "Otomatis memuat siswa kelas ${cls.trim()} dari Daftar Siswa.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val subs = target?.submissions ?: rosterStudents.filter { it.className.equals(cls.trim(), ignoreCase = true) }
                                .ifEmpty { rosterStudents.take(20) }
                                .map { StudentSubmissionState(it.name, AssignmentStatus.BELUM) }
                            val item = AssignmentTrackerItem(
                                id = target?.id ?: "asg_${System.currentTimeMillis()}",
                                title = title.trim(),
                                className = cls.trim(),
                                dueDateIso = due.trim().ifBlank { CalendarDateUtils.todayIso() },
                                note = note.trim(),
                                submissions = subs
                            )
                            val updated = if (target == null) listOf(item) + snapshot.assignments
                            else snapshot.assignments.map { if (it.id == target.id) item else it }
                            onUpdateSnapshot(snapshot.copy(assignments = updated))
                            showAssignmentDialog = false
                            editingAssignment = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAssignmentDialog = false; editingAssignment = null }) { Text("Batal") } }
        )
    }

    if (showDutyDialog || editingDuty != null) {
        val target = editingDuty
        var type by remember(target) { mutableStateOf(target?.type ?: DutyAgendaType.PIKET) }
        var title by remember(target) { mutableStateOf(target?.title ?: "") }
        var who by remember(target) { mutableStateOf(target?.participantsOrClass ?: "") }
        var summary by remember(target) { mutableStateOf(target?.summary ?: "") }
        var actions by remember(target) { mutableStateOf(target?.actionItems ?: "") }

        AlertDialog(
            onDismissRequest = { showDutyDialog = false; editingDuty = null },
            title = { Text(if (target == null) "Agenda Piket / Berita Acara" else "Edit Agenda Piket / Berita Acara") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DutyAgendaType.entries.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Judul / Perihal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(who, { who = it }, label = { Text("Kelas / Peserta Rapat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(summary, { summary = it }, label = { Text("Uraian Kejadian / Keputusan") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(actions, { actions = it }, label = { Text("Tindak Lanjut") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val item = DutyAgendaItem(
                                id = target?.id ?: "dty_${System.currentTimeMillis()}",
                                dateIso = target?.dateIso ?: CalendarDateUtils.todayIso(),
                                type = type,
                                title = title.trim(),
                                participantsOrClass = who.trim(),
                                summary = summary.trim(),
                                actionItems = actions.trim()
                            )
                            val updated = if (target == null) listOf(item) + snapshot.duties
                            else snapshot.duties.map { if (it.id == target.id) item else it }
                            onUpdateSnapshot(snapshot.copy(duties = updated))
                            showDutyDialog = false
                            editingDuty = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showDutyDialog = false; editingDuty = null }) { Text("Batal") } }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 860.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Administrasi Harian Guru", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text("Jurnal • Anekdot/BK • Tugas/PR • Piket & Berita Acara", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                listOf("Jurnal", "Anekdot", "Tugas/PR", "Piket").forEachIndexed { idx, lbl ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(lbl, maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("daily_admin_tab_$idx")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PoweredByHeaderBanner(
                        subtitle = "${profile.teacherName} • ${profile.schoolName}",
                        customLogo = schoolLogo
                    )
                }

                when (selectedTab) {
                    0 -> {
                        item {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { showJournalDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("add_journal_btn")) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Catat Jurnal")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val md = DailyAdminReportBuilder.buildJournalMarkdown(profile, snapshot.journals)
                                        DocumentExporter.printMarkdownDocumentPdf(
                                            context = context,
                                            title = "Laporan Jurnal Mengajar Harian",
                                            docTypeLabel = "Jurnal Mengajar / SKP",
                                            metadataRows = listOf("Sekolah" to profile.schoolName, "Total Sesi" to "${snapshot.journals.size}"),
                                            markdown = md,
                                            profile = profile
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Laporan SKP PDF")
                                }
                            }
                        }
                        if (snapshot.journals.isEmpty()) {
                            item { EmptyHint("Belum ada jurnal mengajar. Catat setiap sesi pelajaran lengkap dengan refleksi & bukti foto.") }
                        } else {
                            items(snapshot.journals, key = { it.id }) { j ->
                                val bmp = remember(j.photoPath) {
                                    if (j.photoPath.isNotBlank() && File(j.photoPath).exists())
                                        runCatching { BitmapFactory.decodeFile(j.photoPath) }.getOrNull()
                                    else null
                                }
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${j.className} • ${j.periodLabel}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text("${CalendarDateUtils.formatDisplayDate(j.dateIso)} • ${j.subject}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { editingJournal = j }, modifier = Modifier.size(48.dp)) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit jurnal")
                                            }
                                            IconButton(onClick = { onUpdateSnapshot(snapshot.copy(journals = snapshot.journals.filterNot { it.id == j.id })) }, modifier = Modifier.size(48.dp)) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Hapus jurnal", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        Text("Materi: ${j.topic}", style = MaterialTheme.typography.bodySmall)
                                        if (j.learningObjective.isNotBlank()) Text("TP: ${j.learningObjective}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (j.absentSummary.isNotBlank()) Text("Absen: ${j.absentSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (j.reflectionNote.isNotBlank()) Text("Refleksi: ${j.reflectionNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Bukti foto kegiatan mengajar",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            Button(onClick = { showAnecdoteDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tambah Catatan Anekdot")
                            }
                        }
                        if (snapshot.anecdotes.isEmpty()) {
                            item { EmptyHint("Belum ada catatan anekdot siswa. Gunakan untuk mencatat prestasi, kedisiplinan, atau tindak lanjut konseling.") }
                        } else {
                            items(snapshot.anecdotes, key = { it.id }) { a ->
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(a.studentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                DocTypeBadge(text = a.category.label)
                                            }
                                            Text("${a.className} • ${CalendarDateUtils.formatDisplayDate(a.dateIso)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(a.description, style = MaterialTheme.typography.bodySmall)
                                            if (a.followUp.isNotBlank()) Text("Tindak lanjut: ${a.followUp}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { editingAnecdote = a }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit catatan")
                                        }
                                        IconButton(onClick = { onUpdateSnapshot(snapshot.copy(anecdotes = snapshot.anecdotes.filterNot { it.id == a.id })) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus catatan", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            Button(onClick = { showAssignmentDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buat Tugas / PR Baru")
                            }
                        }
                        if (snapshot.assignments.isEmpty()) {
                            item { EmptyHint("Belum ada tracker tugas. Saat dibuat, siswa dari Daftar Siswa otomatis siap dicentang B/T/S/N.") }
                        } else {
                            items(snapshot.assignments, key = { it.id }) { task ->
                                val doneCount = task.submissions.count { it.status == AssignmentStatus.SUDAH || it.status == AssignmentStatus.DINILAI }
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(task.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text("${task.className} • Tenggat ${task.dueDateIso} • Selesai $doneCount/${task.submissions.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { editingAssignment = task }, modifier = Modifier.size(48.dp)) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit tugas")
                                            }
                                            IconButton(onClick = { onUpdateSnapshot(snapshot.copy(assignments = snapshot.assignments.filterNot { it.id == task.id })) }, modifier = Modifier.size(48.dp)) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Hapus tugas", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        if (task.submissions.isEmpty()) {
                                            Text("Belum ada siswa dimuat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            task.submissions.forEachIndexed { sIdx, sub ->
                                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Text(sub.studentName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        AssignmentStatus.entries.forEach { st ->
                                                            FilterChip(
                                                                selected = sub.status == st,
                                                                onClick = {
                                                                    val nextSubs = task.submissions.toMutableList().apply {
                                                                        this[sIdx] = sub.copy(status = st)
                                                                    }
                                                                    val nextTasks = snapshot.assignments.map {
                                                                        if (it.id == task.id) it.copy(submissions = nextSubs) else it
                                                                    }
                                                                    onUpdateSnapshot(snapshot.copy(assignments = nextTasks))
                                                                },
                                                                label = { Text(st.shortLabel) },
                                                                modifier = Modifier.heightIn(min = 48.dp)
                                                            )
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

                    3 -> {
                        item {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { showDutyDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tambah Agenda")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val md = DailyAdminReportBuilder.buildDutyMarkdown(profile, snapshot.duties)
                                        DocumentExporter.printMarkdownDocumentPdf(
                                            context = context,
                                            title = "Arsip Agenda Piket & Berita Acara",
                                            docTypeLabel = "Berita Acara & Piket",
                                            metadataRows = listOf("Sekolah" to profile.schoolName, "Jumlah Arsip" to "${snapshot.duties.size}"),
                                            markdown = md,
                                            profile = profile
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cetak PDF")
                                }
                            }
                        }
                        if (snapshot.duties.isEmpty()) {
                            item { EmptyHint("Belum ada agenda piket, pengganti jam kosong, atau notulen rapat.") }
                        } else {
                            items(snapshot.duties, key = { it.id }) { d ->
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(d.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                DocTypeBadge(text = d.type.label)
                                            }
                                            Text("${CalendarDateUtils.formatDisplayDate(d.dateIso)} ${if (d.participantsOrClass.isNotBlank()) "• ${d.participantsOrClass}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (d.summary.isNotBlank()) Text(d.summary, style = MaterialTheme.typography.bodySmall)
                                            if (d.actionItems.isNotBlank()) Text("Tindak lanjut: ${d.actionItems}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { editingDuty = d }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit agenda")
                                        }
                                        IconButton(onClick = { onUpdateSnapshot(snapshot.copy(duties = snapshot.duties.filterNot { it.id == d.id })) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus agenda", tint = MaterialTheme.colorScheme.error)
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
}

@Composable
private fun EmptyHint(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}
