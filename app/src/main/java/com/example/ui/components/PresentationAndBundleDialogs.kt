package com.example.ui.components

import android.graphics.Bitmap
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.StudentHabitEntry
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.example.data.repository.GradebookSnapshot

@Composable
fun SlideDeckPreviewDialog(
    docs: List<TeachingDocument>,
    initialDoc: TeachingDocument? = null,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedDoc by remember { mutableStateOf(initialDoc ?: docs.firstOrNull()) }
    var slideIndex by remember(selectedDoc) { mutableIntStateOf(0) }
    val slides = remember(selectedDoc, profile) {
        selectedDoc?.let { SlideDeckPdfExporter.buildSlidesFromDocument(it, profile) }.orEmpty()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Slideshow, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Mode Slide Presentasi 16:9") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (docs.isEmpty()) {
                    Text(
                        text = "Belum ada dokumen di Koleksi. Buat RPP+, LKPD, atau Modul Ajar terlebih dahulu untuk dikonversi ke slide presentasi 16:9.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    if (initialDoc == null && docs.size > 1) {
                        Text("Pilih perangkat ajar:", style = MaterialTheme.typography.labelLarge)
                        docs.take(8).forEach { doc ->
                            val isSel = selectedDoc?.id == doc.id
                            Surface(
                                onClick = { selectedDoc = doc },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${doc.safeDocType().shortLabel}: ${doc.title}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    val curSlide = slides.getOrNull(slideIndex)
                    if (curSlide != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (curSlide.isCover) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = curSlide.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (curSlide.isCover) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                )
                                if (curSlide.subtitle.isNotBlank()) {
                                    Text(
                                        text = curSlide.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (curSlide.isCover) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                curSlide.bullets.take(5).forEach { b ->
                                    Text(
                                        text = "• $b",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (curSlide.isCover) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { if (slideIndex > 0) slideIndex-- },
                                enabled = slideIndex > 0,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "Slide sebelumnya")
                            }
                            Text(
                                text = "Slide ${slideIndex + 1} / ${slides.size}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            IconButton(
                                onClick = { if (slideIndex < slides.lastIndex) slideIndex++ },
                                enabled = slideIndex < slides.lastIndex,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Slide berikutnya")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedDoc != null) {
                Button(
                    onClick = {
                        SlideDeckPdfExporter.exportAndShareSlidesPdf(context, selectedDoc!!, profile, schoolLogo)
                            .onFailure {
                                Toast.makeText(context, it.localizedMessage ?: "Gagal ekspor slide", Toast.LENGTH_SHORT).show()
                            }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("export_slides_16x9_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ekspor PDF 16:9")
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
fun SupervisionBundleDialog(
    docs: List<TeachingDocument>,
    gradebook: GradebookSnapshot,
    habitEntries: List<StudentHabitEntry>,
    attendanceEntries: List<AttendanceEntryItem>,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var checkedIds by remember(docs) { mutableStateOf(docs.take(6).map { it.id }.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.FolderZip, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Bundel Supervisi Akademik") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Menggabungkan sampul resmi, daftar isi, ceklis kesiapan (Permendikdasmen 10 & 13/2025), perangkat ajar terpilih, ringkasan nilai/7 kebiasaan/presensi, dan lembar observasi kepala sekolah ke 1 berkas PDF.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Otomatis disertakan: Rekap KKTP (${gradebook.entries.size} siswa) • 7 Kebiasaan (${habitEntries.size}) • Presensi (${attendanceEntries.size})",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                if (docs.isEmpty()) {
                    Text(
                        text = "Belum ada dokumen perangkat ajar di Koleksi; bundel tetap bisa dibuat berisi sampul, ceklis, dan lembar observasi.",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text("Pilih lampiran perangkat ajar (${checkedIds.size} dipilih):", style = MaterialTheme.typography.labelLarge)
                    docs.forEach { doc ->
                        val isChecked = doc.id in checkedIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { c ->
                                    checkedIds = if (c) checkedIds + doc.id else checkedIds - doc.id
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${doc.safeDocType().shortLabel} • ${doc.subject}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = docs.filter { it.id in checkedIds }
                    SupervisionBundleExporter.exportAndShareBundlePdf(
                        context = context,
                        profile = profile,
                        selectedDocs = chosen,
                        gradebook = gradebook,
                        habitEntries = habitEntries,
                        attendanceEntries = attendanceEntries,
                        schoolLogo = schoolLogo
                    ).onSuccess {
                        onDismiss()
                    }.onFailure {
                        Toast.makeText(context, it.localizedMessage ?: "Gagal membuat bundel PDF", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("create_supervision_bundle_btn")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Buat PDF Bundel")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
