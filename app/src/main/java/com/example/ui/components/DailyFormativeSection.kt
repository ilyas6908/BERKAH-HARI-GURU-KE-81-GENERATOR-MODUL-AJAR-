package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.DailyFormativeHelper
import com.example.data.model.DailyFormativeRecord
import com.example.data.model.FormativeCategory
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.RosterStudent
import com.example.data.model.TeacherProfile
import com.example.data.repository.GradebookSnapshot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyFormativeEditorDialog(
    initial: DailyFormativeRecord?,
    defaultClassName: String,
    candidateStudents: List<String>,
    onSave: (DailyFormativeRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var dateIso by remember(initial) { mutableStateOf(initial?.dateIso ?: CalendarDateUtils.todayIso()) }
    var cls by remember(initial) { mutableStateOf(initial?.className ?: defaultClassName) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: FormativeCategory.KUIS) }
    var note by remember(initial) { mutableStateOf(initial?.note ?: "") }
    var extraStudent by remember { mutableStateOf("") }

    val scoreTextMap = remember(initial, candidateStudents) {
        mutableStateMapOf<String, String>().apply {
            val allNames = (candidateStudents + (initial?.scores?.keys?.toList() ?: emptyList()))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            allNames.forEach { name ->
                val v = initial?.scoreFor(name)
                put(name, if (v != null) GradebookReportBuilder.formatNum(v) else "")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Sesi Nilai Harian" else "Edit Nilai Harian") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul (mis. Kuis Bab 1 / UH 2 / Diskusi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("formative_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(cls, { cls = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(0.9f))
                    OutlinedTextField(dateIso, { dateIso = it }, label = { Text("Tanggal") }, singleLine = true, modifier = Modifier.weight(1.1f))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FormativeCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.shortLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(note, { note = it }, label = { Text("Catatan / Topik (Opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text(
                    "Input Cepat Nilai Siswa (kosongkan jika tidak ikut)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = extraStudent,
                        onValueChange = { extraStudent = it },
                        label = { Text("Tambah Nama Siswa") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = extraStudent.trim()
                            if (clean.isNotEmpty() && clean !in scoreTextMap) {
                                scoreTextMap[clean] = ""
                                extraStudent = ""
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+") }
                }

                if (scoreTextMap.isEmpty()) {
                    Text(
                        "Belum ada daftar siswa. Tambahkan nama di atas atau impor dari menu Daftar Siswa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    scoreTextMap.keys.sorted().forEach { name ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            OutlinedTextField(
                                value = scoreTextMap[name].orEmpty(),
                                onValueChange = { scoreTextMap[name] = it },
                                label = { Text("Nilai") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.width(92.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim().ifBlank { "${category.label} $dateIso" }
                    val parsedScores = mutableMapOf<String, Double>()
                    scoreTextMap.forEach { (name, txt) ->
                        val v = txt.replace(",", ".").toDoubleOrNull()
                        if (v != null) parsedScores[name] = v.coerceIn(0.0, 100.0)
                    }
                    onSave(
                        DailyFormativeRecord(
                            id = initial?.id ?: "frm_${System.currentTimeMillis()}",
                            title = cleanTitle,
                            dateIso = dateIso.trim().ifBlank { CalendarDateUtils.todayIso() },
                            className = cls.trim().ifBlank { defaultClassName },
                            category = category,
                            note = note.trim(),
                            scores = parsedScores
                        )
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("save_formative_btn")
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.dailyFormativeItems(
    snapshot: GradebookSnapshot,
    selectedClassFilter: String,
    profile: TeacherProfile,
    rosterStudents: List<RosterStudent>,
    onAddClick: () -> Unit,
    onEditClick: (DailyFormativeRecord) -> Unit,
    onDeleteClick: (String) -> Unit,
    onSyncToFormativeColumn: (GradebookSnapshot) -> Unit,
    onImportCsvClick: () -> Unit = {},
    context: android.content.Context
) {
    val visibleRecords = snapshot.dailyFormatives.filter {
        selectedClassFilter == "Semua" || it.className.equals(selectedClassFilter, ignoreCase = true)
    }.sortedByDescending { it.dateIso }

    item {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Log Nilai Harian & Formatif Berkelanjutan",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "Catat kuis, tugas, observasi sikap, diskusi, UH, atau praktik cepat kapan saja. Rata-rata otomatis tersinkron ke kolom Formatif Buku Nilai Pro & sheet khusus Excel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAddClick,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("add_formative_session_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tambah Sesi Harian")
                    }
                    OutlinedButton(
                        onClick = onImportCsvClick,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("import_formative_csv_btn")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Impor CSV")
                    }
                    OutlinedButton(
                        onClick = {
                            if (visibleRecords.isEmpty()) {
                                Toast.makeText(context, "Tambahkan minimal 1 sesi nilai harian dulu.", Toast.LENGTH_SHORT).show()
                                return@OutlinedButton
                            }
                            val allStudentNames = (snapshot.entries.map { it.studentName } +
                                visibleRecords.flatMap { it.scores.keys } +
                                rosterStudents.map { it.name })
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .distinct()

                            val mutable = snapshot.entries.toMutableList()
                            var updatedCount = 0
                            allStudentNames.forEach { name ->
                                val avg = DailyFormativeHelper.averageForStudent(
                                    snapshot.dailyFormatives,
                                    name,
                                    if (selectedClassFilter == "Semua") "" else selectedClassFilter
                                ) ?: return@forEach
                                val idx = mutable.indexOfFirst { it.studentName.equals(name, ignoreCase = true) }
                                if (idx >= 0) {
                                    mutable[idx] = mutable[idx].copy(formativeScore = avg)
                                    updatedCount++
                                } else {
                                    val r = rosterStudents.firstOrNull { it.name.equals(name, ignoreCase = true) }
                                    mutable.add(
                                        GradebookEntry(
                                            id = "grd_${System.currentTimeMillis()}_${mutable.size}",
                                            studentName = name,
                                            nisn = r?.nisn ?: "",
                                            className = r?.className ?: if (selectedClassFilter == "Semua") snapshot.className else selectedClassFilter,
                                            subject = snapshot.subject,
                                            formativeScore = avg
                                        )
                                    )
                                    updatedCount++
                                }
                            }
                            onSyncToFormativeColumn(snapshot.copy(entries = mutable))
                            Toast.makeText(context, "Rata-rata nilai harian disinkronkan ke $updatedCount siswa di kolom Formatif.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("sync_formative_btn")
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sinkron ke Formatif")
                    }
                    OutlinedButton(
                        onClick = {
                            val md = DailyFormativeHelper.buildMarkdown(snapshot.subject, selectedClassFilter, visibleRecords)
                            DocumentExporter.printMarkdownDocumentPdf(
                                context = context,
                                title = "Rekap Nilai Harian & Formatif ${snapshot.subject}",
                                docTypeLabel = "Nilai Harian Formatif",
                                metadataRows = listOf(
                                    "Mata Pelajaran" to snapshot.subject,
                                    "Kelas" to selectedClassFilter,
                                    "Jumlah Sesi" to "${visibleRecords.size}"
                                ),
                                markdown = md,
                                profile = profile
                            )
                        },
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

    if (visibleRecords.isEmpty()) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Belum ada catatan nilai harian/formatif. Klik 'Tambah Sesi Harian' untuk mencatat kuis, observasi, diskusi, UH, atau tugas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }
    } else {
        items(visibleRecords, key = { it.id }) { r ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(r.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            DocTypeBadge(text = r.category.shortLabel)
                        }
                        Text(
                            "${r.className} • ${CalendarDateUtils.formatDisplayDate(r.dateIso)} • ${r.scores.size} siswa",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Rata-rata: ${GradebookReportBuilder.formatNum(r.classAverage())}" +
                                (r.note.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { onEditClick(r) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit sesi harian")
                    }
                    IconButton(onClick = { onDeleteClick(r.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus sesi harian", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
