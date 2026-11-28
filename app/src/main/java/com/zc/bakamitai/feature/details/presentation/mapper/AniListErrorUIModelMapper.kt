package com.zc.bakamitai.feature.details.presentation.mapper

import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.common.ui.component.error.model.ErrorUIModel
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText

/** An AniList failure for the Info and Cast tabs: the shared error texts name SubsPlease, these name AniList. */
fun Throwable.toAniListErrorUIModel(): ErrorUIModel = ErrorUIModel(
    message = UiText.StringResource(
        when (this) {
            DomainError.Network, DomainError.Timeout -> StringResource.anilist_error_network
            DomainError.RateLimited -> StringResource.anilist_error_rate_limited
            else -> StringResource.anilist_error_generic
        },
    ),
    isRetryable = true,
)
