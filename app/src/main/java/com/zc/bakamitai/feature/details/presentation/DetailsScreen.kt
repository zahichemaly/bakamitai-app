package com.zc.bakamitai.feature.details.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass
import com.zc.bakamitai.common.ui.component.emptystate.EmptyStateView
import com.zc.bakamitai.common.ui.component.error.ErrorView
import com.zc.bakamitai.common.ui.component.error.model.ErrorUIModel
import com.zc.bakamitai.common.ui.component.skeleton.SkeletonView
import com.zc.bakamitai.common.ui.resource.PluralResource
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.common.ui.theme.BakaMitaiTheme
import com.zc.bakamitai.common.ui.util.AdaptivePreviews
import com.zc.bakamitai.common.ui.util.centeredContentPadding
import com.zc.bakamitai.feature.details.presentation.component.anilistattribution.AniListAttributionView
import com.zc.bakamitai.feature.details.presentation.component.castsectionheader.CastSectionHeaderView
import com.zc.bakamitai.feature.details.presentation.component.characterrow.CharacterRowSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.characterrow.CharacterRowView
import com.zc.bakamitai.feature.details.presentation.component.detailsheader.DetailsHeaderSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.detailsheader.DetailsHeaderView
import com.zc.bakamitai.feature.details.presentation.component.detailstabs.DetailsTabsView
import com.zc.bakamitai.feature.details.presentation.component.downloadsheader.DownloadsHeaderView
import com.zc.bakamitai.feature.details.presentation.component.episodegroupheader.EpisodeGroupHeaderView
import com.zc.bakamitai.feature.details.presentation.component.episoderow.EpisodeRowSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.episoderow.EpisodeRowView
import com.zc.bakamitai.feature.details.presentation.component.episoderow.component.resolutionrow.model.ResolutionTone
import com.zc.bakamitai.feature.details.presentation.component.episoderow.component.resolutionrow.model.ResolutionUIModel
import com.zc.bakamitai.feature.details.presentation.component.episoderow.model.EpisodeUIState
import com.zc.bakamitai.feature.details.presentation.component.genrepills.GenrePillsSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.genrepills.GenrePillsView
import com.zc.bakamitai.feature.details.presentation.component.mediainfocard.MediaInfoCardSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.mediainfocard.MediaInfoCardView
import com.zc.bakamitai.feature.details.presentation.component.nextepisoderow.NextEpisodeRowView
import com.zc.bakamitai.feature.details.presentation.component.staffrow.StaffRowSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.staffrow.StaffRowView
import com.zc.bakamitai.feature.details.presentation.component.synopsiscard.SynopsisCardSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.synopsiscard.SynopsisCardView
import com.zc.bakamitai.feature.details.presentation.component.titlescard.TitlesCardSkeletonView
import com.zc.bakamitai.feature.details.presentation.component.titlescard.TitlesCardView
import com.zc.bakamitai.feature.details.presentation.model.AniListUIState
import com.zc.bakamitai.feature.details.presentation.model.CastPreviewUIModel
import com.zc.bakamitai.feature.details.presentation.model.DetailsHeaderUIModel
import com.zc.bakamitai.feature.details.presentation.model.DetailsTab
import com.zc.bakamitai.feature.details.presentation.model.DownloadSource
import com.zc.bakamitai.feature.details.presentation.model.DownloadsUIState
import com.zc.bakamitai.feature.details.presentation.model.MediaInfoUIModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private const val CONTENT_TYPE_HERO = "hero"
private const val CONTENT_TYPE_TABS = "tabs"
private const val CONTENT_TYPE_INFO = "info"
private const val CONTENT_TYPE_CAST_HEADER = "cast-header"
private const val CONTENT_TYPE_CHARACTER = "character"
private const val CONTENT_TYPE_STAFF = "staff"
private const val CONTENT_TYPE_ANILIST_STATE = "anilist-state"
private const val CONTENT_TYPE_DOWNLOADS_HEADER = "downloads-header"
private const val CONTENT_TYPE_DOWNLOADS_LOADING = "downloads-loading"
private const val CONTENT_TYPE_DOWNLOADS_ERROR = "downloads-error"
private const val CONTENT_TYPE_DOWNLOADS_EMPTY = "downloads-empty"
private const val CONTENT_TYPE_GROUP = "group"
private const val CONTENT_TYPE_EPISODE = "episode"
private const val CONTENT_TYPE_LIMIT_NOTE = "limit-note"
private const val SKELETON_EPISODE_COUNT = 4
private const val SKELETON_CHARACTER_COUNT = 4
private const val SKELETON_STAFF_COUNT = 3

