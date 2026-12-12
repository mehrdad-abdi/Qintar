package io.github.mehrdad_abdi.qintar.feature.today

import io.github.mehrdad_abdi.qintar.ui.common.MessageHost
import io.github.mehrdad_abdi.qintar.ui.common.showUndo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import io.github.mehrdad_abdi.qintar.ui.navigation.DayDetailRoute
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mehrdad_abdi.qintar.R
import io.github.mehrdad_abdi.qintar.domain.service.BookmarkState
import io.github.mehrdad_abdi.qintar.feature.insights.LogReadingSheet
import io.github.mehrdad_abdi.qintar.feature.insights.LogReadingViewModel
import io.github.mehrdad_abdi.qintar.feature.insights.LogResult
import io.github.mehrdad_abdi.qintar.domain.service.CoverageBar
import io.github.mehrdad_abdi.qintar.domain.service.GroupState
import io.github.mehrdad_abdi.qintar.ui.common.bookmarkTitleText
import io.github.mehrdad_abdi.qintar.ui.common.number
import io.github.mehrdad_abdi.qintar.ui.common.pagesText
import io.github.mehrdad_abdi.qintar.ui.common.rankCaption
import io.github.mehrdad_abdi.qintar.ui.common.rankReachedText
import io.github.mehrdad_abdi.qintar.ui.common.surahName
import io.github.mehrdad_abdi.qintar.ui.designsystem.BookmarkRow
import io.github.mehrdad_abdi.qintar.ui.designsystem.EmptyState
import io.github.mehrdad_abdi.qintar.ui.designsystem.GroupHeader
import io.github.mehrdad_abdi.qintar.ui.designsystem.Hairline
import io.github.mehrdad_abdi.qintar.ui.designsystem.ProgressRing
import io.github.mehrdad_abdi.qintar.ui.designsystem.QCard
import io.github.mehrdad_abdi.qintar.ui.designsystem.QintarTheme
import io.github.mehrdad_abdi.qintar.ui.designsystem.QintarType
import io.github.mehrdad_abdi.qintar.ui.designsystem.RankChip
import io.github.mehrdad_abdi.qintar.ui.designsystem.RankLadder
import io.github.mehrdad_abdi.qintar.ui.designsystem.ReadState
import io.github.mehrdad_abdi.qintar.ui.designsystem.RingCount
import io.github.mehrdad_abdi.qintar.ui.designsystem.SectionHeader
import io.github.mehrdad_abdi.qintar.ui.designsystem.Sizes
import io.github.mehrdad_abdi.qintar.ui.designsystem.Spacing
import io.github.mehrdad_abdi.qintar.ui.designsystem.StackedProgressRow
import io.github.mehrdad_abdi.qintar.ui.designsystem.WeekDayUi
import io.github.mehrdad_abdi.qintar.ui.designsystem.WeekStrip
import io.github.mehrdad_abdi.qintar.ui.designsystem.LocalScreenLayout
import io.github.mehrdad_abdi.qintar.ui.designsystem.TwoPanes
import io.github.mehrdad_abdi.qintar.ui.designsystem.ayahCount
import io.github.mehrdad_abdi.qintar.ui.designsystem.formatNumber
import io.github.mehrdad_abdi.qintar.ui.designsystem.localizeDigits
import io.github.mehrdad_abdi.qintar.ui.navigation.BookmarksRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.InsightsRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.KhatmListRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.NewKhatmRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.ReadRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.ReaderRoute
import io.github.mehrdad_abdi.qintar.feature.settings.MigrationNoticeCard
import io.github.mehrdad_abdi.qintar.feature.settings.MigrationNoticeViewModel
import io.github.mehrdad_abdi.qintar.ui.navigation.SettingsRoute
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Test tag of Today's scrolling column. */
const val TODAY_CONTENT_TAG = "today-content"

/** Test tag of the "Log reading" button. */
/** Test tag of the "Today's readings" link. */
const val TODAY_READINGS_TAG = "today-readings"
const val TODAY_DATE_TAG = "today-date"

const val TODAY_LOG_TAG = "today-log-reading"

/**
 * Today (§5.2): the day's count and rank, the streak, the khatm to continue and the bookmarks that
 * are due now.
 *
 * @param onNavigate pass a route object from `ui/navigation/Routes.kt`.
 */
