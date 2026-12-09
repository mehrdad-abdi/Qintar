package io.github.mehrdad_abdi.qintar.domain

import io.github.mehrdad_abdi.qintar.domain.model.Khatm
import io.github.mehrdad_abdi.qintar.domain.service.KhatmDay
import io.github.mehrdad_abdi.qintar.domain.service.KhatmPlan
import io.github.mehrdad_abdi.qintar.domain.service.KhatmPlanDay
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The khatm calendar (owner, 2026-12-08): read, expected and the running balance, all derived. */
class KhatmPlanTest {
    private val start = LocalDate.of(2026, 12, 1)
    private fun khatm(goal: Float?, countFrom: LocalDate? = null) = Khatm(1, "K", start, goal, 0, null, countFrom)
    private fun day(n: Int, pages: Double) = KhatmDay(start.plusDays(n - 1L), ayahs = 0, pages = pages)
    private fun d(n: Int): LocalDate = start.plusDays(n - 1L)

    @Test
    fun `each day shows what was read, what the goal asks, and the running balance since the start`() {
        val read = listOf(day(1, 4.0), day(2, 2.0), day(4, 7.0))
        val plan = KhatmPlan.days(khatm(4f), read, from = d(1), to = d(5), today = d(5))

        assertEquals(
            listOf(
                KhatmPlanDay(d(1), 4.0, 4.0, 0.0),
                KhatmPlanDay(d(2), 2.0, 4.0, -2.0),
                KhatmPlanDay(d(3), 0.0, 4.0, -6.0),
                KhatmPlanDay(d(4), 7.0, 4.0, -3.0),
                KhatmPlanDay(d(5), 0.0, 4.0, -7.0),
            ),
            plan,
        )
    }

    @Test
    fun `a month that starts after the khatm carries the balance of the days before it`() {
        val read = listOf(day(1, 6.0), day(2, 6.0), day(4, 1.0))
        val plan = KhatmPlan.days(khatm(4f), read, from = d(4), to = d(4), today = d(10))

        // 6 + 6 + 0 - 3×4 = 0 before day 4; then 1 - 4.
        assertEquals(KhatmPlanDay(d(4), 1.0, 4.0, -3.0), plan.single())
    }

    @Test
    fun `changing the goal changes every day, past ones included`() {
        val read = listOf(day(1, 4.0), day(2, 4.0))
        val atFour = KhatmPlan.days(khatm(4f), read, d(1), d(2), today = d(2))
        val atTwo = KhatmPlan.days(khatm(2f), read, d(1), d(2), today = d(2))

        assertEquals(listOf(0.0, 0.0), atFour.map { it.balance })
        assertEquals(listOf(2.0, 4.0), atTwo.map { it.balance })
        assertEquals(listOf(2.0, 2.0), atTwo.map { it.expected })
    }

    @Test
    fun `without a goal only what was read is shown`() {
        val plan = KhatmPlan.days(khatm(null), listOf(day(2, 3.0)), d(1), d(3), today = d(3))

        assertEquals(listOf(0.0, 3.0, 0.0), plan.map { it.pages })
        assertTrue(plan.all { it.expected == null && it.balance == null })
    }

    @Test
    fun `days before the start, after today and after completion expect nothing`() {
        val read = listOf(day(1, 4.0), day(2, 8.0))
        val plan = KhatmPlan.days(khatm(4f), read, from = d(0), to = d(4), today = d(3), completedDay = d(2))

        assertNull("before the start", plan[0].expected)
        assertEquals(4.0, plan[2].balance!!, 1e-9)
        assertNull("after completion", plan[3].expected)
        assertNull("after today", plan[4].expected)
    }

    @Test
    fun `after the count is started again, the balance runs from that day and earlier days keep pages and goal only`() {
        val read = listOf(day(1, 0.0), day(2, 1.0), day(4, 5.0), day(5, 4.0))
        val plan = KhatmPlan.days(khatm(4f, countFrom = d(4)), read, from = d(1), to = d(5), today = d(5))

        assertEquals(
            listOf(
                KhatmPlanDay(d(1), 0.0, 4.0, null),
                KhatmPlanDay(d(2), 1.0, 4.0, null),
                KhatmPlanDay(d(3), 0.0, 4.0, null),
                KhatmPlanDay(d(4), 5.0, 4.0, 1.0),
                KhatmPlanDay(d(5), 4.0, 4.0, 1.0),
            ),
            plan,
        )
    }

    @Test
    fun `a month after the restart carries only what came after it`() {
        val read = listOf(day(1, 0.0), day(3, 6.0))
        val plan = KhatmPlan.days(khatm(4f, countFrom = d(3)), read, from = d(4), to = d(4), today = d(4))
        // Day 3: 6 − 4 = +2; day 4: nothing read, −4.
        assertEquals(KhatmPlanDay(d(4), 0.0, 4.0, -2.0), plan.single())
    }

    @Test
    fun `a restart day before the start counts from the start`() {
        val plan = KhatmPlan.days(khatm(4f, countFrom = d(0)), listOf(day(1, 4.0)), d(1), d(1), today = d(1))
        assertEquals(0.0, plan.single().balance!!, 1e-9)
    }
}
