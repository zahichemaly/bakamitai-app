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

    suspend operator fun invoke(slug: ShowSlug, title: String, forceRefresh: Boolean = false): Result<Unit> {
        val entry = repository.getEntry(slug).getOrElse { return Result.failure(it) }
        if (!AniListCachePolicy.needsRefresh(entry, clock.now(), forceRefresh)) return Result.success(Unit)
        val id = idOf(entry, slug, title).getOrElse { return Result.failure(it) } ?: return Result.success(Unit)
        return repository.refreshMedia(slug, id)
    }

    private suspend fun idOf(entry: AniListEntry, slug: ShowSlug, title: String): Result<AniListId?> = when (entry) {
        is AniListEntry.Matched -> Result.success(entry.media.id)
        is AniListEntry.Pending -> Result.success(entry.id)
        AniListEntry.Unknown, is AniListEntry.NoMatch -> resolveMatch(slug, title)
    }
}
