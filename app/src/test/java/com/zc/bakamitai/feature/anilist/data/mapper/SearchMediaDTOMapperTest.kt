package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.common.util.AniListFixtures
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SearchMediaDTOMapperTest {

    private val candidates = AniListDecoding.search(AniListFixtures.SEARCH_RE_ZERO).map { it.toDomain() }

    @Test
    fun `a candidate keeps its ids, titles, synonyms and years`() {
        val first = candidates.first()

        assertEquals(AniListId(21355), first.id)
        assertEquals(31240, first.malId)
        assertEquals("Re:Zero kara Hajimeru Isekai Seikatsu", first.titles.romaji)
        assertEquals(listOf("ReZero"), first.synonyms)
        assertEquals(2016, first.startYear)
        assertEquals(2016, first.seasonYear)
    }

    @Test
    fun `a movie has no season and an OVA only a start year`() {
        val movie = candidates[3]
        val ova = candidates[4]

        assertEquals(MediaFormat.MOVIE, movie.format)
        assertNull(movie.season)
        assertEquals(MediaFormat.OVA, ova.format)
        assertNull(ova.titles.english)
        assertEquals(2019, ova.startYear)
    }
}
