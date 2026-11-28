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
 * The only code that sends AniList requests (docs/9-anilist.md §4.4). Requests are serialized, paced by a token
 * bucket (a burst of 2, then one per 2 s: AniList's degraded limit of 30 a minute), and a [AniListPriority.HIGH]
 * call never waits behind a [AniListPriority.LOW] one. A `429` blocks every later call until its `Retry-After`
 * (at least a doubling back-off) has passed: a short wait is waited out once, a long one fails with
 * [DomainError.RateLimited], and while blocked every call fails fast without sending anything.
 */
@Single
class AniListRateLimiter(private val timeSource: TimeSource) {

    private val mutex = Mutex()
    private val waitingHigh = AtomicInteger(0)
    private var tokens = BUCKET_CAPACITY
    private var lastRefill: TimeMark = timeSource.markNow()
    private var blockedUntil: TimeMark? = null
    private var consecutiveLimits = 0

    /** Runs [block], the HTTP call, when it's its turn. Throws [DomainError.RateLimited] while blocked. */
    suspend fun run(priority: AniListPriority, block: suspend () -> HttpResponse): HttpResponse {
        failIfBlocked()
        return when (priority) {
            AniListPriority.HIGH -> runHigh(block)
            AniListPriority.LOW -> runLow(block)
        }
    }

    private suspend fun runHigh(block: suspend () -> HttpResponse): HttpResponse {
        waitingHigh.incrementAndGet()
        try {
            return mutex.withLock { execute(block) }
        } finally {
            waitingHigh.decrementAndGet()
        }
    }

    private suspend fun runLow(block: suspend () -> HttpResponse): HttpResponse {
        while (true) {
            while (waitingHigh.get() > 0) delay(YIELD_INTERVAL)
            val response = mutex.withLock {
                if (waitingHigh.get() > 0) null else execute(block)
            }
            if (response != null) return response
        }
    }

    private suspend fun execute(block: suspend () -> HttpResponse): HttpResponse {
        failIfBlocked()
        return send(block, mayRetry = true)
    }

    private suspend fun send(block: suspend () -> HttpResponse, mayRetry: Boolean): HttpResponse {
        awaitToken()
        val response = try {
            block()
        } catch (e: ClientRequestException) {
            if (e.response.status != HttpStatusCode.TooManyRequests) throw e
            return onRateLimited(e.response, block, mayRetry)
        }
        if (response.headers[REMAINING_HEADER]?.toIntOrNull() == 0) {
            blockedUntil = timeSource.markNow() + INITIAL_BACKOFF
        }
        consecutiveLimits = 0
        return response
    }

    private suspend fun onRateLimited(
        response: HttpResponse,
        block: suspend () -> HttpResponse,
        mayRetry: Boolean,
    ): HttpResponse {
        val retryAfter = response.headers[RETRY_AFTER_HEADER]?.toLongOrNull()?.seconds ?: DEFAULT_RETRY_AFTER
        consecutiveLimits++
        val backoff = minOf(MAX_BACKOFF, INITIAL_BACKOFF * (1 shl (consecutiveLimits - 1).coerceAtMost(MAX_DOUBLINGS)))
        val wait = maxOf(retryAfter, backoff)
        blockedUntil = timeSource.markNow() + wait
        if (!mayRetry || wait > INLINE_WAIT) throw DomainError.RateLimited
        delay(wait)
        blockedUntil = null
        return send(block, mayRetry = false)
    }

    private fun failIfBlocked() {
        val until = blockedUntil ?: return
        if (until.hasPassedNow()) blockedUntil = null else throw DomainError.RateLimited
    }

    private suspend fun awaitToken() {
        refill()
        if (tokens < 1.0) {
            delay((1.0 - tokens) * REFILL_INTERVAL)
            refill()
        }
        tokens = maxOf(0.0, tokens - 1.0)
    }

    private fun refill() {
        val elapsed: Duration = lastRefill.elapsedNow()
        lastRefill = timeSource.markNow()
        tokens = minOf(BUCKET_CAPACITY, tokens + elapsed / REFILL_INTERVAL)
    }

    private companion object {
        const val BUCKET_CAPACITY = 2.0
        const val MAX_DOUBLINGS = 4
        const val REMAINING_HEADER = "X-RateLimit-Remaining"
        const val RETRY_AFTER_HEADER = "Retry-After"
        val REFILL_INTERVAL = 2.seconds
        val INLINE_WAIT = 5.seconds
        val INITIAL_BACKOFF = 5.seconds
        val MAX_BACKOFF = 60.seconds
        val DEFAULT_RETRY_AFTER = 60.seconds
        val YIELD_INTERVAL = 100.milliseconds
    }
}
