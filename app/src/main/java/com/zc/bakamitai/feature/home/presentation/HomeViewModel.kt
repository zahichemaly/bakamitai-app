package com.zc.bakamitai.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zc.bakamitai.common.domain.model.Show
import com.zc.bakamitai.common.domain.usecase.GetTodayDateUseCase
import com.zc.bakamitai.common.domain.usecase.ObserveTitleOverridesUseCase
import com.zc.bakamitai.common.ui.component.error.mapper.toErrorUIModel
import com.zc.bakamitai.feature.anilist.domain.usecase.ResolveVisibleTitlesUseCase
import com.zc.bakamitai.feature.home.domain.model.TodayBroadcasts
import com.zc.bakamitai.feature.home.domain.usecase.GetTodayBroadcastsUseCase
import com.zc.bakamitai.feature.home.presentation.component.releaserow.mapper.toUIModel
import com.zc.bakamitai.feature.home.presentation.component.todaysummary.mapper.toTodaySummaryUIModel
import com.zc.bakamitai.feature.home.presentation.component.upcomingcard.mapper.toUIModel
import com.zc.bakamitai.feature.home.presentation.mapper.toUpcomingCountLabel
import com.zc.bakamitai.feature.home.presentation.mapper.withTitles
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class HomeViewModel(
    private val getTodayBroadcasts: GetTodayBroadcastsUseCase,
    private val getTodayDate: GetTodayDateUseCase,
    observeTitleOverrides: ObserveTitleOverridesUseCase,
    resolveVisibleTitles: ResolveVisibleTitlesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())

    private val _effect = Channel<HomeEffect>(Channel.BUFFERED)
    val effect: Flow<HomeEffect> = _effect.receiveAsFlow()

    private var loadJob: Job? = null

    /** The date of the last successful load, to reload when the app comes back on a new day. */
    private var loadedDate: LocalDate? = null

    /** The last successful load, to look up the shows the screen reports as visible. Never exposed. */
    private var broadcasts: TodayBroadcasts? = null

    /** The shows on screen plus a lookahead, whose English titles the list pass resolves. */
    private val visibleShows = MutableStateFlow<List<Show>>(emptyList())

    init {
        resolveVisibleTitles(visibleShows).launchIn(viewModelScope)
        onIntent(HomeIntent.Load)
    }

    /**
     * SubsPlease's titles live in [_state]; the English ones are laid over them last (docs/9-anilist.md §5.3).
     * Declared after `init` so it starts from the state the first load set.
     */
    val state: StateFlow<HomeState> =
        combine(_state, observeTitleOverrides()) { state, overrides -> state.withTitles(overrides) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = _state.value,
            )

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.Load,
            HomeIntent.Retry,
            HomeIntent.Refresh,
            -> load()

            HomeIntent.ScreenStarted -> reloadOnNewDay()

            is HomeIntent.ShowClicked -> sendEffect(HomeEffect.OpenDetails(intent.slug))

            HomeIntent.SettingsClicked -> sendEffect(HomeEffect.OpenSettings)

            is HomeIntent.VisibleSlugsChanged -> showVisible(intent.slugs)
        }
    }

    /** Ignored while a load is running. With content shown, it refreshes in place; otherwise it loads. */
    private fun load() {
        if (loadJob?.isActive == true) return
        _state.update { it.copy(isLoading = !it.hasContent, isRefreshing = it.hasContent, error = null) }
        loadJob = viewModelScope.launch {
            getTodayBroadcasts()
                .onSuccess { broadcasts ->
                    loadedDate = broadcasts.date
                    this@HomeViewModel.broadcasts = broadcasts
                    _state.update { it.withBroadcasts(broadcasts) }
                }
                .onFailure { error ->
                    val errorModel = error.toErrorUIModel()
                    val hadContent = _state.value.hasContent
                    _state.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (state.hasContent) null else errorModel,
                        )
                    }
                    if (hadContent) _effect.send(HomeEffect.ShowError(errorModel))
                }
        }
    }

    private fun reloadOnNewDay() {
        val lastDate = loadedDate ?: return
        if (loadJob?.isActive != true && getTodayDate() != lastDate) load()
    }

    private fun showVisible(slugs: List<String>) {
        val loaded = broadcasts ?: return
        val shows = (loaded.upcoming.map { it.show } + loaded.released.map { it.show }).associateBy { it.slug.value }
        visibleShows.value = slugs.mapNotNull { shows[it] }
    }

    private fun HomeState.withBroadcasts(broadcasts: TodayBroadcasts) = copy(
        isLoading = false,
        isRefreshing = false,
        error = null,
        summary = broadcasts.toTodaySummaryUIModel(),
        upcomingCountLabel = broadcasts.toUpcomingCountLabel(),
        upcoming = broadcasts.upcoming.map { it.toUIModel() }.toImmutableList(),
        latest = broadcasts.released.map { it.toUIModel(broadcasts.timeZone) }.toImmutableList(),
    )

    private fun sendEffect(effect: HomeEffect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
