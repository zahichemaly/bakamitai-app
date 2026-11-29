package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.feature.anilist.data.local.AniListCastPageEntity
import com.zc.bakamitai.feature.anilist.data.local.AniListMatchEntity
import com.zc.bakamitai.feature.anilist.data.local.AniListMediaEntity
import com.zc.bakamitai.feature.anilist.domain.model.AniListCachePolicy
import com.zc.bakamitai.feature.anilist.domain.model.AniListEntry
import com.zc.bakamitai.feature.anilist.domain.model.AniListId
import com.zc.bakamitai.feature.anilist.domain.model.AniListMatch
import com.zc.bakamitai.feature.anilist.domain.model.AniListTitles
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/**
 * What the cache holds for one show: no row is [AniListEntry.Unknown], a row without an id a "no match", a matched
 * row without (decodable) details [AniListEntry.Pending], else [AniListEntry.Matched] with its first cast page.
 */
fun AniListMatchEntity?.toEntry(media: AniListMediaEntity?, page: AniListCastPageEntity?, json: Json): AniListEntry {
    val id = this?.anilistId
    return when {
        this == null -> AniListEntry.Unknown

        id == null -> toNoMatch()

        else -> {
            val firstPage = page?.toDomain(json) ?: CastPage(emptyList(), page = 1, hasNextPage = false)
            val details = media?.toDomain(json, firstPage)
            if (details != null) AniListEntry.Matched(details) else AniListEntry.Pending(AniListId(id))
        }
    }
}

private fun AniListMatchEntity.toNoMatch(): AniListEntry.NoMatch {
    val resolvedAt = Instant.fromEpochMilliseconds(resolvedAt)
    val retryAfter = retryAfter?.let(Instant::fromEpochMilliseconds) ?: (resolvedAt + AniListCachePolicy.NO_MATCH_TTL)
    return AniListEntry.NoMatch(checkedAt = resolvedAt, retryAfter = retryAfter)
}

fun AniListMatchEntity.toDomain(): AniListMatch = AniListMatch(
    slug = ShowSlug(slug),
    id = anilistId?.let(::AniListId),
    malId = malId,
    titles = AniListTitles(romaji = titleRomaji, english = titleEnglish, native = titleNative),
    score = score,
    resolvedAt = Instant.fromEpochMilliseconds(resolvedAt),
    retryAfter = retryAfter?.let(Instant::fromEpochMilliseconds),
)
