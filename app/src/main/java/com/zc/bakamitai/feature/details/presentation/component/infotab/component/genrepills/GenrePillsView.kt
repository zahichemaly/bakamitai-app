package com.zc.bakamitai.feature.details.presentation.component.infotab.component.genrepills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonBlock
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonTextLine
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.component.skeleton.textLineHeight
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private const val SKELETON_PILLS = 5
private const val SKELETON_TITLE_FRACTION = 0.3f
private val PillHorizontalPadding = 12.dp
private val PillVerticalPadding = 6.dp
private val SkeletonPillWidth = 72.dp

/** "Genres", then one read-only pill per genre. */
@Composable
fun GenrePillsView(genres: ImmutableList<UiText>, modifier: Modifier = Modifier) {
    GenresLayout(modifier = modifier, title = {
        Text(
            text = UiText.StringResource(StringResource.anilist_genres_title).asString(),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
        )
    }) {
        genres.forEach { genre ->
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text(
                    text = genre.asString(),
                    modifier = Modifier.padding(horizontal = PillHorizontalPadding, vertical = PillVerticalPadding),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** Loading placeholder for [GenrePillsView]: the title and five pills. Use it inside a `SkeletonView`. */
@Composable
fun GenrePillsSkeletonView(modifier: Modifier = Modifier) {
    val pillHeight = textLineHeight(MaterialTheme.typography.labelMedium) + PillVerticalPadding * 2
    GenresLayout(modifier = modifier, title = {
        SkeletonTextLine(
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(SKELETON_TITLE_FRACTION),
        )
    }) {
        repeat(SKELETON_PILLS) {
            SkeletonBlock(
                modifier = Modifier
                    .width(SkeletonPillWidth)
                    .height(pillHeight),
                shape = CircleShape,
            )
        }
    }
}

@Composable
private fun GenresLayout(title: @Composable () -> Unit, modifier: Modifier = Modifier, pills: @Composable () -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.sm)) {
        title()
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.sm),
        ) {
            pills()
        }
    }
}

@AdaptivePreviews
@Composable
private fun GenrePillsViewPreview() {
    BakaMitaiTheme {
        Surface {
            GenrePillsView(
                genres = persistentListOf(
                    UiText.StringValue("Adventure"),
                    UiText.StringValue("Drama"),
                    UiText.StringValue("Fantasy"),
                ),
                modifier = Modifier.padding(BakaMitaiTheme.spacing.md),
            )
        }
    }
}

@AdaptivePreviews
@Composable
private fun GenrePillsSkeletonViewPreview() {
    BakaMitaiTheme {
        Surface {
            SkeletonView(modifier = Modifier.padding(BakaMitaiTheme.spacing.md)) { GenrePillsSkeletonView() }
        }
    }
}
