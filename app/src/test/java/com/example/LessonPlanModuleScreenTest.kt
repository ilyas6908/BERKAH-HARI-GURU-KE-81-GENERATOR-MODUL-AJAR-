package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.LessonPlanTemplate
import com.example.data.model.LessonPlanTemplateDefaults
import com.example.data.model.TeacherProfile
import com.example.ui.screens.LessonPlanModuleScreen
import com.example.ui.theme.AjarMerdekaTheme
import com.example.ui.viewmodel.LessonPlanFormState
import com.example.ui.viewmodel.LessonPlanGenState
import com.example.ui.viewmodel.UiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LessonPlanModuleScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `lesson plan screen switches template tabs for objectives, activities, assessments, and preview`() {
        var selectedTemplate: LessonPlanTemplate? = null
        var generateClicked = false
        var saveClicked = false

        val profile = TeacherProfile.sampleDefault("u1")
        val plan = LessonPlanTemplateDefaults.emptySkeleton()

        composeTestRule.setContent {
            AjarMerdekaTheme {
                LessonPlanModuleScreen(
                    formState = LessonPlanFormState(),
                    genState = LessonPlanGenState.Idle,
                    activePlan = plan,
                    profileState = UiState.Success(profile),
                    savedDocId = null,
                    isSaving = false,
                    onSelectTemplate = { selectedTemplate = it },
                    onUpdateForm = {},
                    onTogglePrinciple = {},
                    onToggleDimension = {},
                    onResetSkeleton = {},
                    onGenerateAi = { generateClicked = true },
                    onUpdateTitle = {},
                    onUpdateObjectives = {},
                    onUpdateActivityPhase = { _, _ -> },
                    onUpdateAssessments = {},
                    onSaveToCollection = { saveClicked = true }
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("template_option_inquiry_deep").performClick()
        assertEquals(LessonPlanTemplate.INQUIRY_DEEP, selectedTemplate)

        composeTestRule.onNodeWithTag("lesson_plan_list")
            .performScrollToNode(hasTestTag("lesson_generate_ai_button"))
        composeTestRule.onNodeWithTag("lesson_generate_ai_button").performClick()
        assertTrue(generateClicked)

        composeTestRule.onNodeWithTag("lesson_plan_list")
            .performScrollToNode(hasTestTag("lesson_tab_objectives"))
        composeTestRule.onNodeWithTag("lesson_section_objectives").assertIsDisplayed()

        composeTestRule.onNodeWithTag("lesson_tab_activities").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lesson_plan_list")
            .performScrollToNode(hasTestTag("lesson_activity_phase_0"))
        composeTestRule.onNodeWithTag("lesson_activity_phase_0").assertIsDisplayed()

        composeTestRule.onNodeWithTag("lesson_plan_list")
            .performScrollToNode(hasTestTag("lesson_tab_assessments"))
        composeTestRule.onNodeWithTag("lesson_tab_assessments").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lesson_plan_list")
            .performScrollToNode(hasTestTag("lesson_section_assessments"))
        composeTestRule.onNodeWithTag("lesson_section_assessments").assertIsDisplayed()

        composeTestRule.onNodeWithTag("lesson_plan_list")
            .performScrollToNode(hasTestTag("lesson_tab_preview"))
        composeTestRule.onNodeWithTag("lesson_tab_preview").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lesson_plan_list")
            .performScrollToNode(hasTestTag("lesson_save_collection_button"))
        composeTestRule.onNodeWithTag("lesson_save_collection_button").performClick()
        assertTrue(saveClicked)
    }
}
