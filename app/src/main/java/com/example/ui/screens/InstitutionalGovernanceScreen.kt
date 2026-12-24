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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicYearArchiveEntry
import com.example.data.model.AppPortalRole
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceStatus
import com.example.data.model.FinanceType
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.PortalAccessSnapshot
import com.example.data.model.PortalPinSecurity
import com.example.data.model.RupiahFormatter
import com.example.data.model.SchoolOpsSnapshot
import com.example.data.model.StudentMasterRecord
import com.example.data.model.StudentPortalMatcher
import com.example.data.model.StudentQrPayload
import com.example.data.model.TeacherProfile
import com.example.data.repository.SchoolCloudSyncRepository
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.PortalPinPadDialog
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InstitutionalGovernanceScreen(
    role: AppPortalRole, // ADMIN or KEPALA_SEKOLAH
    portalSnapshot: PortalAccessSnapshot,
    schoolOps: SchoolOpsSnapshot,
    staffCount: Int,
    docsCount: Int,
    gradeEntries: List<GradebookEntry>,
    kktpThreshold: Double,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onUpdatePortalSnapshot: (PortalAccessSnapshot) -> Unit,
    onUpdateSchoolOps: (SchoolOpsSnapshot) -> Unit,
    onOpenSchoolStaffTu: (Int) -> Unit,
    onOpenSchoolOperations: (Int) -> Unit,
    onOpenSupervision: () -> Unit,
    onSwitchPortal: () -> Unit,
    attendanceEntries: List<AttendanceEntryItem> = emptyList(),
    schoolCloudRepo: SchoolCloudSyncRepository? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val isAdmin = role == AppPortalRole.ADMIN
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingPinRole by remember { mutableStateOf<AppPortalRole?>(null) }
    var editingStudentCred by remember { mutableStateOf<StudentMasterRecord?>(null) }
    var showCloseYearDialog by remember { mutableStateOf(false) }
    var generatedRecoveryCodeOnce by remember { mutableStateOf<String?>(null) }
    var isSyncingSummaries by remember { mutableStateOf(false) }

    val totalIn = remember(schoolOps.financeEntries) {
        schoolOps.financeEntries.filter { it.type == FinanceType.PEMASUKAN }.sumOf { it.amount }
    }
    val totalOut = remember(schoolOps.financeEntries) {
        schoolOps.financeEntries.filter { it.type == FinanceType.PENGELUARAN }.sumOf { it.amount }
    }
    val balance = totalIn - totalOut
    val masteryPct = remember(gradeEntries, kktpThreshold) {
        if (gradeEntries.isEmpty()) 0.0
        else (gradeEntries.count { it.finalScore() >= kktpThreshold } * 100.0) / gradeEntries.size
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")) }

    editingPinRole?.let { target ->
        PortalPinPadDialog(
            title = "Atur PIN ${target.shortLabel}",
            subtitle = "Masukkan 4–6 digit angka baru untuk mengamankan ${target.title}.",
            isSetupMode = true,
            onSubmitPin = { newPin ->
                val cfg = PortalPinSecurity.createConfig(target, newPin, enabled = true)
                val next = portalSnapshot
                    .copy(pinConfigs = portalSnapshot.pinConfigs + (target.name to cfg))
                    .withAudit(role, "Ubah PIN", "PIN portal ${target.shortLabel} diperbarui & diaktifkan.")
                onUpdatePortalSnapshot(next)
                editingPinRole = null
                Toast.makeText(context, "PIN ${target.shortLabel} berhasil disimpan!", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { editingPinRole = null }
        )
    }

    generatedRecoveryCodeOnce?.let { code ->
        AlertDialog(
            onDismissRequest = { generatedRecoveryCodeOnce = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Simpan Kode Pemulihan Darurat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Catat kode ini di tempat aman! Kode hanya ditampilkan sekali (disimpan sebagai hash SHA-256) untuk mereset PIN jika lupa.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = code,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(code))
                            Toast.makeText(context, "Kode pemulihan disalin.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Salin Kode Pemulihan")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { generatedRecoveryCodeOnce = null }) { Text("Sudah Disimpan") }
            }
        )
    }

    editingStudentCred?.let { st ->
        var nisTxt by remember(st.id) { mutableStateOf(st.nis) }
        var nisnTxt by remember(st.id) { mutableStateOf(st.nisn) }
        var dobTxt by remember(st.id) { mutableStateOf(st.birthDateIso) }
        var phoneTxt by remember(st.id) { mutableStateOf(st.parentPhone) }
        AlertDialog(
            onDismissRequest = { editingStudentCred = null },
            title = { Text("Kredensial Portal: ${st.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Siswa/Orang Tua login memakai NIS/NISN dan Tanggal Lahir.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(nisTxt, { nisTxt = it }, label = { Text("NIS") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(nisnTxt, { nisnTxt = it }, label = { Text("NISN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        dobTxt,
                        { dobTxt = it },
                        label = { Text("Tanggal Lahir (HH-BB-TTTT / TTTT-BB-HH)") },
                        placeholder = { Text("2012-08-15 atau 15-08-2012") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        phoneTxt,
                        { phoneTxt = it },
                        label = { Text("No. WA Orang Tua / Wali") },
                        placeholder = { Text("08xxxxxxxxxx") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val normDob = StudentPortalMatcher.normalizeDateIso(dobTxt)
                    val updatedList = schoolOps.masterStudents.map {
                        if (it.id == st.id) it.copy(
                            nis = nisTxt.trim(),
                            nisn = nisnTxt.trim(),
                            birthDateIso = normDob,
                            parentPhone = phoneTxt.trim()
                        ) else it
                    }
                    onUpdateSchoolOps(schoolOps.copy(masterStudents = updatedList))
                    onUpdatePortalSnapshot(portalSnapshot.withAudit(role, "Edit Kredensial Siswa", "Memperbarui NIS/Tgl Lahir/WA ${st.name}."))
                    editingStudentCred = null
                    Toast.makeText(context, "Kredensial ${st.name} disimpan.", Toast.LENGTH_SHORT).show()
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editingStudentCred = null }) { Text("Batal") } }
        )
    }

    if (showCloseYearDialog) {
        var yearLabel by remember { mutableStateOf(profile.academicYear.ifBlank { "2026/2027" }) }
        AlertDialog(
            onDismissRequest = { showCloseYearDialog = false },
            title = { Text("Tutup Tahun Pelajaran") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Arsip terkunci mencatat ringkasan resmi GTK, Siswa, Dokumen, Nilai & Saldo Kas BOS dengan Kode Verifikasi unik (siap cetak Berita Acara PDF).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(yearLabel, { yearLabel = it }, label = { Text("Tahun Pelajaran") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val code = PortalPinSecurity.generateVerificationCode("SIM")
                    val entry = AcademicYearArchiveEntry(
                        id = "yr_${System.currentTimeMillis()}",
                        academicYear = yearLabel.trim().ifBlank { "2026/2027" },
                        closedAtMillis = System.currentTimeMillis(),
                        schoolName = profile.schoolName,
                        verificationCode = code,
                        totalStaff = staffCount,
                        totalStudents = schoolOps.masterStudents.size,
                        totalDocs = docsCount,
                        totalGrades = gradeEntries.size,
                        financeBalance = balance
                    )
                    val next = portalSnapshot
                        .copy(yearArchives = listOf(entry) + portalSnapshot.yearArchives)
                        .withAudit(role, "Tutup Tahun", "Arsip terkunci ${entry.academicYear} (Kode: $code).")
                    onUpdatePortalSnapshot(next)
                    showCloseYearDialog = false
                    Toast.makeText(context, "Arsip ${entry.academicYear} dibuat (Kode: $code).", Toast.LENGTH_LONG).show()
                }) { Text("Kunci & Arsipkan") }
            },
            dismissButton = { TextButton(onClick = { showCloseYearDialog = false }) { Text("Batal") } }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 900.dp).fillMaxSize().testTag("governance_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PoweredByHeaderBanner(
                    subtitle = "${role.title} • ${profile.brandedAppName()}",
                    customLogo = schoolLogo
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("governance_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(role.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(profile.schoolHeaderLine(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = onSwitchPortal, modifier = Modifier.testTag("governance_switch_portal_btn")) {
                        Text("Portal", maxLines = 1)
                    }
                }
            }

            item {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                    val tabs = if (isAdmin) listOf("Ringkasan", "Atur PIN & Siswa", "Audit & Arsip", "Panduan")
                    else listOf("Eksekutif", "Audit & Pengesahan", "Panduan")
                    tabs.forEachIndexed { idx, label ->
                        Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label, maxLines = 1) })
                    }
                }
            }

            val effectiveTab = if (isAdmin) selectedTab else when (selectedTab) {
                0 -> 0
                1 -> 2
                else -> 3
            }

            when (effectiveTab) {
                0 -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                DocTypeBadge(text = if (isAdmin) "RINGKASAN ADMINISTRATOR" else "DASBOR EKSEKUTIF KEPSEK")
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ExecKpi("GTK / Tendik", "$staffCount", Modifier.weight(1f))
                                    ExecKpi("Siswa Induk", "${schoolOps.masterStudents.size}", Modifier.weight(1f))
                                    ExecKpi("Ketuntasan", "${GradebookReportBuilder.formatNum(masteryPct)}%", Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ExecKpi("Dokumen Ajar", "$docsCount", Modifier.weight(1f))
                                    ExecKpi("Saldo Kas", RupiahFormatter.format(balance), Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Pintasan Layanan Lembaga", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onOpenSchoolStaffTu(0) }) { Text("Direktori GTK & TU") }
                                    OutlinedButton(onClick = { onOpenSchoolOperations(0) }) { Text("Buku Induk Siswa") }
                                    OutlinedButton(onClick = { onOpenSchoolOperations(1) }) { Text("Keuangan BOS") }
                                    OutlinedButton(onClick = onOpenSupervision) { Text("Bundel Supervisi PDF") }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Tampilkan Pilih Portal saat dibuka", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = portalSnapshot.showPortalOnLaunch,
                                        onCheckedChange = { checked ->
                                            onUpdatePortalSnapshot(portalSnapshot.copy(showPortalOnLaunch = checked))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Keamanan PIN Portal (SHA-256 + Salt)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                listOf(AppPortalRole.ADMIN, AppPortalRole.KEPALA_SEKOLAH, AppPortalRole.TAS, AppPortalRole.GURU).forEach { target ->
                                    val cfg = portalSnapshot.pinConfigFor(target)
                                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(target.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                Text(
                                                    if (cfg.isConfigured) (if (cfg.isEnabled) "PIN Aktif" else "PIN Nonaktif") else "Belum diatur",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (cfg.isConfigured) {
                                                Switch(
                                                    checked = cfg.isEnabled,
                                                    onCheckedChange = { en ->
                                                        val updated = portalSnapshot
                                                            .copy(pinConfigs = portalSnapshot.pinConfigs + (target.name to cfg.copy(isEnabled = en)))
                                                            .withAudit(role, "Toggle PIN", "PIN ${target.shortLabel} ${if (en) "diaktifkan" else "dinonaktifkan"}.")
                                                        onUpdatePortalSnapshot(updated)
                                                    }
                                                )
                                            }
                                            IconButton(onClick = { editingPinRole = target }) {
                                                Icon(Icons.Filled.LockReset, contentDescription = "Atur PIN ${target.shortLabel}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Face, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Kebijakan Wajah, Pemulihan & Cloud Ortu", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Wajib verifikasi wajah saat siswa masuk Portal Siswa", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = portalSnapshot.requireFaceForStudentPortal,
                                        onCheckedChange = { checked ->
                                            onUpdatePortalSnapshot(portalSnapshot.copy(requireFaceForStudentPortal = checked))
                                        }
                                    )
                                }
                                Button(
                                    onClick = {
                                        val (rawCode, pair) = PortalPinSecurity.createRecoveryPair()
                                        val next = portalSnapshot
                                            .copy(recoverySaltHex = pair.first, recoveryCodeHashHex = pair.second)
                                            .withAudit(role, "Buat Kode Pemulihan", "Kode pemulihan darurat Admin diperbarui.")
                                        onUpdatePortalSnapshot(next)
                                        generatedRecoveryCodeOnce = rawCode
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("generate_recovery_code_btn")
                                ) {
                                    Icon(Icons.Filled.LockReset, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (portalSnapshot.hasRecoveryCode) "Perbarui Kode Pemulihan Darurat" else "Buat Kode Pemulihan Darurat")
                                }
                                if (schoolCloudRepo != null && schoolOps.linkedSchoolCode.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isSyncingSummaries) return@OutlinedButton
                                            val targets = schoolOps.masterStudents.filter {
                                                (it.nis.isNotBlank() || it.nisn.isNotBlank()) && it.birthDateIso.isNotBlank()
                                            }
                                            if (targets.isEmpty()) {
                                                Toast.makeText(context, "Lengkapi NIS/NISN & Tanggal Lahir siswa terlebih dahulu.", Toast.LENGTH_SHORT).show()
                                                return@OutlinedButton
                                            }
                                            isSyncingSummaries = true
                                            scope.launch {
                                                var okCount = 0
                                                targets.forEach { st ->
                                                    val myGrades = gradeEntries.filter {
                                                        (st.nisn.isNotBlank() && it.nisn == st.nisn) || it.studentName.equals(st.name, ignoreCase = true)
                                                    }
                                                    val myAtt = attendanceEntries.filter {
                                                        (st.nis.isNotBlank() && it.nis == st.nis) || (st.nisn.isNotBlank() && it.nisn == st.nisn) || it.studentName.equals(st.name, ignoreCase = true)
                                                    }
                                                    val hadir = myAtt.count { it.status == AttendanceStatus.HADIR }
                                                    val sakit = myAtt.count { it.status == AttendanceStatus.SAKIT }
                                                    val izin = myAtt.count { it.status == AttendanceStatus.IZIN }
                                                    val alpa = myAtt.count { it.status == AttendanceStatus.ALPA }
                                                    val attPct = if (myAtt.isEmpty()) 100 else (hadir * 100) / myAtt.size
                                                    val avg = if (myGrades.isEmpty()) 0.0 else myGrades.map { it.finalScore() }.average()
                                                    val lastAtt = myAtt.maxByOrNull { "${it.dateIso} ${it.checkInTime}" }
                                                    val lookupId = StudentQrPayload.buildCloudLookupId(
                                                        schoolOps.linkedSchoolCode,
                                                        st.nis.ifBlank { st.nisn },
                                                        st.birthDateIso
                                                    )
                                                    val res = schoolCloudRepo.publishStudentSummary(
                                                        rawCode = schoolOps.linkedSchoolCode,
                                                        lookupId = lookupId,
                                                        studentName = st.name,
                                                        className = st.className,
                                                        schoolName = profile.schoolName,
                                                        avgGrade = avg,
                                                        attendancePercent = attPct,
                                                        hadirCount = hadir,
                                                        sakitCount = sakit,
                                                        izinCount = izin,
                                                        alpaCount = alpa,
                                                        habitPercent = 0,
                                                        lastCheckInLabel = lastAtt?.let { "${it.dateIso} ${it.checkInTime} (${it.status.label})" }.orEmpty(),
                                                        gradesSummary = myGrades.take(8).joinToString(" | ") { "${it.subject}: ${GradebookReportBuilder.formatNum(it.finalScore())}" }
                                                    )
                                                    if (res.isSuccess) okCount++
                                                }
                                                isSyncingSummaries = false
                                                onUpdatePortalSnapshot(portalSnapshot.withAudit(role, "Sinkron Cloud Siswa", "$okCount/${targets.size} ringkasan siswa disinkron ke ${schoolOps.linkedSchoolCode}."))
                                                Toast.makeText(context, "$okCount/${targets.size} ringkasan siswa disinkron ke Cloud Lembaga.", Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        enabled = !isSyncingSummaries,
                                        modifier = Modifier.fillMaxWidth().testTag("sync_student_summaries_btn")
                                    ) {
                                        Icon(Icons.Filled.CloudUpload, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isSyncingSummaries) "Menyinkronkan..." else "Sinkron Ringkasan Siswa ke Cloud (${schoolOps.linkedSchoolCode})")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text("Kredensial Portal Siswa / Orang Tua (NIS + Tanggal Lahir)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    if (schoolOps.masterStudents.isEmpty()) {
                        item {
                            Text("Belum ada siswa di Buku Induk. Tambahkan melalui Pusat Operasi → Buku Induk Siswa.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(schoolOps.masterStudents, key = { it.id }) { st ->
                            Surface(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${st.name} (${st.className})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "NIS: ${st.nis.ifBlank { "-" }} • NISN: ${st.nisn.ifBlank { "-" }} • Tgl Lahir: ${st.birthDateIso.ifBlank { "Belum diisi" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (st.birthDateIso.isBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { editingStudentCred = st }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit kredensial ${st.name}")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.QrCode2, contentDescription = null)
                                    Text("Tutup Tahun Pelajaran & Kode Verifikasi", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                Text("Simpan arsip terkunci resmi lengkap dengan kode verifikasi keaslian dokumen untuk kebutuhan akreditasi & pengawas.", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { showCloseYearDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tutup Tahun & Buat Arsip Terkunci")
                                }
                            }
                        }
                    }
                    items(portalSnapshot.yearArchives, key = { it.id }) { arc ->
                        Surface(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Arsip ${arc.academicYear} • ${arc.verificationCode}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${dateFmt.format(Date(arc.closedAtMillis))} • GTK ${arc.totalStaff} • Siswa ${arc.totalStudents} • Kas ${RupiahFormatter.format(arc.financeBalance)}", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = {
                                    val md = buildString {
                                        appendLine("# BERITA ACARA TUTUP TAHUN PELAJARAN ${arc.academicYear}")
                                        appendLine("- **Kode Verifikasi**: `${arc.verificationCode}`")
                                        appendLine("- **Satuan Pendidikan**: ${arc.schoolName}")
                                        appendLine("- **Tanggal Penguncian**: ${dateFmt.format(Date(arc.closedAtMillis))}")
                                        appendLine("- **Total GTK / Tendik**: ${arc.totalStaff}")
                                        appendLine("- **Total Siswa Buku Induk**: ${arc.totalStudents}")
                                        appendLine("- **Total Perangkat Ajar**: ${arc.totalDocs}")
                                        appendLine("- **Total Data Nilai**: ${arc.totalGrades}")
                                        appendLine("- **Saldo Akhir Kas BOS/Komite**: ${RupiahFormatter.format(arc.financeBalance)}")
                                    }
                                    val qrPayload = "SIMSEKOLAH|ARSIP:${arc.verificationCode}|TA:${arc.academicYear}|NPSN:${profile.schoolNpsn}"
                                    DocumentExporter.printMarkdownDocumentPdf(
                                        context = context,
                                        title = "Berita Acara Tutup Tahun ${arc.academicYear}",
                                        docTypeLabel = "Arsip Lembaga (${arc.verificationCode})",
                                        metadataRows = listOf("Kode Verifikasi" to arc.verificationCode, "Sekolah" to arc.schoolName),
                                        markdown = md,
                                        profile = profile,
                                        qrVerificationPayload = qrPayload,
                                        qrVerificationLabel = "Verifikasi Arsip Resmi: ${arc.verificationCode}"
                                    )
                                }) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = "Cetak PDF Arsip")
                                }
                            }
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.History, contentDescription = null)
                            Text("Audit Log Aktivitas (${portalSnapshot.auditLogs.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    items(portalSnapshot.auditLogs.take(40), key = { it.id }) { log ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("[${log.actorRole}] ${log.action} • ${dateFmt.format(Date(log.timestampMillis))}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                else -> item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Panduan Singkat 1-Menit Portal Lembaga", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("1. **Admin**: Atur identitas sekolah, logo & tanda tangan di Profil, aktifkan PIN tiap portal, dan lengkapi NIS + Tanggal Lahir siswa di tab Atur PIN & Siswa.", style = MaterialTheme.typography.bodySmall)
                            Text("2. **Kepala Sekolah**: Pantau ringkasan GTK, siswa, kas BOS, ketuntasan nilai, cetak Bundel Supervisi PDF, dan kunci arsip Tutup Tahun Pelajaran.", style = MaterialTheme.typography.bodySmall)
                            Text("3. **TAS / TU**: Kelola Data GTK, Buku Induk Siswa, Surat Masuk/Keluar, Sarpras, Keuangan BOS, Presensi GTK & Kartu QR.", style = MaterialTheme.typography.bodySmall)
                            Text("4. **Guru & Wali Kelas**: Susun RPP+/LKPD, kelola Buku Nilai, Katrol, Koreksi LJK, CBT, Analisis Butir & Remedial/Pengayaan.", style = MaterialTheme.typography.bodySmall)
                            Text("5. **Siswa / Orang Tua**: Masuk menggunakan NIS/NISN & Tanggal Lahir untuk memantau nilai, kehadiran, 7 Kebiasaan & catatan guru secara aman (read-only).", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item { PoweredByFooter() }
        }
    }
}

@Composable
private fun ExecKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
