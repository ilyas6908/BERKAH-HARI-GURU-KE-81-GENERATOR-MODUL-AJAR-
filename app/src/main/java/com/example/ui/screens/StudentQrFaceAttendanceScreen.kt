package com.example.ui.screens

import android.graphics.Bitmap
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.AppPortalRole
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceParentWhatsApp
import com.example.data.model.AttendanceReportBuilder
import com.example.data.model.AttendanceStatus
import com.example.data.model.FaceSignatureMatcher
import com.example.data.model.PortalAccessSnapshot
import com.example.data.model.PortalPinSecurity
import com.example.data.model.SchoolOpsSnapshot
import com.example.data.model.StudentMasterRecord
import com.example.data.model.StudentPortalMatcher
import com.example.data.model.StudentQrPayload
import com.example.data.model.TeacherProfile
import com.example.data.repository.ScheduleAttendanceSnapshot
import com.example.ui.components.CameraScanMode
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.FaceEnrollmentDialog
import com.example.ui.components.IdCardBatchPdfExporter
import com.example.ui.components.LiveQrAndFaceScannerView
import com.example.ui.components.PortalPinPadDialog
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.components.PrintableIdCard
import com.example.ui.components.QrCodeGenerator
import com.example.ui.components.StudentQrPreviewDialog
import java.util.Locale

