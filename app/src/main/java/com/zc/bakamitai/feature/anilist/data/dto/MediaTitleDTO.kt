package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MediaTitleDTO(
    @SerialName("romaji") val romaji: String? = null,
    @SerialName("english") val english: String? = null,
    @SerialName("native") val native: String? = null,
)