/** The lazy index of the tab row: right under the hero. */
private const val TABS_INDEX = 1
private const val PREVIEW_EPISODE_COUNT = 3
private const val PREVIEW_EPISODE_LIMIT = 52

/**
 * Details: one show's hero (cover, title, bookmark), then a pinned tab row: Info (AniList's titles, facts, next
 * episode, synopsis and genres), Cast & Staff, and Episodes (the downloads), under a bar with back, Share and Open
 * in web. The header shows as soon as the page is parsed; each tab has its own skeleton.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    state: DetailsState,
    onIntent: (DetailsIntent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            DetailsTopAppBar(
                title = state.header?.title,
                showActions = state.header != null,
                onIntent = onIntent,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // Default content insets: the screen is pushed over the tab shell, so they include the system bars.
    ) { padding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(padding)
        when {
            state.header != null -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { onIntent(DetailsIntent.Refresh) },
                modifier = contentModifier,
            ) {
                DetailsContent(state = state, header = state.header, listState = listState, onIntent = onIntent)
            }

            state.error != null -> ErrorView(
                model = state.error,
                onRetry = { onIntent(DetailsIntent.Retry) },
                modifier = contentModifier,
            )

            else -> DetailsSkeleton(modifier = contentModifier)
        }
    }
}

/**
 * Back, the show's title, then Share and Open in web. The title and both actions appear once the page is loaded
 * (the title fades in); until then the bar has only Back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailsTopAppBar(
    title: UiText?,
    showActions: Boolean,
    onIntent: (DetailsIntent) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    TopAppBar(
        title = {
            AnimatedVisibility(visible = title != null, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = title?.asString().orEmpty(),
                    color = colors.onSurface,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        modifier = modifier,
        navigationIcon = {
            IconButton(onClick = { onIntent(DetailsIntent.BackClicked) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = UiText.StringResource(StringResource.cd_navigate_back).asString(),
                    tint = colors.onSurfaceVariant,
                )
            }
        },
        actions = {
            if (showActions) {
                IconButton(onClick = { onIntent(DetailsIntent.ShareClicked) }) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = UiText.StringResource(StringResource.cd_details_share).asString(),
                        tint = colors.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onIntent(DetailsIntent.OpenInWebClicked) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = UiText.StringResource(StringResource.cd_details_open_in_web).asString(),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.surface,
            scrolledContainerColor = colors.surfaceContainer,
        ),
        scrollBehavior = scrollBehavior,
    )
}

/**
 * The list behind both the content and its skeleton, so the two line up. It has no side padding of its own:
 * [content] gets the side padding that centers at most `MaxContentWidth` of content, and every item pads itself
 * with it.
 */
@Composable
private fun DetailsList(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    userScrollEnabled: Boolean = true,
    content: LazyListScope.(horizontalPadding: Dp) -> Unit,
) {
    val spacing = BakaMitaiTheme.spacing
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val margin = if (windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)) {
        spacing.marginTablet
    } else {
        spacing.margin
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPadding = centeredContentPadding(maxWidth = maxWidth, margin = margin)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = spacing.xl),
            userScrollEnabled = userScrollEnabled,
        ) {
            content(horizontalPadding)
        }
    }
}

