package com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.model

import androidx.compose.runtime.Immutable
import com.zc.bakamitai.common.ui.text.UiText

/** One row of the key facts card: "Format" and "TV". */
@Immutable
data class FactUIModel(val label: UiText, val value: UiText, val style: FactStyle = FactStyle.TEXT)
