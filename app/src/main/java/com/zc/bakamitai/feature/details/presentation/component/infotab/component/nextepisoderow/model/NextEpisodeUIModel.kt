package com.zc.bakamitai.feature.details.presentation.component.infotab.component.nextepisoderow.model

import androidx.compose.runtime.Immutable
import com.zc.bakamitai.common.ui.text.UiText

/** The next episode: "Episode 9", on "Friday · 9:30 PM" in the device's zone ([time] is a `UiText.TimeValue`). */
@Immutable
data class NextEpisodeUIModel(val episode: UiText, val day: UiText, val time: UiText)
