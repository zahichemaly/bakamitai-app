package com.zc.bakamitai.feature.settings.presentation.component.switchpreference

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonBlock
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonTextLine
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.feature.settings.presentation.component.settingsicon.SettingsIconView
import com.zc.bakamitai.feature.settings.presentation.component.switchpreference.model.SwitchPreferenceUIState

private val SwitchWidth = 52.dp
private val SwitchHeight = 32.dp
private const val SKELETON_DESCRIPTION_FRACTION = 0.8f

/**
 * A plain on/off preference, laid out as the new-episode alerts row: [icon] in its circle, the title and supporting
 * text, then the switch. The whole row toggles it (a switch for TalkBack).
 */
@Composable
fun SwitchPreferenceView(
    state: SwitchPreferenceUIState,
    icon: ImageVector,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BakaMitaiTheme.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .toggleable(value = state.isChecked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconView(icon = icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.title.asString(),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = state.supportingText.asString(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(checked = state.isChecked, onCheckedChange = null)
    }
}

/** The row's padding, the icon, the real [title], one line of supporting text and the switch's track. */
@Composable
fun SwitchPreferenceSkeletonView(icon: ImageVector, title: UiText, modifier: Modifier = Modifier) {
    val spacing = BakaMitaiTheme.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIconView(icon = icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.asString(),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
            )
            SkeletonTextLine(
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(SKELETON_DESCRIPTION_FRACTION),
            )
        }
        SkeletonBlock(modifier = Modifier.size(width = SwitchWidth, height = SwitchHeight), shape = CircleShape)
    }
}

/** On and off. */
private class SwitchPreferencePreviewProvider : PreviewParameterProvider<SwitchPreferenceUIState> {
    private val title = UiText.StringResource(StringResource.settings_english_titles_title)
    private val description = UiText.StringResource(StringResource.settings_english_titles_description)

    override val values = sequenceOf(
        SwitchPreferenceUIState(isChecked = true, title = title, supportingText = description),
        SwitchPreferenceUIState(isChecked = false, title = title, supportingText = description),
    )
}

@AdaptivePreviews
@Composable
private fun SwitchPreferenceViewPreview(
    @PreviewParameter(SwitchPreferencePreviewProvider::class) state: SwitchPreferenceUIState,
) {
    BakaMitaiTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            SwitchPreferenceView(
                state = state,
                icon = Icons.Outlined.Translate,
                onCheckedChange = {},
                modifier = Modifier.padding(BakaMitaiTheme.spacing.xs),
            )
        }
    }
}

@AdaptivePreviews
@Composable
private fun SwitchPreferenceSkeletonViewPreview() {
    BakaMitaiTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            SkeletonView(modifier = Modifier.padding(BakaMitaiTheme.spacing.xs)) {
                SwitchPreferenceSkeletonView(
                    icon = Icons.Outlined.Translate,
                    title = UiText.StringResource(StringResource.settings_english_titles_title),
                )
            }
        }
    }
}
