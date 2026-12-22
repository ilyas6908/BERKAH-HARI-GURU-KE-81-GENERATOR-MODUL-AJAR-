package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.LessonPlanAiRepository
import com.example.data.ai.StructuredLessonPlanRequest
import com.example.data.model.DeepLearningCatalog
import com.example.data.model.DocType
import com.example.data.model.LessonActivityPhase
import com.example.data.model.LessonAssessments
import com.example.data.model.LessonObjectives
import com.example.data.model.LessonPlanMarkdownFormatter
import com.example.data.model.LessonPlanTemplate
import com.example.data.model.LessonPlanTemplateDefaults
import com.example.data.model.StructuredLessonPlan
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.example.data.repository.CurriculumRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

sealed interface LessonPlanGenState {
    data object Idle : LessonPlanGenState
    data object Loading : LessonPlanGenState
    data class Success(val generatedAtMillis: Long) : LessonPlanGenState
    data class Error(val message: String) : LessonPlanGenState
}

data class LessonPlanFormState(
    val template: LessonPlanTemplate = LessonPlanTemplate.KEMENDIKDASMEN_STANDARD,
    val selectedPresetIndex: Int = 4, // SMP/MTs Fase D (Kelas 7-9)
    val grade: String = "Kelas 7 / Semester 1",
    val subject: String = "IPA",
    val topic: String = "Ekosistem, Interaksi Makhluk Hidup, dan Pelestarian Lingkungan",
    val duration: String = "2 x 40 Menit (1 Pertemuan)",
    val selectedPrinciples: List<String> = DeepLearningCatalog.principles,
    val selectedDimensions: List<String> = listOf(
        "Penalaran Kritis",
        "Kreativitas",
        "Kolaborasi",
        "Komunikasi"
    ),
    val differentiationNotes: String = ""
)

