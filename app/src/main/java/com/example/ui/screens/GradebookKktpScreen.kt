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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.TeacherProfile
import com.example.data.repository.GradebookSnapshot
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExcelXlsxExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GradebookKktpScreen(
    snapshot: GradebookSnapshot,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onUpdateSnapshot: (GradebookSnapshot) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var editingEntry by remember { mutableStateOf<GradebookEntry?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val entries = snapshot.entries
    val avgScore = remember(entries) {
        if (entries.isEmpty()) 0.0 else entries.map { it.finalScore() }.average()
    }
    val passedCount = remember(entries, snapshot.kktpThreshold) {
        entries.count { it.isPassed(snapshot.kktpThreshold) }
    }
    val passPct = if (entries.isEmpty()) 0 else (passedCount * 100) / entries.size

    if (showAddDialog || editingEntry != null) {
        val target = editingEntry
        var studentName by remember(target) { mutableStateOf(target?.studentName ?: "") }
        var nisn by remember(target) { mutableStateOf(target?.nisn ?: "") }
        var fText by remember(target) { mutableStateOf(target?.formativeScore?.toString() ?: "80") }
        var sText by remember(target) { mutableStateOf(target?.summativeScore?.toString() ?: "78") }
        var pText by remember(target) { mutableStateOf(target?.projectScore?.toString() ?: "82") }
        var note by remember(target) { mutableStateOf(target?.note ?: "") }

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingEntry = null
            },
            title = { Text(if (target == null) "Tambah Nilai Siswa" else "Edit Nilai Siswa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("Nama Peserta Didik") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("grade_student_name_input")
                    )
                    OutlinedTextField(
                        value = nisn,
                        onValueChange = { nisn = it },
                        label = { Text("NISN (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = fText,
                            onValueChange = { fText = it },
                            label = { Text("Formatif") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sText,
                            onValueChange = { sText = it },
                            label = { Text("Sumatif") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pText,
                            onValueChange = { pText = it },
                            label = { Text("Proyek") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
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
                                id = target?.id ?: "grd_${System.currentTimeMillis()}_${entries.size}",
                                studentName = studentName.trim(),
                                nisn = nisn.trim(),
                                className = snapshot.className,
                                subject = snapshot.subject,
                                formativeScore = (fText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                                summativeScore = (sText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                                projectScore = (pText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                                note = note.trim()
                            )
                            val updated = if (target == null) {
                                entries + newEntry
                            } else {
                                entries.map { if (it.id == target.id) newEntry else it }
                            }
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

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rekap Nilai & KKTP",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Bobot 30% Formatif • 40% Sumatif • 30% Proyek • Ekspor Excel (.xlsx)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${snapshot.subject} • ${snapshot.className} • KKTP ${snapshot.kktpThreshold.toInt()}",
                    customLogo = schoolLogo
                )
            }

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
                                label = { Text("Kelas") },
                                singleLine = true,
                                modifier = Modifier.weight(0.75f)
                            )
                        }
                        Column {
                            Text(
                                text = "Batas Ketuntasan (KKTP): ${snapshot.kktpThreshold.toInt()}",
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KktpKpi("Rata-rata", GradebookReportBuilder.formatNum(avgScore), Modifier.weight(1f))
                            KktpKpi("Tuntas", "$passedCount / ${entries.size}", Modifier.weight(1f))
                            KktpKpi("Persentase", "$passPct%", Modifier.weight(1f))
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("gradebook_add_student_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tambah Nilai")
                            }
                            Button(
                                onClick = {
                                    ExcelXlsxExporter.exportAndShareGradebookXlsx(
                                        context = context,
                                        profile = profile,
                                        subject = snapshot.subject,
                                        className = snapshot.className,
                                        kktpThreshold = snapshot.kktpThreshold,
                                        entries = entries
                                    ).onFailure {
                                        Toast.makeText(context, it.localizedMessage ?: "Gagal ekspor Excel", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("gradebook_export_xlsx_button")
                            ) {
                                Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ekspor Excel (.xlsx)")
                            }
                            OutlinedButton(
                                onClick = {
                                    val md = GradebookReportBuilder.buildMarkdown(
                                        subject = snapshot.subject,
                                        className = snapshot.className,
                                        kktpThreshold = snapshot.kktpThreshold,
                                        entries = entries
                                    )
                                    DocumentExporter.printMarkdownDocumentPdf(
                                        context = context,
                                        title = "Rekap Nilai & KKTP ${snapshot.subject}",
                                        docTypeLabel = "Rekap Nilai & KKTP",
                                        metadataRows = listOf(
                                            "Mata Pelajaran" to snapshot.subject,
                                            "Kelas" to snapshot.className,
                                            "Batas KKTP" to "${snapshot.kktpThreshold.toInt()}",
                                            "Ketuntasan" to "$passedCount / ${entries.size} ($passPct%)"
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

            if (entries.isEmpty()) {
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
                            Text(
                                text = "Belum ada data nilai siswa",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "File Excel (.xlsx) akan menyertakan rumus otomatis nilai akhir, status KKTP, dan rata-rata kelas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(entries, key = { it.id }) { e ->
                    val passed = e.isPassed(snapshot.kktpThreshold)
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = e.studentName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    DocTypeBadge(text = if (passed) e.kktpLevel(snapshot.kktpThreshold).label else "Perlu Bimbingan")
                                }
                                Text(
                                    text = "Formatif ${GradebookReportBuilder.formatNum(e.formativeScore)} • Sumatif ${GradebookReportBuilder.formatNum(e.summativeScore)} • Proyek ${GradebookReportBuilder.formatNum(e.projectScore)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Nilai Akhir: ${GradebookReportBuilder.formatNum(e.finalScore())}${e.note.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            IconButton(onClick = { editingEntry = e }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit nilai")
                            }
                            IconButton(
                                onClick = { onUpdateSnapshot(snapshot.copy(entries = entries.filterNot { it.id == e.id })) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus nilai", tint = MaterialTheme.colorScheme.error)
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
