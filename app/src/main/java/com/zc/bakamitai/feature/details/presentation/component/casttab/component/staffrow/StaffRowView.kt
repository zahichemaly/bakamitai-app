package com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonTextLine
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.personavatar.PersonAvatarSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.personavatar.PersonAvatarView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.staffrow.model.StaffUIModel

private const val ROLE_LINES = 2
private const val SKELETON_NAME_FRACTION = 0.5f
private const val SKELETON_ROLE_FRACTION = 0.35f

/** A staff member: avatar, name, and the role as AniList writes it. TalkBack reads the row as one item. */
@Composable
fun StaffRowView(model: StaffUIModel, modifier: Modifier = Modifier) {
    val description = model.description.asString()
    StaffCard(modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        PersonAvatarView(imageUrl = model.imageUrl)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = model.name.asString(),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            model.role?.let { role ->
                Text(
                    text = role.asString(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = ROLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Loading placeholder for [StaffRowView]. Use it inside a `SkeletonView`. */
@Composable
fun StaffRowSkeletonView(modifier: Modifier = Modifier) {
    val typography = MaterialTheme.typography
    StaffCard(modifier = modifier) {
        PersonAvatarSkeletonView()
        Column(modifier = Modifier.weight(1f)) {
            SkeletonTextLine(style = typography.titleMedium, modifier = Modifier.fillMaxWidth(SKELETON_NAME_FRACTION))
            SkeletonTextLine(style = typography.bodySmall, modifier = Modifier.fillMaxWidth(SKELETON_ROLE_FRACTION))
        }
    }
}

@Composable
private fun StaffCard(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(BakaMitaiTheme.spacing.md),
            horizontalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@AdaptivePreviews
@Composable
private fun StaffRowViewPreview() {
    BakaMitaiTheme {
        Surface {
            StaffRowView(
                model = StaffUIModel(
                    key = "1#0",
                    name = UiText.StringValue("Keiichirou Saitou"),
                    role = UiText.StringValue("Director"),
                    imageUrl = null,
                    description = UiText.StringValue("Keiichirou Saitou, Director"),
                ),
                modifier = Modifier.padding(BakaMitaiTheme.spacing.md),
            )
        }
    }
}

@AdaptivePreviews
@Composable
private fun StaffRowSkeletonViewPreview() {
    BakaMitaiTheme {
        Surface {
            SkeletonView(modifier = Modifier.padding(BakaMitaiTheme.spacing.md)) { StaffRowSkeletonView() }
        }
    }
}
