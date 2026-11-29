package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PersonNameDTO(
    @SerialName("full") val full: String? = null,
    @SerialName("native") val native: String? = null,
)
