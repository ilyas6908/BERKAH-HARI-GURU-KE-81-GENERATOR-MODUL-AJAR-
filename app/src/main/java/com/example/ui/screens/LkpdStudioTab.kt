package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DeepLearningCatalog
import com.example.data.model.LkpdMarkdownFormatter
import com.example.data.model.LkpdTemplateStyle
import com.example.data.model.StructuredLkpd
import com.example.data.model.TeacherProfile
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.viewmodel.ImageGenUiState
import com.example.ui.viewmodel.LkpdFormState
import com.example.ui.viewmodel.LkpdGenUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LkpdStudioTab(
    formState: LkpdFormState,
    genState: LkpdGenUiState,
    activeLkpd: StructuredLkpd,
    illustrationState: ImageGenUiState,
    profile: TeacherProfile,
    savedDocId: String?,
    isSaving: Boolean,
    isRecordingAudio: Boolean,
    isDictatingInline: Boolean,
    onUpdateForm: ((LkpdFormState) -> LkpdFormState) -> Unit,
    onSelectTemplate: (LkpdTemplateStyle) -> Unit,
    onToggleDimension: (String) -> Unit,
    onLoadSkeleton: () -> Unit,
    onGenerateComplete: (Boolean) -> Unit,
    onRegenerateIllustration: () -> Unit,
    onUpdateActiveLkpd: ((StructuredLkpd) -> StructuredLkpd) -> Unit,
    onSaveToCollection: () -> Unit,
    onToggleVoiceMic: () -> Unit
) {
    val context = LocalContext.current
    val isBusy = genState is LkpdGenUiState.LoadingText || genState is LkpdGenUiState.LoadingIllustration
    val currentBitmap: Bitmap? = (illustrationState as? ImageGenUiState.Success)?.bitmap

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .testTag("lkpd_studio_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DocTypeBadge(text = "LKPD PRO+ BERGAMBAR")
                            Text(
                                text = "Tema & Animasi AI",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = "1. Pilih Gaya Desain LKPD",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LkpdTemplateStyle.entries.forEach { style ->
                                val selected = formState.templateStyle == style
                                Surface(
                                    onClick = { onSelectTemplate(style) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lkpd_template_${style.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                DocTypeBadge(text = style.badge)
                                                Text(
                                                    text = style.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = style.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Template Dipilih",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "2. Materi & Tema Ilustrasi LKPD",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DeepLearningCatalog.phasePresets.forEachIndexed { idx, preset ->
                                FilterChip(
                                    selected = formState.selectedPresetIndex == idx,
                                    onClick = {
                                        onUpdateForm {
                                            it.copy(
                                                selectedPresetIndex = idx,
                                                grade = preset.sampleGrades.first()
                                            )
                                        }
                                    },
                                    label = { Text("${preset.level} • ${preset.phase}") }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = formState.subject,
                                onValueChange = { v -> onUpdateForm { it.copy(subject = v) } },
                                label = { Text("Mata Pelajaran") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lkpd_subject_input")
                            )
                            OutlinedTextField(
                                value = formState.grade,
                                onValueChange = { v -> onUpdateForm { it.copy(grade = v) } },
                                label = { Text("Kelas") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = formState.topic,
                            onValueChange = { v -> onUpdateForm { it.copy(topic = v) } },
                            label = { Text("Tema / Materi Pokok LKPD (bisa dikte suara)") },
                            minLines = 2,
                            maxLines = 3,
                            trailingIcon = {
                                IconButton(
                                    onClick = onToggleVoiceMic,
                                    enabled = !isDictatingInline,
                                    modifier = Modifier.testTag("lkpd_voice_mic_btn")
                                ) {
                                    if (isDictatingInline) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = if (isRecordingAudio) Icons.Filled.Stop else Icons.Filled.Mic,
                                            contentDescription = if (isRecordingAudio) "Hentikan Rekam" else "Dikte Topik",
                                            tint = if (isRecordingAudio) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lkpd_topic_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = formState.duration,
                                onValueChange = { v -> onUpdateForm { it.copy(duration = v) } },
                                label = { Text("Alokasi JP") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = formState.customVisualNote,
                                onValueChange = { v -> onUpdateForm { it.copy(customVisualNote = v) } },
                                label = { Text("Nuansa Gambar (Opsional)") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                        }

                        Text(
                            text = "Dimensi Profil Lulusan:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DeepLearningCatalog.graduateDimensions.forEach { dim ->
                                FilterChip(
                                    selected = dim in formState.selectedDimensions,
                                    onClick = { onToggleDimension(dim) },
                                    label = { Text(dim, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onGenerateComplete(true) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("lkpd_generate_all_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (genState is LkpdGenUiState.LoadingIllustration) {
                                        "Melukis Ilustrasi Animasi..."
                                    } else {
                                        "Menyusun LKPD Pro+..."
                                    }
                                )
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Buat LKPD + Gambar Animasi")
                            }
                        }

                        OutlinedButton(
                            onClick = onLoadSkeleton,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("lkpd_reset_skeleton_btn")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reset Kerangka", modifier = Modifier.size(18.dp))
                        }
                    }

                    if (genState is LkpdGenUiState.Error) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = genState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            item {
                LkpdProfessionalPreviewCard(
                    lkpd = activeLkpd,
                    illustrationState = illustrationState,
                    profile = profile,
                    savedDocId = savedDocId,
                    isSaving = isSaving,
                    onRegenerateIllustration = onRegenerateIllustration,
                    onUpdateLkpd = onUpdateActiveLkpd,
                    onSaveToCollection = onSaveToCollection,
                    onPrintPdf = {
                        DocumentExporter.printLkpdPdf(context, activeLkpd, currentBitmap, profile)
                    },
                    onSharePdf = {
                        DocumentExporter.shareLkpdPdf(context, activeLkpd, currentBitmap, profile)
                            .onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.localizedMessage ?: "Gagal membuat file PDF LKPD",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    },
                    onSaveImage = { bmp ->
                        DocumentExporter.saveBitmapToGallery(context, activeLkpd.title, bmp)
                            .onSuccess { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
                            .onFailure { err ->
                                Toast.makeText(context, err.localizedMessage ?: "Gagal menyimpan gambar", Toast.LENGTH_SHORT).show()
                            }
                    },
                    onShareImage = { bmp ->
                        DocumentExporter.shareBitmap(context, activeLkpd.title, bmp, activeLkpd.visualCaption)
                    }
                )
            }

            item {
                PoweredByFooter()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LkpdProfessionalPreviewCard(
    lkpd: StructuredLkpd,
    illustrationState: ImageGenUiState,
    profile: TeacherProfile,
    savedDocId: String?,
    isSaving: Boolean,
    onRegenerateIllustration: () -> Unit,
    onUpdateLkpd: ((StructuredLkpd) -> StructuredLkpd) -> Unit,
    onSaveToCollection: () -> Unit,
    onPrintPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onSaveImage: (Bitmap) -> Unit,
    onShareImage: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val markdown = LkpdMarkdownFormatter.toMarkdown(lkpd, profile)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lkpd_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // School Kop Header inside Worksheet
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_smpn1_gondang_logo),
                        contentDescription = "Logo ${profile.schoolName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LEMBAR KERJA PESERTA DIDIK (LKPD)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${profile.schoolName} (NPSN: ${profile.schoolNpsn})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = profile.schoolAddress,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = lkpd.title,
                onValueChange = { t -> onUpdateLkpd { it.copy(title = t) } },
                label = { Text("Judul LKPD") },
                modifier = Modifier.fillMaxWidth()
            )

            // Student Identity Worksheet Box
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Nama Siswa / Kelompok : ___________________________________",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Kelas : ${lkpd.grade}   •   Mapel : ${lkpd.subject}   •   Waktu : ${lkpd.duration}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Animated Theme Illustration Showcase
            AnimatedLkpdIllustrationSection(
                lkpd = lkpd,
                illustrationState = illustrationState,
                onRegenerateIllustration = onRegenerateIllustration,
                onSaveImage = onSaveImage,
                onShareImage = onShareImage
            )

            HorizontalDivider()

            // Tujuan & Mindful Guide
            Text(
                text = "Tujuan Pembelajaran & Petunjuk Berkesadaran",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            lkpd.learningObjectives.forEachIndexed { idx, tp ->
                Text("${idx + 1}. $tp", style = MaterialTheme.typography.bodySmall)
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Mindful Guide:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    lkpd.mindfulGuide.forEach { g ->
                        Text("• $g", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Missions 1..3
            lkpd.activities.forEachIndexed { idx, block ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lkpd_mission_$idx")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = block.stageTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            DocTypeBadge(text = block.deepLearningBadge)
                        }
                        Text(block.instructions, style = MaterialTheme.typography.bodySmall)
                        block.tasks.forEachIndexed { tIdx, task ->
                            Text(
                                text = "${tIdx + 1}. $task",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                        ) {
                            Text(
                                text = block.studentResponseHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Export / Save Action Bar
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPrintPdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("lkpd_print_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cetak PDF Bergambar")
                }

                OutlinedButton(
                    onClick = onSharePdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("lkpd_share_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ekspor File PDF")
                }

                OutlinedButton(
                    onClick = onSaveToCollection,
                    enabled = !isSaving && savedDocId == null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("lkpd_save_collection_btn")
                ) {
                    Icon(
                        imageVector = if (savedDocId == null) Icons.Filled.BookmarkAdd else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (savedDocId == null) "Simpan Koleksi" else "Tersimpan")
                }

                OutlinedButton(
                    onClick = {
                        DocumentExporter.copyToClipboard(context, lkpd.title, markdown)
                        Toast.makeText(context, "Teks LKPD disalin", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Salin")
                }

                OutlinedButton(
                    onClick = { DocumentExporter.shareText(context, lkpd.title, markdown) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan")
                }
            }
        }
    }
}

@Composable
private fun AnimatedLkpdIllustrationSection(
    lkpd: StructuredLkpd,
    illustrationState: ImageGenUiState,
    onRegenerateIllustration: () -> Unit,
    onSaveImage: (Bitmap) -> Unit,
    onShareImage: (Bitmap) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lkpd_art_anim")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.018f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lkpd_float_scale"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lkpd_illustration_frame")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Brush,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Ilustrasi Animasi Sesuai Tema",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
                OutlinedButton(
                    onClick = onRegenerateIllustration,
                    enabled = illustrationState !is ImageGenUiState.Loading,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("lkpd_regen_image_btn")
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Buat Gambar", style = MaterialTheme.typography.labelMedium)
                }
            }

            when (illustrationState) {
                is ImageGenUiState.Idle -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "Tekan \"Buat LKPD + Gambar Animasi\" atau \"Buat Gambar\" untuk melukis ilustrasi tematik (30–60 dtk).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is ImageGenUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "AI sedang melukis gambar animasi tema (30–60 dtk)...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                is ImageGenUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = illustrationState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                is ImageGenUiState.Success -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .scale(pulseScale)
                    ) {
                        Image(
                            bitmap = illustrationState.bitmap.asImageBitmap(),
                            contentDescription = lkpd.visualCaption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSaveImage(illustrationState.bitmap) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Simpan Gambar")
                        }
                        OutlinedButton(
                            onClick = { onShareImage(illustrationState.bitmap) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bagikan Gambar")
                        }
                    }
                }
            }

            Text(
                text = lkpd.visualCaption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
