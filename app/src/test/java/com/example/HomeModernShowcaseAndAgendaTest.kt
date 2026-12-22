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
    fun `floating whatsapp CTA opens and closes greeting bubble`() {
        composeTestRule.setContent {
            AjarMerdekaTheme {
                FloatingWhatsAppCta()
            }
        }
        composeTestRule.onNodeWithTag("whatsapp_fab_button").performClick()
        composeTestRule.onNodeWithTag("whatsapp_greeting_bubble").assertIsDisplayed()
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
