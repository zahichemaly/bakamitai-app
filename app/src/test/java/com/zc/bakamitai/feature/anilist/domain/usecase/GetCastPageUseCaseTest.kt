package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.repository.FakeAniListRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetCastPageUseCaseTest {

    private val slug = ShowSlug("frieren")
    private val repository = FakeAniListRepository()
    private val useCase = GetCastPageUseCase(repository)

    @Test
    fun `returns the page of the repository`() = runTest {
        val page = CastPage(emptyList(), page = 2, hasNextPage = false)
        repository.castPages[2] = page

        assertEquals(Result.success(page), useCase(slug, 2))
        assertEquals(listOf(slug to 2), repository.castPageRequests)
    }

    @Test
    fun `propagates a failure`() = runTest {
        assertEquals(DomainError.NotFound, useCase(slug, 3).exceptionOrNull())
    }
}
