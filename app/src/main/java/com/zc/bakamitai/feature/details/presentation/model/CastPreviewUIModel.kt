package com.zc.bakamitai.feature.details.presentation.model

import androidx.compose.runtime.Immutable
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.model.CharacterUIModel
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow.model.StaffUIModel
import kotlinx.collections.immutable.ImmutableList

/**
 * The Cast & Staff tab: the first characters and staff.
 *
 * @property hasMoreCharacters AniList has more characters than [characters]: "See all" opens the Cast screen.
 */
@Immutable
data class CastPreviewUIModel(
    val characters: ImmutableList<CharacterUIModel>,
    val staff: ImmutableList<StaffUIModel>,
    val hasMoreCharacters: Boolean,
)
