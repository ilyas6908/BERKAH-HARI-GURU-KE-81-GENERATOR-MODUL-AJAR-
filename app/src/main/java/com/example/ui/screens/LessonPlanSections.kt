package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LessonActivityPhase
import com.example.data.model.LessonAssessments
import com.example.data.model.LessonObjectives
import com.example.data.model.LessonPlanMarkdownFormatter
import com.example.data.model.RubricLevel
import com.example.data.model.StructuredLessonPlan
import com.example.data.model.TeacherProfile
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.MarkdownDocumentView

@Composable
fun LessonObjectivesSection(
    planTitle: String,
    objectives: LessonObjectives,
    onTitleChange: (String) -> Unit,
    onUpdateObjectives: ((LessonObjectives) -> LessonObjectives) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_section_objectives")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Komponen 1: Tujuan Pembelajaran (Objectives)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = planTitle,
                onValueChange = onTitleChange,
                label = { Text("Judul RPP+ / Modul Ajar") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_plan_title_input")
            )

            OutlinedTextField(
                value = objectives.capaianPembelajaran,
                onValueChange = { cp -> onUpdateObjectives { it.copy(capaianPembelajaran = cp) } },
                label = { Text("Capaian Pembelajaran (CP)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_cp_input")
            )

            OutlinedTextField(
                value = objectives.tujuanPembelajaran.joinToString("\n"),
                onValueChange = { raw ->
                    val items = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    onUpdateObjectives { it.copy(tujuanPembelajaran = items) }
                },
                label = { Text("Tujuan Pembelajaran (1 baris = 1 TP terukur)") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_tp_input")
            )

            OutlinedTextField(
                value = objectives.pemahamanBermakna,
                onValueChange = { pm -> onUpdateObjectives { it.copy(pemahamanBermakna = pm) } },
                label = { Text("Pemahaman Bermakna (Meaningful Learning)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_meaningful_input")
            )

            OutlinedTextField(
                value = objectives.pertanyaanPemantik.joinToString("\n"),
                onValueChange = { raw ->
                    val items = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    onUpdateObjectives { it.copy(pertanyaanPemantik = items) }
                },
                label = { Text("Pertanyaan Pemantik HOTS (1 baris = 1 pertanyaan)") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_questions_input")
            )
        }
    }
}

@Composable
fun LessonActivitiesSection(
    activities: List<LessonActivityPhase>,
    onUpdatePhase: (Int, (LessonActivityPhase) -> LessonActivityPhase) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_section_activities")
    ) {
        activities.forEachIndexed { index, phase ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_activity_phase_$index")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = phase.phaseTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        DocTypeBadge(text = phase.deepLearningFocus)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "Durasi Tahap",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        OutlinedTextField(
                            value = phase.durationMinutes,
                            onValueChange = { dur ->
                                onUpdatePhase(index) { it.copy(durationMinutes = dur) }
                            },
                            label = { Text("Alokasi Durasi") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = phase.teacherSteps.joinToString("\n"),
                        onValueChange = { raw ->
                            val steps = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            onUpdatePhase(index) { it.copy(teacherSteps = steps) }
                        },
                        label = { Text("Langkah Fasilitasi Guru (1 baris = 1 langkah)") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phase.studentActivities.joinToString("\n"),
                        onValueChange = { raw ->
                            val acts = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            onUpdatePhase(index) { it.copy(studentActivities = acts) }
                        },
                        label = { Text("Aktivitas Peserta Didik (1 baris = 1 aktivitas)") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun LessonAssessmentsSection(
    assessments: LessonAssessments,
    onUpdateAssessments: ((LessonAssessments) -> LessonAssessments) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_section_assessments")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Komponen 3: Asesmen & Rubrik KKTP",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = assessments.asesmenAwal,
                onValueChange = { v -> onUpdateAssessments { it.copy(asesmenAwal = v) } },
                label = { Text("Asesmen Awal (Diagnostik)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_assess_initial")
            )

            OutlinedTextField(
                value = assessments.asesmenFormatif,
                onValueChange = { v -> onUpdateAssessments { it.copy(asesmenFormatif = v) } },
                label = { Text("Asesmen Proses (Formatif)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_assess_formative")
            )

            OutlinedTextField(
                value = assessments.asesmenSumatif,
                onValueChange = { v -> onUpdateAssessments { it.copy(asesmenSumatif = v) } },
                label = { Text("Asesmen Akhir (Sumatif)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_assess_summative")
            )

            Text(
                text = "Rubrik Kriteria Ketercapaian Tujuan Pembelajaran (KKTP):",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            assessments.rubrikKktp.forEachIndexed { idx, rubric ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = rubric.level,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(
                            value = rubric.criteria,
                            onValueChange = { crit ->
                                val updated = assessments.rubrikKktp.toMutableList()
                                updated[idx] = RubricLevel(rubric.level, crit)
                                onUpdateAssessments { it.copy(rubrikKktp = updated) }
                            },
                            label = { Text("Deskripsi Kriteria ${rubric.level}") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            OutlinedTextField(
                value = assessments.pengayaanDanRemedial,
                onValueChange = { v -> onUpdateAssessments { it.copy(pengayaanDanRemedial = v) } },
                label = { Text("Pengayaan & Remedial") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonPreviewAndExportSection(
    plan: StructuredLessonPlan,
    profile: TeacherProfile,
    savedDocId: String?,
    isSaving: Boolean,
    onSaveToCollection: () -> Unit
) {
    val context = LocalContext.current
    val markdown = LessonPlanMarkdownFormatter.toMarkdown(plan, profile)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lesson_section_preview")
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSaveToCollection,
                enabled = !isSaving && savedDocId == null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lesson_save_collection_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Menyimpan...")
                } else {
                    Icon(
                        imageVector = if (savedDocId == null) Icons.Filled.BookmarkAdd else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (savedDocId == null) "Simpan ke Koleksi" else "Tersimpan di Koleksi")
                }
            }

            OutlinedButton(
                onClick = {
                    DocumentExporter.printLessonPlanPdf(
                        context = context,
                        plan = plan,
                        profile = profile
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lesson_print_pdf_button")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cetak / PDF")
            }

            OutlinedButton(
                onClick = {
                    DocumentExporter.shareLessonPlanPdf(
                        context = context,
                        plan = plan,
                        profile = profile
                    ).onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Gagal membuat berkas PDF",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("lesson_share_pdf_button")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ekspor File PDF")
            }

            OutlinedButton(
                onClick = {
                    DocumentExporter.copyToClipboard(context, plan.title, markdown)
                    Toast.makeText(context, "RPP+ disalin ke papan klip", Toast.LENGTH_SHORT).show()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Salin")
            }

            OutlinedButton(
                onClick = {
                    DocumentExporter.shareText(context, plan.title, markdown)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bagikan")
            }
        }

        MarkdownDocumentView(markdown = markdown)
    }
}
