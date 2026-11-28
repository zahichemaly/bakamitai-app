package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.data.local.AniListMatchEntity
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.AniListMatch
import com.zc.bakamitai.feature.anilist.domain.model.AniListTitles
import kotlin.time.Instant

fun AniListMatchEntity.toDomain(): AniListMatch = AniListMatch(
    slug = ShowSlug(slug),
    id = anilistId?.let(::AniListId),
    malId = malId,
    titles = AniListTitles(romaji = titleRomaji, english = titleEnglish, native = titleNative),
    score = score,
    resolvedAt = Instant.fromEpochMilliseconds(resolvedAt),
    retryAfter = retryAfter?.let(Instant::fromEpochMilliseconds),
)
