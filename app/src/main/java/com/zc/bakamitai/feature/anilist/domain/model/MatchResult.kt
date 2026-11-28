package com.zc.bakamitai.feature.anilist.domain.model

import com.zc.bakamitai.common.domain.model.ShowSlug

/** The outcome of matching one show: the accepted [candidate] and its [score], or both `null` for "no match". */
data class MatchResult(
    val slug: ShowSlug,
    val candidate: MatchCandidate?,
    val score: Double?,
)
