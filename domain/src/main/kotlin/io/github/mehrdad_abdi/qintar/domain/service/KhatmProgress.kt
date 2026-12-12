package io.github.mehrdad_abdi.qintar.domain.service

import io.github.mehrdad_abdi.qintar.domain.model.AyahId
import io.github.mehrdad_abdi.qintar.domain.model.AyahRange
import io.github.mehrdad_abdi.qintar.domain.model.Khatm
import io.github.mehrdad_abdi.qintar.domain.model.Quran
import io.github.mehrdad_abdi.qintar.domain.model.ReadContext
import io.github.mehrdad_abdi.qintar.domain.model.ReadEvent
import io.github.mehrdad_abdi.qintar.domain.port.KhatmStore
import io.github.mehrdad_abdi.qintar.domain.port.ReadLogStore
import io.github.mehrdad_abdi.qintar.domain.quran.QuranIndex
import io.github.mehrdad_abdi.qintar.domain.time.DayClock
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.ceil
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** A part of the Quran and how much of it a khatm has covered. */
data class CoverageBar(val covered: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else covered.toFloat() / total
}

/**
 * One reading day of a khatm (R-KHT-3). Only first readings count (owner, 2026-12-12): the khatm's goal
 * is new pages, so reading an ayah of the khatm again counts for the day's total but not here.
 */
data class KhatmDay(
    val day: LocalDate,
    /** Ayahs read for the first time in this khatm that day. */
    val ayahs: Int,
    /** Pages finished that day: a page counts on the day its last unread ayah is read (owner, 2026-12-12). */
    val pages: Int,
)

/** Shown on the completion screen. */
data class KhatmCompletion(
    val startedDay: LocalDate,
    val completedDay: LocalDate,
    /** Inclusive of both the first and the last day. */
    val daysTaken: Int,
    val averageAyahsPerDay: Double,
)

/** Everything derived about one khatm at one moment. Nothing here is stored. */
data class KhatmSnapshot(
    val khatm: Khatm,
    val today: LocalDate,
    val coveredAyahs: Int,
    /**
     * The ayah after the most recently covered one (a re-reading moves nothing, owner 2026-12-12); null
     * when that was the last ayah of the Quran and nothing is left unread.
     */
    val resume: AyahId?,
    /** The smallest uncovered ayah; null when complete. */
    val firstUnread: AyahId?,
    val isComplete: Boolean,
    /** Moment of the newest event in this khatm; null before the first. */
    val lastActivity: Instant?,
    val days: List<KhatmDay>,
    /** Surah number and bar for the surah containing the resume position. */
    val currentSurah: Int,
    val surahBar: CoverageBar,
    val currentJuz: Int,
    val juzBar: CoverageBar,
    /** Covered share of each of the 30 juz, for the strip in Khatm detail. */
    val juzCoverage: List<Float>,
    /** Pages with an ayah still unread. */
    val remainingPages: Int,
    /** Null when complete, or when there is neither a goal nor any reading to estimate a pace from. */
    val projectedFinish: LocalDate?,
    val completion: KhatmCompletion?,
) {
    val wholeBar: CoverageBar get() = CoverageBar(coveredAyahs, Quran.AYAH_COUNT)

    val progress: Float get() = wholeBar.fraction

    val todayAyahs: Int get() = days.lastOrNull { it.day == today }?.ayahs ?: 0

    /** Pages finished today in this khatm. */
    val todayPages: Int get() = days.lastOrNull { it.day == today }?.pages ?: 0

    /** Pages finished today ÷ the daily goal. Null (bar hidden) without a goal; may exceed 1. */
    val todayGoalFraction: Float? get() = khatm.dailyPages?.let { todayPages / it }

    /** Today's pages have reached the daily goal (false without one). */
    val todayGoalMet: Boolean get() = khatm.dailyPages?.let { todayPages >= it } ?: false

    /** "First unread" is offered as a jump only when it is somewhere else than the resume position. */
    val firstUnreadDiffersFromResume: Boolean get() = firstUnread != null && firstUnread != resume
}

