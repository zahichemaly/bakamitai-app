package com.zc.bakamitai.feature.anilist.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** A show's cached details: [payload] is the response's `Media` (without the characters) as JSON. */
@Entity(tableName = "anilist_media")
data class AniListMediaEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Int,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long,
    @ColumnInfo(name = "payload") val payload: String,
)
