package io.github.mehrdad_abdi.qintar.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The width classes of a window (§5.12): they decide the navigation and the number of panes. */
enum class WidthClass {
    /** Under 600dp: phones, a foldable's outer screen, half of a split tablet. */
    Compact,

    /** 600–839dp: tablets and unfolded foldables in portrait. */
    Medium,

    /** 840dp and wider: tablets, unfolded foldables and phones in landscape. */
    Expanded,
    ;

    /** A navigation rail at the start edge in place of the bottom bar. */
    val usesRail: Boolean get() = this != Compact

    companion object {
        fun of(windowWidth: Dp): WidthClass = when {
            windowWidth < Breakpoints.medium -> Compact
            windowWidth < Breakpoints.expanded -> Medium
            else -> Expanded
        }
    }
}

/** The widths at which layouts change (§5.12). */
object Breakpoints {
    val medium = 600.dp
    val expanded = 840.dp

    /** A screen with this much width of its own shows two panes: an expanded window less the rail. */
    val twoPanes = expanded - Sizes.navigationRail

    /** A screen less tall than this (a phone in landscape) is short: large figures shrink. */
    val shortHeight = 480.dp

    /** An index pane this wide puts two surahs (or juz) on a row. */
    val twoIndexColumns = 600.dp
}

/**
 * What a screen needs to know of the space it is given: whether to lay itself out in two panes, and
 * whether it is short. Provided by [AdaptiveLayout]; the default (one pane, not short) is the phone.
 */
@Immutable
data class ScreenLayout(val twoPanes: Boolean = false, val short: Boolean = false)

val LocalScreenLayout = staticCompositionLocalOf { ScreenLayout() }

/** Measures the space [content] is given and tells it, through [LocalScreenLayout], how to use it. */
@Composable
fun AdaptiveLayout(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier) {
        val layout = ScreenLayout(twoPanes = maxWidth >= Breakpoints.twoPanes, short = maxHeight < Breakpoints.shortHeight)
        CompositionLocalProvider(LocalScreenLayout provides layout) { content() }
    }
}

/**
 * The room a screen takes in a wide window: one column of [Sizes.contentMaxWidth] or, for a screen
 * that lays itself out in panes, [Sizes.wideContentMaxWidth]; centred on the screen's background.
 */
@Composable
fun ScreenFrame(wide: Boolean, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        AdaptiveLayout(
            Modifier.widthIn(max = if (wide) Sizes.wideContentMaxWidth else Sizes.contentMaxWidth).fillMaxSize(),
            content = content,
        )
    }
}

/**
 * Two panes side by side (§5.12), [startWeight] to [endWeight], with the gutter between them. Each
 * slot gets the modifier that sizes its pane; a pane fills the height and scrolls on its own.
 */
@Composable
fun TwoPanes(
    modifier: Modifier = Modifier,
    startWeight: Float = 5f,
    endWeight: Float = 7f,
    gutter: Dp = Spacing.gutter,
    start: @Composable RowScope.(Modifier) -> Unit,
    end: @Composable RowScope.(Modifier) -> Unit,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(gutter)) {
        start(Modifier.weight(startWeight).fillMaxHeight())
        end(Modifier.weight(endWeight).fillMaxHeight())
    }
}
