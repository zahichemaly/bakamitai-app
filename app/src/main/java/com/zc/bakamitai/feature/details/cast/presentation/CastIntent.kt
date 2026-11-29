package com.zc.bakamitai.feature.details.cast.presentation

sealed interface CastIntent {

    /** The first page, from `init`. */
    data object Load : CastIntent

    /** The full-screen error's retry. */
    data object Retry : CastIntent

    /** The list's end is near: the next page. */
    data object LoadMore : CastIntent

    /** "Couldn't load more"'s retry. */
    data object RetryLoadMore : CastIntent

    data object BackClicked : CastIntent
}