class LessonPlanViewModel(
    private val repository: CurriculumRepository,
    private val aiRepository: LessonPlanAiRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _formState = MutableStateFlow(LessonPlanFormState())
    val formState: StateFlow<LessonPlanFormState> = _formState.asStateFlow()

    private val _genState = MutableStateFlow<LessonPlanGenState>(LessonPlanGenState.Idle)
    val genState: StateFlow<LessonPlanGenState> = _genState.asStateFlow()

    private val _activePlan = MutableStateFlow(LessonPlanTemplateDefaults.emptySkeleton())
    val activePlan: StateFlow<StructuredLessonPlan> = _activePlan.asStateFlow()

    private val _savedDocId = MutableStateFlow<String?>(null)
    val savedDocId: StateFlow<String?> = _savedDocId.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _draftUpdatedAtMillis = MutableStateFlow<Long?>(null)
    val draftUpdatedAtMillis: StateFlow<Long?> = _draftUpdatedAtMillis.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var generationJob: Job? = null

    fun selectTemplate(template: LessonPlanTemplate) {
        _formState.update { it.copy(template = template) }
        _activePlan.update { it.copy(template = template) }
        _savedDocId.value = null
    }

    fun updateForm(transform: (LessonPlanFormState) -> LessonPlanFormState) {
        _formState.update(transform)
    }

    fun togglePrinciple(principle: String) {
        _formState.update { current ->
            val updated = if (principle in current.selectedPrinciples) {
                if (current.selectedPrinciples.size > 1) current.selectedPrinciples - principle
                else current.selectedPrinciples
            } else {
                current.selectedPrinciples + principle
            }
            current.copy(selectedPrinciples = updated)
        }
    }

    fun toggleDimension(dimension: String) {
        _formState.update { current ->
            val updated = if (dimension in current.selectedDimensions) {
                if (current.selectedDimensions.size > 1) current.selectedDimensions - dimension
                else current.selectedDimensions
            } else {
                (current.selectedDimensions + dimension).take(8)
            }
            current.copy(selectedDimensions = updated)
        }
    }

    fun resetToTemplateSkeleton() {
        val form = _formState.value
        val preset = DeepLearningCatalog.phasePresets.getOrElse(form.selectedPresetIndex) {
            DeepLearningCatalog.phasePresets[4]
        }
        _activePlan.value = LessonPlanTemplateDefaults.emptySkeleton(
            template = form.template,
            educationLevel = preset.level,
            phase = preset.phase,
            grade = form.grade,
            subject = form.subject,
            topic = form.topic,
            duration = form.duration,
            principles = form.selectedPrinciples,
            dimensions = form.selectedDimensions
        )
        _savedDocId.value = null
        _draftUpdatedAtMillis.value = System.currentTimeMillis()
        _genState.value = LessonPlanGenState.Idle
        _messages.tryEmit("Kerangka template ${form.template.title} dimuat.")
    }

    fun generateWithAi(profile: TeacherProfile) {
        val form = _formState.value
        if (form.subject.isBlank() || form.topic.isBlank()) {
            _genState.value = LessonPlanGenState.Error("Mata pelajaran dan topik materi wajib diisi.")
            return
        }
        val preset = DeepLearningCatalog.phasePresets.getOrElse(form.selectedPresetIndex) {
            DeepLearningCatalog.phasePresets[4]
        }

        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _genState.value = LessonPlanGenState.Loading
            _savedDocId.value = null
            try {
                val request = StructuredLessonPlanRequest(
                    template = form.template,
                    educationLevel = preset.level,
                    phase = preset.phase,
                    grade = form.grade.ifBlank { preset.sampleGrades.first() },
                    subject = form.subject.trim(),
                    topic = form.topic.trim(),
                    duration = form.duration.ifBlank { "2 x 40 Menit" },
                    principles = form.selectedPrinciples,
                    dimensions = form.selectedDimensions,
                    differentiationNotes = form.differentiationNotes.trim(),
                    profile = profile
                )
                val generatedPlan = withTimeout(60_000L) {
                    aiRepository.generateStructuredLessonPlan(request)
                }
                _activePlan.value = generatedPlan
                val now = System.currentTimeMillis()
                _draftUpdatedAtMillis.value = now
                _genState.value = LessonPlanGenState.Success(now)
                _messages.tryEmit("RPP+ terstruktur berhasil disusun oleh AI.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured lesson plan generation timed out", e)
                _genState.value = LessonPlanGenState.Error(
                    "Waktu penyusunan AI melebihi 60 detik. Silakan coba lagi."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate structured lesson plan", e)
                _genState.value = LessonPlanGenState.Error(
                    e.localizedMessage ?: "Gagal menyusun RPP+ terstruktur melalui Firebase AI Logic."
                )
            }
        }
    }

    fun updatePlanTitle(title: String) {
        _activePlan.update { it.copy(title = title) }
        _savedDocId.value = null
        _draftUpdatedAtMillis.value = System.currentTimeMillis()
    }

    fun updateObjectives(transform: (LessonObjectives) -> LessonObjectives) {
        _activePlan.update { it.copy(objectives = transform(it.objectives)) }
        _savedDocId.value = null
        _draftUpdatedAtMillis.value = System.currentTimeMillis()
    }

    fun updateActivityPhase(index: Int, transform: (LessonActivityPhase) -> LessonActivityPhase) {
        _activePlan.update { current ->
            if (index !in current.activities.indices) return@update current
            val mutable = current.activities.toMutableList()
            mutable[index] = transform(mutable[index])
            current.copy(activities = mutable)
        }
        _savedDocId.value = null
        _draftUpdatedAtMillis.value = System.currentTimeMillis()
    }

    fun updateAssessments(transform: (LessonAssessments) -> LessonAssessments) {
        _activePlan.update { it.copy(assessments = transform(it.assessments)) }
        _savedDocId.value = null
        _draftUpdatedAtMillis.value = System.currentTimeMillis()
    }

    fun savePlanToCollection(profile: TeacherProfile) {
        if (_savedDocId.value != null) {
            _messages.tryEmit("RPP+ ini sudah tersimpan di Koleksi.")
            return
        }
        val plan = _activePlan.value
        val markdown = LessonPlanMarkdownFormatter.toMarkdown(plan, profile)
        val doc = TeachingDocument(
            userId = currentUserId,
            docType = DocType.MODUL_AJAR.name,
            title = plan.title.ifBlank { "RPP+ ${plan.subject}: ${plan.topic}" }.take(200),
            educationLevel = plan.educationLevel,
            phase = plan.phase,
            grade = plan.grade,
            subject = plan.subject.ifBlank { "Umum" },
            topic = plan.topic.ifBlank { plan.title }.take(200),
            duration = plan.duration,
            pedagogicalModel = plan.template.pedagogicalModel,
            deepLearningPrinciples = plan.principles,
            graduateDimensions = plan.dimensions,
            contentMarkdown = markdown,
            starred = false
        )
        viewModelScope.launch {
            _isSaving.value = true
            repository.createTeachingDoc(currentUserId, doc)
                .onSuccess { docId ->
                    _savedDocId.value = docId
                    _draftUpdatedAtMillis.value = null
                    _messages.tryEmit("RPP+ Terstruktur disimpan ke Koleksi & Cloud Firestore.")
                }
                .onFailure { err ->
                    _messages.tryEmit("Gagal menyimpan RPP+: ${err.localizedMessage ?: "Kesalahan Firestore"}")
                }
            _isSaving.value = false
        }
    }

    companion object {
        private const val TAG = "LessonPlanViewModel"
    }
}
