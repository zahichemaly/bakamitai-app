package com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.mapper

import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.anilist.domain.model.CastCharacter
import com.zc.bakamitai.feature.anilist.domain.model.CharacterRole
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.model.CharacterUIModel

fun CastCharacter.toUIModel(): CharacterUIModel {
    val name = UiText.StringValue(name)
    val japanese = japaneseVoiceActor?.let { UiText.StringValue(it.name) }
    val english = englishVoiceActor?.let { UiText.StringValue(it.name) }
    val description = buildList {
        add(
            role?.let { UiText.StringResource(StringResource.cd_cast_character, listOf(name, it.toSpokenRole())) }
                ?: UiText.StringResource(StringResource.cd_cast_character_no_role, listOf(name)),
        )
        japanese?.let { add(UiText.StringResource(StringResource.cd_cast_voice_japanese, listOf(it))) }
        english?.let { add(UiText.StringResource(StringResource.cd_cast_voice_english, listOf(it))) }
    }
    return CharacterUIModel(
        id = id,
        name = name,
        role = role?.toLabel(),
        isMain = role == CharacterRole.MAIN,
        imageUrl = imageUrl,
        japaneseVoice = japanese,
        englishVoice = english,
        description = description.joinedAsSentences(),
    )
}

/** "Subaru Natsuki, main character. Japanese voice: Yuusuke Kobayashi. English voice: Sean Chiplock." */
private fun List<UiText>.joinedAsSentences(): UiText = reduce { joined, next ->
    UiText.StringResource(StringResource.anilist_sentences, listOf(joined, next))
}

private fun CharacterRole.toLabel(): UiText = UiText.StringResource(
    when (this) {
        CharacterRole.MAIN -> StringResource.cast_role_main
        CharacterRole.SUPPORTING -> StringResource.cast_role_supporting
        CharacterRole.BACKGROUND -> StringResource.cast_role_background
    },
)

private fun CharacterRole.toSpokenRole(): UiText = UiText.StringResource(
    when (this) {
        CharacterRole.MAIN -> StringResource.cd_cast_role_main
        CharacterRole.SUPPORTING -> StringResource.cd_cast_role_supporting
        CharacterRole.BACKGROUND -> StringResource.cd_cast_role_background
    },
)
