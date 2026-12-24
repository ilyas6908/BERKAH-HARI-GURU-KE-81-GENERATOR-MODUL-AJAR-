package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AppPortalRole
import com.example.data.model.SchoolStaffMember
import com.example.data.model.TeacherJtmSummary
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingJournalItem
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import com.example.data.repository.OfflineSyncQueue
import com.example.data.repository.PendingSyncTask
import com.example.data.repository.SchoolCloudSyncRepository
import com.example.data.repository.WakaAcademicStore
import com.example.notifications.SchoolReminderHelper
import com.example.notifications.WakaTeachingAlarmHelper
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import kotlinx.coroutines.launch

fun LazyListScope.wakaAlarmAndCloudItems(
    snapshot: WakaAcademicSnapshot,
    profile: TeacherProfile,
    staffList: List<SchoolStaffMember>,
    jtmSummaries: List<TeacherJtmSummary>,
    journals: List<TeachingJournalItem>,
    linkedSchoolCode: String,
    schoolCloudRepo: SchoolCloudSyncRepository?,
    userId: String = "",
    activePortalRole: AppPortalRole = AppPortalRole.GURU,
    realtimeSyncEnabled: Boolean = false,
    onToggleRealtimeSync: (Boolean) -> Unit = {},
    onAuditLog: (String, String) -> Unit = { _, _ -> },
    onUpdateSnapshot: (WakaAcademicSnapshot) -> Unit
) {
    item {
        WakaTeachingAlarmCard(
            snapshot = snapshot,
            profile = profile,
            jtmSummaries = jtmSummaries,
            staffList = staffList,
            userId = userId,
            onAuditLog = onAuditLog,
            onUpdateSnapshot = onUpdateSnapshot
        )
    }
    item {
        WakaCloudSyncCard(
            snapshot = snapshot,
            profile = profile,
            linkedSchoolCode = linkedSchoolCode,
            schoolCloudRepo = schoolCloudRepo,
            userId = userId,
            activePortalRole = activePortalRole,
            realtimeSyncEnabled = realtimeSyncEnabled,
            onToggleRealtimeSync = onToggleRealtimeSync,
            onAuditLog = onAuditLog,
            onUpdateSnapshot = onUpdateSnapshot
        )
    }
    item {
        WakaRoomAndRealizationCard(
            snapshot = snapshot,
            profile = profile,
            jtmSummaries = jtmSummaries,
            journals = journals,
            onUpdateSnapshot = onUpdateSnapshot
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WakaTeachingAlarmCard(
    snapshot: WakaAcademicSnapshot,
    profile: TeacherProfile,
    jtmSummaries: List<TeacherJtmSummary>,
    staffList: List<SchoolStaffMember>,
    userId: String,
    onAuditLog: (String, String) -> Unit,
    onUpdateSnapshot: (WakaAcademicSnapshot) -> Unit
) {
    val context = LocalContext.current
    var alarmEnabled by remember(snapshot.teachingAlarmEnabled) { mutableStateOf(snapshot.teachingAlarmEnabled) }
    var bellAlarmEnabled by remember(snapshot.bellChangeAlarmEnabled) { mutableStateOf(snapshot.bellChangeAlarmEnabled) }
    var minutesInput by remember(snapshot.teachingAlarmMinutesBefore) { mutableStateOf(snapshot.teachingAlarmMinutesBefore.toString()) }
    var targetTeacher by remember(snapshot.teachingAlarmTeacherName, profile.teacherName) {
        mutableStateOf(snapshot.teachingAlarmTeacherName.ifBlank { profile.teacherName })
    }

    val safeMinutes = (minutesInput.toIntOrNull() ?: 10).coerceIn(1, 60)
    val alarmRows = remember(snapshot, targetTeacher, safeMinutes) {
        WakaTeachingAlarmHelper.buildAlarmTableRows(snapshot, targetTeacher, safeMinutes)
    }
    val teacherOptions = remember(jtmSummaries, staffList, profile.teacherName) {
        (listOf(profile.teacherName) + jtmSummaries.map { it.teacherName } + staffList.map { it.name })
            .map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
    }

    fun applyAlarms() {
        val next = snapshot.copy(
            teachingAlarmEnabled = alarmEnabled,
            teachingAlarmMinutesBefore = safeMinutes,
            teachingAlarmTeacherName = targetTeacher.trim(),
            bellChangeAlarmEnabled = bellAlarmEnabled
        )
        onUpdateSnapshot(next)
        val count = WakaTeachingAlarmHelper.scheduleTeachingAlarms(
            context = context,
            snapshot = next,
            teacherName = targetTeacher.trim(),
            schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
            userId = userId
        )
        onAuditLog("Alarm Jam Mengajar", "$count alarm disetel (-$safeMinutes mnt) untuk ${targetTeacher.ifBlank { "Guru" }}")
        Toast.makeText(
            context,
            if (count > 0) "⏰ $count alarm aktif ($safeMinutes mnt sebelum jam mengajar, otomatis pulih pasca-restart)!" else "Semua alarm dinonaktifkan.",
            Toast.LENGTH_LONG
        ).show()
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) applyAlarms()
        else Toast.makeText(context, "Izinkan notifikasi agar alarm jam mengajar berbunyi.", Toast.LENGTH_LONG).show()
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("waka_alarm_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    DocTypeBadge(text = "ALARM JAM MENGAJAR")
                    Text("Tabel Pengaturan Peringatan Sebelum Jam Tiba", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Aktifkan Alarm Jam Mengajar", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = alarmEnabled, onCheckedChange = { alarmEnabled = it }, modifier = Modifier.testTag("waka_alarm_switch"))
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Pengingat Bel Otomatis Pergantian Jam", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Switch(checked = bellAlarmEnabled, onCheckedChange = { bellAlarmEnabled = it })
            }

            Text("Ingatkan berapa menit sebelum jam pelajaran tiba:", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(5, 10, 15).forEach { m ->
                    FilterChip(
                        selected = safeMinutes == m,
                        onClick = { minutesInput = m.toString() },
                        label = { Text("$m mnt") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("waka_alarm_preset_$m")
                    )
                }
                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { minutesInput = it.filter(Char::isDigit).take(2) },
                    label = { Text("Isi Sendiri") },
                    suffix = { Text("mnt") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("waka_alarm_custom_input")
                )
            }

            if (teacherOptions.isNotEmpty()) {
                Text("Guru Penerima Alarm:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    teacherOptions.forEach { nm ->
                        FilterChip(
                            selected = targetTeacher.equals(nm, true),
                            onClick = { targetTeacher = nm },
                            label = { Text(nm.substringBefore(" "), maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Tabel Jadwal Alarm
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("Hari", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.9f))
                        Text("Jam", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.8f))
                        Text("Mulai", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(0.8f))
                        Text("Alarm (-${safeMinutes}m)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1.1f))
                        Text("Kelas / Mapel", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1.4f))
                    }
                    HorizontalDivider()
                    if (alarmRows.isEmpty()) {
                        Text(
                            "Belum ada jadwal untuk $targetTeacher. Tambahkan atau impor jadwal terlebih dahulu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        alarmRows.take(12).forEach { r ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(r.day.shortLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.9f))
                                Text(r.periodLabel.replace("Jam ", "J"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.8f))
                                Text(r.classStartHm, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.8f))
                                Text(r.alarmTriggerHm, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1.1f))
                                Text("${r.className} • ${r.subject}".take(20), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.4f))
                            }
                        }
                        if (alarmRows.size > 12) {
                            Text("+${alarmRows.size - 12} sesi lainnya ikut dijadwalkan.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !SchoolReminderHelper.canPostNotifications(context)) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            applyAlarms()
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("waka_alarm_save_btn")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Aktifkan Alarm", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !SchoolReminderHelper.canPostNotifications(context)) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            WakaTeachingAlarmHelper.showAlarmNow(
                                context,
                                "⏰ Tes Alarm: $safeMinutes menit sebelum mengajar!",
                                "Jadwal simulasi ${targetTeacher.ifBlank { "Guru" }} — ${profile.schoolName.ifBlank { "SIM Sekolah" }}."
                            )
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Tes") }
                OutlinedButton(
                    onClick = {
                        alarmEnabled = false
                        bellAlarmEnabled = false
                        WakaTeachingAlarmHelper.cancelAll(context)
                        onUpdateSnapshot(snapshot.copy(teachingAlarmEnabled = false, bellChangeAlarmEnabled = false))
                        Toast.makeText(context, "Semua alarm dimatikan.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.AlarmOff, contentDescription = "Matikan alarm")
                }
            }
        }
    }
}

@Composable
private fun WakaCloudSyncCard(
    snapshot: WakaAcademicSnapshot,
    profile: TeacherProfile,
    linkedSchoolCode: String,
    schoolCloudRepo: SchoolCloudSyncRepository?,
    userId: String,
    activePortalRole: AppPortalRole,
    realtimeSyncEnabled: Boolean,
    onToggleRealtimeSync: (Boolean) -> Unit,
    onAuditLog: (String, String) -> Unit,
    onUpdateSnapshot: (WakaAcademicSnapshot) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val queue = remember(context.filesDir) { OfflineSyncQueue(context.filesDir) }
    var schoolCode by remember(linkedSchoolCode) { mutableStateOf(linkedSchoolCode) }
    var busy by remember { mutableStateOf(false) }
    var pendingCount by remember { mutableIntStateOf(0) }
    val isReadOnly = activePortalRole == AppPortalRole.SISWA_ORTU

    LaunchedEffect(userId) {
        pendingCount = queue.list(userId).size
    }

    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().testTag("waka_cloud_sync_card")) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                DocTypeBadge(text = if (realtimeSyncEnabled && schoolCode.length >= 8) "CLOUD • LIVE REAL-TIME" else "SINKRONISASI CLOUD JADWAL INDUK")
                if (pendingCount > 0) {
                    DocTypeBadge(text = "$pendingCount ANTREAN OFFLINE")
                }
            }
            Text("Publikasi & Tarik Jadwal Lintas Perangkat (Firestore)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text("Jika internet terputus, jadwal otomatis masuk Antrean Offline dan dapat disinkronkan 1 klik saat online kembali.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Auto-Sinkron Real-Time (tanpa tarik manual)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Switch(
                    checked = realtimeSyncEnabled,
                    onCheckedChange = { enabled ->
                        onToggleRealtimeSync(enabled)
                        onAuditLog("Auto-Sinkron Real-Time", if (enabled) "Diaktifkan ($schoolCode)" else "Dinonaktifkan")
                    },
                    modifier = Modifier.testTag("waka_realtime_sync_switch")
                )
            }
            OutlinedTextField(schoolCode, { schoolCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(12) }, label = { Text("Kode Lembaga (8–12 huruf/angka)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val repo = schoolCloudRepo
                        val json = WakaAcademicStore.toJsonString(snapshot)
                        if (repo == null) {
                            scope.launch {
                                pendingCount = queue.enqueue(
                                    userId,
                                    PendingSyncTask(
                                        type = "TIMETABLE_PUBLISH",
                                        schoolCode = schoolCode,
                                        publisherName = profile.teacherName,
                                        schoolName = profile.schoolName,
                                        academicYear = profile.academicYear,
                                        entryCount = snapshot.entries.size,
                                        payloadJson = json
                                    )
                                )
                                Toast.makeText(context, "Cloud belum tersedia — disimpan ke Antrean Offline ($pendingCount).", Toast.LENGTH_LONG).show()
                            }
                            return@Button
                        }
                        busy = true
                        scope.launch {
                            repo.publishMasterTimetable(
                                rawCode = schoolCode,
                                publisherName = profile.teacherName,
                                schoolName = profile.schoolName,
                                academicYear = profile.academicYear,
                                entryCount = snapshot.entries.size,
                                payloadJson = json
                            ).onSuccess {
                                onUpdateSnapshot(snapshot.copy(lastCloudSyncAtMillis = System.currentTimeMillis()))
                                onAuditLog("Publikasi Jadwal Cloud", "Kode $schoolCode • ${snapshot.entries.size} sesi")
                                Toast.makeText(context, "Jadwal induk (${snapshot.entries.size} sesi) dipublikasikan ke Cloud!", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                pendingCount = queue.enqueue(
                                    userId,
                                    PendingSyncTask(
                                        type = "TIMETABLE_PUBLISH",
                                        schoolCode = schoolCode,
                                        publisherName = profile.teacherName,
                                        schoolName = profile.schoolName,
                                        academicYear = profile.academicYear,
                                        entryCount = snapshot.entries.size,
                                        payloadJson = json
                                    )
                                )
                                Toast.makeText(context, "Offline/gagal kirim (${err.localizedMessage}). Masuk Antrean Offline ($pendingCount).", Toast.LENGTH_LONG).show()
                            }
                            busy = false
                        }
                    },
                    enabled = !busy && !isReadOnly && schoolCode.length >= 8,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.width(18.dp), strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Kirim Cloud", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val repo = schoolCloudRepo ?: return@OutlinedButton
                        busy = true
                        scope.launch {
                            repo.fetchMasterTimetable(schoolCode).onSuccess { rec ->
                                val parsed = WakaAcademicStore.fromJsonString(rec.payloadJson)
                                onUpdateSnapshot(
                                    parsed.copy(
                                        teachingAlarmEnabled = snapshot.teachingAlarmEnabled,
                                        teachingAlarmMinutesBefore = snapshot.teachingAlarmMinutesBefore,
                                        teachingAlarmTeacherName = snapshot.teachingAlarmTeacherName.ifBlank { profile.teacherName },
                                        bellChangeAlarmEnabled = snapshot.bellChangeAlarmEnabled,
                                        lastCloudSyncAtMillis = System.currentTimeMillis()
                                    )
                                )
                                Toast.makeText(context, "Berhasil tarik jadwal ${rec.schoolName} (${rec.entryCount} sesi)!", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                Toast.makeText(context, "Gagal tarik: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                            busy = false
                        }
                    },
                    enabled = !busy && schoolCode.length >= 8,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Tarik Cloud", maxLines = 1)
                }
            }
            if (pendingCount > 0 && !isReadOnly) {
                OutlinedButton(
                    onClick = {
                        val repo = schoolCloudRepo ?: run {
                            Toast.makeText(context, "Cloud belum siap.", Toast.LENGTH_SHORT).show()
                            return@OutlinedButton
                        }
                        busy = true
                        scope.launch {
                            val (sent, remain) = queue.flush(userId, repo)
                            pendingCount = remain
                            if (sent > 0) {
                                onUpdateSnapshot(snapshot.copy(lastCloudSyncAtMillis = System.currentTimeMillis()))
                                onAuditLog("Sinkron Antrean Offline", "$sent tugas terkirim, sisa $remain")
                            }
                            Toast.makeText(
                                context,
                                if (remain == 0) "$sent antrean offline berhasil disinkronkan!" else "$sent terkirim, $remain masih menunggu jaringan.",
                                Toast.LENGTH_LONG
                            ).show()
                            busy = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("waka_flush_queue_btn")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Sinkron Antrean Offline ($pendingCount)")
                }
            }
        }
    }
}

@Composable
private fun WakaRoomAndRealizationCard(
    snapshot: WakaAcademicSnapshot,
    profile: TeacherProfile,
    jtmSummaries: List<TeacherJtmSummary>,
    journals: List<TeachingJournalItem>,
    onUpdateSnapshot: (WakaAcademicSnapshot) -> Unit
) {
    val context = LocalContext.current
    val rooms = remember(snapshot.entries) { WakaAcademicEngine.buildRoomUsageSummaries(snapshot.entries) }
    var weeksInput by remember(snapshot.semesterWeeksTarget) { mutableStateOf(snapshot.semesterWeeksTarget.toString()) }
    val realizations = remember(profile.teacherName, jtmSummaries, journals, snapshot.semesterWeeksTarget) {
        WakaAcademicEngine.buildJtmRealization(profile.teacherName, jtmSummaries, journals, snapshot.semesterWeeksTarget)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.MeetingRoom, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Cek Keselarasan Jadwal × Ruang / Lab", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                if (rooms.isEmpty()) {
                    Text("Belum ada jadwal yang mengisi kolom Ruang/Lab.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    rooms.forEach { rm ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rm.roomName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text("${rm.totalSessions} sesi • ${rm.totalJp} JP • ${rm.usedDays.joinToString("/")}", style = MaterialTheme.typography.bodySmall)
                            }
                            DocTypeBadge(text = if (rm.clashCount == 0) "AMAN" else "${rm.clashCount} BENTROK")
                        }
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Rekap Ketercapaian Tatap Muka / Semester", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(weeksInput, { weeksInput = it.filter(Char::isDigit).take(2) }, label = { Text("Minggu Efektif") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            val wk = (weeksInput.toIntOrNull() ?: 16).coerceIn(1, 24)
                            onUpdateSnapshot(snapshot.copy(semesterWeeksTarget = wk))
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Set") }
                }
                val activeReal = realizations.firstOrNull { it.teacherName.equals(profile.teacherName, true) } ?: realizations.firstOrNull()
                if (activeReal != null) {
                    Text("${activeReal.teacherName}: ${activeReal.estimatedRealizedJp} / ${activeReal.semesterTargetJp} JP (${activeReal.percentAchieved}%)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    LinearProgressIndicator(progress = { activeReal.percentAchieved / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("Berdasarkan ${activeReal.realizedSessions} catatan Jurnal Mengajar Harian.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text("Belum ada data JTM guru untuk dihitung ketercapaiannya.", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = {
                        val md = buildString {
                            appendLine("# REKAP KETERCAPAIAN TATAP MUKA — ${profile.schoolName}")
                            appendLine("**Minggu Efektif Target:** ${snapshot.semesterWeeksTarget} minggu")
                            appendLine()
                            appendLine("| Guru | JTM/Mgg | Target Semester | Realisasi Jurnal | Capaian |")
                            appendLine("| --- | --- | --- | --- | --- |")
                            realizations.forEach { r ->
                                appendLine("| ${r.teacherName} | ${r.weeklyTargetJp} JP | ${r.semesterTargetJp} JP | ${r.estimatedRealizedJp} JP (${r.realizedSessions} sesi) | ${r.percentAchieved}% |")
                            }
                        }
                        DocumentExporter.printMarkdownDocumentPdf(
                            context = context,
                            title = "Rekap Ketercapaian Tatap Muka ${profile.schoolName}",
                            docTypeLabel = "Supervisi Akademik",
                            metadataRows = listOf("Guru Aktif" to profile.teacherName, "Minggu Efektif" to "${snapshot.semesterWeeksTarget}"),
                            markdown = md,
                            profile = profile
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Cetak PDF Bukti Supervisi & Akreditasi")
                }
            }
        }
    }
}
