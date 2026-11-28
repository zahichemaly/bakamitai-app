package com.zc.bakamitai.feature.anilist.data.mapper

import com.zc.bakamitai.common.data.network.appJson
import com.zc.bakamitai.common.util.AniListFixtures
import com.zc.bakamitai.feature.anilist.data.dto.CastDataDTO
import com.zc.bakamitai.feature.anilist.data.dto.CharacterConnectionDTO
import com.zc.bakamitai.feature.anilist.data.dto.GraphQlResponseDTO
import com.zc.bakamitai.feature.anilist.data.dto.MediaDTO
import com.zc.bakamitai.feature.anilist.data.dto.MediaDataDTO
import com.zc.bakamitai.feature.anilist.data.dto.SearchDataDTO
import com.zc.bakamitai.feature.anilist.data.dto.SearchMediaDTO

/** Decodes a fixture the way the service does: the envelope, then the `data`. */
object AniListDecoding {

    fun media(fixture: String): MediaDTO = appJson.decodeFromString(
        GraphQlResponseDTO.serializer(MediaDataDTO.serializer()),
        AniListFixtures.read(fixture),
    ).data?.media ?: error("no Media in $fixture")

    fun characters(fixture: String): CharacterConnectionDTO = appJson.decodeFromString(
        GraphQlResponseDTO.serializer(CastDataDTO.serializer()),
        AniListFixtures.read(fixture),
    ).data?.media?.characters ?: error("no characters in $fixture")

    fun search(fixture: String): List<SearchMediaDTO> = appJson.decodeFromString(
        GraphQlResponseDTO.serializer(SearchDataDTO.serializer()),
        AniListFixtures.read(fixture),
    ).data?.page?.media.orEmpty()
}
