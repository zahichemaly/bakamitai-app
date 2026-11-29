package com.zc.bakamitai.feature.anilist.domain.repository

import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.AniListMatch
import com.zc.bakamitai.feature.anilist.domain.model.AniListTitles
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.model.MatchCandidate
import com.zc.bakamitai.feature.anilist.domain.model.MatchResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/**
 * An in-memory AniList cache and "network". [candidates] answers a search by its query (nothing found when absent);
 * [failNetwork] makes every network call fail like a lost connection. Every call is recorded.
 */
class FakeAniListRepository : AniListRepository {

    val entries = MutableStateFlow<Map<ShowSlug, AniListEntry>>(emptyMap())
    val matches = mutableMapOf<ShowSlug, AniListMatch>()
    val candidates = mutableMapOf<String, List<MatchCandidate>>()
    val castPages = mutableMapOf<Int, CastPage>()
    var failNetwork = false

    val searches = mutableListOf<String>()
    val batches = mutableListOf<List<String>>()
    val saved = mutableListOf<List<MatchResult>>()
    val refreshed = mutableListOf<Pair<ShowSlug, AniListId>>()
    val castPageRequests = mutableListOf<Pair<ShowSlug, Int>>()

    override fun observeEntry(slug: ShowSlug): Flow<AniListEntry> = entries.map { it[slug] ?: AniListEntry.Unknown }

    override suspend fun getEntry(slug: ShowSlug): Result<AniListEntry> =
        Result.success(entries.value[slug] ?: AniListEntry.Unknown)

    override suspend fun searchCandidates(query: String): Result<List<MatchCandidate>> {
        searches += query
        return if (failNetwork) Result.failure(DomainError.Network) else Result.success(candidates[query].orEmpty())
    }

    override suspend fun searchCandidatesBatch(queries: List<String>): Result<List<List<MatchCandidate>>> {
        batches += queries
        return if (failNetwork) {
            Result.failure(DomainError.RateLimited)
        } else {
            Result.success(queries.map { candidates[it].orEmpty() })
        }
    }

    override suspend fun getMatches(slugs: List<ShowSlug>): Result<Map<ShowSlug, AniListMatch>> =
        Result.success(matches.filterKeys { it in slugs })

    override suspend fun saveMatches(results: List<MatchResult>): Result<Unit> {
        saved.add(results)
        results.forEach { result ->
            matches[result.slug] = AniListMatch(
                slug = result.slug,
                id = result.candidate?.id,
                malId = result.candidate?.malId,
                titles = result.candidate?.titles ?: AniListTitles(null, null, null),
                score = result.score,
                resolvedAt = Instant.fromEpochSeconds(0),
                retryAfter = if (result.candidate == null) Instant.DISTANT_FUTURE else null,
            )
        }
        return Result.success(Unit)
    }

    override suspend fun refreshMedia(slug: ShowSlug, id: AniListId): Result<Unit> {
        refreshed += slug to id
        return if (failNetwork) Result.failure(DomainError.Network) else Result.success(Unit)
    }

    override suspend fun getCastPage(slug: ShowSlug, page: Int): Result<CastPage> {
        castPageRequests += slug to page
        return castPages[page]?.let { Result.success(it) } ?: Result.failure(DomainError.NotFound)
    }
}
