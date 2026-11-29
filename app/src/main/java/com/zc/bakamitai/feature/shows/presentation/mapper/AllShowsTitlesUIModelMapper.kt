package com.zc.bakamitai.feature.shows.presentation.mapper

import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.ui.mapper.overriddenFor
import com.zc.bakamitai.feature.shows.presentation.AllShowsState
import kotlinx.collections.immutable.toImmutableList

/**
 * [this] state with the titles [overrides] replaces (docs/9-anilist.md §5.3); unchanged when there are none. The
 * sections, their order and the row keys stay on SubsPlease's titles.
 */
fun AllShowsState.withTitles(overrides: TitleOverrides): AllShowsState {
    if (overrides.titles.isEmpty()) return this
    val retitled = sections.map { section ->
        section.copy(
            rows = section.rows.map { it.copy(title = it.title.overriddenFor(it.slug, overrides)) }.toImmutableList(),
        )
    }
    return copy(sections = retitled.toImmutableList())
}
