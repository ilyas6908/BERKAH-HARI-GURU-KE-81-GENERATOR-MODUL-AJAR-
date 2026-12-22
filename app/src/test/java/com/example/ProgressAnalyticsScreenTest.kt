package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.analytics.DraftProgressItem
import com.example.data.model.DocType
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.example.ui.screens.ProgressAnalyticsScreen
import com.example.ui.theme.AjarMerdekaTheme
import com.example.ui.viewmodel.UiState
import com.google.firebase.Timestamp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProgressAnalyticsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `progress dashboard renders KPIs, interactive chart modes, range filters, and draft continuation`() {
        val fixedNow = 1_795_600_000_000L
        var backClicked = false
        var continuedRpp = false
        var continuedLkpd = false

        val docs = listOf(
            TeachingDocument(
                id = "doc-rpp-1",
                docType = DocType.MODUL_AJAR.name,
                title = "Modul Ajar Ekosistem",
                subject = "IPA",
                createdAt = Timestamp(fixedNow / 1000L, 0),
                starred = true
            ),
            TeachingDocument(
                id = "doc-lkpd-1",
                docType = DocType.LKPD.name,
                title = "LKPD Siklus Air",
                subject = "IPA",
                createdAt = Timestamp((fixedNow - 86_400_000L) / 1000L, 0)
            )
        )
        val drafts = listOf(
            DraftProgressItem(
                id = "draft_rpp",
                docType = DocType.MODUL_AJAR,
                title = "Draf RPP Fotosintesis",
                subject = "IPA",
                updatedAtMillis = fixedNow,
                sourceLabel = "Studio RPP+"
            )
        )

        composeTestRule.setContent {
            AjarMerdekaTheme {
                ProgressAnalyticsScreen(
                    docsState = UiState.Success(docs),
                    profileState = UiState.Success(TeacherProfile.sampleDefault("u1")),
                    activeDrafts = drafts,
                    onBack = { backClicked = true },
                    onNavigateToLessonPlan = { continuedRpp = true },
                    onNavigateToLkpdStudio = { continuedLkpd = true },
                    onNavigateToGenerator = {},
                    onNavigateToCollection = {},
                    nowMillis = fixedNow
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Dashboard Progres & Analitik").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_plans_created").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_drafts").assertIsDisplayed()

        composeTestRule.onNodeWithTag("progress_analytics_list")
            .performScrollToNode(hasTestTag("progress_chart_card"))
        composeTestRule.onNodeWithTag("progress_chart_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("progress_time_chart_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chart_inspector_banner").assertIsDisplayed()

        // Switch chart style to Line Chart and range to 4 Weeks
        composeTestRule.onNodeWithTag("chart_mode_line").performClick()
        composeTestRule.onNodeWithTag("progress_analytics_list")
            .performScrollToNode(hasTestTag("range_chip_four_weeks"))
        composeTestRule.onNodeWithTag("range_chip_four_weeks").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("progress_analytics_list")
            .performScrollToNode(hasTestTag("progress_chart_card"))
        composeTestRule.onNodeWithTag("bucket_chip_0").performClick()

        // Scroll to active drafts and continue RPP draft
        composeTestRule.onNodeWithTag("progress_analytics_list")
            .performScrollToNode(hasTestTag("continue_draft_draft_rpp"))
        composeTestRule.onNodeWithTag("continue_draft_draft_rpp").performClick()
        assertTrue(continuedRpp)

        // Back button triggers onBack
        composeTestRule.onNodeWithTag("progress_analytics_list")
            .performScrollToNode(hasTestTag("progress_back_button"))
        composeTestRule.onNodeWithTag("progress_back_button").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun `progress dashboard shows honest empty state when no docs or drafts exist`() {
        var openedLessonPlan = false
        var openedLkpd = false

        composeTestRule.setContent {
            AjarMerdekaTheme {
                ProgressAnalyticsScreen(
                    docsState = UiState.Success(emptyList()),
                    profileState = UiState.Success(TeacherProfile.sampleDefault("u1")),
                    activeDrafts = emptyList(),
                    onBack = {},
                    onNavigateToLessonPlan = { openedLessonPlan = true },
                    onNavigateToLkpdStudio = { openedLkpd = true },
                    onNavigateToGenerator = {},
                    onNavigateToCollection = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("progress_analytics_list")
            .performScrollToNode(hasTestTag("empty_progress_card"))
        composeTestRule.onNodeWithText("Belum Ada Data RPP+ atau LKPD").assertIsDisplayed()
        composeTestRule.onNodeWithText("Buat RPP+ Baru").performClick()
        assertTrue(openedLessonPlan)
        composeTestRule.onNodeWithText("Buat LKPD Pro+").performClick()
        assertTrue(openedLkpd)
    }
}
