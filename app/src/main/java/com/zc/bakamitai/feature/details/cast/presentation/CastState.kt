package com.zc.bakamitai.feature.details.cast.presentation

import androidx.compose.runtime.Immutable
import com.zc.bakamitai.common.ui.component.error.model.ErrorUIModel
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.model.CharacterUIModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * @property title the show's AniList title, English while *English titles* is on; `null` until cached.
 * @property isLoading page 1 is loading and nothing is shown yet.
 * @property isLoadingMore the next page is loading under the list.
 * @property error page 1 failed and nothing is shown.
 * @property hasLoadMoreError the next page failed; the loaded rows stay, and Retry loads it again.
 */
@Immutable
data class CastState(
    val title: UiText? = null,
    val characters: ImmutableList<CharacterUIModel> = persistentListOf(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasNextPage: Boolean = false,
    val error: ErrorUIModel? = null,
    val hasLoadMoreError: Boolean = false,
) {
    /** Loaded, and AniList lists no character. */
    val isEmpty: Boolean get() = !isLoading && error == null && characters.isEmpty()
}
