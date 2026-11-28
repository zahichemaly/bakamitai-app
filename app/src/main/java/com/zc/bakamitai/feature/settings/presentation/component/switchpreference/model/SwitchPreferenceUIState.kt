package com.zc.bakamitai.feature.settings.presentation.component.switchpreference.model

import androidx.compose.runtime.Immutable
import com.zc.bakamitai.common.ui.text.UiText

/** A plain on/off preference row: [isChecked] is the saved value. */
@Immutable
data class SwitchPreferenceUIState(val isChecked: Boolean, val title: UiText, val supportingText: UiText)
