package com.zc.bakamitai.feature.details.presentation.model

import androidx.compose.runtime.Immutable
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.model.FactUIModel
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.nextepisoderow.model.NextEpisodeUIModel
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.titlescard.model.TitleLineUIModel
import kotlinx.collections.immutable.ImmutableList

/**
 * The Info tab: every field of the details AniList returned, display-ready.
 *
 * @property synopsis AniList's synopsis as plain text, else SubsPlease's; `null` when neither has one.
 * @property siteUrl the show's AniList page, for "Open on AniList".
 */
@Immutable
data class MediaInfoUIModel(
    val titles: ImmutableList<TitleLineUIModel>,
    val facts: ImmutableList<FactUIModel>,
    val nextEpisode: NextEpisodeUIModel?,
    val synopsis: UiText?,
    val genres: ImmutableList<UiText>,
    val siteUrl: String?,
)
