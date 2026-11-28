package com.zc.bakamitai.feature.anilist.domain.model

/** The three titles AniList keeps for a show. Any of them can be missing; many shows have no English title. */
data class AniListTitles(
    val romaji: String?,
    val english: String?,
    val native: String?,
)
