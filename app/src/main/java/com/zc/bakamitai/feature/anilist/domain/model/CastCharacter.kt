package com.zc.bakamitai.feature.anilist.domain.model

/** A character and the first Japanese and English voice actor AniList lists for them (either can be missing). */
data class CastCharacter(
    val id: Int,
    val name: String,
    val nativeName: String?,
    val imageUrl: String?,
    val role: CharacterRole?,
    val japaneseVoiceActor: VoiceActor?,
    val englishVoiceActor: VoiceActor?,
)
