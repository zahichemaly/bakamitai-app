package com.zc.bakamitai.feature.anilist.domain.usecase

import com.zc.bakamitai.common.domain.model.Show
import com.zc.bakamitai.common.domain.usecase.ObserveSettingsUseCase
import com.zc.bakamitai.feature.anilist.domain.model.AniListCachePolicy
import com.zc.bakamitai.feature.anilist.domain.model.AniListMatch
import com.zc.bakamitai.feature.anilist.domain.model.MatchResult
import com.zc.bakamitai.feature.anilist.domain.model.VisibleTitleTracker
import com.zc.bakamitai.feature.anilist.domain.repository.AniListRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Factory
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Resolves the English titles of the shows a list screen is showing (docs/9-anilist.md §4.8), **only while the
 * English titles setting is on**. Each ViewModel collects it in `viewModelScope` with the shows on screen plus a
 * lookahead; the titles reach the screen through the title overlay as each batch is saved.
 *
 * Off: nothing is requested and a running pass is cancelled. Turning it on re-runs the last window. A new window
 * cancels the previous pass between batches; the batches already saved stay. A failed batch is silent and ends the
 * pass. **The only path to the batched search.**
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Factory
class ResolveVisibleTitlesUseCase(
    private val repository: AniListRepository,
    private val observeSettings: ObserveSettingsUseCase,
    private val tracker: VisibleTitleTracker,
    private val parseHints: ParseTitleHintsUseCase,
    private val scoreCandidates: ScoreMatchCandidatesUseCase,
    private val clock: Clock,
) {

    operator fun invoke(visible: Flow<List<Show>>): Flow<Unit> {
        val enabled = observeSettings().map { it.englishTitles }.distinctUntilChanged()
        return combine(visible, enabled) { shows, isEnabled -> shows.takeIf { isEnabled } }
            .transformLatest { shows ->
                if (shows != null) {
                    resolve(shows)
                    emit(Unit)
                }
            }
    }

    private suspend fun resolve(shows: List<Show>) {
        val now = clock.now()
        val matches = repository.getMatches(shows.map { it.slug }).getOrNull() ?: return
        val unresolved = shows
            .filter { show -> needsSearch(matches[show.slug], now) }
            .distinctBy { it.slug }
            .take(MAX_PER_PASS)
        val claimed = tracker.claim(unresolved.map { it.slug }, now).toSet()
        try {
            unresolved.filter { it.slug in claimed }.chunked(BATCH_SIZE).forEach { batch ->
                if (!resolveBatch(batch)) return
            }
        } finally {
            tracker.release(claimed.toList())
        }
    }

    /** Searches one batch and saves its matches and misses. Returns `false` when the batch failed. */
    private suspend fun resolveBatch(batch: List<Show>): Boolean {
        val hints = batch.map { parseHints(it.title) }
        val candidates = repository.searchCandidatesBatch(hints.map { it.searchTitle }).getOrNull()
        if (candidates == null || candidates.size != batch.size) {
            tracker.markFailed(batch.map { it.slug }, clock.now() + FAILURE_COOLDOWN)
            return false
        }
        val results = batch.mapIndexed { index, show ->
            val accepted = scoreCandidates(hints[index], candidates[index])
            MatchResult(show.slug, accepted?.candidate, accepted?.score)
        }
        val saved = withContext(NonCancellable) { repository.saveMatches(results) }
        if (saved.isFailure) tracker.markFailed(batch.map { it.slug }, clock.now() + FAILURE_COOLDOWN)
        return saved.isSuccess
    }

    /** A show never searched, or a "no match" past its retry time. A matched show is never searched again. */
    private fun needsSearch(match: AniListMatch?, now: Instant): Boolean = when {
        match == null -> true
        match.id != null -> false
        else -> now >= (match.retryAfter ?: (match.resolvedAt + AniListCachePolicy.NO_MATCH_TTL))
    }

    private companion object {
        const val MAX_PER_PASS = 25
        const val BATCH_SIZE = 10
        val FAILURE_COOLDOWN = 60.seconds
    }
}
