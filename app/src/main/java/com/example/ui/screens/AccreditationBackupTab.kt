package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.backup.EncryptedSchoolBackupCrypto
import com.example.data.model.AccreditationStandardItem
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceStatus
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.ProSuiteSnapshot
import com.example.data.model.TeacherProfile
import com.example.notifications.SchoolReminderHelper
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.VisualReportCardExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun LazyListScope.accreditationTabItems(
    standards: List<AccreditationStandardItem>,
    profile: TeacherProfile,
    onExportPdf: () -> Unit
) {
    val avgPct = if (standards.isEmpty()) 0 else standards.map { it.readinessPercent }.average().toInt()
    item {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DocTypeBadge(text = "8 STANDAR NASIONAL PENDIDIKAN")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kesiapan Bukti Akreditasi: $avgPct%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Dihitung otomatis dari RPP+, Nilai KKTP, Presensi, GTK, Buku Induk, Disposisi, BK & Kas BOS.", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Button(
                    onClick = onExportPdf,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("accreditation_export_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Cetak PDF Daftar Bukti 8 SNP")
                }
            }
        }
    }
    items(standards, key = { it.code }) { std ->
        val barColor = if (std.readinessPercent >= 75) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        Surface(
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${std.code} • ${std.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                    Text("${std.readinessPercent}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = barColor)
                }
                Text(std.evidenceSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                    drawRoundRect(color = trackColor, cornerRadius = CornerRadius(5f, 5f), size = Size(size.width, size.height))
                    val ratio = (std.readinessPercent / 100f).coerceIn(0f, 1f)
                    if (ratio > 0f) {
                        drawRoundRect(color = barColor, cornerRadius = CornerRadius(5f, 5f), size = Size(size.width * ratio, size.height))
                    }
                }
                Text("Bukti tersedia: ${std.readyCount} / ${std.targetCount} indikator", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EncryptedBackupReminderPanel(
    snapshot: ProSuiteSnapshot,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    gradeEntries: List<GradebookEntry>,
    attendanceEntries: List<AttendanceEntryItem>,
    staffCount: Int,
    studentCount: Int,
    docsCount: Int,
    latestAnnouncement: String,
    buildFullBackupJson: () -> String,
    onUpdateSnapshot: (ProSuiteSnapshot) -> Unit
) {
    val context = LocalContext.current
    var encPassword by remember { mutableStateOf("") }
    var lastEnvelope by remember { mutableStateOf("") }
    var decryptInput by remember { mutableStateOf("") }
    var decryptPassword by remember { mutableStateOf("") }
    var decryptResult by remember { mutableStateOf("") }
    var reminderHm by remember(snapshot.dailyReminderHm) { mutableStateOf(snapshot.dailyReminderHm) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(context, "Izin notifikasi ditolak; pengingat mungkin tidak muncul.", Toast.LENGTH_SHORT).show()
        }
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // 1. Visual PNG Infographic Report Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Kartu Laporan Visual (PNG Siap WA)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text("Ekspor ringkasan visual 1080×1350 berdesain modern (logo sekolah, KPI hadir, rata nilai, GTK & pengumuman) langsung ke grup WA orang tua/komite.", style = MaterialTheme.typography.bodySmall)
                Button(
                    onClick = {
                        val hadir = attendanceEntries.count { it.status == AttendanceStatus.HADIR }
                        val attPct = if (attendanceEntries.isEmpty()) 100 else (hadir * 100) / attendanceEntries.size
                        val avgGrade = if (gradeEntries.isEmpty()) 0.0 else gradeEntries.map { it.finalScore() }.average()
                        val lateCnt = attendanceEntries.count { it.status == AttendanceStatus.HADIR && it.lateMinutes > 0 }
                        VisualReportCardExporter.shareSummaryCard(
                            context = context,
                            schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
                            subtitle = "Laporan ${CalendarDateUtils.todayIso()} • ${profile.academicYear}",
                            kpis = listOf(
                                "Kehadiran" to "$attPct%",
                                "Rata Nilai" to GradebookReportBuilder.formatNum(avgGrade),
                                "Siswa Induk" to "$studentCount",
                                "GTK / Tendik" to "$staffCount",
                                "Dokumen Ajar" to "$docsCount",
                                "Terlambat" to "$lateCnt"
                            ),
                            highlightTitle = "Pengumuman & Sorotan",
                            highlightBody = latestAnnouncement.ifBlank { "Kegiatan belajar mengajar berjalan tertib. Pantau perkembangan siswa melalui Portal Orang Tua." },
                            customLogo = schoolLogo
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_visual_png_btn")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Bagikan Kartu Laporan PNG")
                }
            }
        }

        // 2. AES-256-GCM Encrypted Backup
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Backup Sekolah Terenkripsi (AES-256-GCM)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                if (snapshot.lastEncryptedBackupAt > 0L) {
                    Text(
                        "Backup terakhir: ${dateFmt.format(Date(snapshot.lastEncryptedBackupAt))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = encPassword,
                    onValueChange = { encPassword = it },
                    label = { Text("Kata Sandi Enkripsi (min. 6 karakter)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val raw = buildFullBackupJson()
                            EncryptedSchoolBackupCrypto.encryptEnvelope(
                                plainJson = raw,
                                password = encPassword,
                                schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
                                createdAtIso = CalendarDateUtils.todayIso()
                            ).onSuccess { env ->
                                lastEnvelope = env
                                onUpdateSnapshot(snapshot.copy(lastEncryptedBackupAt = System.currentTimeMillis()))
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Backup Terenkripsi SIM Sekolah (${CalendarDateUtils.todayIso()})")
                                    putExtra(Intent.EXTRA_TEXT, env)
                                }
                                context.startActivity(Intent.createChooser(send, "Simpan / Bagikan Backup Terenkripsi"))
                            }.onFailure { err ->
                                Toast.makeText(context, err.localizedMessage ?: "Gagal enkripsi backup.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("encrypt_backup_btn")
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Enkripsi → Drive/Email", maxLines = 1)
                    }
                    if (lastEnvelope.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                DocumentExporter.copyToClipboard(context, "Backup AES-256", lastEnvelope)
                                Toast.makeText(context, "Amplop terenkripsi disalin.", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Salin") }
                    }
                }
                OutlinedTextField(
                    value = decryptInput,
                    onValueChange = { decryptInput = it },
                    label = { Text("Cek / Verifikasi File Backup Terenkripsi (.json)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = decryptPassword,
                    onValueChange = { decryptPassword = it },
                    label = { Text("Kata Sandi untuk Verifikasi") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        EncryptedSchoolBackupCrypto.decryptEnvelope(decryptInput, decryptPassword)
                            .onSuccess { dec ->
                                decryptResult = "✓ VALID! Sekolah: ${dec.schoolName} (${dec.createdAtIso}) • SHA-256: ${dec.sha256Hex.take(16)}..."
                            }.onFailure { err ->
                                decryptResult = "✕ Gagal dekripsi: ${err.localizedMessage ?: "Kata sandi salah / format rusak"}"
                            }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Verifikasi Integritas Backup")
                }
                if (decryptResult.isNotBlank()) {
                    Text(decryptResult, style = MaterialTheme.typography.bodySmall, color = if (decryptResult.startsWith("✓")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }
            }
        }

        // 3. Scheduled Local Reminders
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Text("Pengingat Otomatis Sekolah", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Pengingat tutup absen harian ($reminderHm)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(
                        checked = snapshot.dailyReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !SchoolReminderHelper.canPostNotifications(context)) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            SchoolReminderHelper.scheduleDailyCloseReminder(context, enabled, reminderHm, profile.schoolName.ifBlank { "SIM Sekolah" })
                            onUpdateSnapshot(snapshot.copy(dailyReminderEnabled = enabled, dailyReminderHm = reminderHm))
                        }
                    )
                }
                OutlinedTextField(
                    value = reminderHm,
                    onValueChange = { reminderHm = it },
                    label = { Text("Jam Pengingat Harian (JJ:MM)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Rekap mingguan setiap Jumat (15:00)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(
                        checked = snapshot.fridayRecapEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !SchoolReminderHelper.canPostNotifications(context)) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            SchoolReminderHelper.scheduleFridayRecapReminder(context, enabled, profile.schoolName.ifBlank { "SIM Sekolah" })
                            onUpdateSnapshot(snapshot.copy(fridayRecapEnabled = enabled))
                        }
                    )
                }
                Text("Pengingat Otomatis Backup Terenkripsi (AES-256):", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                val daysSinceBackup = if (snapshot.lastEncryptedBackupAt <= 0L) null else ((System.currentTimeMillis() - snapshot.lastEncryptedBackupAt) / 86_400_000L).toInt()
                val isOverdue = snapshot.backupReminderIntervalDays > 0 && (daysSinceBackup == null || daysSinceBackup >= snapshot.backupReminderIntervalDays)
                if (isOverdue) {
                    Text(
                        if (daysSinceBackup == null) "⚠️ Belum pernah ada backup terenkripsi." else "⚠️ Terakhir backup $daysSinceBackup hari lalu — disarankan kirim cadangan baru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0 to "Nonaktif", 7 to "Mingguan (7 hr)", 30 to "Bulanan (30 hr)").forEach { (days, lbl) ->
                        FilterChip(
                            selected = snapshot.backupReminderIntervalDays == days,
                            onClick = {
                                if (days > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !SchoolReminderHelper.canPostNotifications(context)) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                SchoolReminderHelper.scheduleEncryptedBackupReminder(context, days, profile.schoolName.ifBlank { "SIM Sekolah" })
                                onUpdateSnapshot(snapshot.copy(backupReminderIntervalDays = days))
                                Toast.makeText(context, if (days == 0) "Pengingat backup dimatikan." else "Pengingat backup $lbl diaktifkan!", Toast.LENGTH_SHORT).show()
                            },
                            label = { Text(lbl) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("backup_reminder_$days")
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !SchoolReminderHelper.canPostNotifications(context)) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            SchoolReminderHelper.showNotificationNow(
                                context,
                                "Uji Pengingat — ${profile.schoolName.ifBlank { "SIM Sekolah" }}",
                                "Notifikasi terjadwal siap mengingatkan tutup absen harian & rekap Jumat."
                            )
                            Toast.makeText(context, "Notifikasi uji dikirim.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Kirim Notifikasi Uji Coba") }
            }
        }
    }
}
