package com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonTextLine
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.model.FactStyle
import com.zc.bakamitai.feature.details.presentation.component.infotab.component.mediainfocard.model.FactUIModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private const val SKELETON_ROWS = 5
private const val SKELETON_LABEL_FRACTION = 0.25f
private const val SKELETON_VALUE_FRACTION = 0.4f
private val StarSize = 18.dp
private val PillHorizontalPadding = 10.dp
private val PillVerticalPadding = 2.dp

/** The key facts (score, format, status, episodes, season, studios): a label and its value per row. */
@Composable
fun MediaInfoCardView(facts: ImmutableList<FactUIModel>, modifier: Modifier = Modifier) {
    FactsCard(modifier = modifier) {
        facts.forEach { fact ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = fact.label.asString(),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                FactValue(fact = fact)
            }
        }
    }
}

/** Loading placeholder for [MediaInfoCardView]: five rows. Use it inside a `SkeletonView`. */
@Composable
fun MediaInfoCardSkeletonView(modifier: Modifier = Modifier) {
    val typography = MaterialTheme.typography
    FactsCard(modifier = modifier) {
        repeat(SKELETON_ROWS) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SkeletonTextLine(
                    style = typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(SKELETON_LABEL_FRACTION),
                )
                SkeletonTextLine(
                    style = typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(SKELETON_VALUE_FRACTION),
                )
            }
        }
    }
}

@Composable
private fun FactValue(fact: FactUIModel, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    when (fact.style) {
        FactStyle.TEXT -> Text(
            text = fact.value.asString(),
            modifier = modifier.padding(start = BakaMitaiTheme.spacing.md),
            color = colors.onSurface,
            textAlign = TextAlign.End,
            style = MaterialTheme.typography.bodyMedium,
        )

        FactStyle.SCORE -> Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                modifier = Modifier.size(StarSize),
                tint = colors.tertiary,
            )
            Text(text = fact.value.asString(), color = colors.onSurface, style = MaterialTheme.typography.bodyMedium)
        }

        FactStyle.STATUS, FactStyle.STATUS_AIRING -> StatusPill(
            label = fact.value,
            isAiring = fact.style == FactStyle.STATUS_AIRING,
            modifier = modifier,
        )
    }
}

/** "Airing" in the Airing badge's colors (DESIGN.md); any other status on a neutral pill. */
@Composable
private fun StatusPill(label: UiText, isAiring: Boolean, modifier: Modifier = Modifier) {
    val airing = BakaMitaiTheme.extendedColors.airing
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (isAiring) airing.container else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (isAiring) airing.content else MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            text = label.asString(),
            modifier = Modifier.padding(horizontal = PillHorizontalPadding, vertical = PillVerticalPadding),
            maxLines = 1,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun FactsCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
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
private fun MediaInfoCardViewPreview() {
    BakaMitaiTheme {
        Surface {
            MediaInfoCardView(
                facts = persistentListOf(
                    FactUIModel(
                        UiText.StringResource(StringResource.anilist_fact_score),
                        UiText.StringValue("91%"),
                        FactStyle.SCORE,
                    ),
                    FactUIModel(UiText.StringResource(StringResource.anilist_fact_format), UiText.StringValue("TV")),
                    FactUIModel(
                        UiText.StringResource(StringResource.anilist_fact_status),
                        UiText.StringResource(StringResource.anilist_status_releasing),
                        FactStyle.STATUS_AIRING,
                    ),
                    FactUIModel(UiText.StringResource(StringResource.anilist_fact_episodes), UiText.StringValue("28")),
                    FactUIModel(
                        UiText.StringResource(StringResource.anilist_fact_studios),
                        UiText.StringValue("MADHOUSE"),
                    ),
                ),
                modifier = Modifier.padding(BakaMitaiTheme.spacing.md),
            )
        }
    }
}

@AdaptivePreviews
@Composable
private fun MediaInfoCardSkeletonViewPreview() {
    BakaMitaiTheme {
        Surface {
            SkeletonView(modifier = Modifier.padding(BakaMitaiTheme.spacing.md)) { MediaInfoCardSkeletonView() }
        }
    }
}