/** The callbacks of the tabs' content, remembered once per [DetailsIntent] sink. */
@Immutable
private class DetailsCallbacks(onIntent: (DetailsIntent) -> Unit) {
    val onSynopsisToggle = { onIntent(DetailsIntent.SynopsisToggled) }
    val onEpisodeToggle = { key: String -> onIntent(DetailsIntent.EpisodeToggled(key)) }
    val onSourceClick = { source: DownloadSource, url: String -> onIntent(DetailsIntent.SourceClicked(source, url)) }
    val onRetryEpisodes = { onIntent(DetailsIntent.RetryEpisodes) }
    val onRetryAniList = { onIntent(DetailsIntent.RetryAniList) }
    val onSeeAllCast = { onIntent(DetailsIntent.SeeAllCastClicked) }
    val onOpenAniList = { onIntent(DetailsIntent.OpenAniListClicked) }
}

@Composable
private fun DetailsContent(
    state: DetailsState,
    header: DetailsHeaderUIModel,
    listState: LazyListState,
    onIntent: (DetailsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onBookmarkClick = remember(onIntent) { { onIntent(DetailsIntent.BookmarkClicked) } }
    val onTabSelected = remember(onIntent) { { tab: DetailsTab -> onIntent(DetailsIntent.TabSelected(tab)) } }
    val callbacks = remember(onIntent) { DetailsCallbacks(onIntent) }
    // A tab starts at its top: when the list is scrolled past the tab row, it scrolls back to it.
    LaunchedEffect(state.selectedTab) {
        if (listState.firstVisibleItemIndex > TABS_INDEX) listState.scrollToItem(TABS_INDEX)
    }
    DetailsList(listState = listState, modifier = modifier) { horizontalPadding ->
        item(key = CONTENT_TYPE_HERO, contentType = CONTENT_TYPE_HERO) {
            DetailsHeaderView(
                model = header,
                isBookmarked = state.isBookmarked,
                onBookmarkClick = onBookmarkClick,
                contentPadding = horizontalPadding,
            )
        }
        tabRow(selected = state.selectedTab, horizontalPadding = horizontalPadding, onTabSelected = onTabSelected)
        when (state.selectedTab) {
            DetailsTab.INFO -> infoTabItems(state, header.synopsis, horizontalPadding, callbacks)
            DetailsTab.CAST -> castTabItems(state.aniList, horizontalPadding, callbacks)
            DetailsTab.EPISODES -> episodesTabItems(state.downloads, horizontalPadding, callbacks)
        }
    }
}

/** The tab row, pinned under the bar once the hero scrolls away; full width, so nothing shows beside it. */
private fun LazyListScope.tabRow(selected: DetailsTab, horizontalPadding: Dp, onTabSelected: (DetailsTab) -> Unit) {
    stickyHeader(key = CONTENT_TYPE_TABS, contentType = CONTENT_TYPE_TABS) {
        Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
            DetailsTabsView(
                selected = selected,
                onTabSelected = onTabSelected,
                modifier = Modifier.padding(horizontal = horizontalPadding),
            )
        }
    }
}

/**
 * Info: AniList's titles, key facts, next episode, synopsis (else SubsPlease's) and genres, then the credit. While
 * nothing is cached: a skeleton; with no AniList entry or a failure: SubsPlease's synopsis, then why.
 */
