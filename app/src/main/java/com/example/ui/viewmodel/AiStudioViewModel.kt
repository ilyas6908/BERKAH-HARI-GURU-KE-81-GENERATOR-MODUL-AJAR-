package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiStudioRepository
import com.example.data.ai.LkpdGenerationRequest
import com.example.data.audio.VoiceAudioRecorder
import com.example.data.model.AiStudioTab
import com.example.data.model.AssistantRole
import com.example.data.model.DeepLearningCatalog
import com.example.data.model.DocType
import com.example.data.model.IllustrationRatioPreset
import com.example.data.model.IllustrationStyle
import com.example.data.model.LkpdMarkdownFormatter
import com.example.data.model.LkpdTemplateDefaults
import com.example.data.model.LkpdTemplateStyle
import com.example.data.model.StructuredLkpd
import com.example.data.model.TeacherChatMessage
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.example.data.model.VoiceTranscriptionMode
import com.example.data.repository.CurriculumRepository
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.util.UUID

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val promptUsed: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

sealed interface VoiceTranscribeUiState {
    data object Idle : VoiceTranscribeUiState
    data object Processing : VoiceTranscribeUiState
    data class Success(val text: String, val mode: VoiceTranscriptionMode) : VoiceTranscribeUiState
    data class Error(val message: String) : VoiceTranscribeUiState
}

sealed interface LkpdGenUiState {
    data object Idle : LkpdGenUiState
    data object LoadingText : LkpdGenUiState
    data object LoadingIllustration : LkpdGenUiState
    data class Success(val generatedAtMillis: Long) : LkpdGenUiState
    data class Error(val message: String) : LkpdGenUiState
}

data class IllustrationFormState(
    val subject: String = "IPA",
    val gradeLevel: String = "SMP Kelas 7 (Fase D)",
    val promptText: String = "Siklus air lengkap dengan proses evaporasi, kondensasi awan, presipitasi hujan di pegunungan hijau Indonesia",
    val style: IllustrationStyle = IllustrationStyle.ANIMATED_CARTOON,
    val ratioPreset: IllustrationRatioPreset = IllustrationRatioPreset.WIDE_16_9,
    val editInstruction: String = "",
    val referenceBitmap: Bitmap? = null
)

data class LkpdFormState(
    val templateStyle: LkpdTemplateStyle = LkpdTemplateStyle.LITERASI_VISUAL,
    val selectedPresetIndex: Int = 4, // SMP Fase D
    val grade: String = "Kelas 7 / Semester 1",
    val subject: String = "IPA",
    val topic: String = "Siklus Air & Pelestarian Sumber Air Bersih",
    val duration: String = "2 x 40 Menit",
    val selectedDimensions: List<String> = listOf("Penalaran Kritis", "Kreativitas", "Kolaborasi"),
    val customVisualNote: String = ""
)

