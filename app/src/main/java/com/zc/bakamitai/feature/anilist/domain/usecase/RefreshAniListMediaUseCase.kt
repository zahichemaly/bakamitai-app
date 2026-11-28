package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.domain.model.AniListCachePolicy
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.repository.AniListRepository
import org.koin.core.annotation.Factory
import kotlin.time.Clock

/**
 * Brings a show's AniList data up to date when Details opens or is pulled to refresh (docs/9-anilist.md §4.5):
 * nothing when the cache is fresh, a search first when the show was never matched, then one details request.
 * A failure leaves the cache as it was, so Details keeps showing it. **The only path to the details query.**
 */
@Factory
class RefreshAniListMediaUseCase(
    private val repository: AniListRepository,
    private val resolveMatch: ResolveAniListMatchUseCase,
    private val clock: Clock,
) {

    suspend operator fun invoke(slug: ShowSlug, title: String, forceRefresh: Boolean = false): Result<Unit> =
        repository.getEntry(slug).fold(
            onSuccess = { entry ->
                if (AniListCachePolicy.needsRefresh(entry, clock.now(), forceRefresh)) {
                    refresh(entry, slug, title)
                } else {
                    Result.success(Unit)
                }
            },
            onFailure = { Result.failure(it) },
        )

    /** Fetches the details by the stored id, or by the id a search finds; a "no match" fetches nothing. */
    private suspend fun refresh(entry: AniListEntry, slug: ShowSlug, title: String): Result<Unit> =
        idOf(entry, slug, title).fold(
            onSuccess = { id -> if (id != null) repository.refreshMedia(slug, id) else Result.success(Unit) },
            onFailure = { Result.failure(it) },
        )

    private suspend fun idOf(entry: AniListEntry, slug: ShowSlug, title: String): Result<AniListId?> = when (entry) {
        is AniListEntry.Matched -> Result.success(entry.media.id)
        is AniListEntry.Pending -> Result.success(entry.id)
        AniListEntry.Unknown, is AniListEntry.NoMatch -> resolveMatch(slug, title)
    }
}