private fun LazyListScope.infoTabItems(
    state: DetailsState,
    subsPleaseSynopsis: UiText?,
    horizontalPadding: Dp,
    callbacks: DetailsCallbacks,
) {
    val aniList = state.aniList
    item(key = "info-${aniList::class.simpleName}", contentType = CONTENT_TYPE_INFO) {
        val itemModifier = Modifier.padding(
            start = horizontalPadding,
            end = horizontalPadding,
            top = BakaMitaiTheme.spacing.md,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.md), modifier = itemModifier) {
            when (aniList) {
                is AniListUIState.Content -> InfoContent(
                    info = aniList.info,
                    isSynopsisExpanded = state.isSynopsisExpanded,
                    callbacks = callbacks,
                )

                AniListUIState.Loading -> {
                    InfoTabSkeleton()
                    AniListAttributionView(onOpenClick = null)
                }

                AniListUIState.NoMatch -> {
                    SynopsisCardView(subsPleaseSynopsis, state.isSynopsisExpanded, callbacks.onSynopsisToggle)
                    EmptyStateView(
                        icon = Icons.Outlined.SearchOff,
                        title = UiText.StringResource(StringResource.anilist_no_match_title),
                        message = UiText.StringResource(StringResource.anilist_no_match_message),
                    )
                }

                is AniListUIState.Error -> {
                    SynopsisCardView(subsPleaseSynopsis, state.isSynopsisExpanded, callbacks.onSynopsisToggle)
                    ErrorView(
                        model = aniList.error,
                        onRetry = callbacks.onRetryAniList,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoContent(info: MediaInfoUIModel, isSynopsisExpanded: Boolean, callbacks: DetailsCallbacks) {
    if (info.titles.isNotEmpty()) TitlesCardView(titles = info.titles)
    MediaInfoCardView(facts = info.facts)
    info.nextEpisode?.let { NextEpisodeRowView(model = it) }
    SynopsisCardView(synopsis = info.synopsis, isExpanded = isSynopsisExpanded, onToggle = callbacks.onSynopsisToggle)
    if (info.genres.isNotEmpty()) GenrePillsView(genres = info.genres)
    AniListAttributionView(onOpenClick = callbacks.onOpenAniList.takeIf { info.siteUrl != null })
}

/** The Info tab's first load: the titles, facts, synopsis and genres in their places. */
@Composable
private fun InfoTabSkeleton(modifier: Modifier = Modifier) {
    SkeletonView(modifier = modifier) { InfoTabPlaceholders() }
}

/** [InfoTabSkeleton]'s placeholders, for a caller already inside a `SkeletonView`. */
@Composable
private fun InfoTabPlaceholders(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.md)) {
        TitlesCardSkeletonView()
        MediaInfoCardSkeletonView()
        SynopsisCardSkeletonView()
        GenrePillsSkeletonView()
    }
}

/**
 * Cast & Staff: the first 8 characters ("See all" when AniList has more) and 6 staff. While nothing is cached: a
 * skeleton under the real headers; no entry or no cast: the empty view; a failure: the error view.
 */
private fun LazyListScope.castTabItems(aniList: AniListUIState, horizontalPadding: Dp, callbacks: DetailsCallbacks) {
    val padding = Modifier.padding(start = horizontalPadding, end = horizontalPadding, top = BakaMitaiTheme.spacing.md)
    val cast = (aniList as? AniListUIState.Content)?.cast
    when {
        aniList is AniListUIState.Loading -> item(key = "cast-loading", contentType = CONTENT_TYPE_ANILIST_STATE) {
            CastTabSkeleton(modifier = padding)
        }

        aniList is AniListUIState.Error -> item(key = "cast-error", contentType = CONTENT_TYPE_ANILIST_STATE) {
            ErrorView(model = aniList.error, onRetry = callbacks.onRetryAniList, modifier = padding.fillMaxWidth())
        }

        cast == null || (cast.characters.isEmpty() && cast.staff.isEmpty()) ->
            item(key = "cast-empty", contentType = CONTENT_TYPE_ANILIST_STATE) {
                EmptyStateView(
                    icon = Icons.Outlined.Groups,
                    title = UiText.StringResource(StringResource.cast_empty_title),
                    message = UiText.StringResource(StringResource.cast_empty_message),
                    modifier = padding,
                )
            }

        else -> castItems(cast, horizontalPadding, callbacks.onSeeAllCast)
    }
}

private fun LazyListScope.castItems(cast: CastPreviewUIModel, horizontalPadding: Dp, onSeeAllClick: () -> Unit) {
    val rowPadding = Modifier.padding(
        start = horizontalPadding,
        end = horizontalPadding,
        bottom = BakaMitaiTheme.spacing.sm,
    )
    if (cast.characters.isNotEmpty()) {
        item(key = "characters-header", contentType = CONTENT_TYPE_CAST_HEADER) {
            CastSectionHeaderView(
                title = UiText.StringResource(StringResource.cast_section_characters),
                onSeeAllClick = onSeeAllClick.takeIf { cast.hasMoreCharacters },
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = BakaMitaiTheme.spacing.sm),
            )
        }
        items(items = cast.characters, key = { "character-${it.id}" }, contentType = { CONTENT_TYPE_CHARACTER }) {
            CharacterRowView(model = it, modifier = rowPadding)
        }
    }
    if (cast.staff.isNotEmpty()) {
        item(key = "staff-header", contentType = CONTENT_TYPE_CAST_HEADER) {
            CastSectionHeaderView(
                title = UiText.StringResource(StringResource.cast_section_staff),
                onSeeAllClick = null,
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = BakaMitaiTheme.spacing.sm),
            )
        }
        items(items = cast.staff, key = { "staff-${it.key}" }, contentType = { CONTENT_TYPE_STAFF }) {
            StaffRowView(model = it, modifier = rowPadding)
        }
    }
}

/** The Cast & Staff tab's first load: both real headers over row skeletons. */
@Composable
private fun CastTabSkeleton(modifier: Modifier = Modifier) {
    SkeletonView(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.sm)) {
            CastSectionHeaderView(
                title = UiText.StringResource(StringResource.cast_section_characters),
                onSeeAllClick = null,
            )
            repeat(SKELETON_CHARACTER_COUNT) { CharacterRowSkeletonView() }
            CastSectionHeaderView(
                title = UiText.StringResource(StringResource.cast_section_staff),
                onSeeAllClick = null,
            )
            repeat(SKELETON_STAFF_COUNT) { StaffRowSkeletonView() }
        }
    }
}

