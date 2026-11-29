package com.zc.bakamitai.feature.anilist.domain

import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.AniListMedia
import com.zc.bakamitai.feature.anilist.domain.model.AniListTitles
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.model.MatchCandidate
import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import com.zc.bakamitai.feature.anilist.domain.model.MediaSeason
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus
import kotlin.time.Instant

/** Sample AniList data. A candidate's titles carry the season marker AniList's own titles do. */
object AniListTestData {

    val NOW = Instant.parse("2026-11-28T12:00:00Z")

    fun candidate(
        id: Int,
        romaji: String,
        english: String? = null,
        format: MediaFormat? = MediaFormat.TV,
        status: MediaStatus? = MediaStatus.FINISHED,
        seasonYear: Int? = null,
        startYear: Int? = seasonYear,
        synonyms: List<String> = emptyList(),
    ) = MatchCandidate(
        id = AniListId(id),
        malId = id + MAL_OFFSET,
        titles = AniListTitles(romaji = romaji, english = english, native = null),
        synonyms = synonyms,
        format = format,
        status = status,
        season = MediaSeason.FALL,
        seasonYear = seasonYear,
        startYear = startYear,
    )

    /** The Re:Zero franchise as AniList returns it: three seasons, a movie and an OVA. */
    val reZero = listOf(
        candidate(21355, "Re:Zero kara Hajimeru Isekai Seikatsu", seasonYear = 2016),
        candidate(108632, "Re:Zero kara Hajimeru Isekai Seikatsu 2nd Season", seasonYear = 2020),
        candidate(
            163134,
            "Re:Zero kara Hajimeru Isekai Seikatsu 3rd Season",
            status = MediaStatus.RELEASING,
            seasonYear = 2024,
        ),
        candidate(
            21558,
            "Re:Zero kara Hajimeru Isekai Seikatsu: Memory Snow",
            format = MediaFormat.MOVIE,
            seasonYear = 2018,
        ),
        candidate(21917, "Re:Zero kara Hajimeru Isekai Seikatsu: Hyouketsu no Kizuna", format = MediaFormat.OVA),
    )

    fun media(
        id: Int = 154587,
        status: MediaStatus? = MediaStatus.FINISHED,
        fetchedAt: Instant = NOW,
        english: String? = "Frieren: Beyond Journey's End",
    ) = AniListMedia(
        id = AniListId(id),
        titles = AniListTitles("Sousou no Frieren", english, "葬送のフリーレン"),
        synopsis = "The party defeated the Demon King.",
        format = MediaFormat.TV,
        status = status,
        episodes = 28,
        season = MediaSeason.FALL,
        seasonYear = 2023,
        startDate = null,
        endDate = null,
        averageScore = 91,
        genres = listOf("Adventure", "Drama"),
        studios = listOf("MADHOUSE"),
        nextAiring = null,
        staff = emptyList(),
        firstCastPage = CastPage(emptyList(), page = 1, hasNextPage = false),
        siteUrl = "https://anilist.co/anime/$id",
        fetchedAt = fetchedAt,
    )

    private const val MAL_OFFSET = 1000
}
