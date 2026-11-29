package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The envelope of every AniList response; [errors] can come with a `200` and a `null` [data]. */
@Serializable
data class GraphQlResponseDTO<T>(
    @SerialName("data") val data: T? = null,
    @SerialName("errors") val errors: List<GraphQlErrorDTO>? = null,
)
