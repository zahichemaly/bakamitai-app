package com.zc.bakamitai.feature.bookmarks.domain.usecase

import com.zc.bakamitai.common.domain.usecase.GetTitleOverridesUseCase
import com.zc.bakamitai.feature.bookmarks.domain.model.ReleaseCheckOutcome
import com.zc.bakamitai.feature.bookmarks.domain.repository.BookmarkRepository
import com.zc.bakamitai.feature.bookmarks.domain.repository.ReleaseAlertNotifier
import org.koin.core.annotation.Factory

/**
 * Saves a check's tracking state, then posts its alerts only if the save succeeded: a later check that sees the
 * saved state stays quiet, so an episode never notifies twice. Each alert carries the show's displayed title: the
 * cached English one while *English titles* is on (docs/9-anilist.md §5.3; read from the cache, never the network).
 * Run it in a `NonCancellable` context.
 */
@Factory
class ApplyReleaseCheckUseCase(
    private val repository: BookmarkRepository,
    private val notifier: ReleaseAlertNotifier,
    private val getTitleOverrides: GetTitleOverridesUseCase,
) {

    suspend operator fun invoke(outcome: ReleaseCheckOutcome) {
        repository.saveReleaseWatches(outcome.updates).onSuccess {
            val overrides = getTitleOverrides()
            notifier.notify(outcome.alerts.map { alert -> alert.copy(show = overrides.apply(alert.show)) })
        }
    }
}
