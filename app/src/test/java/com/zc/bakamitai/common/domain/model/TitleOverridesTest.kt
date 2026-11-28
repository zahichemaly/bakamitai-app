package com.zc.bakamitai.common.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class TitleOverridesTest {

    private val slug = ShowSlug("frieren")
    private val overrides = TitleOverrides(isEnabled = true, titles = mapOf(slug to "Frieren: Beyond Journey's End"))

    @Test
    fun `a matched show gets its English title`() {
        assertEquals("Frieren: Beyond Journey's End", overrides.titleFor(slug, "Sousou no Frieren"))
    }

    @Test
    fun `an unmatched show keeps its title`() {
        assertEquals("Other", overrides.titleFor(ShowSlug("other"), "Other"))
    }

    @Test
    fun `the default overrides change nothing`() {
        assertEquals("Sousou no Frieren", TitleOverrides().titleFor(slug, "Sousou no Frieren"))
    }

    @Test
    fun `apply replaces only the title`() {
        val show = Show(slug, "Sousou no Frieren", "https://img/frieren.jpg")

        assertEquals(show.copy(title = "Frieren: Beyond Journey's End"), overrides.apply(show))
    }
}
