package com.zc.bakamitai.feature.details.presentation.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AniListSynopsisMapperTest {

    @Test
    fun `the live Re Zero description becomes plain paragraphs`() {
        val live = "A year has passed.<br><br>\n(Source: Crunchyroll) <br><br>\n\n<i>Note: The first episode has an " +
            "extended runtime.</i>"

        assertEquals(
            "A year has passed.\n\n(Source: Crunchyroll)\n\nNote: The first episode has an extended runtime.",
            live.toPlainSynopsis(),
        )
    }

    @Test
    fun `tags are dropped and entities decoded`() {
        assertEquals(
            "Tom & Jerry's \"chase\" <3",
            "<b>Tom</b> &amp; Jerry&#039;s &quot;chase&quot; &lt;3".toPlainSynopsis(),
        )
    }

    @Test
    fun `self-closing and upper-case line breaks count`() {
        assertEquals("One\nTwo\nThree", "One<br/>Two<BR />Three".toPlainSynopsis())
    }

    @Test
    fun `markup alone is no synopsis`() {
        assertNull("<br><br> <i></i>".toPlainSynopsis())
    }
}
