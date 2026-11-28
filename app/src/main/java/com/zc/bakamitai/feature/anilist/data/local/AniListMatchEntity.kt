package com.zc.bakamitai.feature.anilist.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The title mapping table (docs/9-anilist.md §4.3): one SubsPlease show and the AniList entry it was matched to,
 * with the entry's three titles. Primitives only: instants are epoch milliseconds.
 *
 * @property anilistId `null` means "searched, no accepted candidate".
 * @property retryAfter set only on such a row: when a search may run again.
 */
@Entity(tableName = "anilist_match")
data class AniListMatchEntity(
    @PrimaryKey @ColumnInfo(name = "slug") val slug: String,
    @ColumnInfo(name = "anilist_id") val anilistId: Int?,
    @ColumnInfo(name = "mal_id") val malId: Int?,
    @ColumnInfo(name = "title_romaji") val titleRomaji: String?,
    @ColumnInfo(name = "title_english") val titleEnglish: String?,
    @ColumnInfo(name = "title_native") val titleNative: String?,
    @ColumnInfo(name = "score") val score: Double?,
    @ColumnInfo(name = "resolved_at") val resolvedAt: Long,
    @ColumnInfo(name = "retry_after") val retryAfter: Long?,
)