/** Episodes: the downloads header and section, as before the tabs (docs/4-details.md §2.5). */
private fun LazyListScope.episodesTabItems(
    downloads: DownloadsUIState,
    horizontalPadding: Dp,
    callbacks: DetailsCallbacks,
) {
    item(key = CONTENT_TYPE_DOWNLOADS_HEADER, contentType = CONTENT_TYPE_DOWNLOADS_HEADER) {
        DownloadsHeaderView(
            countLabel = (downloads as? DownloadsUIState.Content)?.countLabel,
            modifier = Modifier.padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = BakaMitaiTheme.spacing.lg,
                bottom = BakaMitaiTheme.spacing.md,
            ),
        )
    }
    downloadsItems(
        downloads = downloads,
        horizontalPadding = horizontalPadding,
        onEpisodeToggle = callbacks.onEpisodeToggle,
        onSourceClick = callbacks.onSourceClick,
        onRetry = callbacks.onRetryEpisodes,
    )
}

/** The downloads section under its header: a skeleton, an error, the empty state, or the groups and rows. */
private fun LazyListScope.downloadsItems(
    downloads: DownloadsUIState,
    horizontalPadding: Dp,
    onEpisodeToggle: (String) -> Unit,
    onSourceClick: (DownloadSource, String) -> Unit,
    onRetry: () -> Unit,
) {
    when (downloads) {
        DownloadsUIState.Loading -> item(
            key = CONTENT_TYPE_DOWNLOADS_LOADING,
            contentType = CONTENT_TYPE_DOWNLOADS_LOADING,
        ) {
            SkeletonView(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                Column(verticalArrangement = Arrangement.spacedBy(BakaMitaiTheme.spacing.sm)) {
                    repeat(SKELETON_EPISODE_COUNT) { EpisodeRowSkeletonView() }
                }
            }
        }

        is DownloadsUIState.Error -> item(
            key = CONTENT_TYPE_DOWNLOADS_ERROR,
            contentType = CONTENT_TYPE_DOWNLOADS_ERROR,
        ) {
            ErrorView(model = downloads.error, onRetry = onRetry, modifier = Modifier.fillMaxWidth())
        }

        DownloadsUIState.Empty -> item(
            key = CONTENT_TYPE_DOWNLOADS_EMPTY,
            contentType = CONTENT_TYPE_DOWNLOADS_EMPTY,
        ) {
            EmptyStateView(
                icon = Icons.Outlined.VideoLibrary,
                title = UiText.StringResource(StringResource.details_no_episodes_title),
                message = UiText.StringResource(StringResource.details_no_episodes_message),
                modifier = Modifier.padding(horizontal = horizontalPadding),
            )
        }

        is DownloadsUIState.Content -> {
            val hasBatches = downloads.batches.isNotEmpty()
            if (hasBatches) {
                groupHeader(
                    key = "group-batches",
                    label = UiText.StringResource(StringResource.details_group_batches),
                    horizontalPadding = horizontalPadding,
                )
                episodeItems(downloads.batches, horizontalPadding, onEpisodeToggle, onSourceClick)
                if (downloads.episodes.isNotEmpty()) {
                    groupHeader(
                        key = "group-episodes",
                        label = UiText.StringResource(StringResource.details_group_episodes),
                        horizontalPadding = horizontalPadding,
                    )
                }
            }
            episodeItems(downloads.episodes, horizontalPadding, onEpisodeToggle, onSourceClick)
            downloads.limitNote?.let { note ->
                item(key = CONTENT_TYPE_LIMIT_NOTE, contentType = CONTENT_TYPE_LIMIT_NOTE) {
                    EpisodeLimitNote(note = note, modifier = Modifier.padding(horizontal = horizontalPadding))
                }
            }
        }
    }
}

