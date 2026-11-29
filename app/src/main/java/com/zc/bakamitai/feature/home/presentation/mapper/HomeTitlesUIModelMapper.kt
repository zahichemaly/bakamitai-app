package com.zc.bakamitai.feature.home.presentation.mapper

import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.ui.mapper.overriddenFor
import com.zc.bakamitai.feature.home.presentation.HomeState
import kotlinx.collections.immutable.toImmutableList

/** [this] state with the titles [overrides] replaces (docs/9-anilist.md §5.3); unchanged when there are none. */
fun HomeState.withTitles(overrides: TitleOverrides): HomeState {
    if (overrides.titles.isEmpty()) return this
    return copy(
        upcoming = upcoming.map { it.copy(title = it.title.overriddenFor(it.slug, overrides)) }.toImmutableList(),
        latest = latest.map { it.copy(title = it.title.overriddenFor(it.slug, overrides)) }.toImmutableList(),
    )
}