/** Coverage, position, statistics and pace of khatms (§4.6), always derived from the log. */
class KhatmProgress @Inject constructor(
    private val log: ReadLogStore,
    private val khatms: KhatmStore,
    private val index: QuranIndex,
    private val clock: DayClock,
) {
    /** Emits null while the khatm does not exist (for example after it is deleted). */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(khatmId: Long): Flow<KhatmSnapshot?> =
        khatms.observeKhatms().map { list -> list.firstOrNull { it.id == khatmId } }.distinctUntilChanged()
            .flatMapLatest { khatm -> if (khatm == null) flowOf(null) else observe(khatm) }

    private fun observe(khatm: Khatm): Flow<KhatmSnapshot> {
        val context = ReadContext.Khatm(khatm.id)
        return combine(
            log.observeFirstEvents(context),
            log.observeNewestEvent(context),
            clock.todayFlow,
        ) { firstEvents, newest, today -> compute(khatm, firstEvents, newest, today, index) }
    }

    suspend fun snapshot(khatmId: Long): KhatmSnapshot? = observe(khatmId).first()

    /**
     * Khatms still in progress, most recent activity first. The first one is the "primary" khatm that
     * Today shows in full.
     */
    fun observeActive(): Flow<List<KhatmSnapshot>> = observeAll().map { all ->
        all.filter { it.khatm.completedAt == null }
            .sortedWith(compareByDescending<KhatmSnapshot> { it.lastActivity ?: Instant.MIN }
                .thenByDescending { it.khatm.startedDay }
                .thenByDescending { it.khatm.id })
    }

    /** Finished khatms, newest completion first: read-only history. */
    fun observeCompleted(): Flow<List<KhatmSnapshot>> = observeAll().map { all ->
        all.filter { it.khatm.completedAt != null }.sortedByDescending { it.khatm.completedAt }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeAll(): Flow<List<KhatmSnapshot>> = khatms.observeKhatms().flatMapLatest { list ->
        if (list.isEmpty()) flowOf(emptyList()) else combine(list.map(::observe)) { it.toList() }
    }

    companion object {
        /**
         * How much of [range] a khatm covers, by the same rule as its bars: an ayah with an event of the
         * khatm, or one before where the khatm was started from. The reader uses it for the surah and juz
         * on screen, which need not be those of the resume position.
         */
        fun coverage(range: AyahRange, covered: Set<AyahId>, assumedCoveredUpTo: Int): CoverageBar =
            CoverageBar(range.ids.count { it <= assumedCoveredUpTo || AyahId(it) in covered }, range.size)

        /** Days of reading the pace is averaged over when the khatm has no daily goal. */
        const val PACE_WINDOW_DAYS = 7

        /**
         * The derivation itself. A khatm counts each ayah once, on its first reading (owner, 2026-12-12):
         * position, days and pages come from [firstEvents] alone; reading again is still a reading for
         * the day's total, but no progress in the khatm.
         *
         * @param firstEvents each ayah's first event in this khatm (see [ReadLogStore.observeFirstEvents]).
         * @param newest the khatm's most recently recorded event, re-readings included: its last activity.
         */
        fun compute(
            khatm: Khatm,
            firstEvents: List<ReadEvent>,
            newest: ReadEvent?,
            today: LocalDate,
            index: QuranIndex,
        ): KhatmSnapshot {
            val assumed = khatm.assumedCoveredUpTo
            val covered = BooleanArray(Quran.AYAH_COUNT + 1)
            for (id in 1..assumed) covered[id] = true
            // Day an ayah was first read; an ayah of the assumed start read later is no progress.
            val firstDay = arrayOfNulls<LocalDate>(Quran.AYAH_COUNT + 1)
            var newestFirst: ReadEvent? = null
            for (event in firstEvents) {
                val id = event.ayahId.value
                if (id <= assumed) continue
                covered[id] = true
                firstDay[id] = event.day
                if (newestFirst == null || compareValuesBy(event, newestFirst, { it.readAt }, { it.id }) > 0) newestFirst = event
            }

            var coveredCount = 0
            var firstUnread = 0
            for (id in 1..Quran.AYAH_COUNT) {
                if (covered[id]) coveredCount++ else if (firstUnread == 0) firstUnread = id
            }
            val complete = coveredCount == Quran.AYAH_COUNT
            val firstUnreadId = AyahId.orNull(firstUnread)

            // A page is finished on the day its last unread ayah is first read; a page wholly within the
            // assumed start was never read in this khatm and counts on no day.
            var remainingPages = 0
            val finishedOn = HashMap<LocalDate, Int>()
            for (page in 1..Quran.PAGE_COUNT) {
                var finished: LocalDate? = null
                var unread = false
                for (id in index.pageRange(page).ids) {
                    if (!covered[id]) { unread = true; break }
                    val day = firstDay[id] ?: continue
                    if (finished == null || day > finished) finished = day
                }
                when {
                    unread -> remainingPages++
                    finished != null -> finishedOn.merge(finished, 1, Int::plus)
                }
            }

            // Only a newly covered ayah moves the resume position; with none yet it is the start chosen for the khatm.
            val resume = if (newestFirst != null) {
                newestFirst.ayahId.next() ?: firstUnreadId
            } else {
                AyahId.orNull(assumed + 1)
            }

            val position = resume ?: AyahId.LAST
            val surah = index.ref(position).surah
            val juz = index.juzOf(position)
            fun bar(range: AyahRange) = CoverageBar(range.ids.count { covered[it] }, range.size)

            val ayahsOn = firstDay.filterNotNull().groupingBy { it }.eachCount()
            val days = (ayahsOn.keys + finishedOn.keys).sorted().map { day ->
                KhatmDay(day = day, ayahs = ayahsOn[day] ?: 0, pages = finishedOn[day] ?: 0)
            }

            val pagesPerDay: Double? = khatm.dailyPages?.toDouble()
                ?: days.takeLast(PACE_WINDOW_DAYS).takeIf { it.isNotEmpty() }?.map { it.pages.toDouble() }?.average()
            val projectedFinish = if (complete || pagesPerDay == null || pagesPerDay <= 0.0) {
                null
            } else {
                today.plusDays(ceil(remainingPages / pagesPerDay).toLong())
            }

            val completion = if (complete) {
                // A khatm restored without its completion moment still gets a screen: its last reading day.
                val completedDay = days.lastOrNull()?.day ?: khatm.startedDay
                val daysTaken = (ChronoUnit.DAYS.between(khatm.startedDay, completedDay).toInt() + 1).coerceAtLeast(1)
                KhatmCompletion(
                    startedDay = khatm.startedDay,
                    completedDay = completedDay,
                    daysTaken = daysTaken,
                    averageAyahsPerDay = (Quran.AYAH_COUNT - khatm.assumedCoveredUpTo).toDouble() / daysTaken,
                )
            } else {
                null
            }

            return KhatmSnapshot(
                khatm = khatm,
                today = today,
                coveredAyahs = coveredCount,
                resume = resume,
                firstUnread = firstUnreadId,
                isComplete = complete,
                lastActivity = newest?.readAt,
                days = days,
                currentSurah = surah,
                surahBar = bar(index.surahRange(surah)),
                currentJuz = juz,
                juzBar = bar(index.juzRange(juz)),
                juzCoverage = (1..Quran.JUZ_COUNT).map { bar(index.juzRange(it)).fraction },
                remainingPages = remainingPages,
                projectedFinish = projectedFinish,
                completion = completion,
            )
        }
    }
}
