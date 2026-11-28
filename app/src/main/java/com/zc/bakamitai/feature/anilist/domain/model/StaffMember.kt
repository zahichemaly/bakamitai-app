package com.zc.bakamitai.feature.anilist.domain.model

/** A staff member; [role] is AniList's free text ("Director", "Character Design (Eps 1-12)"). */
data class StaffMember(
    val id: Int,
    val name: String,
    val imageUrl: String?,
    val role: String?,
)
