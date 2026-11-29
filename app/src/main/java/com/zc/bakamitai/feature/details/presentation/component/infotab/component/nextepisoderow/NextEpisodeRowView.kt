package com.zc.bakamitai.feature.details.presentation.component.infotab.component.nextepisoderow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.nextepisoderow.model.NextEpisodeUIModel
import kotlinx.datetime.LocalTime

private val IconSize = 20.dp

/** "Next episode: Episode 9, Friday · 9:30 PM", in the device's time zone and the user's clock format. */
@Composable
fun NextEpisodeRowView(model: NextEpisodeUIModel, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .padding(BakaMitaiTheme.spacing.md)
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                modifier = Modifier.size(IconSize),
                tint = BakaMitaiTheme.extendedColors.airing.content,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = UiText.StringResource(StringResource.anilist_next_episode_title).asString(),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = model.episode.asString(),
                    color = colors.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = UiText.StringResource(StringResource.anilist_next_episode_when, listOf(model.day, model.time))
                    .asString(),
                color = colors.secondary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@AdaptivePreviews
@Composable
private fun NextEpisodeRowViewPreview() {
    BakaMitaiTheme {
        Surface {
            NextEpisodeRowView(
                model = NextEpisodeUIModel(
                    episode = UiText.StringResource(StringResource.anilist_next_episode, listOf(PREVIEW_EPISODE)),
                    day = UiText.StringResource(StringResource.day_friday),
                    time = UiText.TimeValue(LocalTime(PREVIEW_HOUR, PREVIEW_MINUTE)),
                ),
                modifier = Modifier.padding(BakaMitaiTheme.spacing.md),
            )
        }
    }
}

private const val PREVIEW_EPISODE = 9
private const val PREVIEW_HOUR = 21
private const val PREVIEW_MINUTE = 30
