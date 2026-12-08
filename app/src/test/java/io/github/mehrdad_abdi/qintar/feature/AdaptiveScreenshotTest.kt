package io.github.mehrdad_abdi.qintar.feature

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.mehrdad_abdi.qintar.domain.model.AyahRange
import io.github.mehrdad_abdi.qintar.domain.model.RangeMode
import io.github.mehrdad_abdi.qintar.domain.model.ReadContext
import io.github.mehrdad_abdi.qintar.domain.model.ReadMethod
import io.github.mehrdad_abdi.qintar.domain.service.BookmarkDrafts
import io.github.mehrdad_abdi.qintar.domain.testing.DomainFixture
import io.github.mehrdad_abdi.qintar.feature.insights.InsightsPeriod
import io.github.mehrdad_abdi.qintar.feature.insights.InsightsScreen
import io.github.mehrdad_abdi.qintar.feature.read.ReadScreen
import io.github.mehrdad_abdi.qintar.feature.read.ReadTab
import io.github.mehrdad_abdi.qintar.feature.settings.SettingsScreen
import io.github.mehrdad_abdi.qintar.feature.today.TodayScreen
import io.github.mehrdad_abdi.qintar.testing.backupViewModel
import io.github.mehrdad_abdi.qintar.testing.insightsViewModel
import io.github.mehrdad_abdi.qintar.testing.readViewModel
import io.github.mehrdad_abdi.qintar.testing.settingsViewModel
import io.github.mehrdad_abdi.qintar.testing.todayViewModel
import io.github.mehrdad_abdi.qintar.ui.designsystem.QintarTheme
import io.github.mehrdad_abdi.qintar.ui.designsystem.ScreenFrame
import io.github.mehrdad_abdi.qintar.ui.navigation.QintarNavigationRail
import io.github.mehrdad_abdi.qintar.ui.navigation.TopLevelDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * The screens that change with the window (§5.12) at the sizes the design names: a tablet in landscape
 * (two panes beside the rail), a tablet in portrait (one column beside the rail) and a phone in
 * landscape (two panes in little height). Each is framed as the shell frames it. In light and dark,
 * English and Persian; drawn at mdpi so a 1280dp window is a 1280px image.
 *
 * Record with `./gradlew :app:recordRoborazziDebug`; images are in `app/src/test/screenshots/`.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
class AdaptiveScreenshotTest(private val language: String, private val dark: Boolean) {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = DomainFixture()

    private enum class Window(val widthDp: Int, val heightDp: Int) {
        TABLET_LANDSCAPE(1280, 800),
        TABLET_PORTRAIT(800, 1280),
        PHONE_LANDSCAPE(891, 411),
    }

