package io.github.mehrdad_abdi.qintar.feature.khatm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.mehrdad_abdi.qintar.di.IoDispatcher
import io.github.mehrdad_abdi.qintar.domain.model.AyahId
import io.github.mehrdad_abdi.qintar.domain.model.CalendarSystem
import io.github.mehrdad_abdi.qintar.domain.model.DomainFailure
import io.github.mehrdad_abdi.qintar.domain.model.SurahInfo
import io.github.mehrdad_abdi.qintar.domain.model.UserPrefs
import io.github.mehrdad_abdi.qintar.domain.model.WeekStart
import io.github.mehrdad_abdi.qintar.domain.port.PrefsStore
import io.github.mehrdad_abdi.qintar.domain.quran.QuranIndex
import io.github.mehrdad_abdi.qintar.domain.service.CalMonth
import io.github.mehrdad_abdi.qintar.domain.service.CalendarDates
import io.github.mehrdad_abdi.qintar.domain.service.KhatmCompletion
import io.github.mehrdad_abdi.qintar.domain.service.KhatmManager
import io.github.mehrdad_abdi.qintar.domain.service.KhatmPlan
import io.github.mehrdad_abdi.qintar.domain.service.KhatmPlanDay
import io.github.mehrdad_abdi.qintar.domain.service.KhatmProgress
import io.github.mehrdad_abdi.qintar.domain.service.KhatmSnapshot
import io.github.mehrdad_abdi.qintar.ui.common.calendarDatesOf
import io.github.mehrdad_abdi.qintar.ui.navigation.KhatmDetailRoute
import java.time.LocalDate
import javax.inject.Provider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class KhatmDetailPhase { LOADING, READY, NOT_FOUND }

/** A dialog the detail screen is showing. */
enum class KhatmDetailDialog { RENAME, DAILY_GOAL, DELETE, RESTART_COUNT }

data class KhatmDetailUiState(
    val phase: KhatmDetailPhase = KhatmDetailPhase.LOADING,
    val snapshot: KhatmSnapshot? = null,
    /** Page of the resume position. */
    val page: Int = 1,
    val resume: AyahId? = null,
    /** The surah of the resume position. */
    val currentSurah: SurahInfo? = null,
    /** Non-null only when it is somewhere other than [resume] (§4.6). */
    val firstUnread: AyahId? = null,
    /** The month of the khatm's calendar on screen (owner, 2026-12-08); null until loaded. */
    val calendar: KhatmCalendar? = null,
    val dialog: KhatmDetailDialog? = null,
    /** The goal dialog's text could not be read as a number above zero. */
    val goalInvalid: Boolean = false,
    /** The rename dialog's text was empty. */
    val nameMissing: Boolean = false,
) {
    val name: String get() = snapshot?.khatm?.name.orEmpty()
    val dailyPages: Float? get() = snapshot?.khatm?.dailyPages
    val completion: KhatmCompletion? get() = snapshot?.completion
    val isComplete: Boolean get() = snapshot?.isComplete == true

    /** "Start the count again" needs a goal to count against and a khatm still in progress. */
    val canRestartCount: Boolean get() = dailyPages != null && !isComplete

    /** The "today" bar exists only for a khatm with a goal, and only while it is in progress. */
    val showTodayBar: Boolean get() = dailyPages != null && !isComplete
}

/**
 * A month of a khatm's calendar: every day of [month] in the chosen calendar with what was read, what
 * the goal asked and the running balance ([KhatmPlan]). Days after today carry nothing.
 */
data class KhatmCalendar(
    val month: CalMonth,
    val days: List<KhatmPlanDay>,
    val today: LocalDate,
    /** The week-start setting; the screen resolves "System" from the locale. */
    val weekStart: WeekStart,
    val hasGoal: Boolean,
    /** The day the count was started again (owner, 2026-12-09); null = from the start. */
    val countFrom: LocalDate?,
    /**
     * Behind the goal through yesterday: the calendar offers to start the count again. Today is left
     * out, since its goal is asked of the whole day and would make every morning look behind.
     */
    val behind: Boolean,
    /**
     * The running balance through today, for the balance tile; null without a goal or once complete.
     * Unlike [behind], today counts: it is what today's cell of the calendar shows.
     */
    val balance: Double?,
    /** More than four days of the goal behind (owner, 2026-12-09): the tile's figure turns red. */
    val farBehind: Boolean,
    val canGoBack: Boolean,
    val canGoNext: Boolean,
)

