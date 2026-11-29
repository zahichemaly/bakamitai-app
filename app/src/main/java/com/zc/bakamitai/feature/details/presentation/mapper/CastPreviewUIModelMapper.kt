package com.zc.bakamitai.feature.details.presentation.mapper

import com.zc.bakamitai.feature.anilist.domain.model.AniListMedia
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.mapper.toUIModel
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow.mapper.toStaffUIModels
import com.zc.bakamitai.feature.details.presentation.model.CastPreviewUIModel
import kotlinx.collections.immutable.toImmutableList

/** Characters shown on the Cast & Staff tab; the Cast screen lists them all. */
const val CHARACTER_PREVIEW_COUNT = 8

/** Staff shown on the Cast & Staff tab (there is no full staff list, docs/9-anilist.md Q6). */
const val STAFF_PREVIEW_COUNT = 6

/** The tab's first characters and staff, from the first cast page that came with the details. */
fun AniListMedia.toCastPreviewUIModel(): CastPreviewUIModel {
    val characters = firstCastPage.characters
    return CastPreviewUIModel(
        characters = characters.take(CHARACTER_PREVIEW_COUNT).map { it.toUIModel() }.toImmutableList(),
        staff = staff.take(STAFF_PREVIEW_COUNT).toStaffUIModels(),
        hasMoreCharacters = characters.size > CHARACTER_PREVIEW_COUNT || firstCastPage.hasNextPage,
    )
}
