package com.zc.bakamitai.feature.details.presentation.component.infotab.component.anilistattribution

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews

/** "Data from AniList", and "Open on AniList" when the show's page is known (AniList's credit, Q15). */
@Composable
fun AniListAttributionView(onOpenClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = UiText.StringResource(StringResource.anilist_attribution).asString(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        onOpenClick?.let { onClick ->
            TextButton(
                onClick = onClick,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
            ) {
                Text(text = UiText.StringResource(StringResource.anilist_open).asString())
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = BakaMitaiTheme.spacing.xs)
                        .size(ButtonDefaults.IconSize),
                )
            }
        }
    }
}

@AdaptivePreviews
@Composable
private fun AniListAttributionViewPreview() {
    BakaMitaiTheme {
        Surface {
            AniListAttributionView(onOpenClick = {}, modifier = Modifier.padding(BakaMitaiTheme.spacing.md))
        }
    }
}
