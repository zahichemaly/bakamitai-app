package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GraphQlErrorDTO(
    @SerialName("message") val message: String? = null,
    @SerialName("status") val status: Int? = null,
)
