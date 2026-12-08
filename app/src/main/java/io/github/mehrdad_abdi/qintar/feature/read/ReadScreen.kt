package io.github.mehrdad_abdi.qintar.feature.read

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.Dp
import io.github.mehrdad_abdi.qintar.ui.designsystem.Breakpoints
import io.github.mehrdad_abdi.qintar.ui.designsystem.LocalScreenLayout
import io.github.mehrdad_abdi.qintar.ui.designsystem.TwoPanes
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mehrdad_abdi.qintar.R
import io.github.mehrdad_abdi.qintar.domain.model.Quran
import io.github.mehrdad_abdi.qintar.domain.model.SurahInfo
import io.github.mehrdad_abdi.qintar.feature.khatm.KhatmSummaryCard
import io.github.mehrdad_abdi.qintar.ui.common.GoToField
import io.github.mehrdad_abdi.qintar.ui.common.ayahName
import io.github.mehrdad_abdi.qintar.ui.common.displayName
import io.github.mehrdad_abdi.qintar.ui.common.surahFacts
import io.github.mehrdad_abdi.qintar.ui.designsystem.EmptyState
import io.github.mehrdad_abdi.qintar.ui.designsystem.Hairline
import io.github.mehrdad_abdi.qintar.ui.designsystem.QCard
import io.github.mehrdad_abdi.qintar.ui.designsystem.QProgressBar
import io.github.mehrdad_abdi.qintar.ui.designsystem.QintarShapes
import io.github.mehrdad_abdi.qintar.ui.designsystem.QintarType
import io.github.mehrdad_abdi.qintar.ui.designsystem.SectionHeader
import io.github.mehrdad_abdi.qintar.ui.designsystem.Sizes
import io.github.mehrdad_abdi.qintar.ui.designsystem.Spacing
import io.github.mehrdad_abdi.qintar.ui.designsystem.formatNumber
import io.github.mehrdad_abdi.qintar.ui.navigation.KhatmDetailRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.KhatmListRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.NewKhatmRoute
import io.github.mehrdad_abdi.qintar.ui.navigation.ReaderRoute

/** Test tag of the Read tab's list. */
const val READ_LIST_TAG = "read-list"

private const val MIN_PAGES_PER_ROW = 6

/**
 * The Read tab (§5.3): continue browsing, go-to, random, the khatms in progress, and the surah / juz /
 * page indexes. Everything opens the reader (or a khatm screen) through [onNavigate].
 *
 * @param onNavigate pass a route object from `ui/navigation/Routes.kt`.
 */
@Composable
fun ReadScreen(onNavigate: (route: Any) -> Unit, viewModel: ReadViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val open: (ReaderRoute?) -> Unit = { route -> if (route != null) onNavigate(route) }

    val insets = Modifier
        .fillMaxSize()
        .background(colors.background)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    if (LocalScreenLayout.current.twoPanes) {
        // A wide window (§5.12): where to start beside the index, each scrolling on its own.
        Column(insets) {
            ReadTitle()
            if (state.loading) return@Column
            TwoPanes(
                Modifier.fillMaxSize(),
                gutter = Spacing.none,
                start = { pane ->
                    LazyColumn(pane, contentPadding = PaddingValues(bottom = Spacing.xl)) {
                        startItems(state, viewModel, onNavigate, open)
                    }
                },
                end = { pane ->
                    BoxWithConstraints(pane) {
                        val columns = if (maxWidth >= Breakpoints.twoIndexColumns) 2 else 1
                        LazyColumn(Modifier.fillMaxSize().testTag(READ_LIST_TAG), contentPadding = PaddingValues(bottom = Spacing.xl)) {
                            indexItems(state, viewModel, open, columns = columns, pagesPerRow = pagesPerRow(maxWidth))
                        }
                    }
                },
            )
        }
        return
    }
    BoxWithConstraints(insets) {
        val pagesPerRow = pagesPerRow(maxWidth)
        LazyColumn(Modifier.fillMaxSize().testTag(READ_LIST_TAG), contentPadding = PaddingValues(bottom = Spacing.xl)) {
            item { ReadTitle() }
            if (state.loading) return@LazyColumn
            startItems(state, viewModel, onNavigate, open)
            indexItems(state, viewModel, open, columns = 1, pagesPerRow = pagesPerRow)
        }
    }
}

