package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.feature.anilist.data.dto.CharacterConnectionDTO
import com.zc.bakamitai.feature.anilist.data.dto.MediaDTO
import com.zc.bakamitai.feature.anilist.data.local.AniListCastPageEntity
import com.zc.bakamitai.feature.anilist.data.local.AniListMediaEntity
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/**
 * The cached row of a details response: the DTO without its characters, as JSON. The one DTO to entity direction:
 * the repository holds the DTO, and domain models can't be serialized (docs/9-anilist.md §5.2).
 */
fun MediaDTO.toEntity(json: Json, fetchedAt: Instant): AniListMediaEntity = AniListMediaEntity(
    id = id,
    fetchedAt = fetchedAt.toEpochMilliseconds(),
    payload = json.encodeToString(MediaDTO.serializer(), copy(characters = null)),
)

/** The cached row of one page of characters. */
fun CharacterConnectionDTO.toEntity(json: Json, mediaId: Int, page: Int, fetchedAt: Instant): AniListCastPageEntity =
    AniListCastPageEntity(
        mediaId = mediaId,
        page = page,
        hasNextPage = pageInfo?.hasNextPage ?: false,
        fetchedAt = fetchedAt.toEpochMilliseconds(),
        payload = json.encodeToString(CharacterConnectionDTO.serializer(), this),
    )
