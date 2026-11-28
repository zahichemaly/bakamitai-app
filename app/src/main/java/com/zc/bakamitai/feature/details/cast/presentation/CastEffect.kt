package com.zc.bakamitai.feature.details.cast.presentation

sealed interface CastEffect {

    data object NavigateBack : CastEffect
}
