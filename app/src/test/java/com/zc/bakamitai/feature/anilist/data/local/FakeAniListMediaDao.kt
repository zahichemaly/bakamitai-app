package com.zc.bakamitai.feature.anilist.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** `anilist_media` and `anilist_cast_page` in memory; match rows go to [matchDao]. [saveMedia] is the real one. */
class FakeAniListMediaDao(private val matchDao: FakeAniListMatchDao) : AniListMediaDao() {

    val media = MutableStateFlow<Map<Int, AniListMediaEntity>>(emptyMap())
    val castPages = MutableStateFlow<Map<Pair<Int, Int>, AniListCastPageEntity>>(emptyMap())

    override fun observeMedia(id: Int): Flow<AniListMediaEntity?> = media.map { it[id] }

    override suspend fun getMedia(id: Int): AniListMediaEntity? = media.value[id]

    override fun observeCastPage(mediaId: Int, page: Int): Flow<AniListCastPageEntity?> =
        castPages.map { it[mediaId to page] }

    override suspend fun getCastPage(mediaId: Int, page: Int): AniListCastPageEntity? = castPages.value[mediaId to page]

    override suspend fun upsertMedia(entity: AniListMediaEntity) {
        media.update { it + (entity.id to entity) }
    }

    override suspend fun upsertMatch(entity: AniListMatchEntity) {
        matchDao.upsertMatch(entity)
    }

    override suspend fun saveCastPage(entity: AniListCastPageEntity) {
        castPages.update { it + ((entity.mediaId to entity.page) to entity) }
    }

    override suspend fun deleteCastPages(mediaId: Int) {
        castPages.update { rows -> rows.filterKeys { (id, _) -> id != mediaId } }
    }
}
