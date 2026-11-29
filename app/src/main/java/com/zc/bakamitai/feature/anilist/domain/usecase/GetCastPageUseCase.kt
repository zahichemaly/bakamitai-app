package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.repository.AniListRepository
import org.koin.core.annotation.Factory

/** One page of a show's characters: the cache first. **The only path to the characters query.** */
@Factory
class GetCastPageUseCase(private val repository: AniListRepository) {
    suspend operator fun invoke(slug: ShowSlug, page: Int): Result<CastPage> = repository.getCastPage(slug, page)
}
