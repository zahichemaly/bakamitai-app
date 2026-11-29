package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.feature.anilist.data.local.AniListMatchEntity
import com.zc.bakamitai.feature.anilist.domain.model.AniListCachePolicy
import com.zc.bakamitai.feature.anilist.domain.model.AniListTitles
import com.zc.bakamitai.feature.anilist.domain.model.MatchResult
import kotlin.time.Instant

/**
 * The row for one matching outcome at [now]: an accepted candidate keeps its ids and titles for good; a miss has no
 * id and may be searched again after [AniListCachePolicy.NO_MATCH_TTL].
 */
fun MatchResult.toEntity(now: Instant): AniListMatchEntity = AniListMatchEntity(
    slug = slug.value,
    anilistId = candidate?.id?.value,
    malId = candidate?.malId,
    titleRomaji = candidate?.titles?.romaji,
    titleEnglish = candidate?.titles?.english,
    titleNative = candidate?.titles?.native,
    score = score,
    resolvedAt = now.toEpochMilliseconds(),
    retryAfter = if (candidate == null) (now + AniListCachePolicy.NO_MATCH_TTL).toEpochMilliseconds() else null,
)

/** This row with the titles a details response brought. */
fun AniListMatchEntity.withTitles(titles: AniListTitles): AniListMatchEntity = copy(
    titleRomaji = titles.romaji,
    titleEnglish = titles.english,
    titleNative = titles.native,
)
