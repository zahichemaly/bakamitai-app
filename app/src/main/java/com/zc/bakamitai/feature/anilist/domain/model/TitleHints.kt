package com.zc.bakamitai.feature.anilist.domain.model

/**
 * What the matcher reads from a SubsPlease title (docs/9-anilist.md §4.2).
 *
 * @property searchTitle the title without its season, year and part markers.
 * @property fallbackTitle a second query for when [searchTitle] finds nothing (no " - subtitle", no parentheses),
 * or `null` when it would be the same query.
 */
data class TitleHints(
    val searchTitle: String,
    val fallbackTitle: String?,
    val seasonNumber: Int?,
    val year: Int?,
    val format: MediaFormat?,
)
