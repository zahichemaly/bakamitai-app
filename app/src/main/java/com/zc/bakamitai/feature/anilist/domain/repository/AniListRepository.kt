package com.zc.bakamitai.feature.anilist.domain.repository

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.AniListMatch
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.model.MatchCandidate
import com.zc.bakamitai.feature.anilist.domain.model.MatchResult
import kotlinx.coroutines.flow.Flow

/**
 * AniList's data for the shows of this device: the local cache (Room) and the network calls that fill it
 * (docs/9-anilist.md §4). Failures are `DomainError`s. Only three use cases reach the network methods.
 */
interface AniListRepository {

    /** What the cache holds for [slug], then every change. Never touches the network. */
    fun observeEntry(slug: ShowSlug): Flow<AniListEntry>

    /** What the cache holds for [slug] right now. */
    suspend fun getEntry(slug: ShowSlug): Result<AniListEntry>

    /** One search (high priority: a user is waiting on Details). */
    suspend fun searchCandidates(query: String): Result<List<MatchCandidate>>

    /** One request for up to 10 queries (low priority: a list pass). One candidate list per query, in order. */
    suspend fun searchCandidatesBatch(queries: List<String>): Result<List<List<MatchCandidate>>>

    /** The match rows of [slugs]; a show with no row is missing from the map. */
    suspend fun getMatches(slugs: List<ShowSlug>): Result<Map<ShowSlug, AniListMatch>>

    /** Saves the matches and the misses of one batch in one transaction. */
    suspend fun saveMatches(results: List<MatchResult>): Result<Unit>

    /** Fetches the details of [id] (with the first page of characters) and caches them, and refreshes the titles. */
    suspend fun refreshMedia(slug: ShowSlug, id: AniListId): Result<Unit>

    /** Page [page] of the characters: the cache first, the network for a page that isn't cached or is stale. */
    suspend fun getCastPage(slug: ShowSlug, page: Int): Result<CastPage>
}
