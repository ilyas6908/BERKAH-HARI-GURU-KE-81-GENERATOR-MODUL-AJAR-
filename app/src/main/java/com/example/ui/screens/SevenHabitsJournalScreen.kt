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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableView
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
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.HabitKey
import com.example.data.model.SevenHabitsReportBuilder
import com.example.data.model.StudentHabitEntry
import com.example.data.model.TeacherProfile
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExcelXlsxExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SevenHabitsJournalScreen(
    entries: List<StudentHabitEntry>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onAddStudent: (name: String, nisn: String, className: String, dateIso: String, note: String) -> Unit,
    onToggleHabit: (entryId: String, habit: HabitKey) -> Unit,
    onDeleteEntry: (entryId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedDateIso by remember { mutableStateOf(CalendarDateUtils.todayIso()) }
    var classFilter by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val dayEntries = remember(entries, selectedDateIso, classFilter) {
        entries.filter { e ->
            e.dateIso == selectedDateIso &&
                (classFilter.isBlank() || e.className.contains(classFilter, ignoreCase = true))
        }
    }
    val avgPercent = remember(dayEntries) {
        if (dayEntries.isEmpty()) 0 else dayEntries.sumOf { it.completionPercent() } / dayEntries.size
    }
    val strongestHabit = remember(dayEntries) {
        if (dayEntries.isEmpty()) null
        else HabitKey.entries.maxByOrNull { h -> dayEntries.count { h in it.completedHabits } }
    }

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

    if (showAddDialog) {
        var studentName by remember { mutableStateOf("") }
        var nisn by remember { mutableStateOf("") }
        var className by remember { mutableStateOf(classFilter.ifBlank { "Kelas 7A" }) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Siswa — Jurnal 7 Kebiasaan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("Nama Lengkap Siswa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("habit_student_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = className,
                            onValueChange = { className = it },
                            label = { Text("Kelas") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = nisn,
                            onValueChange = { nisn = it },
                            label = { Text("NISN (Ops.)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Catatan Refleksi (Opsional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (studentName.isNotBlank()) {
                            onAddStudent(studentName.trim(), nisn.trim(), className.trim().ifBlank { "Umum" }, selectedDateIso, note.trim())
                            showAddDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Tambah") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Batal") }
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
                            text = "Jurnal 7 Kebiasaan Hebat",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Kokurikuler Lintas Disiplin • Permendikdasmen No. 13/2025",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.schoolName} • Pemantauan Karakter Harian",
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HabitKpiBox("Siswa", "${dayEntries.size}", Modifier.weight(1f))
                            HabitKpiBox("Rata-rata", "$avgPercent%", Modifier.weight(1f))
                            HabitKpiBox("Terkuat", strongestHabit?.shortLabel ?: "-", Modifier.weight(1f))
                        }

                        OutlinedTextField(
                            value = classFilter,
                            onValueChange = { classFilter = it },
                            label = { Text("Filter Kelas (opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("habit_add_student_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tambah Siswa")
                            }
                            OutlinedButton(
                                onClick = {
                                    val md = SevenHabitsReportBuilder.buildMarkdown(selectedDateIso, classFilter, dayEntries)
                                    DocumentExporter.printMarkdownDocumentPdf(
                                        context = context,
                                        title = "Jurnal 7 Kebiasaan Anak Indonesia Hebat",
                                        docTypeLabel = "Kokurikuler 7 Kebiasaan",
                                        metadataRows = listOf(
                                            "Tanggal" to CalendarDateUtils.formatDisplayDate(selectedDateIso),
                                            "Kelas" to classFilter.ifBlank { "Semua Kelas" },
                                            "Rata-rata" to "$avgPercent%"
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
                                Text("PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    val md = SevenHabitsReportBuilder.buildMarkdown(selectedDateIso, classFilter, dayEntries)
                                    DocumentExporter.exportMarkdownDocx(
                                        context = context,
                                        title = "Jurnal 7 Kebiasaan $selectedDateIso",
                                        docTypeLabel = "Kokurikuler 7 Kebiasaan",
                                        metadataRows = listOf(
                                            "Tanggal" to CalendarDateUtils.formatDisplayDate(selectedDateIso),
                                            "Kelas" to classFilter.ifBlank { "Semua Kelas" }
                                        ),
                                        markdown = md,
                                        profile = profile
                                    ).onFailure {
                                        Toast.makeText(context, it.localizedMessage ?: "Gagal ekspor Word", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Word")
                            }
                            OutlinedButton(
                                onClick = {
                                    ExcelXlsxExporter.exportAndShareHabitsXlsx(
                                        context = context,
                                        profile = profile,
                                        dateIso = selectedDateIso,
                                        className = classFilter,
                                        entries = dayEntries
                                    ).onFailure {
                                        Toast.makeText(context, it.localizedMessage ?: "Gagal ekspor Excel", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Excel (.xlsx)")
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
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Belum ada catatan pada tanggal ini",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Ketuk \"Tambah Siswa\" untuk mulai mencentang 7 Kebiasaan Anak Indonesia Hebat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(dayEntries, key = { it.id }) { entry ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.studentName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${entry.className}${entry.nisn.takeIf { it.isNotBlank() }?.let { " • NISN $it" } ?: ""} • ${entry.completedHabits.size}/7 (${entry.completionPercent()}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteEntry(entry.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus siswa", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { entry.completedHabits.size / 7f },
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HabitKey.entries.forEach { habit ->
                                    val done = habit in entry.completedHabits
                                    FilterChip(
                                        selected = done,
                                        onClick = { onToggleHabit(entry.id, habit) },
                                        label = { Text(habit.shortLabel, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            if (entry.reflectionNote.isNotBlank()) {
                                Text(
                                    text = "Catatan: ${entry.reflectionNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
private fun HabitKpiBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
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
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
