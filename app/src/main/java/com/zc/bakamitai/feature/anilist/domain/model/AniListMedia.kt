package com.zc.bakamitai.feature.anilist.domain.model

import kotlin.time.Instant

/**
 * What AniList knows about one show (docs/anilist-api.md §3.2).
 *
 * @property synopsis AniList's description with its HTML-like markup still in; the presentation mapper cleans it.
 * @property averageScore 0 to 100.
 * @property firstCastPage the first page of characters, which came with the details.
 * @property fetchedAt when the details were fetched, which the cache policy ages.
 */
data class AniListMedia(
    val id: AniListId,
    val titles: AniListTitles,
    val synopsis: String?,
    val format: MediaFormat?,
    val status: MediaStatus?,
    val episodes: Int?,
    val season: MediaSeason?,
    val seasonYear: Int?,
    val startDate: PartialDate?,
    val endDate: PartialDate?,
    val averageScore: Int?,
    val genres: List<String>,
    val studios: List<String>,
    val nextAiring: NextAiringEpisode?,
    val staff: List<StaffMember>,
    val firstCastPage: CastPage,
    val siteUrl: String?,
    val fetchedAt: Instant,
)
