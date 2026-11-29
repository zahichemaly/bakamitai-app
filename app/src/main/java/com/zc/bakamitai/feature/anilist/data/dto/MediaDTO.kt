package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A show's details (docs/anilist-api.md §3.2). Also the cached payload (without [characters], which are cached by
 * page). Every field but [id] can be `null`; [format], [status] and [season] stay strings until the mapper.
 */
@Serializable
data class MediaDTO(
    @SerialName("id") val id: Int,
    @SerialName("siteUrl") val siteUrl: String? = null,
    @SerialName("title") val title: MediaTitleDTO? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("format") val format: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("episodes") val episodes: Int? = null,
    @SerialName("season") val season: String? = null,
    @SerialName("seasonYear") val seasonYear: Int? = null,
    @SerialName("startDate") val startDate: FuzzyDateDTO? = null,
    @SerialName("endDate") val endDate: FuzzyDateDTO? = null,
    @SerialName("averageScore") val averageScore: Int? = null,
    @SerialName("genres") val genres: List<String>? = null,
    @SerialName("studios") val studios: StudioConnectionDTO? = null,
    @SerialName("nextAiringEpisode") val nextAiringEpisode: NextAiringEpisodeDTO? = null,
    @SerialName("staff") val staff: StaffConnectionDTO? = null,
    @SerialName("characters") val characters: CharacterConnectionDTO? = null,
)
