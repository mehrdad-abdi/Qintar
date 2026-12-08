package io.github.mehrdad_abdi.qintar.domain.service

import io.github.mehrdad_abdi.qintar.domain.model.Khatm
import java.time.LocalDate

/**
 * One day of a khatm's calendar (owner, 2026-12-08): the pages read in the khatm that day, the pages
 * the daily goal asks for, and the running balance of the two since the khatm started.
 */
data class KhatmPlanDay(
    val day: LocalDate,
    /** Pages read in this khatm on [day]; re-readings count, as in [KhatmDay.pages]. */
    val pages: Double,
    /** The daily goal, on a day the khatm was under way; null without a goal or outside its span. */
    val expected: Double?,
    /**
     * Pages read minus pages asked for, from the start day through [day]: above zero ahead of the
     * goal, below it short of it. Null where [expected] is null.
     */
    val balance: Double?,
)

/**
 * The khatm calendar's numbers, derived when shown and never stored. The goal of today applies to every
 * day, past ones included, so changing it changes the whole calendar (owner, 2026-12-08). A khatm is
 * under way from its start day through today, or through the day it was completed.
 */
object KhatmPlan {
    fun days(
        khatm: Khatm,
        days: List<KhatmDay>,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate,
        completedDay: LocalDate? = null,
    ): List<KhatmPlanDay> {
        val pagesOn = days.associate { it.day to it.pages }
        val goal = khatm.dailyPages?.toDouble()
        val start = khatm.startedDay
        val end = minOf(completedDay ?: today, today)

        // The balance carried into [from]: everything since the start day before it.
        var balance = 0.0
        if (goal != null) {
            for (d in days) if (d.day >= start && d.day < from && d.day <= end) balance += d.pages
            val before = minOf(from, end.plusDays(1))
            if (before > start) balance -= goal * (before.toEpochDay() - start.toEpochDay())
        }

        val result = ArrayList<KhatmPlanDay>()
        var day = from
        while (day <= to) {
            val pages = pagesOn[day] ?: 0.0
            val underWay = goal != null && day >= start && day <= end
            if (underWay) balance += pages - goal!!
            result += KhatmPlanDay(day, pages, if (underWay) goal else null, if (underWay) balance else null)
            day = day.plusDays(1)
        }
        return result
    }
}
