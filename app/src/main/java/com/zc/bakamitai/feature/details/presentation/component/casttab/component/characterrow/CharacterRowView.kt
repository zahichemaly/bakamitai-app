package com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow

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
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonTextLine
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.component.voiceactorline.VoiceActorLineView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.model.CharacterUIModel
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.personavatar.PersonAvatarSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.personavatar.PersonAvatarView

private const val NAME_LINES = 2
private const val SKELETON_NAME_FRACTION = 0.6f
private const val SKELETON_ROLE_FRACTION = 0.3f
private const val SKELETON_VOICE_FRACTION = 0.8f
private const val VOICES_WEIGHT = 0.9f

/**
 * A character: avatar, name over role (MAIN in `primary`), and on the trailing side the Japanese and English voice
 * actors that AniList lists. TalkBack reads the row as one item ([CharacterUIModel.description]).
 */
@Composable
fun CharacterRowView(model: CharacterUIModel, modifier: Modifier = Modifier) {
    val description = model.description.asString()
    RowCard(modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        PersonAvatarView(imageUrl = model.imageUrl)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = model.name.asString(),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = NAME_LINES,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            model.role?.let { role ->
                Text(
                    text = role.asString(),
                    color = with(MaterialTheme.colorScheme) { if (model.isMain) primary else onSurfaceVariant },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Column(
            modifier = Modifier.weight(VOICES_WEIGHT),
            verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.xs),
        ) {
            model.japaneseVoice?.let { name ->
                VoiceActorLineView(language = UiText.StringResource(StringResource.cast_voice_japanese), name = name)
            }
            model.englishVoice?.let { name ->
                VoiceActorLineView(language = UiText.StringResource(StringResource.cast_voice_english), name = name)
            }
        }
    }
}

/** Loading placeholder for [CharacterRowView]. Use it inside a `SkeletonView`. */
@Composable
fun CharacterRowSkeletonView(modifier: Modifier = Modifier) {
    val typography = MaterialTheme.typography
    RowCard(modifier = modifier) {
        PersonAvatarSkeletonView()
        Column(modifier = Modifier.weight(1f)) {
            SkeletonTextLine(style = typography.titleMedium, modifier = Modifier.fillMaxWidth(SKELETON_NAME_FRACTION))
            SkeletonTextLine(style = typography.labelSmall, modifier = Modifier.fillMaxWidth(SKELETON_ROLE_FRACTION))
        }
        Column(
            modifier = Modifier.weight(VOICES_WEIGHT),
            verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.xs),
        ) {
            repeat(2) {
                SkeletonTextLine(
                    style = typography.bodySmall,
                    modifier = Modifier.fillMaxWidth(SKELETON_VOICE_FRACTION),
                )
            }
        }
    }
}

@Composable
private fun RowCard(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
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
private fun CharacterRowViewPreview(@PreviewParameter(CharacterPreviewProvider::class) model: CharacterUIModel) {
    BakaMitaiTheme {
        Surface {
            CharacterRowView(model = model, modifier = Modifier.padding(BakaMitaiTheme.spacing.md))
        }
    }
}

@AdaptivePreviews
@Composable
private fun CharacterRowSkeletonViewPreview() {
    BakaMitaiTheme {
        Surface {
            SkeletonView(modifier = Modifier.padding(BakaMitaiTheme.spacing.md)) { CharacterRowSkeletonView() }
        }
    }
}

/** Both actors; only the Japanese one; none and no role. */
private class CharacterPreviewProvider : PreviewParameterProvider<CharacterUIModel> {
    private val frieren = CharacterUIModel(
        id = 1,
        name = UiText.StringValue("Frieren"),
        role = UiText.StringResource(StringResource.cast_role_main),
        isMain = true,
        imageUrl = null,
        japaneseVoice = UiText.StringValue("Atsumi Tanezaki"),
        englishVoice = UiText.StringValue("Mallorie Rodak"),
        description = UiText.StringValue("Frieren, main character"),
    )

    override val values = sequenceOf(
        frieren,
        frieren.copy(
            name = UiText.StringValue("Himmel"),
            role = UiText.StringResource(StringResource.cast_role_supporting),
            isMain = false,
            englishVoice = null,
        ),
        frieren.copy(
            name = UiText.StringValue("Unnamed villager"),
            role = null,
            isMain = false,
            japaneseVoice = null,
            englishVoice = null,
        ),
    )
}
