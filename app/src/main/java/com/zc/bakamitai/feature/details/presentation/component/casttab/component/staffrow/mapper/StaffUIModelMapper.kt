package com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow.mapper

import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.anilist.domain.model.StaffMember
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow.model.StaffUIModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

/** The staff in AniList's order; the index keeps one person's several roles apart. */
fun List<StaffMember>.toStaffUIModels(): ImmutableList<StaffUIModel> = mapIndexed { index, member ->
    val name = UiText.StringValue(member.name)
    val role = member.role?.let { UiText.StringValue(it) }
    StaffUIModel(
        key = "${member.id}#$index",
        name = name,
        role = role,
        imageUrl = member.imageUrl,
        description = role?.let { UiText.StringResource(StringResource.cd_cast_staff, listOf(name, it)) } ?: name,
    )
}.toImmutableList()
