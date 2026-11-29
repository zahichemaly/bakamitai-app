package com.zc.bakamitai.feature.anilist.data.remote

/**
 * The GraphQL texts (docs/anilist-api.md §3), each verified against the live API on 2026-11-28: the details query
 * with 25 characters and both voice-actor lists, and the batched search with 10 aliases, are accepted. A batch costs
 * one rate-limit point per alias, which [AniListRateLimiter] charges.
 */
object AniListQueries {

    /** Characters per page, for the details query and every Cast page. */
    const val CHARACTER_PAGE_SIZE = 25

    /** Staff shown on the Cast & Staff tab. */
    const val STAFF_PAGE_SIZE = 10

    /** Candidates per search. */
    const val SEARCH_PER_PAGE = 10

    /** Candidates per title in a batched search. */
    const val BATCH_PER_PAGE = 5

    /** Titles per batched search request. */
    const val BATCH_SIZE = 10

    private const val PERSON = "id name { full native } image { large }"

    private const val CHARACTERS = """
        pageInfo { currentPage hasNextPage }
        edges {
          role
          node { $PERSON }
          japanese: voiceActors(language: JAPANESE) { $PERSON }
          english: voiceActors(language: ENGLISH) { $PERSON }
        }
    """

    private const val LIGHT_FIELDS =
        "id idMal title { romaji english native } synonyms format status season seasonYear startDate { year }"

    const val SEARCH = """
        query (${'$'}search: String!, ${'$'}perPage: Int!) {
          Page(page: 1, perPage: ${'$'}perPage) {
            media(search: ${'$'}search, type: ANIME, sort: [SEARCH_MATCH]) {
              id
              idMal
              title { romaji english native }
              synonyms
              format
              status
              season
              seasonYear
              startDate { year month day }
            }
          }
        }
    """

    const val MEDIA = """
        query (${'$'}id: Int!, ${'$'}characterPage: Int!, ${'$'}characterPerPage: Int!, ${'$'}staffPerPage: Int!) {
          Media(id: ${'$'}id, type: ANIME) {
            id
            siteUrl
            title { romaji english native }
            description(asHtml: false)
            format
            status
            episodes
            season
            seasonYear
            startDate { year month day }
            endDate { year month day }
            averageScore
            genres
            studios(isMain: true) { nodes { id name } }
            nextAiringEpisode { episode airingAt }
            staff(sort: [RELEVANCE, ID], page: 1, perPage: ${'$'}staffPerPage) {
              edges { role node { $PERSON } }
            }
            characters(sort: [ROLE, RELEVANCE, ID], page: ${'$'}characterPage, perPage: ${'$'}characterPerPage) {
              $CHARACTERS
            }
          }
        }
    """

    const val CAST_PAGE = """
        query (${'$'}id: Int!, ${'$'}page: Int!, ${'$'}perPage: Int!) {
          Media(id: ${'$'}id, type: ANIME) {
            characters(sort: [ROLE, RELEVANCE, ID], page: ${'$'}page, perPage: ${'$'}perPage) {
              $CHARACTERS
            }
          }
        }
    """

    /** The variable of the [index]th title of a batched search. */
    fun batchVariable(index: Int): String = "s$index"

    /** The alias of the [index]th title's result in a batched search. */
    fun batchAlias(index: Int): String = "r$index"

    /** The batched search for [count] titles: one aliased `Page` per title, one variable each. */
    fun batchSearch(count: Int): String {
        val variables = (0 until count).joinToString(", ") { index -> "$" + batchVariable(index) + ": String!" }
        val pages = (0 until count).joinToString("\n") { index ->
            "  ${batchAlias(index)}: Page(page: 1, perPage: $BATCH_PER_PAGE) " +
                "{ media(search: $" + batchVariable(index) + ", type: ANIME, sort: [SEARCH_MATCH]) { ...Light } }"
        }
        return "query ($variables) {\n$pages\n}\nfragment Light on Media { $LIGHT_FIELDS }"
    }
}
