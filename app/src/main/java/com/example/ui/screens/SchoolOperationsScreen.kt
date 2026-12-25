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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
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
import com.example.data.model.FinanceCategory
import com.example.data.model.FinanceEntry
import com.example.data.model.FinanceType
import com.example.data.model.RosterStudent
import com.example.data.model.RupiahFormatter
import com.example.data.model.SchoolOpsReportBuilder
import com.example.data.model.SchoolOpsSnapshot
import com.example.data.model.SchoolStaffMember
import com.example.data.model.StaffAttendanceRecord
import com.example.data.model.StaffAttendanceStatus
import com.example.data.model.StudentMasterRecord
import com.example.data.model.StudentMasterStatus
import com.example.data.model.TeacherProfile
import com.example.data.repository.SchoolCloudSyncRepository
import com.example.data.repository.SchoolDispositionRecord
import com.example.data.repository.SchoolWorkspaceRecord
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.IdCardBatchPdfExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.components.PrintableIdCard
import com.example.ui.components.schoolCloudItems
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolOperationsScreen(
    snapshot: SchoolOpsSnapshot,
    rosterStudents: List<RosterStudent>,
    staffList: List<SchoolStaffMember>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    cloudRepo: SchoolCloudSyncRepository,
    initialTab: Int = 0,
    onUpdateSnapshot: (SchoolOpsSnapshot) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var showStudentDialog by remember { mutableStateOf(false) }
    var editingMasterStudent by remember { mutableStateOf<StudentMasterRecord?>(null) }
    var showFinanceDialog by remember { mutableStateOf(false) }
    var editingFinance by remember { mutableStateOf<FinanceEntry?>(null) }
    var showStaffAttDialog by remember { mutableStateOf(false) }
    var editingStaffAtt by remember { mutableStateOf<StaffAttendanceRecord?>(null) }
    var qrCodeInput by remember { mutableStateOf("") }

    // Cloud state
    var cloudCodeInput by remember(snapshot.linkedSchoolCode) { mutableStateOf(snapshot.linkedSchoolCode) }
    var cloudRole by remember(snapshot.linkedSchoolRole) { mutableStateOf(snapshot.linkedSchoolRole.ifBlank { "TU / Admin" }) }
    var announcementInput by remember { mutableStateOf("") }
    var dspTitle by remember { mutableStateOf("") }
    var dspMessage by remember { mutableStateOf("") }
    var isCloudBusy by remember { mutableStateOf(false) }
    var cloudWorkspace by remember { mutableStateOf<SchoolWorkspaceRecord?>(null) }
    var cloudDispositions by remember { mutableStateOf<List<SchoolDispositionRecord>>(emptyList()) }

    val totalIn = remember(snapshot.financeEntries) { snapshot.financeEntries.filter { it.type == FinanceType.PEMASUKAN }.sumOf { it.amount } }
    val totalOut = remember(snapshot.financeEntries) { snapshot.financeEntries.filter { it.type == FinanceType.PENGELUARAN }.sumOf { it.amount } }
    val balance = totalIn - totalOut

    if (showStudentDialog || editingMasterStudent != null) {
        val target = editingMasterStudent
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var nis by remember(target) { mutableStateOf(target?.nis ?: "") }
        var nisn by remember(target) { mutableStateOf(target?.nisn ?: "") }
        var gender by remember(target) { mutableStateOf(target?.gender ?: "L") }
        var cls by remember(target) { mutableStateOf(target?.className ?: "Kelas 7A") }
        var parent by remember(target) { mutableStateOf(target?.parentName ?: "") }
        var origin by remember(target) { mutableStateOf(target?.originSchoolOrTarget ?: "") }
        var status by remember(target) { mutableStateOf(target?.status ?: StudentMasterStatus.BARU_PPDB) }
        var note by remember(target) { mutableStateOf(target?.note ?: "") }
        AlertDialog(
            onDismissRequest = { showStudentDialog = false; editingMasterStudent = null },
            title = { Text(if (target == null) "Tambah Buku Induk / PPDB / Mutasi" else "Edit Buku Induk Siswa") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nama Lengkap Siswa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(nis, { nis = it }, label = { Text("NIS") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(nisn, { nisn = it }, label = { Text("NISN") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(cls, { cls = it }, label = { Text("Kelas/Rombel") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(gender, { gender = it.uppercase().take(1) }, label = { Text("L/P") }, singleLine = true, modifier = Modifier.weight(0.5f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudentMasterStatus.entries.forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    OutlinedTextField(parent, { parent = it }, label = { Text("Nama Orang Tua / Wali") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(origin, { origin = it }, label = { Text("Asal Sekolah / Tujuan Pindah") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Catatan PPDB / Mutasi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    val rec = StudentMasterRecord(
                        id = target?.id ?: "ms_${System.currentTimeMillis()}",
                        name = name.trim(),
                        nis = nis.trim(),
                        nisn = nisn.trim(),
                        gender = gender.ifBlank { "L" },
                        className = cls.trim().ifBlank { "Kelas 7A" },
                        entryYear = target?.entryYear ?: "2026",
                        originSchoolOrTarget = origin.trim(),
                        parentName = parent.trim(),
                        parentPhone = target?.parentPhone ?: "",
                        status = status,
                        note = note.trim()
                    )
                    val updated = if (target == null) listOf(rec) + snapshot.masterStudents
                    else snapshot.masterStudents.map { if (it.id == target.id) rec else it }
                    onUpdateSnapshot(snapshot.copy(masterStudents = updated))
                    showStudentDialog = false
                    editingMasterStudent = null
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showStudentDialog = false; editingMasterStudent = null }) { Text("Batal") } }
        )
    }

    if (showFinanceDialog || editingFinance != null) {
        val target = editingFinance
        var type by remember(target) { mutableStateOf(target?.type ?: FinanceType.PEMASUKAN) }
        var cat by remember(target) { mutableStateOf(target?.category ?: FinanceCategory.BOS) }
        var desc by remember(target) { mutableStateOf(target?.description ?: "") }
        var party by remember(target) { mutableStateOf(target?.partyName ?: "") }
        var receipt by remember(target) { mutableStateOf(target?.receiptNumber ?: "") }
        var amountStr by remember(target) { mutableStateOf(target?.amount?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { showFinanceDialog = false; editingFinance = null },
            title = { Text(if (target == null) "Catat Transaksi Kas Sekolah" else "Edit Transaksi Kas Sekolah") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinanceType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FinanceCategory.entries.forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    OutlinedTextField(desc, { desc = it }, label = { Text("Uraian Transaksi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(amountStr, { amountStr = it.filter { ch -> ch.isDigit() } }, label = { Text("Nominal (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(party, { party = it }, label = { Text("Penyetor / Penerima") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(receipt, { receipt = it }, label = { Text("No. Kuitansi / Bukti") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountStr.toLongOrNull() ?: 0L
                    if (desc.isBlank() || amt <= 0L) return@Button
                    val rec = FinanceEntry(
                        id = target?.id ?: "fin_${System.currentTimeMillis()}",
                        type = type,
                        category = cat,
                        dateIso = target?.dateIso ?: CalendarDateUtils.todayIso(),
                        receiptNumber = receipt.trim(),
                        description = desc.trim(),
                        partyName = party.trim(),
                        amount = amt
                    )
                    val updated = if (target == null) listOf(rec) + snapshot.financeEntries
                    else snapshot.financeEntries.map { if (it.id == target.id) rec else it }
                    onUpdateSnapshot(snapshot.copy(financeEntries = updated))
                    showFinanceDialog = false
                    editingFinance = null
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showFinanceDialog = false; editingFinance = null }) { Text("Batal") } }
        )
    }

    if (showStaffAttDialog || editingStaffAtt != null) {
        val target = editingStaffAtt
        var name by remember(target) { mutableStateOf(target?.staffName ?: "") }
        var roleLabel by remember(target) { mutableStateOf(target?.roleLabel ?: "Guru / GTK") }
        var status by remember(target) { mutableStateOf(target?.status ?: StaffAttendanceStatus.HADIR) }
        var time by remember(target) { mutableStateOf(target?.checkInTime ?: "07:00") }
        var note by remember(target) { mutableStateOf(target?.note ?: "") }
        AlertDialog(
            onDismissRequest = { showStaffAttDialog = false; editingStaffAtt = null },
            title = { Text(if (target == null) "Input Presensi Pegawai (GTK/TU)" else "Edit Presensi Pegawai") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nama Pegawai") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(roleLabel, { roleLabel = it }, label = { Text("Jabatan") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(time, { time = it }, label = { Text("Jam") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StaffAttendanceStatus.entries.forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("Keterangan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    val rec = StaffAttendanceRecord(
                        id = target?.id ?: "sa_${System.currentTimeMillis()}",
                        dateIso = target?.dateIso ?: CalendarDateUtils.todayIso(),
                        staffId = target?.staffId ?: "manual",
                        staffName = name.trim(),
                        roleLabel = roleLabel.trim(),
                        checkInTime = time.trim(),
                        status = status,
                        note = note.trim()
                    )
                    val updated = if (target == null) listOf(rec) + snapshot.staffAttendance
                    else snapshot.staffAttendance.map { if (it.id == target.id) rec else it }
                    onUpdateSnapshot(snapshot.copy(staffAttendance = updated))
                    showStaffAttDialog = false
                    editingStaffAtt = null
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showStaffAttDialog = false; editingStaffAtt = null }) { Text("Batal") } }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pusat Operasi Sekolah", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text("Buku Induk • Keuangan • Absen GTK • Kartu ID • Cloud", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.schoolName} • Saldo ${RupiahFormatter.format(balance)}",
                    customLogo = schoolLogo
                )
            }

            item {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                    listOf("Buku Induk", "Keuangan", "Absen GTK", "Kartu ID", "Cloud").forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ops_tab_$idx")
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Buku Induk Siswa, PPDB & Mutasi", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { showStudentDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("add_master_student_btn")) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp)); Text("Tambah Data")
                                    }
                                    if (rosterStudents.isNotEmpty()) {
                                        OutlinedButton(onClick = {
                                            val existing = snapshot.masterStudents.map { it.name.lowercase() }.toSet()
                                            val imported = rosterStudents.filter { it.name.lowercase() !in existing }.mapIndexed { i, r ->
                                                StudentMasterRecord("ms_${System.currentTimeMillis()}_$i", r.name, "", r.nisn, r.gender.ifBlank { "L" }, r.className, "2026", "", "", "", StudentMasterStatus.AKTIF, "")
                                            }
                                            onUpdateSnapshot(snapshot.copy(masterStudents = snapshot.masterStudents + imported))
                                            Toast.makeText(context, "${imported.size} siswa disalin ke Buku Induk.", Toast.LENGTH_SHORT).show()
                                        }, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp)); Text("Tarik Roster")
                                        }
                                    }
                                    OutlinedButton(onClick = {
                                        DocumentExporter.printMarkdownDocumentPdf(context, "Buku Induk & Rekap Rombel", "Buku Induk Siswa", listOf("Sekolah" to profile.schoolName, "Total" to "${snapshot.masterStudents.size}"), SchoolOpsReportBuilder.buildMasterStudentsMarkdown(profile, snapshot.masterStudents), profile)
                                    }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp)); Text("Cetak PDF")
                                    }
                                }
                            }
                        }
                    }
                    items(snapshot.masterStudents, key = { it.id }) { s ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(s.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            DocTypeBadge(text = s.status.label)
                                        }
                                        Text("${s.className} • NISN ${s.nisn.ifBlank { "-" }} • Ortu: ${s.parentName.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingMasterStudent = s }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit siswa")
                                    }
                                    IconButton(onClick = {
                                        DocumentExporter.printMarkdownDocumentPdf(context, "Surat Mutasi - ${s.name}", "Surat Mutasi", listOf("Siswa" to s.name, "NISN" to s.nisn.ifBlank { "-" }), SchoolOpsReportBuilder.buildMutationLetterMarkdown(profile, s), profile)
                                    }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Cetak surat mutasi")
                                    }
                                    IconButton(onClick = { onUpdateSnapshot(snapshot.copy(masterStudents = snapshot.masterStudents.filterNot { it.id == s.id })) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Keuangan & Buku Kas Umum (BOS / Komite)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    OpsKpi("Masuk", RupiahFormatter.format(totalIn), Modifier.weight(1f))
                                    OpsKpi("Keluar", RupiahFormatter.format(totalOut), Modifier.weight(1f))
                                    OpsKpi("Saldo", RupiahFormatter.format(balance), Modifier.weight(1f))
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { showFinanceDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("add_finance_btn")) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp)); Text("Catat Transaksi")
                                    }
                                    OutlinedButton(onClick = {
                                        DocumentExporter.printMarkdownDocumentPdf(context, "Buku Kas Umum Sekolah", "Laporan BKU", listOf("Saldo Akhir" to RupiahFormatter.format(balance)), SchoolOpsReportBuilder.buildBkuMarkdown(profile, snapshot.financeEntries), profile)
                                    }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp)); Text("Cetak BKU PDF")
                                    }
                                }
                            }
                        }
                    }
                    items(snapshot.financeEntries, key = { it.id }) { f ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        DocTypeBadge(text = f.category.label)
                                        Text(f.description, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                    Text("${CalendarDateUtils.formatDisplayDate(f.dateIso)} • ${f.partyName.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        (if (f.type == FinanceType.PEMASUKAN) "+ " else "- ") + RupiahFormatter.format(f.amount),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (f.type == FinanceType.PEMASUKAN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                IconButton(onClick = { editingFinance = f }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit transaksi")
                                }
                                IconButton(onClick = {
                                    DocumentExporter.printMarkdownDocumentPdf(context, "Kuitansi - ${f.description}", "Kuitansi Resmi", listOf("Nominal" to RupiahFormatter.format(f.amount)), SchoolOpsReportBuilder.buildReceiptMarkdown(profile, f), profile)
                                }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.ReceiptLong, contentDescription = "Cetak kuitansi PDF")
                                }
                                IconButton(onClick = { onUpdateSnapshot(snapshot.copy(financeEntries = snapshot.financeEntries.filterNot { it.id == f.id })) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Presensi Harian Pegawai (GTK & TU)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(qrCodeInput, { qrCodeInput = it }, label = { Text("Scan/Ketik NIP atau Nama GTK") }, singleLine = true, modifier = Modifier.weight(1f))
                                    Button(onClick = {
                                        val q = qrCodeInput.trim()
                                        val match = staffList.firstOrNull { (it.nipOrNuptk.isNotBlank() && it.nipOrNuptk.equals(q, true)) || it.name.contains(q, true) }
                                        if (match != null) {
                                            val rec = StaffAttendanceRecord("sa_${System.currentTimeMillis()}", CalendarDateUtils.todayIso(), match.id, match.name, match.role.shortLabel, "07:00", StaffAttendanceStatus.HADIR, "Check-in cepat")
                                            onUpdateSnapshot(snapshot.copy(staffAttendance = listOf(rec) + snapshot.staffAttendance))
                                            qrCodeInput = ""
                                            Toast.makeText(context, "${match.name} dicatat HADIR.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Pegawai tidak ditemukan di Direktori GTK.", Toast.LENGTH_SHORT).show()
                                        }
                                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Hadir") }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { showStaffAttDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp)); Text("Input Manual")
                                    }
                                    OutlinedButton(onClick = {
                                        DocumentExporter.printMarkdownDocumentPdf(context, "Rekap Kehadiran GTK & TU", "Presensi Pegawai", listOf("Sekolah" to profile.schoolName), SchoolOpsReportBuilder.buildStaffAttendanceMarkdown(profile, snapshot.staffAttendance), profile)
                                    }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp)); Text("Laporan PDF")
                                    }
                                }
                            }
                        }
                    }
                    items(snapshot.staffAttendance, key = { it.id }) { a ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${a.staffName} (${a.roleLabel})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${CalendarDateUtils.formatDisplayDate(a.dateIso)} • ${a.checkInTime} • ${a.status.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { editingStaffAtt = a }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit presensi")
                                }
                                IconButton(onClick = { onUpdateSnapshot(snapshot.copy(staffAttendance = snapshot.staffAttendance.filterNot { it.id == a.id })) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Cetak Batch Kartu Pelajar & Kartu Pegawai PDF (2×4 A4)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "Dilengkapi logo sekolah, ruang foto 3×4, kode matriks identitas unik (QR-style) siap cetak massal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        val cards = rosterStudents.map {
                                            PrintableIdCard(it.name, "NISN", it.nisn, it.className, "Peserta Didik Aktif", isStaff = false)
                                        }.ifEmpty {
                                            snapshot.masterStudents.map {
                                                PrintableIdCard(it.name, "NISN", it.nisn, it.className, it.status.label, isStaff = false)
                                            }
                                        }
                                        IdCardBatchPdfExporter.exportAndShare(context, profile, schoolLogo, cards, "Kartu_Pelajar_${profile.schoolName}")
                                            .onFailure { Toast.makeText(context, it.localizedMessage ?: "Gagal cetak kartu", Toast.LENGTH_SHORT).show() }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_student_id_cards_btn")
                                ) {
                                    Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cetak Kartu Pelajar (${rosterStudents.ifEmpty { snapshot.masterStudents }.size})")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cards = staffList.map {
                                            PrintableIdCard(it.name, "NIP/NUPTK", it.nipOrNuptk, it.role.label, it.subjectOrUnit.ifBlank { it.employmentStatus }, isStaff = true)
                                        }
                                        IdCardBatchPdfExporter.exportAndShare(context, profile, schoolLogo, cards, "Kartu_Pegawai_GTK_${profile.schoolName}")
                                            .onFailure { Toast.makeText(context, it.localizedMessage ?: "Gagal cetak kartu pegawai", Toast.LENGTH_SHORT).show() }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_staff_id_cards_btn")
                                ) {
                                    Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cetak Kartu Pegawai / GTK (${staffList.size})")
                                }
                            }
                        }
                    }
                }

                else -> {
                    schoolCloudItems(
                        codeInput = cloudCodeInput,
                        onCodeInputChange = { cloudCodeInput = it },
                        selectedRole = cloudRole,
                        onSelectRole = {
                            cloudRole = it
                            onUpdateSnapshot(snapshot.copy(linkedSchoolRole = it))
                        },
                        announcementInput = announcementInput,
                        onAnnouncementChange = { announcementInput = it },
                        dspTitle = dspTitle,
                        onDspTitleChange = { dspTitle = it },
                        dspMessage = dspMessage,
                        onDspMessageChange = { dspMessage = it },
                        isBusy = isCloudBusy,
                        workspace = cloudWorkspace,
                        dispositions = cloudDispositions,
                        profile = profile,
                        onPublishWorkspace = {
                            scope.launch {
                                isCloudBusy = true
                                cloudRepo.createOrPublishWorkspace(
                                    existingCode = cloudCodeInput,
                                    profile = profile,
                                    roleLabel = cloudRole,
                                    staffCount = staffList.size,
                                    studentCount = rosterStudents.ifEmpty { snapshot.masterStudents }.size,
                                    announcement = announcementInput
                                ).onSuccess { code ->
                                    cloudCodeInput = code
                                    onUpdateSnapshot(snapshot.copy(linkedSchoolCode = code, linkedSchoolRole = cloudRole))
                                    cloudRepo.fetchWorkspace(code).onSuccess { cloudWorkspace = it }
                                    cloudRepo.fetchDispositions(code).onSuccess { cloudDispositions = it }
                                    Toast.makeText(context, "Ruang Lembaga Cloud aktif! Kode: $code", Toast.LENGTH_LONG).show()
                                }.onFailure { Toast.makeText(context, "Gagal sinkron: ${it.localizedMessage}", Toast.LENGTH_LONG).show() }
                                isCloudBusy = false
                            }
                        },
                        onJoinWorkspace = {
                            scope.launch {
                                isCloudBusy = true
                                cloudRepo.fetchWorkspace(cloudCodeInput)
                                    .onSuccess { ws ->
                                        cloudWorkspace = ws
                                        onUpdateSnapshot(snapshot.copy(linkedSchoolCode = ws.schoolCode, linkedSchoolRole = cloudRole))
                                        cloudRepo.fetchDispositions(ws.schoolCode).onSuccess { cloudDispositions = it }
                                        Toast.makeText(context, "Terhubung ke ${ws.schoolName}.", Toast.LENGTH_SHORT).show()
                                    }
                                    .onFailure { Toast.makeText(context, "Gagal gabung: ${it.localizedMessage}", Toast.LENGTH_LONG).show() }
                                isCloudBusy = false
                            }
                        },
                        onPostDisposition = {
                            val code = cloudWorkspace?.schoolCode ?: cloudCodeInput
                            scope.launch {
                                isCloudBusy = true
                                cloudRepo.postDisposition(code, profile.teacherName, cloudRole, dspTitle, dspMessage, "Terkirim")
                                    .onSuccess {
                                        dspTitle = ""; dspMessage = ""
                                        cloudRepo.fetchDispositions(code).onSuccess { cloudDispositions = it }
                                        Toast.makeText(context, "Disposisi terkirim ke Cloud Lembaga.", Toast.LENGTH_SHORT).show()
                                    }
                                    .onFailure { Toast.makeText(context, "Gagal kirim: ${it.localizedMessage}", Toast.LENGTH_LONG).show() }
                                isCloudBusy = false
                            }
                        },
                        context = context
                    )
                }
            }

            item { PoweredByFooter() }
        }
    }
}

@Composable
private fun OpsKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(10.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
