package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.EnrichmentOverride
import com.example.data.model.EnrichmentPlanEntry
import com.example.data.model.ExamAnalyticsEngine
import com.example.data.model.ExamAnalyticsExcelImporter
import com.example.data.model.ExamAnalyticsReport
import com.example.data.model.ExamAnalyticsReportBuilder
import com.example.data.model.GradeColumnKey
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.ItemDifficultyCategory
import com.example.data.model.LjkSnapshot
import com.example.data.model.RemedialOverride
import com.example.data.model.RemedialPlanEntry
import com.example.data.model.TeacherProfile
import com.example.data.repository.CbtExamSnapshot
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExamAnalyticsExcelExporter
import com.example.ui.components.ExamFollowUpWhatsApp
import com.example.ui.components.ItemDistractorBreakdownRow
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.components.ScoreDistributionHistogramCard
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamAnalyticsRemedialScreen(
    ljkSnapshot: LjkSnapshot,
    cbtSnapshot: CbtExamSnapshot,
    kktpThreshold: Double,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    initialSource: String = "LJK", // "LJK", "CBT", or "IMPOR"
    onUpdateLjkSnapshot: (LjkSnapshot) -> Unit,
    onSyncFinalScoresToGradebook: (
        targetColumn: GradeColumnKey,
        examTitle: String,
        subject: String,
        className: String,
        scores: Map<String, Pair<String, Double>>
    ) -> Unit = { _, _, _, _, _ -> },
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeLjk = ljkSnapshot.activeSession()
    var selectedSource by remember(initialSource) { mutableStateOf(initialSource) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var cbtSessionId by remember(cbtSnapshot.sessions) { mutableStateOf(cbtSnapshot.sessions.firstOrNull()?.id.orEmpty()) }
    var enrichmentLimit by remember(activeLjk.enrichmentThreshold) { mutableStateOf(activeLjk.enrichmentThreshold) }
    var customKktp by remember(kktpThreshold) { mutableStateOf(kktpThreshold) }
    var syncTargetColumn by remember(activeLjk.template.targetColumn) { mutableStateOf(activeLjk.template.targetColumn) }

    var importedBaseReport by remember { mutableStateOf<ExamAnalyticsReport?>(null) }
    var externalRemedialOverrides by remember { mutableStateOf<Map<String, RemedialOverride>>(emptyMap()) }
    var externalEnrichmentOverrides by remember { mutableStateOf<Map<String, EnrichmentOverride>>(emptyMap()) }

    var editingRemedial by remember { mutableStateOf<RemedialPlanEntry?>(null) }
    var editingEnrichment by remember { mutableStateOf<EnrichmentPlanEntry?>(null) }
    var waPreviewPayload by remember { mutableStateOf<Pair<String, String>?>(null) } // title to message

    val excelImporterLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            ExamAnalyticsExcelImporter.importFromUri(
                context = context,
                uri = uri,
                defaultSubject = activeLjk.template.subject,
                defaultClassName = activeLjk.template.className,
                academicYear = profile.academicYear.ifBlank { "2026/2027" },
                examDate = CalendarDateUtils.todayIso(),
                kktpThreshold = customKktp,
                enrichmentThreshold = enrichmentLimit
            ).onSuccess { parsed ->
                importedBaseReport = parsed
                externalRemedialOverrides = parsed.remedialList.associate {
                    it.studentKey to RemedialOverride(it.weakTopicOrTp, it.remedialMethod, it.remedialScore)
                }
                externalEnrichmentOverrides = emptyMap()
                selectedSource = "IMPOR"
                Toast.makeText(context, "Berhasil impor ${parsed.totalStudents} siswa & ${parsed.itemStats.size} butir soal.", Toast.LENGTH_LONG).show()
            }.onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: "Gagal membaca file Excel/CSV.", Toast.LENGTH_LONG).show()
            }
        }
    }

    val activeCbt = cbtSnapshot.sessions.firstOrNull { it.id == cbtSessionId } ?: cbtSnapshot.sessions.firstOrNull()
    val report = remember(
        selectedSource, activeLjk, activeCbt, cbtSnapshot.submissions,
        importedBaseReport, externalRemedialOverrides, externalEnrichmentOverrides,
        customKktp, enrichmentLimit
    ) {
        when {
            selectedSource == "IMPOR" && importedBaseReport != null -> ExamAnalyticsEngine.buildWithOverrides(
                base = importedBaseReport!!,
                kktpThreshold = customKktp,
                enrichmentThreshold = enrichmentLimit,
                remedialOverrides = externalRemedialOverrides,
                enrichmentOverrides = externalEnrichmentOverrides
            )
            selectedSource == "CBT" && activeCbt != null -> {
                val base = ExamAnalyticsEngine.fromCbtSession(
                    session = activeCbt,
                    submissions = cbtSnapshot.submissions.filter { it.sessionId == activeCbt.id },
                    kktpThreshold = customKktp,
                    enrichmentThreshold = enrichmentLimit,
                    academicYear = profile.academicYear.ifBlank { "2026/2027" },
                    examDate = CalendarDateUtils.todayIso()
                )
                ExamAnalyticsEngine.buildWithOverrides(
                    base = base,
                    kktpThreshold = customKktp,
                    enrichmentThreshold = enrichmentLimit,
                    remedialOverrides = externalRemedialOverrides,
                    enrichmentOverrides = externalEnrichmentOverrides
                )
            }
            else -> ExamAnalyticsEngine.fromLjkSession(
                session = activeLjk,
                kktpThreshold = customKktp,
                enrichmentThreshold = enrichmentLimit,
                examDate = CalendarDateUtils.todayIso()
            )
        }
    }

    fun saveRemedialOverride(key: String, ov: RemedialOverride) {
        if (selectedSource == "LJK") {
            val updated = activeLjk.copy(remedialOverrides = activeLjk.remedialOverrides + (key to ov))
            onUpdateLjkSnapshot(ljkSnapshot.copy(sessions = ljkSnapshot.sessions.map { if (it.id == updated.id) updated else it }))
        } else {
            externalRemedialOverrides = externalRemedialOverrides + (key to ov)
        }
    }

    fun saveEnrichmentOverride(key: String, ov: EnrichmentOverride) {
        if (selectedSource == "LJK") {
            val updated = activeLjk.copy(enrichmentOverrides = activeLjk.enrichmentOverrides + (key to ov))
            onUpdateLjkSnapshot(ljkSnapshot.copy(sessions = ljkSnapshot.sessions.map { if (it.id == updated.id) updated else it }))
        } else {
            externalEnrichmentOverrides = externalEnrichmentOverrides + (key to ov)
        }
    }

    waPreviewPayload?.let { (title, msg) ->
        var phone by remember(title) { mutableStateOf("") }
        var body by remember(title) { mutableStateOf(msg) }
        AlertDialog(
            onDismissRequest = { waPreviewPayload = null },
            title = { Text("Kirim WA: $title") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("No. WA Ortu (Opsional, 08...)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Isi Pesan Orang Tua") },
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    ExamFollowUpWhatsApp.sendOrShare(context, body, phone)
                    waPreviewPayload = null
                }) { Text(if (phone.isBlank()) "Pilih Kontak WA" else "Buka WhatsApp") }
            },
            dismissButton = { TextButton(onClick = { waPreviewPayload = null }) { Text("Batal") } }
        )
    }

    editingRemedial?.let { entry ->
        var weakTp by remember(entry.studentKey) { mutableStateOf(entry.weakTopicOrTp) }
        var method by remember(entry.studentKey) { mutableStateOf(entry.remedialMethod) }
        var remScoreTxt by remember(entry.studentKey) { mutableStateOf(entry.remedialScore?.let { GradebookReportBuilder.formatNum(it) } ?: "") }
        AlertDialog(
            onDismissRequest = { editingRemedial = null },
            title = { Text("Tindak Lanjut Remedial") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${entry.studentName} • Nilai Awal: ${GradebookReportBuilder.formatNum(entry.initialScore)}", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(weakTp, { weakTp = it }, label = { Text("TP / Soal Belum Dikuasai") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(method, { method = it }, label = { Text("Bentuk Pembelajaran Remedial") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExamAnalyticsEngine.defaultRemedialMethods.forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.take(18)) })
                        }
                    }
                    OutlinedTextField(
                        value = remScoreTxt,
                        onValueChange = { remScoreTxt = it },
                        label = { Text("Nilai Remedial (Akhir = MAX)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val ov = RemedialOverride(
                        weakTopicOrTp = weakTp.trim(),
                        remedialMethod = method.trim().ifBlank { ExamAnalyticsEngine.defaultRemedialMethods.first() },
                        remedialScore = remScoreTxt.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 100.0)
                    )
                    saveRemedialOverride(entry.studentKey, ov)
                    editingRemedial = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editingRemedial = null }) { Text("Batal") } }
        )
    }

    editingEnrichment?.let { entry ->
        var act by remember(entry.studentKey) { mutableStateOf(entry.enrichmentActivity) }
        var prod by remember(entry.studentKey) { mutableStateOf(entry.productResult) }
        var note by remember(entry.studentKey) { mutableStateOf(entry.teacherNote) }
        AlertDialog(
            onDismissRequest = { editingEnrichment = null },
            title = { Text("Program Pengayaan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${entry.studentName} • Nilai: ${GradebookReportBuilder.formatNum(entry.examScore)}", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(act, { act = it }, label = { Text("Bentuk Kegiatan Pengayaan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(prod, { prod = it }, label = { Text("Produk / Hasil Pengayaan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Catatan / Apresiasi Guru") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    saveEnrichmentOverride(
                        entry.studentKey,
                        EnrichmentOverride(
                            enrichmentActivity = act.trim().ifBlank { ExamAnalyticsEngine.defaultEnrichmentActivities.first() },
                            productResult = prod.trim(),
                            teacherNote = note.trim()
                        )
                    )
                    editingEnrichment = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editingEnrichment = null }) { Text("Batal") } }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 900.dp).fillMaxSize().testTag("exam_analytics_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PoweredByHeaderBanner(
                    subtitle = "Analisis Butir Soal, Remedial & Pengayaan • Kurikulum Merdeka",
                    customLogo = schoolLogo
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("exam_analytics_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Analisis Ujian & Remedial", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text("${report.sourceLabel} • ${report.subject} • ${report.className}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(selected = selectedSource == "LJK", onClick = { selectedSource = "LJK" }, label = { Text("LJK (${activeLjk.corrections.size})") })
                            FilterChip(selected = selectedSource == "CBT", onClick = { selectedSource = "CBT" }, label = { Text("CBT (${cbtSnapshot.submissions.size})") })
                            if (importedBaseReport != null) {
                                FilterChip(selected = selectedSource == "IMPOR", onClick = { selectedSource = "IMPOR" }, label = { Text("Impor (${importedBaseReport!!.totalStudents})") })
                            }
                        }
                        if (selectedSource == "CBT" && cbtSnapshot.sessions.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                cbtSnapshot.sessions.forEach { s ->
                                    FilterChip(selected = s.id == cbtSessionId, onClick = { cbtSessionId = s.id }, label = { Text(s.title.take(20)) })
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    ExamAnalyticsExcelExporter.exportAndShare(context, report, profile)
                                        .onFailure { Toast.makeText(context, "Gagal ekspor Excel: ${it.localizedMessage}", Toast.LENGTH_SHORT).show() }
                                },
                                modifier = Modifier.weight(1f).testTag("export_analytics_xlsx_btn")
                            ) {
                                Icon(Icons.Filled.TableView, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Excel 4-Sheet", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    excelImporterLauncher.launch(
                                        arrayOf(
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "application/octet-stream"
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("import_analytics_xlsx_btn")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Impor XLSX", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val md = ExamAnalyticsReportBuilder.buildFullMarkdown(report)
                                DocumentExporter.printMarkdownDocumentPdf(
                                    context = context,
                                    title = "Analisis Butir, Remedial & Pengayaan ${report.subject}",
                                    docTypeLabel = "Analisis Butir & Remedial",
                                    metadataRows = listOf(
                                        "Sekolah" to profile.schoolName.ifBlank { "-" },
                                        "Sumber" to report.sourceLabel,
                                        "Mapel / Kelas" to "${report.subject} / ${report.className}",
                                        "KKTP / Pengayaan" to "${GradebookReportBuilder.formatNum(customKktp)} / ${GradebookReportBuilder.formatNum(enrichmentLimit)}"
                                    ),
                                    markdown = md,
                                    profile = profile
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("export_analytics_pdf_btn")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Cetak PDF Resmi (Termasuk Sebaran & Pengecoh)")
                        }
                    }
                }
            }

            item {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                    listOf(
                        "1. Identitas",
                        "2. Analisis (${report.itemStats.size})",
                        "3. Remedial (${report.remedialList.size})",
                        "4. Pengayaan (${report.enrichmentList.size})"
                    ).forEachIndexed { idx, lbl ->
                        Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(lbl, maxLines = 1) }, modifier = Modifier.testTag("analytics_tab_$idx"))
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DocTypeBadge(text = "FORMAT KURIKULUM MERDEKA • KEMENDIKDASMEN")
                                Text("Ringkasan Hasil Kelas (Otomatis)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    StatMiniBox("Rata-rata", GradebookReportBuilder.formatNum(report.averageScore), Modifier.weight(1f))
                                    StatMiniBox("Tuntas", "${report.tuntasCount}/${report.totalStudents}", Modifier.weight(1f))
                                    StatMiniBox("Klasikal", "${GradebookReportBuilder.formatNum(report.classicalMasteryPct)}%", Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    StatMiniBox("Tertinggi", GradebookReportBuilder.formatNum(report.highestScore), Modifier.weight(1f))
                                    StatMiniBox("Terendah", GradebookReportBuilder.formatNum(report.lowestScore), Modifier.weight(1f))
                                    StatMiniBox("Rem / Kaya", "${report.remedialCount} / ${report.pengayaanCount}", Modifier.weight(1f))
                                }
                                if (report.remedialList.any { it.remedialScore != null }) {
                                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            "Pasca Remedial (MAX): Rata-rata ${GradebookReportBuilder.formatNum(report.postRemedialAverage)} • Tuntas ${report.postRemedialTuntasCount}/${report.totalStudents} (${GradebookReportBuilder.formatNum(report.postRemedialMasteryPct)}%)",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                var kktpTxt by remember(customKktp) { mutableStateOf(GradebookReportBuilder.formatNum(customKktp)) }
                                var enrTxt by remember(enrichmentLimit) { mutableStateOf(GradebookReportBuilder.formatNum(enrichmentLimit)) }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = kktpTxt,
                                        onValueChange = {
                                            kktpTxt = it
                                            it.replace(',', '.').toDoubleOrNull()?.let { v -> customKktp = v.coerceIn(1.0, 99.0) }
                                        },
                                        label = { Text("KKTP (Tuntas)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = enrTxt,
                                        onValueChange = {
                                            enrTxt = it
                                            it.replace(',', '.').toDoubleOrNull()?.let { v ->
                                                val clamped = v.coerceIn(50.0, 100.0)
                                                enrichmentLimit = clamped
                                                val upd = activeLjk.copy(enrichmentThreshold = clamped)
                                                onUpdateLjkSnapshot(ljkSnapshot.copy(sessions = ljkSnapshot.sessions.map { s -> if (s.id == upd.id) upd else s }))
                                            }
                                        },
                                        label = { Text("Batas Pengayaan") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    item {
                        ScoreDistributionHistogramCard(
                            buckets = report.scoreDistribution,
                            kktpThreshold = customKktp,
                            enrichmentThreshold = enrichmentLimit,
                            totalStudents = report.totalStudents
                        )
                    }
                }

                1 -> {
                    if (report.itemStats.isEmpty()) {
                        item { Text("Belum ada butir soal untuk dianalisis (impor matriks jawaban / gunakan LJK / CBT).", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(report.itemStats, key = { it.itemCode }) { st ->
                            val badgeColor = when (st.difficultyCategory) {
                                ItemDifficultyCategory.SUKAR -> MaterialTheme.colorScheme.errorContainer
                                ItemDifficultyCategory.SEDANG -> MaterialTheme.colorScheme.primaryContainer
                                ItemDifficultyCategory.MUDAH -> MaterialTheme.colorScheme.tertiaryContainer
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${st.itemCode} • ${st.sectionLabel} (K: ${st.keyDisplay})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Surface(color = badgeColor, shape = RoundedCornerShape(999.dp)) {
                                            Text(st.difficultyCategory.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                        }
                                    }
                                    LinearProgressIndicator(progress = { (st.correctPct / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                                    Text(
                                        "Benar: ${st.correctCount}/${st.totalStudents} (${st.correctPct}%) • P=${String.format(Locale.US, "%.2f", st.difficultyP)} • D=${String.format(Locale.US, "%.2f", st.discriminationD)} (${st.discriminationCategory.label})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text("Rekomendasi: ${st.recommendation}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    ItemDistractorBreakdownRow(stat = st)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (report.totalStudents > 0) {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Sinkron Nilai Akhir (MAX) ke Buku Nilai Pro", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        GradeColumnKey.entries.forEach { col ->
                                            FilterChip(selected = syncTargetColumn == col, onClick = { syncTargetColumn = col }, label = { Text(col.shortLabel) })
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            onSyncFinalScoresToGradebook(
                                                syncTargetColumn,
                                                report.examTitle,
                                                report.subject,
                                                report.className,
                                                report.finalScoresByStudent()
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("sync_remedial_final_btn")
                                    ) {
                                        Icon(Icons.Filled.Sync, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sinkron ${report.totalStudents} Nilai Terbaik ke ${syncTargetColumn.shortLabel}")
                                    }
                                }
                            }
                        }
                    }
                    if (report.remedialList.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Text("Seluruh peserta didik telah mencapai KKTP. Tidak ada peserta remedial.", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        items(report.remedialList, key = { it.studentKey }) { r ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(r.studentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("Awal: ${GradebookReportBuilder.formatNum(r.initialScore)} • Rem: ${r.remedialScore?.let { GradebookReportBuilder.formatNum(it) } ?: "-"} → Akhir: ${GradebookReportBuilder.formatNum(r.finalScore)} (${r.statusLabel})", style = MaterialTheme.typography.bodySmall)
                                        Text("TP/Soal: ${r.weakTopicOrTp.ifBlank { "-" }} • ${r.remedialMethod}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = {
                                        waPreviewPayload = r.studentName to ExamFollowUpWhatsApp.buildRemedialMessage(report, r, profile)
                                    }) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Kirim WA remedial ${r.studentName}")
                                    }
                                    IconButton(onClick = { editingRemedial = r }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit remedial ${r.studentName}")
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (report.enrichmentList.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Text("Belum ada peserta didik dengan nilai ≥ ${GradebookReportBuilder.formatNum(enrichmentLimit)} untuk program pengayaan.", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        items(report.enrichmentList, key = { it.studentKey }) { e ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${e.studentName} • Nilai ${GradebookReportBuilder.formatNum(e.examScore)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("Kegiatan: ${e.enrichmentActivity}", style = MaterialTheme.typography.bodySmall)
                                        if (e.productResult.isNotBlank() || e.teacherNote.isNotBlank()) {
                                            Text("Produk: ${e.productResult.ifBlank { "-" }} • ${e.teacherNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = {
                                        waPreviewPayload = e.studentName to ExamFollowUpWhatsApp.buildEnrichmentMessage(report, e, profile)
                                    }) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Kirim WA pengayaan ${e.studentName}")
                                    }
                                    IconButton(onClick = { editingEnrichment = e }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit pengayaan ${e.studentName}")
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
private fun StatMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
