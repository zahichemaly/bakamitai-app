package com.zc.bakamitai.feature.anilist.data.repository

import android.database.sqlite.SQLiteException
import com.zc.bakamitai.common.data.util.safeApiCall
import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.data.dto.CharacterConnectionDTO
import com.zc.bakamitai.feature.anilist.data.local.AniListCastPageEntity
import com.zc.bakamitai.feature.anilist.data.local.AniListMatchDao
import com.zc.bakamitai.feature.anilist.data.local.AniListMediaDao
import com.zc.bakamitai.feature.anilist.data.mapper.toDomain
import com.zc.bakamitai.feature.anilist.data.mapper.toEntity
import com.zc.bakamitai.feature.anilist.data.mapper.toEntry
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
    private val matchDao: AniListMatchDao,
    private val mediaDao: AniListMediaDao,
    private val json: Json,
    private val clock: Clock,
) : AniListRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeEntry(slug: ShowSlug): Flow<AniListEntry> = matchDao.observeMatch(slug.value)
        .flatMapLatest { match ->
            val id = match?.anilistId
            if (id == null) {
                flowOf(match.toEntry(null, null, json))
            } else {
                combine(mediaDao.observeMedia(id), mediaDao.observeCastPage(id, FIRST_PAGE)) { media, page ->
                    match.toEntry(media, page, json)
                }
            }
        }
        .catch { e -> throw if (e is SQLiteException) DomainError.Unknown(e) else e }

    override suspend fun getEntry(slug: ShowSlug): Result<AniListEntry> = storageCall {
        val match = matchDao.getMatch(slug.value)
        val id = match?.anilistId
        if (id == null) {
            match.toEntry(null, null, json)
        } else {
            match.toEntry(mediaDao.getMedia(id), mediaDao.getCastPage(id, FIRST_PAGE), json)
        }
    }

    override suspend fun searchCandidates(query: String): Result<List<MatchCandidate>> =
        safeApiCall { service.search(query).map { it.toDomain() } }

    override suspend fun searchCandidatesBatch(queries: List<String>): Result<List<List<MatchCandidate>>> =
        safeApiCall { service.searchBatch(queries).map { page -> page.map { it.toDomain() } } }

    override suspend fun getMatches(slugs: List<ShowSlug>): Result<Map<ShowSlug, AniListMatch>> = storageCall {
        matchDao.getMatches(slugs.map { it.value }).map { it.toDomain() }.associateBy { it.slug }
    }

    override suspend fun saveMatches(results: List<MatchResult>): Result<Unit> = withContext(NonCancellable) {
        val now = clock.now()
        storageCall { matchDao.upsertMatches(results.map { it.toEntity(now) }) }
    }

    override suspend fun refreshMedia(slug: ShowSlug, id: AniListId): Result<Unit> {
        val dto = safeApiCall { service.media(id.value) }.getOrElse { return Result.failure(it) }
        return withContext(NonCancellable) {
            val now = clock.now()
            storageCall {
                val existing = matchDao.getMatch(slug.value) ?: MatchResult(slug, null, null).toEntity(now)
                val match = existing.copy(anilistId = id.value, retryAfter = null).withTitles(dto.title.toDomain())
                val characters = dto.characters ?: CharacterConnectionDTO()
                mediaDao.saveMedia(
                    media = dto.toEntity(json, now),
                    match = match,
                    firstCastPage = characters.toEntity(json, id.value, FIRST_PAGE, now),
                )
            }
        }
    }

    override suspend fun getCastPage(slug: ShowSlug, page: Int): Result<CastPage> =
        storageCall { matchDao.getMatch(slug.value)?.anilistId }.fold(
            onSuccess = { mediaId ->
                if (mediaId == null) Result.failure(DomainError.NotFound) else castPageOf(mediaId, page)
            },
            onFailure = { Result.failure(it) },
        )

    /** The cached page while it's fresh (page 1 never expires: it came with the details), else the network's. */
    private suspend fun castPageOf(mediaId: Int, page: Int): Result<CastPage> {
        val now = clock.now()
        val cached = storageCall { mediaDao.getCastPage(mediaId, page) }.getOrNull()
            ?.takeIf { it.isFresh(now) }
            ?.toDomain(json)
        if (cached != null) return Result.success(cached)
        return safeApiCall { service.castPage(mediaId, page) }.map { dto ->
            // A failed save doesn't lose the page the user is waiting for.
            withContext(NonCancellable) {
                storageCall { mediaDao.saveCastPage(dto.toEntity(json, mediaId, page, now)) }
            }
            dto.toDomain(page)
        }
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

private fun AniListCastPageEntity.isFresh(now: Instant): Boolean =
    page == 1 || now - Instant.fromEpochMilliseconds(fetchedAt) < AniListCachePolicy.DETAILS_TTL
