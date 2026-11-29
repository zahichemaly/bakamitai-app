package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** [airingAt] is unix seconds. */
@Serializable
data class NextAiringEpisodeDTO(
    @SerialName("episode") val episode: Int? = null,
    @SerialName("airingAt") val airingAt: Long? = null,
)
