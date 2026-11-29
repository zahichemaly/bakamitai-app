package com.zc.bakamitai.feature.anilist.domain.model

/** A search result, with only what the matcher scores (docs/anilist-api.md §3.1). */
data class MatchCandidate(
    val id: AniListId,
    val malId: Int?,
    val titles: AniListTitles,
    val synonyms: List<String>,
    val format: MediaFormat?,
    val status: MediaStatus?,
    val season: MediaSeason?,
    val seasonYear: Int?,
    val startYear: Int?,
)
