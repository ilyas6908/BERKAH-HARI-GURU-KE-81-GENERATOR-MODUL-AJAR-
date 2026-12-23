package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.example.data.repository.MgmpShareRepository
import com.example.data.repository.SharedTemplateRecord
import kotlinx.coroutines.launch

@Composable
fun ShareToMgmpDialog(
    doc: TeachingDocument,
    profile: TeacherProfile,
    shareRepository: MgmpShareRepository,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var groupName by remember { mutableStateOf("MGMP/KKG ${doc.subject}") }
    var publishing by remember { mutableStateOf(false) }
    var generatedCode by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Filled.Groups, contentDescription = "Berbagi MGMP/KKG", tint = MaterialTheme.colorScheme.primary)
        },
        title = {
            Text("Bagikan ke MGMP / KKG", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Buat kode undangan unik agar rekan guru satu sekolah atau komunitas MGMP/KKG dapat menyalin perangkat \"${doc.title}\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (generatedCode == null) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Nama Komunitas MGMP / KKG") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mgmp_group_input")
                    )
                    Button(
                        onClick = {
                            publishing = true
                            errorMsg = null
                            scope.launch {
                                shareRepository.publishTemplate(doc, profile, groupName)
                                    .onSuccess { code -> generatedCode = code }
                                    .onFailure { err ->
                                        errorMsg = err.localizedMessage ?: "Gagal menerbitkan kode undangan."
                                    }
                                publishing = false
                            }
                        },
                        enabled = !publishing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mgmp_publish_button")
                    ) {
                        if (publishing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Membuat Kode...")
                        } else {
                            Text("Terbitkan Kode Undangan")
                        }
                    }
                } else {
                    val code = generatedCode!!
                    val shareMsg = shareRepository.buildShareMessage(code, doc.title, groupName, profile.schoolName)
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Kode Undangan Aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                text = code,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "ajarmerdeka://mgmp/$code",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                DocumentExporter.copyToClipboard(context, "Kode MGMP", code)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Salin Kode")
                        }
                        Button(
                            onClick = {
                                DocumentExporter.shareText(context, "Kode MGMP ${doc.title}", shareMsg)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bagikan")
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
fun ImportFromMgmpDialog(
    initialCode: String = "",
    shareRepository: MgmpShareRepository,
    onImportTemplate: (SharedTemplateRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var codeInput by remember { mutableStateOf(initialCode) }
    var loading by remember { mutableStateOf(false) }
    var foundRecord by remember { mutableStateOf<SharedTemplateRecord?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Filled.Download, contentDescription = "Impor Perangkat MGMP", tint = MaterialTheme.colorScheme.primary)
        },
        title = {
            Text("Impor dari MGMP / KKG", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Masukkan kode undangan 8–12 karakter yang dibagikan rekan guru Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase().take(12) },
                    label = { Text("Kode Undangan MGMP") },
                    placeholder = { Text("Contoh: MGMP2026AB") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mgmp_code_input")
                )
                Button(
                    onClick = {
                        loading = true
                        errorMsg = null
                        foundRecord = null
                        scope.launch {
                            shareRepository.fetchTemplate(codeInput)
                                .onSuccess { record -> foundRecord = record }
                                .onFailure { err ->
                                    errorMsg = err.localizedMessage ?: "Template tidak ditemukan."
                                }
                            loading = false
                        }
                    },
                    enabled = !loading && codeInput.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("mgmp_lookup_button")
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mencari...")
                    } else {
                        Text("Cari Template")
                    }
                }

                if (foundRecord != null) {
                    val rec = foundRecord!!
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DocTypeBadge(text = rec.safeDocType().shortLabel)
                            Text(
                                text = rec.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${rec.subject} • ${rec.phase} • Dari: ${rec.ownerName} (${rec.schoolName.ifBlank { rec.groupName }})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            if (foundRecord != null) {
                Button(
                    onClick = { onImportTemplate(foundRecord!!) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mgmp_confirm_import_button")
                ) {
                    Text("Simpan ke Koleksi")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        },
        dismissButton = {
            if (foundRecord != null) {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        }
    )
}
