package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.feature.anilist.data.dto.CharacterConnectionDTO
import com.zc.bakamitai.feature.anilist.data.dto.CharacterEdgeDTO
import com.zc.bakamitai.feature.anilist.data.dto.PersonDTO
import com.zc.bakamitai.feature.anilist.domain.model.CastCharacter
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.model.CharacterRole
import com.zc.bakamitai.feature.anilist.domain.model.VoiceActor

/**
 * One page of characters. A character can appear in several edges (one per role): only the first is kept. A
 * character with no usable name is dropped. Of each language's voice actors the first is shown.
 *
 * @param requestedPage used when AniList's `pageInfo` doesn't say which page this is.
 */
fun CharacterConnectionDTO.toDomain(requestedPage: Int): CastPage = CastPage(
    characters = edges.orEmpty().mapNotNull { it.toDomain() }.distinctBy { it.id },
    page = pageInfo?.currentPage ?: requestedPage,
    hasNextPage = pageInfo?.hasNextPage ?: false,
)

private fun CharacterEdgeDTO.toDomain(): CastCharacter? {
    val character = node ?: return null
    val name = character.name?.full?.takeIf { it.isNotBlank() } ?: character.name?.native?.takeIf { it.isNotBlank() }
    return name?.let {
        CastCharacter(
            id = character.id,
            name = it,
            nativeName = character.name?.native?.takeIf { native -> native.isNotBlank() && native != it },
            imageUrl = character.image?.large?.takeIf { url -> url.isNotBlank() },
            role = role.toEnumOrNull<CharacterRole>(),
            japaneseVoiceActor = japanese.orEmpty().firstNotNullOfOrNull { actor -> actor.toDomain() },
            englishVoiceActor = english.orEmpty().firstNotNullOfOrNull { actor -> actor.toDomain() },
        )
    }
}

private fun PersonDTO.toDomain(): VoiceActor? {
    val displayName = name?.full?.takeIf { it.isNotBlank() } ?: name?.native?.takeIf { it.isNotBlank() }
    val imageUrl = image?.large?.takeIf { it.isNotBlank() }
    return displayName?.let { VoiceActor(id = id, name = it, imageUrl = imageUrl) }
}