    /** [content] in [window], beside the rail showing [tab] (none for a pushed screen), framed [wide] or narrow. */
    private fun shot(name: String, window: Window, tab: TopLevelDestination?, wide: Boolean, content: @Composable () -> Unit) {
        val night = if (dark) "night" else "notnight"
        RuntimeEnvironment.setQualifiers("$language-w${window.widthDp}dp-h${window.heightDp}dp-$night-mdpi")
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    QintarTheme(darkTheme = dark) {
                        Box(Modifier.size(window.widthDp.dp, window.heightDp.dp).testTag(TAG)) {
                            Row {
                                if (tab != null) QintarNavigationRail(tab) {}
                                Box(Modifier.weight(1f)) { ScreenFrame(wide = wide, content = content) }
                            }
                        }
                    }
                }
            }
            val theme = if (dark) "dark" else "light"
            val size = window.name.lowercase()
            compose.onNodeWithTag(TAG).captureRoboImage("src/test/screenshots/${name}_${size}_${theme}_$language.png")
        }
    }

    /** A month of reading, a khatm with a daily goal, a second khatm and a group of bookmarks. */
    private fun seed() = runBlocking {
        val khatm = app.khatms.start("Ramadan khatm", dailyPages = 4f)
        val counts = listOf(14, 62, 0, 0, 120, 35, 210, 18, 55, 0, 320, 40, 75, 12, 101, 0, 28, 66, 150, 22, 0, 10, 47, 88, 510, 30, 60, 12, 95, 47)
        var next = 1
        counts.forEachIndexed { i, n ->
            if (n > 0) {
                val context = if (i % 2 == 0) ReadContext.Khatm(khatm.id) else ReadContext.Browse
                app.tracker.markRange(AyahRange.of(next, next + n - 1), context, ReadMethod.TAP, RangeMode.ADD)
                next += n
            }
            if (i < counts.size - 1) app.clock.advanceDays(1)
        }
        app.tracker.markRange(app.index.surahRange(112), ReadContext.Browse, ReadMethod.BULK, RangeMode.FILL)
        app.clock.advanceMinutes(5)
        app.khatms.start("Personal khatm", startFrom = app.ayah(18, 1))
        val morning = app.library.createGroup("Morning")
        app.library.create(BookmarkDrafts.ayah(app.ayah(2, 255)).copy(groupId = morning.id))
        app.library.create(BookmarkDrafts.surah(112, app.index).copy(groupId = morning.id))
        app.library.create(BookmarkDrafts.surah(18, app.index))
        app.library.create(BookmarkDrafts.surah(67, app.index))
    }

    @Test
    fun todayTabletLandscape() {
        seed()
        val vm = app.todayViewModel(Dispatchers.Unconfined)
        shot("adaptive_today", Window.TABLET_LANDSCAPE, TopLevelDestination.Today, wide = true) { TodayScreen(onNavigate = {}, viewModel = vm) }
    }

    @Test
    fun todayTabletPortrait() {
        seed()
        val vm = app.todayViewModel(Dispatchers.Unconfined)
        shot("adaptive_today", Window.TABLET_PORTRAIT, TopLevelDestination.Today, wide = true) { TodayScreen(onNavigate = {}, viewModel = vm) }
    }

    @Test
    fun todayPhoneLandscape() {
        seed()
        val vm = app.todayViewModel(Dispatchers.Unconfined)
        shot("adaptive_today", Window.PHONE_LANDSCAPE, TopLevelDestination.Today, wide = true) { TodayScreen(onNavigate = {}, viewModel = vm) }
    }

    @Test
    fun readTabletLandscape() {
        seed()
        val vm = app.readViewModel(Dispatchers.Unconfined)
        shot("adaptive_read", Window.TABLET_LANDSCAPE, TopLevelDestination.Read, wide = true) { ReadScreen(onNavigate = {}, viewModel = vm) }
    }

    @Test
    fun readPagesTabletLandscape() {
        seed()
        val vm = app.readViewModel(Dispatchers.Unconfined)
        vm.onTab(ReadTab.PAGE)
        shot("adaptive_read_pages", Window.TABLET_LANDSCAPE, TopLevelDestination.Read, wide = true) { ReadScreen(onNavigate = {}, viewModel = vm) }
    }

    @Test
    fun insightsTabletLandscape() {
        seed()
        val vm = app.insightsViewModel(Dispatchers.Unconfined)
        vm.onPeriod(InsightsPeriod.MONTH)
        shot("adaptive_insights", Window.TABLET_LANDSCAPE, TopLevelDestination.Insights, wide = true) { InsightsScreen(onNavigate = {}, viewModel = vm) }
    }

    @Test
    fun settingsTabletLandscape() {
        val vm = app.settingsViewModel()
        val backup = app.backupViewModel(Dispatchers.Unconfined)
        shot("adaptive_settings", Window.TABLET_LANDSCAPE, tab = null, wide = true) {
            SettingsScreen(onBack = {}, onNavigate = {}, viewModel = vm, backupViewModel = backup)
        }
    }

    private companion object {
        const val TAG = "shot"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} dark={1}")
        fun parameters(): List<Array<Any>> = listOf(
            arrayOf("en", false),
            arrayOf("en", true),
            arrayOf("fa", false),
            arrayOf("fa", true),
        )
    }
}
