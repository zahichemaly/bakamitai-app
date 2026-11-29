package com.zc.bakamitai.feature.details.presentation.component.casttab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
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
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.castsectionheader.CastSectionHeaderView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.CharacterRowSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.CharacterRowView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.model.CharacterUIModel
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow.StaffRowSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow.StaffRowView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow.model.StaffUIModel
import com.zc.bakamitai.feature.details.presentation.model.AniListUIState
import com.zc.bakamitai.feature.details.presentation.model.CastPreviewUIModel
import com.zc.bakamitai.feature.details.presentation.model.MediaInfoUIModel
import kotlinx.collections.immutable.persistentListOf

private const val SKELETON_CHARACTER_COUNT = 4
private const val SKELETON_STAFF_COUNT = 3

/**
 * The Cast & Staff tab (docs/9-anilist.md §2.3): the first 8 characters ("See all" when AniList has more) and 6
 * staff. While nothing is cached: row skeletons under the real headers; no entry or no cast: the empty view; a
 * failure: the error view.
 */
@Composable
fun CastTabView(state: AniListUIState, onSeeAllClick: () -> Unit, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val cast = (state as? AniListUIState.Content)?.cast
    when {
        state is AniListUIState.Loading -> SkeletonView(modifier = modifier) { CastTabSkeletonView() }

        state is AniListUIState.Error -> ErrorView(
            model = state.error,
            onRetry = onRetry,
            modifier = modifier.fillMaxWidth(),
        )

        cast == null || (cast.characters.isEmpty() && cast.staff.isEmpty()) -> EmptyStateView(
            icon = Icons.Outlined.Groups,
            title = UiText.StringResource(StringResource.cast_empty_title),
            message = UiText.StringResource(StringResource.cast_empty_message),
            modifier = modifier,
        )

        else -> CastContent(cast = cast, onSeeAllClick = onSeeAllClick, modifier = modifier)
    }
}

/** Loading placeholder for [CastTabView]: both real headers over row skeletons. Use it inside a `SkeletonView`. */
@Composable
fun CastTabSkeletonView(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.sm)) {
        CastSectionHeaderView(
            title = UiText.StringResource(StringResource.cast_section_characters),
            onSeeAllClick = null,
        )
        repeat(SKELETON_CHARACTER_COUNT) { CharacterRowSkeletonView() }
        CastSectionHeaderView(title = UiText.StringResource(StringResource.cast_section_staff), onSeeAllClick = null)
        repeat(SKELETON_STAFF_COUNT) { StaffRowSkeletonView() }
    }
}

@Composable
private fun CastContent(cast: CastPreviewUIModel, onSeeAllClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.sm)) {
        if (cast.characters.isNotEmpty()) {
            CastSectionHeaderView(
                title = UiText.StringResource(StringResource.cast_section_characters),
                onSeeAllClick = onSeeAllClick.takeIf { cast.hasMoreCharacters },
            )
            cast.characters.forEach { CharacterRowView(model = it) }
        }
        if (cast.staff.isNotEmpty()) {
            CastSectionHeaderView(
                title = UiText.StringResource(StringResource.cast_section_staff),
                onSeeAllClick = null,
            )
            cast.staff.forEach { StaffRowView(model = it) }
        }
    }
}

@AdaptivePreviews
@Composable
private fun CastTabViewPreview(@PreviewParameter(CastTabPreviewProvider::class) state: AniListUIState) {
    BakaMitaiTheme {
        Surface {
            CastTabView(
                state = state,
                onSeeAllClick = {},
                onRetry = {},
                modifier = Modifier.padding(BakaMitaiTheme.spacing.md),
            )
        }
    }
}

/** Content with See all; loading; no cast; error. */
private class CastTabPreviewProvider : PreviewParameterProvider<AniListUIState> {

    private fun cast(characters: List<CharacterUIModel>, staff: List<StaffUIModel>) = AniListUIState.Content(
        info = MediaInfoUIModel(
            titles = persistentListOf(),
            facts = persistentListOf(),
            nextEpisode = null,
            synopsis = null,
            genres = persistentListOf(),
            siteUrl = null,
        ),
        cast = CastPreviewUIModel(
            characters = persistentListOf(*characters.toTypedArray()),
            staff = persistentListOf(*staff.toTypedArray()),
            hasMoreCharacters = true,
        ),
    )

    override val values = sequenceOf(
        cast(
            characters = listOf(
                CharacterUIModel(
                    id = 1,
                    name = UiText.StringValue("Frieren"),
                    role = UiText.StringResource(StringResource.cast_role_main),
                    isMain = true,
                    imageUrl = null,
                    japaneseVoice = UiText.StringValue("Atsumi Tanezaki"),
                    englishVoice = UiText.StringValue("Mallorie Rodak"),
                    description = UiText.StringValue("Frieren, main character"),
                ),
            ),
            staff = listOf(
                StaffUIModel(
                    key = "1#0",
                    name = UiText.StringValue("Keiichirou Saitou"),
                    role = UiText.StringValue("Director"),
                    imageUrl = null,
                    description = UiText.StringValue("Keiichirou Saitou, Director"),
                ),
            ),
        ),
        AniListUIState.Loading,
        cast(characters = emptyList(), staff = emptyList()),
        AniListUIState.Error(
            ErrorUIModel(UiText.StringResource(StringResource.details_info_error_network), isRetryable = true),
        ),
    )
}
