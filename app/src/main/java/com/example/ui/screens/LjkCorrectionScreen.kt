package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.LjkAiScannerRepository
import com.example.data.model.CbtSession
import com.example.data.model.ExamAnalyticsEngine
import com.example.data.model.GradeColumnKey
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.LjkExamSession
import com.example.data.model.LjkPresets
import com.example.data.model.LjkReportBuilder
import com.example.data.model.LjkScoringEngine
import com.example.data.model.LjkSnapshot
import com.example.data.model.LjkStudentCorrection
import com.example.data.model.RosterStudent
import com.example.data.model.TeacherProfile
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExamAnalyticsExcelExporter
import com.example.ui.components.LjkBlankPdfExporter
import com.example.ui.components.LjkCorrectionEditorDialog
import com.example.ui.components.LjkIndividualPdfExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.components.ljkAnswerKeyItems
import com.example.ui.components.ljkTemplateItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LjkCorrectionScreen(
    snapshot: LjkSnapshot,
    rosterStudents: List<RosterStudent>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    kktpThreshold: Double = 75.0,
    scannerRepo: LjkAiScannerRepository,
    cbtSessions: List<CbtSession> = emptyList(),
    onOpenExamAnalytics: () -> Unit = {},
    onUpdateSnapshot: (LjkSnapshot) -> Unit,
    onSyncScoresToGradebook: (
        targetColumn: GradeColumnKey,
        examTitle: String,
        subject: String,
        className: String,
        scores: Map<String, Pair<String, Double>>
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val session = snapshot.activeSession()
    val template = session.template
    val answerKey = session.answerKey

    val availableClasses = remember(rosterStudents) {
        rosterStudents.map { it.className.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val classStudents = remember(rosterStudents, template.className) {
        if (template.className.isBlank()) rosterStudents
        else rosterStudents.filter { it.className.equals(template.className, ignoreCase = true) }
            .ifEmpty { rosterStudents }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var quickPgInput by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingTargetStudent by remember { mutableStateOf<RosterStudent?>(null) }
    var editingCorrection by remember { mutableStateOf<LjkStudentCorrection?>(null) }
    var editingPreviewPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var scanModeForLauncher by remember { mutableStateOf("student") } // "student", "template", or "key"
    var showCbtKeyDialog by remember { mutableStateOf(false) }

    fun updateActiveSession(transform: (LjkExamSession) -> LjkExamSession) {
        val nextSession = transform(session)
        val exists = snapshot.sessions.any { it.id == nextSession.id }
        val nextList = if (exists) {
            snapshot.sessions.map { if (it.id == nextSession.id) nextSession else it }
        } else {
            listOf(nextSession) + snapshot.sessions
        }
        onUpdateSnapshot(snapshot.copy(sessions = nextList, activeSessionId = nextSession.id))
    }

    fun upsertCorrection(saved: LjkStudentCorrection) {
        updateActiveSession { s ->
            val existingIdx = s.corrections.indexOfFirst {
                it.id == saved.id || (saved.nisn.isNotBlank() && it.nisn == saved.nisn) ||
                    it.studentName.equals(saved.studentName, ignoreCase = true)
            }
            val nextList = s.corrections.toMutableList()
            if (existingIdx >= 0) nextList[existingIdx] = saved else nextList.add(saved)
            s.copy(corrections = nextList)
        }
    }

    fun handleBitmapResult(bmp: Bitmap?) {
        if (bmp == null) return
        scope.launch {
            isScanning = true
            statusMessage = when (scanModeForLauncher) {
                "template" -> "AI sedang mendeteksi struktur template LJK..."
                "key" -> "AI sedang membaca kunci jawaban dari foto LJK Kunci..."
                else -> "AI sedang membaca bulatan & identitas LJK siswa..."
            }
            when (scanModeForLauncher) {
                "template" -> {
                    scannerRepo.detectTemplateFromPhoto(bmp, template)
                        .onSuccess { detected ->
                            updateActiveSession { it.copy(template = detected) }
                            statusMessage = "Template terdeteksi: ${detected.summaryBadge()}"
                            Toast.makeText(context, "Template LJK berhasil dideteksi!", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure { err ->
                            statusMessage = "Gagal membaca template: ${err.localizedMessage ?: "coba foto lebih jelas"}"
                        }
                }
                "key" -> {
                    scannerRepo.scanAnswerKeyFromPhoto(bmp, template)
                        .onSuccess { detectedKey ->
                            updateActiveSession { it.copy(answerKey = detectedKey) }
                            val cnt = detectedKey.configuredKeyCount(template)
                            statusMessage = "Kunci jawaban terbaca: $cnt butir kunci."
                            Toast.makeText(context, "Kunci jawaban ($cnt) berhasil dipindai!", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure { err ->
                            statusMessage = "Gagal membaca kunci: ${err.localizedMessage ?: "pastikan bulatan kunci jelas"}"
                        }
                }
                else -> {
                    scannerRepo.scanStudentLjk(bmp, template, classStudents, pendingTargetStudent)
                        .onSuccess { res ->
                            editingCorrection = res.correction
                            editingPreviewPhoto = bmp
                            val matchInfo = res.matchedStudent?.let { "Cocok ke: ${it.name}" } ?: "Pilih nama siswa secara manual"
                            statusMessage = "${res.summaryNote} • $matchInfo"
                        }
                        .onFailure { err ->
                            statusMessage = "Gagal memindai LJK: ${err.localizedMessage ?: "pastikan pencahayaan cukup"}"
                        }
                }
            }
            isScanning = false
            pendingTargetStudent = null
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
            handleBitmapResult(bmp)
        }
    }

    val batchPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(35)) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            isScanning = true
            var successCount = 0
            var failCount = 0
            val accumulated = session.corrections.toMutableList()
            uris.forEachIndexed { idx, uri ->
                statusMessage = "Batch scan ${idx + 1}/${uris.size}..."
                val bmp = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
                if (bmp == null) {
                    failCount++
                } else {
                    scannerRepo.scanStudentLjk(bmp, template, classStudents, null)
                        .onSuccess { res ->
                            val saved = res.correction.copy(
                                studentName = res.correction.studentName.ifBlank { "Siswa Scan #${idx + 1}" },
                                scanSourceLabel = "Batch AI"
                            )
                            val existingIdx = accumulated.indexOfFirst {
                                (saved.nisn.isNotBlank() && it.nisn == saved.nisn) ||
                                    it.studentName.equals(saved.studentName, ignoreCase = true)
                            }
                            if (existingIdx >= 0) accumulated[existingIdx] = saved else accumulated.add(saved)
                            successCount++
                        }
                        .onFailure {
                            failCount++
                        }
                }
            }
            updateActiveSession { it.copy(corrections = accumulated) }
            statusMessage = "Batch selesai: $successCount berhasil" + if (failCount > 0) ", $failCount gagal." else "."
            Toast.makeText(context, "Batch scan selesai: $successCount/${uris.size} LJK tersimpan.", Toast.LENGTH_LONG).show()
            isScanning = false
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        handleBitmapResult(bmp)
    }

    if (showCbtKeyDialog) {
        AlertDialog(
            onDismissRequest = { showCbtKeyDialog = false },
            title = { Text("Tarik Kunci Jawaban dari Ujian CBT") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pilih sesi CBT untuk menyalin kunci jawaban PG/PGK/B-S ke template LJK ini:", style = MaterialTheme.typography.bodySmall)
                    cbtSessions.forEach { cbt ->
                        OutlinedButton(
                            onClick = {
                                val importedKey = LjkScoringEngine.importKeyFromCbtSession(cbt, template)
                                updateActiveSession { it.copy(answerKey = importedKey) }
                                showCbtKeyDialog = false
                                val cnt = importedKey.configuredKeyCount(template)
                                statusMessage = "Kunci disalin dari CBT '${cbt.title}' ($cnt butir)."
                                Toast.makeText(context, "Kunci CBT disalin ($cnt butir).", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${cbt.title} • ${cbt.questions.size} soal", maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCbtKeyDialog = false }) { Text("Tutup") }
            }
        )
    }

    editingCorrection?.let { active ->
        LjkCorrectionEditorDialog(
            initial = active,
            template = template,
            answerKey = answerKey,
            classStudents = classStudents,
            previewPhoto = editingPreviewPhoto,
            onSave = { saved ->
                upsertCorrection(saved)
                editingCorrection = null
                editingPreviewPhoto = null
                Toast.makeText(context, "Skor ${saved.studentName} tersimpan.", Toast.LENGTH_SHORT).show()
            },
            onDismiss = {
                editingCorrection = null
                editingPreviewPhoto = null
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .testTag("ljk_correction_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PoweredByHeaderBanner(
                    subtitle = "Koreksi LJK • Scan Foto AI & Manual • ${template.subject}",
                    customLogo = schoolLogo
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ljk_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Koreksi LJK Pintar", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "${template.summaryBadge()} • Kunci: ${answerKey.configuredKeyCount(template)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (statusMessage != null || isScanning) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isScanning) CircularProgressIndicator(strokeWidth = 2.dp)
                            Text(statusMessage.orEmpty(), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                    listOf("Template", "Kunci", "Scan & Koreksi", "Rekap & Sinkron").forEachIndexed { idx, lbl ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(lbl, maxLines = 1) },
                            modifier = Modifier.testTag("ljk_tab_$idx")
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> ljkTemplateItems(
                    template = template,
                    availableClasses = availableClasses,
                    isScanningTemplate = isScanning,
                    onApplyPreset = { preset ->
                        updateActiveSession { s -> s.copy(template = preset) }
                        Toast.makeText(context, "Preset diterapkan: ${preset.name}", Toast.LENGTH_SHORT).show()
                    },
                    onUpdateTemplate = { next -> updateActiveSession { it.copy(template = next) } },
                    onScanTemplateGallery = {
                        scanModeForLauncher = "template"
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onScanTemplateCamera = {
                        scanModeForLauncher = "template"
                        cameraLauncher.launch(null)
                    },
                    onExportBlankPdf = {
                        LjkBlankPdfExporter.exportAndShare(context, template, profile, schoolLogo)
                            .onFailure { Toast.makeText(context, "Gagal membuat PDF: ${it.localizedMessage}", Toast.LENGTH_SHORT).show() }
                    }
                )

                1 -> ljkAnswerKeyItems(
                    template = template,
                    answerKey = answerKey,
                    quickPgInput = quickPgInput,
                    isScanningKey = isScanning && scanModeForLauncher == "key",
                    hasCbtSessions = cbtSessions.isNotEmpty(),
                    onQuickPgInputChange = { quickPgInput = it },
                    onApplyQuickPg = {
                        val parsed = LjkScoringEngine.parseQuickPgKeyString(quickPgInput, template)
                        if (parsed.isEmpty()) {
                            Toast.makeText(context, "Format kunci PG tidak terbaca.", Toast.LENGTH_SHORT).show()
                        } else {
                            updateActiveSession { it.copy(answerKey = it.answerKey.copy(pg = it.answerKey.pg + parsed)) }
                            Toast.makeText(context, "${parsed.size} kunci PG berhasil diterapkan.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onScanKeyPhoto = {
                        scanModeForLauncher = "key"
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onImportKeyFromCbt = { showCbtKeyDialog = true },
                    onUpdateKey = { nextKey -> updateActiveSession { it.copy(answerKey = nextKey) } }
                )

                2 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DocTypeBadge(text = "SCAN FOTO AI + KOREKSI MANUAL")
                                Text(
                                    "Koreksi Lembar Jawaban (${template.className})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    "Target sinkron: ${template.targetColumn.label} • ${session.corrections.size}/${classStudents.size.coerceAtLeast(session.corrections.size)} siswa terdata.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            pendingTargetStudent = null
                                            scanModeForLauncher = "student"
                                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        enabled = !isScanning,
                                        modifier = Modifier.weight(1f).testTag("ljk_scan_student_gallery_btn")
                                    ) {
                                        Icon(Icons.Filled.DocumentScanner, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Scan Foto")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pendingTargetStudent = null
                                            scanModeForLauncher = "student"
                                            cameraLauncher.launch(null)
                                        },
                                        enabled = !isScanning,
                                        modifier = Modifier.weight(1f).testTag("ljk_scan_student_cam_btn")
                                    ) {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Kamera")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            batchPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        enabled = !isScanning,
                                        modifier = Modifier.weight(1f).testTag("ljk_batch_scan_btn")
                                    ) {
                                        Icon(Icons.Filled.Collections, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Scan Batch (1 Kelas)", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            editingPreviewPhoto = null
                                            editingCorrection = LjkStudentCorrection(
                                                id = "ljk_m_${System.currentTimeMillis()}",
                                                studentName = "",
                                                className = template.className,
                                                scanSourceLabel = "Manual"
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("ljk_add_manual_btn")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Manual", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    if (classStudents.isNotEmpty()) {
                        item {
                            Text(
                                "Daftar Siswa ${template.className} (Ketuk untuk Scan / Koreksi)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        items(classStudents, key = { "ros_${it.id}" }) { stu ->
                            val existing = session.corrections.firstOrNull {
                                (stu.nisn.isNotBlank() && it.nisn == stu.nisn) ||
                                    it.studentName.equals(stu.name, ignoreCase = true)
                            }
                            val bd = existing?.let { LjkScoringEngine.scoreStudent(template, answerKey, it) }
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (existing != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (existing != null) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = "Sudah dikoreksi", tint = MaterialTheme.colorScheme.primary)
                                            }
                                            Text(stu.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        }
                                        Text(
                                            if (bd != null) "Nilai: ${GradebookReportBuilder.formatNum(bd.finalScore100)} • PG ${bd.pgCorrect}/${bd.pgTotal} • ${existing.scanSourceLabel}"
                                            else "NISN: ${stu.nisn.ifBlank { "-" }} • Belum dikoreksi",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                        if (existing != null) {
                                            IconButton(onClick = {
                                                LjkIndividualPdfExporter.printIndividualReport(
                                                    context = context,
                                                    template = template,
                                                    answerKey = answerKey,
                                                    correction = existing,
                                                    kktpThreshold = kktpThreshold,
                                                    enrichmentThreshold = session.enrichmentThreshold,
                                                    profile = profile
                                                )
                                            }) {
                                                Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF Mini ${stu.name}")
                                            }
                                        }
                                        IconButton(onClick = {
                                            pendingTargetStudent = stu
                                            scanModeForLauncher = "student"
                                            cameraLauncher.launch(null)
                                        }) {
                                            Icon(Icons.Filled.CameraAlt, contentDescription = "Foto LJK ${stu.name}")
                                        }
                                        IconButton(onClick = {
                                            editingPreviewPhoto = null
                                            editingCorrection = existing ?: LjkStudentCorrection(
                                                id = "ljk_m_${System.currentTimeMillis()}",
                                                studentName = stu.name,
                                                nisn = stu.nisn,
                                                className = stu.className,
                                                scanSourceLabel = "Manual"
                                            )
                                        }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Koreksi ${stu.name}")
                                        }
                                    }
                                }
                            }
                        }
                    } else if (session.corrections.isEmpty()) {
                        item {
                            Text(
                                "Belum ada daftar siswa untuk kelas ini. Tambahkan siswa di menu Daftar Siswa atau gunakan Scan Foto / Input Manual di atas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Show any extra corrections not in roster
                    val extraCorrections = session.corrections.filter { c ->
                        classStudents.none { s ->
                            (s.nisn.isNotBlank() && s.nisn == c.nisn) ||
                                s.name.equals(c.studentName, ignoreCase = true)
                        }
                    }
                    if (extraCorrections.isNotEmpty()) {
                        item {
                            Text("Hasil Koreksi Lainnya", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                        items(extraCorrections, key = { it.id }) { c ->
                            val bd = LjkScoringEngine.scoreStudent(template, answerKey, c)
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.studentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "Nilai: ${GradebookReportBuilder.formatNum(bd.finalScore100)} • PG ${bd.pgCorrect}/${bd.pgTotal} • ${c.scanSourceLabel}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    IconButton(onClick = {
                                        LjkIndividualPdfExporter.printIndividualReport(
                                            context = context,
                                            template = template,
                                            answerKey = answerKey,
                                            correction = c,
                                            kktpThreshold = kktpThreshold,
                                            enrichmentThreshold = session.enrichmentThreshold,
                                            profile = profile
                                        )
                                    }) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF Mini ${c.studentName}")
                                    }
                                    IconButton(onClick = { editingPreviewPhoto = null; editingCorrection = c }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = {
                                        updateActiveSession { s -> s.copy(corrections = s.corrections.filterNot { it.id == c.id }) }
                                    }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    val scored = session.corrections.map { it to LjkScoringEngine.scoreStudent(template, answerKey, it) }
                    val avg = if (scored.isEmpty()) 0.0 else scored.map { it.second.finalScore100 }.average()
                    val passed = scored.count { it.second.finalScore100 >= kktpThreshold }
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Ringkasan & Sinkronisasi Nilai", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "${scored.size} siswa • Rata-rata ${GradebookReportBuilder.formatNum(avg)} • Tuntas (≥${GradebookReportBuilder.formatNum(kktpThreshold)}): $passed/${scored.size}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    "Tujuan: ${template.subject} • ${template.className} • Kolom ${template.targetColumn.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        if (scored.isEmpty()) {
                                            Toast.makeText(context, "Belum ada hasil koreksi untuk disinkronkan.", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        val map = scored.associate { (c, bd) ->
                                            c.studentName to (c.nisn to bd.finalScore100)
                                        }
                                        updateActiveSession { it.copy(lastSyncedAtMillis = System.currentTimeMillis()) }
                                        onSyncScoresToGradebook(
                                            template.targetColumn,
                                            template.examTitle,
                                            template.subject,
                                            template.className,
                                            map
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("ljk_sync_gradebook_btn")
                                ) {
                                    Icon(Icons.Filled.Sync, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sinkron ke Daftar Nilai (${template.targetColumn.shortLabel})")
                                }
                                Button(
                                    onClick = onOpenExamAnalytics,
                                    modifier = Modifier.fillMaxWidth().testTag("ljk_open_analytics_btn")
                                ) {
                                    Icon(Icons.Filled.Analytics, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Buka Analisis, Remedial & Pengayaan")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            val report = ExamAnalyticsEngine.fromLjkSession(
                                                session = session,
                                                kktpThreshold = kktpThreshold,
                                                enrichmentThreshold = session.enrichmentThreshold
                                            )
                                            ExamAnalyticsExcelExporter.exportAndShare(context, report, profile)
                                                .onFailure {
                                                    Toast.makeText(context, "Gagal ekspor Excel: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                                                }
                                        },
                                        modifier = Modifier.weight(1f).testTag("ljk_export_excel_4sheet_btn")
                                    ) {
                                        Icon(Icons.Filled.TableView, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Excel 4-Sheet", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val md = LjkReportBuilder.buildCorrectionRecapMarkdown(session, kktpThreshold)
                                            DocumentExporter.printMarkdownDocumentPdf(
                                                context = context,
                                                title = "Rekap Koreksi LJK ${template.subject} ${template.className}",
                                                docTypeLabel = "Rekap Koreksi LJK",
                                                metadataRows = listOf(
                                                    "Sekolah" to profile.schoolName.ifBlank { "-" },
                                                    "Mata Pelajaran" to template.subject,
                                                    "Kelas" to template.className,
                                                    "Target Nilai" to template.targetColumn.label,
                                                    "Jumlah Siswa" to "${scored.size}"
                                                ),
                                                markdown = md,
                                                profile = profile
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("ljk_export_recap_pdf_btn")
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("PDF Rekap", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    val analysis = LjkScoringEngine.analyzePgItems(template, answerKey, session.corrections)
                    if (analysis.isNotEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Analisis Butir Soal PG (Tersulit di Atas)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    analysis.sortedBy { it.correctPct }.take(10).forEach { row ->
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(row.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                                                Text("${row.correctCount}/${row.totalStudents} (${row.correctPct}%)", style = MaterialTheme.typography.labelSmall)
                                            }
                                            LinearProgressIndicator(
                                                progress = { (row.correctPct / 100f).coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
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
