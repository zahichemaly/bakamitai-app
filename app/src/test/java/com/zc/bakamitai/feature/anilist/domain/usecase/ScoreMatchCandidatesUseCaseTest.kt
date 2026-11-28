package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.feature.anilist.domain.AniListTestData.candidate
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.reZero
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.MatchCandidate
import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScoreMatchCandidatesUseCaseTest {

    private val parse = ParseTitleHintsUseCase()
    private val score = ScoreMatchCandidatesUseCase(parse)

    private fun pick(title: String, candidates: List<MatchCandidate>) =
        score(parse(title), candidates)?.candidate?.id

    @Test
    fun `Re Zero S3 picks season 3, not season 2`() {
        assertEquals(AniListId(163134), pick("Re:Zero kara Hajimeru Isekai Seikatsu S3", reZero))
    }

    @Test
    fun `Re Zero S2 picks season 2`() {
        assertEquals(AniListId(108632), pick("Re:Zero kara Hajimeru Isekai Seikatsu S2", reZero))
    }

    @Test
    fun `no season hint picks the first season, not Season 3`() {
        assertEquals(AniListId(21355), pick("Re:Zero kara Hajimeru Isekai Seikatsu", reZero))
    }

    @Test
    fun `a season that AniList does not list is not matched`() {
        assertNull(pick("Re:Zero kara Hajimeru Isekai Seikatsu S5", reZero.take(2)))
    }

    @Test
    fun `a movie hint picks the movie`() {
        val movie = candidate(1, "Bakuten!! Movie", format = MediaFormat.MOVIE)
        val series = candidate(2, "Bakuten!!", format = MediaFormat.TV)

        assertEquals(AniListId(1), pick("Bakuten!! Movie", listOf(series, movie)))
    }

    @Test
    fun `a year hint chooses between remakes`() {
        val old = candidate(1, "Dororo", seasonYear = 1969)
        val new = candidate(2, "Dororo", seasonYear = 2019)

        assertEquals(AniListId(2), pick("Dororo (2019)", listOf(old, new)))
    }

    @Test
    fun `the Nth unmarked TV entry is season N`() {
        val first = candidate(1, "Spy x Family", seasonYear = 2022)
        val second = candidate(2, "Spy x Family Cour 2", seasonYear = 2022)
        val sequel = candidate(3, "Spy x Family Dai 2 Ki", seasonYear = 2023)

        assertEquals(AniListId(3), pick("Spy x Family S3", listOf(first, sequel, second)))
    }

    @Test
    fun `a title that matches nothing is not matched`() {
        assertNull(pick("Completely Different Show", reZero))
    }

    @Test
    fun `two equally good entries are ambiguous`() {
        val a = candidate(1, "Same Title", seasonYear = 2020)
        val b = candidate(2, "Same Title", seasonYear = 2020)

        // Equal scores of 0.60 (below the 0.75 sure mark) leave no margin, so neither is accepted.
        assertNull(pick("Same Title", listOf(a, b)))
    }

    @Test
    fun `no candidates is not matched`() {
        assertNull(pick("Anything", emptyList()))
    }

    @Test
    fun `the English title and synonyms are matched too`() {
        val entry = candidate(
            id = 1,
            romaji = "Sousou no Frieren",
            english = "Frieren: Beyond Journey's End",
            synonyms = listOf("Frieren"),
        )

        assertEquals(AniListId(1), pick("Frieren Beyond Journeys End", listOf(entry)))
    }
}
