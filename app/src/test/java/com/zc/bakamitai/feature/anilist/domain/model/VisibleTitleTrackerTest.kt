package com.zc.bakamitai.feature.anilist.domain.model

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.NOW
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class VisibleTitleTrackerTest {

    private val tracker = VisibleTitleTracker()
    private val a = ShowSlug("a")
    private val b = ShowSlug("b")

    @Test
    fun `a slug being requested is not handed out twice`() = runTest {
        assertEquals(listOf(a, b), tracker.claim(listOf(a, b), NOW))
        assertEquals(emptyList(), tracker.claim(listOf(a), NOW))

        tracker.release(listOf(a))

        assertEquals(listOf(a), tracker.claim(listOf(a, b), NOW))
    }

    @Test
    fun `a failed slug is not handed out until its cooldown passes`() = runTest {
        tracker.markFailed(listOf(a), until = NOW + 60.seconds)

        assertEquals(listOf(b), tracker.claim(listOf(a, b), NOW + 59.seconds))
        assertEquals(listOf(a), tracker.claim(listOf(a), NOW + 60.seconds))
    }
}
