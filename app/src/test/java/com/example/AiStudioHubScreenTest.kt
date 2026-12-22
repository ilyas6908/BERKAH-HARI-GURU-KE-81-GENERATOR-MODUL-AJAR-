package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.model.AiStudioTab
import com.example.data.model.AssistantRole
import com.example.data.model.IllustrationStyle
import com.example.data.model.LkpdTemplateDefaults
import com.example.data.model.LkpdTemplateStyle
import com.example.data.model.TeacherChatMessage
import com.example.data.model.TeacherProfile
import com.example.data.model.VoiceTranscriptionMode
import com.example.ui.screens.AiStudioHubScreen
import com.example.ui.theme.AjarMerdekaTheme
import com.example.ui.viewmodel.ImageGenUiState
import com.example.ui.viewmodel.IllustrationFormState
import com.example.ui.viewmodel.LkpdFormState
import com.example.ui.viewmodel.LkpdGenUiState
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.VoiceTranscribeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiStudioHubScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `ai studio switches tabs for LKPD Pro, Illustration, Teacher Chat, and Voice Dictation`() {
        var currentTab by mutableStateOf(AiStudioTab.LKPD_PRO)
        var chatInput by mutableStateOf("")
        var selectedLkpdTemplate: LkpdTemplateStyle? = null
        var generateLkpdTriggered = false
        var generateIllustrationTriggered = false
        var selectedStyle: IllustrationStyle? = null
        var selectedRole: AssistantRole? = null
        var sentChatText: String? = null
        var selectedVoiceMode: VoiceTranscriptionMode? = null

        val profile = TeacherProfile.sampleDefault("u1")
        val skeletonLkpd = LkpdTemplateDefaults.emptySkeleton()

        composeTestRule.setContent {
            AjarMerdekaTheme {
                AiStudioHubScreen(
                    selectedTab = currentTab,
                    profileState = UiState.Success(profile),
                    lkpdForm = LkpdFormState(),
                    lkpdGenState = LkpdGenUiState.Idle,
                    activeLkpd = skeletonLkpd,
                    lkpdIllustrationState = ImageGenUiState.Idle,
                    lkpdSavedDocId = null,
                    isSavingLkpd = false,
                    illustrationForm = IllustrationFormState(),
                    illustrationState = ImageGenUiState.Idle,
                    chatRole = AssistantRole.KURIKULUM_DEEP,
                    chatMessages = listOf(
                        TeacherChatMessage(id = "m1", isUser = false, roleBadge = "Kemendikdasmen", text = "Halo Guru!")
                    ),
                    chatInput = chatInput,
                    isChatStreaming = false,
                    chatError = null,
                    isRecordingAudio = false,
                    recordingAmplitude = 0f,
                    recordingSeconds = 0,
                    voiceMode = VoiceTranscriptionMode.CLEAN_TRANSCRIPT,
                    voiceState = VoiceTranscribeUiState.Idle,
                    isDictatingInline = false,
                    onSelectTab = { currentTab = it },
                    onUpdateLkpdForm = {},
                    onSelectLkpdTemplate = { selectedLkpdTemplate = it },
                    onToggleLkpdDimension = {},
                    onLoadLkpdSkeleton = {},
                    onGenerateLkpdComplete = { _, _ -> generateLkpdTriggered = true },
                    onRegenerateLkpdIllustration = {},
                    onUpdateActiveLkpd = {},
                    onSaveLkpdToCollection = {},
                    onUpdateIllustrationForm = { transform ->
                        val next = transform(IllustrationFormState())
                        selectedStyle = next.style
                    },
                    onSetReferenceImageUri = { _, _ -> },
                    onClearReferenceImage = {},
                    onGenerateIllustration = { generateIllustrationTriggered = true },
                    onEditIllustration = {},
                    onSendIllustrationToLkpd = {},
                    onSelectChatRole = { selectedRole = it },
                    onUpdateChatInput = { chatInput = it },
                    onClearChat = {},
                    onSendChatMessage = { _, override -> sentChatText = override ?: chatInput },
                    onSetVoiceMode = { selectedVoiceMode = it },
                    onStartRecording = {},
                    onStopAndTranscribe = {},
                    onTranscribePickedAudio = { _, _ -> },
                    onApplyTranscriptToChat = {},
                    onApplyTranscriptToLkpdTopic = {},
                    onApplyTranscriptToIllustration = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        // 1. LKPD Pro+ tab
        composeTestRule.onNodeWithTag("lkpd_template_eksperimen_sains").performClick()
        assertEquals(LkpdTemplateStyle.EKSPERIMEN_SAINS, selectedLkpdTemplate)
        composeTestRule.onNodeWithTag("lkpd_studio_list")
            .performScrollToNode(hasTestTag("lkpd_generate_all_button"))
        composeTestRule.onNodeWithTag("lkpd_generate_all_button").performClick()
        assertTrue(generateLkpdTriggered)

        // 2. Illustration Studio tab
        composeTestRule.onNodeWithTag("studio_tab_illustration").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("illustration_studio_list")
            .performScrollToNode(hasTestTag("illustration_style_three_d_animation"))
        composeTestRule.onNodeWithTag("illustration_style_three_d_animation").performClick()
        assertEquals(IllustrationStyle.THREE_D_ANIMATION, selectedStyle)
        composeTestRule.onNodeWithTag("illustration_studio_list")
            .performScrollToNode(hasTestTag("illustration_generate_btn"))
        composeTestRule.onNodeWithTag("illustration_generate_btn").performClick()
        assertTrue(generateIllustrationTriggered)

        // 3. Teacher Chat tab
        composeTestRule.onNodeWithTag("studio_tab_teacher_chat").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_role_pembuat_soal").performClick()
        assertEquals(AssistantRole.PEMBUAT_SOAL, selectedRole)
        composeTestRule.onNodeWithTag("chat_input_field").performTextInput("Buat 3 soal HOTS IPA")
        composeTestRule.onNodeWithTag("chat_send_btn").performClick()
        assertEquals("Buat 3 soal HOTS IPA", sentChatText)

        // 4. Voice Dictation tab
        composeTestRule.onNodeWithTag("studio_tab_voice_dictation").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("voice_mode_teaching_notes").performClick()
        assertEquals(VoiceTranscriptionMode.TEACHING_NOTES, selectedVoiceMode)
        composeTestRule.onNodeWithTag("voice_record_toggle_btn").assertIsDisplayed()
    }
}
