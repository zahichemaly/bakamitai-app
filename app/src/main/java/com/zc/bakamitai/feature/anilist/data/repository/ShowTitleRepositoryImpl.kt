package com.zc.bakamitai.feature.anilist.data.repository

import android.database.sqlite.SQLiteException
import com.zc.bakamitai.common.domain.model.ShowSlug
import com.zc.bakamitai.common.domain.repository.ShowTitleRepository
import com.zc.bakamitai.feature.anilist.data.local.AniListMatchDao
import com.zc.bakamitai.feature.anilist.data.local.AniListTitleRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * The cached English titles. Titles are cosmetic, so a disk failure (`SQLiteException`) gives an empty map, and
 * every screen shows its SubsPlease titles (the one deliberate exception to `best-practices` §4.3).
 */
@Single
class ShowTitleRepositoryImpl(private val dao: AniListMatchDao) : ShowTitleRepository {

    override fun observeEnglishTitles(): Flow<Map<ShowSlug, String>> = dao.observeTitleRows()
        .map { rows -> rows.toTitles() }
        .catch { e -> if (e is SQLiteException) emit(emptyMap()) else throw e }

    @Suppress("SwallowedException") // A failing cache read must not break the screens that only decorate titles.
    override suspend fun getEnglishTitles(): Map<ShowSlug, String> = try {
        dao.getTitleRows().toTitles()
    } catch (e: SQLiteException) {
        emptyMap()
    }

    private fun List<AniListTitleRow>.toTitles(): Map<ShowSlug, String> =
        filter { it.titleEnglish.isNotBlank() }.associate { ShowSlug(it.slug) to it.titleEnglish }
}
