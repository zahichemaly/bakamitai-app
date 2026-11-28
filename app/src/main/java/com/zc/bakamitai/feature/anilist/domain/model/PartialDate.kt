package com.zc.bakamitai.feature.anilist.domain.model

/** AniList's fuzzy date: each part can be unknown (`{ year: 2026, month: null, day: null }` is valid). */
data class PartialDate(
    val year: Int?,
    val month: Int?,
    val day: Int?,
)
