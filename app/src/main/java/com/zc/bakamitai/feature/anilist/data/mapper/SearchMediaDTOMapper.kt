package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.feature.anilist.data.dto.SearchMediaDTO
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.MatchCandidate
import com.zc.bakamitai.feature.anilist.domain.model.MediaFormat
import com.zc.bakamitai.feature.anilist.domain.model.MediaSeason
import com.zc.bakamitai.feature.anilist.domain.model.MediaStatus

/** A search result for the matcher; unknown enum values are `null`. */
fun SearchMediaDTO.toDomain(): MatchCandidate = MatchCandidate(
    id = AniListId(id),
    malId = idMal,
    titles = title.toDomain(),
    synonyms = synonyms.orEmpty().filter { it.isNotBlank() },
    format = format.toEnumOrNull<MediaFormat>(),
    status = status.toEnumOrNull<MediaStatus>(),
    season = season.toEnumOrNull<MediaSeason>(),
    seasonYear = seasonYear,
    startYear = startDate?.year,
)
