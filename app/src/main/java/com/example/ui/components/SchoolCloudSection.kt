package com.example.ui.components

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TeacherProfile
import com.example.data.repository.SchoolDispositionRecord
import com.example.data.repository.SchoolWorkspaceRecord

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.schoolCloudItems(
    codeInput: String,
    onCodeInputChange: (String) -> Unit,
    selectedRole: String,
    onSelectRole: (String) -> Unit,
    announcementInput: String,
    onAnnouncementChange: (String) -> Unit,
    dspTitle: String,
    onDspTitleChange: (String) -> Unit,
    dspMessage: String,
    onDspMessageChange: (String) -> Unit,
    isBusy: Boolean,
    workspace: SchoolWorkspaceRecord?,
    dispositions: List<SchoolDispositionRecord>,
    profile: TeacherProfile,
    onPublishWorkspace: () -> Unit,
    onJoinWorkspace: () -> Unit,
    onPostDisposition: () -> Unit,
    context: android.content.Context
) {
    val roles = listOf("Kepala Sekolah", "TU / Admin", "Wali Kelas", "Guru Mapel")

    item {
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DocTypeBadge(text = "CLOUD MULTI-AKUN • KODE LEMBAGA")
                Text(
                    "Hubungkan Kepala Sekolah, TU, Wali Kelas, dan Guru dalam satu ruang lembaga Cloud untuk sinkronisasi ringkasan & disposisi real-time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Peran Anda di Lembaga:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    roles.forEach { r ->
                        FilterChip(
                            selected = selectedRole == r,
                            onClick = { onSelectRole(r) },
                            label = { Text(r) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { onCodeInputChange(it.uppercase()) },
                    label = { Text("Kode Lembaga (kosongkan untuk buat kode baru)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("school_cloud_code_input")
                )
                OutlinedTextField(
                    value = announcementInput,
                    onValueChange = onAnnouncementChange,
                    label = { Text("Pengumuman / Info Lembaga (saat publikasi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onPublishWorkspace,
                        enabled = !isBusy,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("publish_school_cloud_btn")
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (codeInput.isBlank()) "Buat Ruang Cloud" else "Perbarui Cloud")
                    }
                    OutlinedButton(
                        onClick = onJoinWorkspace,
                        enabled = !isBusy && codeInput.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("join_school_cloud_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gabung / Muat")
                    }
                }
            }
        }
    }

    workspace?.let { ws ->
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("${ws.schoolName} • Kode: ${ws.schoolCode}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(
                        "NPSN: ${ws.schoolNpsn.ifBlank { "-" }} • GTK: ${ws.staffCount} • Siswa: ${ws.studentCount}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (ws.announcement.isNotBlank()) {
                        Text("Info: ${ws.announcement}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedButton(
                        onClick = {
                            val shareText = "Undangan Ruang Lembaga SIM Sekolah\nSekolah: ${ws.schoolName}\nKode Lembaga: ${ws.schoolCode}\n\nBuka SIM Sekolah → Pusat Operasi → Cloud Lembaga → masukkan kode ${ws.schoolCode}."
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Bagikan Kode Lembaga"))
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bagikan Kode")
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kirim Disposisi / Instruksi / Laporan (${selectedRole})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    OutlinedTextField(dspTitle, onDspTitleChange, label = { Text("Judul / Perihal Surat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(dspMessage, onDspMessageChange, label = { Text("Isi Disposisi / Catatan") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Button(
                        onClick = {
                            if (dspTitle.isBlank()) {
                                Toast.makeText(context, "Isi judul disposisi terlebih dahulu.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            onPostDisposition()
                        },
                        enabled = !isBusy,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("post_disposition_btn")
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kirim ke Ruang Lembaga")
                    }
                }
            }
        }

        items(dispositions, key = { it.id }) { d ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        DocTypeBadge(text = d.authorRole)
                        Text(d.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(d.message, style = MaterialTheme.typography.bodySmall)
                    Text("${d.authorName} • ${d.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
