package com.zc.bakamitai.feature.details.presentation.model

import androidx.compose.runtime.Immutable
import com.zc.bakamitai.common.ui.component.error.model.ErrorUIModel

/** What the Info and Cast & Staff tabs show (docs/9-anilist.md §2.2, §2.3). */
@Immutable
sealed interface AniListUIState {

    /** Nothing cached yet: the tabs' skeletons. */
    @Immutable
    data object Loading : AniListUIState

    /** AniList has no entry for the show. */
    @Immutable
    data object NoMatch : AniListUIState

    /** Nothing cached and the fetch failed. */
    @Immutable
    data class Error(val error: ErrorUIModel) : AniListUIState

    @Immutable
    data class Content(val info: MediaInfoUIModel, val cast: CastPreviewUIModel) : AniListUIState
}
