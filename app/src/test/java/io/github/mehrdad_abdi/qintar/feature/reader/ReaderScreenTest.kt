package io.github.mehrdad_abdi.qintar.feature.reader

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import io.github.mehrdad_abdi.qintar.domain.model.ReadContext
import io.github.mehrdad_abdi.qintar.domain.model.RangeMode
import io.github.mehrdad_abdi.qintar.domain.service.BookmarkDrafts
import androidx.compose.ui.test.onNodeWithTag
import io.github.mehrdad_abdi.qintar.domain.model.ReadMethod
import io.github.mehrdad_abdi.qintar.domain.testing.DomainFixture
import io.github.mehrdad_abdi.qintar.testing.readerViewModel
import io.github.mehrdad_abdi.qintar.ui.designsystem.QintarTheme
import io.github.mehrdad_abdi.qintar.ui.navigation.ReaderRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import io.github.mehrdad_abdi.qintar.domain.model.AyahRange
import io.github.mehrdad_abdi.qintar.domain.model.AyahId
import io.github.mehrdad_abdi.qintar.domain.model.Quran
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real reader screen, driven by taps, over the in-memory domain. */
@RunWith(RobolectricTestRunner::class)
// A phone-sized window: the surah header and basmala stand above the first ayah of a surah.
@Config(qualifiers = "w412dp-h915dp-xhdpi")
class ReaderScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val app = DomainFixture()
    private var backs = 0
    private val navigated = ArrayList<Any>()

    private fun open(route: ReaderRoute) {
        val viewModel = app.readerViewModel(route, Dispatchers.Unconfined)
        compose.setContent {
            QintarTheme { ReaderScreen(route, onBack = { backs++ }, onNavigate = { navigated += it }, viewModel = viewModel) }
        }
    }

    /** The check of the n-th ayah on screen. */
    private fun check(n: Int) = compose.onAllNodesWithContentDescription("I read this ayah")[n]
    private fun menu(n: Int) = compose.onAllNodesWithContentDescription("More actions")[n]

    @Test
    fun `the reader opens at the requested ayah with the surah in the title and the pill at zero`() {
        open(ReaderRoute.browse(app.ayah(2, 1).value))

        compose.onAllNodesWithText("Surah 2").assertCountEquals(2) // the title, and the surah header above ayah 1
        compose.onNodeWithContentDescription("Surah 2, ayah 1, not read today").assertIsDisplayed()
        compose.onNodeWithContentDescription("0 today, 10 to Not heedless").assertIsDisplayed()
        assertTrue("every ayah offers its recitation", compose.onAllNodesWithContentDescription("Play").fetchSemanticsNodes().isNotEmpty())

        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `tapping the check counts a reading each time and moves the pill`() {
        open(ReaderRoute.browse(app.ayah(2, 1).value))

        check(0).performClick()
        compose.onNode(hasContentDescription("I read this ayah") and hasStateDescription("read today")).assertIsDisplayed()

        check(0).performClick()

        compose.onNode(hasContentDescription("I read this ayah") and hasStateDescription("read 2 times today")).assertIsDisplayed()
        compose.onNodeWithContentDescription("2 today, 8 to Not heedless").assertIsDisplayed()
        assertEquals(listOf(app.ayah(2, 1), app.ayah(2, 1)), app.log.events.map { it.ayahId })
    }

    @Test
    fun `today's readings open from the pill, not from an ayah's menu`() {
        // Owner, 2026-11-27: an ayah's menu was the wrong place; the pill shows today's count.
        open(ReaderRoute.browse(app.ayah(2, 1).value))

        menu(0).performClick()
        compose.onNodeWithText("Set count…").assertDoesNotExist()
        compose.onNodeWithText("Add bookmark").assertDoesNotExist() // the star does that (owner, 2026-11-22)
        compose.onNodeWithText("Today's readings").assertDoesNotExist()
        androidx.test.espresso.Espresso.pressBack()

        compose.onNodeWithContentDescription("0 today, 10 to Not heedless").performClick()
        assertEquals(io.github.mehrdad_abdi.qintar.ui.navigation.DayDetailRoute("2026-11-15"), navigated.last())
    }

    @Test
    fun `mark up to here shows how many were marked and Undo removes them`() {
        open(ReaderRoute.browse(app.ayah(2, 1).value))

        menu(1).performClick()
        compose.onNodeWithText("I read up to here").performClick()

        compose.onNodeWithText("2 ayahs marked").assertIsDisplayed()
        assertEquals(2, app.log.events.size)
        assertTrue(app.log.events.all { it.method == ReadMethod.BULK })

        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()

        assertTrue(app.log.events.isEmpty())
        compose.onNodeWithContentDescription("0 today, 10 to Not heedless").assertIsDisplayed()
    }

    @Test
    fun `a quarter of a hizb that begins mid-page is marked before its first ayah`() {
        val index = app.index
        // The first ¼ hizb that starts in the middle of a page.
        val start = (2..io.github.mehrdad_abdi.qintar.domain.model.Quran.AYAH_COUNT).map { io.github.mehrdad_abdi.qintar.domain.model.AyahId(it) }.first { id ->
            val before = io.github.mehrdad_abdi.qintar.domain.model.AyahId(id.value - 1)
            val q = index.hizbQuarterOf(id)
            q != index.hizbQuarterOf(before) && index.pageOf(id) == index.pageOf(before) && (q - 1) % 4 == 1
        }
        open(ReaderRoute.browse(start.value))
        compose.onNodeWithText("¼ Hizb ${(index.hizbQuarterOf(start) - 1) / 4 + 1}").assertIsDisplayed()
    }

    @Test
    fun `the undo message goes away by itself after a few seconds, and the marks stay`() {
        open(ReaderRoute.browse(app.ayah(2, 1).value))
        menu(1).performClick()
        compose.onNodeWithText("I read up to here").performClick()
        compose.onNodeWithText("2 ayahs marked").assertIsDisplayed()

        compose.mainClock.advanceTimeBy(15_000)
        compose.waitForIdle()

        compose.onNodeWithText("2 ayahs marked").assertDoesNotExist()
        assertEquals(2, app.log.events.size)
    }

    @Test
    fun `the undo message closes on a swipe, and the marks stay`() {
        open(ReaderRoute.browse(app.ayah(2, 1).value))
        menu(1).performClick()
        compose.onNodeWithText("I read up to here").performClick()

        compose.onNodeWithText("2 ayahs marked").performTouchInput { swipeRight() }
        compose.waitForIdle()

        compose.onNodeWithText("2 ayahs marked").assertDoesNotExist()
        assertEquals(2, app.log.events.size)
    }

    @Test
    fun `the pill counts to the next rank and says when it is the goal`() {
        runBlocking { app.prefs.update { it.copy(goalRank = io.github.mehrdad_abdi.qintar.domain.model.Rank.NOT_HEEDLESS) } }
        open(ReaderRoute.browse(app.ayah(2, 1).value))
        compose.onNodeWithContentDescription("0 today, 10 to Not heedless (your goal)").assertIsDisplayed()
    }

    @Test
    fun `in a khatm, I finished page after an unread gap asks, and Only page marks just the page`() {
        val khatm = runBlocking { app.khatms.start("Ramadan khatm") }
        val page = app.index.pageRange(2)
        open(ReaderRoute.khatm(khatm.id, startAyahId = page.end.value))

        compose.onNodeWithText("I finished page 2").performClick()

        compose.onNodeWithText("Did you read all ${page.end.value} ayahs from Surah 1 1 to here?").assertIsDisplayed()
        assertTrue("nothing written yet", app.log.events.isEmpty())
        compose.onNodeWithText("Only page 2").performClick()

        assertEquals(page.size, app.log.events.size)
        assertTrue(app.log.events.all { it.ayahId in page && it.context == ReadContext.Khatm(khatm.id) })
    }

    @Test
    fun `in a khatm a tick that skips ahead offers to mark the gap`() {
        val khatm = runBlocking { app.khatms.start("Ramadan khatm") }
        open(ReaderRoute.khatm(khatm.id))
        compose.onNodeWithText("Ramadan khatm").assertIsDisplayed()

        check(1).performClick()

        compose.onNodeWithText("Did you read all 2 ayahs from Surah 1 1 to here?").assertIsDisplayed()
        assertTrue("nothing written yet", app.log.events.isEmpty())

        compose.onNodeWithText("I read 2 ayahs").performClick()

        assertEquals(listOf(1, 2), app.log.events.map { it.ayahId.value })
        assertTrue(app.log.events.all { it.context == ReadContext.Khatm(khatm.id) })
    }

    @Test
    fun `only this ayah and cancel are the other two answers`() {
        val khatm = runBlocking { app.khatms.start("Khatm") }
        open(ReaderRoute.khatm(khatm.id))

        check(1).performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertTrue(app.log.events.isEmpty())

        check(1).performClick()
        compose.onNodeWithText("Only this ayah").performClick()

        assertEquals(listOf(2), app.log.events.map { it.ayahId.value })
    }

    @Test
    fun `a khatm reader shows today's pages against the goal, and the surah, juz and Quran of the khatm`() {
        val khatm = runBlocking { app.khatms.start("Ramadan khatm", dailyPages = 2f) }
        val page1 = app.index.pageRange(1)
        runBlocking { app.tracker.markRange(page1, ReadContext.Khatm(khatm.id), ReadMethod.BULK, RangeMode.FILL) }
        // Opened far from where the khatm is: the meters follow the khatm, not the screen (owner, 2026-12-12).
        open(ReaderRoute.khatm(khatm.id, startAyahId = app.ayah(18, 1).value))

        compose.onNodeWithContentDescription("Today, 1 of 2 pages", substring = true).assertExists()
        // The fixture names surahs "Surah n"; the khatm resumes in surah 2, juz 1.
        compose.onNodeWithContentDescription("Surah 2, ", substring = true).assertExists()
        compose.onNodeWithContentDescription("Juz 1, ", substring = true).assertExists()
        compose.onNodeWithContentDescription("Surah 18, 0%", substring = true).assertDoesNotExist()
        // The Quran ring counts pages (owner, 2026-12-12): 1 of 604 would round to 0%.
        compose.onNodeWithContentDescription("Quran, 1 of 604 pages").assertExists()
        compose.onNodeWithText("1", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Today's pages done").assertDoesNotExist()
        // No page line any more (owner, 2026-12-12).
        compose.onNodeWithText("of 604", substring = true).assertDoesNotExist()
    }

    @Test
    fun `reaching today's pages celebrates once in the position line, and reading on is never held back`() {
        val khatm = runBlocking { app.khatms.start("Ramadan khatm", dailyPages = 1f) }
        val page1 = app.index.pageRange(1)
        runBlocking { app.tracker.markRange(AyahRange(page1.start, AyahId(page1.end.value - 1)), ReadContext.Khatm(khatm.id), ReadMethod.BULK, RangeMode.FILL) }
        open(ReaderRoute.khatm(khatm.id))
        compose.onNodeWithText("Today's pages done").assertDoesNotExist()

        runBlocking { app.tracker.mark(page1.end, ReadContext.Khatm(khatm.id), ReadMethod.TAP) }
        compose.waitForIdle()

        compose.onNodeWithText("Today's pages done").assertIsDisplayed()
        compose.onNodeWithContentDescription("Today, 1 of 1 pages", substring = true).assertExists()
        // The next ayah still ticks as usual.
        runBlocking { app.tracker.mark(AyahId(page1.end.value + 1), ReadContext.Khatm(khatm.id), ReadMethod.TAP) }
        assertEquals(page1.size + 1, app.log.events.size)
    }

    @Test
    fun `a khatm already done for today opens without a celebration, and one without a goal shows only its pages`() {
        val done = runBlocking { app.khatms.start("Done", dailyPages = 1f) }
        runBlocking { app.tracker.markRange(app.index.pageRange(1), ReadContext.Khatm(done.id), ReadMethod.BULK, RangeMode.FILL) }
        open(ReaderRoute.khatm(done.id))
        compose.onNodeWithText("Today's pages done").assertDoesNotExist()
        compose.onNodeWithContentDescription("Today, 1 of 1 pages", substring = true).assertExists()
    }

    @Test
    fun `a khatm without a daily goal shows the pages read today and no goal`() {
        val free = runBlocking { app.khatms.start("Free") }
        open(ReaderRoute.khatm(free.id))
        compose.onNodeWithContentDescription("Today, 0 pages").assertExists()
        compose.onNodeWithContentDescription("Today, 0 of", substring = true).assertDoesNotExist()
    }

    @Test
    fun `reading a khatm's last ayah says Khatm complete, and then nothing can be marked (owner, 2026-12-12)`() {
        val khatm = runBlocking { app.khatms.start("Whole") }
        val last = AyahId(Quran.AYAH_COUNT)
        runBlocking { app.tracker.markRange(AyahRange.of(1, last.value - 1), ReadContext.Khatm(khatm.id), ReadMethod.BULK, RangeMode.FILL) }
        open(ReaderRoute.khatm(khatm.id))
        compose.onNodeWithText("Khatm complete").assertDoesNotExist()
        check(0).assertExists()

        runBlocking { app.tracker.mark(last, ReadContext.Khatm(khatm.id), ReadMethod.TAP) }
        compose.waitForIdle()

        compose.onNodeWithText("Khatm complete").assertIsDisplayed()
        compose.onNodeWithContentDescription("Quran, 604 of 604 pages").assertExists()
        compose.onAllNodesWithContentDescription("I read this ayah").assertCountEquals(0)
        compose.onNodeWithText("I finished", substring = true).assertDoesNotExist()
        menu(0).performClick()
        compose.onNodeWithText("I read up to here").assertDoesNotExist()
    }

    @Test
    fun `a finished khatm opens read-only and without a celebration`() {
        val khatm = runBlocking {
            app.khatms.start("Whole").also {
                app.tracker.markRange(AyahRange.ALL, ReadContext.Khatm(it.id), ReadMethod.BULK, RangeMode.FILL)
            }
        }
        open(ReaderRoute.khatm(khatm.id, startAyahId = 1))

        compose.onNodeWithText("Khatm complete").assertDoesNotExist()
        compose.onAllNodesWithContentDescription("I read this ayah").assertCountEquals(0)
        compose.onNodeWithText("I finished", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the tenth reading of the day shows the rank in the pill`() {
        runBlocking { app.tracker.setCount(app.ayah(2, 1), ReadContext.Browse, app.clock.today(), 9) }
        open(ReaderRoute.browse(app.ayah(2, 1).value))

        check(0).performClick()

        compose.onNodeWithContentDescription("Not heedless reached, 10 today").assertIsDisplayed()
    }

    @Test
    fun `an ayah is bookmarked from its menu, and the row has no star and no surah-ayah number`() {
        // Owner, 2026-11-27: the star is not used often; the number repeats the end marker and the title.
        val kursi = runBlocking { app.library.create(BookmarkDrafts.ayah(app.ayah(2, 2))) }
        open(ReaderRoute.browse(app.ayah(2, 1).value))

        compose.onAllNodesWithContentDescription("Bookmark").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Bookmarked").assertCountEquals(0)
        compose.onNodeWithText("2:1").assertDoesNotExist()

        menu(0).performClick()
        compose.onNodeWithText("Bookmark this ayah").performClick()
        assertEquals(io.github.mehrdad_abdi.qintar.ui.navigation.BookmarkEditorRoute.forAyah(app.ayah(2, 1).value), navigated.last())

        // An ayah already in a bookmark opens that bookmark.
        menu(1).performClick()
        compose.onNodeWithText("Edit its bookmark").performClick()
        assertEquals(io.github.mehrdad_abdi.qintar.ui.navigation.BookmarkEditorRoute(bookmarkId = kursi.id), navigated.last())
        assertEquals("nothing saved until the editor saves", 1, runBlocking { app.bookmarkStore.bookmarks() }.size)
    }

    // ---- Bookmark readers: the position bar (owner, 2026-11-27) ------------------------------------

    @Test
    fun `reading several bookmarks, the bar says which bookmark and how many are done, and jumps to one`() {
        val (kursi, ikhlas) = runBlocking {
            val group = app.library.createGroup("Morning")
            app.library.create(BookmarkDrafts.ayah(app.ayah(2, 255)).copy(groupId = group.id)) to
                app.library.create(BookmarkDrafts.surah(112, app.index).copy(groupId = group.id))
        }
        runBlocking { app.tracker.markRange(kursi.range, ReadContext.Bookmark(kursi.id), ReadMethod.BULK, RangeMode.FILL) }
        val group = runBlocking { app.bookmarkStore.groups().single() }
        open(ReaderRoute.group(group.id))

        compose.onNodeWithText("Page", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Juz", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Log a full reading of the group").assertDoesNotExist() // owner, 2026-11-27
        compose.onNodeWithText("1 of 2 done").assertIsDisplayed()
        compose.onNodeWithText("Bookmark 2 of 2").assertIsDisplayed().performClick()

        compose.onNodeWithTag(JUMP_SHEET_TAG).assertIsDisplayed()
        compose.onNodeWithText("Surah 2 255", substring = true, useUnmergedTree = true).assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Bookmark 1 of 2").assertIsDisplayed()
        check(ikhlas.id > 0)
    }

    @Test
    fun `one bookmark has no position bar, its header says all`() {
        val kursi = runBlocking { app.library.create(BookmarkDrafts.ayah(app.ayah(2, 255))) }
        open(ReaderRoute.bookmark(kursi.id))
        compose.onNodeWithText("Page", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Bookmark 1 of 1").assertDoesNotExist()
    }
}
