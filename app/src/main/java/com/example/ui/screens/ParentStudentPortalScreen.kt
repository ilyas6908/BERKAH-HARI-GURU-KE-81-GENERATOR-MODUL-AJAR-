package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.data.model.AnecdotalNoteItem
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceStatus
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.LeaveRequestItem
import com.example.data.model.LeaveRequestStatus
import com.example.data.model.SchoolAnnouncementItem
import com.example.data.model.StudentHabitEntry
import com.example.data.model.StudentMasterRecord
import com.example.data.model.TeacherProfile
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExamFollowUpWhatsApp
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun ParentStudentPortalScreen(
    student: StudentMasterRecord,
    gradeEntries: List<GradebookEntry>,
    kktpThreshold: Double,
    attendanceEntries: List<AttendanceEntryItem>,
    habitEntries: List<StudentHabitEntry>,
    anecdotes: List<AnecdotalNoteItem>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    leaveRequests: List<LeaveRequestItem> = emptyList(),
    announcements: List<SchoolAnnouncementItem> = emptyList(),
    onSubmitLeaveRequest: (LeaveRequestItem) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    val myGrades = remember(gradeEntries, student) {
        gradeEntries.filter {
            (student.nisn.isNotBlank() && it.nisn == student.nisn) ||
                it.studentName.equals(student.name, ignoreCase = true)
        }
    }
    val myAttendance = remember(attendanceEntries, student) {
        attendanceEntries.filter {
            (student.nis.isNotBlank() && it.nis == student.nis) ||
                (student.nisn.isNotBlank() && it.nisn == student.nisn) ||
                it.studentName.equals(student.name, ignoreCase = true)
        }
    }
    val myHabits = remember(habitEntries, student) {
        habitEntries.filter {
            (student.nisn.isNotBlank() && it.nisn == student.nisn) ||
                it.studentName.equals(student.name, ignoreCase = true)
        }
    }
    val myAnecdotes = remember(anecdotes, student) {
        anecdotes.filter { it.studentName.equals(student.name, ignoreCase = true) }
    }
    val myLeaves = remember(leaveRequests, student) {
        leaveRequests.filter {
            (student.nis.isNotBlank() && it.nis == student.nis) ||
                (student.nisn.isNotBlank() && it.nisn == student.nisn) ||
                it.studentName.equals(student.name, ignoreCase = true)
        }.sortedByDescending { it.submittedAtMillis }
    }
    val relevantAnnouncements = remember(announcements) {
        announcements.filter {
            it.audience.contains("Semua", ignoreCase = true) ||
                it.audience.contains("Siswa", ignoreCase = true) ||
                it.audience.contains("Ortu", ignoreCase = true) ||
                it.audience.contains("Orang Tua", ignoreCase = true)
        }.sortedWith(compareByDescending<SchoolAnnouncementItem> { it.pinned }.thenByDescending { it.dateIso })
    }

    val hadir = myAttendance.count { it.status == AttendanceStatus.HADIR }
    val terlambat = myAttendance.count { it.status == AttendanceStatus.HADIR && it.lateMinutes > 0 }
    val sakit = myAttendance.count { it.status == AttendanceStatus.SAKIT }
    val izin = myAttendance.count { it.status == AttendanceStatus.IZIN }
    val alpa = myAttendance.count { it.status == AttendanceStatus.ALPA }
    val attPct = if (myAttendance.isEmpty()) 100 else (hadir * 100) / myAttendance.size
    val avgHabitPct = if (myHabits.isEmpty()) 0 else myHabits.map { it.completionPercent() }.average().toInt()
    val avgGrade = if (myGrades.isEmpty()) 0.0 else myGrades.map { it.finalScore() }.average()

    if (showLeaveDialog) {
        var leaveType by remember { mutableStateOf(AttendanceStatus.IZIN) }
        var dateIso by remember { mutableStateOf(CalendarDateUtils.todayIso()) }
        var reason by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf(student.parentPhone) }
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Ajukan Izin / Sakit Online") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Pengajuan dikirim ke daftar konfirmasi Guru / Wali Kelas (${student.className}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = leaveType == AttendanceStatus.IZIN,
                            onClick = { leaveType = AttendanceStatus.IZIN },
                            label = { Text("Izin") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = leaveType == AttendanceStatus.SAKIT,
                            onClick = { leaveType = AttendanceStatus.SAKIT },
                            label = { Text("Sakit") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text("Tanggal (TTTT-BB-HH)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Alasan / Keterangan") },
                        placeholder = { Text("Contoh: Demam & istirahat di rumah") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("No. WA Orang Tua (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val req = LeaveRequestItem(
                            id = "lv_${System.currentTimeMillis()}",
                            studentName = student.name,
                            nis = student.nis,
                            nisn = student.nisn,
                            className = student.className,
                            dateIso = dateIso.trim().ifBlank { CalendarDateUtils.todayIso() },
                            type = leaveType,
                            reason = reason.trim().ifBlank { "Diajukan melalui Portal Orang Tua" },
                            status = LeaveRequestStatus.PENDING,
                            parentPhone = phone.trim(),
                            submittedAtMillis = System.currentTimeMillis()
                        )
                        onSubmitLeaveRequest(req)
                        showLeaveDialog = false
                        Toast.makeText(context, "Pengajuan ${leaveType.label} berhasil dikirim!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("parent_submit_leave_confirm_btn")
                ) { Text("Kirim Pengajuan") }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("Batal") }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize().testTag("parent_student_portal_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PoweredByHeaderBanner(
                    subtitle = "Portal Siswa & Orang Tua (Read-Only) • ${profile.brandedAppName()}",
                    customLogo = schoolLogo
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("parent_portal_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Keluar Portal")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(student.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "NIS: ${student.nis.ifBlank { "-" }} • NISN: ${student.nisn.ifBlank { "-" }} • ${student.className}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (relevantAnnouncements.isNotEmpty()) {
                item {
                    val topAnn = relevantAnnouncements.first()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Filled.Campaign, contentDescription = "Pengumuman", tint = MaterialTheme.colorScheme.tertiary)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${if (topAnn.pinned) "📌 " else ""}${topAnn.title}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(topAnn.body, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${topAnn.dateIso} • ${topAnn.authorRole}${if (relevantAnnouncements.size > 1) " • +${relevantAnnouncements.size - 1} lainnya" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        DocTypeBadge(text = "LAPORAN & KONTROL ORANG TUA")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ParentKpi("Rata Nilai", GradebookReportBuilder.formatNum(avgGrade), Modifier.weight(1f))
                            ParentKpi("Kehadiran", "$attPct%", Modifier.weight(1f))
                            ParentKpi("7 Kebiasaan", "$avgHabitPct%", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val md = buildString {
                                        appendLine("# LAPORAN PERKEMBANGAN PESERTA DIDIK")
                                        appendLine("- **Nama**: ${student.name} (${student.className})")
                                        appendLine("- **NIS / NISN**: ${student.nis.ifBlank { "-" }} / ${student.nisn.ifBlank { "-" }}")
                                        appendLine("- **Rata-rata Nilai**: ${GradebookReportBuilder.formatNum(avgGrade)} (KKTP ${GradebookReportBuilder.formatNum(kktpThreshold)})")
                                        appendLine("- **Kehadiran**: Hadir $hadir (Terlambat $terlambat), Sakit $sakit, Izin $izin, Alpa $alpa ($attPct%)")
                                        appendLine("- **Rata-rata 7 Kebiasaan**: $avgHabitPct%")
                                        appendLine()
                                        appendLine("## Rincian Nilai")
                                        myGrades.forEach { g ->
                                            appendLine("- **${g.subject}**: Akhir ${GradebookReportBuilder.formatNum(g.finalScore())} (STS ${GradebookReportBuilder.formatNum(g.stsScore)}, SAS ${GradebookReportBuilder.formatNum(g.sasScore)})")
                                        }
                                        if (myAnecdotes.isNotEmpty()) {
                                            appendLine()
                                            appendLine("## Catatan Perkembangan / Anekdot")
                                            myAnecdotes.forEach { a -> appendLine("- ${a.dateIso} (${a.category.label}): ${a.description}") }
                                        }
                                    }
                                    val qrId = student.nis.ifBlank { student.nisn.ifBlank { student.id } }
                                    val qrPayload = "SIMSEKOLAH|LAPORAN|NIS:$qrId|RATA:${GradebookReportBuilder.formatNum(avgGrade)}|HADIR:$attPct%"
                                    DocumentExporter.printMarkdownDocumentPdf(
                                        context = context,
                                        title = "Laporan Ortu ${student.name}",
                                        docTypeLabel = "Laporan Orang Tua",
                                        metadataRows = listOf(
                                            "Sekolah" to profile.schoolName,
                                            "Siswa" to student.name,
                                            "Kelas" to student.className
                                        ),
                                        markdown = md,
                                        profile = profile,
                                        qrVerificationPayload = qrPayload,
                                        qrVerificationLabel = "Verifikasi Laporan: $qrId • ${student.name}"
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("PDF Laporan", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showLeaveDialog = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("parent_open_leave_dialog_btn")
                            ) {
                                Icon(Icons.Filled.EventBusy, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Izin / Sakit", maxLines = 1)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val msg = buildString {
                                        appendLine("Halo Bapak/Ibu Guru/Wali Kelas (${profile.schoolName}),")
                                        appendLine("Saya orang tua dari *${student.name}* (${student.className}, NIS ${student.nis.ifBlank { student.nisn }}).")
                                        appendLine("Ingin berkonsultasi mengenai laporan perkembangan belajar ananda (Rata nilai: ${GradebookReportBuilder.formatNum(avgGrade)}, Kehadiran: $attPct%). Terima kasih.")
                                    }
                                    ExamFollowUpWhatsApp.sendOrShare(context, msg, "")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Tanya Guru", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val json = JSONObject().apply {
                                        put("format", "sim_sekolah_siswa_v1")
                                        put("schoolName", profile.schoolName)
                                        put("npsn", profile.schoolNpsn)
                                        put("studentName", student.name)
                                        put("nis", student.nis)
                                        put("nisn", student.nisn)
                                        put("className", student.className)
                                        put("avgGrade", avgGrade)
                                        put("kktp", kktpThreshold)
                                        put("attendancePercent", attPct)
                                        put("hadir", hadir)
                                        put("terlambat", terlambat)
                                        put("izin", izin)
                                        put("sakit", sakit)
                                        put("alpa", alpa)
                                        put("habitPercent", avgHabitPct)
                                        put("exportedAt", CalendarDateUtils.todayIso())
                                        put("grades", JSONArray().apply {
                                            myGrades.forEach { g ->
                                                put(JSONObject().apply {
                                                    put("subject", g.subject)
                                                    put("score", g.finalScore())
                                                })
                                            }
                                        })
                                        put("announcements", JSONArray().apply {
                                            relevantAnnouncements.take(5).forEach { a ->
                                                put(JSONObject().apply {
                                                    put("title", a.title)
                                                    put("body", a.body)
                                                    put("date", a.dateIso)
                                                })
                                            }
                                        })
                                    }.toString(2)
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Kartu Ringkasan Siswa - ${student.name}")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Bagikan Kartu Ringkasan Web"))
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("parent_share_web_json_btn")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Kirim Web", maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Nilai (${myGrades.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Presensi & Izin") })
                }
            }

            if (selectedTab == 0) {
                if (myGrades.isEmpty()) {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Belum ada nilai yang diinputkan guru untuk ${student.name}.", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    items(myGrades, key = { it.id }) { g ->
                        val finalScore = g.finalScore()
                        val passed = finalScore >= kktpThreshold
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (passed) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(g.subject.ifBlank { "Mata Pelajaran" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    DocTypeBadge(text = if (passed) "TUNTAS" else "PERLU REMEDIAL")
                                }
                                Text(
                                    "Nilai Akhir: ${GradebookReportBuilder.formatNum(finalScore)} • Formatif: ${GradebookReportBuilder.formatNum(g.formativeScore)} • STS: ${GradebookReportBuilder.formatNum(g.stsScore)} • SAS: ${GradebookReportBuilder.formatNum(g.sasScore)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "TP1: ${GradebookReportBuilder.formatNum(g.tp1Score)} • TP2: ${GradebookReportBuilder.formatNum(g.tp2Score)} • Tugas: ${GradebookReportBuilder.formatNum(g.tugasScore)} • Praktik: ${GradebookReportBuilder.formatNum(g.praktikScore)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Rekap Kehadiran", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("Hadir: $hadir (Terlambat: $terlambat) • Sakit: $sakit • Izin: $izin • Alpa: $alpa", style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(progress = { (attPct / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                            Text("7 Kebiasaan Anak Indonesia Hebat: $avgHabitPct% (${myHabits.size} catatan jurnal)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (myLeaves.isNotEmpty()) {
                    item {
                        Text("Riwayat Pengajuan Izin / Sakit (${myLeaves.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    items(myLeaves, key = { it.id }) { lv ->
                        val statusColor = when (lv.status) {
                            LeaveRequestStatus.APPROVED -> MaterialTheme.colorScheme.primary
                            LeaveRequestStatus.REJECTED -> MaterialTheme.colorScheme.error
                            LeaveRequestStatus.PENDING -> MaterialTheme.colorScheme.tertiary
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${lv.type.label} • ${lv.dateIso}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    DocTypeBadge(text = lv.status.label.uppercase())
                                }
                                Text(lv.reason, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                if (myAnecdotes.isNotEmpty()) {
                    item {
                        Text("Catatan Guru / Anekdot", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    items(myAnecdotes, key = { it.id }) { a ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${a.dateIso} • ${a.category.label}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                Text(a.description, style = MaterialTheme.typography.bodySmall)
                                if (a.followUp.isNotBlank()) {
                                    Text("Tindak lanjut: ${a.followUp}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("parent_uupdp_notice")
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DocTypeBadge(text = "PERLINDUNGAN DATA (UU PDP)")
                        Text(
                            "Persetujuan Privasi Data Siswa",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "Verifikasi wajah (bila diaktifkan) diproses 100% lokal di perangkat tanpa mengunggah foto wajah mentah ke cloud. Data nilai & kehadiran hanya diakses memakai NIS/NISN dan tanggal lahir yang terverifikasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { PoweredByFooter() }
        }
    }
}

@Composable
private fun ParentKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
