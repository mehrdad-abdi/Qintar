package io.github.mehrdad_abdi.qintar.ui.common

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The khatm reader's "today's pages done": said once, only when it happens while watched. */
class DailyGoalDetectorTest {
    private val day = LocalDate.of(2026, 12, 8)

    @Test
    fun `crossing the goal is said once, and undoing and reaching it again the same day says nothing`() {
        val detector = DailyGoalDetector()
        assertFalse(detector.onDay(day, met = false))
        assertTrue(detector.onDay(day, met = true))
        assertFalse(detector.onDay(day, met = true))
        assertFalse(detector.onDay(day, met = false))
        assertFalse(detector.onDay(day, met = true))
    }

    @Test
    fun `a goal already met when first seen is not news, and a new day starts again`() {
        val detector = DailyGoalDetector()
        assertFalse(detector.onDay(day, met = true))
        assertFalse(detector.onDay(day.plusDays(1), met = false))
        assertTrue(detector.onDay(day.plusDays(1), met = true))
    }
}
