package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DocType
import com.example.data.model.KkaActivityCatalog
import com.example.data.model.KkaMode
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KkaStudioScreen(
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onSaveToCollection: (TeachingDocument) -> Unit,
    onCustomizeInGenerator: (subject: String, topic: String, phase: String, notes: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var phaseFilter by remember { mutableStateOf("Semua") }
    var modeFilter by remember { mutableStateOf<KkaMode?>(null) }
    var expandedId by remember { mutableStateOf<String?>(KkaActivityCatalog.templates.firstOrNull()?.id) }

    val filtered = remember(phaseFilter, modeFilter) {
        KkaActivityCatalog.templates.filter { tpl ->
            (phaseFilter == "Semua" || tpl.phase.equals(phaseFilter, ignoreCase = true)) &&
                (modeFilter == null || tpl.mode == modeFilter)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Studio Aktivitas KKA",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Koding & Kecerdasan Artifisial (Unplugged & Plugged) • Kepmendikdasmen No. 127/P/2025",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.schoolName} • Rubrik Etika AI & Template Siap Cetak",
                    customLogo = schoolLogo
                )
            }

            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Filter Fase:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Semua", "Fase C", "Fase D", "Fase E–F").forEach { ph ->
                                FilterChip(selected = phaseFilter == ph, onClick = { phaseFilter = ph }, label = { Text(ph) })
                            }
                        }
                        Text("Mode Pembelajaran:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = modeFilter == null, onClick = { modeFilter = null }, label = { Text("Semua") })
                            KkaMode.entries.forEach { m ->
                                FilterChip(
                                    selected = modeFilter == m,
                                    onClick = { modeFilter = if (modeFilter == m) null else m },
                                    label = { Text(if (m == KkaMode.UNPLUGGED) "Unplugged" else "Plugged") }
                                )
                            }
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { tpl ->
                val isExpanded = expandedId == tpl.id
                val md = remember(tpl, profile) { tpl.buildMarkdown(profile) }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (isExpanded) 0.45f else 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (tpl.mode == KkaMode.UNPLUGGED) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (tpl.mode == KkaMode.UNPLUGGED) Icons.Filled.Code else Icons.Filled.Psychology,
                                        contentDescription = null,
                                        tint = if (tpl.mode == KkaMode.UNPLUGGED) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    DocTypeBadge(text = "${tpl.phase} • ${if (tpl.mode == KkaMode.UNPLUGGED) "Unplugged" else "Plugged"}")
                                    DocTypeBadge(text = tpl.duration)
                                }
                            }
                            IconButton(
                                onClick = { expandedId = if (isExpanded) null else tpl.id },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (isExpanded) "Tutup detail" else "Buka detail"
                                )
                            }
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Tujuan:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                tpl.objectives.forEachIndexed { idx, obj ->
                                    Text("${idx + 1}. $obj", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Alat & Bahan:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(tpl.toolsNeeded.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                                Text("Langkah Inti:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                tpl.steps.forEachIndexed { idx, step ->
                                    Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Fokus Etika AI:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(tpl.ethicsFocus, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            DocumentExporter.printMarkdownDocumentPdf(
                                                context = context,
                                                title = "Aktivitas KKA: ${tpl.title}",
                                                docTypeLabel = "LKPD KKA (Kepmendikdasmen 127/2025)",
                                                metadataRows = listOf("Fase" to tpl.phase, "Mode" to tpl.mode.label, "Durasi" to tpl.duration),
                                                markdown = md,
                                                profile = profile
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("PDF")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            DocumentExporter.exportMarkdownDocx(
                                                context = context,
                                                title = "Aktivitas KKA ${tpl.title}",
                                                docTypeLabel = "LKPD KKA",
                                                metadataRows = listOf("Fase" to tpl.phase, "Mode" to tpl.mode.label),
                                                markdown = md,
                                                profile = profile
                                            ).onFailure {
                                                Toast.makeText(context, it.localizedMessage ?: "Gagal ekspor Word", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Word")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onSaveToCollection(
                                                TeachingDocument(
                                                    userId = profile.userId,
                                                    docType = DocType.LKPD.name,
                                                    title = "KKA: ${tpl.title}".take(180),
                                                    educationLevel = when (tpl.phase) { "Fase C" -> "SD/MI"; "Fase D" -> "SMP/MTs"; else -> "SMA/SMK/MA" },
                                                    phase = tpl.phase,
                                                    grade = tpl.gradeSuggestion,
                                                    subject = "Koding & Kecerdasan Artifisial (KKA)",
                                                    topic = tpl.title,
                                                    duration = tpl.duration,
                                                    pedagogicalModel = tpl.mode.label,
                                                    deepLearningPrinciples = listOf("Berkesadaran (Mindful)", "Bermakna (Meaningful)", "Menggembirakan (Joyful)"),
                                                    graduateDimensions = listOf("Penalaran Kritis", "Kreativitas", "Kolaborasi"),
                                                    contentMarkdown = md
                                                )
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Simpan")
                                    }
                                    Button(
                                        onClick = {
                                            onCustomizeInGenerator(
                                                "Koding & Kecerdasan Artifisial (KKA)",
                                                tpl.title,
                                                tpl.phase,
                                                "Adaptasi aktivitas ${tpl.mode.label} (Kepmendikdasmen No. 127/P/2025): ${tpl.ethicsFocus}"
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("kka_customize_ai_${tpl.id}")
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Kembangkan AI")
                                    }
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
