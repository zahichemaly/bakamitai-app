package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.feature.anilist.data.dto.FuzzyDateDTO
import com.zc.bakamitai.feature.anilist.data.dto.MediaDTO
import com.zc.bakamitai.feature.anilist.data.dto.MediaTitleDTO
import com.zc.bakamitai.feature.anilist.data.dto.NextAiringEpisodeDTO
import com.zc.bakamitai.feature.anilist.data.dto.StaffEdgeDTO
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.AniListMedia
import com.zc.bakamitai.feature.anilist.domain.model.AniListTitles
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import com.zc.bakamitai.feature.anilist.domain.model.MediaSeason
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus
import com.zc.bakamitai.feature.anilist.domain.model.NextAiringEpisode
import com.zc.bakamitai.feature.anilist.domain.model.PartialDate
import com.zc.bakamitai.feature.anilist.domain.model.StaffMember
import kotlin.time.Instant

/**
 * [MediaDTO] to the domain model. A value of an enum the app doesn't know becomes `null`, a blank text `null`; the
 * synopsis keeps its markup (the presentation mapper cleans it).
 */
fun MediaDTO.toDomain(fetchedAt: Instant, firstCastPage: CastPage): AniListMedia = AniListMedia(
    id = AniListId(id),
    titles = title.toDomain(),
    synopsis = description?.takeIf { it.isNotBlank() },
    format = format.toEnumOrNull<MediaFormat>(),
    status = status.toEnumOrNull<MediaStatus>(),
    episodes = episodes,
    season = season.toEnumOrNull<MediaSeason>(),
    seasonYear = seasonYear,
    startDate = startDate.toDomain(),
    endDate = endDate.toDomain(),
    averageScore = averageScore,
    genres = genres.orEmpty().filter { it.isNotBlank() },
    studios = studios?.nodes.orEmpty().mapNotNull { it.name?.takeIf(String::isNotBlank) },
    nextAiring = nextAiringEpisode.toDomain(),
    staff = staff?.edges.orEmpty().mapNotNull { it.toDomain() },
    firstCastPage = firstCastPage,
    siteUrl = siteUrl?.takeIf { it.isNotBlank() },
    fetchedAt = fetchedAt,
)

fun MediaTitleDTO?.toDomain(): AniListTitles = AniListTitles(
    romaji = this?.romaji?.takeIf { it.isNotBlank() },
    english = this?.english?.takeIf { it.isNotBlank() },
    native = this?.native?.takeIf { it.isNotBlank() },
)

/** The enum constant named like this text, or `null` for no text or a name the app doesn't know. */
inline fun <reified E : Enum<E>> String?.toEnumOrNull(): E? =
    this?.let { name -> enumValues<E>().firstOrNull { it.name == name } }

private fun FuzzyDateDTO?.toDomain(): PartialDate? =
    this?.takeIf { year != null || month != null || day != null }?.let { PartialDate(it.year, it.month, it.day) }

private fun NextAiringEpisodeDTO?.toDomain(): NextAiringEpisode? {
    val episode = this?.episode
    val airingAt = this?.airingAt
    return if (episode != null && airingAt != null) {
        NextAiringEpisode(episode, Instant.fromEpochSeconds(airingAt))
    } else {
        null
    }
}

private fun StaffEdgeDTO.toDomain(): StaffMember? {
    val person = node ?: return null
    val name = person.name?.full?.takeIf { it.isNotBlank() } ?: person.name?.native?.takeIf { it.isNotBlank() }
    return name?.let {
        StaffMember(
            id = person.id,
            name = it,
            imageUrl = person.image?.large?.takeIf { url -> url.isNotBlank() },
            role = role?.takeIf { text -> text.isNotBlank() },
        )
    }
}
