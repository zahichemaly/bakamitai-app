package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.common.data.network.appJson
import com.zc.bakamitai.common.util.AniListFixtures
import com.zc.bakamitai.feature.anilist.data.dto.GraphQlResponseDTO
import com.zc.bakamitai.feature.anilist.data.dto.SearchPageDTO
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus
import com.zc.bakamitai.feature.anilist.domain.usecase.ParseTitleHintsUseCase
import com.zc.bakamitai.feature.anilist.domain.usecase.ScoreMatchCandidatesUseCase
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The responses captured from the live API decode and map as the code expects (docs/anilist-api.md §4). */
class LiveCaptureTest {

    private val parse = ParseTitleHintsUseCase()
    private val score = ScoreMatchCandidatesUseCase(parse)
    private val reZero = AniListDecoding.search(AniListFixtures.SEARCH_RE_ZERO_LIVE).map { it.toDomain() }

    private val noCast = CastPage(characters = emptyList(), page = 1, hasNextPage = false)

    private fun pick(title: String) = score(parse(title), reZero)?.candidate?.id

    @Test
    fun `the live Re Zero search decodes every entry, the unreleased one included`() {
        assertEquals(7, reZero.size)
        val fifth = reZero.last()
        assertEquals(MediaStatus.NOT_YET_RELEASED, fifth.status)
        assertNull(fifth.seasonYear)
        assertNull(fifth.startYear)
        assertNull(fifth.titles.english)
        assertEquals(MediaFormat.OVA, reZero[1].format)
    }

    @Test
    fun `the matcher picks each Re Zero season from the live candidates`() {
        assertEquals(AniListId(21355), pick("Re:Zero kara Hajimeru Isekai Seikatsu"))
        assertEquals(AniListId(163134), pick("Re:Zero kara Hajimeru Isekai Seikatsu S3"))
        assertEquals(AniListId(189046), pick("Re:Zero kara Hajimeru Isekai Seikatsu S4"))
    }

    @Test
    fun `a batch with no candidates for a title is an empty list`() {
        val data = appJson.decodeFromString(
            GraphQlResponseDTO.serializer(MapSerializer(String.serializer(), SearchPageDTO.serializer().nullable)),
            AniListFixtures.read(AniListFixtures.SEARCH_BATCH_LIVE),
        ).data.orEmpty()

        assertEquals(listOf(2, 0, 0), listOf("r0", "r1", "r2").map { data[it]?.media.orEmpty().size })
    }

    @Test
    fun `the live finished show maps its fields`() {
        val dto = AniListDecoding.media(AniListFixtures.MEDIA_LIVE_FINISHED)
        val media = dto.toDomain(fetchedAt = Instant.fromEpochSeconds(0), firstCastPage = noCast)

        assertEquals(MediaStatus.FINISHED, media.status)
        assertEquals(16, media.episodes)
        assertEquals(listOf("WHITE FOX"), media.studios)
        assertNull(media.nextAiring)
        assertTrue(dto.description.orEmpty().contains("<br><br>\n(Source: Crunchyroll)"))
        assertEquals("Original Story", media.staff.first().role)
    }

    @Test
    fun `the live airing show has a next episode and no episode count`() {
        val media = AniListDecoding.media(AniListFixtures.MEDIA_LIVE_AIRING)
            .toDomain(fetchedAt = Instant.fromEpochSeconds(0), firstCastPage = noCast)

        assertEquals(MediaStatus.RELEASING, media.status)
        assertNull(media.episodes)
        assertNotNull(media.nextAiring)
        assertNull(media.endDate?.year)
    }

    @Test
    fun `a live cast page keeps the first voice actor of each language`() {
        val page = AniListDecoding.characters(AniListFixtures.CAST_PAGE_LIVE).toDomain(requestedPage = 2)

        assertEquals(2, page.page)
        assertTrue(page.hasNextPage)
        assertTrue(page.characters.all { it.japaneseVoiceActor != null })
    }
}
