package com.zc.bakamitai.feature.anilist.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** How long cached AniList data counts as fresh (docs/9-anilist.md §4.5). Pure. */
object AniListCachePolicy {

    val DETAILS_TTL: Duration = 7.days
    val AIRING_TTL: Duration = 1.days
    val NO_MATCH_TTL: Duration = 7.days
    val FORCE_REFRESH_COOLDOWN: Duration = 1.minutes

    /**
     * Whether Details should ask AniList for [entry] at [now]. [force] is a pull-to-refresh: it ignores the
     * TTLs, but not the one-minute cooldown after the last fetch.
     */
    fun needsRefresh(entry: AniListEntry, now: Instant, force: Boolean): Boolean = when (entry) {
        AniListEntry.Unknown, is AniListEntry.Pending -> true

        is AniListEntry.NoMatch -> force || now >= entry.retryAfter

        is AniListEntry.Matched -> {
            val age = now - entry.media.fetchedAt
            if (force) age >= FORCE_REFRESH_COOLDOWN else age >= entry.media.status.ttl()
        }
    }

    private fun MediaStatus?.ttl(): Duration = when (this) {
        MediaStatus.RELEASING, MediaStatus.NOT_YET_RELEASED, MediaStatus.HIATUS -> AIRING_TTL
        MediaStatus.FINISHED, MediaStatus.CANCELLED, null -> DETAILS_TTL
    }
}