private fun LazyListScope.groupHeader(key: String, label: UiText, horizontalPadding: Dp) {
    item(key = key, contentType = CONTENT_TYPE_GROUP) {
        EpisodeGroupHeaderView(
            label = label,
            modifier = Modifier.padding(horizontal = horizontalPadding),
        )
    }
}

private fun LazyListScope.episodeItems(
    episodes: ImmutableList<EpisodeUIState>,
    horizontalPadding: Dp,
    onEpisodeToggle: (String) -> Unit,
    onSourceClick: (DownloadSource, String) -> Unit,
) {
    items(items = episodes, key = { it.key }, contentType = { CONTENT_TYPE_EPISODE }) { episode ->
        EpisodeRowView(
            model = episode,
            onToggle = { onEpisodeToggle(episode.key) },
            onSourceClick = onSourceClick,
            modifier = Modifier.padding(
                start = horizontalPadding,
                end = horizontalPadding,
                bottom = BakaMitaiTheme.spacing.sm,
            ),
        )
    }
}

/** First load: the hero, the real tab row (Info) and the Info tab's skeleton, in the content's layout. */
@Composable
private fun DetailsSkeleton(modifier: Modifier = Modifier) {
    SkeletonView(modifier = modifier) {
        DetailsList(listState = rememberLazyListState(), userScrollEnabled = false) { horizontalPadding ->
            item(contentType = CONTENT_TYPE_HERO) { DetailsHeaderSkeletonView(contentPadding = horizontalPadding) }
            item(contentType = CONTENT_TYPE_TABS) {
                DetailsTabsView(
                    selected = DetailsTab.INFO,
                    onTabSelected = {},
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                )
            }
            item(contentType = CONTENT_TYPE_INFO) {
                InfoTabPlaceholders(
                    modifier = Modifier.padding(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = BakaMitaiTheme.spacing.md,
                    ),
                )
            }
        }
    }
}

/** "SubsPlease lists only the latest 52 releases.", after the last episode. */
@Composable
private fun EpisodeLimitNote(note: UiText, modifier: Modifier = Modifier) {
    Text(
        text = note.asString(),
        modifier = modifier
            .fillMaxWidth()
            .padding(BakaMitaiTheme.spacing.md),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodySmall,
    )
}

@AdaptivePreviews
@Composable
private fun DetailsScreenPreview(@PreviewParameter(DetailsStatePreviewProvider::class) state: DetailsState) {
    BakaMitaiTheme {
        DetailsScreen(state = state, onIntent = {})
    }
}

/**
 * First load; header with downloads loading; batches and episodes (one expanded, one without SD); episodes with
 * the limit note; downloads error; no episodes; page error; refreshing; a long title without a synopsis.
 */
