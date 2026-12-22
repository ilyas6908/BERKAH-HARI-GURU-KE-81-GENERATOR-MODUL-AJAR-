package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DeepLearningCatalog
import com.example.data.model.LessonPlanTemplate
import com.example.data.model.StructuredLessonPlan
import com.example.data.model.TeacherProfile
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.viewmodel.LessonPlanFormState
import com.example.ui.viewmodel.LessonPlanGenState
import com.example.ui.viewmodel.UiState

private enum class LessonSectionTab(val label: String) {
    OBJECTIVES("Tujuan"),
    ACTIVITIES("Kegiatan"),
    ASSESSMENTS("Asesmen"),
    PREVIEW("Pratinjau")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LessonPlanModuleScreen(
    formState: LessonPlanFormState,
    genState: LessonPlanGenState,
    activePlan: StructuredLessonPlan,
    profileState: UiState<TeacherProfile>,
    savedDocId: String?,
    isSaving: Boolean,
    onSelectTemplate: (LessonPlanTemplate) -> Unit,
    onUpdateForm: ((LessonPlanFormState) -> LessonPlanFormState) -> Unit,
    onTogglePrinciple: (String) -> Unit,
    onToggleDimension: (String) -> Unit,
    onResetSkeleton: () -> Unit,
    onGenerateAi: (TeacherProfile) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateObjectives: ((com.example.data.model.LessonObjectives) -> com.example.data.model.LessonObjectives) -> Unit,
    onUpdateActivityPhase: (Int, (com.example.data.model.LessonActivityPhase) -> com.example.data.model.LessonActivityPhase) -> Unit,
    onUpdateAssessments: ((com.example.data.model.LessonAssessments) -> com.example.data.model.LessonAssessments) -> Unit,
    onSaveToCollection: (TeacherProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault()
    val isGenerating = genState is LessonPlanGenState.Loading
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentTab = LessonSectionTab.entries.getOrElse(selectedTabIndex) { LessonSectionTab.OBJECTIVES }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .testTag("lesson_plan_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                PoweredByHeaderBanner(
                    subtitle = "Studio RPP+ Terstruktur • ${profile.schoolName}"
                )
            }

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
                        Text(
                            text = "1. Pilih Template RPP+ Deep Learning",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LessonPlanTemplate.entries.forEach { tpl ->
                                val selected = formState.template == tpl
                                Surface(
                                    onClick = { onSelectTemplate(tpl) },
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
                                        .testTag("template_option_${tpl.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tpl.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = tpl.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Template Dipilih",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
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
                            text = "2. Parameter Kurikulum Merdeka & Deep Learning",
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
                                value = formState.grade,
                                onValueChange = { v -> onUpdateForm { it.copy(grade = v) } },
                                label = { Text("Kelas / Semester") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = formState.duration,
                                onValueChange = { v -> onUpdateForm { it.copy(duration = v) } },
                                label = { Text("Alokasi JP") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = formState.subject,
                            onValueChange = { v -> onUpdateForm { it.copy(subject = v) } },
                            label = { Text("Mata Pelajaran") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lesson_input_subject")
                        )

                        OutlinedTextField(
                            value = formState.topic,
                            onValueChange = { v -> onUpdateForm { it.copy(topic = v) } },
                            label = { Text("Topik / Materi Pokok") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lesson_input_topic")
                        )

                        Text(
                            text = "Prinsip Pembelajaran Mendalam:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DeepLearningCatalog.principles.forEach { p ->
                                FilterChip(
                                    selected = p in formState.selectedPrinciples,
                                    onClick = { onTogglePrinciple(p) },
                                    label = { Text(p) }
                                )
                            }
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

                        OutlinedTextField(
                            value = formState.differentiationNotes,
                            onValueChange = { v -> onUpdateForm { it.copy(differentiationNotes = v) } },
                            label = { Text("Catatan Diferensiasi / Konteks Kelas (Opsional)") },
                            minLines = 1,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onGenerateAi(profile) },
                            enabled = !isGenerating,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("lesson_generate_ai_button")
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Menyusun Template AI...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Susun RPP+ (AI)")
                            }
                        }

                        OutlinedButton(
                            onClick = onResetSkeleton,
                            enabled = !isGenerating,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .testTag("lesson_reset_template_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reset Kerangka", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kerangka")
                        }
                    }

                    if (genState is LessonPlanGenState.Error) {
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
                PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
                    LessonSectionTab.entries.forEachIndexed { idx, tab ->
                        val icon = when (tab) {
                            LessonSectionTab.OBJECTIVES -> Icons.Filled.Flag
                            LessonSectionTab.ACTIVITIES -> Icons.Filled.PlayCircle
                            LessonSectionTab.ASSESSMENTS -> Icons.AutoMirrored.Filled.Assignment
                            LessonSectionTab.PREVIEW -> Icons.Filled.Description
                        }
                        Tab(
                            selected = selectedTabIndex == idx,
                            onClick = { selectedTabIndex = idx },
                            text = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            icon = { Icon(icon, contentDescription = tab.label, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("lesson_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                when (currentTab) {
                    LessonSectionTab.OBJECTIVES -> LessonObjectivesSection(
                        planTitle = activePlan.title,
                        objectives = activePlan.objectives,
                        onTitleChange = onUpdateTitle,
                        onUpdateObjectives = onUpdateObjectives
                    )

                    LessonSectionTab.ACTIVITIES -> LessonActivitiesSection(
                        activities = activePlan.activities,
                        onUpdatePhase = onUpdateActivityPhase
                    )

                    LessonSectionTab.ASSESSMENTS -> LessonAssessmentsSection(
                        assessments = activePlan.assessments,
                        onUpdateAssessments = onUpdateAssessments
                    )

                    LessonSectionTab.PREVIEW -> LessonPreviewAndExportSection(
                        plan = activePlan,
                        profile = profile,
                        savedDocId = savedDocId,
                        isSaving = isSaving,
                        onSaveToCollection = { onSaveToCollection(profile) }
                    )
                }
            }

            item {
                PoweredByFooter()
            }
        }
    }
}
