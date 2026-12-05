package io.github.mehrdad_abdi.qintar.feature.bookmarks

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import io.github.mehrdad_abdi.qintar.ui.designsystem.QuranTextSizeMinSp
import io.github.mehrdad_abdi.qintar.ui.designsystem.quranDisplay
import io.github.mehrdad_abdi.qintar.ui.designsystem.quranTextStyle

/** Test tag of a bookmark card's glimpse. */
const val GLIMPSE_TAG = "bookmark-glimpse"

/** A passage that wraps into at most this many lines on its card is shown whole. */
internal const val GLIMPSE_WHOLE_LINES = 3

/**
 * Of a longer passage, how much of its start and of its end is shown, in widths of the card
 * (owner, 2026-11-28): al-Fatiha shows its first two ayahs, "…", and about half of its last.
 * Measured by length rather than by lines, so that the end is never a stray last word.
 */
internal const val GLIMPSE_HEAD_WIDTHS = 1.1f
internal const val GLIMPSE_TAIL_WIDTHS = 0.8f

/** The ellipsis between the start and the end of a long passage. */
private const val ELLIPSIS = "…"

/**
 * A bookmark's text on its card (owner, 2026-11-26), when "Show text" is on: the whole passage when
 * it fits in [GLIMPSE_WHOLE_LINES] lines at this width, otherwise one flowing paragraph of about
 * [GLIMPSE_HEAD_WIDTHS] of its start, "…", and about [GLIMPSE_TAIL_WIDTHS] of its end, cut between
 * words. The text is the Quran text unchanged; only which part is drawn.
 */
@Composable
fun PassageGlimpse(glimpse: Glimpse, color: Color, modifier: Modifier = Modifier) {
    val style = quranTextStyle(QuranTextSizeMinSp)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth().testTag(GLIMPSE_TAG)) {
        val width = constraints.maxWidth
        val text = remember(glimpse, width, style) { glimpseText(measurer, glimpse, style, width) }
        Text(quranDisplay(text), style = style, color = color, modifier = Modifier.fillMaxWidth())
    }
}

/** What the card draws: the passage whole, or "start … end". */
internal fun glimpseText(measurer: TextMeasurer, glimpse: Glimpse, style: TextStyle, width: Int): String {
    if (width <= 0) return glimpse.head
    if (glimpse.tail == null) {
        val whole = measurer.measure(glimpse.head, style, constraints = Constraints(maxWidth = width))
        if (whole.lineCount <= GLIMPSE_WHOLE_LINES) return glimpse.head
    }
    fun advance(text: String) = measurer.measure(text, style, softWrap = false).size.width
    val headWords = glimpse.head.split(' ').filter { it.isNotEmpty() }
    // The most words from the start that fit in the head's share (at least one).
    val headBudget = GLIMPSE_HEAD_WIDTHS * width
    var lo = 1
    var hi = headWords.size
    while (lo < hi) {
        val mid = (lo + hi + 1) / 2
        if (advance(headWords.take(mid).joinToString(" ")) <= headBudget) lo = mid else hi = mid - 1
    }
    val headCount = lo

    // The most words from the end that fit in the tail's share (at least one), never reaching back into the head.
    val endWords = (glimpse.tail ?: glimpse.head).split(' ').filter { it.isNotEmpty() }
    val available = if (glimpse.tail == null) endWords.size - headCount else endWords.size
    val tailBudget = GLIMPSE_TAIL_WIDTHS * width
    lo = 1
    hi = available.coerceAtLeast(1)
    while (lo < hi) {
        val mid = (lo + hi + 1) / 2
        if (advance(endWords.takeLast(mid).joinToString(" ")) <= tailBudget) lo = mid else hi = mid - 1
    }
    return headWords.take(headCount).joinToString(" ") + " $ELLIPSIS " + endWords.takeLast(lo).joinToString(" ")
}
