package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AnecdotalNoteItem
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceStatus
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.StudentHabitEntry
import com.example.data.model.StudentMasterRecord
import com.example.data.model.TeacherProfile
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.ExamFollowUpWhatsApp
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner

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
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val myGrades = remember(gradeEntries, student) {
        gradeEntries.filter {
            (student.nisn.isNotBlank() && it.nisn == student.nisn) ||
                it.studentName.equals(student.name, ignoreCase = true)
        }
    }
    val myAttendance = remember(attendanceEntries, student) {
        attendanceEntries.filter {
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

    val hadir = myAttendance.count { it.status == AttendanceStatus.HADIR }
    val sakit = myAttendance.count { it.status == AttendanceStatus.SAKIT }
    val izin = myAttendance.count { it.status == AttendanceStatus.IZIN }
    val alpa = myAttendance.count { it.status == AttendanceStatus.ALPA }
    val attPct = if (myAttendance.isEmpty()) 100 else (hadir * 100) / myAttendance.size
    val avgHabitPct = if (myHabits.isEmpty()) 0 else myHabits.map { it.completionPercent() }.average().toInt()
    val avgGrade = if (myGrades.isEmpty()) 0.0 else myGrades.map { it.finalScore() }.average()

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
                                        appendLine("- **Kehadiran**: Hadir $hadir, Sakit $sakit, Izin $izin, Alpa $alpa ($attPct%)")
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
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("PDF Laporan", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val msg = buildString {
                                        appendLine("Halo Bapak/Ibu Guru/Wali Kelas (${profile.schoolName}),")
                                        appendLine("Saya orang tua dari *${student.name}* (${student.className}, NIS ${student.nis.ifBlank { student.nisn }}).")
                                        appendLine("Ingin berkonsultasi mengenai laporan perkembangan belajar ananda (Rata nilai: ${GradebookReportBuilder.formatNum(avgGrade)}, Kehadiran: $attPct%). Terima kasih.")
                                    }
                                    ExamFollowUpWhatsApp.sendOrShare(context, msg, "")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Tanya Guru", maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Nilai (${myGrades.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Presensi & Karakter") })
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
                            Text("Hadir: $hadir • Sakit: $sakit • Izin: $izin • Alpa: $alpa", style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(progress = { (attPct / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                            Text("7 Kebiasaan Anak Indonesia Hebat: $avgHabitPct% (${myHabits.size} catatan jurnal)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (myAnecdotes.isNotEmpty()) {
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
