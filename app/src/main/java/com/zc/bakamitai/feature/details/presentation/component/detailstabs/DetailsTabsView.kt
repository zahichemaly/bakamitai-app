package com.zc.bakamitai.feature.details.presentation.component.detailstabs

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.feature.details.presentation.model.DetailsTab

/**
 * Info, Cast & Staff and Episodes, under the hero (docs/9-anilist.md §2.1). Static text: it is real while the page
 * loads too. Material announces the selected tab.
 */
@Composable
fun DetailsTabsView(selected: DetailsTab, onTabSelected: (DetailsTab) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val description = UiText.StringResource(StringResource.cd_details_tabs).asString()
    PrimaryTabRow(
        selectedTabIndex = selected.ordinal,
        modifier = modifier.semantics { contentDescription = description },
        containerColor = colors.surface,
        contentColor = colors.primary,
    ) {
        DetailsTab.entries.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { onTabSelected(tab) },
                text = { Text(text = tab.toLabel().asString(), style = MaterialTheme.typography.labelLarge) },
                selectedContentColor = colors.primary,
                unselectedContentColor = colors.onSurfaceVariant,
            )
        }
    }
}

private fun DetailsTab.toLabel(): UiText = UiText.StringResource(
    when (this) {
        DetailsTab.INFO -> StringResource.details_tab_info
        DetailsTab.CAST -> StringResource.details_tab_cast
        DetailsTab.EPISODES -> StringResource.details_tab_episodes
    },
)

@AdaptivePreviews
@Composable
private fun DetailsTabsViewPreview() {
    BakaMitaiTheme {
        Surface {
            DetailsTabsView(selected = DetailsTab.CAST, onTabSelected = {})
        }
    }
}
