package com.zc.bakamitai.feature.anilist.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * `anilist_match` in memory. `SQLiteException` can't be built in JVM tests (android.jar stubs), so storage failures
 * are covered by the instrumented tests.
 */
class FakeAniListMatchDao : AniListMatchDao() {

    val matches = MutableStateFlow<Map<String, AniListMatchEntity>>(emptyMap())

    override fun observeMatch(slug: String): Flow<AniListMatchEntity?> = matches.map { it[slug] }

    override suspend fun getMatch(slug: String): AniListMatchEntity? = matches.value[slug]

    override fun observeTitleRows(): Flow<List<AniListTitleRow>> = matches.map { it.toTitleRows() }

    override suspend fun getTitleRows(): List<AniListTitleRow> = matches.value.toTitleRows()

    override suspend fun getMatchesChunk(slugs: List<String>): List<AniListMatchEntity> =
        matches.value.filterKeys { it in slugs }.values.toList()

    override suspend fun upsertMatch(entity: AniListMatchEntity) {
        matches.update { it + (entity.slug to entity) }
    }

    override suspend fun upsertMatches(entities: List<AniListMatchEntity>) {
        matches.update { rows -> rows + entities.associateBy { it.slug } }
    }

    private fun Map<String, AniListMatchEntity>.toTitleRows(): List<AniListTitleRow> =
        values.mapNotNull { row -> row.titleEnglish?.takeIf { it.isNotEmpty() }?.let { AniListTitleRow(row.slug, it) } }
}
