package com.zc.bakamitai.feature.anilist.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The AniList cache's platform wiring (docs/9-anilist.md §4.3); the rules around it are unit tested. */
@RunWith(AndroidJUnit4::class)
class AniListDaoTest {

    private lateinit var database: AniListDatabase
    private lateinit var matchDao: AniListMatchDao
    private lateinit var mediaDao: AniListMediaDao

    private fun match(slug: String, id: Int? = 1, english: String? = "English $slug") = AniListMatchEntity(
        slug = slug,
        anilistId = id,
        malId = null,
        titleRomaji = "Romaji $slug",
        titleEnglish = english,
        titleNative = null,
        score = 0.9,
        resolvedAt = 1,
        retryAfter = null,
    )

    private fun page(mediaId: Int, page: Int) =
        AniListCastPageEntity(mediaId = mediaId, page = page, hasNextPage = true, fetchedAt = 1, payload = "{}")

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder<AniListDatabase>(context).build()
        matchDao = database.matchDao()
        mediaDao = database.mediaDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertMatchesSavesABatchAndGetMatchesReadsAWindow() = runTest {
        matchDao.upsertMatches(listOf(match("a"), match("b", id = null, english = null), match("c")))

        assertEquals(setOf("a", "c"), matchDao.getMatches(listOf("a", "c", "missing")).map { it.slug }.toSet())
        assertNull(matchDao.getMatch("b")?.anilistId)
    }

    @Test
    fun titleRowsListOnlyEnglishTitlesAndFollowChanges() = runTest {
        matchDao.observeTitleRows().test {
            assertEquals(emptyList(), awaitItem())
            matchDao.upsertMatches(listOf(match("a"), match("b", english = null), match("c", english = "")))
            assertEquals(listOf(AniListTitleRow("a", "English a")), awaitItem())
        }
    }

    @Test
    fun saveMediaWritesTheMediaTheTitlesAndPageOneAndDropsTheOtherPages() = runTest {
        matchDao.upsertMatch(match("a", id = 7, english = null))
        mediaDao.saveCastPage(page(7, 2))

        mediaDao.saveMedia(
            media = AniListMediaEntity(id = 7, fetchedAt = 2, payload = "{}"),
            match = match("a", id = 7, english = "Fresh"),
            firstCastPage = page(7, 1),
        )

        assertEquals(2L, mediaDao.getMedia(7)?.fetchedAt)
        assertEquals("Fresh", matchDao.getMatch("a")?.titleEnglish)
        assertEquals(1, mediaDao.getCastPage(7, 1)?.page)
        assertNull(mediaDao.getCastPage(7, 2))
    }
}
