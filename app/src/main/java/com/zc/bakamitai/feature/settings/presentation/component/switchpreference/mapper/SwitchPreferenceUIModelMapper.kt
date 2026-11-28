package com.zc.bakamitai.feature.settings.presentation.component.switchpreference.mapper

import com.zc.bakamitai.common.domain.model.AppSettings
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.settings.presentation.component.switchpreference.model.SwitchPreferenceUIState

/** The *English titles* switch from the saved setting. */
fun AppSettings.toEnglishTitlesUIState(): SwitchPreferenceUIState = SwitchPreferenceUIState(
    isChecked = englishTitles,
    title = UiText.StringResource(StringResource.settings_english_titles_title),
    supportingText = UiText.StringResource(StringResource.settings_english_titles_description),
)
