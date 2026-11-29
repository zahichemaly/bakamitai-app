package com.zc.bakamitai.feature.details.cast.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.domain.model.TitleOverrides
import com.zc.bakamitai.common.domain.usecase.ObserveTitleOverridesUseCase
import com.zc.bakamitai.common.ui.text.UiText
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.usecase.GetCastPageUseCase
import com.zc.bakamitai.feature.anilist.domain.usecase.ObserveAniListEntryUseCase
import com.zc.bakamitai.feature.details.presentation.component.casttab.component.characterrow.mapper.toUIModel
import com.zc.bakamitai.feature.details.presentation.mapper.toAniListErrorUIModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel

/**
 * Every character of a show, 25 a page (docs/9-anilist.md §2.5). Page 1 came with the details, so it is usually
 * cached; the later pages load as the list nears its end. A page's characters are added without duplicates.
 *
 * @param slug the show, from `CastNavKey`.
 */
@KoinViewModel
class CastViewModel(
    @InjectedParam slug: String,
    private val getCastPage: GetCastPageUseCase,
    observeAniListEntry: ObserveAniListEntryUseCase,
    observeTitleOverrides: ObserveTitleOverridesUseCase,
) : ViewModel() {

    private val showSlug = ShowSlug(slug)

    private val _state = MutableStateFlow(CastState())
    val state: StateFlow<CastState> =
        combine(_state, observeAniListEntry(showSlug), observeTitleOverrides()) { state, entry, overrides ->
            state.copy(title = entry.titleFor(overrides))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CastState(),
        )

    private val _effect = Channel<CastEffect>(Channel.BUFFERED)
    val effect: Flow<CastEffect> = _effect.receiveAsFlow()

    private var loadJob: Job? = null

    /** The page the next LoadMore asks for. */
    private var nextPage = FIRST_PAGE

    init {
        onIntent(CastIntent.Load)
    }

    fun onIntent(intent: CastIntent) {
        when (intent) {
            CastIntent.Load, CastIntent.Retry -> loadFirstPage()

            CastIntent.LoadMore -> loadMore()

            CastIntent.RetryLoadMore -> {
                _state.update { it.copy(hasLoadMoreError = false) }
                loadMore()
            }

            CastIntent.BackClicked -> viewModelScope.launch { _effect.send(CastEffect.NavigateBack) }
        }
    }

    private fun loadFirstPage() {
        if (loadJob?.isActive == true) return
        _state.update { it.copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            getCastPage(showSlug, FIRST_PAGE)
                .onSuccess { page ->
                    nextPage = FIRST_PAGE + 1
                    _state.update { state ->
                        state.copy(
                            isLoading = false,
                            characters = page.characters.distinctBy { it.id }.map { it.toUIModel() }.toImmutableList(),
                            hasNextPage = page.hasNextPage,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = error.toAniListErrorUIModel(),
                        )
                    }
                }
        }
    }

    /** Ignored while a page loads, after the last page, and after a failure until RetryLoadMore. */
    private fun loadMore() {
        val current = _state.value
        val isIdle = loadJob?.isActive != true && !current.isLoading && current.error == null
        if (!isIdle || !current.hasNextPage || current.hasLoadMoreError) return
        _state.update { it.copy(isLoadingMore = true) }
        loadJob = viewModelScope.launch {
            getCastPage(showSlug, nextPage)
                .onSuccess { page ->
                    nextPage++
                    _state.update { state ->
                        val known = state.characters.map { it.id }.toSet()
                        val added = page.characters.filter {
                            it.id !in known
                        }.distinctBy { it.id }.map { it.toUIModel() }
                        state.copy(
                            isLoadingMore = false,
                            characters = (state.characters + added).toImmutableList(),
                            hasNextPage = page.hasNextPage,
                        )
                    }
                }
                .onFailure { _state.update { it.copy(isLoadingMore = false, hasLoadMoreError = true) } }
        }
    }

    /** AniList's English title while *English titles* is on, else its romaji one. */
    private fun AniListEntry.titleFor(overrides: TitleOverrides): UiText? {
        val titles = (this as? AniListEntry.Matched)?.media?.titles ?: return null
        val title = titles.english.takeIf { overrides.isEnabled } ?: titles.romaji ?: titles.english
        return title?.let { UiText.StringValue(it) }
    }

    private companion object {
        const val FIRST_PAGE = 1
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
