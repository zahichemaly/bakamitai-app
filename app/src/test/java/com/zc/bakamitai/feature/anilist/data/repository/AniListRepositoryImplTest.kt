package com.zc.bakamitai.feature.anilist.data.repository

import app.cash.turbine.test
import com.zc.bakamitai.common.data.network.appJson
import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.util.AniListFixtures
import com.zc.bakamitai.common.util.FixedClock
import com.zc.bakamitai.feature.anilist.data.local.FakeAniListMatchDao
import com.zc.bakamitai.feature.anilist.data.local.FakeAniListMediaDao
import com.zc.bakamitai.feature.anilist.data.remote.AniListRateLimiter
import com.zc.bakamitai.feature.anilist.data.remote.AniListService
import com.zc.bakamitai.feature.anilist.data.remote.aniListResponse
import com.zc.bakamitai.feature.anilist.data.remote.mockAniListClient
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.NOW
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.candidate
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.MatchResult
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

class AniListRepositoryImplTest {

    private val slug = ShowSlug("sousou-no-frieren")
    private val matchDao = FakeAniListMatchDao()
    private val dao = FakeAniListMediaDao(matchDao)
    private val clock = FixedClock(NOW)
    private val requests = mutableListOf<HttpRequestData>()
    private var body = "{}"
    private var status = HttpStatusCode.OK

    private fun TestScope.repository() = AniListRepositoryImpl(
        service = AniListService(
            client = mockAniListClient(requests) { aniListResponse(body, status) },
            rateLimiter = AniListRateLimiter(testScheduler.timeSource),
        ),
        matchDao = matchDao,
        mediaDao = dao,
        json = appJson,
        clock = clock,
    )

    private suspend fun AniListRepositoryImpl.saveMatch(id: Int = 154587) =
        saveMatches(listOf(MatchResult(slug, candidate(id, "Sousou no Frieren"), score = 0.9)))

    @Test
    fun `a show with no row is Unknown`() = runTest {
        assertEquals(Result.success(AniListEntry.Unknown), repository().getEntry(slug))
    }

    @Test
    fun `a miss is NoMatch with its retry time a week out`() = runTest {
        val repository = repository()

        repository.saveMatches(listOf(MatchResult(slug, candidate = null, score = null)))

        val entry = repository.getEntry(slug).getOrThrow()
        assertEquals(AniListEntry.NoMatch(checkedAt = NOW, retryAfter = NOW + 7.days), entry)
    }

    @Test
    fun `a match without details is Pending`() = runTest {
        val repository = repository()

        repository.saveMatch()

        assertEquals(AniListEntry.Pending(AniListId(154587)), repository.getEntry(slug).getOrThrow())
    }

    @Test
    fun `refreshing fetches the details, caches them with page 1 and updates the titles`() = runTest {
        body = AniListFixtures.read(AniListFixtures.MEDIA_AIRING)
        val repository = repository()
        repository.saveMatch(id = 163134)

        assertEquals(Result.success(Unit), repository.refreshMedia(slug, AniListId(163134)))

        val entry = assertIs<AniListEntry.Matched>(repository.getEntry(slug).getOrThrow())
        assertEquals(AniListId(163134), entry.media.id)
        assertEquals(NOW, entry.media.fetchedAt)
        assertEquals(listOf(88747, 118735), entry.media.firstCastPage.characters.map { it.id })
        assertEquals(true, entry.media.firstCastPage.hasNextPage)
        val row = matchDao.matches.value.getValue(slug.value)
        assertEquals("Re:ゼロから始める異世界生活 第3期", row.titleNative)
        assertEquals(0.9, row.score)
        assertEquals(null, row.retryAfter)
    }

    @Test
    fun `a refresh drops the other cast pages, which may have shifted`() = runTest {
        body = AniListFixtures.read(AniListFixtures.MEDIA_AIRING)
        val repository = repository()
        repository.saveMatch(id = 163134)
        repository.refreshMedia(slug, AniListId(163134))
        dao.saveCastPage(dao.castPages.value.getValue(163134 to 1).copy(page = 2))

        repository.refreshMedia(slug, AniListId(163134))

        assertEquals(setOf(163134 to 1), dao.castPages.value.keys)
    }

