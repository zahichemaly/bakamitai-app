package com.zc.bakamitai.feature.schedule.presentation.mapper

import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.ui.mapper.overriddenFor
import com.zc.bakamitai.feature.schedule.presentation.ScheduleState
import kotlinx.collections.immutable.toImmutableList

/** [this] state with the titles [overrides] replaces (docs/9-anilist.md §5.3); unchanged when there are none. */
fun ScheduleState.withTitles(overrides: TitleOverrides): ScheduleState {
    val shown = day
    if (shown == null || overrides.titles.isEmpty()) return this
    val cards = shown.cards.map { it.copy(title = it.title.overriddenFor(it.slug, overrides)) }.toImmutableList()
    return copy(day = shown.copy(cards = cards))
}
