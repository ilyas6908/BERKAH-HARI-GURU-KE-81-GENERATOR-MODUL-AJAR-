package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.DailyFormativeRecord
import com.example.data.model.FormativeCategory
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.GradebookWeights
import com.example.data.model.RosterStudent
import com.example.data.model.ScoreCurveMethod
import com.example.data.model.TeacherProfile
import com.example.data.repository.DailyFormativeCsvParser
import com.example.data.repository.GradebookSnapshot
import com.example.data.repository.GradebookStore
import com.example.data.repository.SemesterArchiveEntry
import com.example.ui.components.DailyFormativeEditorDialog
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExcelXlsxExporter
import com.example.ui.components.GradebookCurveDialog
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.components.dailyFormativeItems
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GradebookKktpScreen(
    snapshot: GradebookSnapshot,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    rosterStudents: List<RosterStudent> = emptyList(),
    attendancePercentByStudent: Map<String, Double> = emptyMap(),
    habitsPercentByStudent: Map<String, Double> = emptyMap(),
    semesterArchives: List<SemesterArchiveEntry> = emptyList(),
    onSaveSemesterArchive: (label: String) -> Unit = {},
    onRestoreSemesterArchive: (GradebookSnapshot) -> Unit = {},
    onDeleteSemesterArchive: (archiveId: String) -> Unit = {},
    onUpdateSnapshot: (GradebookSnapshot) -> Unit,
    onOpenLjkCorrection: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingEntry by remember { mutableStateOf<GradebookEntry?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showCurveDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showWeightsPanel by remember { mutableStateOf(false) }
    var selectedClassFilter by remember { mutableStateOf("Semua") }
    var showFormativeDialog by remember { mutableStateOf(false) }
    var editingFormative by remember { mutableStateOf<DailyFormativeRecord?>(null) }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("File tidak dapat dibaca")
            val targetCls = if (selectedClassFilter == "Semua") snapshot.className else selectedClassFilter
            val rec = DailyFormativeCsvParser.parseToRecord(
                rawCsv = raw,
                title = "Impor CSV ${CalendarDateUtils.todayIso()}",
                dateIso = CalendarDateUtils.todayIso(),
                className = targetCls,
                category = FormativeCategory.TUGAS
            )
            require(rec.scores.isNotEmpty()) { "Format CSV kosong. Gunakan kolom: Nama,Nilai" }
            onUpdateSnapshot(snapshot.copy(dailyFormatives = listOf(rec) + snapshot.dailyFormatives))
            Toast.makeText(context, "Berhasil impor ${rec.scores.size} nilai harian dari CSV.", Toast.LENGTH_SHORT).show()
        }.onFailure { err ->
            Toast.makeText(context, "Gagal impor CSV: ${err.localizedMessage ?: "format tidak didukung"}", Toast.LENGTH_LONG).show()
        }
    }

    val distinctClasses = remember(snapshot.entries, snapshot.className) {
        (listOf("Semua") + snapshot.entries.map { it.className }.filter { it.isNotBlank() }).distinct()
    }
    val visibleEntries = remember(snapshot.entries, selectedClassFilter) {
        if (selectedClassFilter == "Semua") snapshot.entries
        else snapshot.entries.filter { it.className.equals(selectedClassFilter, ignoreCase = true) }
    }
    val weights = snapshot.weights
    val avgScore = remember(visibleEntries, weights) {
        if (visibleEntries.isEmpty()) 0.0 else visibleEntries.map { it.finalScore(weights) }.average()
    }
    val avgRaw = remember(visibleEntries, weights) {
        if (visibleEntries.isEmpty()) 0.0 else visibleEntries.map { it.rawWeightedScore(weights) }.average()
    }
    val passedCount = remember(visibleEntries, snapshot.kktpThreshold, weights) {
        visibleEntries.count { it.isPassed(snapshot.kktpThreshold, weights) }
    }
    val passPct = if (visibleEntries.isEmpty()) 0 else (passedCount * 100) / visibleEntries.size
    val anyAdjusted = remember(visibleEntries) { visibleEntries.any { it.adjustedFinalScore != null } }

    // Mastery analysis per component
    val componentStats = remember(visibleEntries) {
        if (visibleEntries.isEmpty()) emptyList()
        else listOf(
            "Form" to visibleEntries.map { it.formativeScore }.filter { it > 0 }.ifEmpty { listOf(0.0) }.average(),
            "TP1" to visibleEntries.map { it.tp1Score }.filter { it > 0 }.ifEmpty { listOf(0.0) }.average(),
            "TP2" to visibleEntries.map { it.tp2Score }.filter { it > 0 }.ifEmpty { listOf(0.0) }.average(),
            "STS" to visibleEntries.map { it.stsScore }.filter { it > 0 }.ifEmpty { listOf(0.0) }.average(),
            "SAS" to visibleEntries.map { it.sasScore }.filter { it > 0 }.ifEmpty { listOf(0.0) }.average(),
            "Proyek" to visibleEntries.map { it.projectScore }.filter { it > 0 }.ifEmpty { listOf(0.0) }.average()
        ).filter { it.second > 0.0 }
    }

    if (showCurveDialog) {
        GradebookCurveDialog(
            snapshot = snapshot,
            visibleEntries = visibleEntries,
            profile = profile,
            attendancePercentByStudent = attendancePercentByStudent,
            habitsPercentByStudent = habitsPercentByStudent,
            onApplyCurve = { cfg, updatedAll ->
                onUpdateSnapshot(snapshot.copy(lastCurveConfig = cfg, entries = updatedAll))
                showCurveDialog = false
                Toast.makeText(context, "Katrol nilai (${cfg.method.shortLabel}) berhasil diterapkan. Nilai asli tetap tersimpan.", Toast.LENGTH_SHORT).show()
            },
            onResetToRaw = {
                val resetAll = snapshot.entries.map { it.copy(adjustedFinalScore = null, adjustmentNote = "") }
                onUpdateSnapshot(snapshot.copy(lastCurveConfig = snapshot.lastCurveConfig.copy(method = ScoreCurveMethod.NONE), entries = resetAll))
                showCurveDialog = false
                Toast.makeText(context, "Semua nilai dikembalikan ke nilai asli.", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showCurveDialog = false }
        )
    }

    if (showArchiveDialog) {
        var archiveLabel by remember { mutableStateOf("Ganjil ${profile.academicYear.ifBlank { "2026/2027" }} • ${snapshot.subject}") }
        val fmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")) }
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("Arsip Nilai per Semester") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Simpan salinan penuh nilai multi-kolom & nilai harian saat ini sebagai arsip semester, lalu pulihkan kapan saja.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = archiveLabel,
                        onValueChange = { archiveLabel = it },
                        label = { Text("Label Arsip (mis. Ganjil 2026/2027)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("archive_label_input")
                    )
                    Button(
                        onClick = {
                            onSaveSemesterArchive(archiveLabel.trim().ifBlank { "Arsip ${snapshot.subject}" })
                            Toast.makeText(context, "Snapshot semester berhasil diarsipkan.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_semester_archive_btn")
                    ) {
                        Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Simpan Arsip Saat Ini")
                    }
                    if (semesterArchives.isEmpty()) {
                        Text(
                            "Belum ada arsip semester tersimpan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        semesterArchives.forEach { arc ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(arc.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "${arc.entryCount} nilai • ${arc.formativeCount} harian • ${fmt.format(Date(arc.savedAtMillis))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                val restored = GradebookStore.decodeFromJson(arc.payloadJson)
                                                onRestoreSemesterArchive(restored)
                                                showArchiveDialog = false
                                                Toast.makeText(context, "Arsip '${arc.label}' dimuat.", Toast.LENGTH_SHORT).show()
                                            }.onFailure {
                                                Toast.makeText(context, "Gagal memulihkan arsip.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Restore, contentDescription = "Pulihkan arsip", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = { onDeleteSemesterArchive(arc.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus arsip", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showArchiveDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (showAddDialog || editingEntry != null) {
        val target = editingEntry
        var studentName by remember(target) { mutableStateOf(target?.studentName ?: "") }
        var nisn by remember(target) { mutableStateOf(target?.nisn ?: "") }
        var cls by remember(target) { mutableStateOf(target?.className ?: snapshot.className) }
        var fText by remember(target) { mutableStateOf(target?.formativeScore?.toString() ?: "80") }
        var tugasText by remember(target) { mutableStateOf(target?.tugasScore?.toString() ?: "0") }
        var prakText by remember(target) { mutableStateOf(target?.praktikScore?.toString() ?: "0") }
        var sText by remember(target) { mutableStateOf(target?.summativeScore?.toString() ?: "78") }
        var tp1Text by remember(target) { mutableStateOf(target?.tp1Score?.toString() ?: "0") }
        var tp2Text by remember(target) { mutableStateOf(target?.tp2Score?.toString() ?: "0") }
        var stsText by remember(target) { mutableStateOf(target?.stsScore?.toString() ?: "0") }
        var sasText by remember(target) { mutableStateOf(target?.sasScore?.toString() ?: "0") }
        var pText by remember(target) { mutableStateOf(target?.projectScore?.toString() ?: "82") }
        var remDone by remember(target) { mutableStateOf(target?.remedialDone ?: false) }
        var remText by remember(target) { mutableStateOf(target?.remedialScore?.toString() ?: "0") }
        var note by remember(target) { mutableStateOf(target?.note ?: "") }

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingEntry = null
            },
            title = { Text(if (target == null) "Tambah Nilai Multi-Kolom" else "Edit Nilai Multi-Kolom") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("Nama Peserta Didik") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("grade_student_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = nisn,
                            onValueChange = { nisn = it },
                            label = { Text("NISN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cls,
                            onValueChange = { cls = it },
                            label = { Text("Kelas") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    Text("Formatif & Kinerja", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScoreField("Formatif", fText, { fText = it }, Modifier.weight(1f))
                        ScoreField("Tugas", tugasText, { tugasText = it }, Modifier.weight(1f))
                        ScoreField("Praktik", prakText, { prakText = it }, Modifier.weight(1f))
                    }
                    Text("Sumatif Lingkup Materi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScoreField("Sumatif", sText, { sText = it }, Modifier.weight(1f))
                        ScoreField("TP 1", tp1Text, { tp1Text = it }, Modifier.weight(1f))
                        ScoreField("TP 2", tp2Text, { tp2Text = it }, Modifier.weight(1f))
                    }
                    Text("Ujian & Proyek", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScoreField("STS", stsText, { stsText = it }, Modifier.weight(1f))
                        ScoreField("SAS", sasText, { sasText = it }, Modifier.weight(1f))
                        ScoreField("Proyek", pText, { pText = it }, Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = remDone, onCheckedChange = { remDone = it })
                        Text("Sudah Remedial", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        if (remDone) {
                            ScoreField("Nilai Rem", remText, { remText = it }, Modifier.width(100.dp))
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan Tindak Lanjut") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (studentName.isNotBlank()) {
                            val newEntry = GradebookEntry(
                                id = target?.id ?: "grd_${System.currentTimeMillis()}_${snapshot.entries.size}",
                                studentName = studentName.trim(),
                                nisn = nisn.trim(),
                                className = cls.trim().ifBlank { snapshot.className },
                                subject = snapshot.subject,
                                formativeScore = parseScore(fText),
                                summativeScore = parseScore(sText),
                                projectScore = parseScore(pText),
                                tp1Score = parseScore(tp1Text),
                                tp2Score = parseScore(tp2Text),
                                tugasScore = parseScore(tugasText),
                                praktikScore = parseScore(prakText),
                                stsScore = parseScore(stsText),
                                sasScore = parseScore(sasText),
                                remedialScore = parseScore(remText),
                                remedialDone = remDone,
                                adjustedFinalScore = target?.adjustedFinalScore,
                                adjustmentNote = target?.adjustmentNote ?: "",
                                note = note.trim()
                            )
                            val updated = if (target == null) snapshot.entries + newEntry
                            else snapshot.entries.map { if (it.id == target.id) newEntry else it }
                            onUpdateSnapshot(snapshot.copy(entries = updated))
                            showAddDialog = false
                            editingEntry = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    editingEntry = null
                }) { Text("Batal") }
            }
        )
    }

    if (showFormativeDialog || editingFormative != null) {
        val candidateNames = remember(snapshot.entries, rosterStudents, selectedClassFilter) {
            (snapshot.entries.filter {
                selectedClassFilter == "Semua" || it.className.equals(selectedClassFilter, ignoreCase = true)
            }.map { it.studentName } + rosterStudents.filter {
                selectedClassFilter == "Semua" || it.className.equals(selectedClassFilter, ignoreCase = true)
            }.map { it.name }).distinct().sorted()
        }
        DailyFormativeEditorDialog(
            initial = editingFormative,
            defaultClassName = if (selectedClassFilter == "Semua") snapshot.className else selectedClassFilter,
            candidateStudents = candidateNames,
            onSave = { rec ->
                val next = if (editingFormative == null) {
                    listOf(rec) + snapshot.dailyFormatives
                } else {
                    snapshot.dailyFormatives.map { if (it.id == rec.id) rec else it }
                }
                onUpdateSnapshot(snapshot.copy(dailyFormatives = next))
                showFormativeDialog = false
                editingFormative = null
            },
            onDismiss = {
                showFormativeDialog = false
                editingFormative = null
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize(),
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
                            text = "Buku Nilai Pro & Katrol",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Multi-kolom TP/STS/SAS • Bobot Kustom • Katrol Transparan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenLjkCorrection, modifier = Modifier.size(48.dp).testTag("open_ljk_from_gradebook_btn")) {
                        Icon(Icons.Filled.DocumentScanner, contentDescription = "Koreksi LJK")
                    }
                    IconButton(onClick = { showArchiveDialog = true }, modifier = Modifier.size(48.dp).testTag("open_semester_archive_btn")) {
                        Icon(Icons.Filled.Inventory2, contentDescription = "Arsip semester")
                    }
                    IconButton(onClick = { showWeightsPanel = !showWeightsPanel }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Settings, contentDescription = "Atur bobot nilai")
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${snapshot.subject} • ${if (selectedClassFilter == "Semua") "Semua Kelas" else selectedClassFilter} • KKTP ${snapshot.kktpThreshold.toInt()}",
                    customLogo = schoolLogo
                )
            }

            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Rekap & Katrol", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("gradebook_tab_rekap")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Nilai Harian (${snapshot.dailyFormatives.size})", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("gradebook_tab_harian")
                    )
                }
            }

            if (selectedTab == 1) {
                dailyFormativeItems(
                    snapshot = snapshot,
                    selectedClassFilter = selectedClassFilter,
                    profile = profile,
                    rosterStudents = rosterStudents,
                    onAddClick = { showFormativeDialog = true },
                    onEditClick = { editingFormative = it },
                    onDeleteClick = { id ->
                        onUpdateSnapshot(snapshot.copy(dailyFormatives = snapshot.dailyFormatives.filterNot { it.id == id }))
                    },
                    onSyncToFormativeColumn = { updated ->
                        onUpdateSnapshot(updated)
                        selectedTab = 0
                    },
                    onImportCsvClick = {
                        csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
                    },
                    context = context
                )
            } else {

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = snapshot.subject,
                                onValueChange = { onUpdateSnapshot(snapshot.copy(subject = it)) },
                                label = { Text("Mata Pelajaran") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = snapshot.className,
                                onValueChange = { onUpdateSnapshot(snapshot.copy(className = it)) },
                                label = { Text("Kelas Default") },
                                singleLine = true,
                                modifier = Modifier.weight(0.75f)
                            )
                        }

                        if (distinctClasses.size > 2) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                distinctClasses.forEach { cls ->
                                    FilterChip(
                                        selected = selectedClassFilter == cls,
                                        onClick = { selectedClassFilter = cls },
                                        label = { Text(cls) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = "Batas Ketuntasan (KKTP): ${snapshot.kktpThreshold.toInt()} • ${weights.summaryLabel()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Slider(
                                value = snapshot.kktpThreshold.toFloat(),
                                onValueChange = { onUpdateSnapshot(snapshot.copy(kktpThreshold = it.toInt().toDouble())) },
                                valueRange = 55f..90f,
                                steps = 34
                            )
                        }

                        AnimatedVisibility(visible = showWeightsPanel) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Bobot Nilai Kustom (Total: ${weights.totalPct}%)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    WeightSlider("Formatif/Tugas/Praktik", weights.formativePct) {
                                        onUpdateSnapshot(snapshot.copy(weights = weights.copy(formativePct = it)))
                                    }
                                    WeightSlider("Sumatif/TP1/TP2", weights.summativePct) {
                                        onUpdateSnapshot(snapshot.copy(weights = weights.copy(summativePct = it)))
                                    }
                                    WeightSlider("STS / SAS", weights.examPct) {
                                        onUpdateSnapshot(snapshot.copy(weights = weights.copy(examPct = it)))
                                    }
                                    WeightSlider("Proyek / Kokurikuler", weights.projectPct) {
                                        onUpdateSnapshot(snapshot.copy(weights = weights.copy(projectPct = it)))
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KktpKpi(
                                "Rata-rata",
                                if (anyAdjusted) "${GradebookReportBuilder.formatNum(avgRaw)}→${GradebookReportBuilder.formatNum(avgScore)}"
                                else GradebookReportBuilder.formatNum(avgScore),
                                Modifier.weight(1f)
                            )
                            KktpKpi("Tuntas", "$passedCount / ${visibleEntries.size}", Modifier.weight(1f))
                            KktpKpi("Persentase", "$passPct%", Modifier.weight(1f))
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gradebook_add_student_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tambah Nilai")
                            }
                            Button(
                                onClick = { showCurveDialog = true },
                                enabled = visibleEntries.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gradebook_curve_button")
                            ) {
                                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Katrol Nilai")
                            }
                            if (rosterStudents.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        val existing = snapshot.entries.map { "${it.studentName.lowercase()}|${it.className.lowercase()}" }.toSet()
                                        val added = rosterStudents
                                            .filter { "${it.name.lowercase()}|${it.className.lowercase()}" !in existing }
                                            .mapIndexed { idx, s ->
                                                GradebookEntry(
                                                    id = "grd_${System.currentTimeMillis()}_$idx",
                                                    studentName = s.name,
                                                    nisn = s.nisn,
                                                    className = s.className,
                                                    subject = snapshot.subject
                                                )
                                            }
                                        if (added.isEmpty()) {
                                            Toast.makeText(context, "Semua siswa dari daftar sudah ada.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            onUpdateSnapshot(snapshot.copy(entries = snapshot.entries + added))
                                            Toast.makeText(context, "${added.size} siswa dimuat dari Daftar Siswa.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tarik Siswa")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    ExcelXlsxExporter.exportAndShareGradebookProXlsx(
                                        context = context,
                                        profile = profile,
                                        subject = snapshot.subject,
                                        className = if (selectedClassFilter == "Semua") snapshot.className else selectedClassFilter,
                                        kktpThreshold = snapshot.kktpThreshold,
                                        weights = weights,
                                        entries = visibleEntries,
                                        dailyFormatives = snapshot.dailyFormatives
                                    ).onFailure {
                                        Toast.makeText(context, it.localizedMessage ?: "Gagal ekspor Excel", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("gradebook_export_xlsx_button")
                            ) {
                                Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Excel e-Rapor")
                            }
                            OutlinedButton(
                                onClick = {
                                    val md = GradebookReportBuilder.buildMarkdown(
                                        subject = snapshot.subject,
                                        className = if (selectedClassFilter == "Semua") snapshot.className else selectedClassFilter,
                                        kktpThreshold = snapshot.kktpThreshold,
                                        entries = visibleEntries,
                                        weights = weights
                                    )
                                    DocumentExporter.printMarkdownDocumentPdf(
                                        context = context,
                                        title = "Rekap Nilai & KKTP ${snapshot.subject}",
                                        docTypeLabel = "Buku Nilai Pro",
                                        metadataRows = listOf(
                                            "Mata Pelajaran" to snapshot.subject,
                                            "Kelas" to if (selectedClassFilter == "Semua") "Semua Kelas" else selectedClassFilter,
                                            "Batas KKTP" to "${snapshot.kktpThreshold.toInt()}",
                                            "Ketuntasan" to "$passedCount / ${visibleEntries.size} ($passPct%)"
                                        ),
                                        markdown = md,
                                        profile = profile
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Cetak PDF")
                            }
                        }
                    }
                }
            }

            if (componentStats.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Analisis Daya Serap per Komponen / TP",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            componentStats.forEach { (label, avgVal) ->
                                val fraction = (avgVal / 100.0).toFloat().coerceIn(0f, 1f)
                                val low = avgVal < snapshot.kktpThreshold
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(52.dp))
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (low) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    Text(
                                        GradebookReportBuilder.formatNum(avgVal),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (low) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(36.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (visibleEntries.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Belum ada data nilai siswa", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Tambahkan nilai multi-kolom (TP/STS/SAS/Proyek) atau tarik langsung dari Daftar Siswa CSV/Excel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(visibleEntries, key = { it.id }) { e ->
                    val raw = e.rawWeightedScore(weights)
                    val finalVal = e.finalScore(weights)
                    val passed = e.isPassed(snapshot.kktpThreshold, weights)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (passed) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(e.studentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    DocTypeBadge(text = if (passed) e.kktpLevel(snapshot.kktpThreshold, weights).label else "Perlu Bimbingan")
                                }
                                Text(
                                    text = "${e.className} • Asli ${GradebookReportBuilder.formatNum(raw)} • TP1 ${GradebookReportBuilder.formatNum(e.tp1Score)} • STS ${GradebookReportBuilder.formatNum(e.stsScore)} • SAS ${GradebookReportBuilder.formatNum(e.sasScore)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Akhir: ${GradebookReportBuilder.formatNum(finalVal)}" +
                                        (if (e.remedialDone) " • Rem ${GradebookReportBuilder.formatNum(e.remedialScore)}" else "") +
                                        (e.adjustmentNote.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            IconButton(onClick = { editingEntry = e }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit nilai")
                            }
                            IconButton(
                                onClick = { onUpdateSnapshot(snapshot.copy(entries = snapshot.entries.filterNot { it.id == e.id })) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus nilai", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
            } // end selectedTab == 0

            item { PoweredByFooter() }
        }
    }
}

@Composable
private fun ScoreField(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier
    )
}

@Composable
private fun WeightSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$label ($value%)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(136.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..60f,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun parseScore(text: String): Double = (text.replace(",", ".").toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)

@Composable
private fun KktpKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
