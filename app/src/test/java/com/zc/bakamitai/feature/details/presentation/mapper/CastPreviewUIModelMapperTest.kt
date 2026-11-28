package com.zc.bakamitai.feature.details.presentation.mapper

import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.media
import com.zc.bakamitai.feature.anilist.domain.model.CastCharacter
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.model.CharacterRole
import com.zc.bakamitai.feature.anilist.domain.model.StaffMember
import com.zc.bakamitai.feature.anilist.domain.model.VoiceActor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CastPreviewUIModelMapperTest {

    private fun character(id: Int, role: CharacterRole? = CharacterRole.SUPPORTING, english: Boolean = true) =
        CastCharacter(
            id = id,
            name = "Character $id",
            nativeName = null,
            imageUrl = null,
            role = role,
            japaneseVoiceActor = VoiceActor(100 + id, "JP $id", null),
            englishVoiceActor = VoiceActor(200 + id, "EN $id", null).takeIf { english },
        )

    @Test
    fun `the tab shows 8 characters and 6 staff, and See all when there are more`() {
        val castMedia = media().copy(
            firstCastPage = CastPage((1..10).map { character(it) }, page = 1, hasNextPage = false),
            staff = (1..8).map { StaffMember(it, "Staff $it", null, "Director") },
        )

        val preview = castMedia.toCastPreviewUIModel()

        assertEquals(8, preview.characters.size)
        assertEquals(6, preview.staff.size)
        assertTrue(preview.hasMoreCharacters)
    }

    @Test
    fun `a next page means more even with fewer than 8 on the first`() {
        val castMedia = media().copy(firstCastPage = CastPage(listOf(character(1)), page = 1, hasNextPage = true))

        assertTrue(castMedia.toCastPreviewUIModel().hasMoreCharacters)
    }

    @Test
    fun `a main character is marked, and one without an English actor has no English line`() {
        val castMedia = media().copy(
            firstCastPage = CastPage(listOf(character(1, CharacterRole.MAIN, english = false)), 1, false),
        )

        val row = castMedia.toCastPreviewUIModel().characters.single()

        assertTrue(row.isMain)
        assertEquals(UiText.StringResource(StringResource.cast_role_main), row.role)
        assertEquals(UiText.StringValue("JP 1"), row.japaneseVoice)
        assertNull(row.englishVoice)
        assertFalse(castMedia.toCastPreviewUIModel().hasMoreCharacters)
    }

    @Test
    fun `TalkBack reads the name, the role and the voices as one sentence chain`() {
        val castMedia = media().copy(firstCastPage = CastPage(listOf(character(1, CharacterRole.MAIN)), 1, false))

        val name = UiText.StringValue("Character 1")
        val role = UiText.StringResource(StringResource.cd_cast_role_main)
        val first = UiText.StringResource(StringResource.cd_cast_character, listOf(name, role))
        val japanese = UiText.StringResource(StringResource.cd_cast_voice_japanese, listOf(UiText.StringValue("JP 1")))
        val english = UiText.StringResource(StringResource.cd_cast_voice_english, listOf(UiText.StringValue("EN 1")))
        val expected = UiText.StringResource(
            StringResource.anilist_sentences,
            listOf(UiText.StringResource(StringResource.anilist_sentences, listOf(first, japanese)), english),
        )
        assertEquals(expected, castMedia.toCastPreviewUIModel().characters.single().description)
    }
}
