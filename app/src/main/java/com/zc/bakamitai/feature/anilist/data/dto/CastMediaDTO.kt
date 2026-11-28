package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CastMediaDTO(
    @SerialName("characters") val characters: CharacterConnectionDTO? = null,
)