private class DetailsStatePreviewProvider : PreviewParameterProvider<DetailsState> {

    private val header = DetailsHeaderUIModel(
        title = UiText.StringValue("Sousou no Frieren"),
        coverUrl = null,
        synopsis = UiText.StringValue(
            "The demon king has been defeated, and the victorious hero party returns home before disbanding. The " +
                "four—mage Frieren, hero Himmel, priest Heiter, and warrior Eisen—reminisce about their decade-long " +
                "journey as the moment to bid each other farewell arrives.",
        ),
    )

    private fun slot(label: String, tone: ResolutionTone, isAvailable: Boolean = true) = ResolutionUIModel(
        label = UiText.StringValue(label),
        tone = tone,
        magnetUri = "magnet:?xt=urn:btih:x".takeIf { isAvailable },
        torrentUrl = "https://nyaa.si/view/1/torrent".takeIf { isAvailable },
        xdccUrl = "https://subsplease.org/xdcc/?search=x".takeIf { isAvailable },
    )

    private fun row(key: String, title: String, isExpanded: Boolean = false, hasSd: Boolean = true) = EpisodeUIState(
        key = key,
        title = UiText.StringValue(title),
        releasedLabel = UiText.StringValue("Mar 22, 2024 · 11:32 AM"),
        resolutions = persistentListOf(
            slot("1080p FHD", ResolutionTone.FHD),
            slot("720p HD", ResolutionTone.HD),
            if (hasSd) slot("480p SD", ResolutionTone.SD) else slot("SD", ResolutionTone.SD, isAvailable = false),
        ),
        isExpanded = isExpanded,
    )

    private fun count(count: Int) = UiText.StringPlural(PluralResource.details_episode_count, count, listOf(count))

    private val content = DetailsState(
        header = header,
        isBookmarked = true,
        downloads = DownloadsUIState.Content(
            countLabel = count(PREVIEW_EPISODE_COUNT),
            batches = persistentListOf(row("batch|01-28", "Episodes 01–28")),
            episodes = persistentListOf(
                row("episode|28", "Episode 28", isExpanded = true, hasSd = false),
                row("episode|27", "Episode 27"),
                row("episode|01", "Episode 1"),
            ),
            limitNote = null,
        ),
    )

    private val networkError = ErrorUIModel(UiText.StringResource(StringResource.error_network), isRetryable = true)

    override val values = sequenceOf(
        DetailsState(),
        DetailsState(header = header),
        content,
        DetailsState(
            header = header,
            downloads = DownloadsUIState.Content(
                countLabel = count(PREVIEW_EPISODE_LIMIT),
                batches = persistentListOf(),
                episodes = persistentListOf(
                    row("episode|1180", "Episode 1180", isExpanded = true),
                    row("episode|Egghead SP11", "Egghead SP11"),
                    row("episode|1143v2", "Episode 1143 (v2)"),
                ),
                limitNote = UiText.StringResource(
                    StringResource.details_episode_limit_note,
                    listOf(PREVIEW_EPISODE_LIMIT),
                ),
            ),
        ),
        DetailsState(header = header, downloads = DownloadsUIState.Error(networkError)),
        DetailsState(header = header, downloads = DownloadsUIState.Empty),
        DetailsState(error = ErrorUIModel(UiText.StringResource(StringResource.error_not_found), isRetryable = false)),
        content.copy(isRefreshing = true),
        DetailsState(
            header = header.copy(
                title = UiText.StringValue(
                    "Ore dake Level Up na Ken - Tatoeba Last Dungeon Mae no Mura no Shounen ga Joban no Machi de " +
                        "Kurasu Youna Monogatari Season 2",
                ),
                synopsis = null,
            ),
            downloads = DownloadsUIState.Content(
                countLabel = count(1),
                batches = persistentListOf(),
                episodes = persistentListOf(row("episode|Movie", "Movie", isExpanded = true)),
                limitNote = null,
            ),
        ),
    )
}
