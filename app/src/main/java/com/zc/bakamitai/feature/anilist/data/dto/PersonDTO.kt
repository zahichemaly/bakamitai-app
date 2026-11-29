package com.zc.bakamitai.feature.anilist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A staff member or a voice actor. */
@Serializable
data class PersonDTO(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: PersonNameDTO? = null,
    @SerialName("image") val image: PersonImageDTO? = null,
)
