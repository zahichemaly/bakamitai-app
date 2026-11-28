package com.zc.bakamitai.feature.anilist.domain.model

import com.zc.bakamitai.common.domain.model.ShowSlug
import kotlin.time.Instant

/**
 * The permanent `slug -> AniList id + titles` row (docs/9-anilist.md §4.3). A null [id] means "searched, no
 * accepted candidate", and only such a row has a [retryAfter].
 */
data class AniListMatch(
    val slug: ShowSlug,
    val id: AniListId?,
    val malId: Int?,
    val titles: AniListTitles,
    val score: Double?,
    val resolvedAt: Instant,
    val retryAfter: Instant?,
)
