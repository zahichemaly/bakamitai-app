package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A character with the voice actors of both languages (the query's `japanese` and `english` aliases). */
@Serializable
data class CharacterEdgeDTO(
    @SerialName("role") val role: String? = null,
    @SerialName("node") val node: CharacterDTO? = null,
    @SerialName("japanese") val japanese: List<PersonDTO>? = null,
    @SerialName("english") val english: List<PersonDTO>? = null,
)
