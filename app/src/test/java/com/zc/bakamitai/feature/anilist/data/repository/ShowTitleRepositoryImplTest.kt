package com.zc.bakamitai.feature.anilist.data.repository

import app.cash.turbine.test
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.data.local.AniListMatchEntity
import com.zc.bakamitai.feature.anilist.data.local.FakeAniListMatchDao
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ShowTitleRepositoryImplTest {

    private val dao = FakeAniListMatchDao()
    private val repository = ShowTitleRepositoryImpl(dao)

    private fun row(slug: String, english: String?) = AniListMatchEntity(
        slug = slug,
        anilistId = 1,
        malId = null,
        titleRomaji = "Romaji",
        titleEnglish = english,
        titleNative = null,
        score = null,
        resolvedAt = 0,
        retryAfter = null,
    )

    @Test
    fun `only shows with an English title are listed`() = runTest {
        dao.upsertMatches(listOf(row("a", "Alpha"), row("b", null), row("c", "")))

        assertEquals(mapOf(ShowSlug("a") to "Alpha"), repository.getEnglishTitles())
    }

    @Test
    fun `the flow re-emits when a title is cached`() = runTest {
        repository.observeEnglishTitles().test {
            assertEquals(emptyMap(), awaitItem())

            dao.upsertMatch(row("a", "Alpha"))

            assertEquals(mapOf(ShowSlug("a") to "Alpha"), awaitItem())
        }
    }
}
