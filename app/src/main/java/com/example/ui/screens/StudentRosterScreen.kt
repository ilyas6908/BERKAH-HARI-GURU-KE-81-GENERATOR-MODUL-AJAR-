package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.RosterStudent
import com.example.data.model.StudentRosterParser
import com.example.data.model.TeacherProfile
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentRosterScreen(
    students: List<RosterStudent>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onSaveStudents: (List<RosterStudent>) -> Unit,
    onApplyToSevenHabits: (List<RosterStudent>) -> Unit,
    onApplyToGradebook: (List<RosterStudent>) -> Unit,
    onApplyToAttendance: (List<RosterStudent>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var defaultClass by remember { mutableStateOf("Kelas 7A") }
    var selectedClassFilter by remember { mutableStateOf("Semua") }
    var isImporting by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<RosterStudent?>(null) }
    var previewImport by remember { mutableStateOf<List<RosterStudent>?>(null) }

    val distinctClasses = remember(students) {
        listOf("Semua") + students.map { it.className }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filteredStudents = remember(students, selectedClassFilter) {
        if (selectedClassFilter == "Semua") students
        else students.filter { it.className.equals(selectedClassFilter, ignoreCase = true) }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isImporting = true
            scope.launch {
                StudentRosterParser.importFromUri(context, uri, defaultClass.ifBlank { "Kelas 7A" })
                    .onSuccess { imported ->
                        if (imported.isEmpty()) {
                            Toast.makeText(context, "Tidak ada nama siswa yang terbaca dari berkas.", Toast.LENGTH_LONG).show()
                        } else {
                            previewImport = imported
                        }
                    }
                    .onFailure { err ->
                        Toast.makeText(context, "Gagal impor: ${err.localizedMessage ?: "format tidak didukung"}", Toast.LENGTH_LONG).show()
                    }
                isImporting = false
            }
        }
    }

    if (previewImport != null) {
        val pending = previewImport!!
        AlertDialog(
            onDismissRequest = { previewImport = null },
            title = { Text("Konfirmasi Impor (${pending.size} Siswa)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pratinjau 5 siswa pertama:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    pending.take(5).forEachIndexed { idx, s ->
                        Text(
                            text = "${idx + 1}. ${s.name} • ${s.className}${s.nisn.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (pending.size > 5) {
                        Text(
                            text = "...dan ${pending.size - 5} siswa lainnya.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val existingKeys = students.map { "${it.name.lowercase()}|${it.className.lowercase()}" }.toSet()
                        val merged = students + pending.filter {
                            "${it.name.lowercase()}|${it.className.lowercase()}" !in existingKeys
                        }
                        onSaveStudents(merged)
                        previewImport = null
                        Toast.makeText(context, "Berhasil mengimpor ${merged.size - students.size} siswa baru.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Gabungkan") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        onSaveStudents(pending)
                        previewImport = null
                        Toast.makeText(context, "Daftar siswa diganti (${pending.size} siswa).", Toast.LENGTH_SHORT).show()
                    }) { Text("Ganti Semua") }
                    TextButton(onClick = { previewImport = null }) { Text("Batal") }
                }
            }
        )
    }

    if (showAddDialog || editingStudent != null) {
        val target = editingStudent
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var nisn by remember(target) { mutableStateOf(target?.nisn ?: "") }
        var cls by remember(target) { mutableStateOf(target?.className ?: if (selectedClassFilter != "Semua") selectedClassFilter else defaultClass) }
        var jk by remember(target) { mutableStateOf(target?.gender?.ifBlank { "L" } ?: "L") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingStudent = null },
            title = { Text(if (target == null) "Tambah Siswa ke Daftar Bersama" else "Edit Data Siswa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Lengkap Siswa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("roster_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cls,
                            onValueChange = { cls = it },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = jk == "L", onClick = { jk = "L" }, label = { Text("Laki-laki (L)") })
                        FilterChip(selected = jk == "P", onClick = { jk = "P" }, label = { Text("Perempuan (P)") })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val item = RosterStudent(
                                id = target?.id ?: "rst_${System.currentTimeMillis()}_${students.size}",
                                name = StudentRosterParser.sanitizeCell(name),
                                nisn = StudentRosterParser.sanitizeCell(nisn, 24),
                                className = StudentRosterParser.sanitizeCell(cls, 40).ifBlank { "Kelas 7A" },
                                gender = jk
                            )
                            val updated = if (target == null) students + item
                            else students.map { if (it.id == target.id) item else it }
                            onSaveStudents(updated)
                            showAddDialog = false
                            editingStudent = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; editingStudent = null }) { Text("Batal") }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daftar Siswa Bersama",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Impor CSV / Excel (.xlsx) sekali pakai untuk 7 Kebiasaan, Nilai KKTP & Presensi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.schoolName} • ${students.size} siswa tersimpan",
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
                        OutlinedTextField(
                            value = defaultClass,
                            onValueChange = { defaultClass = it },
                            label = { Text("Kelas Default saat Impor (jika kolom Kelas kosong)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    openDocumentLauncher.launch(
                                        arrayOf(
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "text/plain",
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                                        )
                                    )
                                },
                                enabled = !isImporting,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("roster_import_button")
                            ) {
                                if (isImporting) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Impor CSV / Excel")
                            }
                            OutlinedButton(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("roster_add_manual_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Tambah Manual")
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
                                        val file = File(dir, "Template_Daftar_Siswa_AjarMerdeka.csv")
                                        file.writeText(StudentRosterParser.buildTemplateCsv(), Charsets.UTF_8)
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/csv"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(send, "Bagikan / Simpan Template CSV"))
                                    }.onFailure {
                                        Toast.makeText(context, it.localizedMessage ?: "Gagal membuat template", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Template CSV")
                            }
                        }

                        if (filteredStudents.isNotEmpty()) {
                            Text(
                                text = "Salin ${filteredStudents.size} siswa (${selectedClassFilter}) ke modul:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onApplyToSevenHabits(filteredStudents) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("roster_apply_habits")
                                ) {
                                    Icon(Icons.Filled.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("7 Kebiasaan")
                                }
                                OutlinedButton(
                                    onClick = { onApplyToGradebook(filteredStudents) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("roster_apply_gradebook")
                                ) {
                                    Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Nilai KKTP")
                                }
                                OutlinedButton(
                                    onClick = { onApplyToAttendance(filteredStudents) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("roster_apply_attendance")
                                ) {
                                    Icon(Icons.Filled.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Presensi Harian")
                                }
                            }
                        }
                    }
                }
            }

            if (distinctClasses.size > 1) {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        distinctClasses.forEach { cls ->
                            FilterChip(
                                selected = selectedClassFilter == cls,
                                onClick = { selectedClassFilter = cls },
                                label = { Text(cls) }
                            )
                        }
                    }
                }
            }

            if (filteredStudents.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                            Text(
                                text = "Belum ada daftar siswa bersama",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Impor file CSV atau Excel (.xlsx) dengan kolom Nama, NISN, Kelas, L/P. Cukup sekali impor tanpa izin penyimpanan luas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredStudents, key = { it.id }) { s ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = buildString {
                                        append(s.className)
                                        if (s.nisn.isNotBlank()) append(" • NISN ${s.nisn}")
                                        if (s.gender.isNotBlank()) append(" • ${s.gender}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { editingStudent = s },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit siswa")
                            }
                            IconButton(
                                onClick = { onSaveStudents(students.filterNot { it.id == s.id }) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus siswa", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item { PoweredByFooter() }
        }
    }
}
