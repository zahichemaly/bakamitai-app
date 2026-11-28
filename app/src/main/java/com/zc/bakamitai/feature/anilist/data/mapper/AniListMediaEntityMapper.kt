package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.feature.anilist.data.dto.CharacterConnectionDTO
import com.zc.bakamitai.feature.anilist.data.dto.MediaDTO
import com.zc.bakamitai.feature.anilist.data.local.AniListCastPageEntity
import com.zc.bakamitai.feature.anilist.data.local.AniListMediaEntity
import com.zc.bakamitai.feature.anilist.domain.model.AniListMedia
import com.zc.bakamitai.feature.anilist.domain.model.CastPage
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/** The cached details, or `null` when the payload no longer decodes (it then counts as a missing row). */
fun AniListMediaEntity.toDomain(json: Json, firstCastPage: CastPage): AniListMedia? =
    decodeOrNull { json.decodeFromString(MediaDTO.serializer(), payload) }
        ?.toDomain(Instant.fromEpochMilliseconds(fetchedAt), firstCastPage)

/** The cached page of characters, or `null` when the payload no longer decodes. */
fun AniListCastPageEntity.toDomain(json: Json): CastPage? =
    decodeOrNull { json.decodeFromString(CharacterConnectionDTO.serializer(), payload) }
        ?.toDomain(page)
        ?.copy(page = page, hasNextPage = hasNextPage)

@Suppress("SwallowedException") // A corrupt cache row is treated as missing and fetched again.
private inline fun <T> decodeOrNull(block: () -> T): T? = try {
    block()
} catch (e: SerializationException) {
    null
} catch (e: IllegalArgumentException) {
    null
}
