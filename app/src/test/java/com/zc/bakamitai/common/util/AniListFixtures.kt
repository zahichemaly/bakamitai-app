package com.zc.bakamitai.common.util

/**
 * AniList responses in `src/test/resources/anilist/`. The `*_LIVE` ones and the three error bodies were captured
 * from `graphql.anilist.co` on 2026-11-28 and trimmed (fewer synonyms, staff and characters); the others are
 * hand-written edge cases in the same shape (nulls, unknown enums, duplicates) that a live call rarely shows.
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

    /** Live: the Re:Zero franchise for "Re:Zero kara Hajimeru Isekai Seikatsu" (7 entries, seasons 1 to 5). */
    const val SEARCH_RE_ZERO_LIVE = "search_re_zero_live.json"

    /** Live: `r0` Frieren (2 candidates); `r1` and `r2` have none (an empty list: AniList never sent `null`). */
    const val SEARCH_BATCH_LIVE = "search_batch_live.json"

    /** Live: Re:Zero season 3, finished; `<br>` and `<i>` in the description. */
    const val MEDIA_LIVE_FINISHED = "media_live_finished.json"

    /** Live: One Piece, releasing, `episodes` null, `nextAiringEpisode` set, several actors per language. */
    const val MEDIA_LIVE_AIRING = "media_live_airing.json"

    /** Live: page 2 of One Piece's characters, `hasNextPage: true`. */
    const val CAST_PAGE_LIVE = "cast_page_live.json"

    /** Live: the body of a `429` (sent with `Retry-After: 59` and `X-RateLimit-Remaining: 0`). */
    const val ERROR_RATE_LIMITED_429 = "error_rate_limited_429.json"

    fun read(name: String): String {
        val url = requireNotNull(javaClass.classLoader?.getResource("anilist/$name")) {
            "Missing fixture anilist/$name"
        }
        return url.readText()
    }
}
