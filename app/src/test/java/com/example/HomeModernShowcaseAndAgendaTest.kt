package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.example.data.agenda.AgendaEntryType
import com.example.data.agenda.CalendarAgendaItem
import com.example.data.agenda.CalendarDateUtils
import com.example.data.agenda.LocalAgendaStore
import com.example.ui.components.AvatarInitialsGeneratorCard
import com.example.ui.components.FloatingWhatsAppCta
import com.example.ui.components.InteractiveCalendarAgendaSection
import com.example.ui.theme.AjarMerdekaTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeModernShowcaseAndAgendaTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `extractInitials returns max 2 uppercase characters`() {
        assertEquals("RP", CalendarDateUtils.extractInitials("Raka Pratama"))
        assertEquals("IS", CalendarDateUtils.extractInitials("Ilyas, S.Pd."))
        assertEquals("BU", CalendarDateUtils.extractInitials("Budi"))
        assertEquals("AM", CalendarDateUtils.extractInitials("   "))
    }

    @Test
    fun `buildMonthCells produces 7-column padded grid for December 2026`() {
        val cells = CalendarDateUtils.buildMonthCells(2026, 11) // December 2026
        assertEquals(0, cells.size % 7)
        assertEquals(31, cells.filterNotNull().size)
        // Dec 1, 2026 is Tuesday (column index 2 after Sun, Mon)
        assertEquals(null, cells[0])
        assertEquals(null, cells[1])
        assertEquals(1, cells[2])
    }

    @Test
    fun `LocalAgendaStore persists and loads agenda items per user`() = runTest {
        val tempDir: File = Files.createTempDirectory("agenda_test").toFile()
        try {
            val store = LocalAgendaStore(tempDir)
            val saved = listOf(
                CalendarAgendaItem(
                    id = "a1",
                    dateIso = "2026-12-22",
                    title = "Rapat Guru",
                    note = "Ruang Aula",
                    type = AgendaEntryType.PENGUMUMAN
                )
            )
            val result = store.saveItems("teacher_1", saved)
            assertTrue(result.isSuccess)
            val loaded = store.loadItems("teacher_1")
            assertEquals(1, loaded.size)
            assertEquals("Rapat Guru", loaded[0].title)
            assertEquals(AgendaEntryType.PENGUMUMAN, loaded[0].type)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `avatar initials generator updates live when user types name`() {
        composeTestRule.setContent {
            AjarMerdekaTheme {
                AvatarInitialsGeneratorCard(defaultName = "Raka Pratama")
            }
        }
        composeTestRule.onNodeWithText("RP").assertIsDisplayed()
        composeTestRule.onNodeWithTag("avatar_name_input").performTextClearance()
        composeTestRule.onNodeWithTag("avatar_name_input").performTextInput("Subai Santoso")
        composeTestRule.onNodeWithText("SS").assertIsDisplayed()
    }

    @Test
    fun `floating whatsapp CTA shows admin 08315882350 and opens and closes greeting bubble`() {
        val url = com.example.ui.components.buildAdminWhatsAppUrl()
        assertTrue(url.startsWith("https://wa.me/628315882350?text="))
        assertEquals("08315882350", com.example.ui.components.ADMIN_WHATSAPP_DISPLAY)

        composeTestRule.setContent {
            AjarMerdekaTheme {
                FloatingWhatsAppCta()
            }
        }
        composeTestRule.onNodeWithTag("whatsapp_admin_badge").assertIsDisplayed()
        val initialLeft = composeTestRule.onNodeWithTag("whatsapp_drag_handle").fetchSemanticsNode().boundsInRoot.left
        val initialTop = composeTestRule.onNodeWithTag("whatsapp_drag_handle").fetchSemanticsNode().boundsInRoot.top

        // Drag up-left and confirm the bubble moves from its initial bottom-right position
        composeTestRule.onNodeWithTag("whatsapp_drag_handle").performTouchInput {
            swipe(
                start = center,
                end = androidx.compose.ui.geometry.Offset(center.x - 120f, center.y - 160f),
                durationMillis = 300
            )
        }
        composeTestRule.waitForIdle()
        val movedBounds = composeTestRule.onNodeWithTag("whatsapp_drag_handle").fetchSemanticsNode().boundsInRoot
        assertTrue("Expected bubble to move left", movedBounds.left < initialLeft - 20f)
        assertTrue("Expected bubble to move up", movedBounds.top < initialTop - 20f)

        composeTestRule.onNodeWithTag("whatsapp_fab_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("whatsapp_greeting_bubble").assertIsDisplayed()
        composeTestRule.onNodeWithText("08315882350").assertIsDisplayed()
        composeTestRule.onNodeWithTag("whatsapp_close_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `calendar date click opens add agenda dialog and saves entry`() {
        var addedTitle = ""
        var addedType: AgendaEntryType? = null

        composeTestRule.setContent {
            AjarMerdekaTheme {
                InteractiveCalendarAgendaSection(
                    items = emptyList(),
                    onAddItem = { _, title, _, type ->
                        addedTitle = title
                        addedType = type
                    },
                    onDeleteItem = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("calendar_day_15").performClick()
        composeTestRule.onNodeWithTag("agenda_type_chip_pengumuman").performClick()
        composeTestRule.onNodeWithTag("agenda_title_input").performTextInput("Upacara Bendera")
        composeTestRule.onNodeWithTag("save_agenda_confirm_button").performClick()

        assertEquals("Upacara Bendera", addedTitle)
        assertEquals(AgendaEntryType.PENGUMUMAN, addedType)
    }
}
