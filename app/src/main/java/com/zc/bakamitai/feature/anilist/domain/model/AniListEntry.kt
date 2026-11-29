package com.zc.bakamitai.feature.anilist.domain.model

import kotlin.time.Instant

/** What the cache holds for one show. */
sealed interface AniListEntry {

    /** Never searched. */
    data object Unknown : AniListEntry

    /** Searched, and no candidate was accepted; searching again is allowed from [retryAfter]. */
    data class NoMatch(val checkedAt: Instant, val retryAfter: Instant) : AniListEntry

    /** Matched (by a list pass, or an earlier details call failed), details not cached: the stored id is reused. */
    data class Pending(val id: AniListId) : AniListEntry

    /** Matched, with details. */
    data class Matched(val media: AniListMedia) : AniListEntry
}
