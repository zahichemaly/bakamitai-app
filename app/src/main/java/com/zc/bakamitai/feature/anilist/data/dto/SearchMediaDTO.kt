package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A candidate, with the fields the matcher scores. Every field but [id] can be `null`. */
@Serializable
data class SearchMediaDTO(
    @SerialName("id") val id: Int,
    @SerialName("idMal") val idMal: Int? = null,
    @SerialName("title") val title: MediaTitleDTO? = null,
    @SerialName("synonyms") val synonyms: List<String>? = null,
    @SerialName("format") val format: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("season") val season: String? = null,
    @SerialName("seasonYear") val seasonYear: Int? = null,
    @SerialName("startDate") val startDate: FuzzyDateDTO? = null,
)
