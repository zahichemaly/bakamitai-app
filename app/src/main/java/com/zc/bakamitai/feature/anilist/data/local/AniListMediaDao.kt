package com.zc.bakamitai.feature.anilist.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** The details and the cast pages, `anilist_media` and `anilist_cast_page` (docs/9-anilist.md §4.3). */
@Dao
abstract class AniListMediaDao {

    @Query("SELECT * FROM anilist_media WHERE id = :id")
    abstract fun observeMedia(id: Int): Flow<AniListMediaEntity?>

    @Query("SELECT * FROM anilist_media WHERE id = :id")
    abstract suspend fun getMedia(id: Int): AniListMediaEntity?

    @Query("SELECT * FROM anilist_cast_page WHERE media_id = :mediaId AND page = :page")
    abstract fun observeCastPage(mediaId: Int, page: Int): Flow<AniListCastPageEntity?>

    @Query("SELECT * FROM anilist_cast_page WHERE media_id = :mediaId AND page = :page")
    abstract suspend fun getCastPage(mediaId: Int, page: Int): AniListCastPageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMedia(entity: AniListMediaEntity)

    /** The match row [saveMedia] refreshes with the details' titles, in the same transaction. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMatch(entity: AniListMatchEntity)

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
