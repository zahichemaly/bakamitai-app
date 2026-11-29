package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.common.util.AniListFixtures
import com.zc.bakamitai.feature.anilist.data.dto.CharacterConnectionDTO
import com.zc.bakamitai.feature.anilist.data.dto.CharacterDTO
import com.zc.bakamitai.feature.anilist.data.dto.CharacterEdgeDTO
import com.zc.bakamitai.feature.anilist.data.dto.PersonNameDTO
import com.zc.bakamitai.feature.anilist.domain.model.CharacterRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CharacterConnectionDTOMapperTest {

    private val page = AniListDecoding.characters(AniListFixtures.CAST_PAGE_1).toDomain(requestedPage = 1)

    @Test
    fun `a duplicate character keeps its first edge and a nameless one is dropped`() {
        assertEquals(listOf(10, 11), page.characters.map { it.id })
        assertEquals(CharacterRole.MAIN, page.characters.first().role)
    }

    @Test
    fun `the first voice actor of each language is shown, and a missing language is null`() {
        val frieren = page.characters[0]
        val fern = page.characters[1]

        assertEquals("Atsumi Tanezaki", frieren.japaneseVoiceActor?.name)
        assertNull(frieren.englishVoiceActor)
        assertEquals("Kana Ichinose", fern.japaneseVoiceActor?.name)
        assertEquals("Billie Kay", fern.englishVoiceActor?.name)
        assertNull(fern.imageUrl)
    }

    @Test
    fun `the page number and the next page come from pageInfo`() {
        assertEquals(1, page.page)
        assertTrue(page.hasNextPage)

        val last = AniListDecoding.characters(AniListFixtures.CAST_PAGE_2_LAST).toDomain(requestedPage = 2)
        assertEquals(2, last.page)
        assertEquals(false, last.hasNextPage)
    }

    @Test
    fun `a connection without pageInfo or edges is an empty last page of the requested number`() {
        val empty = CharacterConnectionDTO().toDomain(requestedPage = 3)

        assertEquals(emptyList(), empty.characters)
        assertEquals(3, empty.page)
        assertEquals(false, empty.hasNextPage)
    }

    @Test
    fun `the native name is kept only when it differs from the shown one`() {
        assertEquals("フリーレン", page.characters[0].nativeName)

        val same = CharacterConnectionDTO(
            edges = listOf(
                CharacterEdgeDTO(
                    node = CharacterDTO(id = 1, name = PersonNameDTO(full = "Kiri", native = "Kiri")),
                ),
            ),
        ).toDomain(requestedPage = 1)
        assertNull(same.characters.single().nativeName)
    }
}
