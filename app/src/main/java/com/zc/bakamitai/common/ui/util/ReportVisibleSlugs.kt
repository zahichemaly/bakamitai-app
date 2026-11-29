package com.zc.bakamitai.common.ui.util

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Items past the last visible one that are reported too, so titles are ready before they scroll in. */
const val VISIBLE_LOOKAHEAD = 10

/** A fling reports only where it stops. */
val VISIBLE_DEBOUNCE: Duration = 400.milliseconds

/**
 * The lazy indexes to report: the visible ones from [first] to [last], plus [lookahead] more, never past [total].
 * Empty when nothing is laid out.
 */
fun visibleWindow(first: Int, last: Int, total: Int, lookahead: Int = VISIBLE_LOOKAHEAD): IntRange =
    if (total <= 0 || last < first) {
        IntRange.EMPTY
    } else {
        first.coerceAtLeast(0) until minOf(total, last + 1 + lookahead)
    }

/**
 * Reports the shows a lazy list shows, plus a lookahead (docs/9-anilist.md §4.8): once when first laid out, then on
 * every settled scroll and every change of what [slugsAt] returns. [slugsAt] maps a lazy index to the shows of that
 * item (a header gives none, a carousel gives all of its shows); pass a new lambda when the list changes. The scroll
 * position is read inside `snapshotFlow`, so scrolling never recomposes the caller. No I/O: the ViewModel decides
 * what to do with the slugs.
 */
@Composable
fun ReportVisibleSlugs(state: LazyListState, slugsAt: (Int) -> List<String>, onSlugs: (List<String>) -> Unit) {
    ReportWindow(
        key = state,
        window = {
            val items = state.layoutInfo.visibleItemsInfo
            val total = state.layoutInfo.totalItemsCount
            visibleWindow(items.firstOrNull()?.index ?: 0, items.lastOrNull()?.index ?: -1, total)
        },
        slugsAt = slugsAt,
        onSlugs = onSlugs,
    )
}

/** [ReportVisibleSlugs] for a lazy grid. */
@Composable
fun ReportVisibleSlugs(state: LazyGridState, slugsAt: (Int) -> List<String>, onSlugs: (List<String>) -> Unit) {
    ReportWindow(
        key = state,
        window = {
            val items = state.layoutInfo.visibleItemsInfo
            val total = state.layoutInfo.totalItemsCount
            visibleWindow(items.firstOrNull()?.index ?: 0, items.lastOrNull()?.index ?: -1, total)
        },
        slugsAt = slugsAt,
        onSlugs = onSlugs,
    )
}

@OptIn(FlowPreview::class)
@Composable
private fun ReportWindow(
    key: ScrollableState,
    window: () -> IntRange,
    slugsAt: (Int) -> List<String>,
    onSlugs: (List<String>) -> Unit,
) {
    val currentWindow by rememberUpdatedState(window)
    val currentSlugsAt by rememberUpdatedState(slugsAt)
    val currentOnSlugs by rememberUpdatedState(onSlugs)
    LaunchedEffect(key) {
        // currentSlugsAt is State: a new list (a new lambda) re-runs the block, as a scroll does.
        snapshotFlow { currentWindow().flatMap { currentSlugsAt(it) }.distinct() }
            .debounce(VISIBLE_DEBOUNCE)
            .distinctUntilChanged()
            .collect { slugs -> currentOnSlugs(slugs) }
    }
}