/** One khatm in detail (§5.5): bars, juz strip, recent days, pace, and the edits. */
@HiltViewModel(assistedFactory = KhatmDetailViewModel.Factory::class)
class KhatmDetailViewModel @AssistedInject constructor(
    @Assisted private val route: KhatmDetailRoute,
    private val index: Provider<QuranIndex>,
    private val khatmProgress: Provider<KhatmProgress>,
    private val khatms: KhatmManager,
    private val prefs: PrefsStore,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(route: KhatmDetailRoute): KhatmDetailViewModel
    }

    private val _state = MutableStateFlow(KhatmDetailUiState())
    val state: StateFlow<KhatmDetailUiState> = _state.asStateFlow()

    /** The calendar's month; null = the khatm's last month (today's, or that of its completion). */
    private val month = MutableStateFlow<CalMonth?>(null)

    /** The calendar of the settings, and the khatm's span in it: what the month arrows step through. */
    private var dates = CalendarDates(CalendarSystem.GREGORIAN)
    private var span: ClosedRange<CalMonth>? = null

    init {
        viewModelScope.launch {
            val (idx, progress) = withContext(io) { index.get() to khatmProgress.get() }
            combine(progress.observe(route.khatmId), prefs.prefs, month) { snapshot, p, m -> Triple(snapshot, p, m) }.collect { (snapshot, p, m) ->
                if (snapshot == null) {
                    _state.update { it.copy(phase = KhatmDetailPhase.NOT_FOUND, snapshot = null, dialog = null) }
                } else {
                    _state.update {
                        it.copy(
                            phase = KhatmDetailPhase.READY,
                            snapshot = snapshot,
                            page = idx.pageOf(snapshot.resume ?: AyahId.LAST),
                            resume = snapshot.resume,
                            currentSurah = idx.surah(snapshot.currentSurah),
                            firstUnread = snapshot.firstUnread.takeIf { snapshot.firstUnreadDiffersFromResume },
                            calendar = calendar(snapshot, p, m),
                        )
                    }
                }
            }
        }
    }

    private fun calendar(snapshot: KhatmSnapshot, p: UserPrefs, requested: CalMonth?): KhatmCalendar {
        val chosen = calendarDatesOf(p)
        // Another calendar names other months: back to the last one.
        val changed = chosen.system != dates.system
        if (changed) month.value = null
        dates = chosen
        val today = snapshot.today
        val last = chosen.monthOf(snapshot.completion?.completedDay ?: today)
        val firstDay = minOf(snapshot.khatm.startedDay, snapshot.days.firstOrNull()?.day ?: today)
        val first = minOf(chosen.monthOf(firstDay), last)
        span = first..last
        val shown = requested?.takeIf { !changed && it in first..last } ?: last
        val from = chosen.firstDay(shown)
        val to = chosen.lastDay(shown)
        val completedDay = snapshot.completion?.completedDay
        val yesterday = today.minusDays(1)
        val goal = snapshot.khatm.dailyPages?.toDouble()
        val balanceToday = if (completedDay != null) null
        else KhatmPlan.days(snapshot.khatm, snapshot.days, today, today, today, completedDay).single().balance
        val balanceYesterday = KhatmPlan.days(snapshot.khatm, snapshot.days, yesterday, yesterday, today, completedDay).single().balance
        return KhatmCalendar(
            month = shown,
            days = KhatmPlan.days(snapshot.khatm, snapshot.days, from, to, today, completedDay),
            today = today,
            weekStart = p.weekStart,
            hasGoal = snapshot.khatm.dailyPages != null,
            countFrom = snapshot.khatm.countFrom,
            behind = (balanceYesterday ?: 0.0) < -BEHIND_EPSILON,
            balance = balanceToday,
            farBehind = goal != null && balanceToday != null && balanceToday < -FAR_BEHIND_DAYS * goal - BEHIND_EPSILON,
            canGoBack = shown > first,
            canGoNext = shown < last,
        )
    }

    fun onPreviousMonth() {
        val range = span ?: return
        val current = _state.value.calendar?.month ?: return
        dates.plus(current, -1).takeIf { it >= range.start }?.let { month.value = it }
    }

    fun onNextMonth() {
        val range = span ?: return
        val current = _state.value.calendar?.month ?: return
        dates.plus(current, 1).takeIf { it <= range.endInclusive }?.let { month.value = it }
    }

    fun onDialog(dialog: KhatmDetailDialog?) {
        _state.update { it.copy(dialog = dialog, goalInvalid = false, nameMissing = false) }
    }

    fun onRename(name: String) {
        if (name.isBlank()) {
            _state.update { it.copy(nameMissing = true) }
            return
        }
        act { khatms.rename(route.khatmId, name) }
        onDialog(null)
    }

    /** [text] empty removes the goal; Persian and Arabic digits are accepted. */
    fun onSetDailyPages(text: String) {
        val trimmed = text.trim()
        val pages = if (trimmed.isEmpty()) null else NewKhatmViewModel.parsePages(trimmed)
        if (trimmed.isNotEmpty() && pages == null) {
            _state.update { it.copy(goalInvalid = true) }
            return
        }
        act { khatms.setDailyPages(route.khatmId, pages) }
        onDialog(null)
    }

    /** "Start the count again" (owner, 2026-12-09), after the confirmation: the balance runs from today. */
    fun onRestartCount() {
        onDialog(null)
        act { khatms.restartCount(route.khatmId) }
    }

    /** "Count from the start": takes the restart back. */
    fun onCountFromStart() = act { khatms.countFromStart(route.khatmId) }

    /** Removes the khatm only; the readings stay in the log. The screen leaves when the khatm is gone. */
    fun onDelete() {
        onDialog(null)
        act { khatms.delete(route.khatmId) }
    }

    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (_: DomainFailure) {
            }
        }
    }
}

/** A balance this far below zero is behind; fractional pages leave dust. */
private const val BEHIND_EPSILON = 0.05

/** Behind by more than this many days of the goal, the balance shows in the error colour. */
private const val FAR_BEHIND_DAYS = 4

/** Date helper kept next to the model: the day a khatm started. */
val KhatmDetailUiState.startedDay: LocalDate? get() = snapshot?.khatm?.startedDay
