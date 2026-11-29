package com.zc.bakamitai.common.domain.repository

import com.zc.bakamitai.common.domain.model.ShowSlug
import kotlinx.coroutines.flow.Flow

/**
 * The English titles AniList gave the shows this device has matched (implemented by `feature/anilist`). It only
 * reads the local cache: it never makes a request. A read failure gives an empty map, since titles are cosmetic.
 */
interface ShowTitleRepository {

    /** The cached English titles, then every change. Blank titles are left out. */
    fun observeEnglishTitles(): Flow<Map<ShowSlug, String>>

    /** The cached English titles right now. */
    suspend fun getEnglishTitles(): Map<ShowSlug, String>
}
