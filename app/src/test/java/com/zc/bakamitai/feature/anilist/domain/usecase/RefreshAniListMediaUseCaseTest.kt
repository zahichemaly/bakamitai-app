package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.util.FixedClock
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.NOW
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.candidate
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.media
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus
import com.zc.bakamitai.feature.anilist.domain.repository.FakeAniListRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

class RefreshAniListMediaUseCaseTest {

    private val slug = ShowSlug("sousou-no-frieren")
    private val repository = FakeAniListRepository()
    private val parse = ParseTitleHintsUseCase()
    private val useCase = RefreshAniListMediaUseCase(
        repository = repository,
        resolveMatch = ResolveAniListMatchUseCase(repository, parse, ScoreMatchCandidatesUseCase(parse)),
        clock = FixedClock(NOW),
    )

    private fun cache(entry: AniListEntry) {
        repository.entries.value = mapOf(slug to entry)
    }

    @Test
    fun `a never matched show is searched, matched and fetched`() = runTest {
        repository.candidates["Sousou no Frieren"] = listOf(candidate(154587, "Sousou no Frieren"))

        assertEquals(Result.success(Unit), useCase(slug, "Sousou no Frieren"))

        assertEquals(listOf("Sousou no Frieren"), repository.searches)
        assertEquals(listOf(slug to AniListId(154587)), repository.refreshed)
        assertEquals(AniListId(154587), repository.saved.single().single().candidate?.id)
    }

    @Test
    fun `a show with no accepted candidate is saved as no match and nothing is fetched`() = runTest {
        assertEquals(Result.success(Unit), useCase(slug, "Sousou no Frieren"))

        assertTrue(repository.refreshed.isEmpty())
        assertEquals(null, repository.saved.single().single().candidate)
    }

    @Test
    fun `the fallback title is searched once when the first search finds nothing`() = runTest {
        repository.candidates["Oshi no Ko"] = listOf(candidate(150672, "Oshi no Ko"))

        useCase(slug, "Oshi no Ko - Season of the Idol")

        assertEquals(listOf("Oshi no Ko - Season of the Idol", "Oshi no Ko"), repository.searches)
        assertEquals(listOf(slug to AniListId(150672)), repository.refreshed)
    }

    @Test
    fun `two searches at most, then no match`() = runTest {
        useCase(slug, "Oshi no Ko - Season of the Idol")

        assertEquals(2, repository.searches.size)
        assertEquals(null, repository.saved.single().single().candidate)
    }

    @Test
    fun `a pending show reuses its stored id and skips the search`() = runTest {
        cache(AniListEntry.Pending(AniListId(7)))

        useCase(slug, "Sousou no Frieren")

        assertTrue(repository.searches.isEmpty())
        assertEquals(listOf(slug to AniListId(7)), repository.refreshed)
    }

    @Test
    fun `fresh data makes no request`() = runTest {
        cache(AniListEntry.Matched(media(fetchedAt = NOW - 6.days)))

        assertEquals(Result.success(Unit), useCase(slug, "Sousou no Frieren"))

        assertTrue(repository.searches.isEmpty())
        assertTrue(repository.refreshed.isEmpty())
    }

    @Test
    fun `an airing show refreshes after a day, a finished one does not`() = runTest {
        cache(AniListEntry.Matched(media(status = MediaStatus.RELEASING, fetchedAt = NOW - 25.hours)))
        useCase(slug, "Sousou no Frieren")
        assertEquals(1, repository.refreshed.size)

        cache(AniListEntry.Matched(media(status = MediaStatus.FINISHED, fetchedAt = NOW - 25.hours)))
        useCase(slug, "Sousou no Frieren")
        assertEquals(1, repository.refreshed.size)
    }

    @Test
    fun `a forced refresh inside the cooldown does nothing, after it fetches`() = runTest {
        cache(AniListEntry.Matched(media(fetchedAt = NOW - 30.seconds)))
        useCase(slug, "Sousou no Frieren", forceRefresh = true)
        assertTrue(repository.refreshed.isEmpty())

        cache(AniListEntry.Matched(media(fetchedAt = NOW - 61.seconds)))
        useCase(slug, "Sousou no Frieren", forceRefresh = true)
        assertEquals(1, repository.refreshed.size)
    }

    @Test
    fun `a miss inside its retry window makes no request unless forced`() = runTest {
        cache(AniListEntry.NoMatch(checkedAt = NOW - 1.days, retryAfter = NOW + 6.days))

        useCase(slug, "Sousou no Frieren")
        assertTrue(repository.searches.isEmpty())

        useCase(slug, "Sousou no Frieren", forceRefresh = true)
        assertEquals(listOf("Sousou no Frieren"), repository.searches)
    }

    @Test
    fun `a failed fetch is returned and the cache is untouched`() = runTest {
        cache(AniListEntry.Matched(media(fetchedAt = NOW - 8.days)))
        repository.failNetwork = true

        assertEquals(DomainError.Network, useCase(slug, "Sousou no Frieren").exceptionOrNull())
        assertEquals(AniListEntry.Matched(media(fetchedAt = NOW - 8.days)), repository.entries.value[slug])
    }

    @Test
    fun `a failed search is returned and nothing is saved`() = runTest {
        repository.failNetwork = true

        assertEquals(DomainError.Network, useCase(slug, "Sousou no Frieren").exceptionOrNull())
        assertTrue(repository.saved.isEmpty())
    }
}
