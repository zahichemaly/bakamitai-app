package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ParseTitleHintsUseCaseTest {

    private val parse = ParseTitleHintsUseCase()

    @Test
    fun `S3 is season 3 and is removed from the search text`() {
        val hints = parse("Re:Zero kara Hajimeru Isekai Seikatsu S3")

        assertEquals("Re:Zero kara Hajimeru Isekai Seikatsu", hints.searchTitle)
        assertEquals(3, hints.seasonNumber)
    }

    @Test
    fun `every spelling of a season is read`() {
        assertEquals(2, parse("Show 2nd Season").seasonNumber)
        assertEquals(3, parse("Show Season 3").seasonNumber)
        assertEquals(3, parse("Show 3rd").seasonNumber)
        assertEquals(3, parse("Show Third Season").seasonNumber)
        assertEquals(4, parse("Show S 4").seasonNumber)
        assertEquals(2, parse("Show (Season 2)").seasonNumber)
        assertEquals("Show", parse("Show: Season 2").searchTitle)
    }

    @Test
    fun `a trailing Roman numeral is a season`() {
        val hints = parse("Mob Psycho 100 III")

        assertEquals("Mob Psycho 100", hints.searchTitle)
        assertEquals(3, hints.seasonNumber)
    }

    @Test
    fun `a year in parentheses or trailing is read and removed`() {
        assertEquals(2019, parse("Dr. Stone (2019)").year)
        assertEquals("Dr. Stone", parse("Dr. Stone [2019]").searchTitle)
        assertEquals(2019, parse("Dororo 2019").year)
        assertNull(parse("Mob Psycho 100").year)
    }

    @Test
    fun `a year and a season can both be at the end`() {
        val hints = parse("Show S2 (2020)")

        assertEquals("Show", hints.searchTitle)
        assertEquals(2, hints.seasonNumber)
        assertEquals(2020, hints.year)
    }

    @Test
    fun `a part or cour is removed but is not a season`() {
        val hints = parse("Attack on Titan Part 2")

        assertEquals("Attack on Titan", hints.searchTitle)
        assertNull(hints.seasonNumber)
    }

    @Test
    fun `movie and OVA set the format and stay in the search text`() {
        assertEquals(MediaFormat.MOVIE, parse("Bakuten!! Movie").format)
        assertEquals("Bakuten!! Movie", parse("Bakuten!! Movie").searchTitle)
        assertEquals(MediaFormat.MOVIE, parse("Gintama The Movie").format)
        assertEquals(MediaFormat.OVA, parse("Show OVA").format)
        assertEquals(MediaFormat.SPECIAL, parse("Show Special").format)
        assertNull(parse("Show").format)
    }

    @Test
    fun `a title without markers is unchanged`() {
        val hints = parse("  Sousou   no Frieren ")

        assertEquals("Sousou no Frieren", hints.searchTitle)
        assertNull(hints.seasonNumber)
        assertNull(hints.fallbackTitle)
    }

    @Test
    fun `the fallback drops a subtitle and parentheses`() {
        assertEquals("Oshi no Ko", parse("Oshi no Ko - Season of the Idol").fallbackTitle)
        assertEquals("Kaiju No. 8", parse("Kaiju No. 8 (TV)").fallbackTitle)
    }

    @Test
    fun `curly and straight apostrophes normalize the same`() {
        assertEquals(normalize("Frieren: Journey's End"), normalize("Frieren: Journey’s End"))
    }
}
