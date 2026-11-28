package com.zc.bakamitai.feature.anilist.data.repository

import android.database.sqlite.SQLiteException
import com.zc.bakamitai.common.data.util.safeApiCall
import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.data.dto.CharacterConnectionDTO
import com.zc.bakamitai.feature.anilist.data.local.AniListCastPageEntity
import com.zc.bakamitai.feature.anilist.data.local.AniListDao
import com.zc.bakamitai.feature.anilist.data.local.AniListMatchEntity
import com.zc.bakamitai.feature.anilist.data.local.AniListMediaEntity
import com.zc.bakamitai.feature.anilist.data.mapper.toDomain
import com.zc.bakamitai.feature.anilist.data.mapper.toEntity
import com.zc.bakamitai.feature.anilist.data.mapper.withTitles
import com.zc.bakamitai.feature.anilist.data.remote.AniListService
import com.zc.bakamitai.feature.anilist.domain.model.AniListCachePolicy
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.AniListMatch
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.model.MatchCandidate
import com.zc.bakamitai.feature.anilist.domain.model.MatchResult
import com.zc.bakamitai.feature.anilist.domain.repository.AniListRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * AniList's data: Room first, the network when the cache is missing or stale (docs/9-anilist.md §4). Service calls
 * go through `safeApiCall`, DAO calls through [storageCall] (`SQLiteException` becomes [DomainError.Unknown]). A
 * response is written to Room under `NonCancellable`, so leaving a screen right after it arrives wastes nothing.
 */
@Single
class AniListRepositoryImpl(
    private val service: AniListService,
    private val dao: AniListDao,
    private val json: Json,
    private val clock: Clock,
) : AniListRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeEntry(slug: ShowSlug): Flow<AniListEntry> = dao.observeMatch(slug.value)
        .flatMapLatest { match ->
            val id = match?.anilistId
            if (match == null || id == null) {
                flowOf(entryOf(match, null, null))
            } else {
                combine(dao.observeMedia(id), dao.observeCastPage(id, FIRST_PAGE)) { media, page ->
                    entryOf(match, media, page)
                }
            }
        }
        .catch { e -> throw if (e is SQLiteException) DomainError.Unknown(e) else e }

    override suspend fun getEntry(slug: ShowSlug): Result<AniListEntry> = storageCall {
        val match = dao.getMatch(slug.value)
        val id = match?.anilistId
        if (id == null) {
            entryOf(match, null, null)
        } else {
            entryOf(match, dao.getMedia(id), dao.getCastPage(id, FIRST_PAGE))
        }
    }

    override suspend fun searchCandidates(query: String): Result<List<MatchCandidate>> =
        safeApiCall { service.search(query).map { it.toDomain() } }

    override suspend fun searchCandidatesBatch(queries: List<String>): Result<List<List<MatchCandidate>>> =
        safeApiCall { service.searchBatch(queries).map { page -> page.map { it.toDomain() } } }

    override suspend fun getMatches(slugs: List<ShowSlug>): Result<Map<ShowSlug, AniListMatch>> = storageCall {
        dao.getMatches(slugs.map { it.value }).map { it.toDomain() }.associateBy { it.slug }
    }

    override suspend fun saveMatches(results: List<MatchResult>): Result<Unit> = withContext(NonCancellable) {
        val now = clock.now()
        storageCall { dao.upsertMatches(results.map { it.toEntity(now) }) }
    }

    override suspend fun refreshMedia(slug: ShowSlug, id: AniListId): Result<Unit> {
        val dto = safeApiCall { service.media(id.value) }.getOrElse { return Result.failure(it) }
        return withContext(NonCancellable) {
            val now = clock.now()
            storageCall {
                val existing = dao.getMatch(slug.value) ?: MatchResult(slug, null, null).toEntity(now)
                val match = existing.copy(anilistId = id.value, retryAfter = null).withTitles(dto.title.toDomain())
                val characters = dto.characters ?: CharacterConnectionDTO()
                dao.saveMedia(
                    media = dto.toEntity(json, now),
                    match = match,
                    firstCastPage = characters.toEntity(json, id.value, FIRST_PAGE, now),
                )
            }
        }
    }

    override suspend fun getCastPage(slug: ShowSlug, page: Int): Result<CastPage> =
        storageCall { dao.getMatch(slug.value)?.anilistId }.fold(
            onSuccess = { mediaId ->
                if (mediaId == null) Result.failure(DomainError.NotFound) else castPageOf(mediaId, page)
            },
            onFailure = { Result.failure(it) },
        )

    /** The cached page while it's fresh (page 1 never expires: it came with the details), else the network's. */
    private suspend fun castPageOf(mediaId: Int, page: Int): Result<CastPage> {
        val now = clock.now()
        val cached = storageCall { dao.getCastPage(mediaId, page) }.getOrNull()
            ?.takeIf { it.isFresh(now) }
            ?.toDomain(json)
        return if (cached != null) Result.success(cached) else fetchCastPage(mediaId, page, now)
    }

    private suspend fun fetchCastPage(mediaId: Int, page: Int, now: Instant): Result<CastPage> =
        safeApiCall { service.castPage(mediaId, page) }.map { dto ->
            // A failed save doesn't lose the page the user is waiting for.
            withContext(NonCancellable) { storageCall { dao.saveCastPage(dto.toEntity(json, mediaId, page, now)) } }
            dto.toDomain(page)
        }

    private fun AniListCastPageEntity.isFresh(now: Instant): Boolean =
        page == FIRST_PAGE || now - Instant.fromEpochMilliseconds(fetchedAt) < AniListCachePolicy.DETAILS_TTL

    private fun entryOf(
        match: AniListMatchEntity?,
        media: AniListMediaEntity?,
        page: AniListCastPageEntity?,
    ): AniListEntry {
        val id = match?.anilistId
        return when {
            match == null -> AniListEntry.Unknown
            id == null -> noMatchOf(match)
            else -> {
                val firstPage = page?.toDomain(json) ?: CastPage(emptyList(), FIRST_PAGE, hasNextPage = false)
                val details = media?.toDomain(json, firstPage)
                if (details != null) AniListEntry.Matched(details) else AniListEntry.Pending(AniListId(id))
            }
        }
    }

    private fun noMatchOf(match: AniListMatchEntity): AniListEntry.NoMatch {
        val resolvedAt = Instant.fromEpochMilliseconds(match.resolvedAt)
        val retryAfter = match.retryAfter?.let(Instant::fromEpochMilliseconds)
            ?: (resolvedAt + AniListCachePolicy.NO_MATCH_TTL)
        return AniListEntry.NoMatch(checkedAt = resolvedAt, retryAfter = retryAfter)
    }

    /** Runs a DAO call; `SQLiteException` becomes [DomainError.Unknown]. Cancellation isn't caught. */
    private suspend fun <T> storageCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: SQLiteException) {
        Result.failure(DomainError.Unknown(e))
    }

    private companion object {
        const val FIRST_PAGE = 1
    }
}
