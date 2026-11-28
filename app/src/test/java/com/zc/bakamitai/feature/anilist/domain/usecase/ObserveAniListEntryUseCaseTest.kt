package com.zc.bakamitai.feature.anilist.domain.usecase

import app.cash.turbine.test
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.media
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.repository.FakeAniListRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveAniListEntryUseCaseTest {

    private val slug = ShowSlug("frieren")
    private val repository = FakeAniListRepository()

    @Test
    fun `passes the cache through and never searches`() = runTest {
        ObserveAniListEntryUseCase(repository)(slug).test {
            assertEquals(AniListEntry.Unknown, awaitItem())

            repository.entries.value = mapOf(slug to AniListEntry.Matched(media()))
            assertEquals(AniListEntry.Matched(media()), awaitItem())
        }

        assertEquals(emptyList(), repository.searches)
        assertEquals(emptyList(), repository.refreshed)
    }
}
