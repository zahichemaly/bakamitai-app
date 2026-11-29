package com.zc.bakamitai.feature.details.cast.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zc.bakamitai.common.ui.component.emptystate.EmptyStateView
import com.zc.bakamitai.common.ui.component.error.ErrorView
import com.zc.bakamitai.common.ui.component.error.model.ErrorUIModel
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.CharacterRowSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.CharacterRowView
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.model.CharacterUIModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

private const val LOAD_MORE_THRESHOLD = 5
private const val SKELETON_ROWS = 8
private const val LOADING_MORE_ROWS = 3
private const val CONTENT_TYPE_CHARACTER = "character"
private const val CONTENT_TYPE_FOOTER = "footer"
private const val PREVIEW_CHARACTERS = 4

/** From this width a second column appears: two rows side by side on tablets. */
private val CastGridMinWidth: Dp = 360.dp

private val fullLineSpan: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

/**
 * The Cast screen: every character of a show with their Japanese and English voice actors, loaded 25 at a time as
 * the list nears its end (docs/9-anilist.md §2.5). Skeleton rows stand in for a page that loads.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CastScreen(state: CastState, onIntent: (CastIntent) -> Unit, modifier: Modifier = Modifier) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { CastTitle(title = state.title) },
                navigationIcon = {
                    IconButton(onClick = { onIntent(CastIntent.BackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = UiText.StringResource(StringResource.cd_navigate_back).asString(),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
        when {
            state.error != null -> ErrorView(
                model = state.error,
                onRetry = { onIntent(CastIntent.Retry) },
                modifier = contentModifier,
            )

            state.isEmpty -> EmptyStateView(
                icon = Icons.Outlined.Groups,
                title = UiText.StringResource(StringResource.cast_empty_title),
                message = UiText.StringResource(StringResource.cast_empty_message),
                modifier = contentModifier.padding(BakaMitaiTheme.spacing.md),
            )

            state.characters.isEmpty() -> CastScreenSkeleton(modifier = contentModifier)

            else -> CastContent(state = state, onIntent = onIntent, modifier = contentModifier)
        }
    }
}

/** "Cast", over the show's title once it is known. */
@Composable
private fun CastTitle(title: UiText?, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = UiText.StringResource(StringResource.cast_title).asString(),
            style = MaterialTheme.typography.titleLarge,
        )
        title?.let {
            Text(
                text = it.asString(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun CastContent(state: CastState, onIntent: (CastIntent) -> Unit, modifier: Modifier = Modifier) {
    val gridState = rememberLazyGridState()
    val currentOnIntent by rememberUpdatedState(onIntent)
    // Near the end (5 rows or fewer left): the next page. The total is part of the key, so a page that still
    // leaves the end in view asks for the one after it.
    LaunchedEffect(gridState) {
        snapshotFlow {
            val total = gridState.layoutInfo.totalItemsCount
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            total to (total > 0 && lastVisible >= total - 1 - LOAD_MORE_THRESHOLD)
        }
            .distinctUntilChanged()
            .filter { (_, isNearEnd) -> isNearEnd }
            .collect { currentOnIntent(CastIntent.LoadMore) }
    }
    val onRetryLoadMore = remember(onIntent) { { onIntent(CastIntent.RetryLoadMore) } }
    CastGrid(gridState = gridState, modifier = modifier) {
        items(items = state.characters, key = { it.id }, contentType = { CONTENT_TYPE_CHARACTER }) { character ->
            CharacterRowView(model = character)
        }
        if (state.isLoadingMore) {
            item(key = "loading-more", span = fullLineSpan, contentType = CONTENT_TYPE_FOOTER) {
                SkeletonView {
                    Column(verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.sm)) {
                        repeat(LOADING_MORE_ROWS) { CharacterRowSkeletonView() }
                    }
                }
            }
        } else if (state.hasLoadMoreError) {
            item(key = "load-more-error", span = fullLineSpan, contentType = CONTENT_TYPE_FOOTER) {
                LoadMoreErrorRow(onRetry = onRetryLoadMore)
            }
        }
    }
}

/** "Couldn't load more" and Retry, in place of the next page's rows; the loaded rows stay. */
@Composable
private fun LoadMoreErrorRow(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = UiText.StringResource(StringResource.cast_load_more_error).asString(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onRetry) {
            Text(text = UiText.StringResource(StringResource.action_retry).asString())
        }
    }
}

/** The grid behind both the content and its skeleton: one column on phones, more on wide windows. */
@Composable
private fun CastGrid(
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    userScrollEnabled: Boolean = true,
    content: LazyGridScope.() -> Unit,
) {
    val spacing = BakaMitaiTheme.spacing
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = CastGridMinWidth),
        modifier = modifier,
        state = gridState,
        contentPadding = PaddingValues(horizontal = spacing.margin, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.gutter),
        userScrollEnabled = userScrollEnabled,
        content = content,
    )
}

/** Page 1, which is usually cached and shows for a frame at most: 8 row skeletons in the grid. */
@Composable
private fun CastScreenSkeleton(modifier: Modifier = Modifier) {
    SkeletonView(modifier = modifier) {
        CastGrid(gridState = rememberLazyGridState(), userScrollEnabled = false) {
            items(count = SKELETON_ROWS, contentType = { CONTENT_TYPE_CHARACTER }) { CharacterRowSkeletonView() }
        }
    }
}

@AdaptivePreviews
@Composable
private fun CastScreenPreview(@PreviewParameter(CastStatePreviewProvider::class) state: CastState) {
    BakaMitaiTheme {
        CastScreen(state = state, onIntent = {})
    }
}

/** Loading; content; loading more; a failed next page; page 1 failed; no characters. */
private class CastStatePreviewProvider : PreviewParameterProvider<CastState> {

    private val characters = (1..PREVIEW_CHARACTERS).map { id ->
        CharacterUIModel(
            id = id,
            name = UiText.StringValue("Character $id"),
            role = UiText.StringResource(
                if (id == 1) StringResource.cast_role_main else StringResource.cast_role_supporting,
            ),
            isMain = id == 1,
            imageUrl = null,
            japaneseVoice = UiText.StringValue("Voice actor $id"),
            englishVoice = UiText.StringValue("English actor $id").takeIf { id % 2 == 1 },
            description = UiText.StringValue("Character $id"),
        )
    }.toImmutableList()

    private val content = CastState(
        title = UiText.StringValue("Sousou no Frieren"),
        characters = characters,
        isLoading = false,
        hasNextPage = true,
    )

    override val values = sequenceOf(
        CastState(),
        content,
        content.copy(isLoadingMore = true),
        content.copy(hasLoadMoreError = true),
        CastState(
            isLoading = false,
            error = ErrorUIModel(UiText.StringResource(StringResource.details_info_error_network), isRetryable = true),
        ),
        CastState(title = UiText.StringValue("Sousou no Frieren"), isLoading = false),
    )
}
