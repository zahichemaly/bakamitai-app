package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.common.util.AniListFixtures
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import com.zc.bakamitai.feature.anilist.domain.model.MediaSeason
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus
import com.zc.bakamitai.feature.anilist.domain.model.PartialDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class MediaDTOMapperTest {

    private val fetchedAt = Instant.parse("2026-11-28T12:00:00Z")
    private val page = CastPage(emptyList(), page = 1, hasNextPage = false)

    private fun map(fixture: String) = AniListDecoding.media(fixture).toDomain(fetchedAt, page)

    @Test
    fun `an airing show keeps its next episode, its null English title and its markup`() {
        val media = map(AniListFixtures.MEDIA_AIRING)

        assertEquals(AniListId(163134), media.id)
        assertNull(media.titles.english)
        assertEquals("Re:ゼロから始める異世界生活 第3期", media.titles.native)
        assertEquals(MediaStatus.RELEASING, media.status)
        assertEquals(MediaFormat.TV, media.format)
        assertEquals(MediaSeason.FALL, media.season)
        assertNull(media.episodes)
        assertEquals(78, media.averageScore)
        assertEquals(listOf("White Fox"), media.studios)
        assertEquals(9, media.nextAiring?.episode)
        assertEquals(Instant.fromEpochSeconds(1_767_096_000), media.nextAiring?.airingAt)
        assertEquals(true, media.synopsis?.contains("<br>"))
        assertEquals("https://anilist.co/anime/163134", media.siteUrl)
        assertEquals(fetchedAt, media.fetchedAt)
    }

    @Test
    fun `staff keep their role, and one without an image has none`() {
        val staff = map(AniListFixtures.MEDIA_AIRING).staff

        assertEquals(listOf("Director", "Series Composition"), staff.map { it.role })
        assertEquals("https://s4.anilist.co/staff1.jpg", staff[0].imageUrl)
        assertNull(staff[1].imageUrl)
    }

    @Test
    fun `a finished show has no next episode and full dates`() {
        val media = map(AniListFixtures.MEDIA_FINISHED)

        assertNull(media.nextAiring)
        assertEquals(28, media.episodes)
        assertEquals(PartialDate(2023, 9, 29), media.startDate)
        assertEquals(PartialDate(2024, 3, 22), media.endDate)
    }

    @Test
    fun `a partial date keeps the parts it has and an empty one is null`() {
        val media = map(AniListFixtures.MEDIA_PARTIAL_DATES)

        assertEquals(PartialDate(2026, null, null), media.startDate)
        assertNull(media.endDate)
        assertNull(media.titles.english)
    }

    @Test
    fun `a media with every field null maps with empty lists`() {
        val media = map(AniListFixtures.MEDIA_NULLS)

        assertNull(media.synopsis)
        assertNull(media.format)
        assertNull(media.startDate)
        assertEquals(emptyList(), media.genres)
        assertEquals(emptyList(), media.studios)
        assertEquals(emptyList(), media.staff)
    }

    @Test
    fun `an unknown enum value is null and a blank synopsis is null`() {
        val media = map(AniListFixtures.MEDIA_UNKNOWN_ENUMS)

        assertNull(media.format)
        assertNull(media.status)
        assertNull(media.season)
        assertNull(media.synopsis)
    }
}