@Composable
fun TodayScreen(
    onNavigate: (route: Any) -> Unit,
    viewModel: TodayViewModel = hiltViewModel(),
    /** The manual log's view model; only asked for when the "Log reading" sheet opens. */
    logViewModel: @Composable () -> LogReadingViewModel = { hiltViewModel() },
    /** The "carried over from the previous version" card's view model; null (the default) shows no card. */
    migrationNotice: @Composable () -> MigrationNoticeViewModel? = { null },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    var logging by rememberSaveable { mutableStateOf(false) }
    var logged by remember { mutableStateOf<Pair<LogResult, LogReadingViewModel>?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val undoLabel = stringResource(R.string.action_undo)
    val loggedMessage = logged?.first?.let { stringResource(R.string.log_snack_added_today, ayahCount(it.count)) }
    LaunchedEffect(logged) {
        val (result, logViewModel) = logged ?: return@LaunchedEffect
        val outcome = snackbar.showUndo(loggedMessage.orEmpty(), undoLabel)
        if (outcome == SnackbarResult.ActionPerformed) logViewModel.onUndo(result)
        logged = null
    }
    LaunchedEffect(state.reachedRank) {
        if (state.reachedRank != null) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    Box(Modifier.fillMaxSize().background(colors.background)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            if (state.loading) return@Column
            val notice = migrationNotice()
            val onLog = { logging = true }
            if (LocalScreenLayout.current.twoPanes) {
                // A wide window (§5.12): the day beside what to read next, each scrolling on its own.
                TodayHeader(state, onNavigate, viewModel)
                TwoPanes(
                    Modifier.fillMaxSize().padding(horizontal = Spacing.screen),
                    start = { pane ->
                        Column(
                            pane.verticalScroll(rememberScrollState()).testTag(TODAY_CONTENT_TAG),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(Modifier.height(Spacing.sm))
                            TodayHero(state, onNavigate, viewModel)
                            Spacer(Modifier.height(Spacing.xl))
                        }
                    },
                    end = { pane ->
                        Column(pane.verticalScroll(rememberScrollState())) {
                            // Its gap below is part of the card, so a hidden notice leaves none.
                            notice?.let { MigrationNoticeCard(it, Modifier.padding(bottom = Spacing.betweenSections)) }
                            TodayPlans(state, onNavigate, viewModel)
                            Spacer(Modifier.height(Spacing.xl))
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                BrowseButton(onNavigate, Modifier.weight(1f))
                                LogButton(onLog, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(Spacing.xl))
                        }
                    },
                )
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag(TODAY_CONTENT_TAG)) {
                    TodayHeader(state, onNavigate, viewModel)
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        notice?.let {
                            Spacer(Modifier.height(Spacing.md))
                            MigrationNoticeCard(it)
                        }
                        Spacer(Modifier.height(Spacing.lg))
                        TodayHero(state, onNavigate, viewModel)
                        Spacer(Modifier.height(Spacing.betweenSections))
                        TodayPlans(state, onNavigate, viewModel)
                        Spacer(Modifier.height(Spacing.xl))
                        BrowseButton(onNavigate, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(Spacing.sm))
                        LogButton(onLog, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(Spacing.xl))
                    }
                }
            }
        }
        MessageHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    if (logging) {
        val log = logViewModel()
        LogReadingSheet(
            viewModel = log,
            day = null,
            onDismiss = { logging = false },
            onLogged = { logged = it to log },
        )
    }
}

/** The date (a tap re-checks the day) and the way to Settings. */
@Composable
private fun TodayHeader(state: TodayUiState, onNavigate: (Any) -> Unit, viewModel: TodayViewModel) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.screen, end = Spacing.sm, top = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            io.github.mehrdad_abdi.qintar.ui.common.calendarDate(state.day, weekday = true, year = false),
            style = QintarType.Title,
            color = colors.onSurface,
            // A tap re-checks the day: after a night in the background it may be stale (notes item 41).
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = stringResource(R.string.today_refresh), onClick = viewModel::onRefreshDay)
                .testTag(TODAY_DATE_TAG),
        )
        IconButton(onClick = { onNavigate(SettingsRoute) }, modifier = Modifier.size(Sizes.touchTarget)) {
            Icon(Icons.Outlined.Settings, stringResource(R.string.screen_settings), tint = colors.onSurfaceVariant)
        }
    }
}

/** The day itself: count, ring, rank and ladder, the way to today's readings, and the week. */
@Composable
private fun ColumnScope.TodayHero(state: TodayUiState, onNavigate: (Any) -> Unit, viewModel: TodayViewModel) {
    val locale = LocalConfiguration.current.locales[0]
    Column(
        Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.today_refresh), onClick = viewModel::onRefreshDay),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { RankSummary(state) }
    // Every reading of today, where an unwanted one is deleted (owner, 2026-11-22).
    TextButton(
        onClick = { onNavigate(DayDetailRoute(state.day.toString())) },
        modifier = Modifier.heightIn(min = Sizes.touchTarget).testTag(TODAY_READINGS_TAG),
    ) { Text(stringResource(R.string.todays_readings), style = QintarType.Label) }
    Spacer(Modifier.height(Spacing.md))
    StreakCard(state, locale, onClick = { onNavigate(InsightsRoute) })
}

