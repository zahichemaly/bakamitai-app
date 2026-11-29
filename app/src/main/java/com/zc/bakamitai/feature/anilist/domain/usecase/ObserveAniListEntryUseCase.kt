package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.repository.AniListRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

/** What the cache holds for a show, then every change. Reads only the cache: it never makes a request. */
@Factory
class ObserveAniListEntryUseCase(private val repository: AniListRepository) {
    operator fun invoke(slug: ShowSlug): Flow<AniListEntry> = repository.observeEntry(slug)
}
