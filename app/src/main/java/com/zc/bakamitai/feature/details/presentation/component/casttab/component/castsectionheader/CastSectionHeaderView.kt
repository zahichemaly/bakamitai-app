package com.zc.bakamitai.feature.details.presentation.component.casttab.component.castsectionheader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews

/** A Cast & Staff section's title ("Characters", "Staff"), with "See all" at the end when [onSeeAllClick] is set. */
@Composable
fun CastSectionHeaderView(title: UiText, onSeeAllClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title.asString(),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
        )
        onSeeAllClick?.let { onClick ->
            TextButton(
                onClick = onClick,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
            ) {
                Text(text = UiText.StringResource(StringResource.cast_see_all).asString())
            }
        }
    }
}

@AdaptivePreviews
@Composable
private fun CastSectionHeaderViewPreview() {
    BakaMitaiTheme {
        Surface {
            Column(modifier = Modifier.padding(BakaMitaiTheme.spacing.md)) {
                CastSectionHeaderView(
                    title = UiText.StringResource(StringResource.cast_section_characters),
                    onSeeAllClick = {},
                )
                CastSectionHeaderView(
                    title = UiText.StringResource(StringResource.cast_section_staff),
                    onSeeAllClick = null,
                )
            }
        }
    }
}