/** What to read next: the khatm to continue and the bookmarks. */
@Composable
private fun TodayPlans(state: TodayUiState, onNavigate: (Any) -> Unit, viewModel: TodayViewModel) {
    KhatmSection(state, onNavigate, viewModel)
    Spacer(Modifier.height(Spacing.betweenSections))
    NowSection(state, onNavigate)
}

@Composable
private fun BrowseButton(onNavigate: (Any) -> Unit, modifier: Modifier) {
    OutlinedButton(
        onClick = { onNavigate(ReadRoute) },
        modifier = modifier.heightIn(min = Sizes.touchTarget),
        border = BorderStroke(Sizes.hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Icon(Icons.AutoMirrored.Outlined.MenuBook, null, modifier = Modifier.size(Sizes.iconSmall))
        Spacer(Modifier.size(Spacing.sm))
        Text(stringResource(R.string.today_browse_quran), style = QintarType.Label)
    }
}

@Composable
private fun LogButton(onLog: () -> Unit, modifier: Modifier) {
    OutlinedButton(
        onClick = onLog,
        modifier = modifier.heightIn(min = Sizes.touchTarget).testTag(TODAY_LOG_TAG),
        border = BorderStroke(Sizes.hairline, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Icon(Icons.Outlined.EditNote, null, modifier = Modifier.size(Sizes.iconSmall))
        Spacer(Modifier.size(Spacing.sm))
        Text(stringResource(R.string.today_log_reading), style = QintarType.Label)
    }
}

@Composable
private fun ColumnScope.RankSummary(state: TodayUiState) {
    val progress = state.rank
    val distance = rankCaption(progress)
    val target = progress.next
    ProgressRing(
        progress = progress.ringFraction,
        size = if (LocalScreenLayout.current.short) Sizes.ringShort else Sizes.ring,
        contentDescription = "${formatNumber(progress.count)}, $distance",
    ) {
        RingCount(
            count = progress.count,
            caption = target?.let { stringResource(R.string.ring_of_next, formatNumber(it.threshold)) }.orEmpty(),
            secondaryCaption = distance.ifEmpty { null },
        )
    }
    Spacer(Modifier.height(Spacing.xl))
    val reached = state.reachedRank
    if (reached != null) {
        Text(rankReachedText(reached), style = QintarType.BodyStrong, color = QintarTheme.extendedColors.goldInk)
        Spacer(Modifier.height(Spacing.md))
    }
    if (progress.rank.number > 0) {
        RankChip(rank = progress.rank.number)
        Spacer(Modifier.height(Spacing.xl))
    }
    RankLadder(
        currentRank = progress.rank.number,
        goalRank = progress.goal?.number,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg),
    )
}

@Composable
private fun StreakCard(state: TodayUiState, locale: Locale, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val streak = state.streak
    QCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(Icons.Outlined.LocalFireDepartment, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(Sizes.iconSmall))
            Text(
                when {
                    streak.current == 0 -> stringResource(R.string.today_streak_none)
                    streak.atRisk -> stringResource(R.string.today_streak_at_risk, formatNumber(streak.current))
                    else -> stringResource(R.string.today_streak_days, formatNumber(streak.current))
                },
                style = QintarType.Label,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Spacing.md))
        val days = state.week.map { d ->
            val name = d.day.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            WeekDayUi(
                label = d.day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
                rank = d.rank.number,
                count = d.total,
                isToday = d.isToday,
                isFuture = d.isFuture,
                contentDescription = stringResource(R.string.week_day_description, name, formatNumber(d.total)),
            )
        }
        WeekStrip(days)
    }
}

@Composable
private fun percent(bar: CoverageBar): String =
    stringResource(R.string.percent, formatNumber((bar.fraction * 100).toInt()))

