package com.zc.bakamitai.feature.anilist.domain.model

/** A search result and how well it fits the show, 0 to 1. */
data class ScoredCandidate(
    val candidate: MatchCandidate,
    val score: Double,
)
