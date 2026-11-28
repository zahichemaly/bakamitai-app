package com.zc.bakamitai.common.domain.model

/**
 * The titles to show instead of SubsPlease's (docs/9-anilist.md §4.7). [titles] holds AniList's English title for
 * every matched show that has one, and only while the English titles setting is on ([isEnabled]); otherwise it is
 * empty, so a screen that asks gets its own title back.
 */
data class TitleOverrides(
    val isEnabled: Boolean = false,
    val titles: Map<ShowSlug, String> = emptyMap(),
) {

    /** The title to display for [slug]: the English one when there is one, else [fallback]. */
    fun titleFor(slug: ShowSlug, fallback: String): String = titles[slug] ?: fallback

    /** [show] with the title to display; every other field is unchanged. */
    fun apply(show: Show): Show = show.copy(title = titleFor(show.slug, show.title))
}
