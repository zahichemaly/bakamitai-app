package com.zc.bakamitai.feature.anilist.data.remote

import com.zc.bakamitai.common.domain.model.DomainError
import com.zc.bakamitai.feature.anilist.data.remote.AniListPriority.HIGH
import com.zc.bakamitai.feature.anilist.data.remote.AniListPriority.LOW
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AniListRateLimiterTest {

    private class Reply(
        val status: HttpStatusCode = HttpStatusCode.OK,
        val headers: List<Pair<String, String>> = emptyList(),
    )

    /** What the server saw: the path and the virtual time (ms) of each request. */
    private val seen = mutableListOf<Pair<String, Long>>()
    private val replies = ArrayDeque<Reply>()
    private var gate: CompletableDeferred<Unit>? = null

    private fun TestScope.client(): HttpClient = mockAniListClient { request ->
        seen += request.url.encodedPath to testScheduler.currentTime
        if (request.url.encodedPath == "/first") gate?.await()
        val reply = replies.removeFirstOrNull() ?: Reply()
        aniListResponse("{}", reply.status, *reply.headers.toTypedArray())
    }

    private suspend fun AniListRateLimiter.call(
        client: HttpClient,
        priority: AniListPriority,
        path: String = "/x",
        cost: Int = 1,
    ): HttpResponse = run(priority, cost) { client.get("https://anilist.test$path") }

    @Test
    fun `a list batch spends one point per title and waits for the window once the budget is used`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        val client = client()

        // 30 points a minute; a LOW batch of 10 needs 10 plus the 4 kept for Details.
        repeat(3) { limiter.call(client, LOW, "/b$it", cost = 10) }

        assertEquals(listOf(0L, 0L, 60_000L), seen.map { it.second })
    }

    @Test
    fun `a high priority call spends the points a list pass leaves`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        val client = client()
        repeat(2) { limiter.call(client, LOW, "/b$it", cost = 10) }

        repeat(4) { limiter.call(client, HIGH, "/h$it") }

        assertEquals(List(6) { 0L }, seen.map { it.second })
    }

    @Test
    fun `a high priority call that would wait more than five seconds for points fails at once`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        val client = client()
        repeat(30) { limiter.call(client, HIGH, "/h$it") }

        assertEquals(DomainError.RateLimited, assertFailsWith<DomainError> { limiter.call(client, HIGH) })
        assertEquals(30, seen.size)

        advanceTimeBy(60_001)
        assertEquals(HttpStatusCode.OK, limiter.call(client, HIGH).status)
    }

    @Test
    fun `a high priority call goes before a low one that is already waiting`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        val client = client()
        gate = CompletableDeferred()
        val first = launch { limiter.call(client, HIGH, "/first") }
        runCurrent()
        val low = launch { limiter.call(client, LOW, "/low") }
        runCurrent()
        val high = launch { limiter.call(client, HIGH, "/high") }
        runCurrent()

        gate?.complete(Unit)
        advanceUntilIdle()
        // The mock engine answers on its own thread: wait for the calls themselves, not only for virtual time.
        joinAll(first, low, high)

        assertEquals(listOf("/first", "/high", "/low"), seen.map { it.first })
        assertTrue(first.isCompleted && low.isCompleted && high.isCompleted)
    }

    @Test
    fun `requests are serialized in the order they arrive`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        val client = client()

        val calls = (1..3).map { async { limiter.call(client, HIGH, "/n$it") } }
        advanceUntilIdle()
        calls.forEach { it.await() }

        assertEquals(listOf("/n1", "/n2", "/n3"), seen.map { it.first })
    }

    @Test
    fun `a short Retry-After is waited out and the call is retried once`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        replies += Reply(HttpStatusCode.TooManyRequests, listOf("Retry-After" to "3"))

        val response = limiter.call(client(), HIGH)

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(listOf(0L, 5_000L), seen.map { it.second })
    }

    @Test
    fun `a long Retry-After fails at once and blocks every later call without a request`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        val client = client()
        replies += Reply(HttpStatusCode.TooManyRequests, listOf("Retry-After" to "30"))

        assertEquals(DomainError.RateLimited, assertFailsWith<DomainError> { limiter.call(client, HIGH) })
        assertEquals(DomainError.RateLimited, assertFailsWith<DomainError> { limiter.call(client, LOW) })
        assertEquals(1, seen.size)

        advanceTimeBy(30_001)
        assertEquals(HttpStatusCode.OK, limiter.call(client, HIGH).status)
        assertEquals(2, seen.size)
    }

    @Test
    fun `the back-off doubles with each limit and resets on a success`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        val client = client()
        repeat(2) { replies += Reply(HttpStatusCode.TooManyRequests, listOf("Retry-After" to "1")) }

        // 429 at 0 s, inline retry at 5 s gets 429 again: blocked for 10 s, until 15 s.
        assertFailsWith<DomainError> { limiter.call(client, HIGH) }
        assertEquals(listOf(0L, 5_000L), seen.map { it.second })

        advanceTimeBy(9_000)
        assertFailsWith<DomainError> { limiter.call(client, HIGH) }
        assertEquals(2, seen.size)

        advanceTimeBy(1_001)
        assertEquals(HttpStatusCode.OK, limiter.call(client, HIGH).status)

        // The success reset the count: one 429 again waits 5 s (not 20 s) and the retry succeeds.
        replies += Reply(HttpStatusCode.TooManyRequests, listOf("Retry-After" to "1"))
        assertEquals(HttpStatusCode.OK, limiter.call(client, HIGH).status)
    }

    @Test
    fun `the server's remaining count wins over the local one`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        val client = client()
        replies += Reply(HttpStatusCode.OK, listOf("X-RateLimit-Remaining" to "0"))

        limiter.call(client, HIGH)
        assertFailsWith<DomainError> { limiter.call(client, HIGH) }
        assertEquals(1, seen.size)

        advanceTimeBy(60_001)
        limiter.call(client, HIGH)
        assertEquals(2, seen.size)
    }

    @Test
    fun `a cancelled caller frees the limiter for the next one`() = runTest {
        val limiter = AniListRateLimiter(testScheduler.timeSource)
        val client = client()
        gate = CompletableDeferred()
        val first = launch { limiter.call(client, HIGH, "/first") }
        runCurrent()

        first.cancel()
        runCurrent()
        val second = limiter.call(client, HIGH, "/second")

        assertEquals(HttpStatusCode.OK, second.status)
    }
}
