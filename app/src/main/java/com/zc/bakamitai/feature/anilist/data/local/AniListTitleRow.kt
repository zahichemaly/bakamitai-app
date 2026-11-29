package com.zc.bakamitai.feature.anilist.data.local

import androidx.room.ColumnInfo

/** A slug and its English title, the only columns the title overlay reads. */
data class AniListTitleRow(
    @ColumnInfo(name = "slug") val slug: String,
    @ColumnInfo(name = "title_english") val titleEnglish: String,
)
