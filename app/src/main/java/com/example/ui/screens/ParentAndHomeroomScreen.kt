package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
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
import com.example.data.model.AnecdotalNoteItem
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceMonthlySummary
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyFormativeHelper
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.ParentProgressBuilder
import com.example.data.model.RosterStudent
import com.example.data.model.StudentHabitEntry
import com.example.data.model.TeacherProfile
import com.example.data.repository.GradebookSnapshot
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import java.net.URLEncoder
import java.util.Locale

private data class StudentOverviewRow(
    val name: String,
    val nisn: String,
    val className: String,
    val gradeEntry: GradebookEntry?,
    val attendanceSummary: AttendanceMonthlySummary?,
    val habitsAvgPct: Int?,
    val formativeAvg: Double?,
    val latestAnecdote: String
)

private fun normalizeWaNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.startsWith("0") -> "62" + digits.drop(1)
        digits.startsWith("62") -> digits
        digits.startsWith("8") -> "62$digits"
        else -> digits
    }
}

private fun sendWhatsAppText(context: android.content.Context, phoneRaw: String, message: String) {
    val waDigits = normalizeWaNumber(phoneRaw)
    val launched = if (waDigits.length >= 9) {
        runCatching {
            val encoded = URLEncoder.encode(message, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waDigits?text=$encoded"))
            context.startActivity(intent)
        }.isSuccess
    } else {
        false
    }
    if (!launched) {
        runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Kirim Laporan Orang Tua"))
        }.onFailure {
            Toast.makeText(context, "Tidak ada aplikasi pesan yang tersedia.", Toast.LENGTH_SHORT).show()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentAndHomeroomScreen(
    gradebook: GradebookSnapshot,
    rosterStudents: List<RosterStudent>,
    attendanceEntries: List<AttendanceEntryItem>,
    habitEntries: List<StudentHabitEntry>,
    anecdotes: List<AnecdotalNoteItem>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var classFilter by remember { mutableStateOf("Semua") }
    var searchQuery by remember { mutableStateOf("") }
    var previewStudent by remember { mutableStateOf<StudentOverviewRow?>(null) }
    var phoneInput by remember { mutableStateOf("") }

    val allStudents = remember(gradebook, rosterStudents, attendanceEntries, habitEntries, anecdotes) {
        val byKey = linkedMapOf<String, Pair<String, Pair<String, String>>>()
        gradebook.entries.forEach { e ->
            val k = e.studentName.trim().lowercase(Locale.ROOT)
            if (k.isNotEmpty()) byKey[k] = e.studentName to (e.nisn to e.className)
        }
        rosterStudents.forEach { r ->
            val k = r.name.trim().lowercase(Locale.ROOT)
            if (k.isNotEmpty() && k !in byKey) byKey[k] = r.name to (r.nisn to r.className)
        }
        val attByKey = attendanceEntries.groupBy { it.studentName.trim().lowercase(Locale.ROOT) }
        val habByKey = habitEntries.groupBy { it.studentName.trim().lowercase(Locale.ROOT) }
        val anecByKey = anecdotes.sortedByDescending { it.dateIso }.groupBy { it.studentName.trim().lowercase(Locale.ROOT) }

        byKey.entries.map { (k, pair) ->
            val name = pair.first
            val nisn = pair.second.first
            val cls = pair.second.second.ifBlank { gradebook.className }
            val ge = gradebook.entries.firstOrNull { it.studentName.trim().lowercase(Locale.ROOT) == k }
            val attLogs = attByKey[k].orEmpty()
            val attSum = if (attLogs.isEmpty()) null else AttendanceMonthlySummary(
                studentName = name,
                className = cls,
                nisn = nisn,
                hadir = attLogs.count { it.status == AttendanceStatus.HADIR },
                izin = attLogs.count { it.status == AttendanceStatus.IZIN },
                sakit = attLogs.count { it.status == AttendanceStatus.SAKIT },
                alpa = attLogs.count { it.status == AttendanceStatus.ALPA }
            )
            val habLogs = habByKey[k].orEmpty()
            val habAvg = if (habLogs.isEmpty()) null else habLogs.map { it.completionPercent() }.average().toInt()
            val formAvg = DailyFormativeHelper.averageForStudent(gradebook.dailyFormatives, name, "")
            val latestAnec = anecByKey[k]?.firstOrNull()?.let { "${it.category.label}: ${it.description}" } ?: ""
            StudentOverviewRow(
                name = name,
                nisn = nisn,
                className = cls,
                gradeEntry = ge,
                attendanceSummary = attSum,
                habitsAvgPct = habAvg,
                formativeAvg = formAvg,
                latestAnecdote = latestAnec
            )
        }.sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    val classes = remember(allStudents) {
        (listOf("Semua") + allStudents.map { it.className }.filter { it.isNotBlank() }).distinct()
    }
    val visibleStudents = remember(allStudents, classFilter, searchQuery) {
        allStudents.filter { row ->
            val matchCls = classFilter == "Semua" || row.className.equals(classFilter, ignoreCase = true)
            val matchQ = searchQuery.isBlank() ||
                row.name.contains(searchQuery, ignoreCase = true) ||
                row.nisn.contains(searchQuery, ignoreCase = true)
            matchCls && matchQ
        }
    }

    val classStats = remember(allStudents, gradebook.weights, gradebook.kktpThreshold) {
        allStudents.groupBy { it.className.ifBlank { "-" } }.map { (cls, rows) ->
            val graded = rows.mapNotNull { it.gradeEntry?.finalScore(gradebook.weights) }
            val avg = if (graded.isEmpty()) 0.0 else graded.average()
            val passed = graded.count { it >= gradebook.kktpThreshold }
            val pct = if (graded.isEmpty()) 0 else (passed * 100) / graded.size
            Triple(cls, avg, pct)
        }.sortedByDescending { it.second }
    }

    val rankedLeger = remember(visibleStudents, gradebook.weights) {
        visibleStudents.sortedByDescending { it.gradeEntry?.finalScore(gradebook.weights) ?: -1.0 }
    }

    val earlyWarnings = remember(visibleStudents, gradebook.weights, gradebook.kktpThreshold) {
        visibleStudents.mapNotNull { row ->
            val reasons = buildList {
                val sc = row.gradeEntry?.finalScore(gradebook.weights)
                if (sc != null && sc < gradebook.kktpThreshold) {
                    add("Nilai ${GradebookReportBuilder.formatNum(sc)} < KKTP ${gradebook.kktpThreshold.toInt()}")
                }
                val att = row.attendanceSummary
                if (att != null && att.totalDays > 0 && att.hadirPercent < 85) {
                    add("Kehadiran ${att.hadirPercent}% (A:${att.alpa})")
                }
            }
            if (reasons.isEmpty()) null else row to reasons.joinToString(" • ")
        }
    }

    previewStudent?.let { st ->
        val summaryText = remember(st, gradebook, profile) {
            buildString {
                append(
                    ParentProgressBuilder.buildSummaryText(
                        profile = profile,
                        studentName = st.name,
                        className = st.className,
                        subject = gradebook.subject,
                        gradeEntry = st.gradeEntry,
                        weights = gradebook.weights,
                        kktpThreshold = gradebook.kktpThreshold,
                        attendanceSummary = st.attendanceSummary,
                        habitsAvgPct = st.habitsAvgPct,
                        latestAnecdote = st.latestAnecdote
                    )
                )
                if (st.formativeAvg != null) {
                    appendLine()
                    appendLine("🗒️ *Rata-rata Nilai Harian/Formatif*: ${GradebookReportBuilder.formatNum(st.formativeAvg)}")
                }
            }
        }
        AlertDialog(
            onDismissRequest = { previewStudent = null },
            title = { Text("Kartu Kemajuan: ${st.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("No. WA Orang Tua (opsional, 08xxx)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("parent_wa_phone_input")
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        sendWhatsAppText(context, phoneInput, summaryText)
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("send_parent_wa_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim WA")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            DocumentExporter.printMarkdownDocumentPdf(
                                context = context,
                                title = "Kartu Kemajuan Siswa - ${st.name}",
                                docTypeLabel = "Laporan Orang Tua",
                                metadataRows = listOf(
                                    "Nama Siswa" to st.name,
                                    "Kelas" to st.className,
                                    "NISN" to st.nisn.ifBlank { "-" },
                                    "Mata Pelajaran" to gradebook.subject
                                ),
                                markdown = summaryText.replace("*", "**"),
                                profile = profile
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("PDF Mini") }
                    TextButton(
                        onClick = { previewStudent = null },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Tutup") }
                }
            }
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
                            text = "Laporan Ortu & Wali Kelas",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Kirim WA 1-Klik • Leger • Deteksi Dini Siswa",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.schoolName} • ${allStudents.size} siswa terdata • ${earlyWarnings.size} perlu perhatian",
                    customLogo = schoolLogo
                )
            }

            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Laporan Ortu", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tab_parent_report")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Wali Kelas & Leger", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tab_homeroom_dashboard")
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Cari nama siswa / NISN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (classes.size > 2) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            classes.forEach { cls ->
                                FilterChip(
                                    selected = classFilter == cls,
                                    onClick = { classFilter = cls },
                                    label = { Text(cls) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (visibleStudents.isEmpty()) {
                    item {
                        EmptyStateCard("Belum ada siswa. Tambahkan data di Daftar Siswa atau Buku Nilai Pro.")
                    }
                } else {
                    items(visibleStudents, key = { "${it.name}|${it.className}" }) { st ->
                        val finalScore = st.gradeEntry?.finalScore(gradebook.weights)
                        val passed = finalScore == null || finalScore >= gradebook.kktpThreshold
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (passed) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(st.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = "${st.className} • Nilai: ${finalScore?.let { GradebookReportBuilder.formatNum(it) } ?: "-"}" +
                                            (st.attendanceSummary?.let { " • Hadir ${it.hadirPercent}%" } ?: "") +
                                            (st.habitsAvgPct?.let { " • 7K $it%" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (st.latestAnecdote.isNotBlank()) {
                                        Text(
                                            st.latestAnecdote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Button(
                                    onClick = { previewStudent = st },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kirim")
                                }
                            }
                        }
                    }
                }
            } else {
                // Tab 1: Homeroom & Leger
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Perbandingan Ketuntasan Kelas",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val md = buildString {
                                            appendLine("# REKAP LEGER & DETEKSI DINI WALI KELAS")
                                            appendLine("Satuan Pendidikan: ${profile.schoolName}")
                                            appendLine("- **Mata Pelajaran**: ${gradebook.subject}")
                                            appendLine("- **Kelas Filter**: $classFilter")
                                            appendLine("- **KKTP**: ${gradebook.kktpThreshold.toInt()}")
                                            appendLine()
                                            appendLine("## Peringkat & Leger Siswa")
                                            rankedLeger.forEachIndexed { i, r ->
                                                val sc = r.gradeEntry?.finalScore(gradebook.weights)?.let { GradebookReportBuilder.formatNum(it) } ?: "-"
                                                val att = r.attendanceSummary?.let { "${it.hadirPercent}% (A:${it.alpa})" } ?: "-"
                                                val hab = r.habitsAvgPct?.let { "$it%" } ?: "-"
                                                appendLine("${i + 1}. **${r.name}** (${r.className}) — Nilai: **$sc** • Hadir: $att • 7K: $hab")
                                            }
                                            appendLine()
                                            appendLine("## Siswa Perlu Perhatian (Early Warning)")
                                            if (earlyWarnings.isEmpty()) {
                                                appendLine("- Tidak ada siswa dalam kategori risiko.")
                                            } else {
                                                earlyWarnings.forEach { (r, why) ->
                                                    appendLine("- **${r.name}** (${r.className}): $why")
                                                }
                                            }
                                        }
                                        DocumentExporter.printMarkdownDocumentPdf(
                                            context = context,
                                            title = "Leger & Early Warning $classFilter",
                                            docTypeLabel = "Leger Wali Kelas",
                                            metadataRows = listOf(
                                                "Kelas" to classFilter,
                                                "Mapel" to gradebook.subject,
                                                "Jumlah Siswa" to "${rankedLeger.size}",
                                                "Early Warning" to "${earlyWarnings.size}"
                                            ),
                                            markdown = md,
                                            profile = profile,
                                            qrVerificationPayload = "SIMSEKOLAH|LEGER:${classFilter}|MAPEL:${gradebook.subject}|NPSN:${profile.schoolNpsn}",
                                            qrVerificationLabel = "Verifikasi Leger Kelas $classFilter"
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("export_leger_pdf_btn")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Leger PDF")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val md = buildString {
                                        appendLine("# RAPOR MASSAL PESERTA DIDIK — $classFilter")
                                        appendLine("**Satuan Pendidikan**: ${profile.schoolName} (NPSN: ${profile.schoolNpsn})")
                                        appendLine("**Tahun Ajaran**: ${profile.academicYear} • **KKTP**: ${gradebook.kktpThreshold.toInt()}")
                                        appendLine()
                                        rankedLeger.forEachIndexed { idx, r ->
                                            val sc = r.gradeEntry?.finalScore(gradebook.weights)
                                            val scStr = sc?.let { GradebookReportBuilder.formatNum(it) } ?: "-"
                                            val status = if (sc == null) "-" else if (sc >= gradebook.kktpThreshold) "Tuntas" else "Perlu Pendampingan"
                                            val att = r.attendanceSummary?.let { "Hadir ${it.hadirPercent}% (S:${it.sakit} I:${it.izin} A:${it.alpa})" } ?: "-"
                                            val hab = r.habitsAvgPct?.let { "$it%" } ?: "-"
                                            appendLine("## ${idx + 1}. ${r.name} (${r.className} • NISN ${r.nisn.ifBlank { "-" }})")
                                            appendLine("- **Nilai Akhir (${gradebook.subject})**: **$scStr** ($status)")
                                            appendLine("- **Kehadiran & 7 Kebiasaan**: $att • 7K: $hab")
                                            if (r.latestAnecdote.isNotBlank()) appendLine("- **Catatan Guru**: ${r.latestAnecdote}")
                                            appendLine()
                                        }
                                    }
                                    DocumentExporter.printMarkdownDocumentPdf(
                                        context = context,
                                        title = "Rapor Massal $classFilter",
                                        docTypeLabel = "Rapor Massal Ber-Watermark & QR",
                                        metadataRows = listOf("Kelas" to classFilter, "Total Siswa" to "${rankedLeger.size}", "Mapel" to gradebook.subject),
                                        markdown = md,
                                        profile = profile,
                                        qrVerificationPayload = "SIMSEKOLAH|LAPORAN|KELAS:$classFilter|TOTAL:${rankedLeger.size}|NPSN:${profile.schoolNpsn}",
                                        qrVerificationLabel = "Verifikasi Rapor Massal ($classFilter)"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_batch_report_qr_pdf_btn")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cetak Rapor Massal Ber-Watermark & QR (${rankedLeger.size})")
                            }
                            if (classStats.isEmpty()) {
                                Text("Belum ada data kelas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                classStats.forEach { (cls, avg, pct) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(cls, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                            Text("Rata ${GradebookReportBuilder.formatNum(avg)} • Tuntas $pct%", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Box(
                                            modifier = Modifier.fillMaxWidth().height(10.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(
                                                        if (pct >= 75) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.error
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (earlyWarnings.isEmpty()) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (earlyWarnings.isEmpty()) MaterialTheme.colorScheme.outlineVariant
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (earlyWarnings.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Deteksi Dini / Early Warning (${earlyWarnings.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            if (earlyWarnings.isEmpty()) {
                                Text(
                                    "Aman! Tidak ada siswa dengan kehadiran < 85% atau nilai di bawah KKTP.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                earlyWarnings.forEach { (st, reason) ->
                                    Text(
                                        "• ${st.name} (${st.className}) — $reason",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                itemsIndexed(rankedLeger, key = { _, it -> "lg_${it.name}|${it.className}" }) { idx, st ->
                    val score = st.gradeEntry?.finalScore(gradebook.weights)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DocTypeBadge(text = "#${idx + 1}")
                            Column(modifier = Modifier.weight(1f)) {
                                Text(st.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "${st.className} • Hadir: ${st.attendanceSummary?.hadirPercent?.let { "$it%" } ?: "-"} • 7K: ${st.habitsAvgPct?.let { "$it%" } ?: "-"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                score?.let { GradebookReportBuilder.formatNum(it) } ?: "-",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (score != null && score < gradebook.kktpThreshold) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { PoweredByFooter() }
        }
    }
}

@Composable
private fun EmptyStateCard(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}
