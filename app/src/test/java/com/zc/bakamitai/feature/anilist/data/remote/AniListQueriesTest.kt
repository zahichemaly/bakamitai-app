package com.zc.bakamitai.feature.anilist.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AniListQueriesTest {

    @Test
    fun `a batch declares one variable and one alias per title`() {
        val query = AniListQueries.batchSearch(3)

        assertTrue(query.startsWith("query (\$s0: String!, \$s1: String!, \$s2: String!) {"))
        assertTrue("r0: Page(page: 1, perPage: 5) { media(search: \$s0," in query)
        assertTrue("r2: Page(page: 1, perPage: 5) { media(search: \$s2," in query)
        assertTrue("fragment Light on Media {" in query)
        assertEquals(3, Regex("\\.\\.\\.Light").findAll(query).count())
    }

    @Test
    fun `the details query selects both voice actor languages`() {
        assertTrue("japanese: voiceActors(language: JAPANESE)" in AniListQueries.MEDIA)
        assertTrue("english: voiceActors(language: ENGLISH)" in AniListQueries.MEDIA)
        assertTrue("\$characterPerPage" in AniListQueries.MEDIA)
    }
}
