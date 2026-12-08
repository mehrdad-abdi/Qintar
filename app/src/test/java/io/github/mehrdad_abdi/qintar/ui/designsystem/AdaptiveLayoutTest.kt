package io.github.mehrdad_abdi.qintar.ui.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The width classes and the two-pane switch of §5.12. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1400dp-h900dp")
class AdaptiveLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `width classes change at 600 and 840dp`() {
        assertEquals(WidthClass.Compact, WidthClass.of(360.dp))
        assertEquals(WidthClass.Compact, WidthClass.of(599.dp))
        assertEquals(WidthClass.Medium, WidthClass.of(600.dp))
        assertEquals(WidthClass.Medium, WidthClass.of(839.dp))
        assertEquals(WidthClass.Expanded, WidthClass.of(840.dp))
        assertEquals(WidthClass.Expanded, WidthClass.of(1280.dp))
    }

    @Test
    fun `only a compact window keeps the bottom bar`() {
        assertEquals(false, WidthClass.Compact.usesRail)
        assertEquals(true, WidthClass.Medium.usesRail)
        assertEquals(true, WidthClass.Expanded.usesRail)
    }

    /** What a screen of [width] is told. */
    private fun layoutAt(width: Dp): ScreenLayout {
        var seen: ScreenLayout? = null
        compose.setContent {
            Box(Modifier.width(width)) { AdaptiveLayout { seen = LocalScreenLayout.current } }
        }
        compose.waitForIdle()
        return seen!!
    }

    @Test
    fun `a screen of 760dp has two panes`() = assertEquals(true, layoutAt(760.dp).twoPanes)

    @Test
    fun `a screen of 759dp has one`() = assertEquals(false, layoutAt(759.dp).twoPanes)

    @Test
    fun `an expanded window less the rail is two panes`() =
        assertEquals(true, layoutAt(Breakpoints.expanded - Sizes.navigationRail).twoPanes)

    @Test
    fun `a medium window less the rail is one`() =
        assertEquals(false, layoutAt(Breakpoints.expanded - 1.dp - Sizes.navigationRail).twoPanes)

    @Test
    fun `in a wide window a wide frame has two panes and a narrow frame one column`() {
        var wide: ScreenLayout? = null
        var narrow: ScreenLayout? = null
        compose.setContent {
            Box { ScreenFrame(wide = true) { wide = LocalScreenLayout.current } }
            Box { ScreenFrame(wide = false) { narrow = LocalScreenLayout.current } }
        }
        compose.waitForIdle()
        assertEquals(true, wide!!.twoPanes)
        assertEquals(false, narrow!!.twoPanes)
    }

    @Test
    fun `nothing outside a frame is told to use two panes`() {
        var seen: ScreenLayout? = null
        compose.setContent { seen = LocalScreenLayout.current }
        compose.waitForIdle()
        assertEquals(false, seen!!.twoPanes)
    }
}
