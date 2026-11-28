package com.zc.bakamitai.feature.anilist.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** SQLite's limit on query variables is 999 (older versions); stay well under it. */
private const val MAX_VARIABLES = 500

/** The three AniList tables. Multi-statement writes are `@Transaction`s. */
@Dao
abstract class AniListDao {

    @Query("SELECT * FROM anilist_match WHERE slug = :slug")
    abstract fun observeMatch(slug: String): Flow<AniListMatchEntity?>

    @Query("SELECT * FROM anilist_match WHERE slug = :slug")
    abstract suspend fun getMatch(slug: String): AniListMatchEntity?

    @Query("SELECT * FROM anilist_media WHERE id = :id")
    abstract fun observeMedia(id: Int): Flow<AniListMediaEntity?>

    @Query("SELECT * FROM anilist_media WHERE id = :id")
    abstract suspend fun getMedia(id: Int): AniListMediaEntity?

    @Query("SELECT * FROM anilist_cast_page WHERE media_id = :mediaId AND page = :page")
    abstract fun observeCastPage(mediaId: Int, page: Int): Flow<AniListCastPageEntity?>

    @Query("SELECT * FROM anilist_cast_page WHERE media_id = :mediaId AND page = :page")
    abstract suspend fun getCastPage(mediaId: Int, page: Int): AniListCastPageEntity?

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMatchRows(entities: List<AniListMatchEntity>)

    /** Saves one batch's matches and misses in one transaction. */
    @Transaction
    open suspend fun upsertMatches(entities: List<AniListMatchEntity>) {
        upsertMatchRows(entities)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMedia(entity: AniListMediaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun saveCastPage(entity: AniListCastPageEntity)

    @Query("DELETE FROM anilist_cast_page WHERE media_id = :mediaId")
    abstract suspend fun deleteCastPages(mediaId: Int)

    /**
     * Saves a details response: the media row, [match] with the fresh titles, and page 1 of the characters. The other
     * cast pages are dropped, since the pages after 1 may have shifted.
     */
    @Transaction
    open suspend fun saveMedia(
        media: AniListMediaEntity,
        match: AniListMatchEntity,
        firstCastPage: AniListCastPageEntity,
    ) {
        upsertMedia(media)
        upsertMatch(match)
        deleteCastPages(media.id)
        saveCastPage(firstCastPage)
    }
}
