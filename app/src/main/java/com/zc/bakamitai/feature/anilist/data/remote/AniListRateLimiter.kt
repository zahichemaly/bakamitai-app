package com.zc.bakamitai.feature.anilist.data.remote

import com.zc.bakamitai.common.domain.model.DomainError
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The only code that sends AniList requests (docs/9-anilist.md §4.4). AniList counts **points**, not HTTP
 * requests: every top-level field costs one, so a batched search of 10 aliases costs 10 (verified live,
 * docs/anilist-api.md §2). The limiter keeps the points spent in the last minute under [POINTS_PER_WINDOW] and
 * follows the server's `X-RateLimit-Remaining`. Requests are serialized; a [AniListPriority.HIGH] call never waits
 * behind a [AniListPriority.LOW] one, and LOW calls leave [LOW_RESERVE] points for them. A HIGH call waits for
 * points at most [INLINE_WAIT], then fails with [DomainError.RateLimited]. A `429` blocks every later call until
 * its `Retry-After` (at least a doubling back-off) has passed: a short wait is waited out once, a long one fails,
 * and while blocked every call fails fast without sending anything.
 */
@Single
class AniListRateLimiter(private val timeSource: TimeSource) {

    private class Spend(val at: TimeMark, val points: Int)

    private val mutex = Mutex()
    private val waitingHigh = AtomicInteger(0)
    private val spent = ArrayDeque<Spend>()
    private var blockedUntil: TimeMark? = null
    private var consecutiveLimits = 0

    /**
     * Runs [block], the HTTP call costing [cost] points, when it's its turn. Throws [DomainError.RateLimited]
     * while blocked, or when a HIGH call would wait too long for points.
     */
    suspend fun run(priority: AniListPriority, cost: Int = 1, block: suspend () -> HttpResponse): HttpResponse {
        require(cost in 1..POINTS_PER_WINDOW - LOW_RESERVE) { "cost $cost doesn't fit the budget" }
        failIfBlocked()
        return when (priority) {
            AniListPriority.HIGH -> runHigh(cost, block)
            AniListPriority.LOW -> runLow(cost, block)
        }
    }

    private suspend fun runHigh(cost: Int, block: suspend () -> HttpResponse): HttpResponse {
        waitingHigh.incrementAndGet()
        try {
            return mutex.withLock {
                failIfBlocked()
                val wait = waitFor(cost)
                if (wait > INLINE_WAIT) throw DomainError.RateLimited
                if (wait.isPositive()) delay(wait)
                send(cost, block, mayRetry = true)
            }
        } finally {
            waitingHigh.decrementAndGet()
        }
    }

    private suspend fun runLow(cost: Int, block: suspend () -> HttpResponse): HttpResponse {
        while (true) {
            while (waitingHigh.get() > 0) delay(YIELD_INTERVAL)
            var wait = Duration.ZERO
            val response = mutex.withLock {
                failIfBlocked()
                wait = waitFor(cost + LOW_RESERVE)
                if (waitingHigh.get() > 0 || wait.isPositive()) null else send(cost, block, mayRetry = true)
            }
            if (response != null) return response
            if (wait.isPositive()) delay(wait)
        }
    }

    private suspend fun send(cost: Int, block: suspend () -> HttpResponse, mayRetry: Boolean): HttpResponse {
        spent += Spend(timeSource.markNow(), cost)
        val response = try {
            block()
        } catch (e: ClientRequestException) {
            if (e.response.status != HttpStatusCode.TooManyRequests) throw e
            return onRateLimited(e.response, cost, block, mayRetry)
        }
        response.headers[REMAINING_HEADER]?.toIntOrNull()?.let(::followServer)
        consecutiveLimits = 0
        return response
    }

    private suspend fun onRateLimited(
        response: HttpResponse,
        cost: Int,
        block: suspend () -> HttpResponse,
        mayRetry: Boolean,
    ): HttpResponse {
        val retryAfter = response.headers[RETRY_AFTER_HEADER]?.toLongOrNull()?.seconds ?: DEFAULT_RETRY_AFTER
        consecutiveLimits++
        val doublings = (consecutiveLimits - 1).coerceAtMost(MAX_DOUBLINGS)
        val backoff = minOf(MAX_BACKOFF, INITIAL_BACKOFF * (1 shl doublings))
        val wait = maxOf(retryAfter, backoff)
        blockedUntil = timeSource.markNow() + wait
        if (!mayRetry || wait > INLINE_WAIT) throw DomainError.RateLimited
        delay(wait)
        blockedUntil = null
        return send(cost, block, mayRetry = false)
    }

    /** The server knows best: when it has fewer points left than we think, spend the difference now. */
    private fun followServer(remaining: Int) {
        val missing = available() - remaining.coerceAtLeast(0)
        if (missing > 0) spent += Spend(timeSource.markNow(), missing)
    }

    private fun failIfBlocked() {
        val until = blockedUntil ?: return
        if (until.hasPassedNow()) blockedUntil = null else throw DomainError.RateLimited
    }

    private fun available(): Int {
        while (spent.firstOrNull()?.let { it.at.elapsedNow() >= WINDOW } == true) spent.removeFirst()
        return POINTS_PER_WINDOW - spent.sumOf { it.points }
    }

    /** How long until [points] are available: zero when they are now. */
    private fun waitFor(points: Int): Duration {
        var free = available()
        if (free >= points) return Duration.ZERO
        // The oldest spends leave the window first: wait for the one that frees enough.
        val freeing = spent.firstOrNull { spend ->
            free += spend.points
            free >= points
        }
        return freeing?.let { WINDOW - it.at.elapsedNow() } ?: WINDOW
    }

    private companion object {
        /** AniList's limit while degraded, the value its headers report (`X-RateLimit-Limit: 30`). */
        const val POINTS_PER_WINDOW = 30

        /** Points a list pass leaves for Details and Cast: a first Details open costs 2. */
        const val LOW_RESERVE = 4
        const val MAX_DOUBLINGS = 4
        const val REMAINING_HEADER = "X-RateLimit-Remaining"
        const val RETRY_AFTER_HEADER = "Retry-After"
        val WINDOW = 60.seconds
        val INLINE_WAIT = 5.seconds
        val INITIAL_BACKOFF = 5.seconds
        val MAX_BACKOFF = 60.seconds
        val DEFAULT_RETRY_AFTER = 60.seconds
        val YIELD_INTERVAL = 100.milliseconds
    }
}
