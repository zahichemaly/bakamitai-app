package com.zc.bakamitai.common.util

/**
 * Hand-written AniList responses in `src/test/resources/anilist/`. **Not captured from the live API** (the sandbox
 * that wrote them could not reach anilist.co); replace them with trimmed real responses (docs/anilist-api.md).
 */
object AniListFixtures {

    /** Season 1, 2 and 3, a movie and an OVA of Re:Zero. */
    const val SEARCH_RE_ZERO = "search_re_zero.json"
    const val SEARCH_EMPTY = "search_empty.json"

    /** `r0` with one candidate, `r1` with none, `r2` `null`. */
    const val SEARCH_BATCH = "search_batch.json"

    /** Airing: no English title, `nextAiringEpisode` set, markup in the description, staff with a null image. */
    const val MEDIA_AIRING = "media_airing.json"
    const val MEDIA_FINISHED = "media_finished.json"
    const val MEDIA_PARTIAL_DATES = "media_partial_dates.json"
    const val MEDIA_NULLS = "media_nulls.json"
    const val MEDIA_UNKNOWN_ENUMS = "media_unknown_enums.json"

    /** `hasNextPage: true`, a character with no English actor, a duplicate character, a nameless one. */
    const val CAST_PAGE_1 = "cast_page_1.json"
    const val CAST_PAGE_2_LAST = "cast_page_2_last.json"
    const val ERROR_NOT_FOUND_404 = "error_not_found_404.json"
    const val ERROR_VALIDATION_400 = "error_validation_400.json"
    const val ERRORS_WITH_200 = "errors_with_200.json"

    fun read(name: String): String {
        val url = requireNotNull(javaClass.classLoader?.getResource("anilist/$name")) {
            "Missing fixture anilist/$name"
        }
        return url.readText()
    }
}
