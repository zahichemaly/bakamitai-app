package com.zc.bakamitai.feature.anilist.domain.model

import kotlin.time.Instant

/** The next episode AniList expects to air, at [airingAt] (a cached one in the past is stale and not shown). */
data class NextAiringEpisode(
    val episode: Int,
    val airingAt: Instant,
)
