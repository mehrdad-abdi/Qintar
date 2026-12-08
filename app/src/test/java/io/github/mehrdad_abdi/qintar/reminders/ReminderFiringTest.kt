package io.github.mehrdad_abdi.qintar.reminders

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.mehrdad_abdi.qintar.domain.model.RangeMode
import io.github.mehrdad_abdi.qintar.domain.model.Rank
import io.github.mehrdad_abdi.qintar.domain.model.ReadContext
import io.github.mehrdad_abdi.qintar.domain.model.ReadMethod
import io.github.mehrdad_abdi.qintar.domain.model.AyahRange
import io.github.mehrdad_abdi.qintar.domain.service.ReminderDecision
import io.github.mehrdad_abdi.qintar.domain.service.ReminderKind
import io.github.mehrdad_abdi.qintar.domain.testing.DomainFixture
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * A fired alarm, end to end short of the alarm manager: the preferences, the day's total, the decision
 * and the notification. Owner report 2026-12-08: "if the goal is not set, the reminder doesn't come".
 */
@RunWith(RobolectricTestRunner::class)
class ReminderFiringTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val app = DomainFixture()
    private val notifications get() = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications

    @Before
    fun allowNotifications() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private suspend fun fire(kind: ReminderKind = ReminderKind.DAILY): ReminderDecision? {
        // The alarm's moment: the reminder time of today, as the scheduler would have set it.
        app.clock.set(app.clock.today(), LocalTime.of(21, 0))
        val now = app.clock.now()
        return remind(context, kind, scheduledAt = now, now = now, zone = app.clock.zone(), prefs = app.prefs, totals = app.totals)
    }

    @Test
    fun `without a goal, the daily reminder still comes on a day with nothing read`() = runTest {
        app.prefs.update { it.copy(goalRank = null, reminderEnabled = true) }

        assertEquals(ReminderDecision.NothingRead(Rank.NOT_HEEDLESS), fire())
        assertEquals(1, notifications.size)
    }

    @Test
    fun `without a goal, the daily reminder comes until the first rank is reached`() = runTest {
        app.prefs.update { it.copy(goalRank = null, reminderEnabled = true) }
        app.clock.set(app.clock.today(), LocalTime.of(8, 0))
        app.tracker.markRange(AyahRange.of(1, 4), ReadContext.Browse, ReadMethod.BULK, RangeMode.FILL)

        assertEquals(ReminderDecision.InProgress(4, 6, Rank.NOT_HEEDLESS), fire())
        assertEquals(1, notifications.size)
    }

    @Test
    fun `with a goal the reminder aims at it, and a turned-off reminder says nothing`() = runTest {
        app.prefs.update { it.copy(goalRank = Rank.DHAKIR, reminderEnabled = true) }
        assertEquals(ReminderDecision.NothingRead(Rank.DHAKIR), fire())

        app.prefs.update { it.copy(reminderEnabled = false) }
        assertNull(fire())
        assertEquals(1, notifications.size)
    }

    @Test
    fun `without a goal, the streak reminder still comes`() = runTest {
        app.prefs.update { it.copy(goalRank = null, streakReminderEnabled = true) }

        assertEquals(ReminderDecision.StreakAtRisk(0, 10), fire(ReminderKind.STREAK))
        assertEquals(1, notifications.size)
    }
}
