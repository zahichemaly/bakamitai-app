package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PageInfoDTO(
    @SerialName("currentPage") val currentPage: Int? = null,
    @SerialName("hasNextPage") val hasNextPage: Boolean? = null,
)
