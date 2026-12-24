package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AcademicYearArchiveEntry
import com.example.data.model.AppPortalRole
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceStatus
import com.example.data.model.DataHealthChecker
import com.example.data.model.DataHealthSeverity
import com.example.data.model.FinanceType
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.MasterScheduleEntry
import com.example.data.model.PortalAccessSnapshot
import com.example.data.model.PortalPinSecurity
import com.example.data.model.RupiahFormatter
import com.example.data.model.SchoolAnnouncementItem
import com.example.data.model.SchoolOpsSnapshot
import com.example.data.model.SchoolStaffMember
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
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppStrings
import com.example.ui.theme.SchoolAccentTheme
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
    onOpenWakaAcademic: () -> Unit = {},
    onSwitchPortal: () -> Unit,
    attendanceEntries: List<AttendanceEntryItem> = emptyList(),
    schoolCloudRepo: SchoolCloudSyncRepository? = null,
    wakaEntriesCount: Int = 0,
    wakaJtmTotal: Int = 0,
    bkCount: Int = 0,
    accentTheme: SchoolAccentTheme = SchoolAccentTheme.EMERALD,
    onSelectAccentTheme: (SchoolAccentTheme) -> Unit = {},
    appLanguage: AppLanguage = AppLanguage.ID,
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    staffList: List<SchoolStaffMember> = emptyList(),
    wakaEntries: List<MasterScheduleEntry> = emptyList(),
    onExportYearEndZip: () -> Unit = {},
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
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var generatedRecoveryCodeOnce by remember { mutableStateOf<String?>(null) }
    var isSyncingSummaries by remember { mutableStateOf(false) }
    var schoolStartDraft by remember(portalSnapshot.schoolStartTimeHm) { mutableStateOf(portalSnapshot.schoolStartTimeHm) }

    val subjectAvgBars = remember(gradeEntries) {
        gradeEntries
            .groupBy { it.subject.ifBlank { "Umum" } }
            .map { (subj, list) -> subj.take(10) to list.map { it.finalScore() }.average().toFloat() }
            .sortedByDescending { it.second }
            .take(6)
    }
    val classAttendanceBars = remember(attendanceEntries) {
        attendanceEntries
            .groupBy { it.className.ifBlank { "Umum" } }
            .map { (cls, list) ->
                val pct = if (list.isEmpty()) 0f else (list.count { it.status == AttendanceStatus.HADIR } * 100f) / list.size
                cls.take(10) to pct
            }
            .sortedByDescending { it.second }
            .take(6)
    }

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

    if (showAnnouncementDialog) {
        var annTitle by remember { mutableStateOf("") }
        var annBody by remember { mutableStateOf("") }
        var annAudience by remember { mutableStateOf("Semua Warga Sekolah") }
        var annPinned by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Buat Pengumuman Sekolah") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(annTitle, { annTitle = it }, label = { Text("Judul Pengumuman") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(annBody, { annBody = it }, label = { Text("Isi Pengumuman") }, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
                    Text("Target Pembaca:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Semua Warga Sekolah", "Guru & Tendik", "Siswa & Orang Tua").forEach { aud ->
                            FilterChip(
                                selected = annAudience == aud,
                                onClick = { annAudience = aud },
                                label = { Text(aud) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = annPinned, onCheckedChange = { annPinned = it })
                        Text("Sematkan di posisi paling atas", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (annTitle.isBlank() || annBody.isBlank()) {
                            Toast.makeText(context, "Judul dan isi pengumuman wajib diisi.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val item = SchoolAnnouncementItem(
                            id = "ann_${System.currentTimeMillis()}",
                            title = annTitle.trim(),
                            body = annBody.trim(),
                            audience = annAudience,
                            dateIso = CalendarDateUtils.todayIso(),
                            authorRole = role.shortLabel,
                            pinned = annPinned
                        )
                        val next = portalSnapshot
                            .copy(announcements = (listOf(item) + portalSnapshot.announcements).take(40))
                            .withAudit(role, "Buat Pengumuman", item.title)
                        onUpdatePortalSnapshot(next)
                        showAnnouncementDialog = false
                        Toast.makeText(context, "Pengumuman dipublikasikan!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("governance_save_announcement_btn")
                ) { Text("Terbitkan") }
            },
            dismissButton = { TextButton(onClick = { showAnnouncementDialog = false }) { Text("Batal") } }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWideTablet = maxWidth >= 820.dp
        LazyColumn(
            modifier = Modifier.widthIn(max = if (isWideTablet) 1180.dp else 900.dp).fillMaxSize().testTag("governance_screen_list"),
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
                                    OutlinedButton(onClick = onOpenWakaAcademic) { Text("Waka Akademik") }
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
                                Text("Kunci Otomatis Portal Admin/Kepsek/TU saat idle:", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 4.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(0 to "Nonaktif", 5 to "5 mnt", 15 to "15 mnt", 30 to "30 mnt").forEach { (mins, lbl) ->
                                        FilterChip(
                                            selected = portalSnapshot.autoLockMinutes == mins,
                                            onClick = {
                                                val updated = portalSnapshot
                                                    .copy(autoLockMinutes = mins)
                                                    .withAudit(role, "Ubah Auto-Lock Portal", if (mins == 0) "Dinonaktifkan" else "$mins menit idle")
                                                onUpdatePortalSnapshot(updated)
                                            },
                                            label = { Text(lbl) },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("gov_autolock_$mins")
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        val monthLabel = SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(Date())
                                        val totalAtt = attendanceEntries.size
                                        val hadirAtt = attendanceEntries.count { it.status == AttendanceStatus.HADIR }
                                        val pctAtt = if (totalAtt == 0) 0 else (hadirAtt * 100) / totalAtt
                                        val avgScore = if (gradeEntries.isEmpty()) 0.0 else gradeEntries.map { it.finalScore() }.average()
                                        val md = buildString {
                                            appendLine("# LAPORAN BULANAN EKSEKUTIF PIMPINAN")
                                            appendLine("**Sekolah:** ${profile.schoolName.ifBlank { "SIM Sekolah" }} (NPSN: ${profile.schoolNpsn.ifBlank { "-" }})")
                                            appendLine("**Periode:** $monthLabel • **Tahun Ajaran:** ${profile.academicYear}")
                                            appendLine()
                                            appendLine("## 1. Ringkasan Kinerja Lembaga")
                                            appendLine("| Indikator | Capaian |")
                                            appendLine("| --- | --- |")
                                            appendLine("| Total GTK / Tendik | $staffCount orang |")
                                            appendLine("| Total Siswa (Buku Induk) | ${schoolOps.masterStudents.size} siswa |")
                                            appendLine("| Perangkat Ajar Tersimpan | $docsCount dokumen |")
                                            appendLine("| Kehadiran Siswa Tercatat | $hadirAtt / $totalAtt ($pctAtt%) |")
                                            appendLine("| Rata-rata Nilai KKTP | ${"%.1f".format(avgScore)} (KKTP ${"%.0f".format(kktpThreshold)}) |")
                                            appendLine("| Jadwal Induk Waka Akademik | $wakaEntriesCount sesi ($wakaJtmTotal JP/minggu) |")
                                            appendLine("| Catatan Poin BK | $bkCount entri |")
                                            appendLine("| Arsip Tutup Tahun | ${portalSnapshot.yearArchives.size} arsip |")
                                            appendLine()
                                            appendLine("## 2. Ringkasan Keuangan Kas BOS / Komite")
                                            appendLine("- **Total Pemasukan:** ${RupiahFormatter.format(totalIn)}")
                                            appendLine("- **Total Pengeluaran:** ${RupiahFormatter.format(totalOut)}")
                                            appendLine("- **Saldo Akhir:** ${RupiahFormatter.format(balance)}")
                                            appendLine()
                                            appendLine("## 3. Aktivitas Audit Terakhir")
                                            if (portalSnapshot.auditLogs.isEmpty()) {
                                                appendLine("_Belum ada catatan audit terbaru._")
                                            } else {
                                                portalSnapshot.auditLogs.take(8).forEach { log ->
                                                    val ts = SimpleDateFormat("dd/MM HH:mm", Locale("id", "ID")).format(Date(log.timestampMillis))
                                                    appendLine("- [$ts] **${log.actorRole}** — ${log.action}: ${log.detail}")
                                                }
                                            }
                                            appendLine()
                                            appendLine("---")
                                            appendLine("Dokumen dicetak otomatis melalui **${profile.brandedAppName()}**.")
                                        }
                                        val code = PortalPinSecurity.generateVerificationCode("LPB")
                                        onUpdatePortalSnapshot(portalSnapshot.withAudit(role, "Cetak Laporan Bulanan PDF", "Periode $monthLabel • Kode $code"))
                                        DocumentExporter.printMarkdownDocumentPdf(
                                            context = context,
                                            title = "Laporan Bulanan Pimpinan - $monthLabel",
                                            docTypeLabel = "Eksekutif Bulanan",
                                            metadataRows = listOf("Periode" to monthLabel, "Kode Verifikasi" to code, "Saldo Kas" to RupiahFormatter.format(balance)),
                                            markdown = md,
                                            profile = profile,
                                            qrVerificationPayload = "SIMSEKOLAH|ARSIP:LAPORAN_BULANAN|KODE:$code|NPSN:${profile.schoolNpsn}",
                                            qrVerificationLabel = "Verifikasi Laporan Bulanan: $code"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gov_monthly_pdf_btn")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(AppStrings.monthlyReportPdf(appLanguage))
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().testTag("gov_accent_theme_card")) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DocTypeBadge(text = "KUSTOMISASI IDENTITAS VISUAL & BAHASA")
                                Text(AppStrings.themeCardTitle(appLanguage), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Warna aksen otomatis dipakai pada tampilan aplikasi, kop PDF resmi, kartu laporan PNG & kartu jadwal PNG.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    SchoolAccentTheme.entries.forEach { preset ->
                                        FilterChip(
                                            selected = accentTheme == preset,
                                            onClick = {
                                                onSelectAccentTheme(preset)
                                                onUpdatePortalSnapshot(portalSnapshot.withAudit(role, "Ubah Tema Warna", preset.label))
                                            },
                                            label = { Text(preset.label) },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("accent_theme_${preset.key}")
                                        )
                                    }
                                }
                                Text("Bahasa Antarmuka (Mode Bilingual / Arab RTL):", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AppLanguage.entries.forEach { lang ->
                                        FilterChip(
                                            selected = appLanguage == lang,
                                            onClick = {
                                                onSelectAppLanguage(lang)
                                                onUpdatePortalSnapshot(portalSnapshot.withAudit(role, "Ubah Bahasa", lang.label))
                                            },
                                            label = { Text(lang.label) },
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("app_lang_${lang.code}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        val health = remember(schoolOps.masterStudents, staffList, gradeEntries, wakaEntries) {
                            DataHealthChecker.analyze(
                                students = schoolOps.masterStudents,
                                staff = staffList,
                                grades = gradeEntries,
                                scheduleEntries = wakaEntries
                            )
                        }
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().testTag("gov_data_health_card")) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    DocTypeBadge(text = if (health.criticalCount == 0) "DATA SEHAT" else "${health.criticalCount} KRITIS")
                                    Text("${health.healthPercent}%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (health.healthPercent >= 80) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                }
                                Text(AppStrings.dataHealthTitle(appLanguage), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                LinearProgressIndicator(progress = { health.healthPercent / 100f }, modifier = Modifier.fillMaxWidth())
                                Text("${health.totalRecordsChecked} entri diperiksa • ${health.criticalCount} kritis • ${health.warningCount} perhatian", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (health.issues.isEmpty()) {
                                    Text("Tidak ditemukan NIS/NISN/NIP ganda atau data penting yang kosong.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                } else {
                                    health.issues.take(5).forEach { issue ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (issue.severity == DataHealthSeverity.CRITICAL) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text("[${issue.category}] ${issue.title}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                                Text(issue.detail, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        DocumentExporter.printMarkdownDocumentPdf(
                                            context = context,
                                            title = "Laporan Kesehatan Data ${profile.schoolName}",
                                            docTypeLabel = "Audit Kualitas Data",
                                            metadataRows = listOf("Skor" to "${health.healthPercent}%", "Kritis" to "${health.criticalCount}", "Perhatian" to "${health.warningCount}"),
                                            markdown = health.toMarkdown(profile.schoolName),
                                            profile = profile
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gov_data_health_pdf_btn")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(AppStrings.exportHealthPdf(appLanguage))
                                }
                            }
                        }
                    }
                    item {
                        PlayStoreReleaseChecklistCard(
                            profile = profile,
                            onExportPdf = { md, doneCnt, totalCnt ->
                                DocumentExporter.printMarkdownDocumentPdf(
                                    context = context,
                                    title = "Checklist Rilis Signed APK & Play Store",
                                    docTypeLabel = "Kesiapan Rilis ($doneCnt/$totalCnt)",
                                    metadataRows = listOf("Sekolah" to profile.schoolName.ifBlank { "SIM Sekolah" }, "Status" to "$doneCnt / $totalCnt selesai"),
                                    markdown = md,
                                    profile = profile
                                )
                            }
                        )
                    }
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().testTag("governance_analytics_card")) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Peta Analitik Pimpinan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                AnalyticsBarChart(
                                    title = "Rata-rata Nilai per Mata Pelajaran",
                                    items = subjectAvgBars,
                                    maxValue = 100f,
                                    suffix = "",
                                    barColor = MaterialTheme.colorScheme.primary,
                                    emptyMessage = "Belum ada data nilai di Buku Nilai KKTP."
                                )
                                AnalyticsBarChart(
                                    title = "Persentase Kehadiran per Kelas",
                                    items = classAttendanceBars,
                                    maxValue = 100f,
                                    suffix = "%",
                                    barColor = MaterialTheme.colorScheme.tertiary,
                                    emptyMessage = "Belum ada rekaman presensi siswa."
                                )
                                val maxCash = maxOf(totalIn, totalOut, kotlin.math.abs(balance), 1L).toFloat()
                                AnalyticsBarChart(
                                    title = "Komposisi Kas BOS / Komite (Juta / Skala)",
                                    items = listOf(
                                        "Masuk" to (totalIn / 1000f),
                                        "Keluar" to (totalOut / 1000f),
                                        "Saldo" to (balance.coerceAtLeast(0L) / 1000f)
                                    ),
                                    maxValue = (maxCash / 1000f).coerceAtLeast(1f),
                                    suffix = "rb",
                                    barColor = MaterialTheme.colorScheme.secondary,
                                    emptyMessage = "Belum ada transaksi keuangan."
                                )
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
                                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text("Jam Masuk Sekolah & Mode Kiosk Gerbang", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            OutlinedTextField(
                                                value = schoolStartDraft,
                                                onValueChange = { schoolStartDraft = it },
                                                label = { Text("Jam Masuk (JJ:MM)") },
                                                placeholder = { Text("07:00") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button(
                                                onClick = {
                                                    val clean = schoolStartDraft.trim().replace(".", ":")
                                                    val ok = Regex("""^\d{1,2}:\d{2}$""").matches(clean)
                                                    if (!ok) {
                                                        Toast.makeText(context, "Format jam harus JJ:MM, contoh 07:00", Toast.LENGTH_SHORT).show()
                                                        return@Button
                                                    }
                                                    val next = portalSnapshot
                                                        .copy(schoolStartTimeHm = clean)
                                                        .withAudit(role, "Jam Masuk", "Jam masuk sekolah diatur ke $clean.")
                                                    onUpdatePortalSnapshot(next)
                                                    Toast.makeText(context, "Jam masuk disimpan: $clean", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("governance_save_school_time_btn")
                                            ) { Text("Simpan") }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Kunci keluar Mode Kiosk dengan PIN Admin/Guru", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            Switch(
                                                checked = portalSnapshot.kioskPinEnabled,
                                                onCheckedChange = { en ->
                                                    onUpdatePortalSnapshot(portalSnapshot.copy(kioskPinEnabled = en))
                                                }
                                            )
                                        }
                                    }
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
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                        Text("Papan Pengumuman (${portalSnapshot.announcements.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                    Button(onClick = { showAnnouncementDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("governance_add_announcement_btn")) {
                                        Icon(Icons.Filled.Add, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Baru")
                                    }
                                }
                                if (portalSnapshot.announcements.isEmpty()) {
                                    Text("Belum ada pengumuman. Pengumuman tampil di Beranda dan Portal Orang Tua.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    portalSnapshot.announcements.forEach { ann ->
                                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text("${if (ann.pinned) "📌 " else ""}${ann.title}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                                    Text(ann.body, style = MaterialTheme.typography.bodySmall)
                                                    Text("${ann.dateIso} • ${ann.audience}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                IconButton(onClick = {
                                                    val next = portalSnapshot
                                                        .copy(announcements = portalSnapshot.announcements.filterNot { it.id == ann.id })
                                                        .withAudit(role, "Hapus Pengumuman", ann.title)
                                                    onUpdatePortalSnapshot(next)
                                                }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus pengumuman")
                                                }
                                            }
                                        }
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
                                OutlinedButton(
                                    onClick = onExportYearEndZip,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gov_export_year_end_zip_btn")
                                ) {
                                    Icon(Icons.Filled.FolderZip, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ekspor Paket Arsip Akhir Tahun 1-Klik (.ZIP)")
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

@Composable
private fun AnalyticsBarChart(
    title: String,
    items: List<Pair<String, Float>>,
    maxValue: Float,
    suffix: String,
    barColor: Color,
    emptyMessage: String
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        if (items.isEmpty()) {
            Text(emptyMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            items.forEach { (label, rawVal) ->
                val ratio = (rawVal / maxValue.coerceAtLeast(1f)).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(76.dp), maxLines = 1)
                    Canvas(modifier = Modifier.weight(1f).height(14.dp)) {
                        drawRoundRect(
                            color = trackColor,
                            cornerRadius = CornerRadius(7f, 7f),
                            size = Size(size.width, size.height)
                        )
                        if (ratio > 0f) {
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset.Zero,
                                size = Size(size.width * ratio, size.height),
                                cornerRadius = CornerRadius(7f, 7f)
                            )
                        }
                    }
                    Text(
                        "${rawVal.toInt()}$suffix",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.width(52.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayStoreReleaseChecklistCard(
    profile: TeacherProfile,
    onExportPdf: (markdown: String, doneCount: Int, totalCount: Int) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("sim_release_checklist_prefs", Context.MODE_PRIVATE) }
    val items = remember {
        listOf(
            "signing" to "Upload Keystore (.jks) & signingConfigs rilis diamankan (backup offline)",
            "identity" to "Nama aplikasi (≤30 karakter), NPSN & ikon adaptif kustom sesuai identitas sekolah",
            "permissions" to "Izin Android minimal (Photo Picker tanpa READ_MEDIA_IMAGES/VIDEO)",
            "privacy" to "Kebijakan Privasi & Pemberitahuan UU PDP (verifikasi wajah lokal) tersedia",
            "backup" to "Backup terenkripsi AES-256 & kode pemulihan darurat Admin sudah disimpan",
            "tests" to "Unit test mesin jadwal lulus & pengujian di perangkat fisik selesai",
            "github" to "Halaman web GitHub Pages (index.html, version.json, cek.html) sudah disinkronkan"
        )
    }
    var checkedKeys by remember {
        mutableStateOf(
            items.map { it.first }.filter { prefs.getBoolean("chk_$it", false) }.toSet()
        )
    }
    val doneCnt = checkedKeys.size
    val totalCnt = items.size
    val pct = if (totalCnt == 0) 0 else (doneCnt * 100) / totalCnt

    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().testTag("gov_release_checklist_card")) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                DocTypeBadge(text = "KESIAPAN RILIS APK / PLAY STORE")
                Text("$pct% ($doneCnt/$totalCnt)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(progress = { doneCnt.toFloat() / totalCnt.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
            items.forEach { (key, label) ->
                val isChecked = key in checkedKeys
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            prefs.edit().putBoolean("chk_$key", checked).apply()
                            checkedKeys = if (checked) checkedKeys + key else checkedKeys - key
                        },
                        modifier = Modifier.testTag("release_chk_$key")
                    )
                    Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                }
            }
            OutlinedButton(
                onClick = {
                    val md = buildString {
                        appendLine("# CHECKLIST RILIS SIGNED APK & GOOGLE PLAY STORE")
                        appendLine("**Aplikasi:** ${profile.brandedAppName()} • **Kesiapan:** $doneCnt/$totalCnt ($pct%)")
                        appendLine()
                        items.forEach { (key, label) ->
                            val mark = if (key in checkedKeys) "[x]" else "[ ]"
                            appendLine("- $mark $label")
                        }
                        appendLine()
                        appendLine("_Disarankan membangun file **AAB (Android App Bundle)** untuk publikasi Google Play Console._")
                    }
                    onExportPdf(md, doneCnt, totalCnt)
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gov_release_checklist_pdf_btn")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Cetak Checklist Rilis (PDF)")
            }
        }
    }
}

