package com.zc.bakamitai.feature.details.presentation.component.casttab.component.personavatar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonBlock
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews

/** The avatar's size in the character and staff rows. */
val AvatarSize: Dp = 56.dp

private val PlaceholderIconSize = 28.dp

/**
 * A person's or character's picture in a circle, decorative (the row reads the name). The person icon on a tonal
 * fill shows while the picture loads, and stays when there is none or it fails to load.
 */
@Composable
fun PersonAvatarView(imageUrl: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(AvatarSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Person,
            contentDescription = null,
            modifier = Modifier.size(PlaceholderIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                modifier = Modifier.size(AvatarSize),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/** Loading placeholder for [PersonAvatarView]. Use it inside a `SkeletonView`. */
@Composable
fun PersonAvatarSkeletonView(modifier: Modifier = Modifier) {
    SkeletonBlock(modifier = modifier.size(AvatarSize), shape = CircleShape)
}

@AdaptivePreviews
@Composable
private fun PersonAvatarViewPreview() {
    BakaMitaiTheme {
        Surface {
            Box(modifier = Modifier.padding(BakaMitaiTheme.spacing.md)) { PersonAvatarView(imageUrl = null) }
        }
    }
}

@AdaptivePreviews
@Composable
private fun PersonAvatarSkeletonViewPreview() {
    BakaMitaiTheme {
        Surface {
            SkeletonView(modifier = Modifier.padding(BakaMitaiTheme.spacing.md)) { PersonAvatarSkeletonView() }
        }
    }
}
