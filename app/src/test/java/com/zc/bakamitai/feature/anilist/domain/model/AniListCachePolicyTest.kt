package com.zc.bakamitai.feature.anilist.domain.model

import com.zc.bakamitai.feature.anilist.domain.AniListTestData.NOW
import com.zc.bakamitai.feature.anilist.domain.AniListTestData.media
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

class AniListCachePolicyTest {

    private fun needs(entry: AniListEntry, force: Boolean = false) = AniListCachePolicy.needsRefresh(entry, NOW, force)

    private fun matched(status: MediaStatus?, age: Duration) =
        AniListEntry.Matched(media(status = status, fetchedAt = NOW - age))

    @Test
    fun `an unknown or pending show needs a refresh`() {
        assertTrue(needs(AniListEntry.Unknown))
        assertTrue(needs(AniListEntry.Pending(AniListId(1))))
    }

    @Test
    fun `a finished show is fresh for a week`() {
        assertFalse(needs(matched(MediaStatus.FINISHED, 6.days)))
        assertTrue(needs(matched(MediaStatus.FINISHED, 7.days)))
        assertFalse(needs(matched(MediaStatus.CANCELLED, 2.days)))
    }

    @Test
    fun `a show that is still airing is fresh for a day`() {
        assertFalse(needs(matched(MediaStatus.RELEASING, 23.hours)))
        assertTrue(needs(matched(MediaStatus.RELEASING, 1.days)))
        assertTrue(needs(matched(MediaStatus.NOT_YET_RELEASED, 2.days)))
        assertTrue(needs(matched(MediaStatus.HIATUS, 2.days)))
    }

    @Test
    fun `an unknown status is treated as finished`() {
        assertFalse(needs(matched(null, 2.days)))
    }

    @Test
    fun `a forced refresh ignores the TTL but not the one minute cooldown`() {
        assertTrue(needs(matched(MediaStatus.FINISHED, 2.days), force = true))
        assertFalse(needs(matched(MediaStatus.FINISHED, 59.seconds), force = true))
    }

    @Test
    fun `a miss waits for its retry time unless forced`() {
        val miss = AniListEntry.NoMatch(checkedAt = NOW - 1.days, retryAfter = NOW + 6.days)

        assertFalse(needs(miss))
        assertTrue(needs(miss, force = true))
        assertTrue(needs(miss.copy(retryAfter = NOW)))
    }

    @Test
    fun `the TTLs are the planned ones`() {
        assertEquals(7.days, AniListCachePolicy.DETAILS_TTL)
        assertEquals(1.days, AniListCachePolicy.AIRING_TTL)
        assertEquals(7.days, AniListCachePolicy.NO_MATCH_TTL)
    }
}
