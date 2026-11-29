package com.zc.bakamitai.feature.details.presentation.component.infotab.component.titlescard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonTextLine
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.titlescard.model.TitleLineUIModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private const val SKELETON_LINES = 3
private const val SKELETON_LABEL_FRACTION = 0.2f
private const val SKELETON_TITLE_FRACTION = 0.75f

/** The show's titles on AniList (romaji, English, native), each label over its title; a missing one is left out. */
@Composable
fun TitlesCardView(titles: ImmutableList<TitleLineUIModel>, modifier: Modifier = Modifier) {
    TitlesCard(modifier = modifier) {
        titles.forEach { line ->
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text(
                    text = line.label.asString(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = line.title.asString(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

/** Loading placeholder for [TitlesCardView]: three label-and-title pairs. Use it inside a `SkeletonView`. */
@Composable
fun TitlesCardSkeletonView(modifier: Modifier = Modifier) {
    val typography = MaterialTheme.typography
    TitlesCard(modifier = modifier) {
        repeat(SKELETON_LINES) {
            Column {
                SkeletonTextLine(
                    style = typography.labelSmall,
                    modifier = Modifier.fillMaxWidth(SKELETON_LABEL_FRACTION),
                )
                SkeletonTextLine(
                    style = typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth(SKELETON_TITLE_FRACTION),
                )
            }
        }
    }
}

@Composable
private fun TitlesCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(BakaMitaiTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.sm),
        ) {
            content()
        }
    }
}

@AdaptivePreviews
@Composable
private fun TitlesCardViewPreview() {
    BakaMitaiTheme {
        Surface {
            TitlesCardView(
                titles = persistentListOf(
                    TitleLineUIModel(
                        UiText.StringResource(StringResource.anilist_title_romaji),
                        UiText.StringValue("Sousou no Frieren"),
                    ),
                    TitleLineUIModel(
                        UiText.StringResource(StringResource.anilist_title_english),
                        UiText.StringValue("Frieren: Beyond Journey’s End"),
                    ),
                    TitleLineUIModel(
                        UiText.StringResource(StringResource.anilist_title_native),
                        UiText.StringValue("葬送のフリーレン"),
                    ),
                ),
                modifier = Modifier.padding(BakaMitaiTheme.spacing.md),
            )
        }
    }
}

@AdaptivePreviews
@Composable
private fun TitlesCardSkeletonViewPreview() {
    BakaMitaiTheme {
        Surface {
            SkeletonView(modifier = Modifier.padding(BakaMitaiTheme.spacing.md)) { TitlesCardSkeletonView() }
        }
    }
}
