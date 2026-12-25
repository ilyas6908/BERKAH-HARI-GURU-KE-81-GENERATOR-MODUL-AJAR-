package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.DispositionStatus
import com.example.data.model.GradebookEntry
import com.example.data.model.MailDispositionEntry
import com.example.data.model.ProSuiteHelpers
import com.example.data.model.ProSuiteSnapshot
import com.example.data.model.StudentPointEntry
import com.example.data.model.StudentPointType
import com.example.data.model.SubstituteTeacherRecord
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingScheduleSlot
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExamFollowUpWhatsApp
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner

@Composable
fun ProSuiteScreen(
    snapshot: ProSuiteSnapshot,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    docsCount: Int,
    gradeEntries: List<GradebookEntry>,
    attendanceEntries: List<AttendanceEntryItem>,
    scheduleSlots: List<TeachingScheduleSlot>,
    staffCount: Int,
    studentCount: Int,
    financeCount: Int,
    archiveCount: Int,
    announcementCount: Int,
    latestAnnouncement: String,
    initialTab: Int = 0,
    buildFullBackupJson: () -> String,
    onUpdateSnapshot: (ProSuiteSnapshot) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var showBkDialog by remember { mutableStateOf(false) }
    var editingBk by remember { mutableStateOf<StudentPointEntry?>(null) }
    var showDispDialog by remember { mutableStateOf(false) }
    var editingDisp by remember { mutableStateOf<MailDispositionEntry?>(null) }
    var showSubDialog by remember { mutableStateOf(false) }
    var editingSub by remember { mutableStateOf<SubstituteTeacherRecord?>(null) }

    val bkSummaries = remember(snapshot.bkPoints) { ProSuiteHelpers.summarizeBkByStudent(snapshot.bkPoints) }
    val accreditation = remember(
        docsCount, gradeEntries.size, attendanceEntries.size, staffCount,
        studentCount, financeCount, archiveCount, snapshot.dispositions.size, announcementCount, snapshot.bkPoints.size
    ) {
        ProSuiteHelpers.buildAccreditationStandards(
            docsCount = docsCount,
            gradeCount = gradeEntries.size,
            attendanceCount = attendanceEntries.size,
            staffCount = staffCount,
            studentCount = studentCount,
            financeCount = financeCount,
            archiveCount = archiveCount,
            dispositionCount = snapshot.dispositions.size,
            announcementCount = announcementCount,
            bkCount = snapshot.bkPoints.size
        )
    }

    if (showBkDialog || editingBk != null) {
        val target = editingBk
        var studentName by remember(target) { mutableStateOf(target?.studentName ?: "") }
        var nis by remember(target) { mutableStateOf(target?.nis ?: "") }
        var className by remember(target) { mutableStateOf(target?.className ?: "VII-A") }
        var type by remember(target) { mutableStateOf(target?.type ?: StudentPointType.PRESTASI) }
        var category by remember(target) { mutableStateOf(target?.category ?: "Akademik") }
        var pointsStr by remember(target) { mutableStateOf(target?.points?.toString() ?: "15") }
        var desc by remember(target) { mutableStateOf(target?.description ?: "") }
        AlertDialog(
            onDismissRequest = { showBkDialog = false; editingBk = null },
            title = { Text(if (target == null) "Catat E-Poin BK / Prestasi" else "Edit Catatan E-Poin BK") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == StudentPointType.PRESTASI,
                            onClick = { type = StudentPointType.PRESTASI },
                            label = { Text("Prestasi (+)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = type == StudentPointType.PELANGGARAN,
                            onClick = { type = StudentPointType.PELANGGARAN },
                            label = { Text("Pelanggaran (-)") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    OutlinedTextField(studentName, { studentName = it }, label = { Text("Nama Siswa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(nis, { nis = it }, label = { Text("NIS") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(className, { className = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(category, { category = it }, label = { Text("Kategori") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(pointsStr, { pointsStr = it.filter(Char::isDigit) }, label = { Text("Poin") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    OutlinedTextField(desc, { desc = it }, label = { Text("Uraian / Kronologi") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (studentName.isBlank()) {
                        Toast.makeText(context, "Nama siswa wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val entry = StudentPointEntry(
                        id = target?.id ?: "bk_${System.currentTimeMillis()}",
                        studentName = studentName.trim(),
                        nis = nis.trim(),
                        className = className.trim(),
                        dateIso = target?.dateIso ?: CalendarDateUtils.todayIso(),
                        type = type,
                        category = category.trim().ifBlank { "Umum" },
                        points = (pointsStr.toIntOrNull() ?: 10).coerceIn(1, 100),
                        description = desc.trim()
                    )
                    val updated = if (target == null) listOf(entry) + snapshot.bkPoints
                    else snapshot.bkPoints.map { if (it.id == target.id) entry else it }
                    onUpdateSnapshot(snapshot.copy(bkPoints = updated))
                    showBkDialog = false
                    editingBk = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showBkDialog = false; editingBk = null }) { Text("Batal") } }
        )
    }

    if (showDispDialog || editingDisp != null) {
        val target = editingDisp
        var mailNo by remember(target) { mutableStateOf(target?.mailNumber ?: "") }
        var sender by remember(target) { mutableStateOf(target?.sender ?: "") }
        var subject by remember(target) { mutableStateOf(target?.subject ?: "") }
        var targetRole by remember(target) { mutableStateOf(target?.targetRole ?: "Waka Kurikulum") }
        var instr by remember(target) { mutableStateOf(target?.instruction ?: "") }
        AlertDialog(
            onDismissRequest = { showDispDialog = false; editingDisp = null },
            title = { Text(if (target == null) "Input Surat Masuk & Disposisi" else "Edit Disposisi Surat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(mailNo, { mailNo = it }, label = { Text("Nomor Surat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sender, { sender = it }, label = { Text("Pengirim / Instansi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subject, { subject = it }, label = { Text("Perihal Surat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(targetRole, { targetRole = it }, label = { Text("Tujuan Disposisi (Waka/Guru/TU)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(instr, { instr = it }, label = { Text("Instruksi Pimpinan") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.isBlank()) {
                        Toast.makeText(context, "Perihal surat wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val entry = MailDispositionEntry(
                        id = target?.id ?: "dsp_${System.currentTimeMillis()}",
                        mailNumber = mailNo.trim().ifBlank { "-" },
                        sender = sender.trim().ifBlank { "Eksternal" },
                        subject = subject.trim(),
                        targetRole = targetRole.trim().ifBlank { "Tata Usaha" },
                        instruction = instr.trim(),
                        status = target?.status ?: DispositionStatus.BARU
                    )
                    val updated = if (target == null) listOf(entry) + snapshot.dispositions
                    else snapshot.dispositions.map { if (it.id == target.id) entry else it }
                    onUpdateSnapshot(snapshot.copy(dispositions = updated))
                    showDispDialog = false
                    editingDisp = null
                }) { Text("Simpan Disposisi") }
            },
            dismissButton = { TextButton(onClick = { showDispDialog = false; editingDisp = null }) { Text("Batal") } }
        )
    }

    if (showSubDialog || editingSub != null) {
        val target = editingSub
        var absent by remember(target) { mutableStateOf(target?.absentTeacher ?: "") }
        var reason by remember(target) { mutableStateOf(target?.reason ?: "Izin / Sakit") }
        var period by remember(target) { mutableStateOf(target?.periodLabel ?: "Jam 1–2") }
        var subj by remember(target) { mutableStateOf(target?.subject ?: "") }
        var cls by remember(target) { mutableStateOf(target?.className ?: "VII-A") }
        var subTeacher by remember(target) { mutableStateOf(target?.substituteTeacher ?: "") }
        var jpStr by remember(target) { mutableStateOf(target?.jpCount?.toString() ?: "2") }
        AlertDialog(
            onDismissRequest = { showSubDialog = false; editingSub = null },
            title = { Text(if (target == null) "Tugaskan Guru Pengganti" else "Edit Guru Pengganti") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(absent, { absent = it }, label = { Text("Guru Berhalangan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(reason, { reason = it }, label = { Text("Alasan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(period, { period = it }, label = { Text("Jam Ke-") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(jpStr, { jpStr = it.filter(Char::isDigit) }, label = { Text("JTM") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(subj, { subj = it }, label = { Text("Mapel") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(cls, { cls = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(subTeacher, { subTeacher = it }, label = { Text("Guru Pengganti / Piket") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (absent.isBlank() || subTeacher.isBlank()) {
                        Toast.makeText(context, "Isi nama guru berhalangan dan pengganti.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val rec = SubstituteTeacherRecord(
                        id = target?.id ?: "sub_${System.currentTimeMillis()}",
                        dateIso = target?.dateIso ?: CalendarDateUtils.todayIso(),
                        absentTeacher = absent.trim(),
                        reason = reason.trim(),
                        dayLabel = target?.dayLabel ?: "Senin",
                        periodLabel = period.trim(),
                        subject = subj.trim().ifBlank { "Pelajaran" },
                        className = cls.trim(),
                        substituteTeacher = subTeacher.trim(),
                        jpCount = (jpStr.toIntOrNull() ?: 2).coerceIn(1, 10),
                        notifiedWa = target?.notifiedWa ?: false
                    )
                    val updated = if (target == null) listOf(rec) + snapshot.substitutes
                    else snapshot.substitutes.map { if (it.id == target.id) rec else it }
                    onUpdateSnapshot(snapshot.copy(substitutes = updated))
                    showSubDialog = false
                    editingSub = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showSubDialog = false; editingSub = null }) { Text("Batal") } }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize().testTag("pro_suite_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PoweredByHeaderBanner(
                    subtitle = "Suite Profesional Lembaga • ${profile.brandedAppName()}",
                    customLogo = schoolLogo
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pro_suite_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Suite Profesional v2.3", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text("BK • E-Disposisi • Pengganti/JTM • Akreditasi 8 SNP • Backup AES-256", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                    listOf("E-Poin BK", "E-Disposisi", "Pengganti & JTM", "Akreditasi 8 SNP", "Backup & PNG").forEachIndexed { idx, label ->
                        Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label, maxLines = 1) })
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Button(onClick = { showBkDialog = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("bk_add_point_btn")) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Catat Poin Prestasi / Pelanggaran")
                        }
                    }
                    if (bkSummaries.isNotEmpty()) {
                        item {
                            Text("Rekap Ambang Peringatan Siswa", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        items(bkSummaries, key = { "${it.studentName}|${it.className}" }) { sm ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (sm.demeritPoints >= 50) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${sm.studentName} (${sm.className})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        DocTypeBadge(text = sm.warningLevel.uppercase())
                                    }
                                    Text("Prestasi: +${sm.meritPoints} • Pelanggaran: -${sm.demeritPoints} • Skor Bersih: ${sm.netScore}", style = MaterialTheme.typography.bodySmall)
                                    if (sm.demeritPoints >= 25) {
                                        OutlinedButton(
                                            onClick = {
                                                val inc = snapshot.bkPoints.filter {
                                                    it.studentName.equals(sm.studentName, true) && it.type == StudentPointType.PELANGGARAN
                                                }
                                                val md = ProSuiteHelpers.buildParentSummonsMarkdown(
                                                    summary = sm,
                                                    incidents = inc,
                                                    schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
                                                    meetingDateLabel = "Menyusul sesuai konfirmasi Orang Tua (${CalendarDateUtils.todayIso()})"
                                                )
                                                DocumentExporter.printMarkdownDocumentPdf(
                                                    context = context,
                                                    title = "Surat Panggilan Ortu ${sm.studentName}",
                                                    docTypeLabel = "Layanan BK (${sm.warningLevel})",
                                                    metadataRows = listOf("Siswa" to sm.studentName, "Kelas" to sm.className),
                                                    markdown = md,
                                                    profile = profile,
                                                    qrVerificationPayload = "SIMSEKOLAH|BK:${sm.nis.ifBlank { sm.studentName }}|STATUS:${sm.warningLevel}",
                                                    qrVerificationLabel = "Verifikasi Surat BK: ${sm.studentName}"
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Cetak Surat Panggilan Ortu PDF")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(snapshot.bkPoints, key = { it.id }) { e ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${e.studentName} • ${if (e.type.isPositive) "+${e.points}" else "-${e.points}"} (${e.category})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    Text("${e.dateIso} • ${e.description.ifBlank { e.type.label }}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { editingBk = e }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit catatan BK")
                                }
                                IconButton(onClick = { onUpdateSnapshot(snapshot.copy(bkPoints = snapshot.bkPoints.filterNot { it.id == e.id })) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus catatan")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        val nextNo = ProSuiteHelpers.generateOutgoingMailNumber(
                            prefix = snapshot.outgoingMailPrefix,
                            sequence = snapshot.outgoingMailSeq,
                            schoolCode = profile.schoolNpsn.ifBlank { "SIM" }
                        )
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Generator Nomor Surat Keluar Otomatis", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(nextNo, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.primary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            DocumentExporter.copyToClipboard(context, "Nomor Surat", nextNo)
                                            onUpdateSnapshot(snapshot.copy(outgoingMailSeq = snapshot.outgoingMailSeq + 1))
                                            Toast.makeText(context, "Disalin & nomor urut naik!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Ambil & Salin")
                                    }
                                    OutlinedButton(onClick = { showDispDialog = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Icon(Icons.Filled.Add, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Surat Masuk")
                                    }
                                }
                            }
                        }
                    }
                    items(snapshot.dispositions, key = { it.id }) { d ->
                        Surface(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(d.subject, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                    DocTypeBadge(text = d.status.label.uppercase())
                                }
                                Text("No: ${d.mailNumber} • Dari: ${d.sender} • Tujuan: ${d.targetRole}", style = MaterialTheme.typography.labelSmall)
                                if (d.instruction.isNotBlank()) Text("Instruksi: ${d.instruction}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (d.status != DispositionStatus.SELESAI) {
                                        Button(
                                            onClick = {
                                                val upd = snapshot.dispositions.map {
                                                    if (it.id == d.id) it.copy(status = it.status.next(), updatedAtMillis = System.currentTimeMillis()) else it
                                                }
                                                onUpdateSnapshot(snapshot.copy(dispositions = upd))
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("→ ${d.status.next().label}") }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val msg = "Disposisi Surat (${profile.schoolName})\nNo: ${d.mailNumber}\nPerihal: ${d.subject}\nTujuan: ${d.targetRole}\nStatus: ${d.status.label}\nInstruksi: ${d.instruction}"
                                            ExamFollowUpWhatsApp.sendOrShare(context, msg, "")
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("WA")
                                    }
                                    IconButton(onClick = { editingDisp = d }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit disposisi")
                                    }
                                    IconButton(onClick = { onUpdateSnapshot(snapshot.copy(dispositions = snapshot.dispositions.filterNot { it.id == d.id })) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus disposisi")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        val totalScheduledJp = scheduleSlots.size * 2
                        val totalSubJp = snapshot.substitutes.sumOf { it.jpCount }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Rekap JTM & Anti-Jam Kosong", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Estimasi JTM terjadwal Anda: $totalScheduledJp JP/minggu • Total jam pengganti tercatat: $totalSubJp JP", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { showSubDialog = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tugaskan Guru Pengganti")
                                }
                            }
                        }
                    }
                    items(snapshot.substitutes, key = { it.id }) { sub ->
                        Surface(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${sub.dateIso} • ${sub.periodLabel} (${sub.jpCount} JP) — ${sub.className}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("Berhalangan: ${sub.absentTeacher} (${sub.reason}) → Pengganti: ${sub.substituteTeacher}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val msg = "Mohon bantuan menjadi guru pengganti (${profile.schoolName})\nTanggal: ${sub.dateIso} (${sub.periodLabel})\nKelas/Mapel: ${sub.className} — ${sub.subject}\nMenggantikan: ${sub.absentTeacher} (${sub.reason})\nTerima kasih."
                                            ExamFollowUpWhatsApp.sendOrShare(context, msg, "")
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Kirim Tugas WA")
                                    }
                                    IconButton(onClick = { editingSub = sub }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit pengganti")
                                    }
                                    IconButton(onClick = { onUpdateSnapshot(snapshot.copy(substitutes = snapshot.substitutes.filterNot { it.id == sub.id })) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus pengganti")
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> accreditationTabItems(
                    standards = accreditation,
                    profile = profile,
                    onExportPdf = {
                        val md = buildString {
                            appendLine("# DAFTAR BUKTI KESIAPAN AKREDITASI (8 SNP)")
                            appendLine("**Satuan Pendidikan:** ${profile.schoolName}")
                            appendLine()
                            appendLine("| Kode | Standar Nasional | Indikator | Siap | Target | % |")
                            appendLine("| --- | --- | --- | --- | --- | --- |")
                            accreditation.forEach { s ->
                                appendLine("| ${s.code} | ${s.name} | ${s.evidenceSummary} | ${s.readyCount} | ${s.targetCount} | ${s.readinessPercent}% |")
                            }
                        }
                        DocumentExporter.printMarkdownDocumentPdf(
                            context = context,
                            title = "Daftar Bukti Akreditasi 8 SNP",
                            docTypeLabel = "Akreditasi Lembaga",
                            metadataRows = listOf("Sekolah" to profile.schoolName, "NPSN" to profile.schoolNpsn),
                            markdown = md,
                            profile = profile,
                            qrVerificationPayload = "SIMSEKOLAH|ARSIP:AKREDITASI|TA:${profile.academicYear}|NPSN:${profile.schoolNpsn}",
                            qrVerificationLabel = "Verifikasi Akreditasi: ${profile.schoolName}"
                        )
                    }
                )

                else -> item {
                    EncryptedBackupReminderPanel(
                        snapshot = snapshot,
                        profile = profile,
                        schoolLogo = schoolLogo,
                        gradeEntries = gradeEntries,
                        attendanceEntries = attendanceEntries,
                        staffCount = staffCount,
                        studentCount = studentCount,
                        docsCount = docsCount,
                        latestAnnouncement = latestAnnouncement,
                        buildFullBackupJson = buildFullBackupJson,
                        onUpdateSnapshot = onUpdateSnapshot
                    )
                }
            }

            item { PoweredByFooter() }
        }
    }
}
