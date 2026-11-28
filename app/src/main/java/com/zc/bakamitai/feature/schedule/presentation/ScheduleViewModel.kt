package com.zc.bakamitai.feature.schedule.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zc.bakamitai.common.domain.model.Show
import com.zc.bakamitai.common.domain.usecase.GetSettingsUseCase
import com.zc.bakamitai.common.domain.usecase.GetTodayDateUseCase
import com.zc.bakamitai.common.domain.usecase.ObserveTitleOverridesUseCase
import com.zc.bakamitai.common.ui.component.error.mapper.toErrorUIModel
import com.zc.bakamitai.feature.anilist.domain.usecase.ResolveVisibleTitlesUseCase
import com.zc.bakamitai.feature.schedule.domain.model.WeeklySchedule
import com.zc.bakamitai.feature.schedule.domain.usecase.GetWeeklyScheduleUseCase
import com.zc.bakamitai.feature.schedule.presentation.component.daychip.mapper.toDayChipUIModels
import com.zc.bakamitai.feature.schedule.presentation.mapper.toUIModel
import com.zc.bakamitai.feature.schedule.presentation.mapper.withTitles
import com.zc.bakamitai.feature.schedule.presentation.model.StatusFilter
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
import kotlinx.datetime.DayOfWeek
import org.koin.core.annotation.KoinViewModel

/**
 * The current week, from the user's first day of week, with today's statuses. The week start is read at each load,
 * and checked again each time the screen starts (the user may come back from Settings).
 */
@KoinViewModel
class ScheduleViewModel(
    private val getWeeklySchedule: GetWeeklyScheduleUseCase,
    private val getTodayDate: GetTodayDateUseCase,
    private val getSettings: GetSettingsUseCase,
    observeTitleOverrides: ObserveTitleOverridesUseCase,
    resolveVisibleTitles: ResolveVisibleTitlesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ScheduleState())

    private val _effect = Channel<ScheduleEffect>(Channel.BUFFERED)
    val effect: Flow<ScheduleEffect> = _effect.receiveAsFlow()

    private var loadJob: Job? = null

    /** The last successful load, re-reduced when the day or the filter changes. Never exposed. */
    private var schedule: WeeklySchedule? = null

    /** The shows on screen plus a lookahead, whose English titles the list pass resolves. */
    private val visibleShows = MutableStateFlow<List<Show>>(emptyList())

    init {
        resolveVisibleTitles(visibleShows).launchIn(viewModelScope)
        onIntent(ScheduleIntent.Load)
    }

    /**
     * SubsPlease's titles live in [_state]; the English ones are laid over them last (docs/9-anilist.md §5.3).
     * Declared after `init` so it starts from the state the first load set.
     */
    val state: StateFlow<ScheduleState> =
        combine(_state, observeTitleOverrides()) { state, overrides -> state.withTitles(overrides) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = _state.value,
            )

    fun onIntent(intent: ScheduleIntent) {
        when (intent) {
            ScheduleIntent.Load,
            ScheduleIntent.Retry,
            -> load(forceRefresh = false)

            ScheduleIntent.Refresh -> load(forceRefresh = true)

            ScheduleIntent.ScreenStarted -> reloadIfStale()

            is ScheduleIntent.DaySelected -> selectDay(intent.day)

            is ScheduleIntent.FilterSelected -> selectFilter(intent.filter)

            ScheduleIntent.ResetFilterClicked -> selectFilter(StatusFilter.ALL)

            is ScheduleIntent.ShowClicked -> sendEffect(ScheduleEffect.OpenDetails(intent.slug))

            ScheduleIntent.SettingsClicked -> sendEffect(ScheduleEffect.OpenSettings)

            is ScheduleIntent.VisibleSlugsChanged -> showVisible(intent.slugs)
        }
    }

    /** Ignored while a load is running. With content shown, it refreshes in place; otherwise it loads. */
    private fun load(forceRefresh: Boolean) {
        if (loadJob?.isActive == true) return
        _state.update { it.copy(isLoading = !it.hasContent, isRefreshing = it.hasContent, error = null) }
        loadJob = viewModelScope.launch {
            val weekStart = getSettings().weekStart.dayOfWeek
            getWeeklySchedule(weekStart = weekStart, forceRefresh = forceRefresh)
                .onSuccess { loaded ->
                    val previous = schedule
                    schedule = loaded
                    _state.update { state ->
                        // A new day (or the first load) selects today; otherwise the selection stays, also when
                        // the week start changed (the same weekday, now at another position).
                        val isNewDay = previous == null || previous.today != loaded.today
                        val selectedDay = state.selectedDay.takeUnless { isNewDay } ?: loaded.today.dayOfWeek
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = null,
                            days = loaded.toDayChipUIModels(),
                            selectedDay = selectedDay,
                        ).withDay(loaded)
                    }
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
                    if (hadContent) _effect.send(ScheduleEffect.ShowError(errorModel))
                }
        }
    }

    /**
     * Reloads when the local date changed, or the user's first day of week isn't the loaded week's first day. Only
     * after a successful load, and never while one runs.
     */
    private fun reloadIfStale() {
        val loaded = schedule ?: return
        if (loadJob?.isActive == true) return
        viewModelScope.launch {
            val weekStart = getSettings().weekStart.dayOfWeek
            val isNewDay = getTodayDate() != loaded.today
            if (isNewDay || loaded.days.firstOrNull()?.dayOfWeek != weekStart) load(forceRefresh = false)
        }
    }

    private fun showVisible(slugs: List<String>) {
        val loaded = schedule ?: return
        val shows = loaded.days.flatMap { day -> day.shows.map { it.show } }.associateBy { it.slug.value }
        visibleShows.value = slugs.mapNotNull { shows[it] }
    }

    private fun selectDay(day: DayOfWeek) {
        val loaded = schedule ?: return
        _state.update { it.copy(selectedDay = day).withDay(loaded) }
    }

    private fun selectFilter(filter: StatusFilter) {
        val loaded = schedule
        _state.update { state ->
            val filtered = state.copy(statusFilter = filter)
            if (loaded != null) filtered.withDay(loaded) else filtered
        }
    }

    /** Reduces the selected day of [schedule] with the current filter; today when the selection isn't found. */
    private fun ScheduleState.withDay(schedule: WeeklySchedule): ScheduleState {
        val selected = schedule.days.firstOrNull { it.dayOfWeek == selectedDay }
            ?: schedule.days.firstOrNull { it.date == schedule.today }
        return copy(
            selectedDay = selected?.dayOfWeek ?: selectedDay,
            day = selected?.toUIModel(schedule.utcOffset, statusFilter),
        )
    }

    private fun sendEffect(effect: ScheduleEffect) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