/**
 * Integrated Student Attendance powered by real ZXing QR Codes (Name + NIS),
 * ML Kit Face Detection landmark verification, and instant WhatsApp parent reporting.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentQrFaceAttendanceScreen(
    schoolOps: SchoolOpsSnapshot,
    scheduleSnapshot: ScheduleAttendanceSnapshot,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onUpdateSchoolOps: (SchoolOpsSnapshot) -> Unit,
    onUpdateScheduleSnapshot: (ScheduleAttendanceSnapshot) -> Unit,
    portalSnapshot: PortalAccessSnapshot = PortalAccessSnapshot(),
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayIso = remember { CalendarDateUtils.todayIso() }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Scan, 1 = Wajah & Data, 2 = Kartu QR & WA
    var scanMode by remember { mutableStateOf(CameraScanMode.QR_ONLY) }
    var useFrontCam by remember { mutableStateOf(false) }
    var isKioskMode by remember { mutableStateOf(false) }
    var showKioskExitPin by remember { mutableStateOf(false) }
    var kioskPinError by remember { mutableStateOf<String?>(null) }
    var voiceEnabled by remember { mutableStateOf(true) }
    var ttsReady by remember { mutableStateOf(false) }
    var classFilter by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf("Siap memindai QR Code atau wajah siswa (Jam masuk: ${portalSnapshot.schoolStartTimeHm} WIB).") }
    var lastEntryId by remember { mutableStateOf<String?>(null) }
    var lastMatchedStudent by remember { mutableStateOf<StudentMasterRecord?>(null) }
    var pendingDualQrStudent by remember { mutableStateOf<StudentMasterRecord?>(null) }
    var lastScanMillis by remember { mutableLongStateOf(0L) }
    var enrollingStudent by remember { mutableStateOf<StudentMasterRecord?>(null) }
    var editingStudent by remember { mutableStateOf<StudentMasterRecord?>(null) }
    var previewQrStudent by remember { mutableStateOf<StudentMasterRecord?>(null) }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching {
                    instance?.language = Locale.forLanguageTag("id-ID")
                    ttsReady = true
                }
            }
        }
        instance
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    fun speakGreeting(studentName: String, lateMinutes: Int) {
        if (!voiceEnabled || !ttsReady) return
        val firstWord = studentName.trim().substringBefore(" ").ifBlank { studentName }
        val text = if (lateMinutes > 0) {
            "Selamat datang $firstWord. Tercatat hadir, terlambat $lateMinutes menit."
        } else {
            "Selamat datang $firstWord. Tercatat hadir tepat waktu."
        }
        runCatching {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "att_${System.currentTimeMillis()}")
        }
    }

    BackHandler {
        if (isKioskMode) {
            val adminCfg = portalSnapshot.pinConfigFor(AppPortalRole.ADMIN)
            val guruCfg = portalSnapshot.pinConfigFor(AppPortalRole.GURU)
            if (portalSnapshot.kioskPinEnabled && (adminCfg.isConfigured || guruCfg.isConfigured)) {
                kioskPinError = null
                showKioskExitPin = true
            } else {
                isKioskMode = false
            }
        } else {
            onBack()
        }
    }

    if (showKioskExitPin) {
        PortalPinPadDialog(
            title = "Keluar Mode Kiosk Gerbang",
            subtitle = "Masukkan PIN Admin atau Guru untuk menutup layar penuh absensi.",
            isSetupMode = false,
            errorText = kioskPinError,
            onSubmitPin = { entered ->
                val adminCfg = portalSnapshot.pinConfigFor(AppPortalRole.ADMIN)
                val guruCfg = portalSnapshot.pinConfigFor(AppPortalRole.GURU)
                val ok = (adminCfg.isConfigured && PortalPinSecurity.verifyPin(entered, adminCfg)) ||
                    (guruCfg.isConfigured && PortalPinSecurity.verifyPin(entered, guruCfg))
                if (ok) {
                    showKioskExitPin = false
                    kioskPinError = null
                    isKioskMode = false
                } else {
                    kioskPinError = "PIN tidak cocok."
                }
            },
            onDismiss = {
                showKioskExitPin = false
                kioskPinError = null
            }
        )
    }

    val filteredStudents = remember(schoolOps.masterStudents, classFilter) {
        if (classFilter.isBlank()) schoolOps.masterStudents
        else schoolOps.masterStudents.filter { it.className.contains(classFilter, ignoreCase = true) }
    }
    val todayEntries = remember(scheduleSnapshot.attendance, todayIso, classFilter) {
        scheduleSnapshot.attendance.filter {
            it.dateIso == todayIso &&
                (classFilter.isBlank() || it.className.contains(classFilter, ignoreCase = true))
        }.sortedByDescending { it.checkInTime }
    }
    val missingStudents = remember(filteredStudents, todayEntries) {
        val presentKeys = todayEntries.map { it.studentName.trim().lowercase() }.toSet()
        filteredStudents.filter { it.name.trim().lowercase() !in presentKeys }
    }

    fun recordStudentAttendance(
        student: StudentMasterRecord,
        verifyMethod: String,
        autoToastLabel: String
    ) {
        val nowTime = AttendanceParentWhatsApp.nowTimeLabel()
        val lateMin = AttendanceReportBuilder.computeLateMinutes(nowTime, portalSnapshot.schoolStartTimeHm)
        val id = student.nis.ifBlank { student.nisn }
        val existingIdx = scheduleSnapshot.attendance.indexOfFirst {
            it.dateIso == todayIso && (
                (id.isNotBlank() && (it.nis == id || it.nisn == student.nisn.ifBlank { "__" })) ||
                    (it.studentName.equals(student.name, ignoreCase = true) && it.className.equals(student.className, ignoreCase = true))
                )
        }
        val updatedList = if (existingIdx >= 0) {
            val prev = scheduleSnapshot.attendance[existingIdx]
            lastEntryId = prev.id
            scheduleSnapshot.attendance.toMutableList().apply {
                this[existingIdx] = prev.copy(
                    nis = student.nis.ifBlank { prev.nis },
                    nisn = student.nisn.ifBlank { prev.nisn },
                    status = AttendanceStatus.HADIR,
                    checkInTime = nowTime,
                    verifyMethod = verifyMethod,
                    lateMinutes = lateMin
                )
            }
        } else {
            val entryId = "att_${System.currentTimeMillis()}_${scheduleSnapshot.attendance.size}"
            lastEntryId = entryId
            scheduleSnapshot.attendance + AttendanceEntryItem(
                id = entryId,
                dateIso = todayIso,
                studentName = student.name,
                nisn = student.nisn,
                nis = student.nis,
                className = student.className,
                status = AttendanceStatus.HADIR,
                checkInTime = nowTime,
                verifyMethod = verifyMethod,
                parentNotified = false,
                lateMinutes = lateMin
            )
        }
        onUpdateScheduleSnapshot(scheduleSnapshot.copy(attendance = updatedList))
        lastMatchedStudent = student
        val lateSuffix = if (lateMin > 0) " (Terlambat $lateMin mnt)" else " (Tepat waktu)"
        statusBanner = "$autoToastLabel — ${student.name} (${student.className}) HADIR pukul $nowTime WIB$lateSuffix."
        speakGreeting(student.name, lateMin)
        Toast.makeText(context, "${student.name} Hadir$lateSuffix", Toast.LENGTH_SHORT).show()
    }

    fun sendParentReport(entry: AttendanceEntryItem, student: StudentMasterRecord?) {
        val phone = student?.parentPhone.orEmpty()
        val msg = AttendanceParentWhatsApp.buildDailyReportMessage(
            studentName = entry.studentName,
            nis = entry.nis.ifBlank { student?.nis.orEmpty().ifBlank { entry.nisn } },
            className = entry.className,
            dateIso = entry.dateIso,
            timeLabel = entry.checkInTime.ifBlank { AttendanceParentWhatsApp.nowTimeLabel() },
            status = entry.status,
            verifyMethod = entry.verifyMethod,
            profile = profile,
            lateMinutes = entry.lateMinutes
        )
        AttendanceParentWhatsApp.sendOrShare(context, msg, phone)
        val updated = scheduleSnapshot.attendance.map {
            if (it.id == entry.id) it.copy(parentNotified = true) else it
        }
        onUpdateScheduleSnapshot(scheduleSnapshot.copy(attendance = updated))
    }

    enrollingStudent?.let { st ->
        FaceEnrollmentDialog(
            student = st,
            onEnrolled = { json ->
                val updated = schoolOps.masterStudents.map {
                    if (it.id == st.id) {
                        it.copy(
                            faceTemplateJson = json,
                            faceEnrolledAtMillis = System.currentTimeMillis(),
                            faceConsentAccepted = true
                        )
                    } else it
                }
                onUpdateSchoolOps(schoolOps.copy(masterStudents = updated))
                Toast.makeText(context, "Data wajah ${st.name} berhasil disimpan secara lokal.", Toast.LENGTH_SHORT).show()
                enrollingStudent = null
            },
            onDismiss = { enrollingStudent = null }
        )
    }

    editingStudent?.let { st ->
        var nisTxt by remember(st.id) { mutableStateOf(st.nis) }
        var dobTxt by remember(st.id) { mutableStateOf(st.birthDateIso) }
        var phoneTxt by remember(st.id) { mutableStateOf(st.parentPhone) }
        AlertDialog(
            onDismissRequest = { editingStudent = null },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Data Akses & WA Orang Tua") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${st.name} (${st.className})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    OutlinedTextField(nisTxt, { nisTxt = it }, label = { Text("NIS") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        dobTxt,
                        { dobTxt = it },
                        label = { Text("Tanggal Lahir (HH-BB-TTTT)") },
                        placeholder = { Text("15-08-2012") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        phoneTxt,
                        { phoneTxt = it },
                        label = { Text("No. WA Orang Tua / Wali") },
                        placeholder = { Text("08xxxxxxxxxx") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val normDob = StudentPortalMatcher.normalizeDateIso(dobTxt)
                    val updated = schoolOps.masterStudents.map {
                        if (it.id == st.id) it.copy(
                            nis = nisTxt.trim(),
                            birthDateIso = normDob,
                            parentPhone = phoneTxt.trim()
                        ) else it
                    }
                    onUpdateSchoolOps(schoolOps.copy(masterStudents = updated))
                    editingStudent = null
                    Toast.makeText(context, "Data ${st.name} diperbarui.", Toast.LENGTH_SHORT).show()
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editingStudent = null }) { Text("Batal") } }
        )
    }

    previewQrStudent?.let { st ->
        val payload = remember(st, profile.schoolNpsn) { StudentQrPayload.encode(st, profile.schoolNpsn) }
        StudentQrPreviewDialog(
            student = st,
            qrPayload = payload,
            schoolName = profile.schoolName.ifBlank { "SIM Sekolah" },
            onSendWhatsApp = {
                val msg = AttendanceParentWhatsApp.buildAccessCardMessage(st, schoolOps.linkedSchoolCode, profile)
                AttendanceParentWhatsApp.sendOrShare(context, msg, st.parentPhone)
            },
            onDismiss = { previewQrStudent = null }
        )
    }

    if (isKioskMode) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
                .testTag("kiosk_mode_container"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(profile.brandedAppName(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.primary)
                    Text("MODE KIOSK GERBANG • Jam Masuk ${portalSnapshot.schoolStartTimeHm} WIB • Hadir ${todayEntries.size}/${filteredStudents.size}", style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = { voiceEnabled = !voiceEnabled }, modifier = Modifier.size(48.dp)) {
                    Icon(if (voiceEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff, contentDescription = "Suara sapaan")
                }
                OutlinedButton(
                    onClick = {
                        val adminCfg = portalSnapshot.pinConfigFor(AppPortalRole.ADMIN)
                        val guruCfg = portalSnapshot.pinConfigFor(AppPortalRole.GURU)
                        if (portalSnapshot.kioskPinEnabled && (adminCfg.isConfigured || guruCfg.isConfigured)) {
                            kioskPinError = null
                            showKioskExitPin = true
                        } else {
                            isKioskMode = false
                        }
                    },
                    modifier = Modifier.testTag("kiosk_exit_btn")
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Keluar")
                }
            }
            LiveQrAndFaceScannerView(
                mode = scanMode,
                useFrontCamera = useFrontCam,
                onQrScanned = { raw ->
                    val now = System.currentTimeMillis()
                    if (now - lastScanMillis < 2400L) return@LiveQrAndFaceScannerView
                    val parsed = StudentQrPayload.decode(raw) ?: return@LiveQrAndFaceScannerView
                    val matched = StudentQrPayload.matchStudent(parsed, schoolOps.masterStudents)
                    lastScanMillis = now
                    if (matched != null) recordStudentAttendance(matched, "QR", "QR Valid")
                    else statusBanner = "QR belum terdaftar di Buku Induk."
                },
                onFaceVector = { vec, _, _, isLiveReady ->
                    if (!isLiveReady) return@LiveQrAndFaceScannerView
                    val now = System.currentTimeMillis()
                    if (now - lastScanMillis < 2600L) return@LiveQrAndFaceScannerView
                    if (scanMode != CameraScanMode.QR_ONLY) {
                        val match = FaceSignatureMatcher.findBestMatch(vec, schoolOps.masterStudents)
                        if (match != null) {
                            lastScanMillis = now
                            recordStudentAttendance(match.first, "WAJAH", "Wajah cocok ${(match.second * 100).toInt()}%")
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    statusBanner,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        return
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize().testTag("qr_face_attendance_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("qr_face_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Absensi Wajah & QR Code", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                        Text("Nama + NIS, Kiosk Suara TTS & lapor WA orang tua", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { voiceEnabled = !voiceEnabled }, modifier = Modifier.size(48.dp)) {
                        Icon(if (voiceEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff, contentDescription = "Toggle suara sapaan")
                    }
                    IconButton(onClick = { isKioskMode = true }, modifier = Modifier.size(48.dp).testTag("open_kiosk_mode_btn")) {
                        Icon(Icons.Filled.Fullscreen, contentDescription = "Mode Kiosk Gerbang")
                    }
                }
            }

            item {
                val enrolledCount = schoolOps.masterStudents.count { it.faceTemplateJson.isNotBlank() }
                PoweredByHeaderBanner(
                    subtitle = "${profile.brandedAppName()} • ${schoolOps.masterStudents.size} siswa • $enrolledCount wajah terdaftar",
                    customLogo = schoolLogo
                )
            }

            item {
                TabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Scan Live", maxLines = 1) },
                        icon = { Icon(Icons.Filled.QrCodeScanner, contentDescription = null) },
                        modifier = Modifier.testTag("qr_face_tab_scan")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Data Wajah", maxLines = 1) },
                        icon = { Icon(Icons.Filled.Face, contentDescription = null) },
                        modifier = Modifier.testTag("qr_face_tab_faces")
                    )
                    Tab(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        text = { Text("Kartu QR", maxLines = 1) },
                        icon = { Icon(Icons.Filled.QrCode2, contentDescription = null) },
                        modifier = Modifier.testTag("qr_face_tab_cards")
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = classFilter,
                    onValueChange = { classFilter = it },
                    label = { Text("Filter Kelas (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            when (activeTab) {
                0 -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    CameraScanMode.entries.forEach { m ->
                                        FilterChip(
                                            selected = scanMode == m,
                                            onClick = {
                                                scanMode = m
                                                useFrontCam = m == CameraScanMode.FACE_ONLY
                                                pendingDualQrStudent = null
                                                statusBanner = when (m) {
                                                    CameraScanMode.QR_ONLY -> "Arahkan kamera ke Kartu QR siswa."
                                                    CameraScanMode.FACE_ONLY -> "Arahkan wajah siswa lurus ke kamera."
                                                    CameraScanMode.DUAL_QR_FACE -> "Langkah 1: Pindai QR siswa, lalu arahkan wajah."
                                                }
                                            },
                                            label = { Text(m.label) }
                                        )
                                    }
                                }

                                LiveQrAndFaceScannerView(
                                    mode = scanMode,
                                    useFrontCamera = useFrontCam,
                                    onQrScanned = { raw ->
                                        val now = System.currentTimeMillis()
                                        if (now - lastScanMillis < 2400L) return@LiveQrAndFaceScannerView
                                        val parsed = StudentQrPayload.decode(raw) ?: return@LiveQrAndFaceScannerView
                                        val matched = StudentQrPayload.matchStudent(parsed, schoolOps.masterStudents)
                                        lastScanMillis = now
                                        if (matched == null) {
                                            statusBanner = "QR terbaca (${parsed.name.ifBlank { parsed.nis }}), namun belum ada di Buku Induk."
                                            return@LiveQrAndFaceScannerView
                                        }
                                        if (scanMode == CameraScanMode.DUAL_QR_FACE) {
                                            if (matched.faceTemplateJson.isBlank()) {
                                                recordStudentAttendance(matched, "QR", "QR Valid (Wajah belum terdaftar)")
                                                pendingDualQrStudent = null
                                            } else {
                                                pendingDualQrStudent = matched
                                                useFrontCam = true
                                                statusBanner = "QR ${matched.name} cocok! Langkah 2: arahkan wajah untuk verifikasi ganda."
                                            }
                                        } else {
                                            recordStudentAttendance(matched, "QR", "QR Valid")
                                        }
                                    },
                                    onFaceVector = { vec, _, hint, isLiveReady ->
                                        if (!isLiveReady) return@LiveQrAndFaceScannerView
                                        val now = System.currentTimeMillis()
                                        if (now - lastScanMillis < 2600L) return@LiveQrAndFaceScannerView
                                        if (scanMode == CameraScanMode.DUAL_QR_FACE) {
                                            val target = pendingDualQrStudent ?: return@LiveQrAndFaceScannerView
                                            val tpl = FaceSignatureMatcher.decodeTemplate(target.faceTemplateJson) ?: return@LiveQrAndFaceScannerView
                                            val score = FaceSignatureMatcher.similarity(vec, tpl)
                                            if (score >= FaceSignatureMatcher.DEFAULT_MATCH_THRESHOLD) {
                                                lastScanMillis = now
                                                pendingDualQrStudent = null
                                                recordStudentAttendance(target, "QR+WAJAH", "QR + Wajah ${(score * 100).toInt()}%")
                                            } else {
                                                statusBanner = "Verifikasi wajah ${target.name}: ${(score * 100).toInt()}% (tahan lurus)."
                                            }
                                        } else if (scanMode == CameraScanMode.FACE_ONLY) {
                                            val match = FaceSignatureMatcher.findBestMatch(vec, schoolOps.masterStudents)
                                            if (match != null) {
                                                lastScanMillis = now
                                                recordStudentAttendance(
                                                    match.first,
                                                    "WAJAH",
                                                    "Wajah cocok ${(match.second * 100).toInt()}%"
                                                )
                                            } else {
                                                statusBanner = hint
                                            }
                                        }
                                    }
                                )

                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = statusBanner,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                lastEntryId?.let { id ->
                                    val entry = scheduleSnapshot.attendance.firstOrNull { it.id == id }
                                    if (entry != null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = { sendParentReport(entry, lastMatchedStudent) },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("qr_face_send_wa_last_btn")
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Lapor WA Ortu", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val msg = AttendanceParentWhatsApp.buildBulkDailySummary(todayIso, classFilter, todayEntries, profile)
                                                    AttendanceParentWhatsApp.sendOrShare(context, msg)
                                                },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Rekap WA Kelas", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                                if (missingStudents.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            val msg = AttendanceParentWhatsApp.buildMissingStudentsMessage(
                                                dateIso = todayIso,
                                                schoolStartHm = portalSnapshot.schoolStartTimeHm,
                                                classFilter = classFilter,
                                                missingStudents = missingStudents,
                                                profile = profile
                                            )
                                            AttendanceParentWhatsApp.sendOrShare(context, msg)
                                        },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("qr_face_wa_missing_btn")
                                    ) {
                                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("WA Belum Hadir (${missingStudents.size} siswa)")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "Kehadiran Tercatat Hari Ini (${todayEntries.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    if (todayEntries.isEmpty()) {
                        item {
                            Text(
                                "Belum ada siswa yang tercatat hari ini. Pastikan siswa sudah ada di Buku Induk (tab Data Wajah / Kartu QR).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(todayEntries, key = { it.id }) { entry ->
                            val st = schoolOps.masterStudents.firstOrNull {
                                (entry.nis.isNotBlank() && it.nis == entry.nis) ||
                                    it.name.equals(entry.studentName, ignoreCase = true)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${entry.studentName} (${entry.className})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "${entry.status.label} • ${entry.checkInTime.ifBlank { "--:--" }} WIB • ${entry.verifyMethod}${if (entry.parentNotified) " • WA Terkirim ✓" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (entry.parentNotified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { sendParentReport(entry, st) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Chat,
                                            contentDescription = "Kirim WA orang tua ${entry.studentName}",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (filteredStudents.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Belum ada siswa di Buku Induk. Tambahkan siswa di menu Pusat Operasi Sekolah → Buku Induk Siswa.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredStudents, key = { it.id }) { st ->
                            val enrolled = st.faceTemplateJson.isNotBlank()
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (enrolled) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(st.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                                DocTypeBadge(text = if (enrolled) "WAJAH OK" else "BELUM")
                                            }
                                            Text(
                                                "NIS: ${st.nis.ifBlank { "-" }} • Kelas: ${st.className} • WA Ortu: ${st.parentPhone.ifBlank { "Belum diisi" }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { editingStudent = st }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit data ${st.name}")
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { enrollingStudent = st },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.Face, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (enrolled) "Perbarui Wajah" else "Daftar Wajah", maxLines = 1)
                                        }
                                        if (enrolled) {
                                            OutlinedButton(
                                                onClick = {
                                                    val updated = schoolOps.masterStudents.map {
                                                        if (it.id == st.id) it.copy(faceTemplateJson = "", faceEnrolledAtMillis = 0L) else it
                                                    }
                                                    onUpdateSchoolOps(schoolOps.copy(masterStudents = updated))
                                                    Toast.makeText(context, "Template wajah ${st.name} dihapus.", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus wajah", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Cetak Batch Kartu QR (2×4 A4) & Sebar Akses", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "Setiap kartu berisi QR Code standar scannable berisi Nama + NIS + Kelas siswa yang siap dipindai untuk absensi harian.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            val cards = filteredStudents.map { st ->
                                                PrintableIdCard(
                                                    fullName = st.name,
                                                    idLabel = "NIS / NISN",
                                                    idValue = st.nis.ifBlank { st.nisn.ifBlank { "-" } },
                                                    roleOrClass = "Kelas ${st.className}",
                                                    extraLine = profile.schoolNpsn.takeIf { it.isNotBlank() }?.let { "NPSN $it" } ?: "SIM Sekolah",
                                                    isStaff = false
                                                )
                                            }
                                            IdCardBatchPdfExporter.exportAndShare(
                                                context = context,
                                                profile = profile,
                                                schoolLogo = schoolLogo,
                                                cards = cards,
                                                title = "Kartu QR Siswa ${classFilter.ifBlank { "Semua Kelas" }}"
                                            ).onFailure {
                                                Toast.makeText(context, it.localizedMessage ?: "Gagal membuat PDF Kartu QR", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        enabled = filteredStudents.isNotEmpty(),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("export_qr_cards_pdf_btn")
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Cetak PDF Kartu QR")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val msg = buildString {
                                                appendLine("*Kartu Akses Portal Siswa — ${profile.brandedAppName()}*")
                                                appendLine("Kelas: ${classFilter.ifBlank { "Semua Kelas" }}")
                                                appendLine()
                                                filteredStudents.forEach { st ->
                                                    appendLine("• ${st.name} | NIS: ${st.nis.ifBlank { st.nisn.ifBlank { "-" } }} | Tgl Lahir: ${st.birthDateIso.ifBlank { "-" }}")
                                                }
                                                if (schoolOps.linkedSchoolCode.isNotBlank()) {
                                                    appendLine()
                                                    append("Kode Cloud Lembaga: *${schoolOps.linkedSchoolCode}*")
                                                }
                                            }
                                            AttendanceParentWhatsApp.sendOrShare(context, msg)
                                        },
                                        enabled = filteredStudents.isNotEmpty(),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("WA Rekap Akses")
                                    }
                                }
                            }
                        }
                    }

                    items(filteredStudents, key = { it.id }) { st ->
                        val payload = remember(st, profile.schoolNpsn) { StudentQrPayload.encode(st, profile.schoolNpsn) }
                        val thumb = remember(payload) { QrCodeGenerator.encodeToBitmap(payload, sizePx = 160) }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { previewQrStudent = st }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(color = Color.White, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(56.dp)) {
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb.asImageBitmap(),
                                            contentDescription = "QR ${st.name}",
                                            modifier = Modifier.fillMaxSize().padding(3.dp)
                                        )
                                    } else {
                                        Icon(Icons.Filled.Badge, contentDescription = null)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(st.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("NIS: ${st.nis.ifBlank { st.nisn.ifBlank { "-" } }} • ${st.className}", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        if (st.faceTemplateJson.isNotBlank()) "Wajah terdaftar ✓ • Ketuk untuk perbesar QR" else "Ketuk untuk perbesar QR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val msg = AttendanceParentWhatsApp.buildAccessCardMessage(st, schoolOps.linkedSchoolCode, profile)
                                        AttendanceParentWhatsApp.sendOrShare(context, msg, st.parentPhone)
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Kirim WA kartu akses ${st.name}", tint = MaterialTheme.colorScheme.primary)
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