@Composable
private fun KhatmSection(state: TodayUiState, onNavigate: (Any) -> Unit, viewModel: TodayViewModel) {
    val colors = MaterialTheme.colorScheme
    val khatm = state.khatm
    if (khatm == null) {
        QCard(Modifier.fillMaxWidth()) {
            // The New khatm screen, as everywhere else (owner, 2026-12-12): name, start and goal are asked.
            EmptyState(
                title = stringResource(R.string.today_no_khatm_title),
                message = stringResource(R.string.today_no_khatm_message),
                icon = Icons.Outlined.AutoStories,
                actionLabel = stringResource(R.string.today_start_khatm),
                onAction = { onNavigate(NewKhatmRoute) },
            )
        }
        return
    }
    SectionHeader(
        stringResource(R.string.today_continue_khatm),
        actionLabel = stringResource(R.string.read_khatms_all),
        onAction = { onNavigate(KhatmListRoute) },
    )
    Spacer(Modifier.height(Spacing.sm))
    QCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(khatm.name, style = QintarType.BodyStrong, color = colors.onSurface, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.page_n, formatNumber(khatm.page)), style = QintarType.Numeric, color = colors.onSurfaceVariant)
        }
        Spacer(Modifier.height(Spacing.md))
        if (khatm.dailyPages != null) {
            StackedProgressRow(
                progress = (khatm.todayGoalFraction ?: 0f).coerceIn(0f, 1f),
                valueText = stringResource(R.string.khatm_today_pages, formatNumber(khatm.todayPages), pagesText(khatm.dailyPages.toDouble())),
                label = stringResource(R.string.today_label),
            )
            Spacer(Modifier.height(Spacing.sm))
        }
        StackedProgressRow(surahName(khatm.surah), percent(khatm.surahBar), khatm.surahBar.fraction)
        Spacer(Modifier.height(Spacing.sm))
        StackedProgressRow(stringResource(R.string.juz_n, formatNumber(khatm.juz)), percent(khatm.juzBar), khatm.juzBar.fraction)
        Spacer(Modifier.height(Spacing.sm))
        StackedProgressRow(stringResource(R.string.khatm_whole_quran), percent(khatm.whole), khatm.whole.fraction)
        Spacer(Modifier.height(Spacing.lg))
        Button(
            onClick = { onNavigate(ReaderRoute.khatm(khatm.id)) },
            modifier = Modifier.align(Alignment.End).heightIn(min = Sizes.touchTarget),
            contentPadding = PaddingValues(horizontal = Spacing.xxl),
        ) { Text(stringResource(R.string.action_continue), style = QintarType.Label) }
    }
    for (other in state.otherKhatms) {
        Spacer(Modifier.height(Spacing.sm))
        QCard(Modifier.fillMaxWidth(), onClick = { onNavigate(ReaderRoute.khatm(other.id)) }) {
            StackedProgressRow(other.name, percent(other.whole), other.whole.fraction)
        }
    }
}

private fun readState(started: Boolean, done: Boolean) = when {
    done -> ReadState.Done
    started -> ReadState.Partial
    else -> ReadState.NotRead
}

@Composable
private fun trailing(item: BookmarkState): String {
    val p = item.progress
    return if (p.repeatTarget > 1 || p.started) {
        stringResource(R.string.progress_of, formatNumber(p.readings), formatNumber(p.required))
    } else {
        ayahCount(item.bookmark.range.size)
    }
}

@Composable
private fun NowSection(state: TodayUiState, onNavigate: (Any) -> Unit) {
    val colors = MaterialTheme.colorScheme
    if (state.now.isEmpty()) {
        if (!state.hasBookmarks) {
            QCard(Modifier.fillMaxWidth()) {
                EmptyState(
                    title = stringResource(R.string.today_no_bookmarks_title),
                    message = stringResource(R.string.today_no_bookmarks_message),
                    icon = Icons.Outlined.BookmarkBorder,
                    actionLabel = stringResource(R.string.today_open_bookmarks),
                    onAction = { onNavigate(BookmarksRoute) },
                )
            }
        } else {
            SectionHeader(stringResource(R.string.today_available_now))
            Spacer(Modifier.height(Spacing.sm))
            QCard(Modifier.fillMaxWidth(), onClick = { onNavigate(BookmarksRoute) }) {
                Text(stringResource(R.string.today_nothing_due), style = QintarType.Body, color = colors.onSurfaceVariant)
            }
        }
        return
    }
    SectionHeader(
        stringResource(R.string.today_available_now),
        trailing = stringResource(R.string.today_n_left, formatNumber(state.remainingNow)),
    )
    Spacer(Modifier.height(Spacing.sm))
    QCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = Spacing.xs)) {
        state.now.forEachIndexed { i, section ->
            if (i > 0) Hairline(Modifier.padding(horizontal = Spacing.card, vertical = Spacing.xs))
            val group = section.group
            if (group != null) {
                GroupHeader(
                    name = group.group.name,
                    state = readState(group.progress.started, group.progress.done),
                    onRead = { onNavigate(ReaderRoute.group(group.group.id)) },
                )
            }
            for (item in section.items) {
                BookmarkRow(
                    title = bookmarkTitleText(item.title),
                    state = readState(item.state.progress.started, item.state.progress.done),
                    onClick = { onNavigate(ReaderRoute.bookmark(item.state.bookmark.id)) },
                    trailing = trailing(item.state),
                    progress = item.state.progress.fraction,
                )
            }
        }
        if (state.hasMoreNow) {
            Hairline(Modifier.padding(horizontal = Spacing.card, vertical = Spacing.xs))
            TextButton(onClick = { onNavigate(BookmarksRoute) }, modifier = Modifier.padding(horizontal = Spacing.sm)) {
                Text(stringResource(R.string.today_show_all))
            }
        }
    }
}
