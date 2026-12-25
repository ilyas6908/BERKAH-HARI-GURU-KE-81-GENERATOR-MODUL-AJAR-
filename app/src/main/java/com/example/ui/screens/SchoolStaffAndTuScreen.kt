package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableView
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AppWorkMode
import com.example.data.model.CorrespondenceType
import com.example.data.model.InventoryCondition
import com.example.data.model.SchoolCorrespondenceItem
import com.example.data.model.SchoolInventoryItem
import com.example.data.model.SchoolStaffMember
import com.example.data.model.SchoolStaffSnapshot
import com.example.data.model.StaffReportBuilder
import com.example.data.model.StaffRole
import com.example.data.model.StaffRosterParser
import com.example.data.model.TeacherProfile
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.components.StaffTemplateExporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolStaffAndTuScreen(
    snapshot: SchoolStaffSnapshot,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    initialTab: Int = 0,
    onUpdateSnapshot: (SchoolStaffSnapshot) -> Unit,
    onApplyMemberToProfile: (SchoolStaffMember) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var searchQuery by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf<StaffRole?>(null) }

    var showStaffDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<SchoolStaffMember?>(null) }
    var showCorrDialog by remember { mutableStateOf(false) }
    var editingCorr by remember { mutableStateOf<SchoolCorrespondenceItem?>(null) }
    var showInvDialog by remember { mutableStateOf(false) }
    var editingInv by remember { mutableStateOf<SchoolInventoryItem?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            StaffRosterParser.importFromUri(context, uri)
                .onSuccess { imported ->
                    if (imported.isEmpty()) {
                        Toast.makeText(context, "Tidak ada baris data guru/tendik yang terbaca.", Toast.LENGTH_LONG).show()
                        return@onSuccess
                    }
                    val existingKeys = snapshot.staffList.map { "${it.name.lowercase()}|${it.nipOrNuptk.lowercase()}" }.toSet()
                    val merged = snapshot.staffList + imported.filter {
                        "${it.name.lowercase()}|${it.nipOrNuptk.lowercase()}" !in existingKeys
                    }
                    val added = merged.size - snapshot.staffList.size
                    onUpdateSnapshot(snapshot.copy(staffList = merged))
                    Toast.makeText(context, "Berhasil mengimpor $added data GTK/Wali/TU baru (total ${merged.size}).", Toast.LENGTH_LONG).show()
                }
                .onFailure { err ->
                    Toast.makeText(context, "Gagal impor: ${err.localizedMessage ?: "format tidak didukung"}", Toast.LENGTH_LONG).show()
                }
        }
    }

    val filteredStaff = remember(snapshot.staffList, searchQuery, roleFilter) {
        snapshot.staffList.filter { m ->
            val matchRole = roleFilter == null || m.role == roleFilter
            val matchQ = searchQuery.isBlank() ||
                m.name.contains(searchQuery, ignoreCase = true) ||
                m.nipOrNuptk.contains(searchQuery, ignoreCase = true) ||
                m.homeroomClass.contains(searchQuery, ignoreCase = true) ||
                m.subjectOrUnit.contains(searchQuery, ignoreCase = true)
            matchRole && matchQ
        }
    }

    if (showStaffDialog || editingStaff != null) {
        val target = editingStaff
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var nip by remember(target) { mutableStateOf(target?.nipOrNuptk ?: "") }
        var role by remember(target) { mutableStateOf(target?.role ?: StaffRole.GURU_MAPEL) }
        var subject by remember(target) { mutableStateOf(target?.subjectOrUnit ?: "") }
        var homeroom by remember(target) { mutableStateOf(target?.homeroomClass ?: "") }
        var phone by remember(target) { mutableStateOf(target?.phone ?: "") }
        var email by remember(target) { mutableStateOf(target?.email ?: "") }
        var status by remember(target) { mutableStateOf(target?.employmentStatus ?: "PNS") }

        AlertDialog(
            onDismissRequest = { showStaffDialog = false; editingStaff = null },
            title = { Text(if (target == null) "Tambah Data GTK / Tendik / TU" else "Edit Data GTK / Tendik") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nama Lengkap & Gelar") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("staff_name_input"))
                    OutlinedTextField(nip, { nip = it }, label = { Text("NIP / NUPTK / NIK") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Jabatan / Peran:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StaffRole.entries.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.shortLabel) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    OutlinedTextField(subject, { subject = it }, label = { Text("Mapel / Unit Kerja TU") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (role.isHomeroomCapable) {
                        OutlinedTextField(homeroom, { homeroom = it }, label = { Text("Wali Kelas (mis. Kelas 7A)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(phone, { phone = it }, label = { Text("No HP/WA") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                        OutlinedTextField(status, { status = it }, label = { Text("Status") }, singleLine = true, modifier = Modifier.weight(0.75f))
                    }
                    OutlinedTextField(email, { email = it }, label = { Text("Email (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) return@Button
                        val item = SchoolStaffMember(
                            id = target?.id ?: "stf_${System.currentTimeMillis()}_${snapshot.staffList.size}",
                            name = name.trim(),
                            nipOrNuptk = nip.trim(),
                            role = role,
                            subjectOrUnit = subject.trim(),
                            homeroomClass = if (role.isHomeroomCapable) homeroom.trim() else "",
                            phone = phone.trim(),
                            email = email.trim(),
                            employmentStatus = status.trim().ifBlank { "PNS" }
                        )
                        val updated = if (target == null) listOf(item) + snapshot.staffList
                        else snapshot.staffList.map { if (it.id == target.id) item else it }
                        onUpdateSnapshot(snapshot.copy(staffList = updated))
                        showStaffDialog = false
                        editingStaff = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("save_staff_btn")
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showStaffDialog = false; editingStaff = null }) { Text("Batal") } }
        )
    }

    if (showCorrDialog || editingCorr != null) {
        val target = editingCorr
        var type by remember(target) { mutableStateOf(target?.type ?: CorrespondenceType.MASUK) }
        var number by remember(target) { mutableStateOf(target?.letterNumber ?: "") }
        var dateIso by remember(target) { mutableStateOf(target?.dateIso ?: CalendarDateUtils.todayIso()) }
        var sender by remember(target) { mutableStateOf(target?.senderOrTarget ?: "") }
        var subject by remember(target) { mutableStateOf(target?.subject ?: "") }
        var disposition by remember(target) { mutableStateOf(target?.dispositionOrNote ?: "") }
        var status by remember(target) { mutableStateOf(target?.status ?: "Diproses") }

        AlertDialog(
            onDismissRequest = { showCorrDialog = false; editingCorr = null },
            title = { Text(if (target == null) "Catat Agenda Surat TU" else "Edit Agenda Surat TU") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CorrespondenceType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    OutlinedTextField(number, { number = it }, label = { Text("Nomor Surat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(dateIso, { dateIso = it }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sender, { sender = it }, label = { Text(if (type == CorrespondenceType.MASUK) "Instansi Pengirim" else "Tujuan Surat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subject, { subject = it }, label = { Text("Perihal / Ringkasan Isi") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    OutlinedTextField(disposition, { disposition = it }, label = { Text("Disposisi / Tindak Lanjut") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(status, { status = it }, label = { Text("Status (Diproses / Selesai / Arsip)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.isBlank()) return@Button
                        val item = SchoolCorrespondenceItem(
                            id = target?.id ?: "cor_${System.currentTimeMillis()}",
                            type = type,
                            letterNumber = number.trim().ifBlank { "421/${snapshot.correspondences.size + 1}/2026" },
                            dateIso = dateIso.trim().ifBlank { CalendarDateUtils.todayIso() },
                            senderOrTarget = sender.trim().ifBlank { "-" },
                            subject = subject.trim(),
                            dispositionOrNote = disposition.trim(),
                            status = status.trim().ifBlank { "Diproses" }
                        )
                        val updated = if (target == null) listOf(item) + snapshot.correspondences
                        else snapshot.correspondences.map { if (it.id == target.id) item else it }
                        onUpdateSnapshot(snapshot.copy(correspondences = updated))
                        showCorrDialog = false
                        editingCorr = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showCorrDialog = false; editingCorr = null }) { Text("Batal") } }
        )
    }

    if (showInvDialog || editingInv != null) {
        val target = editingInv
        var code by remember(target) { mutableStateOf(target?.code ?: "") }
        var name by remember(target) { mutableStateOf(target?.name ?: "") }
        var location by remember(target) { mutableStateOf(target?.location ?: "Ruang Kelas 7A") }
        var qty by remember(target) { mutableStateOf(target?.quantity?.toString() ?: "1") }
        var cond by remember(target) { mutableStateOf(target?.condition ?: InventoryCondition.BAIK) }
        var note by remember(target) { mutableStateOf(target?.note ?: "") }

        AlertDialog(
            onDismissRequest = { showInvDialog = false; editingInv = null },
            title = { Text(if (target == null) "Tambah Inventaris Sarpras" else "Edit Inventaris Sarpras") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(code, { code = it }, label = { Text("Kode Barang") }, singleLine = true, modifier = Modifier.weight(0.9f))
                        OutlinedTextField(qty, { qty = it }, label = { Text("Jumlah") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    OutlinedTextField(name, { name = it }, label = { Text("Nama Barang / Aset") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(location, { location = it }, label = { Text("Ruang / Lokasi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        InventoryCondition.entries.forEach { c ->
                            FilterChip(selected = cond == c, onClick = { cond = c }, label = { Text(c.label) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("Catatan / Tahun Perolehan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank()) return@Button
                        val item = SchoolInventoryItem(
                            id = target?.id ?: "inv_${System.currentTimeMillis()}",
                            code = code.trim(),
                            name = name.trim(),
                            location = location.trim().ifBlank { "Sekolah" },
                            quantity = (qty.toIntOrNull() ?: 1).coerceAtLeast(0),
                            condition = cond,
                            note = note.trim()
                        )
                        val updated = if (target == null) listOf(item) + snapshot.inventories
                        else snapshot.inventories.map { if (it.id == target.id) item else it }
                        onUpdateSnapshot(snapshot.copy(inventories = updated))
                        showInvDialog = false
                        editingInv = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showInvDialog = false; editingInv = null }) { Text("Batal") } }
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
                        Text(
                            text = "Direktori GTK & Pusat TU",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Data Guru, Wali Kelas, Tendik • Surat TU • Sarpras",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.schoolName} • ${snapshot.workMode.shortLabel} • ${snapshot.staffList.size} GTK/TU",
                    customLogo = schoolLogo
                )
            }

            // Universal Mode Switcher: Guru/Wali Kelas vs TU/Administrasi Sekolah
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DocTypeBadge(text = "APLIKASI UNIVERSAL SATUAN PENDIDIKAN")
                        Text(snapshot.workMode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppWorkMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = snapshot.workMode == mode,
                                    onClick = {
                                        onUpdateSnapshot(snapshot.copy(workMode = mode))
                                        Toast.makeText(context, "Beranda diubah ke ${mode.label}.", Toast.LENGTH_SHORT).show()
                                    },
                                    label = { Text(mode.shortLabel) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("mode_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Guru & Wali (${snapshot.staffList.size})", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tu_tab_staff")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Surat TU (${snapshot.correspondences.size})", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tu_tab_mail")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Sarpras (${snapshot.inventories.size})", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tu_tab_inventory")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TuKpi("Total GTK/TU", "${snapshot.staffList.size}", Modifier.weight(1f))
                                    TuKpi("Wali Kelas", "${snapshot.staffList.count { it.role == StaffRole.WALI_KELAS || it.homeroomClass.isNotBlank() }}", Modifier.weight(1f))
                                    TuKpi("Tendik / TU", "${snapshot.staffList.count { it.role in listOf(StaffRole.TU_ADMIN, StaffRole.OPERATOR, StaffRole.PUSTAKAWAN, StaffRole.LABORAN, StaffRole.KEUANGAN) }}", Modifier.weight(1f))
                                }

                                Text(
                                    "Unduh template Excel (.xlsx) atau CSV, isi daftar guru, wali kelas, dan tendik, lalu impor sekaligus.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            importLauncher.launch(
                                                arrayOf(
                                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                    "text/csv",
                                                    "text/comma-separated-values",
                                                    "text/plain"
                                                )
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("import_staff_btn")
                                    ) {
                                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Impor Excel/CSV")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            StaffTemplateExporter.shareTemplateXlsx(context, profile)
                                                .onFailure { Toast.makeText(context, it.localizedMessage ?: "Gagal membuat template", Toast.LENGTH_SHORT).show() }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("download_staff_xlsx_tpl_btn")
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Template Excel")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            StaffTemplateExporter.shareTemplateCsv(context)
                                                .onFailure { Toast.makeText(context, it.localizedMessage ?: "Gagal membuat template CSV", Toast.LENGTH_SHORT).show() }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("download_staff_csv_tpl_btn")
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Template CSV")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            StaffTemplateExporter.shareStaffExportXlsx(context, profile, snapshot.staffList)
                                                .onFailure { Toast.makeText(context, it.localizedMessage ?: "Gagal ekspor Excel", Toast.LENGTH_SHORT).show() }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ekspor .xlsx")
                                    }
                                    OutlinedButton(
                                        onClick = { showStaffDialog = true },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("add_staff_manual_btn")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Tambah Manual")
                                    }
                                }

                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    label = { Text("Cari nama, NIP, mapel, atau kelas wali") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(selected = roleFilter == null, onClick = { roleFilter = null }, label = { Text("Semua") }, modifier = Modifier.heightIn(min = 48.dp))
                                    listOf(StaffRole.KEPALA_SEKOLAH, StaffRole.WALI_KELAS, StaffRole.GURU_MAPEL, StaffRole.TU_ADMIN, StaffRole.OPERATOR).forEach { r ->
                                        FilterChip(selected = roleFilter == r, onClick = { roleFilter = r }, label = { Text(r.shortLabel) }, modifier = Modifier.heightIn(min = 48.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (filteredStaff.isEmpty()) {
                        item {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Belum ada data guru / wali kelas / TU. Klik 'Template Excel' atau 'Template CSV' untuk mengisi, lalu 'Impor Excel/CSV'.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredStaff, key = { it.id }) { m ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(m.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                DocTypeBadge(text = m.role.shortLabel)
                                            }
                                            Text(
                                                "NIP/NUPTK: ${m.nipOrNuptk.ifBlank { "-" }} • ${m.employmentStatus}" +
                                                    (m.subjectOrUnit.takeIf { it.isNotBlank() }?.let { " • $it" } ?: "") +
                                                    (m.homeroomClass.takeIf { it.isNotBlank() && it != "-" }?.let { " • Wali $it" } ?: ""),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (m.phone.isNotBlank() || m.email.isNotBlank()) {
                                                Text(
                                                    listOf(m.phone, m.email).filter { it.isNotBlank() }.joinToString(" • "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        IconButton(onClick = { editingStaff = m }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit GTK")
                                        }
                                        IconButton(
                                            onClick = { onUpdateSnapshot(snapshot.copy(staffList = snapshot.staffList.filterNot { it.id == m.id })) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Hapus GTK", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onApplyMemberToProfile(m) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.PersonPin, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (m.role == StaffRole.KEPALA_SEKOLAH) "Jadikan Kepala Sekolah Aktif"
                                            else "Jadikan Profil Aktif"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Buku Agenda Surat Masuk & Keluar (TU)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { showCorrDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("add_correspondence_btn")) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Catat Surat")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            DocumentExporter.printMarkdownDocumentPdf(
                                                context = context,
                                                title = "Buku Agenda Surat Masuk & Keluar",
                                                docTypeLabel = "Agenda Surat TU",
                                                metadataRows = listOf("Satuan Pendidikan" to profile.schoolName, "Total Surat" to "${snapshot.correspondences.size}"),
                                                markdown = StaffReportBuilder.buildCorrespondenceMarkdown(profile, snapshot.correspondences),
                                                profile = profile
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cetak PDF")
                                    }
                                }
                            }
                        }
                    }
                    items(snapshot.correspondences, key = { it.id }) { c ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        DocTypeBadge(text = c.type.shortLabel)
                                        Text(c.letterNumber, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                    Text("${c.subject} • ${c.senderOrTarget}", style = MaterialTheme.typography.bodySmall)
                                    Text("${CalendarDateUtils.formatDisplayDate(c.dateIso)} • Status: ${c.status}" +
                                        (c.dispositionOrNote.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                    IconButton(onClick = { editingCorr = c }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit surat")
                                    }
                                    IconButton(
                                        onClick = { onUpdateSnapshot(snapshot.copy(correspondences = snapshot.correspondences.filterNot { it.id == c.id })) },
                                        modifier = Modifier.size(48.dp)
                                    ) { Icon(Icons.Filled.Delete, contentDescription = "Hapus surat", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Inventaris & Sarana Prasarana Sekolah", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { showInvDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("add_inventory_btn")) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tambah Aset")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            DocumentExporter.printMarkdownDocumentPdf(
                                                context = context,
                                                title = "Laporan Inventaris Sarpras ${profile.schoolName}",
                                                docTypeLabel = "Inventaris Sarpras",
                                                metadataRows = listOf("Satuan Pendidikan" to profile.schoolName, "Total Item" to "${snapshot.inventories.size}"),
                                                markdown = StaffReportBuilder.buildInventoryMarkdown(profile, snapshot.inventories),
                                                profile = profile
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cetak PDF")
                                    }
                                }
                            }
                        }
                    }
                    items(snapshot.inventories, key = { it.id }) { inv ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = if (inv.condition == InventoryCondition.BAIK) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        Text(inv.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                    Text("${inv.code.ifBlank { "-" }} • ${inv.quantity} unit • ${inv.location} • ${inv.condition.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { editingInv = inv }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit aset")
                                }
                                IconButton(
                                    onClick = { onUpdateSnapshot(snapshot.copy(inventories = snapshot.inventories.filterNot { it.id == inv.id })) },
                                    modifier = Modifier.size(48.dp)
                                ) { Icon(Icons.Filled.Delete, contentDescription = "Hapus aset", tint = MaterialTheme.colorScheme.error) }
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
private fun TuKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
