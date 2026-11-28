package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The `data` of a candidate search. */
@Serializable
data class SearchDataDTO(
    @SerialName("Page") val page: SearchPageDTO? = null,
)
