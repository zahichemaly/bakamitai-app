package com.zc.bakamitai.feature.details.presentation.component.infotab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.zc.bakamitai.common.ui.component.emptystate.EmptyStateView
import com.zc.bakamitai.common.ui.component.error.ErrorView
import com.zc.bakamitai.common.ui.component.error.model.ErrorUIModel
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.anilistattribution.AniListAttributionView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.genrepills.GenrePillsSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.genrepills.GenrePillsView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.MediaInfoCardSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.MediaInfoCardView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.model.FactStyle
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.model.FactUIModel
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.nextepisoderow.NextEpisodeRowView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.synopsiscard.SynopsisCardSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.synopsiscard.SynopsisCardView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.titlescard.TitlesCardSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.titlescard.TitlesCardView
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.titlescard.model.TitleLineUIModel
import com.zc.bakamitai.feature.details.presentation.model.AniListUIState
import com.zc.bakamitai.feature.details.presentation.model.CastPreviewUIModel
import com.zc.bakamitai.feature.details.presentation.model.MediaInfoUIModel
import kotlinx.collections.immutable.persistentListOf

/**
 * The Info tab (docs/9-anilist.md §2.2): AniList's titles, key facts, next episode, synopsis (else SubsPlease's)
 * and genres, then the credit. While nothing is cached: a skeleton; with no AniList entry or a failure,
 * [subsPleaseSynopsis] and then why.
 */
@Composable
fun InfoTabView(
    state: AniListUIState,
    subsPleaseSynopsis: UiText?,
    isSynopsisExpanded: Boolean,
    onSynopsisToggle: () -> Unit,
    onOpenAniListClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.md)) {
        when (state) {
            is AniListUIState.Content -> InfoContent(
                info = state.info,
                isSynopsisExpanded = isSynopsisExpanded,
                onSynopsisToggle = onSynopsisToggle,
                onOpenAniListClick = onOpenAniListClick,
            )

            AniListUIState.Loading -> {
                SkeletonView { InfoTabSkeletonView() }
                AniListAttributionView(onOpenClick = null)
            }

            AniListUIState.NoMatch -> {
                SynopsisCardView(
                    synopsis = subsPleaseSynopsis,
                    isExpanded = isSynopsisExpanded,
                    onToggle = onSynopsisToggle,
                )
                EmptyStateView(
                    icon = Icons.Outlined.SearchOff,
                    title = UiText.StringResource(StringResource.details_info_none_title),
                    message = UiText.StringResource(StringResource.details_info_none_message),
                )
            }

            is AniListUIState.Error -> {
                SynopsisCardView(
                    synopsis = subsPleaseSynopsis,
                    isExpanded = isSynopsisExpanded,
                    onToggle = onSynopsisToggle,
                )
                ErrorView(model = state.error, onRetry = onRetry, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Loading placeholder for [InfoTabView]: the titles, facts, synopsis and genres. Use it inside a `SkeletonView`. */
@Composable
fun InfoTabSkeletonView(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.md)) {
        TitlesCardSkeletonView()
        MediaInfoCardSkeletonView()
        SynopsisCardSkeletonView()
        GenrePillsSkeletonView()
    }
}

@Composable
private fun InfoContent(
    info: MediaInfoUIModel,
    isSynopsisExpanded: Boolean,
    onSynopsisToggle: () -> Unit,
    onOpenAniListClick: () -> Unit,
) {
    if (info.titles.isNotEmpty()) TitlesCardView(titles = info.titles)
    MediaInfoCardView(facts = info.facts)
    info.nextEpisode?.let { NextEpisodeRowView(model = it) }
    SynopsisCardView(synopsis = info.synopsis, isExpanded = isSynopsisExpanded, onToggle = onSynopsisToggle)
    if (info.genres.isNotEmpty()) GenrePillsView(genres = info.genres)
    AniListAttributionView(onOpenClick = onOpenAniListClick.takeIf { info.siteUrl != null })
}

@AdaptivePreviews
@Composable
private fun InfoTabViewPreview(@PreviewParameter(InfoTabPreviewProvider::class) state: AniListUIState) {
    BakaMitaiTheme {
        Surface {
            InfoTabView(
                state = state,
                subsPleaseSynopsis = UiText.StringValue("The demon king has been defeated."),
                isSynopsisExpanded = false,
                onSynopsisToggle = {},
                onOpenAniListClick = {},
                onRetry = {},
                modifier = Modifier.padding(BakaMitaiTheme.spacing.md),
            )
        }
    }
}

/** Content; loading; no match; error. */
private class InfoTabPreviewProvider : PreviewParameterProvider<AniListUIState> {
    override val values = sequenceOf(
        AniListUIState.Content(
            info = MediaInfoUIModel(
                titles = persistentListOf(
                    TitleLineUIModel(
                        UiText.StringResource(StringResource.anilist_title_romaji),
                        UiText.StringValue("Sousou no Frieren"),
                    ),
                ),
                facts = persistentListOf(
                    FactUIModel(
                        UiText.StringResource(StringResource.anilist_fact_score),
                        UiText.StringValue("91%"),
                        FactStyle.SCORE,
                    ),
                    FactUIModel(UiText.StringResource(StringResource.anilist_fact_format), UiText.StringValue("TV")),
                ),
                nextEpisode = null,
                synopsis = UiText.StringValue("The demon king has been defeated."),
                genres = persistentListOf(UiText.StringValue("Adventure"), UiText.StringValue("Drama")),
                siteUrl = "https://anilist.co/anime/154587",
            ),
            cast = CastPreviewUIModel(persistentListOf(), persistentListOf(), hasMoreCharacters = false),
        ),
        AniListUIState.Loading,
        AniListUIState.NoMatch,
        AniListUIState.Error(
            ErrorUIModel(UiText.StringResource(StringResource.details_info_error_network), isRetryable = true),
        ),
    )
}
