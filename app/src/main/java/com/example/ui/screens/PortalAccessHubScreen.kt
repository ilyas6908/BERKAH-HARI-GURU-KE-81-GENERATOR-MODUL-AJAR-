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
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.TeacherProfile
import com.example.ui.components.DocTypeBadge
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

        AlertDialog(
            onDismissRequest = { showStudentLoginDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Login Siswa / Orang Tua") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Masukkan NIS atau NISN dan Tanggal Lahir siswa untuk membuka laporan nilai, presensi & karakter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

            item { PoweredByFooter() }
        }
    }
}
