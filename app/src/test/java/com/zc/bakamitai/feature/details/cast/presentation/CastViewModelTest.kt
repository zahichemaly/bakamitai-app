package com.zc.bakamitai.feature.details.cast.presentation

import app.cash.turbine.test
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.util.MainDispatcherRule
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.media
import com.zc.bakamitai.feature.anilist.domain.TitleOverlayFakes
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.model.CastCharacter
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.usecase.GetCastPageUseCase
import com.zc.bakamitai.feature.anilist.domain.usecase.ObserveAniListEntryUseCase
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CastViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val slug = "sousou-no-frieren"
    private val overlay = TitleOverlayFakes()
    private val aniList = overlay.aniList

    private fun character(id: Int) = CastCharacter(id, "Character $id", null, null, null, null, null)

    private fun page(number: Int, ids: IntRange, hasNext: Boolean) = CastPage(ids.map(::character), number, hasNext)

    private fun TestScope.createViewModel() = CastViewModel(
        slug = slug,
        getCastPage = GetCastPageUseCase(aniList),
        observeAniListEntry = ObserveAniListEntryUseCase(aniList),
        observeTitleOverrides = overlay.observeTitleOverrides(),
    ).also { viewModel ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        advanceUntilIdle()
    }

    private fun CastState.ids() = characters.map { it.id }

    @Test
    fun `page 1 shows its characters`() = runTest {
        aniList.castPages[1] = page(1, 1..25, hasNext = true)

        val state = createViewModel().state.value

        assertFalse(state.isLoading)
        assertEquals((1..25).toList(), state.ids())
        assertTrue(state.hasNextPage)
    }

    @Test
    fun `LoadMore appends the next page without duplicates, and stops after the last`() = runTest {
        aniList.castPages[1] = page(1, 1..25, hasNext = true)
        aniList.castPages[2] = page(2, 25..30, hasNext = false)
        val viewModel = createViewModel()

        viewModel.onIntent(CastIntent.LoadMore)
        advanceUntilIdle()
        viewModel.onIntent(CastIntent.LoadMore)
        advanceUntilIdle()

        assertEquals((1..30).toList(), viewModel.state.value.ids())
        assertFalse(viewModel.state.value.hasNextPage)
        assertEquals(listOf(1, 2), aniList.castPageRequests.map { it.second })
    }

    @Test
    fun `a failed next page keeps the rows, ignores LoadMore, and RetryLoadMore loads it`() = runTest {
        aniList.castPages[1] = page(1, 1..25, hasNext = true)
        val viewModel = createViewModel()

        viewModel.onIntent(CastIntent.LoadMore)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.hasLoadMoreError)
        assertEquals(25, viewModel.state.value.characters.size)

        viewModel.onIntent(CastIntent.LoadMore)
        advanceUntilIdle()
        assertEquals(2, aniList.castPageRequests.size)

        aniList.castPages[2] = page(2, 26..27, hasNext = false)
        viewModel.onIntent(CastIntent.RetryLoadMore)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.hasLoadMoreError)
        assertEquals(27, viewModel.state.value.characters.size)
    }

    @Test
    fun `a failed first page is the error, and Retry loads it`() = runTest {
        val viewModel = createViewModel()
        assertNotNull(viewModel.state.value.error)

        aniList.castPages[1] = page(1, 1..2, hasNext = false)
        viewModel.onIntent(CastIntent.Retry)
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(listOf(1, 2), viewModel.state.value.ids())
    }

    @Test
    fun `no characters is the empty state`() = runTest {
        aniList.castPages[1] = CastPage(emptyList(), 1, hasNextPage = false)

        assertTrue(createViewModel().state.value.isEmpty)
    }

    @Test
    fun `the title is the romaji one, or the English one while English titles is on`() = runTest {
        aniList.castPages[1] = page(1, 1..1, hasNext = false)
        aniList.entries.value = mapOf(ShowSlug(slug) to AniListEntry.Matched(media()))
        val viewModel = createViewModel()
        assertEquals(UiText.StringValue("Sousou no Frieren"), viewModel.state.value.title)

        overlay.setEnglishTitles(true)
        advanceUntilIdle()

        assertEquals(UiText.StringValue("Frieren: Beyond Journey's End"), viewModel.state.value.title)
    }

    @Test
    fun `back navigates back`() = runTest {
        aniList.castPages[1] = page(1, 1..1, hasNext = false)
        val viewModel = createViewModel()

        viewModel.effect.test {
            viewModel.onIntent(CastIntent.BackClicked)
            assertEquals(CastEffect.NavigateBack, awaitItem())
        }
    }
}