    @Test
    fun `a failed refresh keeps the cache`() = runTest {
        body = AniListFixtures.read(AniListFixtures.MEDIA_AIRING)
        val repository = repository()
        repository.saveMatch(id = 163134)
        repository.refreshMedia(slug, AniListId(163134))

        status = HttpStatusCode.TooManyRequests
        val result = repository.refreshMedia(slug, AniListId(163134))

        assertEquals(DomainError.RateLimited, result.exceptionOrNull())
        assertIs<AniListEntry.Matched>(repository.getEntry(slug).getOrThrow())
    }

    @Test
    fun `a 404 is NotFound, an errors body is InvalidData`() = runTest {
        val repository = repository()
        status = HttpStatusCode.NotFound
        body = AniListFixtures.read(AniListFixtures.ERROR_NOT_FOUND_404)
        assertEquals(DomainError.NotFound, repository.refreshMedia(slug, AniListId(1)).exceptionOrNull())

        status = HttpStatusCode.OK
        body = AniListFixtures.read(AniListFixtures.ERRORS_WITH_200)
        assertEquals(DomainError.InvalidData, repository.refreshMedia(slug, AniListId(1)).exceptionOrNull())
    }

    @Test
    fun `the entry flow follows the cache`() = runTest {
        body = AniListFixtures.read(AniListFixtures.MEDIA_AIRING)
        val repository = repository()

        repository.observeEntry(slug).test {
            assertEquals(AniListEntry.Unknown, awaitItem())

            repository.saveMatch(id = 163134)
            assertEquals(AniListEntry.Pending(AniListId(163134)), awaitItem())

            repository.refreshMedia(slug, AniListId(163134))
            assertIs<AniListEntry.Matched>(expectMostRecentItem())
        }
    }

    @Test
    fun `candidates are searched and decoded, one list per title in a batch`() = runTest {
        val repository = repository()
        body = AniListFixtures.read(AniListFixtures.SEARCH_RE_ZERO)
        assertEquals(5, repository.searchCandidates("Re:Zero").getOrThrow().size)

        body = AniListFixtures.read(AniListFixtures.SEARCH_BATCH)
        val batch = repository.searchCandidatesBatch(listOf("a", "b", "c")).getOrThrow()
        assertEquals(listOf(1, 0, 0), batch.map { it.size })
        assertEquals(2, requests.size)
    }

    @Test
    fun `matches of a window come back by slug`() = runTest {
        val repository = repository()
        repository.saveMatch()

        val matches = repository.getMatches(listOf(slug, ShowSlug("other"))).getOrThrow()

        assertEquals(setOf(slug), matches.keys)
        assertEquals(AniListId(154587), matches.getValue(slug).id)
    }

    @Test
    fun `page 1 of the cast comes from the cache with no request`() = runTest {
        body = AniListFixtures.read(AniListFixtures.MEDIA_AIRING)
        val repository = repository()
        repository.saveMatch(id = 163134)
        repository.refreshMedia(slug, AniListId(163134))
        requests.clear()

        val page = repository.getCastPage(slug, 1).getOrThrow()

        assertEquals(1, page.page)
        assertEquals(2, page.characters.size)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `page 2 is fetched once, cached, and then served from the cache`() = runTest {
        val repository = repository()
        repository.saveMatch(id = 154587)
        body = AniListFixtures.read(AniListFixtures.CAST_PAGE_2_LAST)

        val first = repository.getCastPage(slug, 2).getOrThrow()
        val second = repository.getCastPage(slug, 2).getOrThrow()

        assertEquals(first, second)
        assertEquals(listOf(30), first.characters.map { it.id })
        assertEquals(false, first.hasNextPage)
        assertEquals(1, requests.size)
    }

    @Test
    fun `a stale cast page is fetched again`() = runTest {
        val repository = repository()
        repository.saveMatch(id = 154587)
        body = AniListFixtures.read(AniListFixtures.CAST_PAGE_2_LAST)
        repository.getCastPage(slug, 2)

        clock.instant = NOW + 8.days
        repository.getCastPage(slug, 2)

        assertEquals(2, requests.size)
    }

    @Test
    fun `the cast of an unmatched show is NotFound`() = runTest {
        assertEquals(DomainError.NotFound, repository().getCastPage(slug, 2).exceptionOrNull())
    }
}
