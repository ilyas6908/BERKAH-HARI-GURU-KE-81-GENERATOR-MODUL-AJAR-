package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AiStudioTab
import com.example.data.model.AssistantRole
import com.example.data.model.LkpdTemplateStyle
import com.example.data.model.StructuredLkpd
import com.example.data.model.TeacherChatMessage
import com.example.data.model.TeacherProfile
import com.example.data.model.VoiceTranscriptionMode
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.viewmodel.ImageGenUiState
import com.example.ui.viewmodel.IllustrationFormState
import com.example.ui.viewmodel.LkpdFormState
import com.example.ui.viewmodel.LkpdGenUiState
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.VoiceTranscribeUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStudioHubScreen(
    selectedTab: AiStudioTab,
    profileState: UiState<TeacherProfile>,
    // LKPD Pro+
    lkpdForm: LkpdFormState,
    lkpdGenState: LkpdGenUiState,
    activeLkpd: StructuredLkpd,
    lkpdIllustrationState: ImageGenUiState,
    lkpdSavedDocId: String?,
    isSavingLkpd: Boolean,
    // Illustration Studio
    illustrationForm: IllustrationFormState,
    illustrationState: ImageGenUiState,
    // Teacher Chat
    chatRole: AssistantRole,
    chatMessages: List<TeacherChatMessage>,
    chatInput: String,
    isChatStreaming: Boolean,
    chatError: String?,
    // Voice Dictation
    isRecordingAudio: Boolean,
    recordingAmplitude: Float,
    recordingSeconds: Int,
    voiceMode: VoiceTranscriptionMode,
    voiceState: VoiceTranscribeUiState,
    isDictatingInline: Boolean,
    // Callbacks
    onSelectTab: (AiStudioTab) -> Unit,
    onUpdateLkpdForm: ((LkpdFormState) -> LkpdFormState) -> Unit,
    onSelectLkpdTemplate: (LkpdTemplateStyle) -> Unit,
    onToggleLkpdDimension: (String) -> Unit,
    onLoadLkpdSkeleton: () -> Unit,
    onGenerateLkpdComplete: (TeacherProfile, Boolean) -> Unit,
    onRegenerateLkpdIllustration: () -> Unit,
    onUpdateActiveLkpd: ((StructuredLkpd) -> StructuredLkpd) -> Unit,
    onSaveLkpdToCollection: (TeacherProfile) -> Unit,
    onUpdateIllustrationForm: ((IllustrationFormState) -> IllustrationFormState) -> Unit,
    onSetReferenceImageUri: (Context, Uri) -> Unit,
    onClearReferenceImage: () -> Unit,
    onGenerateIllustration: () -> Unit,
    onEditIllustration: () -> Unit,
    onSendIllustrationToLkpd: () -> Unit,
    onSelectChatRole: (AssistantRole) -> Unit,
    onUpdateChatInput: (String) -> Unit,
    onClearChat: () -> Unit,
    onSendChatMessage: (TeacherProfile, String?) -> Unit,
    onSetVoiceMode: (VoiceTranscriptionMode) -> Unit,
    onStartRecording: () -> Unit,
    onStopAndTranscribe: (String?) -> Unit,
    onTranscribePickedAudio: (Context, Uri) -> Unit,
    onApplyTranscriptToChat: (String) -> Unit,
    onApplyTranscriptToLkpdTopic: (String) -> Unit,
    onApplyTranscriptToIllustration: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault()

    var pendingVoiceTarget by remember { mutableStateOf<String?>(null) }
    var micPermissionDeniedHint by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDeniedHint = false
            onStartRecording()
        } else {
            micPermissionDeniedHint = true
            pendingVoiceTarget = null
        }
    }

    fun toggleInlineMic(target: String?) {
        if (isRecordingAudio) {
            onStopAndTranscribe(pendingVoiceTarget ?: target)
            pendingVoiceTarget = null
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            pendingVoiceTarget = target
            if (hasPerm) {
                micPermissionDeniedHint = false
                onStartRecording()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            PoweredByHeaderBanner(
                subtitle = "Studio AI Guru • ${profile.schoolName}"
            )
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab.ordinal,
            modifier = Modifier.fillMaxWidth()
        ) {
            AiStudioTab.entries.forEach { tab ->
                val icon = when (tab) {
                    AiStudioTab.LKPD_PRO -> Icons.Filled.AutoAwesome
                    AiStudioTab.ILLUSTRATION -> Icons.Filled.Brush
                    AiStudioTab.TEACHER_CHAT -> Icons.AutoMirrored.Filled.Chat
                    AiStudioTab.VOICE_DICTATION -> Icons.Filled.GraphicEq
                }
                Tab(
                    selected = selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    icon = { Icon(icon, contentDescription = tab.title, modifier = Modifier.size(18.dp)) },
                    text = {
                        Text(
                            text = tab.shortLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}")
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                AiStudioTab.LKPD_PRO -> LkpdStudioTab(
                    formState = lkpdForm,
                    genState = lkpdGenState,
                    activeLkpd = activeLkpd,
                    illustrationState = lkpdIllustrationState,
                    profile = profile,
                    savedDocId = lkpdSavedDocId,
                    isSaving = isSavingLkpd,
                    isRecordingAudio = isRecordingAudio,
                    isDictatingInline = isDictatingInline,
                    onUpdateForm = onUpdateLkpdForm,
                    onSelectTemplate = onSelectLkpdTemplate,
                    onToggleDimension = onToggleLkpdDimension,
                    onLoadSkeleton = onLoadLkpdSkeleton,
                    onGenerateComplete = { withImg -> onGenerateLkpdComplete(profile, withImg) },
                    onRegenerateIllustration = onRegenerateLkpdIllustration,
                    onUpdateActiveLkpd = onUpdateActiveLkpd,
                    onSaveToCollection = { onSaveLkpdToCollection(profile) },
                    onToggleVoiceMic = { toggleInlineMic("lkpd_topic") }
                )

                AiStudioTab.ILLUSTRATION -> IllustrationStudioTab(
                    formState = illustrationForm,
                    imageState = illustrationState,
                    profile = profile,
                    isRecordingAudio = isRecordingAudio,
                    isDictatingInline = isDictatingInline,
                    onUpdateForm = onUpdateIllustrationForm,
                    onSetReferenceUri = { uri -> onSetReferenceImageUri(context, uri) },
                    onClearReference = onClearReferenceImage,
                    onGenerate = onGenerateIllustration,
                    onEdit = onEditIllustration,
                    onUseInLkpd = onSendIllustrationToLkpd,
                    onToggleVoiceMic = { toggleInlineMic("illustration") }
                )

                AiStudioTab.TEACHER_CHAT -> TeacherChatTab(
                    role = chatRole,
                    messages = chatMessages,
                    inputText = chatInput,
                    isStreaming = isChatStreaming,
                    errorMessage = chatError,
                    isRecordingAudio = isRecordingAudio,
                    isDictatingInline = isDictatingInline,
                    onSelectRole = onSelectChatRole,
                    onInputChange = onUpdateChatInput,
                    onClearChat = onClearChat,
                    onSendMessage = { override -> onSendChatMessage(profile, override) },
                    onToggleVoiceMic = { toggleInlineMic("chat") }
                )

                AiStudioTab.VOICE_DICTATION -> VoiceDictationTab(
                    isRecording = isRecordingAudio,
                    amplitudeLevel = recordingAmplitude,
                    elapsedSeconds = recordingSeconds,
                    selectedMode = voiceMode,
                    voiceState = voiceState,
                    permissionDeniedHint = micPermissionDeniedHint,
                    onSelectMode = onSetVoiceMode,
                    onToggleRecord = { toggleInlineMic(null) },
                    onPickAudioUri = { uri -> onTranscribePickedAudio(context, uri) },
                    onSendToChat = onApplyTranscriptToChat,
                    onSendToLkpd = onApplyTranscriptToLkpdTopic,
                    onSendToIllustration = onApplyTranscriptToIllustration
                )
            }
        }
    }
}
