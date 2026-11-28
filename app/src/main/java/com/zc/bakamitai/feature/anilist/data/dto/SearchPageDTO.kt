package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One page of candidates, also each `r0`..`rN` alias of the batched search. */
@Serializable
data class SearchPageDTO(
    @SerialName("media") val media: List<SearchMediaDTO>? = null,
)
