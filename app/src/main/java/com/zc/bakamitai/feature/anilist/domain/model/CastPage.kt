package com.zc.bakamitai.feature.anilist.domain.model

/** One page of a show's characters (25 per page), without duplicates. */
data class CastPage(
    val characters: List<CastCharacter>,
    val page: Int,
    val hasNextPage: Boolean,
)
