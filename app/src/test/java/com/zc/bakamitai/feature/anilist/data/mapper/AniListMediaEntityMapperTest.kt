package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.common.data.network.appJson
import com.zc.bakamitai.common.util.AniListFixtures
import com.zc.bakamitai.feature.anilist.data.local.AniListMediaEntity
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class AniListMediaEntityMapperTest {

    private val fetchedAt = Instant.parse("2026-11-28T12:00:00Z")
    private val page = CastPage(emptyList(), page = 1, hasNextPage = false)

    @Test
    fun `the cached payload has no characters and round-trips to the same media`() {
        val dto = AniListDecoding.media(AniListFixtures.MEDIA_AIRING)

        val entity = dto.toEntity(appJson, fetchedAt)

        assertEquals(163134, entity.id)
        assertEquals(fetchedAt.toEpochMilliseconds(), entity.fetchedAt)
        assertEquals(false, entity.payload.contains("characters\":{"))
        assertEquals(dto.copy(characters = null).toDomain(fetchedAt, page), entity.toDomain(appJson, page))
    }

    @Test
    fun `a payload that no longer decodes counts as a missing row`() {
        val corrupt = AniListMediaEntity(id = 1, fetchedAt = 0, payload = "{not json")

        assertNull(corrupt.toDomain(appJson, page))
    }

    @Test
    fun `a cast page entity keeps its page and next page flag`() {
        val characters = AniListDecoding.characters(AniListFixtures.CAST_PAGE_1)

        val entity = characters.toEntity(appJson, mediaId = 154587, page = 1, fetchedAt = fetchedAt)

        assertEquals(true, entity.hasNextPage)
        assertEquals(listOf(10, 11), entity.toDomain(appJson)?.characters?.map { it.id })
        assertEquals(true, entity.toDomain(appJson)?.hasNextPage)
    }
}
