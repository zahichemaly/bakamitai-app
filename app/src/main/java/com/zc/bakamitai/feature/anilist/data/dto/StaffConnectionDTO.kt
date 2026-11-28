package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StaffConnectionDTO(
    @SerialName("edges") val edges: List<StaffEdgeDTO>? = null,
)
