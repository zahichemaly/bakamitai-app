package com.zc.bakamitai.feature.shows.domain.usecase

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.shows.domain.model.ShowIndex
import org.koin.core.annotation.Factory

/**
 * The shows of an index whose title contains the query, ignoring case (context.md §4.3: local search): the
 * SubsPlease title, or the English one in [englishTitles] (docs/9-anilist.md §5.3, so a show is found by the title
 * it is displayed with). The query is trimmed; a blank one keeps the whole index. Sections left empty are dropped;
 * the order is kept.
 */
@Factory
class FilterShowIndexUseCase {

    operator fun invoke(
        index: ShowIndex,
        query: String,
        englishTitles: Map<ShowSlug, String> = emptyMap(),
    ): ShowIndex {
        val needle = query.trim()
        if (needle.isEmpty()) return index
        val sections = index.sections.mapNotNull { section ->
            val matches = section.shows.filter { show ->
                show.title.contains(needle, ignoreCase = true) ||
                    englishTitles[show.slug]?.contains(needle, ignoreCase = true) == true
            }
            if (matches.isEmpty()) null else section.copy(shows = matches)
        }
        return ShowIndex(sections)
    }
}
