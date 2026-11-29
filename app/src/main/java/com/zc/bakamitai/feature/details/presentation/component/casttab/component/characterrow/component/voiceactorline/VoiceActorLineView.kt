package com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.component.voiceactorline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews

private val PillHorizontalPadding = 6.dp
private val PillVerticalPadding = 1.dp

/** A language pill ("JP", "EN") and a voice actor's name on one line. */
@Composable
fun VoiceActorLineView(language: UiText, name: UiText, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Text(
                text = language.asString(),
                modifier = Modifier.padding(horizontal = PillHorizontalPadding, vertical = PillVerticalPadding),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Text(
            text = name.asString(),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@AdaptivePreviews
@Composable
private fun VoiceActorLineViewPreview() {
    BakaMitaiTheme {
        Surface {
            Column(modifier = Modifier.padding(BakaMitaiTheme.spacing.md)) {
                VoiceActorLineView(
                    language = UiText.StringResource(StringResource.cast_voice_japanese),
                    name = UiText.StringValue("Atsumi Tanezaki"),
                )
                VoiceActorLineView(
                    language = UiText.StringResource(StringResource.cast_voice_english),
                    name = UiText.StringValue("Mallorie Rodak"),
                )
            }
        }
    }
}
