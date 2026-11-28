package com.zc.bakamitai.feature.anilist.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity

/** One cached page of 25 characters: [payload] is the `CharacterConnectionDTO` as JSON. */
@Entity(tableName = "anilist_cast_page", primaryKeys = ["media_id", "page"])
data class AniListCastPageEntity(
    @ColumnInfo(name = "media_id") val mediaId: Int,
    @ColumnInfo(name = "page") val page: Int,
    @ColumnInfo(name = "has_next_page") val hasNextPage: Boolean,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    @ColumnInfo(name = "payload") val payload: String,
)
