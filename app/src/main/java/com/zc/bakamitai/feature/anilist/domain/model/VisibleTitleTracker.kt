package com.zc.bakamitai.feature.anilist.domain.model

import com.zc.bakamitai.common.domain.model.ShowSlug
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.time.Instant

/**
 * What the list screens' title passes share while the app runs (docs/9-anilist.md §4.8): the slugs being requested
 * right now, so two tabs never ask for the same show, and the shows whose batch failed, so a rate-limited or offline
 * list isn't retried on every scroll. In memory only.
 */
@Single
class VisibleTitleTracker {

    private val mutex = Mutex()
    private val inFlight = mutableSetOf<ShowSlug>()
    private val failedUntil = mutableMapOf<ShowSlug, Instant>()

    /** Takes the [slugs] nobody is requesting and that aren't cooling down; the caller must [release] them. */
    suspend fun claim(slugs: List<ShowSlug>, now: Instant): List<ShowSlug> = mutex.withLock {
        slugs.filter { slug -> slug !in inFlight && failedUntil[slug]?.let { now >= it } != false }
            .also { inFlight += it }
    }

    suspend fun markFailed(slugs: List<ShowSlug>, until: Instant) = withContext(NonCancellable) {
        mutex.withLock { slugs.forEach { failedUntil[it] = until } }
    }

    suspend fun release(slugs: List<ShowSlug>) = withContext(NonCancellable) {
        mutex.withLock { inFlight -= slugs.toSet() }
    }
}
