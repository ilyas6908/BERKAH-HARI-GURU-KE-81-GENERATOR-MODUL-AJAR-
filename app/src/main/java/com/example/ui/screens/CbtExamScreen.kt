package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ai.CbtAiGradingRepository
import com.example.data.model.CbtAnalyticsEngine
import com.example.data.model.CbtQuestion
import com.example.data.model.CbtQuestionType
import com.example.data.model.CbtSession
import com.example.data.model.CbtSubmission
import com.example.data.model.GradeColumnKey
import com.example.data.model.RosterStudent
import com.example.data.model.TeacherProfile
import com.example.data.repository.CbtExamSnapshot
import com.example.ui.components.CbtExamExporter
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CbtExamScreen(
    snapshot: CbtExamSnapshot,
    rosterStudents: List<RosterStudent>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onUpdateSnapshot: (CbtExamSnapshot) -> Unit,
    onSendScoresToGradebook: (targetColumn: GradeColumnKey, subject: String, className: String, scores: Map<String, Pair<String, Double>>) -> Unit,
    onOpenExamAnalytics: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiRepo = remember { CbtAiGradingRepository() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeSessionId by remember(snapshot.sessions) {
        mutableStateOf(snapshot.sessions.firstOrNull()?.id ?: "")
    }
    val activeSession = snapshot.sessions.firstOrNull { it.id == activeSessionId }
    val activeSubmissions = remember(snapshot.submissions, activeSessionId) {
        snapshot.submissions.filter { it.sessionId == activeSessionId }
    }

    var showNewSessionDialog by remember { mutableStateOf(false) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }
    var showImportResultDialog by remember { mutableStateOf(false) }
    var targetGradeCol by remember { mutableStateOf(GradeColumnKey.STS) }
    var gradingBusyId by remember { mutableStateOf<String?>(null) }

    if (showNewSessionDialog) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf(profile.defaultSubject.ifBlank { "IPA" }) }
        var cls by remember { mutableStateOf(rosterStudents.firstOrNull()?.className ?: "Kelas 7A") }
        var duration by remember { mutableStateOf("60") }
        var maxViol by remember { mutableStateOf("3") }
        var wa by remember { mutableStateOf("628315882350") }
        var shuffleQ by remember { mutableStateOf(true) }
        var shuffleO by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showNewSessionDialog = false },
            title = { Text("Buat Sesi Ujian Online (CBT)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Judul Ujian (mis. STS IPA Ganjil)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(subject, { subject = it }, label = { Text("Mapel") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(cls, { cls = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(duration, { duration = it }, label = { Text("Durasi (mnt)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(maxViol, { maxViol = it }, label = { Text("Batas Tab") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(wa, { wa = it }, label = { Text("No. WA Tujuan Kirim Hasil (628...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Acak Urutan Soal", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = shuffleQ, onCheckedChange = { shuffleQ = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Acak Opsi Jawaban", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = shuffleO, onCheckedChange = { shuffleO = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val newSession = CbtSession(
                                id = "cbt_${System.currentTimeMillis()}",
                                title = title.trim(),
                                subject = subject.trim().ifBlank { "IPA" },
                                className = cls.trim().ifBlank { "Kelas 7A" },
                                durationMinutes = (duration.toIntOrNull() ?: 60).coerceIn(5, 240),
                                maxViolations = (maxViol.toIntOrNull() ?: 3).coerceIn(1, 10),
                                shuffleQuestions = shuffleQ,
                                shuffleOptions = shuffleO,
                                teacherWhatsApp = wa.trim().ifBlank { "628315882350" }
                            )
                            onUpdateSnapshot(snapshot.copy(sessions = listOf(newSession) + snapshot.sessions))
                            activeSessionId = newSession.id
                            showNewSessionDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Buat Sesi") }
            },
            dismissButton = { TextButton(onClick = { showNewSessionDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddQuestionDialog && activeSession != null) {
        var qType by remember { mutableStateOf(CbtQuestionType.PG) }
        var prompt by remember { mutableStateOf("") }
        var optA by remember { mutableStateOf("") }
        var optB by remember { mutableStateOf("") }
        var optC by remember { mutableStateOf("") }
        var optD by remember { mutableStateOf("") }
        var key by remember { mutableStateOf("A") }
        var rubric by remember { mutableStateOf("") }
        var pts by remember { mutableStateOf("10") }

        AlertDialog(
            onDismissRequest = { showAddQuestionDialog = false },
            title = { Text("Tambah Butir Soal CBT") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CbtQuestionType.entries.forEach { t ->
                            FilterChip(
                                selected = qType == t,
                                onClick = {
                                    qType = t
                                    key = when (t) {
                                        CbtQuestionType.BENAR_SALAH -> "Benar"
                                        CbtQuestionType.PG_KOMPLEKS -> "A,B"
                                        CbtQuestionType.PG -> "A"
                                        else -> ""
                                    }
                                },
                                label = { Text(t.shortLabel) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(prompt, { prompt = it }, label = { Text("Pertanyaan / Stimulus") }, modifier = Modifier.fillMaxWidth())
                    if (qType == CbtQuestionType.PG || qType == CbtQuestionType.PG_KOMPLEKS) {
                        OutlinedTextField(optA, { optA = it }, label = { Text("Opsi A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(optB, { optB = it }, label = { Text("Opsi B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(optC, { optC = it }, label = { Text("Opsi C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(optD, { optD = it }, label = { Text("Opsi D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = key,
                            onValueChange = { key = it },
                            label = { Text(if (qType == CbtQuestionType.PG_KOMPLEKS) "Kunci (A,B)" else "Kunci") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pts,
                            onValueChange = { pts = it },
                            label = { Text("Poin") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.width(86.dp)
                        )
                    }
                    OutlinedTextField(rubric, { rubric = it }, label = { Text("Rubrik / Pembahasan (AI Koreksi)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (prompt.isNotBlank()) {
                            val opts = if (qType == CbtQuestionType.PG || qType == CbtQuestionType.PG_KOMPLEKS) {
                                listOf(optA, optB, optC, optD).filter { it.isNotBlank() }
                            } else emptyList()
                            val newQ = CbtQuestion(
                                id = "q_${System.currentTimeMillis()}",
                                type = qType,
                                prompt = prompt.trim(),
                                options = opts,
                                correctKey = key.trim(),
                                rubricOrExplanation = rubric.trim(),
                                points = (pts.toDoubleOrNull() ?: 10.0).coerceAtLeast(1.0)
                            )
                            val updatedSessions = snapshot.sessions.map {
                                if (it.id == activeSession.id) it.copy(questions = it.questions + newQ) else it
                            }
                            onUpdateSnapshot(snapshot.copy(sessions = updatedSessions))
                            showAddQuestionDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Tambah Soal") }
            },
            dismissButton = { TextButton(onClick = { showAddQuestionDialog = false }) { Text("Batal") } }
        )
    }

    if (showImportResultDialog && activeSession != null) {
        var rawText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportResultDialog = false },
            title = { Text("Impor Hasil Jawaban Siswa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Tempel kode hasil JSON yang dikirim siswa lewat WhatsApp atau file hasil CBT. Mendukung tempel satu atau banyak baris JSON (dipisah baris baru).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text("Kode / JSON Hasil Siswa") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        val parsed = lines.mapNotNull { CbtAnalyticsEngine.parseSubmissionJsonOrCode(it, activeSession.id) }
                            .ifEmpty {
                                listOfNotNull(CbtAnalyticsEngine.parseSubmissionJsonOrCode(rawText, activeSession.id))
                            }
                        if (parsed.isEmpty()) {
                            Toast.makeText(context, "Format kode hasil tidak valid.", Toast.LENGTH_SHORT).show()
                        } else {
                            onUpdateSnapshot(snapshot.copy(submissions = parsed + snapshot.submissions))
                            showImportResultDialog = false
                            Toast.makeText(context, "${parsed.size} hasil siswa berhasil diimpor & dikoreksi otomatis!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Impor & Koreksi") }
            },
            dismissButton = { TextButton(onClick = { showImportResultDialog = false }) { Text("Batal") } }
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
                    Text("Studio Ujian Online (CBT)", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text("Token • Anti-Curang • Analisis Butir • Koreksi Esai AI", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(
                    onClick = onOpenExamAnalytics,
                    modifier = Modifier.size(48.dp).testTag("cbt_header_analytics_btn")
                ) {
                    Icon(Icons.Filled.Analytics, contentDescription = "Analisis, Remedial & Pengayaan")
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                listOf("Sesi", "Pantau", "Analisis", "Cetak").forEachIndexed { idx, lbl ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(lbl, maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cbt_tab_$idx")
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
                        subtitle = activeSession?.let { "${it.title} • Token ${it.token}" } ?: "Buat sesi ujian CBT modern",
                        customLogo = schoolLogo
                    )
                }

                if (snapshot.sessions.isNotEmpty()) {
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            snapshot.sessions.forEach { s ->
                                FilterChip(
                                    selected = s.id == activeSessionId,
                                    onClick = { activeSessionId = s.id },
                                    label = { Text("${s.title.take(18)} (${s.token})") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        item {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { showNewSessionDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("cbt_new_session_btn")) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Buat Sesi Ujian")
                                }
                                if (activeSession != null) {
                                    OutlinedButton(onClick = { showAddQuestionDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Tambah Soal")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val updated = snapshot.sessions.map {
                                                if (it.id == activeSession.id) it.copy(token = CbtAnalyticsEngine.generateToken()) else it
                                            }
                                            onUpdateSnapshot(snapshot.copy(sessions = updated))
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Acak Token")
                                    }
                                }
                            }
                        }

                        if (activeSession == null) {
                            item {
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("Belum ada sesi ujian CBT. Klik 'Buat Sesi Ujian' untuk membuat ruang ujian dengan token, timer, dan anti-curang.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(20.dp))
                                }
                            }
                        } else {
                            item {
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(activeSession.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                                Text("${activeSession.subject} • ${activeSession.className} • ${activeSession.durationMinutes} mnt • Batas tab ${activeSession.maxViolations}x", style = MaterialTheme.typography.bodySmall)
                                            }
                                            DocTypeBadge(text = "TOKEN: ${activeSession.token}")
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    if (activeSession.questions.isEmpty()) {
                                                        Toast.makeText(context, "Tambahkan minimal 1 soal dulu.", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        CbtExamExporter.exportAndShareStudentHtml(context, activeSession, profile)
                                                            .onFailure { Toast.makeText(context, "Gagal ekspor portal HTML.", Toast.LENGTH_SHORT).show() }
                                                    }
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Bagikan Portal Ujian (.html)")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    CbtExamExporter.exportAndSharePackageJson(context, activeSession, profile)
                                                        .onFailure { Toast.makeText(context, "Gagal ekspor paket JSON.", Toast.LENGTH_SHORT).show() }
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Paket .cbt.json")
                                            }
                                        }
                                    }
                                }
                            }

                            items(activeSession.questions, key = { it.id }) { q ->
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                DocTypeBadge(text = q.type.shortLabel)
                                                Text("${q.points.toInt()} poin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            Text(q.prompt, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                            if (q.correctKey.isNotBlank()) {
                                                Text("Kunci: ${q.correctKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                val nextSessions = snapshot.sessions.map {
                                                    if (it.id == activeSession.id) it.copy(questions = it.questions.filterNot { item -> item.id == q.id }) else it
                                                }
                                                onUpdateSnapshot(snapshot.copy(sessions = nextSessions))
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus soal", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (activeSession == null) {
                            item { Text("Pilih atau buat sesi ujian terlebih dahulu.", style = MaterialTheme.typography.bodySmall) }
                        } else {
                            item {
                                val flagged = activeSubmissions.count { it.isFlaggedCheating(activeSession.maxViolations) }
                                val avg = if (activeSubmissions.isEmpty()) 0.0 else activeSubmissions.map { CbtAnalyticsEngine.finalScore100(activeSession, it) }.average()
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        CbtKpi("Mengumpulkan", "${activeSubmissions.size}", Modifier.weight(1f))
                                        CbtKpi("Rata-rata", String.format(Locale.US, "%.1f", avg), Modifier.weight(1f))
                                        CbtKpi("Pelanggaran", "$flagged", Modifier.weight(1f))
                                    }
                                    Button(onClick = { showImportResultDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Impor Kode / JSON Hasil Siswa")
                                    }
                                }
                            }

                            items(activeSubmissions, key = { it.id }) { sub ->
                                val score = CbtAnalyticsEngine.finalScore100(activeSession, sub)
                                val flagged = sub.isFlaggedCheating(activeSession.maxViolations)
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, if (flagged) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(sub.studentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                DocTypeBadge(text = if (flagged) "Waspada (${sub.violationCount}x)" else "Skor ${String.format(Locale.US, "%.1f", score)}")
                                            }
                                            Text("NISN: ${sub.nisn.ifBlank { "-" }} • Waktu: ${sub.durationSeconds / 60} mnt • Pindah tab: ${sub.violationCount}x", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (sub.manualEssayBonus > 0.0) {
                                                Text("Bonus Esai: +${String.format(Locale.US, "%.1f", sub.manualEssayBonus)} poin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        IconButton(onClick = { onUpdateSnapshot(snapshot.copy(submissions = snapshot.submissions.filterNot { it.id == sub.id })) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus hasil", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (activeSession == null) {
                            item { Text("Pilih sesi ujian terlebih dahulu.", style = MaterialTheme.typography.bodySmall) }
                        } else {
                            val analysis = CbtAnalyticsEngine.analyzeItems(activeSession, activeSubmissions)
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Analisis Tingkat Kesukaran & Pengecoh", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Button(
                                        onClick = onOpenExamAnalytics,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cbt_open_exam_analytics_btn")
                                    ) {
                                        Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Buka Analisis 4-Sheet, Remedial & Pengayaan")
                                    }
                                }
                            }
                            items(analysis, key = { it.questionId }) { item ->
                                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            DocTypeBadge(text = "No ${item.number} • ${item.type.shortLabel}")
                                            Text("${item.difficultyLabel} (P=${item.difficultyIndex})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(item.shortPrompt, style = MaterialTheme.typography.bodySmall)
                                        Box(
                                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxWidth(item.difficultyIndex.toFloat().coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        if (item.distractorCounts.isNotEmpty()) {
                                            Text(
                                                "Distribusi: " + item.distractorCounts.entries.sortedBy { it.key }.joinToString(" • ") { "${it.key}:${it.value}" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            val essayQs = activeSession.questions.filter { it.type == CbtQuestionType.URAIAN }
                            if (essayQs.isNotEmpty() && activeSubmissions.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Koreksi Draf Rubrik Esai (AI)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                items(activeSubmissions, key = { "es_${it.id}" }) { sub ->
                                    val q = essayQs.first()
                                    val ans = sub.answers[q.id].orEmpty()
                                    if (ans.isNotBlank()) {
                                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("${sub.studentName} — Esai", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                                Text(ans, style = MaterialTheme.typography.bodySmall)
                                                Button(
                                                    onClick = {
                                                        gradingBusyId = sub.id
                                                        scope.launch {
                                                            aiRepo.draftEssayGrade(q.prompt, q.rubricOrExplanation, q.points, ans)
                                                                .onSuccess { draft ->
                                                                    val updated = snapshot.submissions.map {
                                                                        if (it.id == sub.id) it.copy(manualEssayBonus = draft.suggestedScore) else it
                                                                    }
                                                                    onUpdateSnapshot(snapshot.copy(submissions = updated))
                                                                    Toast.makeText(context, "Draf skor AI: ${draft.suggestedScore}/${q.points} — ${draft.feedback}", Toast.LENGTH_LONG).show()
                                                                }
                                                                .onFailure {
                                                                    Toast.makeText(context, it.localizedMessage ?: "Gagal koreksi AI", Toast.LENGTH_SHORT).show()
                                                                }
                                                            gradingBusyId = null
                                                        }
                                                    },
                                                    enabled = gradingBusyId == null,
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    if (gradingBusyId == sub.id) {
                                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                    } else {
                                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    }
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Beri Draf Skor AI")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        if (activeSession == null) {
                            item { Text("Pilih sesi ujian terlebih dahulu.", style = MaterialTheme.typography.bodySmall) }
                        } else {
                            item {
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("Kirim Nilai 1-Klik ke Buku Nilai Pro", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(GradeColumnKey.TP1, GradeColumnKey.TP2, GradeColumnKey.STS, GradeColumnKey.SAS).forEach { col ->
                                                FilterChip(
                                                    selected = targetGradeCol == col,
                                                    onClick = { targetGradeCol = col },
                                                    label = { Text(col.shortLabel) },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                val mapped = activeSubmissions.associate { sub ->
                                                    sub.studentName to (sub.nisn to CbtAnalyticsEngine.finalScore100(activeSession, sub))
                                                }
                                                onSendScoresToGradebook(targetGradeCol, activeSession.subject, activeSession.className, mapped)
                                            },
                                            enabled = activeSubmissions.isNotEmpty(),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Kirim ${activeSubmissions.size} Nilai ke Kolom ${targetGradeCol.shortLabel}")
                                        }
                                    }
                                }
                            }
                            item {
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Cetak Administrasi Ujian PDF", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val md = CbtAnalyticsEngine.buildParticipantCardsMarkdown(profile, activeSession, rosterStudents)
                                                    DocumentExporter.printMarkdownDocumentPdf(context, "Kartu Peserta ${activeSession.title}", "Kartu Peserta CBT", listOf("Token" to activeSession.token), md, profile)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Kartu Peserta")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val md = CbtAnalyticsEngine.buildAttendanceSheetMarkdown(profile, activeSession, rosterStudents)
                                                    DocumentExporter.printMarkdownDocumentPdf(context, "Daftar Hadir ${activeSession.title}", "Daftar Hadir CBT", listOf("Token" to activeSession.token), md, profile)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Daftar Hadir")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val md = CbtAnalyticsEngine.buildExamMinutesMarkdown(profile, activeSession, activeSubmissions)
                                                    DocumentExporter.printMarkdownDocumentPdf(context, "Berita Acara ${activeSession.title}", "Berita Acara CBT", listOf("Token" to activeSession.token), md, profile)
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Berita Acara")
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
}

@Composable
private fun CbtKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
