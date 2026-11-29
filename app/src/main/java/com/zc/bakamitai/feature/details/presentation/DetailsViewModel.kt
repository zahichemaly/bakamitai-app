package com.zc.bakamitai.feature.details.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.domain.usecase.ObserveTitleOverridesUseCase
import com.zc.bakamitai.common.ui.component.error.mapper.toErrorUIModel
import com.zc.bakamitai.common.ui.component.error.model.ErrorUIModel
import com.zc.bakamitai.common.ui.mapper.overriddenFor
import com.zc.bakamitai.common.ui.resource.StringResource
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.usecase.ObserveAniListEntryUseCase
import com.zc.bakamitai.feature.anilist.domain.usecase.RefreshAniListMediaUseCase
import com.zc.bakamitai.feature.bookmarks.domain.model.ReleaseAlertsStatus
import com.zc.bakamitai.feature.bookmarks.domain.usecase.GetReleaseAlertsStatusUseCase
import com.zc.bakamitai.feature.bookmarks.domain.usecase.ObserveIsBookmarkedUseCase
import com.zc.bakamitai.feature.bookmarks.domain.usecase.ToggleBookmarkUseCase
import com.zc.bakamitai.feature.details.domain.model.ShowOverview
import com.zc.bakamitai.feature.details.domain.usecase.GetShowEpisodesUseCase
import com.zc.bakamitai.feature.details.domain.usecase.GetShowOverviewUseCase
import com.zc.bakamitai.feature.details.presentation.mapper.MediaInfoUIModelMapper
import com.zc.bakamitai.feature.details.presentation.mapper.toAniListErrorUIModel
import com.zc.bakamitai.feature.details.presentation.mapper.toCastPreviewUIModel
import com.zc.bakamitai.feature.details.presentation.mapper.toDownloadsUIState
import com.zc.bakamitai.feature.details.presentation.mapper.toHeaderUIModel
import com.zc.bakamitai.feature.details.presentation.model.AniListUIState
import com.zc.bakamitai.feature.details.presentation.model.DownloadSource
import com.zc.bakamitai.feature.details.presentation.model.DownloadsUIState
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/**
 * One show: its page (header), then its downloads, both cache-backed; the bookmark follows the bookmarks store.
 * AniList's details follow their cache; once the page is loaded they are refreshed when the cache policy says so,
 * in their own job, which pull-to-refresh starts without waiting for it. The title follows *English titles*.
 * Reducer rules: docs/4-details.md §5.10 and docs/9-anilist.md §5.5.
 *
 * @param slug the show, from `DetailsNavKey`.
 */
