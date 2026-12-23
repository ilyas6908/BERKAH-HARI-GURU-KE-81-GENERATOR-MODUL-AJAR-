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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.ai.EraporAiRepository
import com.example.data.ai.EraporNarrativeResult
import com.example.data.ai.EraporRequest
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.HabitKey
import com.example.data.model.StudentHabitEntry
import com.example.data.model.TeacherProfile
import com.example.data.repository.GradebookSnapshot
import com.example.ui.components.DocumentExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EraporNarrativeScreen(
    gradebook: GradebookSnapshot,
    habitEntries: List<StudentHabitEntry>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { EraporAiRepository() }

    var selectedStudent by remember { mutableStateOf<GradebookEntry?>(gradebook.entries.firstOrNull()) }
    var studentName by remember { mutableStateOf(selectedStudent?.studentName ?: "") }
    var className by remember { mutableStateOf(selectedStudent?.className ?: gradebook.className) }
    var subject by remember { mutableStateOf(gradebook.subject) }
    var topicFocus by remember { mutableStateOf("") }
    var formativeText by remember { mutableStateOf(selectedStudent?.formativeScore?.toString() ?: "82") }
    var summativeText by remember { mutableStateOf(selectedStudent?.summativeScore?.toString() ?: "80") }
    var projectText by remember { mutableStateOf(selectedStudent?.projectScore?.toString() ?: "85") }
    var teacherNote by remember { mutableStateOf(selectedStudent?.note ?: "") }
    var selectedTone by remember { mutableStateOf("Ramah & Memotivasi") }

    var isGenerating by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<EraporNarrativeResult?>(null) }

    val matchedHabitsSummary = remember(studentName, habitEntries) {
        if (studentName.isBlank()) ""
        else {
            val logs = habitEntries.filter { it.studentName.equals(studentName.trim(), ignoreCase = true) }
            if (logs.isEmpty()) ""
            else {
                val avgPct = logs.sumOf { it.completionPercent() } / logs.size
                val strongest = HabitKey.entries.maxByOrNull { h -> logs.count { h in it.completedHabits } }
                "Tercatat ${logs.size} hari, rata-rata keterlaksanaan $avgPct%, kebiasaan paling konsisten: ${strongest?.fullLabel ?: "-"}."
            }
        }
    }

    val fScore = (formativeText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
    val sScore = (summativeText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
    val pScore = (projectText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
    val finalScore = fScore * 0.3 + sScore * 0.4 + pScore * 0.3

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
                            text = "Draf Deskripsi e-Rapor",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Narasi capaian KKTP & catatan wali kelas otomatis berbasis AI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.schoolName} • Integrasi Nilai KKTP & 7 Kebiasaan",
                    customLogo = schoolLogo
                )
            }

            if (gradebook.entries.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Pilih cepat dari Rekap Nilai KKTP:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                gradebook.entries.take(15).forEach { e ->
                                    FilterChip(
                                        selected = selectedStudent?.id == e.id,
                                        onClick = {
                                            selectedStudent = e
                                            studentName = e.studentName
                                            className = e.className
                                            subject = e.subject.ifBlank { gradebook.subject }
                                            formativeText = e.formativeScore.toString()
                                            summativeText = e.summativeScore.toString()
                                            projectText = e.projectScore.toString()
                                            teacherNote = e.note
                                        },
                                        label = { Text("${e.studentName} (${GradebookReportBuilder.formatNum(e.finalScore())})") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = studentName,
                                onValueChange = { studentName = it },
                                label = { Text("Nama Peserta Didik") },
                                singleLine = true,
                                modifier = Modifier.weight(1.3f).testTag("erapor_student_name_input")
                            )
                            OutlinedTextField(
                                value = className,
                                onValueChange = { className = it },
                                label = { Text("Kelas") },
                                singleLine = true,
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Mata Pelajaran") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = topicFocus,
                            onValueChange = { topicFocus = it },
                            label = { Text("Materi / Tujuan Pembelajaran Fokus") },
                            placeholder = { Text("mis. Ekosistem & Rantai Makanan") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = formativeText,
                                onValueChange = { formativeText = it },
                                label = { Text("Formatif") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = summativeText,
                                onValueChange = { summativeText = it },
                                label = { Text("Sumatif") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = projectText,
                                onValueChange = { projectText = it },
                                label = { Text("Proyek") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Nilai Akhir: ${GradebookReportBuilder.formatNum(finalScore)} • KKTP ${gradebook.kktpThreshold.toInt()} (${if (finalScore >= gradebook.kktpThreshold) "Tuntas" else "Perlu Bimbingan"})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (matchedHabitsSummary.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "7 Kebiasaan terdeteksi: $matchedHabitsSummary",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = teacherNote,
                            onValueChange = { teacherNote = it },
                            label = { Text("Catatan Observasi Guru (Opsional)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Gaya Bahasa:", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Ramah & Memotivasi", "Formal Dinas").forEach { tone ->
                                FilterChip(
                                    selected = selectedTone == tone,
                                    onClick = { selectedTone = tone },
                                    label = { Text(tone) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (studentName.isBlank()) {
                                    errorMsg = "Nama peserta didik wajib diisi."
                                    return@Button
                                }
                                isGenerating = true
                                errorMsg = null
                                scope.launch {
                                    repo.generateNarrative(
                                        EraporRequest(
                                            studentName = studentName.trim(),
                                            className = className.trim().ifBlank { "Umum" },
                                            subject = subject.trim().ifBlank { "Umum" },
                                            topicFocus = topicFocus.trim(),
                                            formativeScore = fScore,
                                            summativeScore = sScore,
                                            projectScore = pScore,
                                            finalScore = finalScore,
                                            kktpThreshold = gradebook.kktpThreshold,
                                            habitsSummary = matchedHabitsSummary,
                                            teacherNote = teacherNote.trim(),
                                            toneLabel = selectedTone,
                                            profile = profile
                                        )
                                    ).onSuccess {
                                        result = it
                                    }.onFailure { err ->
                                        errorMsg = err.localizedMessage ?: "Gagal menyusun narasi e-Rapor."
                                    }
                                    isGenerating = false
                                }
                            },
                            enabled = !isGenerating,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("erapor_generate_button")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isGenerating) "Menyusun Narasi e-Rapor..." else "Buat Deskripsi e-Rapor Otomatis")
                        }
                        if (errorMsg != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMsg!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            result?.let { res ->
                item {
                    val fullMarkdown = buildString {
                        appendLine("## Deskripsi Capaian e-Rapor — $studentName ($className)")
                        appendLine()
                        appendLine("### 1. Capaian Kompetensi Tertinggi")
                        appendLine(res.achievementDescription)
                        appendLine()
                        appendLine("### 2. Kompetensi yang Perlu Ditingkatkan")
                        appendLine(res.improvementDescription)
                        appendLine()
                        appendLine("### 3. Paragraf Siap Salin ke e-Rapor")
                        appendLine(res.combinedEraporParagraph)
                        appendLine()
                        appendLine("### 4. Catatan Wali Kelas")
                        appendLine(res.homeroomNote)
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Hasil Narasi e-Rapor Siap Pakai",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            NarrativeBlock("Paragraf Siap Salin e-Rapor", res.combinedEraporParagraph) {
                                DocumentExporter.copyToClipboard(context, "Deskripsi e-Rapor", res.combinedEraporParagraph)
                                Toast.makeText(context, "Deskripsi e-Rapor disalin.", Toast.LENGTH_SHORT).show()
                            }
                            NarrativeBlock("Catatan Wali Kelas", res.homeroomNote) {
                                DocumentExporter.copyToClipboard(context, "Catatan Wali Kelas", res.homeroomNote)
                                Toast.makeText(context, "Catatan wali kelas disalin.", Toast.LENGTH_SHORT).show()
                            }
                            NarrativeBlock("Capaian Tertinggi", res.achievementDescription) {
                                DocumentExporter.copyToClipboard(context, "Capaian Tertinggi", res.achievementDescription)
                                Toast.makeText(context, "Disalin.", Toast.LENGTH_SHORT).show()
                            }
                            NarrativeBlock("Perlu Penguatan", res.improvementDescription) {
                                DocumentExporter.copyToClipboard(context, "Perlu Penguatan", res.improvementDescription)
                                Toast.makeText(context, "Disalin.", Toast.LENGTH_SHORT).show()
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { DocumentExporter.shareText(context, "Deskripsi e-Rapor $studentName", fullMarkdown) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Bagikan")
                                }
                                OutlinedButton(
                                    onClick = {
                                        DocumentExporter.exportMarkdownDocx(
                                            context = context,
                                            title = "Deskripsi e-Rapor $studentName",
                                            docTypeLabel = "Deskripsi e-Rapor",
                                            metadataRows = listOf("Siswa" to studentName, "Kelas" to className, "Mapel" to subject, "Nilai Akhir" to GradebookReportBuilder.formatNum(finalScore)),
                                            markdown = fullMarkdown,
                                            profile = profile
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Word")
                                }
                                OutlinedButton(
                                    onClick = {
                                        DocumentExporter.printMarkdownDocumentPdf(
                                            context = context,
                                            title = "Deskripsi e-Rapor $studentName",
                                            docTypeLabel = "Deskripsi e-Rapor",
                                            metadataRows = listOf("Siswa" to studentName, "Kelas" to className, "Mapel" to subject, "Nilai Akhir" to GradebookReportBuilder.formatNum(finalScore)),
                                            markdown = fullMarkdown,
                                            profile = profile
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PDF")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(4.dp)); PoweredByFooter() }
        }
    }
}

@Composable
private fun NarrativeBlock(title: String, body: String, onCopy: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Salin $title", modifier = Modifier.size(18.dp))
                }
            }
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
