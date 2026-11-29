package com.zc.bakamitai.feature.anilist.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** SQLite's limit on query variables is 999 (older versions); stay well under it. */
private const val MAX_VARIABLES = 500

/** The title mapping table, `anilist_match`: one row per show searched, with its titles (docs/9-anilist.md §4.3). */
@Dao
abstract class AniListMatchDao {

    @Query("SELECT * FROM anilist_match WHERE slug = :slug")
    abstract fun observeMatch(slug: String): Flow<AniListMatchEntity?>

    @Query("SELECT * FROM anilist_match WHERE slug = :slug")
    abstract suspend fun getMatch(slug: String): AniListMatchEntity?

    /** Every matched show's English title, re-emitted on every change. */
    @Query(
        """
        SELECT slug, title_english FROM anilist_match
        WHERE title_english IS NOT NULL AND title_english != ''
        """,
    )
    abstract fun observeTitleRows(): Flow<List<AniListTitleRow>>

    /** The same, once. */
    @Query(
        """
        SELECT slug, title_english FROM anilist_match
        WHERE title_english IS NOT NULL AND title_english != ''
        """,
    )
    abstract suspend fun getTitleRows(): List<AniListTitleRow>

    @Query("SELECT * FROM anilist_match WHERE slug IN (:slugs)")
    abstract suspend fun getMatchesChunk(slugs: List<String>): List<AniListMatchEntity>

    /** The rows of [slugs], in chunks under SQLite's variable limit. */
    open suspend fun getMatches(slugs: List<String>): List<AniListMatchEntity> =
        slugs.chunked(MAX_VARIABLES).flatMap { getMatchesChunk(it) }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMatch(entity: AniListMatchEntity)

    /** Saves one batch's matches and misses; Room runs a list insert in one transaction. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMatches(entities: List<AniListMatchEntity>)
}