@KoinViewModel
class DetailsViewModel(
    @InjectedParam slug: String,
    private val getShowOverview: GetShowOverviewUseCase,
    private val getShowEpisodes: GetShowEpisodesUseCase,
    observeIsBookmarked: ObserveIsBookmarkedUseCase,
    private val toggleBookmark: ToggleBookmarkUseCase,
    private val getAlertsStatus: GetReleaseAlertsStatusUseCase,
    private val observeAniListEntry: ObserveAniListEntryUseCase,
    private val refreshAniListMedia: RefreshAniListMediaUseCase,
    observeTitleOverrides: ObserveTitleOverridesUseCase,
    private val mediaInfoMapper: MediaInfoUIModelMapper,
) : ViewModel() {

    private val showSlug = ShowSlug(slug)

    private val _state = MutableStateFlow(DetailsState())

    /** The AniList cache for this show. */
    private val entry: StateFlow<AniListEntry> = observeAniListEntry(showSlug)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AniListEntry.Unknown)

    private val titleOverrides: StateFlow<TitleOverrides> = observeTitleOverrides()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TitleOverrides())

    /** The last AniList failure, shown only while nothing is cached. */
    private val aniListError = MutableStateFlow<ErrorUIModel?>(null)

    val state: StateFlow<DetailsState> =
        combine(_state, observeIsBookmarked(showSlug), entry, titleOverrides, aniListError) {
                state,
                isBookmarked,
                entry,
                overrides,
                error,
            ->
            state.copy(
                isBookmarked = isBookmarked,
                header = state.header?.let { it.copy(title = it.title.overriddenFor(slug, overrides)) },
                aniList = entry.toUIState(error),
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DetailsState(),
        )

    private val _effect = Channel<DetailsEffect>(Channel.BUFFERED)
    val effect: Flow<DetailsEffect> = _effect.receiveAsFlow()

    private var loadJob: Job? = null

    private var aniListJob: Job? = null

    /** The last loaded page, for sharing, opening in the browser and bookmarking. Never exposed. */
    private var overview: ShowOverview? = null

    init {
        onIntent(DetailsIntent.Load)
    }

    fun onIntent(intent: DetailsIntent) {
        when (intent) {
            DetailsIntent.Load,
            DetailsIntent.Retry,
            -> load(forceRefresh = false)

            DetailsIntent.Refresh -> load(forceRefresh = true)

            DetailsIntent.RetryEpisodes -> retryEpisodes()

            DetailsIntent.BackClicked -> sendEffect(DetailsEffect.NavigateBack)

            DetailsIntent.ShareClicked -> withOverview { loaded ->
                val title = titleOverrides.value.titleFor(showSlug, loaded.show.title)
                DetailsEffect.Share(
                    title = UiText.StringValue(title),
                    text = UiText.StringResource(StringResource.details_share_text, listOf(title, loaded.webUrl)),
                )
            }

            DetailsIntent.OpenInWebClicked -> withOverview { DetailsEffect.OpenWebLink(it.webUrl) }

            DetailsIntent.BookmarkClicked -> onBookmarkClicked()

            DetailsIntent.SynopsisToggled -> _state.update { it.copy(isSynopsisExpanded = !it.isSynopsisExpanded) }

            is DetailsIntent.EpisodeToggled ->
                _state.update { it.copy(downloads = it.downloads.withEpisodeToggled(intent.key)) }

            is DetailsIntent.SourceClicked -> sendEffect(
                when (intent.source) {
                    DownloadSource.MAGNET, DownloadSource.TORRENT -> DetailsEffect.OpenTorrentLink(intent.url)
                    DownloadSource.XDCC -> DetailsEffect.OpenWebLink(intent.url)
                },
            )

            is DetailsIntent.TabSelected,
            DetailsIntent.RetryAniList,
            DetailsIntent.SeeAllCastClicked,
            DetailsIntent.OpenAniListClicked,
            -> onAniListIntent(intent)
        }
    }

    /** The tabs and AniList's actions. */
    private fun onAniListIntent(intent: DetailsIntent) {
        when (intent) {
            is DetailsIntent.TabSelected -> _state.update { it.copy(selectedTab = intent.tab) }

            DetailsIntent.RetryAniList -> refreshAniList(forceRefresh = false)

            DetailsIntent.SeeAllCastClicked -> sendEffect(DetailsEffect.OpenCast(showSlug.value))

            DetailsIntent.OpenAniListClicked -> {
                val url = (entry.value as? AniListEntry.Matched)?.media?.siteUrl
                if (url != null) sendEffect(DetailsEffect.OpenWebLink(url))
            }

            else -> Unit
        }
    }

    /**
     * The page, then the episodes, in one job; ignored while a load runs. A refresh ([forceRefresh]) needs a
     * header and keeps the content: its failures are snackbars. Otherwise a failed page is the full-screen error.
     */
    private fun load(forceRefresh: Boolean) {
        if (loadJob?.isActive == true || (forceRefresh && _state.value.header == null)) return
        _state.update { if (forceRefresh) it.copy(isRefreshing = true) else it.copy(error = null) }
        loadJob = viewModelScope.launch {
            getShowOverview(showSlug, forceRefresh)
                .onSuccess { loaded ->
                    overview = loaded
                    _state.update { it.copy(header = loaded.toHeaderUIModel(), error = null) }
                    refreshAniList(forceRefresh)
                    loadEpisodes(forceRefresh)
                }
                .onFailure { error ->
                    val errorModel = error.toErrorUIModel()
                    if (_state.value.header != null) {
                        _effect.send(DetailsEffect.ShowError(errorModel))
                    } else {
                        _state.update { it.copy(error = errorModel) }
                    }
                }
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    /**
     * Refreshes AniList's details by SubsPlease's title when the cache policy says so (or [forceRefresh]: pull-to-
     * refresh), in its own job: nothing waits for it. A failure over cached data is a snackbar; with nothing
     * cached it is the tabs' error view.
     */
    private fun refreshAniList(forceRefresh: Boolean) {
        val loaded = overview ?: return
        if (aniListJob?.isActive == true) return
        aniListError.value = null
        aniListJob = viewModelScope.launch {
            refreshAniListMedia(showSlug, loaded.show.title, forceRefresh).onFailure { error ->
                val errorModel = error.toAniListErrorUIModel()
                // The cache itself, not [entry]: that one may not have caught up yet when the screen just opened.
                when (observeAniListEntry(showSlug).first()) {
                    is AniListEntry.Matched, is AniListEntry.NoMatch -> _effect.send(
                        DetailsEffect.ShowError(errorModel),
                    )

                    else -> aniListError.value = errorModel
                }
            }
        }
    }

    private fun AniListEntry.toUIState(error: ErrorUIModel?): AniListUIState = when (this) {
        is AniListEntry.Matched -> AniListUIState.Content(
            info = mediaInfoMapper.map(media, fallbackSynopsis = overview?.synopsis),
            cast = media.toCastPreviewUIModel(),
        )

        is AniListEntry.NoMatch -> AniListUIState.NoMatch

        AniListEntry.Unknown, is AniListEntry.Pending -> error?.let {
            AniListUIState.Error(
                it,
            )
        } ?: AniListUIState.Loading
    }

    /** Only the episodes, once the header is shown; ignored while a load runs. */
    private fun retryEpisodes() {
        if (loadJob?.isActive == true || _state.value.header == null) return
        loadJob = viewModelScope.launch { loadEpisodes(forceRefresh = false) }
    }

    /**
     * Shows the section skeleton unless rows are already shown (a refresh keeps them). The rows expanded before
     * stay expanded; every row starts collapsed. A failure replaces only a missing list: over rows, it's
     * a snackbar.
     */
    private suspend fun loadEpisodes(forceRefresh: Boolean) {
        _state.update { state ->
            if (state.downloads is DownloadsUIState.Content) state else state.copy(downloads = DownloadsUIState.Loading)
        }
        getShowEpisodes(showSlug, forceRefresh)
            .onSuccess { loaded ->
                _state.update { state ->
                    val expandedKeys = (state.downloads as? DownloadsUIState.Content)?.expandedKeys
                    state.copy(downloads = loaded.toDownloadsUIState(expandedKeys.orEmpty()))
                }
            }
            .onFailure { error ->
                val errorModel = error.toErrorUIModel()
                if (_state.value.downloads is DownloadsUIState.Content) {
                    _effect.send(DetailsEffect.ShowError(errorModel))
                } else {
                    _state.update { it.copy(downloads = DownloadsUIState.Error(errorModel)) }
                }
            }
    }

    /**
     * Saves or removes the page's show; [state] follows the store, so there's nothing to roll back. The very first
     * bookmark asks for the notification permission (new-episode alerts), unless alerts are switched off in Settings.
     */
    private fun onBookmarkClicked() {
        val show = overview?.show ?: return
        viewModelScope.launch {
            toggleBookmark(show)
                .onSuccess { toggle ->
                    if (toggle.isFirstBookmark && getAlertsStatus() != ReleaseAlertsStatus.OFF) {
                        _effect.send(DetailsEffect.AskForReleaseAlerts)
                    }
                }
                .onFailure { error -> _effect.send(DetailsEffect.ShowError(error.toErrorUIModel())) }
        }
    }

    /** Sends the effect built from the loaded page; nothing before the page is loaded. */
    private fun withOverview(effect: (ShowOverview) -> DetailsEffect) {
        overview?.let { sendEffect(effect(it)) }
    }

    private fun sendEffect(effect: DetailsEffect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
