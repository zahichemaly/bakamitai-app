package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StaffEdgeDTO(
    @SerialName("role") val role: String? = null,
    @SerialName("node") val node: PersonDTO? = null,
)
