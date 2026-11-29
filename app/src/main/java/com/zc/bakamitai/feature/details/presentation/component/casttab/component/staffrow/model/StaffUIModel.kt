package com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow.model

import androidx.compose.runtime.Immutable
import com.zc.bakamitai.common.ui.text.UiText

/**
 * A staff member and their role as AniList writes it ("Director (eps 1-12)").
 *
 * @property key unique in the list: one person can hold several roles.
 */
@Immutable
data class StaffUIModel(
    val key: String,
    val name: UiText,
    val role: UiText?,
    val imageUrl: String?,
    val description: UiText,
)
