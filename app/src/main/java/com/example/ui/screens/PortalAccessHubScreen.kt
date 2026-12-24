package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.School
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppPortalRole
import com.example.data.model.PortalAccessSnapshot
import com.example.data.model.PortalPinSecurity
import com.example.data.model.StudentMasterRecord
import com.example.data.model.StudentPortalMatcher
import com.example.data.model.StudentQrPayload
import com.example.data.model.TeacherProfile
import com.example.ui.components.CameraScanMode
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.FaceVerificationDialog
import com.example.ui.components.LiveQrAndFaceScannerView
import com.example.ui.components.PortalPinPadDialog
import com.example.ui.components.PoweredByFooter

@Composable
fun PortalAccessHubScreen(
    snapshot: PortalAccessSnapshot,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    masterStudents: List<StudentMasterRecord>,
    canNavigateBack: Boolean = true,
    onEnterRolePortal: (AppPortalRole) -> Unit,
    onEnterParentStudentPortal: (StudentMasterRecord) -> Unit,
    onUpdateSnapshot: (PortalAccessSnapshot) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (canNavigateBack) BackHandler { onBack() }
    val context = LocalContext.current

    var pinTargetRole by remember { mutableStateOf<AppPortalRole?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var showStudentLoginDialog by remember { mutableStateOf(false) }
    var recoveryTargetRole by remember { mutableStateOf<AppPortalRole?>(null) }
    var resetPinAfterRecovery by remember { mutableStateOf<AppPortalRole?>(null) }
    var pendingFaceVerifyStudent by remember { mutableStateOf<StudentMasterRecord?>(null) }

    pendingFaceVerifyStudent?.let { st ->
        FaceVerificationDialog(
            student = st,
            allowParentFallback = true,
            onVerified = { score ->
                val pct = (score * 100).toInt()
                val updated = snapshot.withAudit(
                    AppPortalRole.SISWA_ORTU,
                    "Verifikasi Wajah Berhasil",
                    "Wajah ${st.name} cocok ($pct%) — Portal Siswa dibuka."
                )
                onUpdateSnapshot(updated)
                pendingFaceVerifyStudent = null
                Toast.makeText(context, "Verifikasi wajah cocok ($pct%)!", Toast.LENGTH_SHORT).show()
                onEnterParentStudentPortal(st)
            },
            onContinueAsParent = {
                val updated = snapshot.withAudit(
                    AppPortalRole.SISWA_ORTU,
                    "Login Orang Tua",
                    "Akses laporan ${st.name} dilanjutkan oleh Orang Tua/Wali tanpa pindai wajah."
                )
                onUpdateSnapshot(updated)
                pendingFaceVerifyStudent = null
                onEnterParentStudentPortal(st)
            },
            onDismiss = { pendingFaceVerifyStudent = null }
        )
    }

    recoveryTargetRole?.let { role ->
        var codeInput by remember { mutableStateOf("") }
        var recError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { recoveryTargetRole = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Pemulihan PIN ${role.shortLabel}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (snapshot.hasRecoveryCode)
                            "Masukkan Kode Pemulihan Darurat (REC-XXXX-XXXX) yang dibuat Admin untuk mengatur ulang PIN."
                        else
                            "Belum ada Kode Pemulihan Darurat. Hubungi Admin Lembaga atau buat kode di Portal Admin → Atur PIN & Siswa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (snapshot.hasRecoveryCode) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it; recError = null },
                            label = { Text("Kode Pemulihan") },
                            placeholder = { Text("REC-XXXX-XXXX") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("recovery_code_input")
                        )
                    }
                    if (recError != null) {
                        Text(recError.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                if (snapshot.hasRecoveryCode) {
                    Button(
                        onClick = {
                            val ok = PortalPinSecurity.verifyRecoveryCode(
                                codeInput,
                                snapshot.recoverySaltHex,
                                snapshot.recoveryCodeHashHex
                            )
                            if (ok) {
                                recoveryTargetRole = null
                                resetPinAfterRecovery = role
                            } else {
                                recError = "Kode pemulihan tidak cocok."
                            }
                        },
                        modifier = Modifier.testTag("recovery_code_verify_btn")
                    ) { Text("Verifikasi & Reset PIN") }
                }
            },
            dismissButton = { TextButton(onClick = { recoveryTargetRole = null }) { Text("Batal") } }
        )
    }

    resetPinAfterRecovery?.let { role ->
        PortalPinPadDialog(
            title = "Reset PIN ${role.shortLabel}",
            subtitle = "Kode pemulihan valid. Buat PIN baru 4–6 digit untuk ${role.title}.",
            isSetupMode = true,
            onSubmitPin = { newPin ->
                val created = PortalPinSecurity.createConfig(role, newPin, enabled = true)
                val updated = snapshot
                    .copy(
                        activeRole = role,
                        pinConfigs = snapshot.pinConfigs + (role.name to created)
                    )
                    .withAudit(role, "Reset PIN Darurat", "PIN ${role.shortLabel} direset memakai Kode Pemulihan.")
                onUpdateSnapshot(updated)
                resetPinAfterRecovery = null
                Toast.makeText(context, "PIN ${role.shortLabel} berhasil direset!", Toast.LENGTH_SHORT).show()
                onEnterRolePortal(role)
            },
            onDismiss = { resetPinAfterRecovery = null }
        )
    }

    pinTargetRole?.let { role ->
        val cfg = snapshot.pinConfigFor(role)
        val needsSetup = !cfg.isConfigured
        PortalPinPadDialog(
            title = if (needsSetup) "Buat PIN ${role.shortLabel}" else "PIN ${role.title}",
            subtitle = if (needsSetup)
                "Portal ${role.shortLabel} belum memiliki PIN. Atur PIN 4–6 digit untuk mengunci akses."
            else
                "Masukkan PIN 4–6 digit untuk masuk sebagai ${role.shortLabel}.",
            isSetupMode = needsSetup,
            errorText = pinError,
            onForgotPin = if (!needsSetup) {
                {
                    pinTargetRole = null
                    pinError = null
                    recoveryTargetRole = role
                }
            } else null,
            onSubmitPin = { entered ->
                if (needsSetup) {
                    val created = PortalPinSecurity.createConfig(role, entered, enabled = true)
                    val updated = snapshot
                        .copy(
                            activeRole = role,
                            pinConfigs = snapshot.pinConfigs + (role.name to created)
                        )
                        .withAudit(role, "Set PIN Awal", "PIN keamanan ${role.shortLabel} dibuat & portal dibuka.")
                    onUpdateSnapshot(updated)
                    pinTargetRole = null
                    pinError = null
                    Toast.makeText(context, "PIN ${role.shortLabel} tersimpan & portal aktif.", Toast.LENGTH_SHORT).show()
                    onEnterRolePortal(role)
                } else if (PortalPinSecurity.verifyPin(entered, cfg)) {
                    val updated = snapshot
                        .copy(activeRole = role)
                        .withAudit(role, "Login Portal", "Berhasil masuk ke ${role.title}.")
                    onUpdateSnapshot(updated)
                    pinTargetRole = null
                    pinError = null
                    onEnterRolePortal(role)
                } else {
                    pinError = "PIN salah. Silakan coba kembali."
                }
            },
            onDismiss = {
                pinTargetRole = null
                pinError = null
            }
        )
    }

    if (showStudentLoginDialog) {
        var nisInput by remember { mutableStateOf("") }
        var dobInput by remember { mutableStateOf("") }
        var loginError by remember { mutableStateOf<String?>(null) }
        var showQrScanner by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showStudentLoginDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Login Siswa / Orang Tua") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Masukkan NIS/NISN (atau scan Kartu QR) dan Tanggal Lahir siswa untuk membuka laporan nilai, presensi & karakter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showQrScanner) {
                        LiveQrAndFaceScannerView(
                            mode = CameraScanMode.QR_ONLY,
                            useFrontCamera = false,
                            onQrScanned = { raw ->
                                val parsed = StudentQrPayload.decode(raw)
                                if (parsed != null && parsed.nis.isNotBlank()) {
                                    nisInput = parsed.nis
                                    showQrScanner = false
                                    Toast.makeText(context, "QR terbaca: ${parsed.name.ifBlank { parsed.nis }}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    } else {
                        TextButton(
                            onClick = { showQrScanner = true },
                            modifier = Modifier.testTag("parent_login_scan_qr_btn")
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan QR Kartu Siswa")
                        }
                    }
                    OutlinedTextField(
                        value = nisInput,
                        onValueChange = { nisInput = it; loginError = null },
                        label = { Text("NIS / NISN Siswa") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("parent_login_nis_input")
                    )
                    OutlinedTextField(
                        value = dobInput,
                        onValueChange = { dobInput = it; loginError = null },
                        label = { Text("Tanggal Lahir (HH-BB-TTTT)") },
                        placeholder = { Text("Contoh: 15-08-2012") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("parent_login_dob_input")
                    )
                    if (loginError != null) {
                        Text(loginError.orEmpty(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                    if (masterStudents.none { it.birthDateIso.isNotBlank() }) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                "Belum ada data tanggal lahir siswa. Atur NIS & Tanggal Lahir di Portal Admin → Atur PIN Portal → Kredensial Siswa.",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val matched = StudentPortalMatcher.matchStudent(nisInput, dobInput, masterStudents)
                        if (matched == null) {
                            loginError = "NIS/NISN atau tanggal lahir tidak cocok dengan Buku Induk."
                        } else if (snapshot.requireFaceForStudentPortal && matched.faceTemplateJson.isNotBlank()) {
                            showStudentLoginDialog = false
                            pendingFaceVerifyStudent = matched
                        } else {
                            val updated = snapshot.withAudit(
                                AppPortalRole.SISWA_ORTU,
                                "Login Siswa/Ortu",
                                "Akses laporan atas nama ${matched.name} (${matched.className})."
                            )
                            onUpdateSnapshot(updated)
                            showStudentLoginDialog = false
                            onEnterParentStudentPortal(matched)
                        }
                    },
                    modifier = Modifier.testTag("parent_login_submit_btn")
                ) { Text("Buka Laporan") }
            },
            dismissButton = {
                TextButton(onClick = { showStudentLoginDialog = false }) { Text("Batal") }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .testTag("portal_hub_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Hero institutional portal card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (canNavigateBack) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("portal_hub_back_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                modifier = Modifier.size(52.dp)
                            ) {
                                if (schoolLogo != null) {
                                    Image(
                                        bitmap = schoolLogo.asImageBitmap(),
                                        contentDescription = "Logo Sekolah",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(3.dp)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_smpn1_gondang_logo),
                                        contentDescription = "Logo Sekolah",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(3.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                DocTypeBadge(text = "SISTEM INFORMASI MANAJEMEN")
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = profile.brandedAppName(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    text = profile.schoolHeaderLine(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                        Text(
                            text = "Pilih portal akses sesuai peran Anda di satuan pendidikan. Portal strategis dilindungi PIN keamanan terenkripsi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            items(AppPortalRole.entries, key = { it.name }) { role ->
                val cfg = snapshot.pinConfigFor(role)
                val isCurrent = snapshot.activeRole == role
                val locked = role != AppPortalRole.SISWA_ORTU && cfg.isEnabled
                val icon: ImageVector = when (role) {
                    AppPortalRole.ADMIN -> Icons.Filled.AdminPanelSettings
                    AppPortalRole.KEPALA_SEKOLAH -> Icons.Filled.VerifiedUser
                    AppPortalRole.TAS -> Icons.Filled.Badge
                    AppPortalRole.GURU -> Icons.Filled.School
                    AppPortalRole.SISWA_ORTU -> Icons.Filled.FamilyRestroom
                }
                val accentContainer = when (role) {
                    AppPortalRole.ADMIN -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    AppPortalRole.KEPALA_SEKOLAH -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    AppPortalRole.TAS -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                    AppPortalRole.GURU -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    AppPortalRole.SISWA_ORTU -> MaterialTheme.colorScheme.surfaceVariant
                }
                Card(
                    onClick = {
                        when {
                            role == AppPortalRole.SISWA_ORTU -> showStudentLoginDialog = true
                            cfg.isEnabled || (role.requiresPinByDefault && !cfg.isConfigured) -> {
                                pinError = null
                                pinTargetRole = role
                            }
                            else -> {
                                val updated = snapshot
                                    .copy(activeRole = role)
                                    .withAudit(role, "Pindah Portal", "Masuk ke ${role.title}.")
                                onUpdateSnapshot(updated)
                                onEnterRolePortal(role)
                            }
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (isCurrent) 2.dp else 1.dp,
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("portal_card_${role.name}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accentContainer,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = role.title, modifier = Modifier.size(26.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(role.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                if (isCurrent) {
                                    Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(999.dp)) {
                                        Text("Aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Text(role.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    imageVector = when {
                                        role == AppPortalRole.SISWA_ORTU -> Icons.Filled.Lock
                                        locked -> Icons.Filled.Lock
                                        else -> Icons.Filled.LockOpen
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = if (locked || role == AppPortalRole.SISWA_ORTU) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = when {
                                        role == AppPortalRole.SISWA_ORTU -> "Login: NIS/NISN + Tanggal Lahir"
                                        !cfg.isConfigured && role.requiresPinByDefault -> "Belum ada PIN — ketuk untuk buat"
                                        cfg.isEnabled -> "Dilindungi PIN"
                                        else -> "Akses langsung"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (locked || role == AppPortalRole.SISWA_ORTU) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Buka ${role.title}")
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        val md = buildString {
                            appendLine("# PANDUAN CEPAT OPERASIONAL PER PERAN")
                            appendLine("**Lembaga:** ${profile.schoolName.ifBlank { "SIM Sekolah" }} • **TA:** ${profile.academicYear}")
                            appendLine()
                            appendLine("## 1. Admin Lembaga")
                            appendLine("- Atur PIN SHA-256 tiap portal & simpan Kode Pemulihan Darurat.")
                            appendLine("- Kelola **Auto-Lock idle** (5/15/30 menit), Kode Lembaga Cloud, Audit Log, dan Tutup Tahun Pelajaran.")
                            appendLine()
                            appendLine("## 2. Kepala Sekolah")
                            appendLine("- Pantau Dasbor Eksekutif (GTK, Siswa, Kas BOS, Presensi, Nilai KKTP).")
                            appendLine("- Cetak **Laporan Bulanan Pimpinan (PDF)** ber-QR verifikasi dan Bundel Supervisi.")
                            appendLine()
                            appendLine("## 3. TAS / Tata Usaha")
                            appendLine("- Kelola Buku Induk Siswa, Direktori GTK, Surat TU & E-Disposisi, Sarpras, Keuangan BOS, dan Kartu QR A4.")
                            appendLine()
                            appendLine("## 4. Guru & Wali Kelas / Waka Akademik")
                            appendLine("- Susun RPP+, LKPD, Buku Nilai KKTP, Koreksi LJK, CBT, & Presensi Wajah/QR.")
                            appendLine("- Di **Waka Akademik**: atur preset bel (Normal/Jumat/Ramadan), jalankan **Auto-Solver**, ekspor SK JTM PDF, aktifkan **Alarm Jam Mengajar**, & sinkron Cloud/Antrean Offline.")
                            appendLine()
                            appendLine("## 5. Siswa & Orang Tua")
                            appendLine("- Login memakai **NIS/NISN + Tanggal Lahir** (opsional verifikasi wajah lokal di perangkat).")
                            appendLine("- Lihat nilai, presensi, 7 kebiasaan, pengumuman, dan ajukan izin/sakit online.")
                        }
                        DocumentExporter.printMarkdownDocumentPdf(
                            context = context,
                            title = "Panduan Cepat SIM Sekolah (5 Peran)",
                            docTypeLabel = "Panduan Operasional",
                            metadataRows = listOf("Sekolah" to profile.schoolName.ifBlank { "SIM Sekolah" }, "Versi" to "v2.7.0"),
                            markdown = md,
                            profile = profile
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("portal_role_guide_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Panduan Cepat per Peran (PDF)")
                }
            }
            item { PoweredByFooter() }
        }
    }
}
