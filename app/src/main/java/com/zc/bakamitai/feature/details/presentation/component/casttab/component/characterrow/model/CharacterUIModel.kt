package com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.model

import androidx.compose.runtime.Immutable
import com.zc.bakamitai.common.ui.text.UiText

/**
 * A character and their voice actors, on the Cast & Staff tab and the Cast screen.
 *
 * @property role "MAIN", "SUPPORTING" or "BACKGROUND"; `null` when AniList gives none.
 * @property japaneseVoice the first Japanese voice actor's name, or `null`.
 * @property englishVoice the first English voice actor's name, or `null`.
 * @property description what TalkBack reads for the whole row.
 */
@Immutable
data class CharacterUIModel(
    val id: Int,
    val name: UiText,
    val role: UiText?,
    val isMain: Boolean,
    val imageUrl: String?,
    val japaneseVoice: UiText?,
    val englishVoice: UiText?,
    val description: UiText,
)
