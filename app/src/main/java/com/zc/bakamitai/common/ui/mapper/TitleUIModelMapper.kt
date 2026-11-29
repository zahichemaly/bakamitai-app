package com.zc.bakamitai.common.ui.mapper

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.ui.text.UiText

/**
 * The title to display for the show [slug], in place of this one: its English title when [overrides] has one
 * (docs/9-anilist.md §4.7), else this title unchanged. The ViewModels keep SubsPlease's titles in their own state
 * and apply the overrides last, so switching the setting off restores them.
 */
fun UiText.overriddenFor(slug: String, overrides: TitleOverrides): UiText =
    overrides.titles[ShowSlug(slug)]?.let { UiText.StringValue(it) } ?: this