class AiStudioViewModel(
    private val curriculumRepository: CurriculumRepository,
    private val aiStudioRepository: AiStudioRepository,
    private val currentUserId: String
) : ViewModel() {

    private val voiceRecorder = VoiceAudioRecorder()

    private val _selectedTab = MutableStateFlow(AiStudioTab.LKPD_PRO)
    val selectedTab: StateFlow<AiStudioTab> = _selectedTab.asStateFlow()

    // --- 1. Illustration Studio State ---
    private val _illustrationForm = MutableStateFlow(IllustrationFormState())
    val illustrationForm: StateFlow<IllustrationFormState> = _illustrationForm.asStateFlow()

    private val _illustrationState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val illustrationState: StateFlow<ImageGenUiState> = _illustrationState.asStateFlow()

    // --- 2. Teacher Chat Assistant State ---
    private val _chatRole = MutableStateFlow(AssistantRole.KURIKULUM_DEEP)
    val chatRole: StateFlow<AssistantRole> = _chatRole.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<TeacherChatMessage>>(
        listOf(
            TeacherChatMessage(
                id = "welcome",
                isUser = false,
                roleBadge = AssistantRole.KURIKULUM_DEEP.badge,
                text = "Halo Bapak/Ibu Guru! Saya Asisten AI Kurikulum Merdeka & Deep Learning. Pilih peran di atas atau ketik/dikte pertanyaan seputar modul ajar, soal HOTS, diferensiasi kelas, maupun ide apersepsi."
            )
        )
    )
    val chatMessages: StateFlow<List<TeacherChatMessage>> = _chatMessages.asStateFlow()

    private val _chatInput = MutableStateFlow("")
    val chatInput: StateFlow<String> = _chatInput.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    // --- 3. Voice Dictation & Transcription State ---
    val isRecordingAudio: StateFlow<Boolean> = voiceRecorder.isRecording
    val recordingAmplitude: StateFlow<Float> = voiceRecorder.amplitudeLevel
    val recordingSeconds: StateFlow<Int> = voiceRecorder.elapsedSeconds

    private val _voiceMode = MutableStateFlow(VoiceTranscriptionMode.CLEAN_TRANSCRIPT)
    val voiceMode: StateFlow<VoiceTranscriptionMode> = _voiceMode.asStateFlow()

    private val _voiceState = MutableStateFlow<VoiceTranscribeUiState>(VoiceTranscribeUiState.Idle)
    val voiceState: StateFlow<VoiceTranscribeUiState> = _voiceState.asStateFlow()

    private val _isDictatingInline = MutableStateFlow(false)
    val isDictatingInline: StateFlow<Boolean> = _isDictatingInline.asStateFlow()

    // --- 4. Cool & Professional LKPD + Animated Illustration Studio State ---
    private val _lkpdForm = MutableStateFlow(LkpdFormState())
    val lkpdForm: StateFlow<LkpdFormState> = _lkpdForm.asStateFlow()

    private val _lkpdGenState = MutableStateFlow<LkpdGenUiState>(LkpdGenUiState.Idle)
    val lkpdGenState: StateFlow<LkpdGenUiState> = _lkpdGenState.asStateFlow()

    private val _activeLkpd = MutableStateFlow(LkpdTemplateDefaults.emptySkeleton())
    val activeLkpd: StateFlow<StructuredLkpd> = _activeLkpd.asStateFlow()

    private val _lkpdIllustrationState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val lkpdIllustrationState: StateFlow<ImageGenUiState> = _lkpdIllustrationState.asStateFlow()

    private val _lkpdSavedDocId = MutableStateFlow<String?>(null)
    val lkpdSavedDocId: StateFlow<String?> = _lkpdSavedDocId.asStateFlow()

    private val _isSavingLkpd = MutableStateFlow(false)
    val isSavingLkpd: StateFlow<Boolean> = _isSavingLkpd.asStateFlow()

    private val _lkpdDraftUpdatedAtMillis = MutableStateFlow<Long?>(null)
    val lkpdDraftUpdatedAtMillis: StateFlow<Long?> = _lkpdDraftUpdatedAtMillis.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var illustrationJob: Job? = null
    private var chatJob: Job? = null
    private var lkpdJob: Job? = null
    private var voiceJob: Job? = null

    fun selectTab(tab: AiStudioTab) {
        _selectedTab.value = tab
    }

    // ==================== ILLUSTRATION STUDIO ====================

    fun updateIllustrationForm(transform: (IllustrationFormState) -> IllustrationFormState) {
        _illustrationForm.update(transform)
    }

    fun setReferenceImageFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            }
            if (bitmap != null) {
                val scaled = downscaleBitmapIfNeeded(bitmap, 1280)
                _illustrationForm.update { it.copy(referenceBitmap = scaled) }
                _messages.tryEmit("Gambar referensi dimuat. Masukkan instruksi edit di bawah.")
            } else {
                _messages.tryEmit("Gagal membaca gambar referensi yang dipilih.")
            }
        }
    }

    fun clearReferenceImage() {
        _illustrationForm.update { it.copy(referenceBitmap = null) }
    }

    fun generateIllustration() {
        val form = _illustrationForm.value
        if (form.promptText.isBlank()) {
            _illustrationState.value = ImageGenUiState.Error("Deskripsi ilustrasi materi wajib diisi.")
            return
        }
        illustrationJob?.cancel()
        illustrationJob = viewModelScope.launch {
            _illustrationState.value = ImageGenUiState.Loading
            try {
                val bitmap = withTimeout(60_000L) {
                    aiStudioRepository.generateMaterialIllustration(
                        subject = form.subject.ifBlank { "Umum" },
                        gradeLevel = form.gradeLevel.ifBlank { "SMP" },
                        topicPrompt = form.promptText.trim(),
                        style = form.style,
                        ratioPreset = form.ratioPreset
                    )
                }
                if (bitmap != null) {
                    _illustrationState.value = ImageGenUiState.Success(bitmap, form.promptText.trim())
                    _messages.tryEmit("Ilustrasi materi berhasil dibuat oleh AI!")
                } else {
                    _illustrationState.value = ImageGenUiState.Error("Model AI tidak mengembalikan gambar.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Illustration generation timed out", e)
                _illustrationState.value = ImageGenUiState.Error(
                    "Waktu pembuatan ilustrasi melebihi 60 detik. Silakan coba lagi."
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Quota exceeded during illustration generation", e)
                _illustrationState.value = ImageGenUiState.Error(
                    "Kuota pembuatan gambar tercapai. Pastikan proyek Firebase aktif pada paket Blaze atau coba lagi nanti."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Illustration generation failed", e)
                _illustrationState.value = ImageGenUiState.Error(
                    e.localizedMessage ?: "Gagal membuat ilustrasi materi."
                )
            }
        }
    }

    fun editIllustration() {
        val form = _illustrationForm.value
        val currentSuccess = (_illustrationState.value as? ImageGenUiState.Success)?.bitmap
        val baseBitmap = form.referenceBitmap ?: currentSuccess
        if (baseBitmap == null) {
            _illustrationState.value = ImageGenUiState.Error("Pilih gambar referensi atau buat ilustrasi terlebih dahulu.")
            return
        }
        if (form.editInstruction.isBlank()) {
            _illustrationState.value = ImageGenUiState.Error("Tuliskan instruksi perubahan gambar terlebih dahulu.")
            return
        }
        illustrationJob?.cancel()
        illustrationJob = viewModelScope.launch {
            _illustrationState.value = ImageGenUiState.Loading
            try {
                val edited = withTimeout(60_000L) {
                    aiStudioRepository.editMaterialIllustration(
                        baseBitmap = downscaleBitmapIfNeeded(baseBitmap, 1280),
                        editInstruction = form.editInstruction.trim(),
                        ratioPreset = form.ratioPreset
                    )
                }
                if (edited != null) {
                    _illustrationState.value = ImageGenUiState.Success(edited, form.editInstruction.trim())
                    _messages.tryEmit("Ilustrasi materi berhasil diperbarui!")
                } else {
                    _illustrationState.value = ImageGenUiState.Error("Model AI tidak mengembalikan hasil edit gambar.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image edit timed out", e)
                _illustrationState.value = ImageGenUiState.Error("Waktu edit gambar melebihi 60 detik.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image edit failed", e)
                _illustrationState.value = ImageGenUiState.Error(
                    e.localizedMessage ?: "Gagal mengedit ilustrasi."
                )
            }
        }
    }

    fun sendGeneratedIllustrationToLkpd() {
        val success = _illustrationState.value as? ImageGenUiState.Success ?: return
        _lkpdIllustrationState.value = success
        _selectedTab.value = AiStudioTab.LKPD_PRO
        _messages.tryEmit("Ilustrasi dipasang ke Studio LKPD Pro+!")
    }

    // ==================== TEACHER CHAT ASSISTANT ====================

    fun selectChatRole(role: AssistantRole) {
        _chatRole.value = role
        _chatError.value = null
    }

    fun updateChatInput(value: String) {
        _chatInput.value = value
    }

    fun clearChatHistory() {
        chatJob?.cancel()
        _isChatStreaming.value = false
        _chatError.value = null
        val role = _chatRole.value
        _chatMessages.value = listOf(
            TeacherChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                roleBadge = role.badge,
                text = "Sesi baru dimulai (${role.title}). Silakan ajukan pertanyaan atau gunakan tombol mikrofon untuk mendikte."
            )
        )
    }

    fun sendChatMessage(profile: TeacherProfile, overrideMessage: String? = null) {
        val textToSend = (overrideMessage ?: _chatInput.value).trim()
        if (textToSend.isBlank() || _isChatStreaming.value) return

        val role = _chatRole.value
        val priorHistory = _chatMessages.value
        val userMsg = TeacherChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = textToSend
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderAiMsg = TeacherChatMessage(
            id = assistantMsgId,
            isUser = false,
            roleBadge = role.badge,
            text = "",
            isStreaming = true
        )

        if (overrideMessage == null) {
            _chatInput.value = ""
        }
        _chatError.value = null
        _chatMessages.value = priorHistory + userMsg + placeholderAiMsg
        _isChatStreaming.value = true

        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            val builder = StringBuilder()
            try {
                withTimeout(60_000L) {
                    aiStudioRepository.streamTeacherChat(
                        role = role,
                        profile = profile,
                        historyMessages = priorHistory,
                        newMessage = textToSend
                    ).collect { chunk ->
                        builder.append(chunk)
                        val partial = builder.toString()
                        _chatMessages.update { list ->
                            list.map { msg ->
                                if (msg.id == assistantMsgId) msg.copy(text = partial)
                                else msg
                            }
                        }
                    }
                }
                val finalText = builder.toString().trim()
                if (finalText.isBlank()) {
                    _chatMessages.update { list -> list.filterNot { it.id == assistantMsgId } }
                    _chatError.value = "Asisten AI tidak memberikan jawaban. Silakan coba lagi."
                } else {
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = finalText, isStreaming = false)
                            else msg
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat streaming timed out", e)
                _chatMessages.update { list ->
                    list.mapNotNull { msg ->
                        if (msg.id == assistantMsgId) {
                            if (builder.isNotBlank()) msg.copy(text = builder.toString(), isStreaming = false)
                            else null
                        } else msg
                    }
                }
                _chatError.value = "Respon Asisten AI melebihi 60 detik."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Teacher chat failed", e)
                _chatMessages.update { list -> list.filterNot { it.id == assistantMsgId } }
                _chatError.value = e.localizedMessage ?: "Gagal menghubungi Asisten Chat AI Guru."
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    // ==================== VOICE DICTATION & TRANSCRIPTION ====================

    fun setVoiceMode(mode: VoiceTranscriptionMode) {
        _voiceMode.value = mode
    }

    fun startVoiceRecording() {
        voiceRecorder.startRecording(viewModelScope)
            .onFailure { err ->
                _voiceState.value = VoiceTranscribeUiState.Error(
                    err.localizedMessage ?: "Gagal mengakses mikrofon."
                )
            }
    }

    fun stopAndTranscribeVoice(targetField: String? = null) {
        val wavBytes = voiceRecorder.stopAndBuildWav()
        if (wavBytes == null || wavBytes.size <= 44) {
            _voiceState.value = VoiceTranscribeUiState.Error("Rekaman suara terlalu singkat atau kosong.")
            return
        }
        transcribeAudioBytes(wavBytes, "audio/wav", targetField)
    }

    fun transcribePickedAudioUri(context: Context, uri: Uri) {
        voiceJob?.cancel()
        voiceJob = viewModelScope.launch {
            _voiceState.value = VoiceTranscribeUiState.Processing
            try {
                val (bytes, mime) = withContext(Dispatchers.IO) {
                    val detectedMime = context.contentResolver.getType(uri) ?: "audio/mpeg"
                    val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("File audio tidak dapat dibaca.")
                    if (raw.size > 18 * 1024 * 1024) {
                        throw IllegalArgumentException("Ukuran file audio melebihi batas 18 MB.")
                    }
                    raw to detectedMime
                }
                val mode = _voiceMode.value
                val transcript = withTimeout(60_000L) {
                    aiStudioRepository.transcribeAudio(bytes, mime, mode)
                }
                if (transcript.isNotBlank()) {
                    _voiceState.value = VoiceTranscribeUiState.Success(transcript, mode)
                    _messages.tryEmit("Audio berhasil ditranskrip oleh AI!")
                } else {
                    _voiceState.value = VoiceTranscribeUiState.Error("Tidak ada teks ucapan yang terdeteksi pada audio.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio file transcription timed out", e)
                _voiceState.value = VoiceTranscribeUiState.Error("Transkrip audio melebihi batas waktu 60 detik.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio file transcription failed", e)
                _voiceState.value = VoiceTranscribeUiState.Error(
                    e.localizedMessage ?: "Gagal mentranskrip berkas audio."
                )
            }
        }
    }

    private fun transcribeAudioBytes(
        audioBytes: ByteArray,
        mimeType: String,
        targetField: String?
    ) {
        voiceJob?.cancel()
        voiceJob = viewModelScope.launch {
            if (targetField != null) {
                _isDictatingInline.value = true
            } else {
                _voiceState.value = VoiceTranscribeUiState.Processing
            }
            try {
                val mode = if (targetField != null) VoiceTranscriptionMode.CLEAN_TRANSCRIPT else _voiceMode.value
                val transcript = withTimeout(60_000L) {
                    aiStudioRepository.transcribeAudio(audioBytes, mimeType, mode)
                }
                if (transcript.isBlank()) {
                    val msg = "Suara tidak terdeteksi dengan jelas. Silakan ucapkan lebih dekat ke mikrofon."
                    if (targetField != null) _messages.tryEmit(msg)
                    else _voiceState.value = VoiceTranscribeUiState.Error(msg)
                } else {
                    when (targetField) {
                        "chat" -> _chatInput.update { if (it.isBlank()) transcript else "$it $transcript" }
                        "illustration" -> _illustrationForm.update { it.copy(promptText = transcript) }
                        "lkpd_topic" -> _lkpdForm.update { it.copy(topic = transcript) }
                        else -> _voiceState.value = VoiceTranscribeUiState.Success(transcript, mode)
                    }
                    _messages.tryEmit("Dikte suara berhasil ditranskrip!")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice transcription timed out", e)
                val msg = "Transkrip suara melebihi 60 detik."
                if (targetField != null) _messages.tryEmit(msg)
                else _voiceState.value = VoiceTranscribeUiState.Error(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice transcription failed", e)
                val msg = e.localizedMessage ?: "Gagal mentranskrip suara."
                if (targetField != null) _messages.tryEmit(msg)
                else _voiceState.value = VoiceTranscribeUiState.Error(msg)
            } finally {
                _isDictatingInline.value = false
            }
        }
    }

    fun applyTranscriptToChat(text: String) {
        _chatInput.value = text
        _selectedTab.value = AiStudioTab.TEACHER_CHAT
    }

    fun applyTranscriptToLkpdTopic(text: String) {
        _lkpdForm.update { it.copy(topic = text.take(180)) }
        _selectedTab.value = AiStudioTab.LKPD_PRO
    }

    fun applyTranscriptToIllustration(text: String) {
        _illustrationForm.update { it.copy(promptText = text.take(300)) }
        _selectedTab.value = AiStudioTab.ILLUSTRATION
    }

    // ==================== LKPD KEREN & PROFESIONAL + GAMBAR ANIMASI ====================

    fun updateLkpdForm(transform: (LkpdFormState) -> LkpdFormState) {
        _lkpdForm.update(transform)
    }

    fun selectLkpdTemplate(style: LkpdTemplateStyle) {
        _lkpdForm.update { it.copy(templateStyle = style) }
        _activeLkpd.update { it.copy(templateStyle = style) }
        _lkpdSavedDocId.value = null
    }

    fun toggleLkpdDimension(dimension: String) {
        _lkpdForm.update { current ->
            val updated = if (dimension in current.selectedDimensions) {
                if (current.selectedDimensions.size > 1) current.selectedDimensions - dimension
                else current.selectedDimensions
            } else {
                (current.selectedDimensions + dimension).take(8)
            }
            current.copy(selectedDimensions = updated)
        }
    }

    fun loadLkpdSkeleton() {
        val form = _lkpdForm.value
        val preset = DeepLearningCatalog.phasePresets.getOrElse(form.selectedPresetIndex) {
            DeepLearningCatalog.phasePresets[4]
        }
        _activeLkpd.value = LkpdTemplateDefaults.emptySkeleton(
            style = form.templateStyle,
            educationLevel = preset.level,
            phase = preset.phase,
            grade = form.grade,
            subject = form.subject,
            topic = form.topic,
            duration = form.duration,
            dimensions = form.selectedDimensions
        )
        _lkpdSavedDocId.value = null
        _lkpdDraftUpdatedAtMillis.value = System.currentTimeMillis()
        _lkpdGenState.value = LkpdGenUiState.Idle
        _messages.tryEmit("Kerangka LKPD ${form.templateStyle.title} dimuat.")
    }

    fun generateLkpdComplete(profile: TeacherProfile, withIllustration: Boolean = true) {
        val form = _lkpdForm.value
        if (form.subject.isBlank() || form.topic.isBlank()) {
            _lkpdGenState.value = LkpdGenUiState.Error("Mata pelajaran dan topik LKPD wajib diisi.")
            return
        }
        val preset = DeepLearningCatalog.phasePresets.getOrElse(form.selectedPresetIndex) {
            DeepLearningCatalog.phasePresets[4]
        }

        lkpdJob?.cancel()
        lkpdJob = viewModelScope.launch {
            _lkpdGenState.value = LkpdGenUiState.LoadingText
            _lkpdSavedDocId.value = null
            try {
                val request = LkpdGenerationRequest(
                    templateStyle = form.templateStyle,
                    educationLevel = preset.level,
                    phase = preset.phase,
                    grade = form.grade.ifBlank { preset.sampleGrades.first() },
                    subject = form.subject.trim(),
                    topic = form.topic.trim(),
                    duration = form.duration.ifBlank { "2 x 40 Menit" },
                    dimensions = form.selectedDimensions,
                    customVisualNote = form.customVisualNote.trim(),
                    profile = profile
                )
                val structuredLkpd = withTimeout(60_000L) {
                    aiStudioRepository.generateStructuredLkpd(request)
                }
                _activeLkpd.value = structuredLkpd
                _lkpdDraftUpdatedAtMillis.value = System.currentTimeMillis()

                if (withIllustration) {
                    _lkpdGenState.value = LkpdGenUiState.LoadingIllustration
                    _lkpdIllustrationState.value = ImageGenUiState.Loading
                    try {
                        val bitmap = withTimeout(60_000L) {
                            aiStudioRepository.generateLkpdThemeIllustration(structuredLkpd.visualPromptEn)
                        }
                        if (bitmap != null) {
                            _lkpdIllustrationState.value = ImageGenUiState.Success(
                                bitmap = bitmap,
                                promptUsed = structuredLkpd.visualPromptEn
                            )
                            _messages.tryEmit("LKPD Pro+ dan Gambar Animasi bertema berhasil disusun!")
                        } else {
                            _lkpdIllustrationState.value = ImageGenUiState.Error(
                                "Teks LKPD selesai, namun model tidak mengembalikan gambar."
                            )
                        }
                    } catch (imgErr: CancellationException) {
                        throw imgErr
                    } catch (imgErr: Exception) {
                        Log.e(TAG, "LKPD illustration generation failed", imgErr)
                        _lkpdIllustrationState.value = ImageGenUiState.Error(
                            imgErr.localizedMessage ?: "Gagal membuat gambar animasi LKPD."
                        )
                    }
                } else {
                    _messages.tryEmit("Isi LKPD Pro+ berhasil disusun AI!")
                }
                _lkpdGenState.value = LkpdGenUiState.Success(System.currentTimeMillis())
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "LKPD generation timed out", e)
                _lkpdGenState.value = LkpdGenUiState.Error("Penyusunan LKPD melebihi batas waktu 60 detik.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "LKPD generation failed", e)
                _lkpdGenState.value = LkpdGenUiState.Error(
                    e.localizedMessage ?: "Gagal menyusun LKPD melalui Firebase AI Logic."
                )
            }
        }
    }

    fun regenerateLkpdIllustrationOnly() {
        val lkpd = _activeLkpd.value
        val prompt = lkpd.visualPromptEn.ifBlank {
            "${lkpd.templateStyle.visualStyleHint} for ${lkpd.topic}"
        }
        viewModelScope.launch {
            _lkpdIllustrationState.value = ImageGenUiState.Loading
            try {
                val bitmap = withTimeout(60_000L) {
                    aiStudioRepository.generateLkpdThemeIllustration(prompt)
                }
                if (bitmap != null) {
                    _lkpdIllustrationState.value = ImageGenUiState.Success(bitmap, prompt)
                    _messages.tryEmit("Gambar animasi LKPD berhasil diperbarui!")
                } else {
                    _lkpdIllustrationState.value = ImageGenUiState.Error("Model tidak mengembalikan gambar.")
                }
            } catch (e: TimeoutCancellationException) {
                _lkpdIllustrationState.value = ImageGenUiState.Error("Pembuatan gambar melebihi 60 detik.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Regenerate LKPD illustration failed", e)
                _lkpdIllustrationState.value = ImageGenUiState.Error(
                    e.localizedMessage ?: "Gagal memperbarui gambar ilustrasi LKPD."
                )
            }
        }
    }

    fun updateActiveLkpd(transform: (StructuredLkpd) -> StructuredLkpd) {
        _activeLkpd.update(transform)
        _lkpdSavedDocId.value = null
        _lkpdDraftUpdatedAtMillis.value = System.currentTimeMillis()
    }

    fun saveLkpdToCollection(profile: TeacherProfile) {
        if (_lkpdSavedDocId.value != null) {
            _messages.tryEmit("LKPD ini sudah tersimpan di Koleksi.")
            return
        }
        val lkpd = _activeLkpd.value
        val markdown = LkpdMarkdownFormatter.toMarkdown(lkpd, profile)
        val doc = TeachingDocument(
            userId = currentUserId,
            docType = DocType.LKPD.name,
            title = lkpd.title.ifBlank { "LKPD: ${lkpd.topic}" }.take(200),
            educationLevel = lkpd.educationLevel,
            phase = lkpd.phase,
            grade = lkpd.grade,
            subject = lkpd.subject.ifBlank { "Umum" },
            topic = lkpd.topic.ifBlank { lkpd.title }.take(200),
            duration = lkpd.duration,
            pedagogicalModel = lkpd.templateStyle.title,
            deepLearningPrinciples = DeepLearningCatalog.principles,
            graduateDimensions = lkpd.dimensions,
            contentMarkdown = markdown,
            starred = false
        )
        viewModelScope.launch {
            _isSavingLkpd.value = true
            curriculumRepository.createTeachingDoc(currentUserId, doc)
                .onSuccess { id ->
                    _lkpdSavedDocId.value = id
                    _lkpdDraftUpdatedAtMillis.value = null
                    _messages.tryEmit("LKPD Pro+ disimpan ke Koleksi & Cloud Firestore.")
                }
                .onFailure { err ->
                    _messages.tryEmit("Gagal menyimpan LKPD: ${err.localizedMessage ?: "Kesalahan Firestore"}")
                }
            _isSavingLkpd.value = false
        }
    }

    private fun downscaleBitmapIfNeeded(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxDim && h <= maxDim) return source
        val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    override fun onCleared() {
        voiceRecorder.release()
        super.onCleared()
    }

    companion object {
        private const val TAG = "AiStudioViewModel"
    }
}
