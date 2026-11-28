package com.zc.bakamitai.feature.anilist.data.remote

import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.feature.anilist.data.dto.CastDataDTO
import com.zc.bakamitai.feature.anilist.data.dto.CharacterConnectionDTO
import com.zc.bakamitai.feature.anilist.data.dto.GraphQlRequestDTO
import com.zc.bakamitai.feature.anilist.data.dto.GraphQlResponseDTO
import com.zc.bakamitai.feature.anilist.data.dto.MediaDTO
import com.zc.bakamitai.feature.anilist.data.dto.MediaDataDTO
import com.zc.bakamitai.feature.anilist.data.dto.SearchDataDTO
import com.zc.bakamitai.feature.anilist.data.dto.SearchMediaDTO
import com.zc.bakamitai.feature.anilist.data.dto.SearchPageDTO
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.koin.core.annotation.Single

/** The one AniList endpoint: every query is a POST to it (docs/anilist-api.md §1). */
const val ANILIST_URL = "https://graphql.anilist.co"

/**
 * The AniList GraphQL calls (docs/anilist-api.md §3), every one through [AniListRateLimiter]. Returns DTOs. A
 * `200` with an `errors` body is [DomainError.InvalidData]; a missing entry is [DomainError.NotFound]; the HTTP
 * statuses (`404`, `429`) are mapped by the repository's `safeApiCall`.
 */
@Single
class AniListService(private val client: HttpClient, private val rateLimiter: AniListRateLimiter) {

    /** Candidates for [title], best first (high priority: a user waits on Details). */
    suspend fun search(title: String): List<SearchMediaDTO> {
        val variables = buildJsonObject {
            put("search", title)
            put("perPage", AniListQueries.SEARCH_PER_PAGE)
        }
        return execute<SearchDataDTO>(AniListQueries.SEARCH, variables, AniListPriority.HIGH)
            .page?.media.orEmpty()
    }

    /** One request for several titles; one candidate list per title, in order (low priority: a list pass). */
    suspend fun searchBatch(titles: List<String>): List<List<SearchMediaDTO>> {
        val variables = buildJsonObject {
            titles.forEachIndexed { index, title -> put(AniListQueries.batchVariable(index), title) }
        }
        val data = execute<Map<String, SearchPageDTO?>>(
            query = AniListQueries.batchSearch(titles.size),
            variables = variables,
            priority = AniListPriority.LOW,
            cost = titles.size,
        )
        return titles.indices.map { index -> data[AniListQueries.batchAlias(index)]?.media.orEmpty() }
    }

    /** The details of [id] with its first page of characters. */
    suspend fun media(id: Int): MediaDTO {
        val variables = buildJsonObject {
            put("id", id)
            put("characterPage", 1)
            put("characterPerPage", AniListQueries.CHARACTER_PAGE_SIZE)
            put("staffPerPage", AniListQueries.STAFF_PAGE_SIZE)
        }
        return execute<MediaDataDTO>(AniListQueries.MEDIA, variables, AniListPriority.HIGH).media
            ?: throw DomainError.NotFound
    }

    /** Page [page] of the characters of [id]. */
    suspend fun castPage(id: Int, page: Int): CharacterConnectionDTO {
        val variables = buildJsonObject {
            put("id", id)
            put("page", page)
            put("perPage", AniListQueries.CHARACTER_PAGE_SIZE)
        }
        return execute<CastDataDTO>(AniListQueries.CAST_PAGE, variables, AniListPriority.HIGH).media?.characters
            ?: throw DomainError.NotFound
    }

    private suspend inline fun <reified T> execute(
        query: String,
        variables: JsonObject,
        priority: AniListPriority,
        cost: Int = 1,
    ): T {
        val response = rateLimiter.run(priority, cost) {
            client.post(ANILIST_URL) {
                contentType(ContentType.Application.Json)
                accept(ContentType.Application.Json)
                setBody(GraphQlRequestDTO(query, variables))
            }
        }
        val envelope = response.body<GraphQlResponseDTO<T>>()
        if (!envelope.errors.isNullOrEmpty()) throw DomainError.InvalidData
        return envelope.data ?: throw DomainError.InvalidData
    }
}
