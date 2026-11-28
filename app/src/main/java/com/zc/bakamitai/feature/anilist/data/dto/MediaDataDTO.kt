package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The `data` of the details query. */
@Serializable
data class MediaDataDTO(
    @SerialName("Media") val media: MediaDTO? = null,
)
