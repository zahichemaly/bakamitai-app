package com.zc.bakamitai.feature.details.presentation.mapper

import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.common.ui.component.error.model.ErrorUIModel
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText

/**
 * A failure to load a show's extra details (Info and Cast tabs, Cast screen, refresh snackbar). The texts name no
 * service: the shared ones name SubsPlease, and the data source is an implementation detail for the user.
 */
fun Throwable.toAniListErrorUIModel(): ErrorUIModel = ErrorUIModel(
    message = UiText.StringResource(
        when (this) {
            DomainError.Network, DomainError.Timeout -> StringResource.details_info_error_network
            DomainError.RateLimited -> StringResource.details_info_error_busy
            else -> StringResource.error_generic
        },
    ),
    isRetryable = true,
)
