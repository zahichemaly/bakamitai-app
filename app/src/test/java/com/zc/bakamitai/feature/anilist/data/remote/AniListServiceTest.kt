package com.zc.bakamitai.feature.anilist.data.remote

import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.common.util.AniListFixtures
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AniListServiceTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun TestScope.service(content: String, status: HttpStatusCode = HttpStatusCode.OK) = AniListService(
        client = mockAniListClient(requests) { aniListResponse(content, status) },
        rateLimiter = AniListRateLimiter(testScheduler.timeSource),
    )

    private fun TestScope.fixture(name: String) = service(AniListFixtures.read(name))

    @Test
    fun `search posts the query to the one URL and decodes the candidates`() = runTest {
        val candidates = fixture(AniListFixtures.SEARCH_RE_ZERO).search("Re:Zero")

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("graphql.anilist.co", request.url.host)
        assertEquals("Re:Zero", request.variable("search"))
        assertEquals(AniListQueries.SEARCH_PER_PAGE.toString(), request.variable("perPage"))
        assertEquals(AniListQueries.SEARCH, request.jsonBody().getValue("query").jsonPrimitive.content)
        assertEquals(5, candidates.size)
        assertEquals(163134, candidates[2].id)
        assertEquals("MOVIE", candidates[3].format)
        assertNull(candidates[3].season)
    }

    @Test
    fun `an empty search is an empty list`() = runTest {
        assertTrue(fixture(AniListFixtures.SEARCH_EMPTY).search("Nothing").isEmpty())
    }

    @Test
    fun `a batch sends one variable per title and decodes each alias, a null alias included`() = runTest {
        val results = fixture(AniListFixtures.SEARCH_BATCH).searchBatch(listOf("Frieren", "Unknown", "Gone"))

        val request = requests.single()
        val variables = request.jsonBody().getValue("variables").jsonObject
        assertEquals(setOf("s0", "s1", "s2"), variables.keys)
        assertEquals("Gone", request.variable("s2"))
        assertEquals(AniListQueries.batchSearch(3), request.jsonBody().getValue("query").jsonPrimitive.content)
        assertEquals(listOf(1, 0, 0), results.map { it.size })
        assertEquals(154587, results[0].single().id)
    }

    @Test
    fun `media sends the id and the page sizes and decodes the details`() = runTest {
        val dto = fixture(AniListFixtures.MEDIA_AIRING).media(163134)

        val request = requests.single()
        assertEquals("163134", request.variable("id"))
        assertEquals("1", request.variable("characterPage"))
        assertEquals(AniListQueries.CHARACTER_PAGE_SIZE.toString(), request.variable("characterPerPage"))
        assertEquals(AniListQueries.STAFF_PAGE_SIZE.toString(), request.variable("staffPerPage"))
        assertEquals(163134, dto.id)
        assertNull(dto.title?.english)
        assertEquals(9, dto.nextAiringEpisode?.episode)
        assertEquals(2, dto.staff?.edges?.size)
        assertEquals(true, dto.characters?.pageInfo?.hasNextPage)
    }

    @Test
    fun `a media with every field null still decodes`() = runTest {
        val dto = fixture(AniListFixtures.MEDIA_NULLS).media(2)

        assertEquals(2, dto.id)
        assertNull(dto.title)
        assertNull(dto.studios)
    }

    @Test
    fun `castPage sends the page and decodes the characters`() = runTest {
        val characters = fixture(AniListFixtures.CAST_PAGE_2_LAST).castPage(154587, 2)

        assertEquals("2", requests.single().variable("page"))
        assertEquals(false, characters.pageInfo?.hasNextPage)
        assertEquals(30, characters.edges?.single()?.node?.id)
    }

    @Test
    fun `an errors body with a 200 is InvalidData`() = runTest {
        assertEquals(
            DomainError.InvalidData,
            assertFailsWith<DomainError> { fixture(AniListFixtures.ERRORS_WITH_200).media(1) },
        )
    }

    @Test
    fun `a null Media is NotFound`() = runTest {
        assertEquals(
            DomainError.NotFound,
            assertFailsWith<DomainError> { service("""{"data":{"Media":null}}""").media(1) },
        )
    }

    @Test
    fun `a 404 body surfaces as a client error for safeApiCall to map`() = runTest {
        val error = assertFailsWith<ClientRequestException> {
            service(AniListFixtures.read(AniListFixtures.ERROR_NOT_FOUND_404), HttpStatusCode.NotFound).media(1)
        }

        assertEquals(HttpStatusCode.NotFound, error.response.status)
    }

    @Test
    fun `a 400 validation body surfaces as a client error`() = runTest {
        val error = assertFailsWith<ClientRequestException> {
            service(AniListFixtures.read(AniListFixtures.ERROR_VALIDATION_400), HttpStatusCode.BadRequest).media(1)
        }

        assertEquals(HttpStatusCode.BadRequest, error.response.status)
    }
}
