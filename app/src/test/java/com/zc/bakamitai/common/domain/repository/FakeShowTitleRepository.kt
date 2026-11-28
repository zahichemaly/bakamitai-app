package com.zc.bakamitai.common.domain.repository

import com.zc.bakamitai.common.domain.model.ShowSlug
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory English titles: set [titles] as the AniList cache would change. */
class FakeShowTitleRepository(initial: Map<ShowSlug, String> = emptyMap()) : ShowTitleRepository {

    val titles = MutableStateFlow(initial)

    override fun observeEnglishTitles(): Flow<Map<ShowSlug, String>> = titles

    override suspend fun getEnglishTitles(): Map<ShowSlug, String> = titles.value
}
