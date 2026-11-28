package com.zc.bakamitai.feature.anilist.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * The three AniList tables in memory. The `@Transaction` functions ([upsertMatches], [saveMedia]) are the real ones,
 * inherited from [AniListDao]. `SQLiteException` can't be built in JVM tests (android.jar stubs), so storage
 * failures are covered by the instrumented tests.
 */
class FakeAniListDao : AniListDao() {

    val matches = MutableStateFlow<Map<String, AniListMatchEntity>>(emptyMap())
    val media = MutableStateFlow<Map<Int, AniListMediaEntity>>(emptyMap())
    val castPages = MutableStateFlow<Map<Pair<Int, Int>, AniListCastPageEntity>>(emptyMap())

    override fun observeMatch(slug: String): Flow<AniListMatchEntity?> = matches.map { it[slug] }

    override suspend fun getMatch(slug: String): AniListMatchEntity? = matches.value[slug]

    override fun observeMedia(id: Int): Flow<AniListMediaEntity?> = media.map { it[id] }

    override suspend fun getMedia(id: Int): AniListMediaEntity? = media.value[id]

    override fun observeCastPage(mediaId: Int, page: Int): Flow<AniListCastPageEntity?> =
        castPages.map { it[mediaId to page] }

    override suspend fun getCastPage(mediaId: Int, page: Int): AniListCastPageEntity? =
        castPages.value[mediaId to page]

    override fun observeTitleRows(): Flow<List<AniListTitleRow>> = matches.map { it.toTitleRows() }

    override suspend fun getTitleRows(): List<AniListTitleRow> = matches.value.toTitleRows()

    override suspend fun getMatchesChunk(slugs: List<String>): List<AniListMatchEntity> =
        matches.value.filterKeys { it in slugs }.values.toList()

    override suspend fun upsertMatch(entity: AniListMatchEntity) {
        matches.update { it + (entity.slug to entity) }
    }

    override suspend fun upsertMatchRows(entities: List<AniListMatchEntity>) {
        matches.update { rows -> rows + entities.associateBy { it.slug } }
    }

    override suspend fun upsertMedia(entity: AniListMediaEntity) {
        media.update { it + (entity.id to entity) }
    }

    override suspend fun saveCastPage(entity: AniListCastPageEntity) {
        castPages.update { it + ((entity.mediaId to entity.page) to entity) }
    }

    override suspend fun deleteCastPages(mediaId: Int) {
        castPages.update { rows -> rows.filterKeys { (id, _) -> id != mediaId } }
    }

    private fun Map<String, AniListMatchEntity>.toTitleRows(): List<AniListTitleRow> =
        values.mapNotNull { row -> row.titleEnglish?.takeIf { it.isNotEmpty() }?.let { AniListTitleRow(row.slug, it) } }
}
