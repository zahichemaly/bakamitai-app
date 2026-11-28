package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** The body of every AniList call: the GraphQL text and its variables. */
@Serializable
data class GraphQlRequestDTO(
    @SerialName("query") val query: String,
    @SerialName("variables") val variables: JsonObject,
)
