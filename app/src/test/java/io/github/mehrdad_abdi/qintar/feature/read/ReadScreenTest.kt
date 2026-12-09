package io.github.mehrdad_abdi.qintar.feature.read

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import io.github.mehrdad_abdi.qintar.domain.testing.DomainFixture
import io.github.mehrdad_abdi.qintar.testing.readViewModel
import io.github.mehrdad_abdi.qintar.ui.designsystem.QintarTheme
import io.github.mehrdad_abdi.qintar.ui.navigation.KhatmDetailRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.KhatmListRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.NewKhatmRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.ReaderEntry
import io.github.mehrdad_abdi.qintar.ui.navigation.ReaderRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.onNodeWithContentDescription
import io.github.mehrdad_abdi.qintar.domain.model.AyahRange
import io.github.mehrdad_abdi.qintar.domain.model.RangeMode
import io.github.mehrdad_abdi.qintar.domain.model.ReadContext
import io.github.mehrdad_abdi.qintar.domain.model.ReadMethod
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The real Read tab, driven by taps and typing, over the in-memory domain. */
@RunWith(RobolectricTestRunner::class)
class ReadScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val app = DomainFixture()
    private val navigated = ArrayList<Any>()

    /** Lazy lists compose only what is near the viewport: bring [text] there first. */
    private fun scrollTo(text: String) {
        compose.onNodeWithTag(READ_LIST_TAG).performScrollToNode(hasText(text))
    }

    private fun open() {
        val viewModel = app.readViewModel(Dispatchers.Unconfined)
        compose.setContent { QintarTheme { ReadScreen(onNavigate = { navigated += it }, viewModel = viewModel) } }
    }

    @Test
    fun `typing a place and pressing Go opens the reader there`() {
        open()
        compose.onNodeWithText("Go to…").performTextInput("2:255")
        compose.onNodeWithText("Go").performClick()

        assertEquals(listOf<Any>(ReaderRoute.browse(app.ayah(2, 255).value)), navigated)
    }

    @Test
    fun `a number out of range shows the reason and goes nowhere`() {
        open()
        compose.onNodeWithText("Go to…").performTextInput("255")
        compose.onNodeWithText("Go").performClick()

        compose.onNodeWithText("Bare ayah numbers refer to").assertDoesNotExist()
        assertTrue(navigated.isEmpty())
    }

    @Test
    fun `a typed name suggests surahs and a tap puts the name in the field`() {
        // The fixture's surahs are called "Surah 1" … "Surah 114" (real names are tested in :domain).
        open()
        compose.onNodeWithText("Go to…").performTextInput("sur")
        compose.onNodeWithTag(io.github.mehrdad_abdi.qintar.ui.common.GOTO_SUGGESTIONS_TAG).assertIsDisplayed()
        compose.onNodeWithText("2. Surah 2").performClick()
        compose.onNodeWithText("Surah 2 ").assertExists()
        assertTrue("nothing opens until Go", navigated.isEmpty())
        // The cursor is put after the name, so the ayah number typed next follows it (seen on the emulator:
        // "20" landed inside the name).
        compose.onNodeWithText("Surah 2 ").performTextInput("7")
        compose.onNodeWithText("Surah 2 7").assertExists()
    }

    @Test
    fun `the random buttons open the reader on a random ayah and on a whole random page`() {
        open()
        compose.onNodeWithText("Random ayah").performClick()
        compose.onNodeWithText("Random page").performClick()

        val (ayah, page) = navigated.map { it as ReaderRoute }
        assertEquals(ReaderEntry.RANDOM, ayah.entry)
        assertEquals(ayah.scopeFirstAyahId, ayah.scopeLastAyahId)
        assertEquals(ReaderEntry.RANDOM, page.entry)
        val pageNumber = app.index.pageOf(io.github.mehrdad_abdi.qintar.domain.model.AyahId(page.scopeFirstAyahId))
        assertEquals(app.index.pageRange(pageNumber).end.value, page.scopeLastAyahId)
    }

    @Test
    fun `the three indexes open the reader at their start`() {
        open()
        scrollTo("Surah 18")
        compose.onNodeWithText("Surah 18").performClick()
        scrollTo("Juz")
        compose.onNodeWithText("Juz").performClick()
        scrollTo("Juz 5")
        compose.onNodeWithText("Juz 5").performClick()
        scrollTo("Page")
        compose.onNodeWithText("Page").performClick()
        scrollTo("300")
        compose.onNodeWithText("300").performClick()

        assertEquals(
            listOf<Any>(
                ReaderRoute.browse(app.index.surahRange(18).start.value),
                ReaderRoute.browse(app.index.juzRange(5).start.value),
                ReaderRoute.browse(app.index.pageRange(300).start.value),
            ),
            navigated,
        )
    }

    @Test
    fun `continue browsing appears once there is a position, and khatm links lead to the khatm screens`() {
        val khatm = runBlocking {
            app.prefs.update { it.copy(lastBrowseAyahId = app.ayah(18, 10)) }
            app.khatms.start("Ramadan")
        }
        open()

        compose.onNodeWithText("Continue browsing").performClick()
        compose.onNodeWithText("All khatms").performClick()
        scrollTo("New khatm")
        compose.onNodeWithText("New khatm").performClick()
        scrollTo("Ramadan")
        compose.onNodeWithText("Ramadan").performClick()

        assertEquals(
            listOf(ReaderRoute.browse(app.ayah(18, 10).value), KhatmListRoute, NewKhatmRoute, KhatmDetailRoute(khatm.id)),
            navigated,
        )
    }

    @Test
    fun `a khatm card shows the bars Today shows - today's pages, surah, juz and the whole Quran`() {
        runBlocking {
            val khatm = app.khatms.start("Ramadan", dailyPages = 4f)
            app.tracker.markRange(AyahRange.of(1, 7), ReadContext.Khatm(khatm.id), ReadMethod.BULK, RangeMode.FILL)
        }
        open()
        scrollTo("Ramadan")

        compose.onNodeWithContentDescription("Today, ", substring = true).assertExists()
        compose.onNodeWithContentDescription(" of 4 pages", substring = true).assertExists()
        compose.onNodeWithContentDescription("Juz 1, ", substring = true).assertExists()
        compose.onNodeWithContentDescription("Whole Quran, ", substring = true).assertExists()
    }

    @Test
    fun `a khatm without a daily goal has no today bar`() {
        runBlocking { app.khatms.start("Ramadan") }
        open()
        scrollTo("Ramadan")

        compose.onNodeWithContentDescription("Whole Quran, ", substring = true).assertExists()
        compose.onNodeWithContentDescription("Today, ", substring = true).assertDoesNotExist()
    }
}
