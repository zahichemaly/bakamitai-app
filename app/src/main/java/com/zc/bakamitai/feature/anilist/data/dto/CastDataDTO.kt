package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The `data` of a cast page query. */
@Serializable
data class CastDataDTO(
    @SerialName("Media") val media: CastMediaDTO? = null,
)
