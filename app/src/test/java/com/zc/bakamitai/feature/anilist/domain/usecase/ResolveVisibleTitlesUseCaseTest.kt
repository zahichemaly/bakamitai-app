package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.common.domain.model.AppSettings
import com.zc.bakamitai.common.domain.model.Show
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.domain.repository.FakeSettingsRepository
import com.zc.bakamitai.common.domain.usecase.ObserveSettingsUseCase
import com.zc.bakamitai.common.util.FixedClock
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.NOW
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.candidate
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.AniListMatch
import com.zc.bakamitai.feature.anilist.domain.model.AniListTitles
import com.zc.bakamitai.feature.anilist.domain.model.VisibleTitleTracker
import com.zc.bakamitai.feature.anilist.domain.repository.FakeAniListRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ResolveVisibleTitlesUseCaseTest {

    private val settings = FakeSettingsRepository(AppSettings(englishTitles = true))
    private val repository = FakeAniListRepository()
    private val tracker = VisibleTitleTracker()
    private val clock = FixedClock(NOW)
    private val parse = ParseTitleHintsUseCase()
    private val visible = MutableStateFlow<List<Show>>(emptyList())

    private fun useCase() = ResolveVisibleTitlesUseCase(
        repository = repository,
        observeSettings = ObserveSettingsUseCase(settings),
        tracker = tracker,
        parseHints = parse,
        scoreCandidates = ScoreMatchCandidatesUseCase(parse),
        clock = clock,
    )

    private fun TestScope.start(useCase: ResolveVisibleTitlesUseCase = useCase()) {
        useCase(visible).launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        runCurrent()
    }

    private fun shows(count: Int) = (1..count).map { Show(ShowSlug("show-$it"), "Title $it", null) }

    private fun match(slug: String, id: Int?, retryAfter: Instant? = null) = AniListMatch(
        slug = ShowSlug(slug),
        id = id?.let(::AniListId),
        malId = null,
        titles = AniListTitles("Title", "English", null),
        score = 0.9,
        resolvedAt = NOW - 1.days,
        retryAfter = retryAfter,
    )

    @Test
    fun `with the switch off nothing is requested`() = runTest {
        settings.settings.value = AppSettings(englishTitles = false)
        start()

        visible.value = shows(5)
        runCurrent()

        assertTrue(repository.batches.isEmpty())
    }

    @Test
    fun `switching it on resolves the window already on screen`() = runTest {
        settings.settings.value = AppSettings(englishTitles = false)
        start()
        visible.value = shows(3)
        runCurrent()

        settings.settings.value = AppSettings(englishTitles = true)
        runCurrent()

        assertEquals(listOf(listOf("Title 1", "Title 2", "Title 3")), repository.batches)
    }

    @Test
    fun `unresolved shows go in batches of ten, 25 at most, in window order`() = runTest {
        start()

        visible.value = shows(30)
        runCurrent()

        assertEquals(listOf(10, 10, 5), repository.batches.map { it.size })
        assertEquals("Title 1", repository.batches.first().first())
        assertEquals("Title 25", repository.batches.last().last())
    }

    @Test
    fun `resolved shows and misses inside their retry window are skipped, expired misses are retried`() = runTest {
        repository.matches[ShowSlug("show-1")] = match("show-1", id = 1)
        repository.matches[ShowSlug("show-2")] = match("show-2", id = null, retryAfter = NOW + 1.days)
        repository.matches[ShowSlug("show-3")] = match("show-3", id = null, retryAfter = NOW - 1.seconds)
        start()

        visible.value = shows(4)
        runCurrent()

        assertEquals(listOf(listOf("Title 3", "Title 4")), repository.batches)
    }

    @Test
    fun `matches are saved with their titles and misses are saved too`() = runTest {
        repository.candidates["Title 1"] = listOf(candidate(11, "Title 1", english = "English One"))
        start()

        visible.value = shows(2)
        runCurrent()

        val (hit, miss) = repository.saved.single()
        assertEquals(AniListId(11), hit.candidate?.id)
        assertEquals("English One", hit.candidate?.titles?.english)
        assertEquals(null, miss.candidate)
    }

    @Test
    fun `a window that is already resolved makes no request`() = runTest {
        start()
        visible.value = shows(2)
        runCurrent()
        repository.batches.clear()

        visible.value = shows(2).reversed()
        runCurrent()

        assertTrue(repository.batches.isEmpty())
    }

    @Test
    fun `a failed batch saves nothing, is silent and is not retried for 60 seconds`() = runTest {
        repository.failNetwork = true
        start()

        visible.value = shows(3)
        runCurrent()
        assertEquals(1, repository.batches.size)
        assertTrue(repository.saved.isEmpty())

        visible.value = shows(4)
        runCurrent()
        assertEquals(listOf(listOf("Title 4")), repository.batches.drop(1))

        clock.instant = NOW + 61.seconds
        repository.failNetwork = false
        visible.value = shows(5)
        runCurrent()
        assertTrue(repository.batches.last().containsAll(listOf("Title 1", "Title 2", "Title 3")))
    }

    @Test
    fun `a second collector finds the shows the first one saved`() = runTest {
        val other = ResolveVisibleTitlesUseCase(
            repository,
            ObserveSettingsUseCase(settings),
            tracker,
            parse,
            ScoreMatchCandidatesUseCase(parse),
            clock,
        )
        start()
        start(other)

        visible.value = shows(3)
        runCurrent()

        assertEquals(1, repository.batches.size)
    }
}