/** As many page cells as fit the width of the list, never fewer than six. */
private fun pagesPerRow(width: Dp): Int =
    ((width - Spacing.screen * 2) / (Sizes.pageCell + Spacing.xs)).toInt().coerceAtLeast(MIN_PAGES_PER_ROW)

@Composable
private fun ReadTitle() {
    Text(
        stringResource(R.string.tab_read),
        style = QintarType.Title,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = Spacing.screen, end = Spacing.screen, top = Spacing.lg, bottom = Spacing.sm),
    )
}

/** Where to start reading: where browsing stopped, Go to and random, and the khatms. */
private fun LazyListScope.startItems(
    state: ReadUiState,
    viewModel: ReadViewModel,
    onNavigate: (Any) -> Unit,
    open: (ReaderRoute?) -> Unit,
) {
    state.continueBrowsing?.let { last ->
        item(key = "continue") {
            val colors = MaterialTheme.colorScheme
            QCard(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.sm),
                onClick = { open(viewModel.continueRoute()) },
            ) {
                Text(stringResource(R.string.read_continue_browsing), style = QintarType.Label, color = colors.onSurfaceVariant)
                Text(
                    stringResource(
                        R.string.read_continue_browsing_at,
                        ayahName(last.surah, last.ayah),
                        formatNumber(last.page),
                    ),
                    style = QintarType.BodyStrong,
                    color = colors.onSurface,
                )
            }
        }
    }
    item(key = "goto") { GoToCard(state, viewModel, open) }
    item(key = "khatms") { KhatmsSection(state, onNavigate) }
}

/**
 * Surah · Juz · Page and the index itself. [columns] surahs or juz stand on a row (two on a wide
 * pane), and [pagesPerRow] page cells.
 */
private fun LazyListScope.indexItems(
    state: ReadUiState,
    viewModel: ReadViewModel,
    open: (ReaderRoute?) -> Unit,
    columns: Int,
    pagesPerRow: Int,
) {
    item(key = "tabs") {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            for ((tab, label) in listOf(
                ReadTab.SURAH to R.string.read_tab_surah,
                ReadTab.JUZ to R.string.read_tab_juz,
                ReadTab.PAGE to R.string.read_tab_page,
            )) {
                FilterChip(
                    selected = state.tab == tab,
                    onClick = { viewModel.onTab(tab) },
                    label = { Text(stringResource(label), style = QintarType.Label, modifier = Modifier.fillMaxWidth()) },
                    modifier = Modifier.weight(1f).heightIn(min = Sizes.touchTarget),
                )
            }
        }
    }
    when (state.tab) {
        ReadTab.SURAH -> {
            item(key = "filter") {
                OutlinedTextField(
                    value = state.filter,
                    onValueChange = viewModel::onFilter,
                    label = { Text(stringResource(R.string.read_filter_label)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = QintarShapes.Inner,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screen),
                )
            }
            val rows = state.visibleSurahs
            if (rows.isEmpty()) {
                item(key = "no-match") {
                    Text(
                        stringResource(R.string.read_no_match),
                        style = QintarType.Body,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(Spacing.screen),
                    )
                }
            }
            items(rows.chunked(columns), key = { "surah-${it.first().surah.number}" }) { line ->
                IndexLine(columns, line) { row -> SurahRow(row, onClick = { open(viewModel.surahRoute(row.surah.number)) }) }
            }
        }
        ReadTab.JUZ -> items(state.juz.chunked(columns), key = { "juz-${it.first().juz}" }) { line ->
            IndexLine(columns, line) { row -> JuzRow(row, onClick = { open(viewModel.juzRoute(row.juz)) }) }
        }
        ReadTab.PAGE -> items((1..Quran.PAGE_COUNT step pagesPerRow).toList(), key = { "pages-$it" }) { first ->
            PageGridRow(first, pagesPerRow, onPage = { open(viewModel.pageRoute(it)) })
        }
    }
}

