package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One page of characters; also the cached payload of a cast page. */
@Serializable
data class CharacterConnectionDTO(
    @SerialName("pageInfo") val pageInfo: PageInfoDTO? = null,
    @SerialName("edges") val edges: List<CharacterEdgeDTO>? = null,
)