/** One line of the index: [columns] entries side by side, the last line padded to the same widths. */
@Composable
private fun <T> IndexLine(columns: Int, entries: List<T>, entry: @Composable (T) -> Unit) {
    if (columns == 1) {
        entry(entries.first())
        return
    }
    Row(Modifier.fillMaxWidth()) {
        for (e in entries) Box(Modifier.weight(1f)) { entry(e) }
        repeat(columns - entries.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun GoToCard(state: ReadUiState, viewModel: ReadViewModel, open: (ReaderRoute?) -> Unit) {
    QCard(Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.sm)) {
        GoToField(
            value = state.goToInput,
            onValueChange = viewModel::onGoToInput,
            onSubmit = { open(viewModel.submitGoTo()) },
            problem = state.goToProblem,
            suggestions = state.goToSuggestions,
        )
        Spacer(Modifier.height(Spacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            OutlinedButton(
                onClick = { open(viewModel.randomAyah()) },
                modifier = Modifier.weight(1f).heightIn(min = Sizes.touchTarget),
            ) {
                Icon(Icons.Outlined.Casino, null, modifier = Modifier.size(Sizes.iconSmall))
                Spacer(Modifier.size(Spacing.sm))
                Text(stringResource(R.string.read_random_ayah), style = QintarType.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { open(viewModel.randomPage()) },
                modifier = Modifier.weight(1f).heightIn(min = Sizes.touchTarget),
            ) {
                Icon(Icons.Outlined.Casino, null, modifier = Modifier.size(Sizes.iconSmall))
                Spacer(Modifier.size(Spacing.sm))
                Text(stringResource(R.string.read_random_page), style = QintarType.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun KhatmsSection(state: ReadUiState, onNavigate: (Any) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.sm)) {
        SectionHeader(
            stringResource(R.string.read_khatms_header),
            actionLabel = stringResource(R.string.read_khatms_all),
            onAction = { onNavigate(KhatmListRoute) },
        )
        Spacer(Modifier.height(Spacing.sm))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            for (khatm in state.khatms) {
                KhatmSummaryCard(
                    item = khatm,
                    compact = true,
                    onOpen = { onNavigate(KhatmDetailRoute(khatm.id)) },
                    onContinue = { onNavigate(ReaderRoute.khatm(khatm.id)) },
                )
            }
            OutlinedButton(
                onClick = { onNavigate(NewKhatmRoute) },
                modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.touchTarget),
            ) { Text(stringResource(R.string.read_new_khatm), style = QintarType.Label) }
        }
    }
}

@Composable
private fun SurahRow(row: SurahRowState, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val language = LocalConfiguration.current.locales[0].language
    val arabicFirst = language == "fa" || language == "ar"
    val surah = row.surah
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Spacing.screen, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) { Text(formatNumber(surah.number), style = QintarType.Label, color = colors.onSurface) }
            Column(Modifier.weight(1f)) {
                Text(surah.displayName(language), style = QintarType.BodyStrong, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(surahFacts(surah), style = QintarType.Caption, color = colors.onSurfaceVariant, maxLines = 1)
            }
            Text(
                if (arabicFirst) surah.nameLatin else surah.nameAr,
                style = QintarType.Label,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // Only for a surah read today, and in place of the divider so there is never a double line.
        val coverage = row.coverage
        if (coverage != null) {
            val coverageText = stringResource(
                R.string.surah_coverage_description,
                stringResource(R.string.percent, formatNumber((coverage * 100).toInt())),
            )
            QProgressBar(
                progress = coverage,
                height = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.screen, vertical = Spacing.xs)
                    .clearAndSetSemantics { contentDescription = coverageText },
            )
            return@Column
        }
        Hairline(Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs))
    }
}

@Composable
private fun JuzRow(row: JuzRowState, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Spacing.screen, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.juz_n, formatNumber(row.juz)), style = QintarType.BodyStrong, color = colors.onSurface, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.juz_starts_at, ayahName(row.startSurah, row.start.ayah)),
                style = QintarType.Label,
                color = colors.onSurfaceVariant,
            )
        }
        Hairline(Modifier.padding(horizontal = Spacing.screen))
    }
}

@Composable
private fun PageGridRow(first: Int, perRow: Int, onPage: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.screen, vertical = Spacing.xxs), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        for (page in first until first + perRow) {
            if (page > Quran.PAGE_COUNT) {
                Spacer(Modifier.weight(1f))
                continue
            }
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = Sizes.touchTarget)
                    .clip(QintarShapes.Inner)
                    .background(colors.surfaceContainer)
                    .clickable(role = Role.Button) { onPage(page) },
                contentAlignment = Alignment.Center,
            ) { Text(formatNumber(page), style = QintarType.Numeric, color = colors.onSurface) }
        }
    }
}
